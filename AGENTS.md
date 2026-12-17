# Repository Guidelines

## Project Structure & Module Organization

FramePick uses Kotlin Multiplatform and Compose Multiplatform for Android and iOS.

- Put shared logic and UI in `shared/src/commonMain/kotlin/com/song/framepick/`. Start with `app/App.kt` for the root composable. Store shared assets in `shared/src/commonMain/composeResources/`.
- Keep platform APIs in `shared/src/androidMain/` or `shared/src/iosMain/`. Follow the `Platform.kt`, `Platform.android.kt`, and `Platform.ios.kt` pattern for platform implementations.
- Android starts in `androidApp/src/main/kotlin/com/song/framepick/MainActivity.kt`. Android resources live in `androidApp/src/main/res/`.
- In `iosApp/iosApp/`, SwiftUI’s `ContentView.swift` hosts the shared Compose view through `MainViewController.kt`. Store native assets in `Assets.xcassets/`.

## Build, Test, and Development Commands

Run the Gradle wrapper from the repository root.

- `./gradlew :androidApp:assembleDebug` builds the debug APK.
- `./gradlew :shared:testAndroidHostTest` runs shared and Android host tests without an emulator.
- `./gradlew :shared:iosSimulatorArm64Test` runs shared and iOS tests on an ARM64 simulator with Xcode installed.

To launch Android, run `androidApp` in Android Studio with a device or emulator selected. For iOS, open `iosApp/iosApp.xcodeproj` in Xcode, select a simulator, and choose Run.

## Coding Style & Naming Conventions

Follow the official Kotlin style configured in `gradle.properties`. Use four spaces per indentation level in Kotlin and Swift. Use PascalCase for types and UI composables, and lowerCamelCase for other functions and variables. Manage dependency versions in `gradle/libs.versions.toml`.

## Testing Guidelines

Use `kotlin.test` and `@Test`. Under `shared/src/`, put portable cases in `commonTest/` and platform cases in `androidHostTest/` or `iosTest/`. Name classes `<Subject>Test` and methods after expected behavior. Cover normal and boundary cases for changed logic. Run both targets for shared changes. No coverage threshold is configured.

## Commit & Pull Request Guidelines

Use short, sentence-case subjects like `Ignore docs directory`. In pull requests, describe the change, link relevant issues, and list checks run. Include screenshots for visible changes on each affected platform.

## Local Files & Credentials

Keep `docs/` local. Avoid linking to it from tracked files. Keep SDK paths in `local.properties` and exclude signing keys and credentials from commits.
