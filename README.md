# FlashQuiz

**FlashQuiz** is an offline-first Android flashcard study application built with **Kotlin**, **Jetpack Compose**, **Material 3**, **Room Database**, and **Preferences DataStore**. It helps learners create, organize, study, and track flashcard mastery across phones, foldables, and tablets.

## Features

- **Home Dashboard**: Overview of total and completed flashcards, overall progress bar, quick actions to start learning or add cards, and a recent flashcards list.
- **Learn / Study Session**: Smooth 3D card-flip reveal animation, category filtering, previous/next navigation, explicit **Mark Completed** tracking, and a session completion summary.
- **Progress Analytics**: Overall mastery ring, completed/to-review/category counts, per-category progress bars with quick practice shortcuts, and a **Needs Review** list.
- **Manage Flashcards**: Live search across question, answer, and category; category filter chips; input and duplicate-question validation; delete confirmation; and sample deck reset.
- **Settings & Theme Customization**: Instant switching between **Light Mode**, **Dark Mode**, and **System Default** persisted with Preferences DataStore, alongside **Developer Information** and **About Application** details.
- **Responsive UI**: Adaptive navigation (`NavigationBar` on compact screens, `NavigationRail` on tablets/foldables), multi-column layouts on wide viewports, dark/light theme support, and system font scaling.

## Tech Stack

- **Language**: Kotlin
- **UI**: Jetpack Compose + Material 3
- **Architecture**: MVVM (`ViewModel`, `StateFlow`, `SharedFlow`) + Repository pattern
- **Persistence**: Room Database (`exportSchema = true` with non-destructive migrations) and Jetpack Preferences DataStore
- **Concurrency**: Kotlin Coroutines & Flow
- **Testing**: JUnit 4, Kotlinx Coroutines Test, AndroidX Test, and Jetpack Compose UI Test

## Project Configuration

- **Application ID**: `com.bhupendra.flashquiz`
- **Minimum SDK**: API 24 (Android 7.0)
- **Target / Compile SDK**: API 36
- **JDK**: 11 or higher
- **IDE**: Android Studio Meerkat (2024.3.1) or newer

## Getting Started

1. Clone the repository:
   ```bash
   git clone https://github.com/Bhupender2004-code/FlashQuiz.git
   ```
2. Open the project root in **Android Studio** and let Gradle Sync finish.
3. Select an Android Emulator or connected device (API 24+) and click **Run 'app'**.

## Running Tests & Builds

- **Unit tests**:
  ```bash
  ./gradlew :app:testDebugUnitTest
  ```
- **Instrumented & Compose UI tests** (requires an emulator or connected device):
  ```bash
  ./gradlew :app:connectedDebugAndroidTest
  ```
- **Debug APK**:
  ```bash
  ./gradlew :app:assembleDebug
  ```

## Author & License

- **Developer**: Bhupender Singh
- **Repository**: [github.com/Bhupender2004-code/FlashQuiz](https://github.com/Bhupender2004-code/FlashQuiz)
- **License**: Copyright 2026 Bhupender Singh (MIT License)
