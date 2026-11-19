import dev.architectury.plugin.ArchitectPluginExtension
import com.github.jengelman.gradle.plugins.shadow.tasks.ShadowJar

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

        val common = configurations.create("common")
        val shadowBundle = configurations.create("shadowBundle")

        configurations.named("compileClasspath") { extendsFrom(common) }
        configurations.named("runtimeClasspath") { extendsFrom(common) }
        configurations.matching { it.name == "development$configurationSuffix" }.configureEach { extendsFrom(common) }

        dependencies {
            common(project(":modded:26.3:common")) { isTransitive = false }
            shadowBundle(project(":modded:26.3:common", "transformProduction$configurationSuffix")) { isTransitive = false }

            common(project(":modded:shared"))
            shadowBundle(project(":modded:shared"))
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

            relocate("org.cloudburstmc.netty", "hosting.play.agent.libs.raknet")
            relocate("net.jodah.expiringmap", "hosting.play.agent.libs.expiringmap")
        }

        tasks.named("assemble") {
            dependsOn("shadowJar")
        }
    }
}
