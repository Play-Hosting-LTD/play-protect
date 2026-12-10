import com.github.jengelman.gradle.plugins.shadow.tasks.ShadowJar
import com.modrinth.minotaur.ModrinthExtension
import com.modrinth.minotaur.TaskModrinthUpload
import dev.architectury.plugin.ArchitectPluginExtension
import net.fabricmc.loom.api.LoomGradleExtensionAPI
import net.fabricmc.loom.task.RemapJarTask
import java.net.URI
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse

val sharedJavaVersion = 21
val defaultJavaVersion = 25
val platforms = mapOf("fabric" to "Fabric", "neoforge" to "NeoForge")
val versionPattern = Regex("""\d+(\.\d+)+""")

class MinecraftTarget(val project: Project) {
    val label = project.name
    val minecraftVersion = project.property("minecraft_version") as String
    val gameVersions = (project.property("game_versions") as String).split(",")
    val universalcraftMinecraftVersion = project.findProperty("universalcraft_minecraft_version") as String? ?: minecraftVersion
    val javaVersion = (project.findProperty("java_version") as String?)?.toInt() ?: defaultJavaVersion
    val obfuscated = (project.findProperty("obfuscated") as String?).toBoolean()
    val loaders = platforms.filterKeys { project.findProject(it) != null }

    fun modConfiguration(name: String): String {
        if (!obfuscated) return name

        return "mod" + name.replaceFirstChar(Char::uppercase)
    }
}

subprojects {
    repositories {
        maven("https://maven.neoforged.net/releases/")
        maven("https://repo.essential.gg/repository/maven-public")
    }

    extensions.configure<JavaPluginExtension> {
        toolchain.languageVersion.set(JavaLanguageVersion.of(defaultJavaVersion))
    }

    tasks.withType<JavaCompile>().configureEach {
        options.release.set(sharedJavaVersion)
    }
}

childProjects.values
    .filter { it.name.matches(versionPattern) }
    .map(::MinecraftTarget)
    .forEach(::configureTarget)

fun configureTarget(target: MinecraftTarget) {
    target.project.subprojects {
        group = "hosting.play.modded.mc${target.label}"

        apply(plugin = "architectury-plugin")
        apply(plugin = if (target.obfuscated) "dev.architectury.loom" else "dev.architectury.loom-no-remap")

        extensions.configure<ArchitectPluginExtension> {
            minecraft = target.minecraftVersion
        }

        tasks.withType<JavaCompile>().configureEach {
            options.release.set(target.javaVersion)
        }

        dependencies {
            "minecraft"("com.mojang:minecraft:${target.minecraftVersion}")
            if (target.obfuscated) "mappings"(project.the<LoomGradleExtensionAPI>().officialMojangMappings())
        }
    }

    target.project.project("common") {
        configureCommon(target)
    }

    target.loaders.forEach { (platform, configurationSuffix) ->
        target.project.project(platform) {
            configureLoader(target, platform, configurationSuffix)
        }
    }
}

fun Project.configureCommon(target: MinecraftTarget) {
    extensions.configure<ArchitectPluginExtension> {
        common(target.loaders.keys)
    }

    val universalcraft = "gg.essential:universalcraft-${target.universalcraftMinecraftVersion}-fabric:${property("universalcraft_version")}"

    dependencies {
        "implementation"(project(":modded:panel"))
        target.modConfiguration("implementation")("net.fabricmc:fabric-loader:${property("fabric_loader_version")}")
        "compileOnly"("io.github.llamalad7:mixinextras-common:${property("mixinextras_version")}")
        target.modConfiguration("compileOnly")(universalcraft) { isTransitive = false }
    }
}

