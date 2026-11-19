pluginManagement {
    repositories {
        maven("https://maven.fabricmc.net/")
        maven("https://maven.architectury.dev/")
        maven("https://maven.neoforged.net/releases/")
        gradlePluginPortal()
    }
}

rootProject.name = "agent"

include("common", "papermc")
include("modded:shared")
include("modded:26.3:common", "modded:26.3:fabric", "modded:26.3:neoforge")
