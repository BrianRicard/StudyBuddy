plugins {
    id("studybuddy.android.feature")
}

android {
    namespace = "com.studybuddy.feature.home"
}

dependencies {
    implementation(libs.activity.compose)
    implementation(libs.kotlinx.serialization.json)
    implementation(project(":core:core-domain"))
    implementation(project(":core:core-ui"))
    implementation(project(":shared:shared-points"))
}
