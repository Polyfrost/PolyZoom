plugins {
    id("org.polyfrost.mod")
    kotlin("jvm")
}

polyfrost {
    oneconfig()
    publishing {
        versionNumber = "{version}"
    }
}
