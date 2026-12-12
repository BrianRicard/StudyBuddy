plugins {
    alias(libs.plugins.kotlin.serialization)
    id("studybuddy.android.library")
    id("studybuddy.android.hilt")
    id("studybuddy.jvm.test")
}

android {
    namespace = "com.studybuddy.core.common"
}

dependencies {
    implementation(libs.kotlinx.serialization.json)
    api(libs.coroutines.core)
    api(libs.kotlinx.datetime)
}
