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
  -derivedDataPath build/Stage03 -destination 'platform=iOS Simulator,name=iPhone 17' build
```

## Try the offline demo

Debug restores the local session after loading the profile. On first launch,
choose **Log in / Sign up** and select Demo A or Demo B. The offline option
fails once and retries with A. Release shows an
unavailable message until an authorized provider is configured.

- Scroll to collapse the header. Search for `tablet` in English or `耳机` in
  Simplified Chinese (China). An unmatched query offers a clear action.
- Open a photo, zoom with a pinch or the + and − controls, then choose
  **Collect**. Closing **New collection** returns to the picker. Collections
  persist in a private, versioned demo snapshot across launches.
- Open the menu to switch between collections and likes or log out.
  Choose **Fail next page once**, scroll to the end and tap **Retry**. The diamond opens four sample tabs. Each
  remembers its own list and photo until the tab container closes.

Search for `photo` to page through 41 IDs backed by four local images.
One entry deliberately simulates a missing image. The discovery tabs
remain a navigation prototype.

## Photo details

Open a feed photo to zoom, fill the screen, like, collect or view metadata.
Share copies the public GitHub page for a bundled image. Social channels are
display only. Save writes the complete asset, including when zoomed.
Android saves under Pictures/FramePick. iOS requests add-only access and uses
the FramePick album when full library access is already available.

## Organize photos

From a feed photo, choose **Collect**. A check mark indicates membership.
Use **New collection** to enter a name, optional description and privacy setting.
Select the new row to add the current photo. Use the diamond and open
**Collections** in the demo to preview a public collection or your newest one.

## Profile and sidebar

Open **Profile** from the menu. Demo A starts with four photos and Demo B
starts empty. Photos, collections and likes keep separate scroll positions.
The header counts likes received on your work. The Likes tab counts photos
you liked. **My photos** lists your published work without reading the device
library.

Careers, Help center and Made with FramePick show offline examples only.
Agreements contains historical English and Simplified Chinese samples for
UI testing. Replace these texts before releasing a live service.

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
