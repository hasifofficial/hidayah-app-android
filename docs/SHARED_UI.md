# Shared UI and services (already ported — reuse, don't duplicate)

Icon params are SF Symbol strings resolved through `SymbolIcon`. Read the source for details.

## shared.ui.reader
- `NumberSealBadge(number, modifier, size = 32.dp, fontSize = 13.sp, color = lightGreen)`
- `ReaderCircleButton(icon, isActive, contentDescription, onClick, modifier)` / content-lambda overload; `ReaderCircleIcon(systemName)`
- `ReaderSelectionButton(icon, title, onClick, modifier)`
- `ReaderHeaderCard(icon, label, title, modifier, illustration: Int? = null, outerPadding, content: ColumnScope.() -> Unit = {})`
- `ReaderTextBlock(arabic, arabicFontSize: Float, modifier, latin = null, translation = null, translationIsRTL = false, numberFontFamily = null)`
- `ReaderRowDivider()`, `arabicTextStyle(fontSize, fontFamily = AppFonts.kitab)`, `styledArabic(arabic, numberFont)`

## shared.ui.forms
- `AppFormHeader(icon, title, subtitle)`, `AppFormCard(title) { }`, `AppTextField(label, placeholder, value, onValueChange, focusesOnAppear = false, ...)`
- `AppCategoryMenu(label, placeholder, categories: List<Category>, selection, onSelect)`, `AppIconPicker(selection, onSelect, icons = SymbolIcon.categoryChoices, columns = 5)`
- `AppPrimaryButton(title, icon, isEnabled, onClick)`, `AppDestructiveButton(title, icon, onClick)`
- `ItemSelector<T>(title, value, item)`, `SelectionView(...)`, `SelectionSheet(title, items, selectedValue, onSelect, onDismiss)`
- `ReadingPreferences` (Compose state, persisted): `arabicFontSize`, `showTranslation`, `readingMode: QuranReadingMode`, `mushafShowsSpread`, `mushafScrollsVertically`, `reset()`; get it with `rememberReadingPreferences()` or `ReadingPreferences.from(storage)`
- `ReadingSettingsSheet(onDismiss, showsReadingMode = false)`, `ReadingSettingsContent(preferences, showsReadingMode)`, `SegmentedPicker(options, selectedIndex, onSelect)`
- `QuranReadingMode` lives in `core.models.quran` (LIST, MUSHAF; `fromRawValue`)

## shared.ui.cards / components / loading / modifiers
- `FeatureCard(icon, title, subtitle, onClick, modifier, assetIcon = null, illustration = null)`, `FeatureIcon(systemName, size, assetIcon = null)`
- `SettingsActionRow(icon, title, onClick, value = null, showsDisclosure = true, enabled, titleColor)`, `SettingsToggleRow(icon, title, checked, onCheckedChange)`, `SettingsSectionHeader(title, topPadding = 24.dp)`, `SettingsRowIcon(icon, tint)`
- `ShimmerBar(modifier)`, `ListRowPlaceholder()`; `Modifier.loadAnimation(delayMillis = 0)`, `rememberReduceMotion()`
- `AppGradientBackground { }`, `IllustrationImage(res, size)`, `Illustration.*`, `LevelColor.forLevel(n)`, `AppTopBar`, `SettingsButton`, `ContentWidth`, `isWideLayout`, `gridColumns`, `sharedViewModel { }`

## shared.services
- `openUrl(context, url)`, `sendFeedbackEmail(context, subject)`, `AppLinks.*`
- `QuranEditions`: `recitationId(storage)`, `translationId(storage)`, `selectedRecitation/Translation(storage)`, `languageName(code, unknown)` — use these, not raw Storage keys
- `reflection/TrackerReflection.kt`: `TrackerSnapshot`, `HomeReflectionModel` (Android: message always null → built-in sentence)
- `AppHaptics.tap/impact/selection/success(view)`

## Already ported features
- `features.quran.mushaf.MushafScreen(surahNumber, ayahNumber, onBack, onOpenReadingSettings, modifier)` — the Mushaf reader
- `features.settings.*`, `features.home.HomeShortcuts` (`rememberHomeShortcuts(storage)`)

## Feature APIs for Home and Search
- Quran (`features.quran.*`): `rememberSurahListViewModel()` (surahs, isLoading, quickAccessSurahs, loadIfNeeded(), refresh(), surah(n)), `rememberBookmarkListViewModel()` (bookmarks: List<BookmarkedSurah>, loadIfNeeded() each appearance, refresh()), `BookmarkedSurah(surah, bookmark)`, components: `SurahListRowView(surah, onClick)` / title-based overload, `surahListSubtitle(surah)`, `QuickAccessSurahCard(surah, onClick, detail, illustration, width = 142.dp)`, `QuickAccessSurahNumbers`, `QuranEmptyState(title, description, illustration)`, `QuranListLoadingState()`
- Mathurat (`core.mathurat`, `features.mathurat`): `rememberMathuratViewModel()`, `AssetMathuratLoader(context).entries(MathuratTime.current())`, `MathuratEntry`, `MathuratEntry.displayTitle(context)`, `MathuratTime` (MORNING/EVENING, titleRes, labelRes, icon, illustration, current())
- Tasbih: `rememberTasbihViewModel()`
- Tracker (`features.tracker.components`): `TrackerHomeProgressRing(completed, total)`, `TrackerLevelPill(level)`, `TrackerSummaryCard(taskManager, onSelectLevel)`, `TrackerRing(...)`, `TrackerStatTile(...)`, `TrackerProgressBar(...)`, `Modifier.trackerHeroCard(...)`, `Modifier.trackerCard(...)`, `TrackerDateText.gregorian/islamic(...)`
- Home shortcuts (`features.home`): `HomeShortcuts`, `rememberHomeShortcuts(storage)`
