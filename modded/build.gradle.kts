subprojects {
    repositories {
        maven("https://maven.neoforged.net/releases/")
    }

    extensions.configure<JavaPluginExtension> {
        toolchain.languageVersion.set(JavaLanguageVersion.of(25))
    }

    tasks.withType<JavaCompile>().configureEach {
        options.release.set(25)
    }
}
