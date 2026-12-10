plugins {
    id("java-library")
    id("io.freefair.lombok") version "9.8.3" apply false
    id("com.gradleup.shadow") version "9.6.1" apply false
    id("xyz.jpenilla.run-paper") version "3.1.0" apply false
    id("xyz.jpenilla.run-velocity") version "3.1.0" apply false
    id("architectury-plugin") version "3.5.170" apply false
    id("dev.architectury.loom") version "1.17.495" apply false
    id("dev.architectury.loom-no-remap") version "1.17.495" apply false
    id("com.modrinth.minotaur") version "2.10.0" apply false
}

subprojects {
    apply(plugin = "java-library")
    apply(plugin = "io.freefair.lombok")

    group = "hosting.play"
    version = findProperty("release_version") ?: "1.4.0"

    repositories {
        mavenCentral()
        maven("https://repo.papermc.io/repository/maven-public/")
        maven("https://maven.maxhenkel.de/repository/public") {
            content { includeGroup("de.maxhenkel.voicechat") }
        }
    }

    dependencies {
        "compileOnly"("org.checkerframework:checker-qual:4.4.0")
    }

    extensions.configure<JavaPluginExtension> {
        toolchain.languageVersion.set(JavaLanguageVersion.of(21))
    }

    tasks.withType<JavaCompile>().configureEach {
        options.encoding = "UTF-8"
        options.release.set(21)
    }
}
