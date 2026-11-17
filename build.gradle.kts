plugins {
    alias(libs.plugins.kotlin.multiplatform) apply false
    alias(libs.plugins.dokka) apply false
    alias(libs.plugins.detekt) apply false
}

allprojects {
    group = "com.berryos"
    version = "0.1.0-SNAPSHOT"
}
