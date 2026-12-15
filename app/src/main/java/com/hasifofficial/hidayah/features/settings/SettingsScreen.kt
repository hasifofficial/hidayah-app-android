package com.hasifofficial.hidayah.features.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import com.hasifofficial.hidayah.shared.ui.forms.ItemSelector
import com.hasifofficial.hidayah.core.models.AppAppearance
import com.hasifofficial.hidayah.core.models.AppLanguageStore
import com.hasifofficial.hidayah.core.models.AppLanguage
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.hasifofficial.hidayah.BuildConfig
import com.hasifofficial.hidayah.R
import com.hasifofficial.hidayah.app.LocalAppContainer
import com.hasifofficial.hidayah.app.root.WhatsNewDialog
import com.hasifofficial.hidayah.core.featureflags.LocalFeatureAvailability
import com.hasifofficial.hidayah.features.explore.AppFeature
import com.hasifofficial.hidayah.features.whatsnew.LocalWhatsNewRelease
import com.hasifofficial.hidayah.shared.services.AppLinks
import com.hasifofficial.hidayah.shared.services.QuranEditions
import com.hasifofficial.hidayah.shared.services.openUrl
import com.hasifofficial.hidayah.shared.services.sendFeedbackEmail
import com.hasifofficial.hidayah.shared.ui.components.SettingsActionRow
import com.hasifofficial.hidayah.shared.ui.components.SettingsSectionHeader
import com.hasifofficial.hidayah.shared.ui.components.SettingsToggleRow
import com.hasifofficial.hidayah.shared.ui.components.SymbolIcon
import com.hasifofficial.hidayah.shared.ui.forms.ReadingSettingsSheet
import com.hasifofficial.hidayah.shared.ui.forms.SelectionSheet
import com.hasifofficial.hidayah.shared.ui.theme.AppColors

@Composable
private fun AppLanguage.title(): String = nativeName ?: stringResource(R.string.setting_language_system)

