architectury {
    platformSetupLoomIde()
    fabric()
}

dependencies {
    implementation("net.fabricmc:fabric-loader:${property("fabric_loader_version")}")

    "localRuntime"("net.fabricmc.fabric-api:fabric-api:${property("fabric_api_version")}")
}
