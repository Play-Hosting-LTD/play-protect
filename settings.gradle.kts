pluginManagement {
    repositories {
        maven("https://maven.fabricmc.net/")
        maven("https://maven.architectury.dev/")
        maven("https://maven.neoforged.net/releases/")
        gradlePluginPortal()
    }
}

rootProject.name = "agent"

include("core:protocol", "core:protect", "core:agent", "core:command", "core:adventure", "core:voicechat")
include("paper")
include("proxy:common", "proxy:velocity", "proxy:bungeecord")
include("modded:core", "modded:ui", "modded:panel")
include("modded:26.3:common", "modded:26.3:fabric", "modded:26.3:neoforge")
