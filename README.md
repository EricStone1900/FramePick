# FramePick

FramePick is a Kotlin Multiplatform app for Android and iOS. Both hosts render
the same Compose screen from `shared/src/commonMain`. The current demo uses
local resources and needs no account, API keys, or network at runtime.

## Development setup

- Use the checked-in Gradle wrapper (9.9.3). The verified macOS arm64 setup
  uses Temurin 25 to launch Gradle and Zulu 21 for the Gradle daemon
  (see `gradle/gradle-daemon-jvm.properties`). Android bytecode targets JVM 11.
- Install Android SDK Platform 37.1 and Build Tools 36.0.0. Set `ANDROID_HOME`
  or set `sdk.dir` in an untracked `local.properties` at the project root.
- For iOS, use an Apple Silicon Mac with Xcode and an iOS simulator runtime.
  Xcode 27.3 was used for this build. The Xcode build script runs Gradle,
  so it needs access to Java and the Android SDK.
- Allow network access for first-time dependency and toolchain downloads.

## Build and run

Run from the repository root. Select an API 24+ emulator in Android Studio
and run `androidApp`, or use a single connected Android device:

```sh
./gradlew :androidApp:assembleDebug
./gradlew :androidApp:installDebug
adb shell am start -n com.song.framepick/.MainActivity
```

Open `iosApp/iosApp.xcodeproj`, select scheme `iosApp` and an iOS 18.2+
simulator, then choose Run. To build from the command line, use an installed
simulator name from `xcrun simctl list devices available`:

```sh
xcodebuild -project iosApp/iosApp.xcodeproj -scheme iosApp -configuration Debug \
  -derivedDataPath build/Stage01 -destination 'platform=iOS Simulator,name=iPhone 17' build
```

On both platforms, check that FramePick shows the lake illustration. Tap
**Show dusk**, then **Show daylight**. The sky, caption, and button should
change together and return to their initial state. Use Simplified Chinese
(China) to check the translated labels.

## Verify shared code

```sh
./gradlew :shared:testAndroidHostTest
./gradlew :shared:iosSimulatorArm64Test
./gradlew :shared:linkDebugFrameworkIosArm64
```

The first two tasks run common and platform tests. The last links the iOS
device framework without launching the app. For a physical iPhone, configure
signing in Xcode. If a moved checkout reports an old path during DEX merging,
run `./gradlew :androidApp:clean :shared:clean` before rebuilding.
