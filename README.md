# StudyBuddy

A fun, animated study aid for kids ages 6-10, built with Kotlin and Jetpack Compose. Features Dictee (spelling practice with TTS and handwriting recognition), Speed Math, Avatar dress-up, and a Rewards Shop.

## StudyBuddy Clubhouse for Android

The [selected cast](studio/voices/README.md#selected-cast) includes all 12 buddies. Dog speaks as Biscuit in English and Sunny in French. Crystal Dragon speaks as Opal in English and Spark in French. Compare alternatives in the [voice studio](studio/audition/README.md). Your studio picks stay in the demo.

[Hear the 12 Clubhouse voices](studio/docs/buddy-voices.mp3). Each buddy has its own prerecorded English and French lines. Tap **Reading** or try **Wave** in Avatar studio. The speaker button mutes buddy speech and sound effects. The captions stay on.

This development branch builds **StudyBuddy Clubhouse** (`com.studybuddy.app.clubhouse`). It installs alongside StudyBuddy and starts with its own profiles. Complete onboarding and tap a room pin or the next lesson. The 3D home runs from a bundled, offline WebGL 2 page. Android opens the existing Compose lessons, records learning progress and supplies the active profile's study plan and earnings. The room and profile menu are the starting points for navigation on phones and tablets. Lessons, progress, rewards and settings use the full screen. Use Back to return to the screen that opened them.

The buddy roams the room, writes at the desk, reads in bed and greets its pet. Tap the floor to take over or switch off **Auto roam**. The selected buddy cheers during practice. **Today’s homework** opens the Garden and TV arcade after one completed dictée and one multiplication drill each day. Choose a French list, a times table from 2 through 20, or different session counts for each weekday in **Profile → Settings → Parent Zone → Daily plan**. Children can continue unfinished practice that day. Parents can review first-try accuracy and missed words or facts.

[Build 267](studio/README.md#learning-in-build-267) shows the French pronoun, tense, and infinitive in a sentence. Dictée brings back skipped words, Speed Math pauses during inactivity, and parent assignments count the specific activity practiced. Reading scores recorded from this version onward belong to one child.

In **Dictée**, try **Another sentence** to hear the same word in a different context. The [photo import and practice guide](studio/README.md#practise-with-your-own-list) covers offline scanning, editing and assignment.

The Android JSON backup includes weekly assignments, completed practice and each child's 3D room. When updating an older installation, open each profile's room once before the first export. See the [Clubhouse guide](studio/README.md) for backup coverage, French support and tablet checks.

Open **Avatar studio** for 12 animated buddies with distinct shapes, six pets and [95 wearables](studio/docs/wardrobe-sets.png). Filter by **Mine** or **Shop** to browse your collection or preview the next purchase. Tap **Decorate room → Build** to move, rotate and recolour eight pieces in three saved layouts. Furniture starts along the edges of the larger room, leaving space around the rug. Existing custom layouts keep their saved positions. **Gifts** displays miniature decorations and **Shop** upgrades the furniture or adds a garden deck. At the TV, choose **Play mini-games** for three full-screen games.

Open **Garden** to grow four kinds of flowering plants in three saved plots. Explore roots, leaves, garden insects and pollination in 3D. Compare a fern, pine and sunflower in **Field guide → Plant types**. The garden opens after homework and costs no stars. A first harvest for each crop earns a miniature for the room and 5 Clubhouse stars. In [Plant lab](studio/docs/plant-lab.png) compare two seedlings over seven simulated days and see how light and water affect their height, roots and leaves.

The profile menu offers **Classic home**. This also opens automatically if the device cannot display the room. Classic keeps the 72-character roster and the layered Android illustrations. Select **3D Clubhouse** there to try the room again. The separate 2D app is maintained on `support/android-2d`.

Read the [Clubhouse guide](studio/README.md) for room controls, saves, Android setup, browser builds and the tablet test checklist.

## Prerequisites

### System Requirements

| Requirement | Minimum | Recommended |
|-------------|---------|-------------|
| OS | Linux x86_64 (Ubuntu 22.04+) | Ubuntu 24.04 LTS |
| RAM | 8 GB | 16 GB |
| Disk | 20 GB free | 40 GB free |
| CPU | x86_64 with virtualization | AMD EPYC / Intel Xeon with nested virt |

### Required Software

| Software | Version | Purpose |
|----------|---------|---------|
| Node.js with npm | 22.12+ | Bundle the offline Clubhouse page |
| JDK | **17** | AGP 8.7.3 requires JDK 17 (JDK 21 causes BouncyCastle signing errors) |
| Android SDK | API 35 (compile), API 26+ (min) | Build target |
| Android Build Tools | 35.0.0 | APK packaging |
| Android SDK Platform Tools | Latest | `adb` for device/emulator communication |
| Git | 2.x+ | Version control |

> **JDK 17 is required.** JDK 21 is incompatible with AGP 8.7.3 — the `validateSigningDebug` task fails with `NoClassDefFoundError: org/bouncycastle/asn1/edec/EdECObjectIdentifiers`.

### Emulator Requirements (for instrumented tests)

| Requirement | Details |
|-------------|---------|
| KVM | `/dev/kvm` must exist and be accessible |
| KVM group | User must be in the `kvm` group (`sudo gpasswd -a $USER kvm`) |
| System image | `system-images;android-31;google_apis;x86_64` |
| Emulator | Android Emulator (installed via `sdkmanager`) |

For Azure VMs, use a nested-virtualization-capable SKU (Dv3, Dsv3, Ev3, Dv4, Dv5, or similar).

## Setup

### 1. Install JDK 17

```bash
# Ubuntu/Debian
sudo apt-get update && sudo apt-get install -y openjdk-17-jdk unzip wget

# Verify
java -version  # Should show 17.x
```

### 2. Install Android SDK

```bash
# Set SDK location
export ANDROID_HOME=$HOME/android-sdk
mkdir -p $ANDROID_HOME

# Download and install command-line tools
cd /tmp
wget -q https://dl.google.com/android/repository/commandlinetools-linux-11076708_latest.zip
unzip -qo commandlinetools-linux-11076708_latest.zip
mkdir -p $ANDROID_HOME/cmdline-tools/latest
cp -r cmdline-tools/* $ANDROID_HOME/cmdline-tools/latest/
rm -rf cmdline-tools commandlinetools-linux-11076708_latest.zip

# Accept licenses
yes | $ANDROID_HOME/cmdline-tools/latest/bin/sdkmanager --sdk_root=$ANDROID_HOME --licenses

# Install required components
$ANDROID_HOME/cmdline-tools/latest/bin/sdkmanager --sdk_root=$ANDROID_HOME \
  "platform-tools" \
  "build-tools;35.0.0" \
  "platforms;android-35" \
  "platforms;android-31"
```

### 3. Set Environment Variables

Add to your `~/.bashrc` or `~/.zshrc`:

```bash
export ANDROID_HOME=$HOME/android-sdk
export ANDROID_SDK_ROOT=$HOME/android-sdk
export JAVA_HOME=/usr/lib/jvm/java-17-openjdk-amd64
export PATH=$ANDROID_HOME/cmdline-tools/latest/bin:$ANDROID_HOME/platform-tools:$ANDROID_HOME/emulator:$JAVA_HOME/bin:$PATH
```

Then reload: `source ~/.bashrc`

### 4. Create local.properties

```bash
echo "sdk.dir=$ANDROID_HOME" > local.properties
```

### 5. Generate Debug Keystore

A debug keystore is required for building debug APKs:

```bash
mkdir -p ~/.android
keytool -genkey -v -keystore ~/.android/debug.keystore \
  -storepass android -alias androiddebugkey -keypass android \
  -keyalg RSA -keysize 2048 -validity 10000 \
  -dname "CN=Android Debug,O=Android,C=US"
```

### 6. Verify Build

```bash
./gradlew assembleDebug
```

## Emulator Setup

### Install emulator and system image

```bash
$ANDROID_HOME/cmdline-tools/latest/bin/sdkmanager --sdk_root=$ANDROID_HOME \
  "emulator" \
  "system-images;android-31;google_apis;x86_64"
```

### Enable KVM access

```bash
# Add your user to the kvm group
sudo gpasswd -a $USER kvm

# Apply group change (or log out and back in)
newgrp kvm
```

### Create and launch AVD

```bash
# Create AVD
echo "no" | avdmanager create avd \
  -n studybuddy_test \
  -k "system-images;android-31;google_apis;x86_64" \
  -d pixel_6 --force

# Launch headless (for remote/CI environments)
$ANDROID_HOME/emulator/emulator -avd studybuddy_test \
  -no-window -gpu swiftshader_indirect -noaudio -no-boot-anim &

# Wait for boot
adb wait-for-device
adb shell 'while [ "$(getprop sys.boot_completed)" != "1" ]; do sleep 2; done'
echo "Emulator ready"
```

### Run instrumented tests

```bash
./gradlew connectedDebugAndroidTest
```

## Build Commands

```bash
./gradlew assembleDebug                # Build debug APK
./gradlew testDebugUnitTest            # Run all unit tests
./gradlew lintDebug                    # Android lint
./gradlew detekt                       # Static analysis
./gradlew ktlintCheck                  # Code style
./gradlew koverXmlReportDebug          # Code coverage
./gradlew connectedDebugAndroidTest    # Instrumented tests (needs emulator)
```

## Project Structure

```
app/                          → App shell, nav host, Hilt entry point
build-logic/                  → Convention plugins
core/core-ui/                 → Theme, design system, shared composables
core/core-data/               → Room DB, entities, DAOs, repositories
core/core-domain/             → Domain models, repository interfaces, use cases
core/core-common/             → Extensions, utils, constants
feature/feature-home/         → Home screen
feature/feature-dictee/       → Dictee (spelling with TTS + handwriting)
feature/feature-math/         → Speed Math
feature/feature-avatar/       → Avatar closet
feature/feature-rewards/      → Rewards shop
feature/feature-stats/        → Progress charts, badges
feature/feature-settings/     → Settings, voice pack manager
feature/feature-backup/       → Backup, restore, export
feature/feature-onboarding/   → 3-step onboarding
shared/shared-points/         → Points system
shared/shared-tts/            → TextToSpeech manager
shared/shared-ink/            → ML Kit handwriting recognition
```

## Tech Stack

- **Language:** Kotlin 2.1 + Jetpack Compose (Material 3)
- **Architecture:** Clean Architecture + MVI
- **DI:** Hilt (Dagger)
- **Database:** Room (local SQLite)
- **Async:** Coroutines + Flow
- **Testing:** JUnit 5, Turbine, MockK
- **CI/CD:** GitHub Actions

See [CLAUDE.md](CLAUDE.md) for the full technical specification.
