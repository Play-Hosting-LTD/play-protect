dependencies {
    api(project(":core:agent"))

    compileOnlyApi("de.maxhenkel.voicechat:voicechat-api:${property("voicechat_api_version")}")
    compileOnly("org.slf4j:slf4j-api:2.0.16")
}
