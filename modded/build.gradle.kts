subprojects {
    repositories {
        maven("https://maven.neoforged.net/releases/")
        maven("https://repo.essential.gg/repository/maven-public")
    }

    extensions.configure<JavaPluginExtension> {
        toolchain.languageVersion.set(JavaLanguageVersion.of(25))
    }

    tasks.withType<JavaCompile>().configureEach {
        options.release.set(25)
    }
}
