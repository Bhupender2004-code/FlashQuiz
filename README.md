# Flashcard Quiz

**Flashcard Quiz** is a modern, offline-first Android application built with **Kotlin**, **Jetpack Compose**, **Material 3**, and **Room Database**. It helps learners create, organize, study, and track flashcard mastery across phones, foldables, and tablets in both light and dark themes.

## Features

- **Home Dashboard**: Overview of total and completed flashcards, overall mastery progress bar, quick actions to start studying or add cards, and a recent flashcards section.
- **Learn / Study Session**: Smooth 3D card-flip reveal animation, category filtering, previous/next navigation, explicit **Mark Completed** tracking, and a session completion summary.
- **Progress Analytics**: Animated overall mastery ring, completed/remaining/category breakdown metrics, per-category progress bars with quick practice shortcuts, and a **Needs Review** list.
- **Manage Flashcards**: Live search across question, answer, and category; category filter chips; add/edit flashcard validation; delete confirmation; and sample deck reset.
- **Settings & Theme Customization**: Instant switching between Light Mode, Dark Mode, and System Default persisted with Preferences DataStore, plus Developer Information and About Application details.
- **Responsive UI**: Adaptive navigation (`NavigationBar` on compact phones, `NavigationRail` on tablets/foldables), multi-column grids on wide screens, and accessible typography that honors system font scaling.

## Tech Stack

- **Language**: Kotlin
- **UI**: Jetpack Compose + Material 3
- **Architecture**: MVVM (`ViewModel`, `StateFlow`, `SharedFlow`) + Repository pattern
- **Persistence**: Room Database (`exportSchema = true` with explicit non-destructive migrations), Jetpack Preferences DataStore, & `SharedPreferences`
- **Concurrency**: Kotlin Coroutines & Flow
- **Testing**: JUnit 4, Coroutines Test, Robolectric, and Compose UI Test

## Requirements

- **Android Studio** Meerkat (2024.3.1) or newer
- **JDK 11** or higher (JDK 17/21 supported)
- **Android SDK** Platform 36 (`minSdk 24`, `targetSdk 36`)

## Getting Started in Android Studio

1. Open the project root directory in **Android Studio**.
2. Wait for Gradle Sync to finish.
3. If `debug.keystore` is not present locally and you want to use the configured debug keystore, decode it from the repository root (`base64 -d debug.keystore.base64 > debug.keystore`), or point `buildTypes.debug` to Android Studio's default debug signing configuration.
4. Select an Android Emulator or connected physical device (API 24+).
5. Click **Run 'app'** (`Shift + F10` on Windows/Linux, `^R` on macOS).

## Release Signing

Release builds read signing parameters from environment variables so secrets are never stored in version control:

- `KEYSTORE_PATH`: Path to your upload `.jks` keystore file
- `STORE_PASSWORD`: Keystore password
- `KEY_PASSWORD`: Upload key password

## Running Tests

- Unit tests: `./gradlew :app:testDebugUnitTest`
- Instrumented / Compose UI tests (with device/emulator running): `./gradlew :app:connectedDebugAndroidTest`
