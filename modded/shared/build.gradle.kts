dependencies {
    api(project(":common"))
}

tasks.processResources {
    val properties = mapOf("version" to project.version)
    inputs.properties(properties)

    filesMatching("playhosting.properties") {
        expand(properties)
    }
}
