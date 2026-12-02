# Contributing to RandNotify

Thank you for your interest in contributing to **RandNotify**. This project is built to stay small, fast, privacy-first, and easy to maintain.

## Project Principles

Before proposing a change, please make sure it aligns with these core rules:

1. **100% Offline & Zero Bloat:** Never add `INTERNET`, `ACCESS_NETWORK_STATE`, storage permissions, analytics, ads, or proprietary SDKs (including Google Play Services).
2. **Phone Always Comes First:** System Silent/Vibrate modes, Do Not Disturb, active calls, and Notification volume always take priority over app playback.
3. **Zero Background Polling:** Keep notification handling strictly event-driven via `NotificationListenerService`. Do not introduce Foreground Services or polling loops.
4. **Minimalist Material 3 UI:** Keep screens clean, flat, and focused. Avoid unnecessary settings clutter.
5. **KISS / YAGNI:** Prefer simple, readable Kotlin over heavy abstractions. Do not add new third-party dependencies without discussing them in an issue first.

## Architecture Overview

    app/src/main/java/dev/eugenem/randnotify/
    ├── audio/      # SoundPlaybackManager (concurrent Media3 ExoPlayer pool + ducking audio focus)
    ├── data/       # SoundRepository interface + DataStoreSoundRepository (SAF import & local storage)
    ├── model/      # SoundItem & AppSettings models
    ├── service/    # RandomSoundNotificationListener, NotificationFilter, SystemStateChecker
    └── ui/         # Jetpack Compose Material 3 screens (OnboardingScreen, MainScreen, HelpSheet, MainViewModel)

## Local Development Setup

### Requirements
- **JDK 17 or 21** (Gradle 8.11 + AGP 8.7 do not support JDK 25+)
- **Android SDK Platform 35** (compileSdk = 35, minSdk = 26)

### Build & Test Commands

    # Run all unit tests
    ./gradlew testDebugUnitTest

    # Build debug APK
    ./gradlew assembleDebug

    # Verify manifest permissions contain no forbidden entries
    aapt2 dump permissions app/build/outputs/apk/debug/app-debug.apk

## Pull Request Workflow

1. **Open an issue first** for new features or behavior changes so we can agree on scope before writing code.
2. Fork the repository and create a focused branch from `main` (e.g., `fix/dnd-check` or `feat/app-filter`).
3. Follow official Kotlin style (`kotlin.code.style=official`) and keep all code, comments, UI text, and commit messages in English.
4. Add or update unit tests for any logic changes (especially under `service/` and `data/`).
5. Verify `./gradlew testDebugUnitTest assembleDebug` passes locally with zero errors.
6. Open a Pull Request using the PR template and describe how you tested the change on a real device or emulator.

## License

By contributing to RandNotify, you agree that your contributions will be licensed under the [GNU General Public License v3.0](LICENSE).
