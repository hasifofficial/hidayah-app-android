<p align="center">
    <img src="docs/screenshots/app-icon.jpg" width="160" alt="Hidayah app icon">
</p>

<h1 align="center">Hidayah</h1>

<p align="center">
    <em>Your daily ibadah companion for Android phones and tablets.</em>
</p>

<p align="center">
    <a href="https://play.google.com/store/apps/details?id=com.hasifofficial.hidayah">
        <img src="https://play.google.com/intl/en_us/badges/static/images/badges/en_badge_web_generic.png" height="72" alt="Get it on Google Play">
    </a>
</p>

This repository contains the source of the
[Hidayah App on Google Play](https://play.google.com/store/apps/details?id=com.hasifofficial.hidayah).
It brings the Quran, prayer times, dhikr and daily habit tracking together in one
free app, with no ads and no subscription.

## Features

- **Quran**: verse-by-verse reading with translations and audio recitation, or
  the page-by-page Madani Mushaf. Bookmarks, notes and continue reading.
- **Prayer Times and Qibla**: times for your location (JAKIM and other
  calculation methods), azan notifications and a Qibla compass, with an AR
  view that lays a prayer mat on your floor facing the Qibla.
- **Dhikr**: Al-Mathurat Sughra or Kubra for morning (from Fajr) and evening
  (from Asr) in English, Malay or Indonesian, Hisnul Muslim's du'as for every
  occasion, a Tasbih counter and a Rakaat Counter.
- **Istiqamah Tracker**: a daily checklist of good deeds with streaks and levels.
- **Qada Fasting** and **Haid & Nifas**: keep track of fasts to make up and of
  cycles.
- **Widgets**: Prayer Times, the Tracker (tick tasks straight from the widget)
  and Quick Surahs on the home screen.
- **Languages**: English, Bahasa Melayu, Chinese (简体中文), Tamil (தமிழ்) and
  Bahasa Indonesia, chosen in Settings or following the device.
- **Your way**: light or dark mode, and text size and translation set for each
  book (Quran, Al-Mathurat, Hisnul Muslim).
- **Phones, tablets and foldables**: adaptive layouts in portrait and landscape,
  in light and dark theme.

## Screenshots

<table>
  <tr>
    <td width="33%"><img src="docs/screenshots/android-home.jpg" alt="Home"></td>
    <td width="33%"><img src="docs/screenshots/android-quran.jpg" alt="Quran"></td>
    <td width="33%"><img src="docs/screenshots/android-prayer.jpg" alt="Prayer Times"></td>
  </tr>
  <tr>
    <td width="33%"><img src="docs/screenshots/android-mathurat.jpg" alt="Al-Mathurat"></td>
    <td width="33%"><img src="docs/screenshots/android-tracker.jpg" alt="Istiqamah Tracker"></td>
    <td width="33%"><img src="docs/screenshots/android-qada.jpg" alt="Qada Fasting"></td>
  </tr>
</table>

## Requirements

- Android Studio (its bundled JDK is used to build)
- Android SDK Platform 37.1 (the build downloads it if missing)
- minSdk 26 (Android 8.0), targetSdk 37
- Gradle for dependencies; versions are pinned in `gradle/libs.versions.toml`

## Getting Started

Clone the repository and open the folder in Android Studio:

```sh
git clone https://github.com/hasifofficial/hidayah-app-android.git
cd hidayah-app-android
```

Gradle syncs the dependencies on open. The main ones are:

- Jetpack Compose (BOM) with Material 3 and Material 3 adaptive navigation
- Navigation 3
- AndroidX Lifecycle (ViewModel)
- Room, with KSP
- Jetpack Glance (the Quick Surahs widget)
- Firebase Crashlytics (crash reports)
- kotlinx.serialization
- AndroidX Core SplashScreen

Pick the `app` configuration and run it on an emulator or device.

### Firebase

Crash reports go to Firebase Crashlytics. Download `google-services.json` for the Android app
(`com.hasifofficial.hidayah`) from the Firebase console and put it in `app/`. It is not committed.
Debug builds work without it but report nothing; release builds need it.

To check that reports arrive, crash the running app and open it again:

```sh
adb shell am crash com.hasifofficial.hidayah
```

The crash shows in the Crashlytics dashboard (Android app) after a few minutes; the crash-free
percentage updates later.

## Building

```sh
export JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home"

# Build a debug APK
./gradlew :app:assembleDebug

# Install it on a connected emulator or device
./gradlew :app:installDebug

# Build a release APK (shrunk with R8; needs app/google-services.json and
# uploads the mapping file to Crashlytics)
./gradlew :app:assembleRelease
```

## Deep links

`hidayahapp://inAppDeeplink/` followed by `quran[/<surah>[/<ayah>]]`, `bookmark`, `tracker`,
`mathurat[/<order>]` (a Sughra reading), `mathurat/kubra/<order>`, `hisn[/<chapter>]`,
`prayer`, `qibla` or `qada`, for example:

```sh
adb shell am start -a android.intent.action.VIEW -d "hidayahapp://inAppDeeplink/quran/18"
```

## Architecture

The app is organised by feature and uses MVVM for feature screens. Every
dependency is injectable, and `AppContainer` (the composition root) only wires
the defaults.

- **app**: composition root, adaptive navigation, deep links and the root screen
- **features**: feature screens, view models and feature components
- **core**: models, networking, persistence (Room), the tracker domain,
  notifications, crash reporting and content loaders
- **shared**: theme, cross-feature UI and services
- **widget**: the Tracker and Prayer Times widgets (RemoteViews) and the Quick
  Surahs widget (Jetpack Glance)
- **res** and **assets**: strings, fonts, illustrations and bundled content
  (Al-Mathurat and Hisnul Muslim text, and the Mushaf page fonts and lines)

```mermaid
flowchart LR
    app --> features --> core
    app --> shared
    features --> shared
    widget --> core
```

`core` never imports `features` or `widget`, and `shared` never depends on a
specific feature.

See [ARCHITECTURE.md](ARCHITECTURE.md) for the full picture: phones and tablets,
persistence and schema versioning, widgets, prayer time calculation, threading,
localization and privacy.

## Contributions

Issues and pull requests are welcome. Before opening a pull request, read
[ARCHITECTURE.md](ARCHITECTURE.md), follow its "Adding a feature" steps and
check your change on a phone and a tablet, in light and dark theme.