fun Project.configureLoader(target: MinecraftTarget, platform: String, configurationSuffix: String) {
    val label = target.label
    val commonPath = "${target.project.path}:common"

    apply(plugin = "com.gradleup.shadow")
    apply(plugin = "com.modrinth.minotaur")

    extensions.configure<ArchitectPluginExtension> {
        platformSetupLoomIde()
        if (platform == "fabric") fabric() else neoForge()
    }

    val common = configurations.create("common")
    val shadowBundle = configurations.create("shadowBundle")
    val libraryBundle = configurations.create("libraryBundle")

    configurations.named("compileClasspath") { extendsFrom(common) }
    configurations.named("runtimeClasspath") { extendsFrom(common) }
    configurations.matching { it.name == "development$configurationSuffix" }.configureEach { extendsFrom(common) }

    dependencies {
        if (platform == "fabric") {
            target.modConfiguration("implementation")("net.fabricmc:fabric-loader:${property("fabric_loader_version")}")
            target.modConfiguration("localRuntime")("net.fabricmc.fabric-api:fabric-api:${property("fabric_api_version")}")
        } else {
            "neoForge"("net.neoforged:neoforge:${property("neoforge_version")}")
        }

        val commonProject = if (target.obfuscated) project(commonPath, "namedElements") else project(commonPath)
        common(commonProject) { isTransitive = false }
        shadowBundle(project(commonPath, "transformProduction$configurationSuffix")) { isTransitive = false }

        common(project(":modded:panel"))
        shadowBundle(project(":modded:panel"))

        val libraries = mapOf(
            "gg.essential:elementa:${property("elementa_version")}" to "implementation",
            "gg.essential:universalcraft-${target.universalcraftMinecraftVersion}-$platform:${property("universalcraft_version")}" to target.modConfiguration("implementation"),
            "org.jetbrains.kotlin:kotlin-stdlib:${property("kotlin_version")}" to "implementation",
        )

        libraries.forEach { (library, configuration) ->
            configuration(library) { isTransitive = false }
            libraryBundle(library) { isTransitive = false }
        }
    }

    tasks.named<ProcessResources>("processResources") {
        val properties = mapOf(
            "version" to project.version,
            "fabric_minecraft_versions" to target.gameVersions.joinToString(", ") { "\"$it\"" },
            "neoforge_minecraft_versions" to target.gameVersions.joinToString(",") { "[$it]" },
        )
        inputs.properties(properties)

        filesMatching(listOf("fabric.mod.json", "META-INF/neoforge.mods.toml")) {
            expand(properties)
        }
    }

    tasks.named<Jar>("jar") {
        archiveClassifier.set("dev")
    }

    val releaseJar = if (target.obfuscated) {
        bundleRemapped(platform, label, shadowBundle, libraryBundle)
    } else {
        tasks.named<ShadowJar>("shadowJar") {
            configurations.set(listOf(shadowBundle, libraryBundle))
            configureRelease(platform, label)
        }
    }

    tasks.named("assemble") {
        dependsOn(releaseJar)
    }

    extensions.configure<ModrinthExtension> {
        projectId.set(property("modrinth_project_id") as String)
        versionNumber.set("${project.version}+$platform-mc$label")
        versionName.set("Play Protect ($configurationSuffix $label | v${project.version})")
        uploadFile.set(releaseJar)
        changelog.set(providers.environmentVariable("MODRINTH_CHANGELOG").orElse("No changelog was specified."))
        gameVersions.addAll(target.gameVersions)
        loaders.add(platform)
        detectLoaders.set(false)
        if (platform == "fabric") dependencies { required.project("fabric-api") }
    }

    tasks.named<TaskModrinthUpload>("modrinth") {
        val token = project.the<ModrinthExtension>().token
        doLast {
            val request = HttpRequest.newBuilder(URI.create("https://api.modrinth.com/v3/version/${newVersion!!.id}"))
                .header("Authorization", token.get())
                .header("Content-Type", "application/json")
                .method("PATCH", HttpRequest.BodyPublishers.ofString("""{"environment":"client_or_server"}"""))
                .build()
            val response = HttpClient.newHttpClient().send(request, HttpResponse.BodyHandlers.ofString())
            if (response.statusCode() !in 200..299) {
                throw GradleException("Failed to set Modrinth environment (${response.statusCode()}): ${response.body()}")
            }
        }
    }
}

fun Project.bundleRemapped(
    platform: String,
    label: String,
    shadowBundle: Configuration,
    libraryBundle: Configuration,
): TaskProvider<ShadowJar> {
    val developmentLibraries = layout.buildDirectory.dir("devlibs")

    val shadowJar = tasks.named<ShadowJar>("shadowJar") {
        configurations.set(listOf(shadowBundle))
        archiveClassifier.set("dev-shadow")
        destinationDirectory.set(developmentLibraries)
    }

    val remapJar = tasks.named<RemapJarTask>("remapJar") {
        inputFile.set(shadowJar.flatMap { it.archiveFile })
        archiveClassifier.set("remapped")
        destinationDirectory.set(developmentLibraries)
    }

    return tasks.register<ShadowJar>("bundleJar") {
        from(remapJar.flatMap { it.archiveFile }.map { zipTree(it) })
        configurations.set(listOf(libraryBundle))
        configureRelease(platform, label)
    }
}

fun ShadowJar.configureRelease(platform: String, label: String) {
    archiveBaseName.set("playhosting-$platform")
    archiveVersion.set("${project.version}+mc$label")
    archiveClassifier.set("")

    duplicatesStrategy = DuplicatesStrategy.EXCLUDE
    exclude("META-INF/*.kotlin_module", "META-INF/versions/*/module-info.class", "module-info.class")
    if (platform != "fabric") exclude("fabric.mod.json")

    from(project.rootProject.file("modded/licenses")) { into("META-INF/licenses/playhosting") }

    val libraries = "hosting.play.agent.libs"
    relocate("gg.essential.elementa", "$libraries.elementa")
    relocate("gg.essential.universal", "$libraries.universal")
    relocate("kotlin", "$libraries.kotlin")
}
