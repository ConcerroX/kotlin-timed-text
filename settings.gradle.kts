rootProject.name = "kotlin-timed-text"

include(
    ":kotlin-timed-text-core",
    ":kotlin-timed-text-lrc",
    ":kotlin-timed-text-ttml",
)
project(":kotlin-timed-text-core").projectDir = file("core")
project(":kotlin-timed-text-lrc").projectDir = file("lrc")
project(":kotlin-timed-text-ttml").projectDir = file("ttml")

pluginManagement {
    repositories {
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    repositories {
        mavenCentral()
    }
}