/**
 * Settings, with its own back stack. Shown full
 * screen in a Dialog by `RootScreen`, so it draws its own opaque background and insets.
 * Android leaves out the App Store row.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    onOpenTrackerSettings: () -> Unit, onOpenHomeShortcuts: () -> Unit, onOpenWidgetGuide: () -> Unit, onOpenPrayerSettings: () -> Unit,
    onClose: () -> Unit,
) {
    val container = LocalAppContainer.current
    val context = LocalContext.current
    val unknownLanguage = stringResource(R.string.quran_language_unknown)
    val viewModel = viewModel {
        SettingsViewModel(
            surahService = container.surahService,
            storage = container.storage,
            languageName = { QuranEditions.languageName(it, unknownLanguage) },
            scheduleKahfReminder = container::scheduleKahfReminder,
            syncDailyCheer = container.trackerScheduler::syncDailyCheer,
            onError = { container.router.errorMessage = context.getString(it) },
            versionName = BuildConfig.VERSION_NAME,
            versionCode = BuildConfig.VERSION_CODE,
        )
    }
    val colors = AppColors.current
    val availability = LocalFeatureAvailability.current
    val whatsNewRelease = LocalWhatsNewRelease.current

    var activeSelection by rememberSaveable { mutableStateOf<SettingsSelection?>(null) }
    var showingReadingSettings by rememberSaveable { mutableStateOf(false) }
    var showingWhatsNew by rememberSaveable { mutableStateOf(false) }
    var showingAppearanceSelection by rememberSaveable { mutableStateOf(false) }
    var appearance by remember { mutableStateOf(AppAppearance.stored(container.storage)) }
    var showingLanguageSelection by rememberSaveable { mutableStateOf(false) }
    // Android 13 and later keep a language for each app; earlier versions follow the device.
    val languageStore = remember { if (AppLanguageStore.isAvailable) AppLanguageStore(context) else null }

    LaunchedEffect(Unit) { viewModel.loadEditionsIfNeeded() }

    Scaffold(
        containerColor = colors.sheetBackground,
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text(stringResource(R.string.setting_header_title), fontWeight = FontWeight.SemiBold) },
                navigationIcon = {
                    IconButton(onClick = onClose) {
                        Icon(SymbolIcon.vector("xmark"), contentDescription = stringResource(R.string.common_close), tint = colors.textGray)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = colors.sheetBackground,
                    scrolledContainerColor = colors.sheetBackground,
                ),
            )
        },
        bottomBar = {
            Text(
                stringResource(R.string.setting_app_verison, viewModel.versionName, viewModel.versionCode.toString()),
                fontSize = 14.sp,
                color = colors.textGray,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .background(colors.sheetBackground)
                    .navigationBarsPadding()
                    .padding(vertical = 16.dp),
            )
        },
    ) { padding ->
        Box(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .consumeWindowInsets(padding)
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal)),
            contentAlignment = Alignment.TopCenter,
        ) {
            LazyColumn(
                modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth(),
                contentPadding = PaddingValues(bottom = 8.dp),
            ) {
                item { SettingsSectionHeader(stringResource(R.string.setting_general_section_title), topPadding = 16.dp) }
                item {
                    SettingsActionRow(
                        icon = appearance.icon,
                        title = stringResource(R.string.setting_appearance_title),
                        value = stringResource(appearance.titleRes),
                        onClick = { showingAppearanceSelection = true },
                    )
                }
                if (languageStore != null) {
                    item {
                        SettingsActionRow(
                            icon = "character.bubble",
                            title = stringResource(R.string.setting_language_title),
                            value = languageStore.language.title(),
                            onClick = { showingLanguageSelection = true },
                        )
                    }
                }
                item { SettingsSectionHeader(stringResource(R.string.setting_home_section_title)) }
                item {
                    SettingsActionRow(
                        icon = "house",
                        title = stringResource(R.string.setting_home_shortcuts_title),
                        onClick = onOpenHomeShortcuts,
                    )
                }

                if (availability.isEnabled(AppFeature.PRAYER)) {
                    item { SettingsSectionHeader(stringResource(R.string.setting_prayer_section_title)) }
                    item {
                        SettingsActionRow(
                            icon = "clock",
                            title = stringResource(R.string.setting_prayer_title),
                            onClick = onOpenPrayerSettings,
                        )
                    }
                }

                if (availability.isEnabled(AppFeature.QURAN)) {
                    item { SettingsSectionHeader(stringResource(R.string.setting_quran_section_title)) }
                    item {
                        SettingsActionRow(
                            icon = "speaker.wave.2.bubble",
                            title = stringResource(R.string.setting_quran_recitation_title),
                            value = viewModel.selectedRecitationName,
                            onClick = {
                                if (viewModel.recitationItems.isNotEmpty()) activeSelection = SettingsSelection.RECITATION
                                else viewModel.loadEditionsIfNeeded()
                            },
                        )
                    }
                    item {
                        SettingsActionRow(
                            icon = "globe",
                            title = stringResource(R.string.setting_quran_translation_title),
                            value = viewModel.selectedTranslationName,
                            onClick = {
                                if (viewModel.translationItems.isNotEmpty()) activeSelection = SettingsSelection.TRANSLATION
                                else viewModel.loadEditionsIfNeeded()
                            },
                        )
                    }
                    item {
                        SettingsActionRow(
                            icon = "text.book.closed",
                            title = stringResource(R.string.setting_quran_font_size_title),
                            onClick = { showingReadingSettings = true },
                        )
                    }
                }

                if (availability.isEnabled(AppFeature.TRACKER)) {
                    item { SettingsSectionHeader(stringResource(R.string.setting_tracker_section_title)) }
                    item {
                        SettingsActionRow(
                            icon = "checklist.checked",
                            title = stringResource(R.string.setting_tracker_title),
                            onClick = onOpenTrackerSettings,
                        )
                    }
                }

                if (availability.isEnabled(AppFeature.RAKAAT)) {
                    item { SettingsSectionHeader(stringResource(R.string.setting_rakaat_section_title)) }
                    item {
                        SettingsToggleRow(
                            icon = "moon",
                            title = stringResource(R.string.setting_rakaat_focus_title),
                            checked = viewModel.rakaatFocusMode,
                            onCheckedChange = viewModel::updateRakaatFocusMode,
                        )
                    }
                }

                item { SettingsSectionHeader(stringResource(R.string.setting_widgets_section_title)) }
                item {
                    SettingsActionRow(
                        icon = "square.grid.2x2",
                        title = stringResource(R.string.setting_widgets_action_title),
                        onClick = onOpenWidgetGuide,
                    )
                }

                item { SettingsSectionHeader(stringResource(R.string.setting_notification_section_title)) }
                item {
                    SettingsToggleRow(
                        icon = "bell",
                        title = stringResource(R.string.setting_notification_alkahf_title),
                        checked = viewModel.allowKahfReminder,
                        onCheckedChange = viewModel::setKahfReminder,
                    )
                }
                item {
                    SettingsToggleRow(
                        icon = "flame",
                        title = stringResource(R.string.setting_notification_tracker_cheerleader_title),
                        checked = viewModel.allowTrackerCheerleader,
                        onCheckedChange = viewModel::setTrackerCheerleader,
                    )
                }

                item { SettingsSectionHeader(stringResource(R.string.setting_support_section_title)) }
                item {
                    val subject = stringResource(R.string.setting_support_feedback_mail_title, viewModel.versionName, viewModel.versionCode.toString())
                    SettingsActionRow(
                        icon = "text.bubble",
                        title = stringResource(R.string.setting_support_feedback_title),
                        onClick = { sendFeedbackEmail(context, subject) },
                    )
                }

                item { SettingsSectionHeader(stringResource(R.string.setting_about_section_title)) }
                if (whatsNewRelease != null) {
                    item {
                        SettingsActionRow(
                            icon = "sparkles",
                            title = stringResource(R.string.setting_whats_new_title),
                            onClick = { showingWhatsNew = true },
                        )
                    }
                }
                item {
                    SettingsActionRow(
                        icon = "info.circle",
                        title = stringResource(R.string.setting_about_us_title),
                        onClick = { openUrl(context, AppLinks.websiteUrl) },
                    )
                }
                item {
                    SettingsActionRow(
                        icon = "book.pages",
                        title = stringResource(R.string.setting_about_privacy_title),
                        onClick = { openUrl(context, AppLinks.privacyUrl) },
                    )
                }
                item {
                    SettingsActionRow(
                        icon = "book.pages",
                        title = stringResource(R.string.setting_about_term_title),
                        onClick = { openUrl(context, AppLinks.termsUrl) },
                    )
                }

            }
        }
    }

    if (showingWhatsNew && whatsNewRelease != null) {
        WhatsNewDialog(release = whatsNewRelease, onDismiss = { showingWhatsNew = false })
    }

    activeSelection?.let { selection ->
        SelectionSheet(
            title = stringResource(selection.titleRes),
            items = viewModel.items(selection),
            selectedValue = viewModel.selectedValue(selection),
            onSelect = { viewModel.select(it, selection) },
            onDismiss = { activeSelection = null },
        )
    }

    if (showingAppearanceSelection) {
        SelectionSheet<Unit>(
            title = stringResource(R.string.setting_appearance_drawer_title),
            items = AppAppearance.entries.map { ItemSelector(stringResource(it.titleRes), it.storageValue) },
            selectedValue = appearance.storageValue,
            onSelect = { item ->
                val choice = AppAppearance.entries.firstOrNull { it.storageValue == item.value }
                if (choice != null && choice != appearance) {
                    appearance = choice
                    // Saving recreates the activity in the new appearance.
                    AppAppearance.save(container.storage, choice)
                }
            },
            onDismiss = { showingAppearanceSelection = false },
        )
    }

    if (showingLanguageSelection && languageStore != null) {
        SelectionSheet<Unit>(
            title = stringResource(R.string.setting_language_drawer_title),
            items = AppLanguage.entries.map { ItemSelector(it.title(), it.name) },
            selectedValue = languageStore.language.name,
            onSelect = { item ->
                val choice = AppLanguage.entries.firstOrNull { it.name == item.value }
                // Android recreates the app in the new language straight away.
                if (choice != null && choice != languageStore.language) languageStore.setLanguage(choice)
            },
            onDismiss = { showingLanguageSelection = false },
        )
    }

    if (showingReadingSettings) {
        ReadingSettingsSheet(onDismiss = { showingReadingSettings = false }, showsReadingMode = true)
    }
}
