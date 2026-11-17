rootProject.name = "kotlin-timed-text"

include(
    ":kotlin-timed-text-core",
    ":kotlin-timed-text-lrc",
    ":kotlin-timed-text-ttml",
    ":kotlin-timed-text-formats",
)
project(":kotlin-timed-text-core").projectDir = file("core")
project(":kotlin-timed-text-lrc").projectDir = file("lrc")
project(":kotlin-timed-text-ttml").projectDir = file("ttml")
project(":kotlin-timed-text-formats").projectDir = file("formats")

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
