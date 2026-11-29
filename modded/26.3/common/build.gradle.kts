val minecraftVersion = property("minecraft_version") as String

architectury {
    common("fabric", "neoforge")
}

dependencies {
    implementation(project(":modded:panel"))
    implementation("net.fabricmc:fabric-loader:${property("fabric_loader_version")}")
    compileOnly("io.github.llamalad7:mixinextras-common:0.5.5")
    compileOnly("gg.essential:universalcraft-$minecraftVersion-fabric:${property("universalcraft_version")}") { isTransitive = false }
}
