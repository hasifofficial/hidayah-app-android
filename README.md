# hidayah-app-android

Android app for Hidayah (Quran reader, Mushaf, bookmarks, Al-Mathurat, Tasbih, Qibla and the
Istiqamah tracker). A port of `hidayah-app-ios` with the same feature-based MVVM architecture,
built with Kotlin, Jetpack Compose and Material 3. Runs on phones and tablets.

Not included yet: widgets, Wear OS, Firebase Crashlytics, unit tests.

## Requirements

- Android Studio (its bundled JDK is used to build)
- Android SDK Platform 37.1 (downloaded automatically by the build)
- minSdk 26 (Android 8.0)

## Build

```sh
export JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home"
./gradlew :app:assembleDebug
./gradlew :app:installDebug   # with an emulator or device connected
```

Or open the folder in Android Studio and run the `app` configuration.

## Deep links

`hidayahapp://inAppDeeplink/` followed by `quran[/<surah>[/<ayah>]]`, `bookmark`, `tracker`,
`mathurat[/<order>]` or `qibla`, e.g.

```sh
adb shell am start -a android.intent.action.VIEW -d "hidayahapp://inAppDeeplink/quran/18"
```

See `docs/PORTING.md` for the architecture and iOS → Android conventions.
