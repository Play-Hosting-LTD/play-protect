architectury {
    common("fabric", "neoforge")
}

dependencies {
    implementation(project(":modded:shared"))
    implementation("net.fabricmc:fabric-loader:${property("fabric_loader_version")}")
    compileOnly("io.github.llamalad7:mixinextras-common:0.5.5")
}
