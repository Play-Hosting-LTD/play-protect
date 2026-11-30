plugins {
    id("com.gradleup.shadow")
    id("com.modrinth.minotaur")
}

repositories {
    maven("https://central.sonatype.com/repository/maven-snapshots/")
}

dependencies {
    implementation(project(":proxy:common"))
    compileOnly("net.md-5:bungeecord-api:26.1-R0.1-SNAPSHOT")
}

tasks.processResources {
    val properties = mapOf("version" to project.version)
    inputs.properties(properties)

    filesMatching("bungee.yml") {
        expand(properties)
    }
}

tasks.jar {
    enabled = false
}

tasks.shadowJar {
    archiveBaseName.set("playhosting-bungeecord")
    archiveClassifier.set("")
}

tasks.build {
    dependsOn(tasks.shadowJar)
}

modrinth {
    projectId.set(property("modrinth_project_id") as String)
    versionNumber.set("${project.version}+bungeecord")
    versionName.set("Play Protect (BungeeCord | v${project.version})")
    uploadFile.set(tasks.shadowJar)
    changelog.set(providers.environmentVariable("MODRINTH_CHANGELOG").orElse("No changelog was specified."))
    gameVersions.addAll((property("modrinth_game_versions") as String).split(","))
    loaders.addAll("bungeecord", "waterfall")
}
