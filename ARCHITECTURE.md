# Hidayah Architecture

## Goals

- Feature-based structure with clear dependency direction.
- MVVM for feature screens.
- Shared services and UI only when genuinely reusable.
- No direct construction of networking or persistence clients inside composables.
- Every dependency injectable; the composition root only wires defaults.
- User data is never silently lost or replaced.
- One codebase that works on phones and tablets, in light and dark theme.

## Layers

```
app/src/main/java/com/hasifofficial/hidayah/
  app/        Composition root, navigation, deep links, root screen
  core/       Models, networking, persistence, tracker domain, notifications, crash reporting, content loaders
  features/   Feature screens, view models and feature components
  shared/     Theme, cross-feature UI, services
  widget/     Home screen widgets (Tracker and Prayer Times: RemoteViews; Quick Surahs: Jetpack Glance) and the Quick Surahs picker
  HidayahApplication.kt, MainActivity.kt

app/src/main/res/      Strings, fonts, illustrations, launcher icon, themes
app/src/main/assets/   Bundled Mushaf pages, Al-Mathurat and Hisnul Muslim text
app/schemas/           Exported Room schemas, one JSON file per version
```

Dependency direction:

```text
app ──► features ──► core
 │          │   ▲
 │          │   └── widget
 └──────────┴────► shared
```

`core` must not import `features` or `widget`. `shared` must not depend on a specific feature.
`widget` uses `core` and the app's container; only the Widget Guide in `features/settings` imports `widget`, to draw live previews.

## App

```
app/
  AppContainer.kt   Composition root
  navigation/       AppRouter, AppRoute, AppTab, SettingsRoute, DeeplinkManager
  root/             RootScreen, Sidebar, ListDetailScene, Settings and What's New dialogs, HidayahLogo
```

- `HidayahApplication` creates one `AppContainer` per process, and restores notification schedules.
- `AppContainer` builds the services and shared state: `Storage`, `HidayahStore`, `TaskManager`, `TrackerNotificationScheduler`, `WidgetRefresher`, `SurahService`, `SurahCatalog`, `PrayerTimesManager`, `AppRouter` and `DeeplinkManager`. Composables reach it through `LocalAppContainer`.
- `MainActivity` hosts Compose, installs the splash screen, asks for notification permission (only on a fresh start and only while not granted, never when a fold, unfold or rotation recreates it) and passes deep links to `DeeplinkManager`. Each intent's link is handled once, including when Android restores the app, and a rotation does not handle it again.
- `RootScreen` owns adaptive navigation (see "Wide screens"):
  - bottom bar under 600dp wide, hidden while Qibla is open
  - feature sidebar behind a menu button from 600dp
  - feature sidebar kept open from 1000dp
- `AppRouter` owns tab selection, one Navigation 3 back stack per tab (`SnapshotStateList<AppRoute>`), the Settings back stack and dialog state. Each stack starts with its tab's root route. Selecting the current tab again pops it to its root.
- Settings and What's New are full-screen `Dialog`s. Settings has its own back stack (`SettingsRoute`).
- What's New pages come from the `androidWhatsNewPagesConfig` flag. Their illustrations are hosted as 960×660 PNGs, light and dark (`https://hidayah.hasifofficial.com/mobile/assets/whatsnew/`, with a folder per release from 2.1, such as `2.1/`), shared with iOS and named by each page's `imageUrl` and `imageUrlDark`, and loaded by `WhatsNewImageLoader`, which keeps them in memory and in the cache directory for a week. Only `whats_new_performance` (the fallback page when the config has none) and `whats_new_placeholder` (shown while hosted art loads, or if it fails) are bundled. The art is drawn by scripts kept in the iOS repo's history; see "Illustrations" in its ARCHITECTURE.md.
- `DeeplinkManager` maps URLs to router destinations. Links use `hidayahapp://inAppDeeplink/` followed by `quran[/<surah>[/<ayah>]]`, `bookmark`, `tracker`, `mathurat[/<order>]` (a Sughra reading, as links were before Kubra), `mathurat/kubra/<order>`, `hisn[/<chapter>]` (opens Reading › Hisnul Muslim, on the chapter when given), `prayer` (opens Home › Prayer Times), `qibla` (opens Home › Explore › Qibla) or `qada` (opens Home › Explore › Qada Fasting).

## Core

```
core/
  models/          Category, TaskDetails, NotificationIdentifier, quran/, tracker/, prayer/
  networking/      ApiClient, Endpoint, RequestError, SurahService, SurahCatalog, PrayerTimesService (Aladhan, e-Solat), HostedTimetableService (MUIS, Kemenag)
  persistence/     HidayahStore, Storage, database/ (Room)
  tracker/         TaskManager, TrackerHistoryEngine, TrackerNotificationScheduler
  notifications/   NotificationScheduling, AndroidNotificationScheduler, NotificationReceiver
  diagnostics/     CrashReporting (Firebase Crashlytics)
  mathurat/        MathuratLoading, AssetMathuratLoader, models
  hisnulmuslim/    HisnLoading, AssetHisnLoader, models (HisnLanguage, HisnChapter, HisnDua, HisnBookmark)
  mushaf/          MushafLoading, AssetMushafLoader
  qibla/           QiblaMath, QiblaSensing, AndroidQiblaSensor
  prayer/          PrayerTimesManager, PrayerTimetableLoader, PrayerNotificationScheduler, PrayerRefreshJob,
                   PrayerLocating, AndroidPrayerLocator, PrayerAuthority, JakimZone, KemenagCity, PrayerTimeText
  rakaat/          RakaatPrayer, RakaatSuggestion, RakaatCounter, ProximitySensing, AndroidProximitySensor
  fasting/         QadaFastingManager, QadaStore, RamadanCalendar
  haid/            HaidManager, HaidStore, HaidRules, HaidEstimator
```

