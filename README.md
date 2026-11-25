# hidayah-app-android

Android app for Hidayah (Quran reader, Mushaf, bookmarks, Al-Mathurat, Tasbih, Qibla and the
Istiqamah tracker), for phones and tablets, with Istiqamah Tracker and Quick Surahs home screen
widgets.

See [ARCHITECTURE.md](ARCHITECTURE.md) for how the code is organised.

## Dependencies

Dependencies are managed with Gradle; versions are pinned in `gradle/libs.versions.toml`.

- Jetpack Compose (BOM) with Material 3 and Material 3 adaptive navigation
- Navigation 3
- AndroidX Lifecycle (ViewModel)
- Room, with KSP
- Jetpack Glance (home screen widgets)
- kotlinx.serialization
- AndroidX Core SplashScreen

## Requirements

- Android Studio (its bundled JDK is used to build)
- Android SDK Platform 37.1 (the build downloads it if missing)
- minSdk 26 (Android 8.0), targetSdk 37

## Build

Open the folder in Android Studio and run the `app` configuration, or from a terminal:

```sh
export JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home"
./gradlew :app:assembleDebug
./gradlew :app:installDebug   # with an emulator or device connected
```

## Deep links

`hidayahapp://inAppDeeplink/` followed by `quran[/<surah>[/<ayah>]]`, `bookmark`, `tracker`,
`mathurat[/<order>]` or `qibla`, for example:

```sh
adb shell am start -a android.intent.action.VIEW -d "hidayahapp://inAppDeeplink/quran/18"
```
