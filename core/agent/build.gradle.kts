dependencies {
    api(project(":core:protocol"))
    api(project(":core:protect"))

    compileOnlyApi("io.netty:netty-all:4.1.118.Final")
    compileOnlyApi("com.google.code.gson:gson:2.11.0")
    compileOnlyApi("org.slf4j:slf4j-api:2.0.16")
}
