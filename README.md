<div align="center">
  <img src="docs/icon.png" alt="iOS Dialer Icon" width="128" height="128" />

  <h1>iOS Dialer</h1>

  <p>
    <strong>An authentic iOS 26 Liquid Glass Dialer, Contacts & Native In-Call Screen replacement for Android.</strong>
  </p>

  <p>
    <img src="https://img.shields.io/badge/Android-13%2B%20(API%2033%2B)-3DDC84?style=for-the-badge&logo=android&logoColor=white" alt="Android 13+" />
    <img src="https://img.shields.io/badge/Kotlin-2.x-7F52FF?style=for-the-badge&logo=kotlin&logoColor=white" alt="Kotlin" />
    <img src="https://img.shields.io/badge/Jetpack%20Compose-Material%203-4285F4?style=for-the-badge&logo=jetpackcompose&logoColor=white" alt="Jetpack Compose" />
    <img src="https://img.shields.io/badge/AGSL-Liquid%20Glass-00C853?style=for-the-badge" alt="AGSL Liquid Glass" />
    <img src="https://img.shields.io/badge/License-MIT-blue?style=for-the-badge" alt="MIT License" />
  </p>
</div>

---

**iOS Dialer** brings the latest Apple iOS Phone experience natively to Android — complete with real-time **AGSL Liquid Glass refraction**, **Material You dynamic wallpaper tinting**, **San Francisco (SF Pro) typography**, and full **`InCallService` native call screen replacement** for dialing, incoming, and active calls.

If you are looking for an **iOS dialer for Android**, **iPhone call screen replacement**, or **iOS 26 Liquid Glass phone app**, this project is built from the ground up with zero bloat and smooth 120Hz Compose animations.

---

## Features

### Liquid Glass & Material You Engine
- **Custom AGSL Refraction Shaders**: Real-time glass highlights, edge specular reflections, and translucent pill/card depth powered by Android's `RuntimeShader` (AGSL).
- **Wallpaper Blur & Dynamic Colors**: Samples your live system wallpaper (`WallpaperManager`) with smooth blur and automatically blends into Android 13+ Material You light & dark palettes.
- **SF Pro Typography**: Bundled San Francisco Pro weights (`Light`, `Regular`, `Medium`, `SemiBold`, `Bold`) for authentic iOS spacing and legibility.

### Floating Navigation & Dialer Experience
- **Floating Liquid Glass Pill Bar**: Switch effortlessly between **Keypad**, **Recents**, and **Contacts** with spring physics and contextual action pill (`Settings / Clear All` on Recents, live `Search` toggle on Contacts).
- **iOS Keypad**:
  - Large tactile glass dial keys with T9 / letter sublabels and spring press animations.
  - Long-press number display for **Copy / Paste**.
  - Long-press backspace to clear the entire number.
  - Quick **Add Contact** (`+`) straight into system contacts.
- **Recents & Favorites**:
  - Dedicated **Favorites** glass card at the top, followed by individual Liquid Glass call log cards with automatic duplicate call grouping (`Name (count)`).
  - Live `ContentObserver` synchronization updates call logs immediately after dialing or receiving a call.
  - Tap any log card to expand details with **Edit before dial**, **Call History**, **Save to Contacts** (for unsaved numbers), and **Delete**.
  - Tap any saved contact's avatar to open their full iOS-style Contact Card.
- **Contacts & iOS Contact Profile**:
  - Grouped **A–Z sticky headers** with a fast right-side **A–Z alphabet scrubber**.
  - Full-bleed wallpaper/photo backdrop iOS contact sheet supporting multiple phone numbers and direct jump to Google/System Contacts.

### One-Time Onboarding & Performance
- **First-Launch Setup (`OnboardingActivity`)**: Launches once on first install (`isOTAdone` persisted in `SharedPreferences` with in-memory cache) — subsequent launches open `DialerActivity` directly.
  - **Root Mode**: Uses a global mount namespace (`su -mm` / `--mount-master`) to automatically grant runtime permissions, `SYSTEM_ALERT_WINDOW`, `USE_FULL_SCREEN_INTENT`, `ROLE_DIALER`, and cache the system wallpaper.
  - **Non-Root Mode**: Guides users through standard Android runtime permissions, optional Overlay / Full-Screen Intent settings, and Default Phone App setup (never spawns `su`).
