plugins {
    id("com.gradleup.shadow")
    id("xyz.jpenilla.run-velocity")
    id("com.modrinth.minotaur")
}

dependencies {
    implementation(project(":proxy:common"))
    implementation(project(":core:adventure"))
    compileOnly("com.velocitypowered:velocity-api:4.3.1")
}

extensions.configure<JavaPluginExtension> {
    toolchain.languageVersion.set(JavaLanguageVersion.of(25))
}

tasks.withType<JavaCompile>().configureEach {
    options.release.set(25)
}

tasks.processResources {
    val properties = mapOf("version" to project.version)
    inputs.properties(properties)

    filesMatching("velocity-plugin.json") {
        expand(properties)
    }
}

tasks.jar {
    enabled = false
}

tasks.shadowJar {
    archiveBaseName.set("playhosting-velocity")
    archiveClassifier.set("")
}

tasks.build {
    dependsOn(tasks.shadowJar)
}

tasks.runVelocity {
    velocityVersion("4.3.1")
}

modrinth {
    projectId.set(property("modrinth_project_id") as String)
    versionNumber.set("${project.version}+velocity")
    versionName.set("Play Protect ${project.version} (Velocity | v${project.version})")
    uploadFile.set(tasks.shadowJar)
    changelog.set(providers.environmentVariable("MODRINTH_CHANGELOG").orElse("No changelog was specified."))
    gameVersions.addAll((property("modrinth_game_versions") as String).split(","))
    loaders.add("velocity")
}
