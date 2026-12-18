import javax.inject.Inject

plugins {
    id("studybuddy.android.application")
    id("studybuddy.android.compose")
    id("studybuddy.android.hilt")
    id("studybuddy.jvm.test")
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.licensee)
}

// The Clubhouse is an app asset, with no web server at runtime. A fresh checkout
// needs Node 22+ and the dependencies pinned by studio/package-lock.json.
val studio = rootProject.file("studio")
val clubhouseAssets = studio.resolve("dist-android")
val npm = if (System.getProperty("os.name").startsWith("Windows")) "npm.cmd" else "npm"
val installClubhouseDependencies = tasks.register<Exec>("installClubhouseDependencies") {
    workingDir(studio)
    onlyIf {
        val installedLock = studio.resolve("node_modules/.package-lock.json")
        !studio.resolve("node_modules/vite/bin/vite.js").isFile ||
            installedLock.lastModified() < studio.resolve("package-lock.json").lastModified()
    }
    commandLine(npm, "ci", "--ignore-scripts", "--no-audit", "--no-fund")
    if (gradle.startParameter.isOffline) args("--offline")
}

abstract class PackageClubhouse @Inject constructor(private val files: FileSystemOperations) : DefaultTask() {
    @get:InputDirectory
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val sourceDirectory: DirectoryProperty

    @get:OutputDirectory
    abstract val bundleDirectory: DirectoryProperty

    @TaskAction
    fun copyAssets() {
        files.sync {
            from(sourceDirectory)
            include("index.html", "voices/**/*.ogg")
            into(bundleDirectory.dir("clubhouse"))
        }
    }
}

val bundleClubhouse = tasks.register<Exec>("bundleClubhouse") {
    dependsOn(installClubhouseDependencies)
    workingDir(studio)
    inputs.file(rootProject.file("core/core-data/src/main/res/raw/dictee_fr_default.json"))
    inputs.file(rootProject.file("core/core-domain/src/main/resources/dictee_examples.json"))
    inputs.files(
        fileTree(studio) {
            include("index.html", "src/**", "public/**", "package*.json", "vite.config.js")
            include("tools/bundleVoices.js", "voices/**/*.json", "audition/script.json", "audition/cast.json")
        },
    )
    outputs.dir(clubhouseAssets)
    commandLine(npm, "run", "build", "--", "--mode", "android")
}

android {
    namespace = "com.studybuddy.app"

    // Android plays one clip at a time directly from the APK with AssetManager.openFd.
    androidResources { noCompress += "ogg" }

    defaultConfig {
        applicationId = "com.studybuddy.app.clubhouse"
        manifestPlaceholders["clubhouseLabel"] = "@string/app_name"
    }

    buildFeatures {
        buildConfig = true
    }

    signingConfigs {
        create("release") {
            storeFile = file("release.keystore")
            storePassword = System.getenv("KEYSTORE_PASSWORD")
            keyAlias = System.getenv("KEY_ALIAS")
            keyPassword = System.getenv("KEY_PASSWORD")
        }
    }

    buildTypes {
        // A non-debuggable APK for testing the Clubhouse on a tablet.
        create("playtest") {
            // Allow tablets with a differently signed build to keep it and its saves intact.
            // GitHub builds 264, 269, 276 and 277 used temporary signing keys.
            if (providers.gradleProperty("clubhouseVoices").orNull == "true") {
                applicationIdSuffix = ".voices"
                manifestPlaceholders["clubhouseLabel"] = "Clubhouse Voices"
            } else if (providers.gradleProperty("clubhouseTables").orNull == "true") {
                applicationIdSuffix = ".tables"
                manifestPlaceholders["clubhouseLabel"] = "Clubhouse ×20"
            } else if (providers.gradleProperty("clubhouseWorkbook").orNull == "true") {
                applicationIdSuffix = ".workbook"
                manifestPlaceholders["clubhouseLabel"] = "Clubhouse Dictée"
            } else if (providers.gradleProperty("clubhousePreview").orNull == "true") {
                applicationIdSuffix = ".preview"
                manifestPlaceholders["clubhouseLabel"] = "Clubhouse Preview"
            }
            signingConfig = signingConfigs.getByName("debug")
            isDebuggable = false
            isJniDebuggable = false
            // The Pixel Tablet needs just its own set of offline speech and ink libraries.
            if (providers.gradleProperty("clubhouseArm64").orNull == "true") {
                ndk.abiFilters.add("arm64-v8a")
            }
            matchingFallbacks += "release"
            versionNameSuffix = "-clubhouse-playtest"
        }
        release {
            signingConfig = signingConfigs.getByName("release")
        }
    }

    // Keep the crash sender, its service registration and token out of playtest.
    listOf("debug", "release").forEach { type ->
        sourceSets.getByName(type) {
            java.srcDir("src/reporting/kotlin")
            resources.srcDir("src/reporting/resources")
        }
        val token = System.getenv("CRASH_REPORT_TOKEN")
            ?: providers.gradleProperty("CRASH_REPORT_TOKEN").getOrElse("")
        buildTypes.getByName(type).buildConfigField("String", "CRASH_REPORT_TOKEN", "\"$token\"")
    }
}