- **Instant Background Loading**: Zero blocking I/O on startup — wallpaper, contacts, and call logs load in parallel on `Dispatchers.IO` with in-memory caching (`DialerDataCache`) and background caller lookup in `CallController`.
- **Smooth 120Hz Rendering & Data Indexing**: Cached `BlurEffect`, `ShaderBrush`, and `BorderStroke` objects, draw-phase-only `positionInRoot` tracking (no scroll recompositions), O(1) `ContactLookupIndex` matching in Recents/Keypad, direct `_ID` batch deletion for call logs, dynamic `ContentObserver` re-registration, and persistent favorites (`ContactsContract.Contacts.STARRED`).

### Native Incoming & Active Call Screen (`InCallService`)
- Replaces the stock Android dialer and incoming call UI when set as the **Default Phone App**.
- **3 Selectable Incoming Call Styles** (configurable in Settings):
  1. **Slide to Answer** (classic iOS liquid slider)
  2. **Swipe Up / Down** (gesture answer & decline)
  3. **Buttons** (dedicated Decline & Answer glass pills)
- **Active Call Screen**:
  - 6-button circular Liquid Glass control grid (Mute, Keypad, Speaker, Add Call, Hold/Swap, Bluetooth) with centered glowing red **End Call** button casting subtle ambient reflection onto surrounding buttons.
  - Fast spring-animated in-call DTMF keypad overlay (tap outside to dismiss).
  - Lock-screen wake, full-screen intent support, and portrait lock.

---

## Screenshots

<table align="center">
  <tr>
    <td align="center">
      <img src="docs/screenshots/keypad.png" alt="Dark Mode Keypad" width="240" /><br />
      <sub><strong>Dark Mode — Keypad</strong></sub>
    </td>
    <td align="center">
      <img src="docs/screenshots/photo_2_2026-12-18_15-09-33.jpg" alt="Light Mode Keypad" width="240" /><br />
      <sub><strong>Light Mode — Keypad</strong></sub>
    </td>
    <td align="center">
      <img src="docs/screenshots/photo_3_2026-12-18_15-09-33.jpg" alt="Recents and Favorites" width="240" /><br />
      <sub><strong>Recents &amp; Favorites</strong></sub>
    </td>
  </tr>
  <tr>
    <td align="center">
      <img src="docs/screenshots/photo_1_2026-12-18_15-09-33.jpg" alt="Expanded Recent Call Card" width="240" /><br />
      <sub><strong>Expanded Recent Card</strong></sub>
    </td>
    <td align="center">
      <img src="docs/screenshots/photo_5_2026-12-18_15-09-33.jpg" alt="Call History Modal" width="240" /><br />
      <sub><strong>Call History Modal</strong></sub>
    </td>
    <td align="center">
      <img src="docs/screenshots/photo_4_2026-12-18_15-09-33.jpg" alt="iOS Contact Profile" width="240" /><br />
      <sub><strong>iOS Contact Profile</strong></sub>
    </td>
  </tr>
</table>

---

## Installation (APK)

1. Download the latest `iOS-Dialer-v*.apk` from **[Releases](../../releases)**.
2. Install the APK on any **Android 13+ (API 33+)** device.
3. On first launch, choose **Root Access Mode** (auto-grants all permissions & overlay access) or **Non-Root Mode** (manual permission flow), then set **iOS Dialer** as your **Default Phone App**.
4. You can also manage Default Phone App, Incoming Call Style, and Wallpaper Refresh anytime from **Recents → Settings (`⋮`)**.

---

## Building from Source

### Requirements
- **Android Studio** (Meerkat / Narwhal or newer) or **JDK 17**
- **Android SDK 36** (`minSdk = 33`, `targetSdk = 36`)
- **Gradle 8.14+** (wrapper included)

### Build Commands
```bash
git clone https://github.com/<your-username>/iOS-Dialer.git
cd iOS-Dialer

# Debug build
./gradlew assembleDebug

# Minified & resource-shrunk Release build (R8 Full Mode)
./gradlew assembleRelease
```

### Optional: Signing Release Builds
To sign `assembleRelease` with your own keystore, create `app/keystore.properties` (automatically ignored by `.gitignore`):
```properties
storeFile=release-key.jks
storePassword=your_store_password
keyAlias=your_alias
keyPassword=your_key_password
```
Or provide environment variables `KEYSTORE_FILE`, `KEYSTORE_PASSWORD`, `KEY_ALIAS`, and `KEY_PASSWORD`.

---

## Tech Stack
- **Language**: Kotlin
- **UI**: Jetpack Compose + Material 3 + custom AGSL `RuntimeShader`
- **Telephony**: Android `InCallService`, `TelecomManager`, `Call.Details`, `CallAudioState`
- **Optimization**: R8 Full Mode (`isMinifyEnabled = true`, `isShrinkResources = true`, 5 optimization passes, log stripping)

---

## License
Distributed under the **MIT License**. See [`LICENSE`](LICENSE) for details.
