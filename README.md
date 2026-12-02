# RandNotify

A minimal, 100% offline Android app with one job: play a random audio file from your library whenever a notification arrives.

Built with Kotlin, Jetpack Compose, Material 3 (Dynamic Color), and AndroidX Media3.

## Screenshots

<p align="center">
  <img src="docs/screenshots/screen1.png" width="260" alt="RandNotify screenshot 1" />
  <img src="docs/screenshots/screen2.png" width="260" alt="RandNotify screenshot 2" />
  <img src="docs/screenshots/screen3.png" width="260" alt="RandNotify screenshot 3" />
</p>

## Features

- **Pure random playback** — imports any number of sounds and picks uniformly at random on every notification.
- **Wide format support** — `MP3`, `OGG`, `WAV`, `M4A`, `AAC`, `FLAC`, and `OPUS`.
- **No artificial limits** — sounds are never cut off and have no duration cap. Rapid notifications play simultaneously without interrupting previous sounds.
- **Phone always comes first** — strictly respects Silent, Vibrate, Do Not Disturb, active/VoIP calls, and your system Notification volume.
- **Event-driven, negligible battery use** — relies on Android's `NotificationListenerService` (no background polling, no Foreground Service).
- **Zero network, zero bloat** — no `INTERNET` permission, no storage permissions, no Google Play Services, no ads or analytics.

## Permissions & Privacy

RandNotify requests **zero** manifest runtime permissions:
- No `INTERNET` / `ACCESS_NETWORK_STATE`
- No `READ_EXTERNAL_STORAGE` / `READ_MEDIA_AUDIO` (files are imported via Android's Storage Access Framework and copied privately into app storage)
- No `READ_PHONE_STATE` or `FOREGROUND_SERVICE`

The only system capability required is **Notification Access** (`BIND_NOTIFICATION_LISTENER_SERVICE`), which you grant manually in Android Settings.

## Installation & Setup

1. Download the latest APK from [GitHub Releases](https://github.com/666avice666/Rand-notify/releases/latest) (verify with `SHA256SUMS.txt` if desired).
2. Install the APK and open **RandNotify**.
3. **Grant Notification Access** (Step 1):
   - *Android 13+ sideloaded APK note:* if the toggle is grayed out as a **"Restricted setting"**, tap **Open App Info** -> 3-dot menu (top right) -> **Allow restricted settings**, then return to Notification Access.
4. **Set Default Sound to None** (Step 2):
   - Open **Sound Settings -> Default notification sound -> None** so Android does not chime alongside RandNotify.
   - **Keep Notification volume turned up** — RandNotify plays through the system notification audio stream.
   - Messengers with custom per-app sounds (e.g., Telegram, WhatsApp) may need their notification sound set to *None* in their own settings.
5. Tap **Add sounds** to import your audio files and press **Test random**.

## Building from Source

Requires **JDK 17 or 21** and **Android SDK Platform 35**.

    # Debug APK
    ./gradlew testDebugUnitTest assembleDebug

    # Signed Release APK (configure keystore.properties or KEYSTORE_* env vars)
    ./gradlew assembleRelease

## Requirements

- Android 8.0 Oreo (API 26) or higher.

## Contributing

Contributions, OEM bug reports, and small focused pull requests are welcome. Please read [CONTRIBUTING.md](CONTRIBUTING.md) before opening a PR.

## License

Licensed under the [GNU General Public License v3.0](LICENSE).