- `TaskManager` is the tracker domain facade. It takes its store, notification scheduler, preferences and clock (`now: () -> LocalDateTime`) through its constructor. Its state (`tasks`, `customCategories`, `history`, `activeDayKey`, `dayStartMinutes`) is Compose snapshot state, so screens that read it recompose when it changes. It is main-thread only.
- The user arranges categories in `TrackerArrangeScreen` (the Rearrange button on the tracker) and tasks by dragging them on their category's card in edit mode; both use `ReorderColumn`, which saves when the finger lifts. The category order is a list of category IDs under `trackerCategoryOrder`; categories not in it, such as a new custom one, come last. A task's order is its place in `tasks`. Anything that lists tasks across categories, such as the widget, uses `TaskManager.orderedTasks`, which follows both.
- `TaskManager.history` holds day summaries (counts only). `summary(dayKey)` reads them; `record(dayKey)` loads a past day's task list from the store the first time and caches it.
- A tracker day runs from the chosen reset time (midnight to 6 AM) to the next. `TrackerDayKey` computes day keys (`yyyy-MM-dd`); `TaskManager` rolls over on resume and with a timer at the next reset time.
- `HidayahStore` owns the Room database (see Persistence). `Storage` wraps `SharedPreferences` for small preferences; `Storage.Key` lists every key.
- `TrackerNotificationScheduler` posts the daily cheer and progress milestones through `NotificationScheduling`. `AndroidNotificationScheduler` uses inexact `AlarmManager` alarms; `NotificationReceiver` posts them, reschedules repeating ones and restores schedules after a reboot or update.
- `ApiClient` and `SurahService` are stateless and use `suspend` functions; requests and decoding run on `Dispatchers.IO`. Each `Endpoint` can set headers, its timeouts and whether the HTTP cache is used. `SurahCatalog` caches the surah list in the cache directory.
- `FeatureService` downloads the feature flag file from `hidayah.hasifofficial.com`: `/experiments/staging/config.json` in debug builds, `/experiments/config.json` in release.
- `AssetMathuratLoader`, `AssetHisnLoader` and `AssetMushafLoader` read the bundled content. The Mushaf loader reads the layout and the words on every page's lines (`MushafTajweedLines`); `MushafPageFonts` inflates each page's colour font off the main thread, moves the chosen palette to the front of its `CPAL` table (Android always draws a colour font with its first palette), and keeps the typefaces in an LRU cache.
- `AndroidQiblaSensor` uses the rotation vector sensor (accelerometer plus magnetometer as a fallback) and `LocationManager`, so no Google Play services are needed. Only Qibla in AR needs Google Play Services for AR (see Qibla AR).
- `RakaatCounter` counts rakaat from proximity changes: the forehead near the phone for at least 0.8s is a sujood (shorter far gaps are merged as flicker), and two sujood make a rakaat. It takes times as arguments and has no timers or Android code; `RakaatViewModel` schedules the settle after each "far".
- `QadaFastingManager` is the Qada fasting facade, one per process in `AppContainer`, shared by the Qada screen and Home. Its `ledger` (`QadaLedger`: days owed per Hijri year and the fasts kept) is Compose snapshot state. A new fast counts against the oldest Ramadan still owed. It reads and writes through `QadaStore`, which `HidayahStore` implements. `RamadanCalendar` answers the Hijri questions (latest Ramadan, days until the next) with java.time's Umm al-Qura chronology, which covers 1300–1600 AH.
- `PrayerTimesManager` is the prayer times facade: settings, the downloaded timetable and what follows from them (see Prayer times).
- `HaidManager` is the Haid & Nifas facade, one per process in `AppContainer` (see Haid & Nifas).
- Models are plain Kotlin types with no Compose or Android UI dependencies.

## Features

One package per feature: `home`, `explore`, `reading`, `quran`, `mathurat`, `hisnulmuslim`, `prayertimes`, `tasbih`, `qibla`, `rakaat`, `qada`, `haid`, `tracker`, `search`, `settings` and `whatsnew`. Larger features split into sub-packages by screen (for example `quran/list`, `quran/detail`, `quran/mushaf`, `tracker/calendar`), each with its own `components/` where needed.

### MVVM rules

- **Screen** (`XxxScreen` composable): layout, state reads, animations and navigation callbacks only.
- **ViewModel** (`XxxViewModel : androidx.lifecycle.ViewModel`): state, derived data, validation, formatting and feature actions. Dependencies come through the constructor; async work uses `viewModelScope`.
- State is exposed as Compose state with a private setter (`var x by mutableStateOf(...); private set`), so composables read it directly.
- **Shared domain service**: passed into the view model from `AppContainer`, never created by the screen.
- A screen with meaningful state or derived data gets a paired view model.
- Feature-only components live in the feature's `components/` package; cross-feature components live in `shared/ui`.

View model scope:

- Per screen: `viewModel { XxxViewModel(...) }`. Navigation 3's view model decorator scopes it to the back-stack entry, so it is cleared when the screen is popped.
- App-wide, for state that must survive leaving a screen or switching tabs: `sharedViewModel { ... }` (activity scope). Used by `SurahListViewModel`, `BookmarkListViewModel`, `SearchViewModel`, `MathuratViewModel`, `HisnulMuslimViewModel`, `TasbihViewModel` and `QiblaViewModel`, each behind a `remember...ViewModel()` accessor.

Screen parameters are navigation callbacks only (`onBack`, `onOpenSettings`, `onSelectSurah`, ...); `RootScreen` wires them to `AppRouter`. Errors from loading go to `router.errorMessage`, which `RootScreen` shows as an alert.

Examples:

