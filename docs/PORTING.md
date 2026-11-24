# Porting guide (iOS → Android)

The Android app is a port of `/Users/mohammadhasifafiq/hidayah-app-ios` (read its `ARCHITECTURE.md`).
Same feature-based MVVM layering; Kotlin + Jetpack Compose + Material 3. No unit tests, no widget,
no watch app, no Firebase.

## Layout

```
app/src/main/java/com/hasifofficial/hidayah/
  app/        AppContainer (composition root), navigation/ (AppRouter, AppRoute, DeeplinkManager), root/RootScreen
  core/       models, networking, persistence (Storage = SharedPreferences, HidayahStore = Room database), tracker, notifications
  features/   one package per iOS feature folder (home, explore, quran.list, quran.detail, quran.mushaf, ...)
  shared/     ui/theme (HidayahTheme, AppColors, AppFonts), ui/components, services (AppHaptics)
```

iOS folder → Android package: `Features/Quran/List/SurahListView.swift` → `features/quran/list/SurahListScreen.kt`.
Feature-only components go in `features/<feature>/components/`. Cross-feature UI in `shared/ui/...`.

## MVVM rules (same as iOS)

- **Screen** (`XxxScreen` composable): layout, state reads, animations, navigation callbacks only.
- **ViewModel** (`XxxViewModel : androidx.lifecycle.ViewModel`): state, derived data, validation,
  formatting, actions. Dependencies come through the constructor (never construct services inside).
- Expose state the way iOS `@Observable` does: `var x by mutableStateOf(...); private set`
  (or `mutableStateListOf`). Use `viewModelScope.launch` for async work.
- Get dependencies from `LocalAppContainer.current` in the screen and pass them in:
  `val vm = viewModel { SurahDetailViewModel(container.surahService, ...) }` — scoped to the nav entry.
- State iOS keeps in `RootView` `@State` (survives tab switches: SurahListViewModel,
  BookmarkListViewModel, SearchViewModel, MathuratViewModel, TasbihViewModel, QiblaViewModel,
  HomeReflectionModel) uses `sharedViewModel { ... }` (shared/ui/components/ViewModels.kt).
- Errors iOS reports via `onError` → `router.errorMessage = context.getString(...)`.
- `TaskManager` (core/tracker) is the tracker facade, held by AppContainer; its properties are
  Compose state, so reading them in composition recomposes. iOS mutated `taskManager.tasks`
  directly in places; on Android call a TaskManager method (add one if missing, in the same style).

## Mapping cheatsheet

| iOS | Android |
|---|---|
| `NSLocalizedString("key")` | `stringResource(R.string.key)` / `context.getString(R.string.key)` — all iOS keys already exist in `res/values/strings.xml` with the same names (`%@` → `%1$s`, `%d` → `%1$d`). New Android-only strings go in `res/values/strings_<feature>.xml`. |
| Dynamic keys `"x_\(value)"` | an explicit `when` mapping to `R.string.*` (no `getIdentifier`) |
| `Color.lightGreen` etc. | `AppColors.current.lightGreen` (`appBackground`, `backgroundGray`, `sheetBackground`, `title`, `textGray`, `placeholderGray`, `mushafGold`) |
| `.font(.amiriBold(size:))` etc. | `AppFonts.amiri` / `kitab` / `uthmanicDouri` / `surahName` + `AppFonts.surahNameLigature(n)` |
| SF Symbol `Image(systemName:)` | `Icon(SymbolIcon.vector("name"), ...)` — add missing names to `SymbolIcon` |
| Asset images | `R.drawable.illustration_*`, `hidayah_logo`, `tasbih_icon`, `tasbih_icon_fill`; `IllustrationImage` |
| `AppGradientBackground()` | `AppGradientBackground { ... }` |
| `NavigationStack` toolbar | `Scaffold(topBar = { AppTopBar(title, onBack, actions = { SettingsButton(onOpenSettings) }) })`, `containerColor = Color.Transparent` over `AppGradientBackground` |
| `.sheet` | `ModalBottomSheet` (or a `Dialog` for full screens) |
| `.alert` / `confirmationDialog` | `AlertDialog` |
| `List` | `LazyColumn` |
| SwiftData via `HidayahStore` | `container.store` — a Room database (`core/persistence/database/`); same API as iOS |
| `UserDefaults` via `Storage` | `container.storage` (`Storage.Key` mirrors iOS `StorageKey`) |
| `AppHaptics.tap()` | `AppHaptics.tap(LocalView.current)` |
| `horizontalSizeClass == .regular` | `isWideLayout` / `gridColumns` / `ContentWidth { }` (shared/ui/components/Layout.kt) |
| `Bundle` resources | `context.assets` — `mushaf/page001.png…page604.png`, `mushaf/pages.json`, `mathurat/sughra.json` |

## Phone and tablet

Every screen must work from 360dp phones to 1280dp tablets in both orientations: constrain reading
text with `ContentWidth`, use multi-column grids (`gridColumns`) for card lists on wide screens,
and never assume a fixed screen size. Support light and dark theme.

## Persistence

- **Room** (`core/persistence/database/HidayahDatabase.kt`) holds user data: tracker tasks,
  custom categories, day records and bookmarks, in tables matching the iOS SwiftData models.
  Day records keep their counts in columns and the full task list as JSON, so startup loads
  only the counts and a day's tasks load when it is opened.
- **SharedPreferences** (`Storage`) holds small preferences and flags, like iOS `UserDefaults`.
- `HidayahStore` runs all database work in order on one background thread; reads wait for it,
  writes are queued, and the database is never touched on the main thread.
- User data is never silently replaced: if the database cannot open, the store runs in memory,
  the user is told, and the file on disk is left alone.
- The first builds kept data in `files/store/tracker.json` and `bookmarks.json`. They are
  imported into an empty database once and kept as `*.imported` backups.

### Changing the schema

Every schema version is exported to `app/schemas/` and committed. Before changing an entity:

1. Bump `HidayahDatabase.VERSION`.
2. Build, so Room exports the new schema JSON; commit it.
3. Add a `Migration` (or `AutoMigration`) from the previous version to the database builder.

Changing an entity without a new version makes existing databases fail to open.

## Building

```
export JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home"
./gradlew :app:assembleDebug -q
```
