dependencies {
    api(project(":core:agent"))
    api(project(":core:command"))
}

tasks.processResources {
    val properties = mapOf("version" to project.version)
    inputs.properties(properties)

    filesMatching("playhosting.properties") {
        expand(properties)
    }
}