- `TasbihScreen` owns animation and gesture presentation; `TasbihViewModel` owns counting, phrase state, completion and the free-count vibrate interval. View models cannot hold a `View`, so actions return which haptic to play and the screen plays it. In free count the user can pick a number (`vibrateInterval`; `null` is off, saved under `Storage.Key.tasbihFreeCountVibrateInterval`); each count that reaches a multiple of it returns `TasbihHaptic.VIBRATE` in place of the tap. Finishing a round of 33 returns `VIBRATE` too; the screen plays it with `AppHaptics.vibrate`, a 400 ms vibration (touch usage on API 33+, so it follows the phone's vibration setting) that is longer and stronger than any view haptic.
- In focus mode, `RakaatViewModel` decides when the counting screen fades to black (3 s after starting, 8 s after a touch) and `RakaatScreen` draws it: the chrome fades out around the count, the display dims and the system bars hide, and all of it is undone when it wakes or the screen closes. The phone lies face up on the mat, so it plays no haptics for rakaat or tashahhud.
- `RakaatGuideDialog` shows how to place the phone (between the hands, top edge just below the forehead spot, the face over it in sujood), then a "Try it now" page. That page runs `RakaatSensorTest`, which listens to the proximity sensor only while the page is showing and reports a sujood once the face stays near for `RakaatCounter.MINIMUM_SUJOOD_MILLIS`, the counter's own minimum. Nothing is counted.
- Focus mode is one setting (`Storage.Key.rakaatFocusScreen`) with two switches: on the Rakaat setup screen and under Rakaat Counter in Settings. `SettingsViewModel` writes it to `Storage`, and `RakaatViewModel` listens for that preference changing, so a change in Settings shows at once on a counter screen open behind it.
- `SurahDetailScreen` switches between the list reader and `MushafScreen` based on `ReadingPreferences.readingMode`.
- Tajweed Colors (`ReadingPreferences.showTajweed`, saved as `quranShowTajweed`, on by default from `ReadingPreferences.SHOWS_TAJWEED_BY_DEFAULT`, which Reset returns to; readers who turned it off keep it off): the list reader asks for alquran.cloud's `quran-tajweed` edition with the surah (between the recitation and the translation, so the translation stays last), and `TajweedText.parse` splits each ayah's `[code[letters]` marks into runs that carry one `TajweedRule`. `ReaderTextBlock` draws them through `TajweedText.colorRuns` in the Mushaf page fonts' own colours (`TajweedSwatch`, from their light and dark palettes, as on iOS), so List mode and the Mushaf colour rules alike; the noon and meem rules, which the edition marks across two letters, are coloured letter by letter as the Mushaf does. The tajweed text spells some marks differently from the Uthmani text, so it is for display only: sharing and notes keep the regular text. Turning the setting on after a surah has loaded reloads it. The switch and a colour key are in Reading Settings for the Quran only; while it is on, the reader's info button opens `TajweedGuideSheet`.
- Both readers record where the reader stopped: the list reader the ayah at the top of the screen, the Mushaf the ayah each page stands for (the opened ayah, else the page's first). The Quran list shows it in `ContinueReadingCard`.
- Notes: each ayah can hold one note, written in `QuranNoteEditorScreen` (the `QuranNoteEditor` route, pushed from the list reader's note button, the Mushaf toolbar or the Notes list). A Mushaf page note goes on the ayah the page stands for, so it shows under that ayah in List mode. `QuranNoteListScreen` lists and searches them (text, surah, or a reference such as `18:10`, via `QuranNoteItem.matches`), and Search has a Notes section. Screens that show notes re-read them on resume.
- Mushaf pages follow the Tajweed Colors setting (`ReadingPreferences.showTajweed`); in Mushaf mode Reading Settings shows that switch in its own card while the text settings are greyed out, and the toolbar's info button opens the Tajweed Guide. The colour key (`TajweedLegend`) shows one row per colour (`TajweedSwatch`), naming the rules that share it; the Mushaf also colours heavy letters (tafkhim), which the List mode text doesn't mark, so in Mushaf mode the key and the guide add a dark blue row for them.
- A long press on an ayah in the Mushaf (a still finger, so swipes, taps and pinches still win) highlights it and opens `MushafAyahBar` with Play, Bookmark and Note; the bookmark and note are the same records List mode uses, and bookmarked and noted ayahs get a mark above their end marker. Play recites from that ayah on in the reciter chosen in List mode (`MushafRecitation`: `SurahRecitationSource` looks up a surah's ayah audio once, `MushafAudioPlayer` plays it), turning the page when it reads past the page or spread on screen; `MushafRecitationBar` pauses and stops it, and leaving the Mushaf stops it. TalkBack offers a page action to play.
- Pinching zooms a Mushaf page up to 4x around the fingers and a double tap zooms 2.5x around the tapped spot (`MushafViewModel.zoomScale`). `mushafPinch` only takes over once two fingers are down, so one-finger swipes still turn pages; while zoomed `MushafZoomedPage` draws the page or spread at its zoomed size, so the text stays sharp, and scrolls it in both directions. Turning a page zooms back out.
- `MushafScreen` hides the sidebar on wide screens. Its spreads turn like a book in `MushafBookPager`, which records each page in a graphics layer; `MushafPageCurl` draws those layers in strips around a cylinder. With TalkBack or animations off, spreads slide in `MushafSpreadPager` instead.

### Qibla AR

The AR button in the Qibla top bar (shown once the compass is `READY` and the `isQiblaAREnabled` flag is on; off when the config doesn't set it, and the key is shared with iOS, so use the file's `platforms.android` value to set Android apart) swaps `QiblaScreen` for `QiblaArScreen`, handing it the Qibla bearing, coordinate and distance from `QiblaViewModel`. Leaving the compass's composition stops its sensors and haptics while AR is open. If the config turns the flag off while AR is open, it closes. It follows the iOS `QiblaARView`, and everything lives in `features/qibla/ar`:

- `QiblaArScreen` asks for the camera when it opens, checks ARCore's availability and asks to install Google Play Services for AR (ARCore's own prompt, then an Install message if the user declines), and owns the `Session` and `GLSurfaceView` lifecycle. Unsupported devices, a denied camera and failures each get a `QiblaMessageView`. Debug builds show a line with the north offset and compass spread, for comparing phones.
- ARCore has no equivalent of ARKit's `.gravityAndHeading`: its world is level, but `-z` is wherever the camera faced at the start. `QiblaArCompass` keeps the rotation vector sensor's full rotation (corrected to true north with `GeomagneticField`), and on each steady frame (turning under 25°/s) `QiblaArRenderer` compares the compass bearing of one axis of the phone with ARCore's bearing of the same axis from `Frame.androidSensorPose`. `NorthAlignment` locks the offset once 40 samples agree within 6°, or reports `UNSTEADY` (shown as a hint to move away from metal). It stays locked; Recalibrate starts it over.
- `QiblaArRenderer` draws with plain OpenGL ES 2 (no scene engine, to keep the APK small): the camera image, then a mat laid 0.9 m ahead on the lowest floor at least 0.4 m below the phone, with chevrons and a Kaaba marker beyond it, turned by the bearing less the offset. Tapping the floor moves it without turning it. ARCore's ambient light estimate tints the scene. Heading reaches Compose only when the rounded degree changes.
- `QiblaArGeometry` and `NorthAlignment` hold the pure maths (AR and compass bearings, the offset, direction and yaw, alignment hysteresis shared with the compass tolerances).
- `PrayerMatTexture` draws a plain version of the iOS mat with `Canvas` (border, mihrab arch at the head, foot panel) and a soft shadow; there are no normal or roughness maps or fringe yet. The head of the image is `v = 0` and faces `-z`.

ARCore is optional (`com.google.ar.core` meta-data `optional`, camera feature not required), so the Play Store still offers the app to every device. Frames never leave the device.

### Hisnul Muslim

Follows the iOS `HisnulMuslim` feature and lives in `features/hisnulmuslim`, behind the `isHisnulMuslimEnabled` flag (off unless the config turns it on; the key is shared with iOS). It is reached from Reading, Explore, Search and the `hisn[/<chapter>]` deep link.

- `HisnulMuslimViewModel` is app-wide and backs every screen: the chapters (read once from `AssetHisnLoader`), the search, the translation and the bookmarks. The translation is the app's language (`R.string.hisn_default_language`) until the reader picks one in the header card's language button; the choice is kept under `Storage.Key.hisnTranslationLanguage`, and Search reads it too.
- `HisnulMuslimScreen` lists the chapters with a search field (chapter number, title in the chosen language or Arabic, or any du'a's translation, ignoring case and diacritics). `HisnChapterScreen` shows a chapter's du'as like the Quran reader, each with share and bookmark buttons and its reference, and has its own reading settings (font size, translation on or off; `ReadingBook.HISN`). `HisnBookmarkListScreen` lists saved du'as, newest first, from the bookmark button in the chapter list's bar.
- Bookmarks (`HisnBookmark`) are one per du'a, keyed by the du'a id (unique across the book) with the chapter id kept, in the `hisn_bookmarks` table. A bookmark whose du'a is no longer in the bundled text is kept but not shown. Tapping one sets `focusedDuaId` and opens its chapter, which scrolls to it once.
- Home shows up to five of them in their own section after the Quran's. With both Quran and Hisnul Muslim on, the sections are "Saved Ayahs" and "Saved Du'as"; with one, it is "Bookmarks". Each section is hidden while it has no bookmarks.
- Search lists chapters whose title matches, under their own heading, and opens them on the Search stack.

## Shared

```
shared/
  services/          AppHaptics, ExternalLinks (openUrl, sendFeedbackEmail), QuranEditions, reflection/
  ui/
    theme/           HidayahTheme, AppColors, AppFonts
    components/      AppTopBar, SettingsButton, AppGradientBackground, Illustration, LevelColor,
                     PrayerScene, PrayerSceneArt, SettingsRows, SymbolIcon, Layout (width classes),
                     ViewModels (sharedViewModel)
    cards/           FeatureCard, FeatureIcon
    forms/           Form controls, SelectionView/SelectionSheet, ReadingPreferences, ReadingSettingsSheet
    loading/         ShimmerBar, ListRowPlaceholder
    modifiers/       loadAnimation
    reader/          Building blocks shared by the Quran reader, Al-Mathurat and Hisnul Muslim
```

- `HidayahTheme` provides the Material 3 colour scheme and `AppColors` (the brand palette: `lightGreen`, `appBackground`, `backgroundGray`, `sheetBackground`, `title`, `textGray`, `placeholderGray`, `mushafGold`) in light and dark. It is light or dark as the activity's configuration says: `AppAppearance` (Follow Device, Light or Dark, kept under `appAppearance`) overrides the night mode of `MainActivity` and the widget's configure activity in `attachBaseContext` (`AppAppearanceActivity`), so Compose, dialogs, the system bars and `values-night` resources follow it, and a new choice recreates them. Follow Device lays nothing over the device setting. Settings › General › Theme picks it in the same selection sheet as Recitation and Translation.
- `AppFonts` holds the bundled Amiri, Kitab, Uthmanic Douri and surah-name fonts. `AppFonts.surahNameLigature(n)` gives the text the surah-name font draws as calligraphy.
- `SymbolIcon` maps the icon names used across the app (and saved for custom tracker categories) to Material icons. Add a mapping there rather than using `Icons.*` directly for named icons.
- `ReadingPreferences` holds the reader settings (Arabic font size, translation, notes under ayahs, tajweed colours, reading mode, Mushaf spread and scrolling) as Compose state backed by `Storage`, one instance per `ReadingBook`: the Quran, Al-Mathurat and Hisnul Muslim each keep their own Arabic size and translation switch, and the rest belongs to the Quran, so `ReadingSettingsSheet(book = …)` shows the reading mode, notes and tajweed only for it and Reset leaves them alone elsewhere. The books used to share the Quran's values; on the first launch since, `ReadingBook.splitReadingSettingsIfNeeded` (from `HidayahApplication`) copies them over once, so nothing changes for existing readers.
- Settings › Reading has Quran Settings (`QuranSettingsScreen`: recitation, translation, Reading Settings), Al-Mathurat Settings (its Reading Settings sheet) and Hisnul Muslim Settings (`HisnSettingsScreen`: translation language through the app-wide `HisnulMuslimViewModel`, Reading Settings), each shown while its feature is on.
- `QuranEditions` reads and saves the selected recitation and translation; use it rather than raw `Storage` keys.
- Background: Home and Tasbih use `AppGradientBackground`; other screens use the plain `appBackground`.
- Title bars: tab roots use `AppTopBar(large = true)` (bold, collapses on scroll); pushed screens use the small centred bar (semibold).

Naming rule: name components by responsibility, not by the first screen that used them.

## Phones and tablets

`RootScreen` provides `LocalWidthClass` (`COMPACT` < 600dp ≤ `MEDIUM` < 840dp ≤ `EXPANDED`). Screens use the helpers in `shared/ui/components/Layout.kt`:

- `isWideLayout` for layouts that only make sense on a wide screen
- `ContentWidth { }` to keep reading text from stretching across a tablet
- `ContentMaxWidth` (760dp): a single column (a list, or Home with nothing for a second column) is centred at this width
- `MinWidthForTwoColumns` (640dp) and `TwoColumnMaxWidth` (1200dp): Home and the tracker switch to two columns by the width they are given, not the device
- `columnSideSpace(width)` and `Modifier.horizontalBleed(space)`: let a sideways-scrolling card row (Quick Access, Bookmarks) run past the centred column to the screen edges instead of being cut off at it, with its first card still lined up with the column

### Wide screens

From 600dp `RootScreen` shows a sidebar instead of the bottom bar.

- `SidebarContent` lists Home, Search and every feature that is on, grouped by `SidebarSection`. Which row is selected is worked out from the back stacks (`AppRouter.sidebarItem`), never stored, so deep links, Home shortcuts and folding keep it right. Features still open on a tab's stack (`SidebarItem.tab`), which is what the bottom bar shows after folding.
- In windows of 1000dp or more the sidebar stays open. In narrower ones it opens from the menu button (`LocalSidebarButton`, drawn by `AppTopBar`) and closes after a choice. Screens that set `AppRouter.screenHidesNavigation`, such as the Mushaf, hide it, and Qibla hides the one that stays open.
- The Quran, bookmark, note and Hisnul Muslim lists show beside what is open from them in windows of 700dp or more. `ListDetailSceneStrategy` shows two entries of the one back stack side by side, so the stack is the same as on a phone and folding keeps everything open. The Mushaf still takes the whole screen. Lists open things with `AppRouter.openFromList` and go back with `AppRouter.close`; mark a new list with `listPane` and add it to `AppRoute.isReadingList`.
- A list beside the reader is never resumed again, so it follows `LocalOpenReading` and `HidayahStore.quranMarksVersion` to catch up.
- Home's shortcut row grows with its width: up to 6 on a wide screen, where Settings lets the user pick 4 to 6, and 3 on a phone. Until enough are picked, `HomeShortcuts.wideFeatures` fills the rest.

Every screen must work from 360dp phones to large tablets, in portrait and landscape, and on foldables when folded and unfolded (unfolding recreates the activity).

## Persistence

- **Room** (`core/persistence/database/HidayahDatabase.kt`) holds user data in nine tables: `tasks`, `categories`, `days`, `bookmarks`, the Qada ledger in `qada_years` and `qada_fasts` (added in version 2 by an auto-migration), Haid & Nifas in `haid_periods` (version 3, also an auto-migration), Quran notes in `quran_notes` (version 4, also an auto-migration; one note per ayah, blank text deletes it), and Hisnul Muslim bookmarks in `hisn_bookmarks` (version 5, also an auto-migration). Resetting the tracker leaves bookmarks (Quran and Hisnul Muslim), Quran notes, the Qada ledger and Haid & Nifas alone.
- `days` keeps each day's counts in columns and the full `TrackerDayRecord` (with task snapshots) as JSON in `payload`. Startup loads only the counts.
- **SharedPreferences** (`Storage`) holds small preferences and flags: selected editions, reminder toggles, reading settings, tracker active/start day and reset time, home shortcuts, and the Quran last-read ayah (`Storage.Key.quranLastRead`, written by `HidayahStore.saveQuranLastRead` as the reader scrolls or turns pages). The device-only file (`AppContainer.deviceStorage`, left out of backups) holds the last seen What's New version.
- `HidayahStore` runs all database work in order on one background thread. Reads wait for it and writes are queued, so a read always sees earlier writes and the database is never touched on the main thread. Room keeps its own internal executors; do not pass the store's executor to Room (that deadlocks).
- No automatic destructive reset is allowed. Clearing tracker data requires an explicit user action in Tracker Settings.

### Schema versioning

Every schema version is exported to `app/schemas/` and committed. Before changing any entity:

1. Bump `HidayahDatabase.VERSION`.
2. Build, so Room exports the new schema JSON, and commit it.
3. Add a `Migration` (or `AutoMigration`) from the previous version to the database builder in `HidayahStore`.

Changing an entity without a new version makes existing databases fail to open.

### When the store cannot open

`HidayahStore` never replaces user data silently. If the database fails to open:

- The failure is logged and kept in `loadError`; `isPersistent` is `false`.
- The store runs on an in-memory database so the app stays usable, but nothing written survives a relaunch.
- The tracker's active and start day preferences are left untouched, so the data on disk stays authoritative.
- `AppContainer` shows the user an alert and records the error in Crashlytics as a non-fatal issue (`CrashReporting.record`).
- `TaskManager.loadTasks()` calls `reconnectIfNeeded()`, so a temporary failure recovers on the next load.

### Legacy JSON import

The first builds kept the tracker and bookmarks in `files/store/tracker.json` and `bookmarks.json`. On first open they are imported into an empty database (`LegacyJsonImport`) and renamed to `*.imported` as backups. A file that cannot be read is left in place.

## Widgets

```
widget/
  WidgetRefresher.kt   Redraws the Tracker and Prayer Times widgets; their alarms; picker previews
  shared/              WidgetStyle: colours, deep-link actions, progress ring and calligraphy bitmaps;
                       WidgetLayouts: one RemoteViews layout per size
  tracker/             TrackerWidgetReceiver, TrackerWidgetRenderer, TrackerWidgetState
  prayer/              PrayerWidgetReceiver, PrayerWidgetRenderer
  quicksurah/          QuickSurahWidget, QuickSurahCatalog, the configure activity and its view model
```

- Each widget has a receiver declared in the manifest and an `appwidget-provider` file in `res/xml`. Quick Surahs is a Jetpack Glance widget (`GlanceAppWidget` and `GlanceAppWidgetReceiver`). The Tracker and Prayer Times widgets are plain RemoteViews (`res/layout/widget_tracker_*.xml`, `widget_prayer_*.xml`), for the reasons below.
- **Istiqamah Tracker** (2x2, resizable). Narrow sizes show the progress ring. From 240dp wide it adds the tasks still to do, as many as fit the height (up to the 10 rows in the layout); when some don't fit, the last row says how many more. Tapping a task sends `ACTION_COMPLETE_TASK` to `TrackerWidgetReceiver`, which marks it complete. Tapping elsewhere opens the Tracker tab.
- **Quick Surahs** (4x2). It shows up to three surahs as square cards, each opening in the reader. The choice is kept per widget in Glance state. `QuickSurahConfigureActivity` changes it, and the launcher opens that activity from the widget's Settings or Customise option. Choosing is optional when adding the widget. `QuickSurahCatalog` bundles every surah's names, so the widget works offline.
- **Prayer Times** (2x2, resizable). The next prayer and a countdown over its sky; from 240dp wide the day's five too. The countdown is a `Chronometer`, which ticks by itself. `WidgetRefresher` sets an alarm for when the next prayer begins or the day changes; without exact alarms it can be up to 10 minutes late, when the countdown shows below zero. RemoteViews allows few views (no `Space`), and the `widget_prayer_sky_*` colours match `Prayer.skyColors`.
- Widgets run in the app's process, so they read and write the same `TaskManager` as the app: no shared files or snapshots. `TrackerWidgetReceiver` runs on the main thread, where `TaskManager` lives.
- `TaskManager.onDataSaved` tells `WidgetRefresher` about every save, from the app or a widget. Bursts of saves cause one redraw.
- `TrackerWidgetRenderer` is the Tracker widget's only drawing path: it builds the RemoteViews for every size the launcher reports (one layout per size on Android 12+) and hands them to `AppWidgetManager`, synchronously on the main thread. The receiver (placement, the periodic update, resizing, folding), tracker saves, the picker preview and the Widget Guide all go through it, and a tick is saved and redrawn before the tap's broadcast ends. The app also redraws placed widgets at launch.
- Why not Glance for the Tracker: Glance redraws through a WorkManager job, which on a Samsung foldable stopped running after unfolding (ticks were saved, the widget never changed until a reboot). Drawing the widget directly while Glance also drew it made Samsung's launcher merge the two and show the widget twice. Keep one drawing path, and don't add Glance back to this widget.
- The app only moves to a new tracker day when asked. `TrackerWidgetReceiver` asks before drawing on each update. `WidgetRefresher` also sets an inexact alarm for within 10 minutes of the next day start, so the widget resets even when the app isn't running.
- RemoteViews can't use custom fonts or draw arcs. `WidgetStyle` draws the progress ring and the surah-name calligraphy into bitmaps, and the widgets tint them. The Tracker layouts take their colours from `widget_*` resources, with dark-mode values in `values-night`.
- Picker previews:
  - Android 15+: generated from the widget code (`TrackerWidgetRenderer` from sample data; Quick Surahs' `providePreview`). `WidgetRefresher` republishes them at launch when Android has none, for example after an update. The system rate-limits this.
  - Older versions: the static `widget_preview_*` images in `drawable-nodpi`.
- The Widget Guide (Settings › Widgets) draws the real widgets (`TrackerWidgetRenderer`, and `GlanceRemoteViews` for Quick Surahs), using the user's data. It can ask the launcher to add one (`requestPinAppWidget`).

## Prayer times

`PrayerTimesService` (Aladhan, `api.aladhan.com`), `ESolatService` (JAKIM, `www.e-solat.gov.my`) and `HostedTimetableService` (MUIS and Kemenag, `hidayah.hasifofficial.com`) go through `ApiClient`. `PrayerTimetableLoader` picks between them and `PrayerTimesManager` owns the rest. It follows the iOS app; keep the two in step (`JakimZones.json` and `KemenagCities.json` are the same files).

- **Source.** Three countries get their authority's official times (`PrayerAuthority`), with Automatic or that authority's method chosen: Malaysia from JAKIM's e-Solat for the place's `JakimZone`, Singapore from MUIS's yearly timetable, and Indonesia from Kemenag's timetable for the place's `KemenagCity`. Aladhan fills days the official source is missing and the Hanafi Asr, and stands in when it can't be reached (asked again after an hour, also when few official days are left), with the authority's method (11 for MUIS, 20 for Kemenag). A method chosen outside its country, and everywhere else, is Aladhan. The official sources answer a calendar year at a time, so a run over new year is two requests. e-Solat's month names are Malay.
- **MUIS and Kemenag** have no API, so the app's server keeps their times as static JSON, one file per year: `/prayer/v1/sg/{year}.json`, and `/prayer/v1/id/{year}/{cityId}.json` for each of Kemenag's 517 cities and regencies. They live in the hidayah-app-landing-page repo, made each year by its `scripts/prayer_sg.py` and `scripts/prayer_id.py`; its README has the steps. A year that isn't up yet answers 404, which counts as missing days, and doesn't stop the other year of a run loading. `v1` is the file format (`HostedTimetableResponse.SUPPORTED_FORMAT`); a new format goes in a new folder so older builds keep theirs.
- **Zones and cities.** Neither JAKIM nor Kemenag publishes boundaries, so `JakimZone.nearest` goes by the nearest of a table of towns, and `KemenagCity.nearest` by the nearest city or regency seat. Beside a border that can be the neighbour, a minute or two apart. JAKIM's zones (`JakimZoneList`: names, towns and reassigned codes) come from the server's `/prayer/v1/my/zones.json`, asked for at most every 6 hours in Malaysia, with a bundled copy in `src/main/resources/JakimZones.json` (the iOS file); the later `updatedAt` wins. When JAKIM gives codes to other areas, as in Selangor and Sarawak (SWK08 went from Kuching to Sibu), the list's `version` goes up and its `replacements` move the chosen zone; times saved for a reassigned code are dropped. The landing-page repo's README has the steps. The user can choose the zone or city in Settings (the city list has a search field). With official times the zone's districts or the city show as the location (`PrayerSchedule.locationName`); notifications keep the short place name. The cities are bundled as `src/main/resources/KemenagCities.json`, a copy of the server's `/prayer/v1/id/cities.json` (and of the iOS file); copy it again when Kemenag adds a regency.
- **Source link.** The footer names the shown day's source, green and underlined, and tapping it opens the authority's page (`PrayerTimesSource.website`).
- **Setup.** Until `PrayerSettings.hasCompletedSetup`, the Prayer Times screen shows `PrayerSetupDialog` full screen over it: notifications on or off (asking for `POST_NOTIFICATIONS` on Android 13+), the azan, the wording, and whether Israk and Dhuha show (and notify). Azan and wording are skipped when notifications are off. Each choice saves as it is made. It can't be dismissed; Back goes back a step. Settings saved before it existed have no flag, so people who update see the setup once, with their choices already picked, and land on their times; new users go on to choosing a place. It follows the iOS `PrayerSetupView`.
- **Place.** Nothing is located or downloaded until the user taps Use My Location or picks a city. Coordinates are rounded to about a kilometre before they are sent. With an automatic place, each return to the foreground follows the device once it has moved 5 km. Only the approximate location permission is asked for.
- **City search** uses the platform `Geocoder`, which needs a full name (no suggestions while typing) and gives no time zones. A country with one zone has only one answer; for the others the zone is looked up from Aladhan, and if that fails guessed from the longitude.
- **Timetable.** 45 days are downloaded at a time and kept as `prayerTimetable` (device-only), tagged with the `Basis` (place, method, Asr and high latitude choices) they answer. It downloads again when the basis changes, fewer than 14 days are left or it is a week old. Days whose times don't follow one another, as Aladhan answers near the poles, are dropped. `PrayerRefreshJob` refreshes it twice a day in the background.
- **JAKIM from Aladhan** is asked for as a custom method with Fajr at 18°, its angle since 2019; Aladhan's own JAKIM method still uses 20°. Automatic in Malaysia counts as JAKIM.
- **Israk and Dhuha** aren't in Aladhan, and e-Solat and Kemenag have only Dhuha. Otherwise they are 15 and 25 minutes after sunrise (Federal Territories Mufti; JAKIM timetables), can be adjusted, and only notify when turned on.
- **Hidden times.** Sunrise, Israk and Dhuha can be hidden; a hidden time doesn't notify but still counts when finding the time of day.
- **Adjustments** are applied on the device, so changing one needs no download.
- **Notifications.** `PrayerNotificationScheduler` only ever sets alarms for the next notification, and remembers when that is, so one is neither lost nor posted twice. Alarms are exact when the user allows it, which Prayer Times and its notification settings offer; otherwise Android may be several minutes late.
- **Sounds.** Android takes a notification's sound from its channel, so `prayer`, `prayer_silent` and each azan recording have their own. `res/raw` has the opening of six recordings from [aladhan.com](https://aladhan.com/download-adhans). `AzanSound` explains how to add one.
- **Wording.** `PrayerMessageTone` words notifications and early reminders. Gentle and Encouraging have a line per prayer, so a new notifying time needs strings for both.
- **Scene.** `PrayerSceneArt` draws the prayer illustration in code from the same shapes as the PNGs: one mosque, with each time of day a `PrayerSceneStyle` (sun and moon, sky and mosque colours, stars, clouds). A fractional phase blends two neighbouring times, so when the next prayer changes `rememberPrayerScenePhase` animates the sun across the sky, always forward (Isha to Fajr carries on through the night). The Home card, the Prayer Times hero card, their blurred backgrounds and the prayer rows use it; the hero card plays the day from Fajr once per visit. Animations turned off skip straight there. The widget and settings keep the PNGs. It follows the iOS `PrayerScene.swift`; keep the two in step.
- **Rakaat.** `RakaatSuggestion` chooses the latest of the five prayers to have begun (Fajr until Dhuhr) until the user makes their own choice in that prayer's time; a suggestion isn't remembered as the user's choice.
- **Flag.** `isPrayerTimeEnabled` in the config, off until it says otherwise. Turning it off empties the widget and clears the alarms, and keeps the settings.

## Haid & Nifas
A woman logs haid (period) and nifas (postpartum bleeding) so that Ramadan days missed can be added to Qada Fasting, she is reminded of ghusl when one ends, she sees when a period falls outside her madhab's limits, and roughly when the next haid is due. An ibadah aid, not a health app: no symptoms or fertile windows. It follows the iOS app (`Core/Haid`, `Features/Haid`); keep the two in step, including `HaidRules`' table and the `haid_` strings.
- **A regular feature.** Listed in Explore and can be pinned to Home, like the others. `isHaidTrackerEnabled` turns it on remotely (default off, so it stays hidden until the config sets it); turning it off keeps every period.
- **Discreet.** Not on widgets, no deep link, no notifications. Stored only in Room; never logged or sent to Crashlytics.
- **Data.** `HaidPeriod`: kind, first day, last day (null while ongoing), the Ramadans whose Qada offer she answered, and whether the ghusl card was dismissed. "Bleeding came back" (`reopenLatest`) reopens the latest period while within the madhab maximum, so a stop and restart stays one period.
- **Madhab.** Chosen in the first-time setup sheet (`Storage.Key.haidMadhab`, Shafi'i by default) and changed from the privacy line. It only decides which notices show; the app never decides a ruling.
- **Estimate.** `HaidEstimator` averages the last 6 start-to-start gaps (21–45 days only) after at least 2 haid, shows a ± 2 day window (± 4 when cycles vary by over a week), never before the minimum purity after the last one, and pauses after nifas until 2 haid are logged again. While a haid is ongoing, `expectedEnd` is its usual last day. Once the window passes with no haid logged, `daysLate` counts the days and the card shows a gentle late note.
- **Cycle stats.** `HaidEstimator.cycleStats` (which `estimate` builds on) gives the average cycle and haid length from the haid since the last nifas, and from two cycles the shortest and longest and whether they vary by over a week. The "Your cycle" card shows them under the estimate.
- **Qada.** When a period that overlaps Ramadan has ended (or that Ramadan is over), the screen offers to add those days to `QadaFastingManager`; the number is editable and she can skip. Either answer is saved on the period so it is never offered twice. `HaidViewModel` hides the offers while the config turns Qada Fasting off; they come back unanswered once it is on.
- **Screens.** `HaidScreen` (status, guidance, notices, the ghusl reminder in the theme green with an info sheet on how to do ghusl, Qada offers, estimate, cycle stats, history), the start, end and period editor forms (`HaidFormScreens`), and `HaidCalendarScreen`. Section titles sit above their cards (`HaidSection`), like Qada Fasting. In `HaidCalendarScreen`, haid and nifas days filled, the expected window dashed, Ramadan outlined; tapping a day starts or ends a period there, logs a past one or edits it.

## Bundled content

- `assets/mathurat/sughra.json` and `kubra.json` — Al-Mathurat Sughra and the longer Kubra from the JAKIM booklet, the same files as iOS: each entry's Arabic, title and translation, repeat count, and whether it is read in the morning, evening or both. A title or translation is one text per language (`ms`, `en`, `id`) or a single text for all; a missing or blank one falls back to Malay. Sughra uses Kubra's text for its readings but keeps its own reading numbers and repeat counts, so `mathurat/<order>` links shared before Kubra still open the same reading.
- Al-Mathurat's header has an edition picker (`MathuratEdition`, Sughra by default, kept under `mathuratEdition`) and a translation picker (`MathuratLanguage`: English by default, Malay or Indonesian, kept under `mathuratTranslationLanguage`). Morning runs from Fajr until Asr and evening from Asr until the next Fajr, by the prayer times while Prayer Times is on and has the day; otherwise evening starts at 15:00 (`MathuratTime.current`). `MathuratViewModel` keeps counts and read progress apart for each edition and session; Search lists the chosen edition in the chosen translation.
- `assets/hisnulmuslim/hisn.json` — Hisnul Muslim, the same file as iOS: chapters in book order, each with its title in English, Malay, Indonesian and Arabic, and its du'as with the Arabic, a translation and the narration reference in each language. A missing or blank translation falls back to English. The Arabic is the book's, letter and haraka as printed; Quran passages are in Uthmani script inside ﴿ ﴾, starting and ending where the book's quotation does, each verse ending in its number, which the verse font (`AppFonts.uthmanicDouri`) draws in a verse circle as in Al-Mathurat. Outside them numbers use plain digits.
- `assets/mushaf/` — `pages.json`, which maps surahs, ayahs, juz and quarter hizb to the 1421 Madani print's pages, and `tajweed-lines.json`, the words on each of every page's lines.
- `assets/mushaf/tajweed/` — the 604 page fonts (each word of a page is one glyph in its font, COLRv0 with tajweed and plain colour palettes), raw deflate, stored uncompressed in the APK (`noCompress`). `scripts/mushaf_tajweed.py` rebuilds these and both JSON files; they are the iOS app's files. `MushafTajweedPageText` sets a page line by line: full lines stretch to the width like print, a surah's short last line is centred, surah titles are drawn as gold bands. Android draws COLRv0 colour layers; where it can't, each word's plain outline shows in the text colour.
- `res/drawable-nodpi/` and `res/drawable-night-nodpi/` — illustrations, with dark versions where they differ.

## Localization

The app ships in English (`values`, the default), Bahasa Melayu (`values-ms`), Simplified Chinese (`values-b+zh+Hans`), Tamil (`values-ta`) and Bahasa Indonesia (`values-in`, Android's folder name for `id`), like iOS, so Malay, Chinese and Indian Malaysians can each use their own language. Traditional Chinese has no strings and falls back to English (`AppLocale` does the same). It follows the device language, or the per-app language in Settings › Apps › Hidayah › Language on Android 13 and later (`generateLocaleConfig` builds the list from the `values-` folders and `res/resources.properties`); any other language falls back to English. On Android 13 and later, Settings › General › Language picks it in the app too (`AppLanguageStore`): it writes the same per-app language through `LocaleManager`, using the tags the locale config lists, so the app and Android's Settings agree, and Android applies it straight away. Earlier versions have no per-app language, so the row is hidden there and the app follows the device.

- UI strings live in `res/values/strings*.xml`: `strings.xml` holds the shared app strings, and `strings_<area>.xml` the strings added for a feature area. Each translated `values-` folder has a file of the same name for each.
- Keys match the iOS `Localizable.strings` keys, so a translation can be copied across when the English is the same. Android-only wording (phone rather than iPhone, Android widget steps, notification channels) has its own translation.
- Every string added to `values` must also be added to `values-ms`, `values-b+zh+Hans`, `values-ta` and `values-in`, with the same format specifiers (positional `%1$d` where the order changes). Malay, Indonesian and Chinese have no plural forms, so their `<plurals>` need only `other`; Tamil has `one` and `other`. Keep Malay to Malaysian usage (Subuh, Zohor, Isyak, solat, Kiblat, Tetapan) and Indonesian to Indonesian usage (Zuhur, Magrib, Isya, salat, Kakbah, Pengaturan).
- Chinese and Tamil follow the words Malaysian Chinese and Tamil Muslims use, from the same glossary as iOS. Chinese: 真主, 古兰经, 章 (surah), 节 (ayah), 礼拜, 晨礼, 晌礼, 晡礼, 昏礼, 宵礼, 朝向 (Qibla), 祈祷词 (du'a), 赞念 (dhikr), 念珠 (tasbih), 斋戒, 斋月, 补斋 (Qada fasting), 拜 (rakaat), with full-width punctuation and 手机 for phone. Tamil: அல்லாஹ், குர்ஆன், சூரா, வசனம், தொழுகை, சுப்ஹ், லுஹர், அஸர், மஃரிப், இஷா, கிப்லா, துஆ, திக்ர், தஸ்பீஹ், நோன்பு, ரமழான், களா, ரக்அத், and கைப்பேசி for phone. Keep Hidayah, Al-Mathurat, Hisnul Muslim, Istiqamah, surah and reciter names in Latin letters; Tamil joins case endings with a hyphen (`Hidayah-வில்`).
- A new language needs its `values-` folder (the locale config picks it up), a case in `AppLanguage` named in its own script, and its code in `AppLocale.translatedLanguages`.
- When text must match the language the strings are shown in, use `AppLocale.current()` (`shared/services/AppLocale.kt`), not `Locale.getDefault()` or a fixed `Locale.ENGLISH`. Hijri dates on Home, Prayer Times, the tracker and the Haid & Nifas summary use it (the Haid & Nifas calendar still formats with the device locale, as on iOS).
- Website links go through `AppLinks.websiteUrl(path)`, which opens the `/ms/`, `/zh/`, `/ta/` or `/id/` page for those languages (the website's Chinese folder is `zh`, not `zh-Hans`). Those pages live in the landing-page repo; a language's pages must be live before a build that links to them ships.
- Known gaps: the default tracker tasks are saved as English names, so they stay English in every language, and text from the Quran API (surah meanings, translations) is not localized by the app. Hisnul Muslim's du'as have English, Malay and Indonesian translations only, so Chinese and Tamil show English (`hisn_default_language`).
- Use feature-prefixed keys (`setting_`, `tracker_`, `tasbih_`, `mathurat_`, `hisn_`, `qibla_`, `rakaat_`, `prayer_`, `qada_`, `haid_`, `whats_new_`, `widget_`).
- Strings with more than one argument use positional formats (`%1$s`, `%2$d`).
- Map dynamic keys with an explicit `when` to `R.string.*`, never `getIdentifier`, so unused-resource shrinking and lint keep working.
- Arabic Quran/dhikr content, user-created names and numeric values are data, not UI chrome.
- Localize default category names when they are shown, not when they are saved. Day records keep the raw default name, so look default names up from the category ID (`DefaultCategory.fromCategoryId`).

## Threading

- UI state, the tracker domain and navigation are main-thread only: `TaskManager`, `AppRouter`, `SurahCatalog` and every view model's state.
- `TrackerWidgetReceiver` and `TrackerWidgetRenderer` run on the main thread. Glance callbacks (`provideGlance`, for Quick Surahs) run on background threads and switch to `Dispatchers.Main` for `TaskManager`.
- Networking and content loading run on `Dispatchers.IO` inside `suspend` functions or `withContext`.
- Database work runs on `HidayahStore`'s single background thread (see Persistence).
- Sensor callbacks are registered and unregistered with the screen's lifecycle.

## Dependency injection

There is no DI framework. `AppContainer` is the composition root: it constructs every service once and passes dependencies through constructors. Screens get the container from `LocalAppContainer` and hand services to their view models' constructors. New types take their dependencies through their constructor rather than reaching for the container.

## Privacy and permissions

| Permission | Why |
|---|---|
| `INTERNET` | Surah text, translations and recitation audio from api.alquran.cloud; prayer times from api.aladhan.com and www.e-solat.gov.my |
| `POST_NOTIFICATIONS` | Al-Kahf and Istiqamah reminders, and the azan (asked at launch on Android 13+ until granted; Android stops showing the prompt after two refusals) |
| `RECEIVE_BOOT_COMPLETED` | Restore reminder schedules after a reboot |
| `ACCESS_COARSE_LOCATION`, `ACCESS_FINE_LOCATION` | Qibla direction (asked when Qibla opens) and nearby prayer times (approximate; asked by Use My Location). Coordinates to about a kilometre go to Aladhan; declare *Approximate location* in the Data safety form |
| `SCHEDULE_EXACT_ALARM` | The azan on time (off by default on Android 14+; the app offers to open the setting) |
| `VIBRATE` | Haptic feedback |
| `CAMERA` | Qibla in AR only (asked when it opens). Frames are processed on the device by ARCore and never leave it |

The app has no analytics or tracking. It uses Firebase Crashlytics to report crashes, and one handled error: the database failing to open (`CrashReporting.record`). Reports carry the stack trace, device model, Android version and a random installation ID, and nothing the user typed or saved. Declare them under *Crash logs* and *Diagnostics* in the Play Console's Data safety form.

Crashlytics needs `app/google-services.json` from the Firebase console, which is not committed. Without it the Firebase Gradle plugins are skipped, debug builds report nothing (`CrashReporting` does nothing rather than throwing), and release builds stop with an error.

- Every build reports, debug included, so crashes from tester APKs arrive too.
- A crash is saved on the device and sent straight away through Google DataTransport, or on the next launch if the app could not send it. The dashboard can take several minutes to show a new issue, and longer to update the crash-free percentage.
- Release builds are shrunk with R8; `uploadCrashlyticsMappingFileRelease` uploads the mapping file so release stack traces show real names. Keep that task in the release build.
- Firebase brings in an old AndroidX Fragment (1.1), so `app/build.gradle.kts` adds Fragment directly: `registerForActivityResult` in `MainActivity` needs 1.3 or newer, and lint fails release builds otherwise.

## Adding a feature

1. Create `features/<feature>`.
2. Add the screen and a paired view model when it has state or derived data.
3. Put feature-only composables in `features/<feature>/components`.
4. Put cross-feature UI in `shared/ui`.
5. Add a route to `AppRoute` (or `SettingsRoute`) and an `entry<...>` in `RootScreen`; pass navigation as callbacks.
6. Inject services from `AppContainer` into the view model's constructor.
7. Add strings under the feature prefix, in `strings_<feature>.xml` if they are new, and translate them in `values-ms`, `values-b+zh+Hans`, `values-ta` and `values-in`.
8. If the feature stores user data, add Room entities following Schema versioning; small flags go in `Storage.Key`.
9. If it is a main feature, add its `AppFeature` entry and its routes in `AppRoute.feature`.
10. If it needs a new permission, declare it in the manifest and add it to Privacy and permissions.
11. Check it on a phone and a tablet, in light and dark theme.
