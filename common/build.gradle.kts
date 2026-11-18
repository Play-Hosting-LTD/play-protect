dependencies {
    compileOnlyApi("io.netty:netty-all:4.1.118.Final")
    compileOnlyApi("com.google.code.gson:gson:2.11.0")
    compileOnlyApi("org.slf4j:slf4j-api:2.0.16")

    implementation("org.cloudburstmc.netty:netty-transport-raknet:2.0.0.CR6-20261030.131938-23") {
        exclude(group = "io.netty")
    }
}
