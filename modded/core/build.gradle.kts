dependencies {
    api(project(":core:agent"))
    api(project(":core:command"))
    api(project(":core:voicechat"))
}

tasks.processResources {
    val properties = mapOf("version" to project.version)
    inputs.properties(properties)

    filesMatching("playhosting.properties") {
        expand(properties)
    }
}
