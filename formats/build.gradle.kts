import org.gradle.api.publish.maven.MavenPublication
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.dokka)
    alias(libs.plugins.detekt)
    `maven-publish`
}

kotlin {
    explicitApi()

    jvm {
        compilerOptions {
            jvmTarget.set(JvmTarget.JVM_11)
        }
    }
    js {
        nodejs()
    }
    mingwX64()
    linuxX64()

    sourceSets {
        commonMain.dependencies {
            api(project(":kotlin-timed-text-core"))
            api(project(":kotlin-timed-text-lrc"))
            api(project(":kotlin-timed-text-ttml"))
        }

        commonTest.dependencies {
            implementation(kotlin("test"))
        }
    }
}

detekt {
    source.setFrom(
        files(
            "src/commonMain/kotlin",
            "src/commonTest/kotlin",
        ),
    )
    parallel.set(true)
    buildUponDefaultConfig.set(true)
    config.setFrom(rootProject.file("config/detekt/detekt.yml"))
}

dependencies {
    detektPlugins(libs.detekt.rules.ktlint.wrapper)
}

dokka {
    dokkaPublications.html {
        moduleName.set("kotlin-timed-text-formats")
        includes.from(rootProject.file("README.md"))
    }
}

publishing {
    publications.withType<MavenPublication>().configureEach {
        pom {
            name.set("kotlin-timed-text-formats")
            description.set("Format detection and unified facade for Kotlin Multiplatform timed text")
            licenses {
                license {
                    name.set("Apache License, Version 2.0")
                    url.set("https://www.apache.org/licenses/LICENSE-2.0")
                }
            }
        }
    }
}
