plugins {
    id("com.gradleup.shadow")
    id("xyz.jpenilla.run-paper")
    id("com.modrinth.minotaur")
}

dependencies {
    implementation(project(":core:adventure"))
    implementation(project(":core:voicechat"))
    compileOnly("io.papermc.paper:paper-api:1.21.11-R0.1-SNAPSHOT")
}

tasks.processResources {
    val properties = mapOf("version" to project.version)
    inputs.properties(properties)

    filesMatching("paper-plugin.yml") {
        expand(properties)
    }
}

tasks.jar {
    enabled = false
}

tasks.shadowJar {
    archiveBaseName.set("playhosting-papermc")
    archiveClassifier.set("")
}

tasks.build {
    dependsOn(tasks.shadowJar)
}

tasks.runServer {
    minecraftVersion("1.21.11")
}

modrinth {
    projectId.set(property("modrinth_project_id") as String)
    versionNumber.set("${project.version}+paper")
    versionName.set("Play Protect (Server | v${project.version})")
    uploadFile.set(tasks.shadowJar)
    changelog.set(providers.environmentVariable("MODRINTH_CHANGELOG").orElse("No changelog was specified."))
    gameVersions.addAll((property("modrinth_game_versions") as String).split(","))
    loaders.addAll("paper", "purpur", "folia")
}
