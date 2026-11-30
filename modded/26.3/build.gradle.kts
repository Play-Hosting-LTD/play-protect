import dev.architectury.plugin.ArchitectPluginExtension
import com.github.jengelman.gradle.plugins.shadow.tasks.ShadowJar
import com.modrinth.minotaur.ModrinthExtension
import com.modrinth.minotaur.TaskModrinthUpload
import java.net.URI
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse

val minecraftVersion = property("minecraft_version") as String
val platforms = mapOf("fabric" to "Fabric", "neoforge" to "NeoForge")

subprojects {
    group = "hosting.play.modded.mc$minecraftVersion"

    apply(plugin = "architectury-plugin")
    apply(plugin = "dev.architectury.loom-no-remap")

    extensions.configure<ArchitectPluginExtension> {
        minecraft = minecraftVersion
    }

    dependencies {
        "minecraft"("com.mojang:minecraft:$minecraftVersion")
    }
}

platforms.forEach { (platform, configurationSuffix) ->
    project(platform) {
        apply(plugin = "com.gradleup.shadow")
        apply(plugin = "com.modrinth.minotaur")

        val common = configurations.create("common")
        val shadowBundle = configurations.create("shadowBundle")

        configurations.named("compileClasspath") { extendsFrom(common) }
        configurations.named("runtimeClasspath") { extendsFrom(common) }
        configurations.matching { it.name == "development$configurationSuffix" }.configureEach { extendsFrom(common) }

        dependencies {
            common(project(":modded:26.3:common")) { isTransitive = false }
            shadowBundle(project(":modded:26.3:common", "transformProduction$configurationSuffix")) { isTransitive = false }

            common(project(":modded:panel"))
            shadowBundle(project(":modded:panel"))

            for (library in listOf(
                "gg.essential:elementa:${property("elementa_version")}",
                "gg.essential:universalcraft-$minecraftVersion-$platform:${property("universalcraft_version")}",
                "org.jetbrains.kotlin:kotlin-stdlib:${property("kotlin_version")}",
            )) {
                "implementation"(library) { isTransitive = false }
                shadowBundle(library) { isTransitive = false }
            }
        }

        tasks.named<ProcessResources>("processResources") {
            val properties = mapOf("version" to project.version, "minecraft_version" to minecraftVersion)
            inputs.properties(properties)

            filesMatching(listOf("fabric.mod.json", "META-INF/neoforge.mods.toml")) {
                expand(properties)
            }
        }

        tasks.named<Jar>("jar") {
            archiveClassifier.set("dev")
        }

        tasks.named<ShadowJar>("shadowJar") {
            configurations.set(listOf(shadowBundle))
            archiveBaseName.set("playhosting-$platform")
            archiveVersion.set("${project.version}+mc$minecraftVersion")
            archiveClassifier.set("")

            duplicatesStrategy = DuplicatesStrategy.EXCLUDE
            exclude("META-INF/*.kotlin_module", "META-INF/versions/*/module-info.class", "module-info.class")
            if (platform != "fabric") exclude("fabric.mod.json")

            from(rootProject.file("modded/licenses")) { into("META-INF/licenses/playhosting") }

            val libraries = "hosting.play.agent.libs"
            relocate("gg.essential.elementa", "$libraries.elementa")
            relocate("gg.essential.universal", "$libraries.universal")
            relocate("kotlin", "$libraries.kotlin")
        }

        tasks.named("assemble") {
            dependsOn("shadowJar")
        }

        extensions.configure<ModrinthExtension> {
            projectId.set(property("modrinth_project_id") as String)
            versionNumber.set("${project.version}+$platform-mc$minecraftVersion")
            versionName.set("Play Protect ($configurationSuffix $minecraftVersion | v${project.version})")
            uploadFile.set(tasks.named("shadowJar"))
            changelog.set(providers.environmentVariable("MODRINTH_CHANGELOG").orElse("No changelog was specified."))
            gameVersions.add(minecraftVersion)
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
}