androidComponents {
    onVariants(selector().withBuildType("playtest")) { variant ->
        // Keep the voice update installable from source archives without git history.
        val code = maxOf(285, (android.defaultConfig.versionCode ?: 0) + 1)
        variant.outputs.forEach { it.versionCode.set(code) }
    }
    onVariants { variant ->
        val taskName = "package${variant.name.replaceFirstChar(Char::uppercase)}Clubhouse"
        val assets = tasks.register<PackageClubhouse>(taskName) {
            dependsOn(bundleClubhouse)
            sourceDirectory.set(clubhouseAssets)
        }
        variant.sources.assets?.addGeneratedSourceDirectory(assets, PackageClubhouse::bundleDirectory)
    }
}

dependencies {
    implementation(project(":core:core-ui"))
    implementation(project(":core:core-data"))
    implementation(project(":core:core-domain"))
    implementation(project(":core:core-common"))

    implementation(project(":feature:feature-home"))
    implementation(project(":feature:feature-dictee"))
    implementation(project(":feature:feature-math"))
    implementation(project(":feature:feature-avatar"))
    implementation(project(":feature:feature-rewards"))
    implementation(project(":feature:feature-stats"))
    implementation(project(":feature:feature-settings"))
    implementation(project(":feature:feature-backup"))
    implementation(project(":feature:feature-onboarding"))
    implementation(project(":feature:feature-poems"))
    implementation(project(":feature:feature-reading"))
    implementation(project(":feature:feature-conjugation"))

    implementation(project(":shared:shared-points"))
    implementation(project(":shared:shared-tts"))
    implementation(project(":shared:shared-ink"))

    implementation(libs.activity.compose)
    implementation(libs.appcompat)
    implementation(libs.navigation.compose)
    implementation(libs.core.ktx)
    implementation(libs.material3.adaptive.navigation.suite)
    implementation(libs.work.runtime.ktx)

    debugImplementation(libs.acra.core)
    releaseImplementation(libs.acra.core)
    debugImplementation(libs.leakcanary)
}

licensee {
    allow("Apache-2.0")
    allow("MIT")
    allow("BSD-2-Clause")
    allow("BSD-3-Clause")
    allow("ISC")
    allowUrl("https://developer.android.com/studio/terms.html")
    allowUrl("https://developers.google.com/ml-kit/terms")
    allowUrl("https://developers.google.com/android/licenses")
    ignoreDependencies("org.jetbrains", "annotations")
    ignoreDependencies("org.jetbrains.kotlin")
    ignoreDependencies("org.jetbrains.kotlinx")
}
