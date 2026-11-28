# hidayah-app-android

Android app for Hidayah (Quran reader, Mushaf, bookmarks, Al-Mathurat, Tasbih, Qibla, the rakaat
counter, the Qada fasting tracker and the Istiqamah tracker), for phones and tablets, with Istiqamah Tracker and Quick Surahs
home screen widgets.

See [ARCHITECTURE.md](ARCHITECTURE.md) for how the code is organised.

## Dependencies

Dependencies are managed with Gradle; versions are pinned in `gradle/libs.versions.toml`.

- Jetpack Compose (BOM) with Material 3 and Material 3 adaptive navigation
- Navigation 3
- AndroidX Lifecycle (ViewModel)
- Room, with KSP
- Jetpack Glance (the Quick Surahs widget)
- Firebase Crashlytics (crash reports)
- kotlinx.serialization
- AndroidX Core SplashScreen

## Requirements

- Android Studio (its bundled JDK is used to build)
- Android SDK Platform 37.1 (the build downloads it if missing)
- minSdk 26 (Android 8.0), targetSdk 37

## Firebase

Crash reports go to Firebase Crashlytics. Download `google-services.json` for the Android app
(`com.hasifofficial.hidayah`) from the Firebase console and put it in `app/`. It is not committed.
Debug builds work without it but report nothing; release builds need it.

To check that reports arrive, crash the running app and open it again:

```sh
adb shell am crash com.hasifofficial.hidayah
```

The crash shows in the Crashlytics dashboard (Android app) after a few minutes; the crash-free
percentage updates later.

## Build

Open the folder in Android Studio and run the `app` configuration, or from a terminal:

```sh
export JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home"
./gradlew :app:assembleDebug
./gradlew :app:installDebug   # with an emulator or device connected
./gradlew :app:assembleRelease  # shrunk with R8; needs app/google-services.json and uploads the mapping file to Crashlytics
```

## Deep links

`hidayahapp://inAppDeeplink/` followed by `quran[/<surah>[/<ayah>]]`, `bookmark`, `tracker`,
`mathurat[/<order>]`, `qibla` or `qada`, for example:

```sh
adb shell am start -a android.intent.action.VIEW -d "hidayahapp://inAppDeeplink/quran/18"
```

A feature turned off by its remote flag ignores its links.

## Feature flags

The app reads remote flags from `https://hidayah.hasifofficial.com/experiments/config.json` on
launch and whenever it returns to the foreground, and keeps the last good file for offline use.
They can hide a main feature, set the Quran Quick Access surahs and replace the What's New pages.
See [ARCHITECTURE.md](ARCHITECTURE.md#feature-flags) for the file format.
