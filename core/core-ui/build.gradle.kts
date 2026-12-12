plugins {
    id("studybuddy.android.library")
    id("studybuddy.android.compose")
    id("studybuddy.jvm.test")
}

android {
    namespace = "com.studybuddy.core.ui"
}

// Reuse the exact 3D species portraits from the wardrobe in Android lessons.
// Only these twelve tiny images are needed here, never a second WebView.
abstract class PackageBuddyPortraits : DefaultTask() {
    @get:InputFiles
    @get:PathSensitive(PathSensitivity.NAME_ONLY)
    abstract val portraits: ConfigurableFileCollection

    @get:OutputDirectory
    abstract val resources: DirectoryProperty

    @TaskAction
    fun copyPortraits() {
        val drawable = resources.dir("drawable-nodpi").get().asFile
        portraits.forEach { it.copyTo(drawable.resolve("clubhouse_" + it.name), overwrite = true) }
    }
}

androidComponents {
    onVariants { variant ->
        val packageTask = tasks.register<PackageBuddyPortraits>(
            "package${variant.name.replaceFirstChar(Char::uppercase)}BuddyPortraits",
        ) {
            val thumbnails = rootProject.file("studio/src/thumbs")
            val species = listOf(
                "bunny", "fox", "cat", "panda", "dog", "owl", "axolotl", "hero_gecko",
                "thunder_ram", "royal_unicorn", "moon_wolf", "crystal_dragon",
            )
            portraits.from(species.map { thumbnails.resolve("$it.webp") })
        }
        variant.sources.res?.addGeneratedSourceDirectory(packageTask, PackageBuddyPortraits::resources)
    }
}

dependencies {
    implementation(project(":core:core-domain"))
    implementation(libs.navigation.compose)
    implementation(libs.lottie.compose)
    api(libs.compose.material3)
    api(libs.compose.material3.window.size)
    implementation(libs.bundles.lifecycle)
    implementation(libs.mlkit.text.recognition)
}
