dependencies {
    compileOnlyApi("gg.essential:elementa:${property("elementa_version")}")
    compileOnlyApi("org.jetbrains.kotlin:kotlin-stdlib:${property("kotlin_version")}")
    compileOnlyApi("gg.essential:universalcraft-standalone:${property("universalcraft_version")}") {
        isTransitive = false
    }
}
