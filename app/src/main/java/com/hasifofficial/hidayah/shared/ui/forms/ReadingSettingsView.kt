package com.hasifofficial.hidayah.shared.ui.forms

import com.hasifofficial.hidayah.core.models.quran.QuranReadingMode

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hasifofficial.hidayah.R
import com.hasifofficial.hidayah.core.models.ReadingBook
import com.hasifofficial.hidayah.core.models.quran.TajweedText
import com.hasifofficial.hidayah.shared.ui.components.ContentWidth
import com.hasifofficial.hidayah.shared.ui.components.SymbolIcon
import com.hasifofficial.hidayah.shared.ui.reader.NumberSealBadge
import com.hasifofficial.hidayah.shared.ui.reader.TajweedLegend
import com.hasifofficial.hidayah.shared.ui.reader.annotated
import com.hasifofficial.hidayah.shared.ui.reader.arabicTextStyle
import com.hasifofficial.hidayah.shared.ui.theme.AppColors
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/**
 * Reading Settings in a bottom sheet: Reset on the left, Done on the right, then
 * [ReadingSettingsContent].
 * Every change is saved immediately through [preferences], so screens that read
 * [ReadingPreferences] update live behind the sheet.
 *
 * @param book whose settings these are. The Quran also offers the List / Mushaf choice, notes
 *   and tajweed colours.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReadingSettingsSheet(
    onDismiss: () -> Unit,
    book: ReadingBook,
    preferences: ReadingPreferences = rememberReadingPreferences(book),
) {
    val sheetState = rememberModalBottomSheetState()
    val scope = rememberCoroutineScope()
    val colors = AppColors.current
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.appBackground,
    ) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TextButton(onClick = { preferences.reset() }) {
                Text(stringResource(R.string.quran_reading_reset), fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurface)
            }
            Text(
                stringResource(R.string.quran_reading_settings_title),
                fontSize = 17.sp,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f).semantics { heading() },
            )
            TextButton(onClick = { scope.launch { sheetState.hide() }.invokeOnCompletion { onDismiss() } }) {
                Text(stringResource(R.string.quran_reading_done), fontWeight = FontWeight.SemiBold, color = colors.lightGreen)
            }
        }
        ContentWidth(maxWidth = 640.dp) {
            ReadingSettingsContent(
                preferences = preferences,
                showsReadingMode = book == ReadingBook.QURAN,
                modifier = Modifier.verticalScroll(rememberScrollState()).navigationBarsPadding(),
            )
        }
    }
}

/**
 * The body of Reading Settings without any container: reading-mode card (optional), a live
 * preview ayah, and the Arabic size slider and the translation, notes and tajweed switches.
 * Notes and tajweed belong to the Quran, so they show only with the reading-mode choice. Text settings are dimmed
 * and disabled in Mushaf mode. Not scrollable by itself.
 */
@Composable
fun ReadingSettingsContent(
    preferences: ReadingPreferences,
    modifier: Modifier = Modifier,
    showsReadingMode: Boolean = false,
) {
    val colors = AppColors.current
    val isMushaf = showsReadingMode && preferences.readingMode == QuranReadingMode.MUSHAF
    Column(modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        if (showsReadingMode) ReadingModeCard(preferences)

        if (isMushaf) {
            MushafTajweedCard(preferences)
            Text(stringResource(R.string.quran_reading_mushaf_note), fontSize = 13.sp, color = colors.textGray)
        } else {
            PreviewCard(preferences, showsNotes = showsReadingMode)
        }

        // Notes belong to the Quran; Al-Mathurat leaves their switch off.
        TextSettingsCard(
            preferences,
            enabled = !isMushaf,
            showsNotes = showsReadingMode,
            showsTajweedRow = showsReadingMode && !isMushaf,
            modifier = Modifier.alpha(if (isMushaf) 0.4f else 1f),
        )
    }
}

private val cardShape = RoundedCornerShape(18.dp)

/** Al-'Asr 2 as the `quran-tajweed` edition marks it. */
private val previewTajweed = TajweedText.parse("إِ[g[نّ]َ [h:7137[ٱ]لْإِ[f:5969[نس]َ[n[ـٰ]نَ لَفِى خُسْرٍ")

@Composable
private fun Modifier.settingsCard(): Modifier {
    val colors = AppColors.current
    return this
        .fillMaxWidth()
        .clip(cardShape)
        .background(colors.backgroundGray)
        .border(1.dp, colors.textGray.copy(alpha = 0.06f), cardShape)
}

/** The tallest the preview grows before it scrolls. */
private val PREVIEW_MAX_HEIGHT = 240.dp

@Composable
private fun PreviewCard(preferences: ReadingPreferences, showsNotes: Boolean) {
    val colors = AppColors.current
    val fontSize by animateFloatAsState(preferences.arabicFontSize, tween(150), label = "previewFontSize")
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            stringResource(R.string.quran_reading_preview_title).uppercase(),
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            color = colors.textGray,
        )
        // One ayah, long enough to judge the text size. Its height is capped, scrolling inside at
        // large print, so the slider below stays put while it is dragged.
        Column(
            Modifier
                .settingsCard()
                .heightIn(max = PREVIEW_MAX_HEIGHT)
                .verticalScroll(rememberScrollState())
                .padding(top = 14.dp, bottom = 16.dp),
        ) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                NumberSealBadge(number = 2, size = 30.dp, fontSize = 12.sp)
                Spacer(Modifier.weight(1f))
                listOf("square.and.arrow.up", "play.fill", "bookmark").forEach { PreviewAction(it) }
            }
            val arabic = "إِنَّ ٱلْإِنسَٰنَ لَفِى خُسْرٍ"
            Text(
                if (showsNotes && preferences.showTajweed) previewTajweed.annotated(colors.isDark) else AnnotatedString(arabic),
                style = arabicTextStyle(fontSize),
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 10.dp),
            )
            AnimatedVisibility(preferences.showTranslation) {
                Text(
                    "Indeed, mankind is in loss.",
                    fontSize = 15.sp,
                    lineHeight = 22.sp,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 12.dp),
                )
            }
            AnimatedVisibility(showsNotes && preferences.showNotes) {
                // A sample of the note card the list reader shows under an ayah.
                Row(
                    Modifier
                        .padding(start = 16.dp, end = 16.dp, top = 12.dp)
                        .fillMaxWidth()
                        .background(colors.lightGreen.copy(alpha = 0.10f), RoundedCornerShape(14.dp))
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.Top,
                ) {
                    Icon(
                        SymbolIcon.vector("note.text"),
                        contentDescription = null,
                        tint = colors.lightGreen,
                        modifier = Modifier.padding(top = 2.dp).size(15.dp),
                    )
                    Text(
                        stringResource(R.string.quran_reading_preview_note),
                        fontSize = 14.sp,
                        color = colors.title,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

@Composable
private fun PreviewAction(icon: String) {
    val colors = AppColors.current
    Box(
        Modifier.size(30.dp).background(colors.appBackground.copy(alpha = 0.7f), CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Icon(SymbolIcon.vector(icon), contentDescription = null, tint = colors.lightGreen, modifier = Modifier.size(15.dp))
    }
}

@Composable
private fun ReadingModeCard(preferences: ReadingPreferences) {
    Column(Modifier.settingsCard().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        CardTitle(stringResource(R.string.quran_reading_mode_title))
        SegmentedPicker(
            options = QuranReadingMode.entries.map { stringResource(it.titleRes) },
            selectedIndex = preferences.readingMode.ordinal,
            onSelect = { preferences.readingMode = QuranReadingMode.entries[it] },
        )

        if (preferences.readingMode == QuranReadingMode.MUSHAF) {
            CardDivider()
            CardTitle(stringResource(R.string.quran_mushaf_page_turning_title))
            SegmentedPicker(
                options = listOf(stringResource(R.string.quran_mushaf_swipe), stringResource(R.string.quran_mushaf_scroll)),
                selectedIndex = if (preferences.mushafScrollsVertically) 1 else 0,
                onSelect = { preferences.mushafScrollsVertically = it == 1 },
            )
            Note(stringResource(R.string.quran_mushaf_page_turning_note))

            CardDivider()
            CardTitle(stringResource(R.string.quran_mushaf_wide_title))
            SegmentedPicker(
                options = listOf(stringResource(R.string.quran_mushaf_two_pages), stringResource(R.string.quran_mushaf_one_page)),
                selectedIndex = if (preferences.mushafShowsSpread) 0 else 1,
                onSelect = { preferences.mushafShowsSpread = it == 0 },
            )
            Note(stringResource(R.string.reading_settings_mushaf_wide_note))
        }
    }
}

@Composable
private fun TextSettingsCard(
    preferences: ReadingPreferences,
    enabled: Boolean,
    showsNotes: Boolean,
    showsTajweedRow: Boolean,
    modifier: Modifier = Modifier,
) {
    val colors = AppColors.current
    Column(modifier.settingsCard()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                CardTitle(stringResource(R.string.quran_reading_arabic_size), Modifier.weight(1f))
                Text(
                    stringResource(R.string.quran_font_size_value_format, preferences.arabicFontSize.roundToInt()),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.lightGreen,
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(SymbolIcon.vector("textformat.size.smaller"), contentDescription = null, tint = colors.textGray, modifier = Modifier.size(15.dp))
                val range = ReadingPreferences.ARABIC_FONT_SIZE_RANGE
                Slider(
                    value = preferences.arabicFontSize,
                    onValueChange = { preferences.arabicFontSize = it.roundToInt().toFloat() },
                    valueRange = range,
                    steps = (range.endInclusive - range.start).toInt() - 1,
                    enabled = enabled,
                    colors = SliderDefaults.colors(
                        thumbColor = colors.lightGreen,
                        activeTrackColor = colors.lightGreen,
                        activeTickColor = Color.Transparent,
                        inactiveTickColor = Color.Transparent,
                    ),
                    modifier = Modifier.weight(1f),
                )
                Icon(SymbolIcon.vector("textformat.size.larger"), contentDescription = null, tint = colors.textGray, modifier = Modifier.size(20.dp))
            }
        }
        HorizontalDivider(Modifier.padding(horizontal = 16.dp), color = colors.textGray.copy(alpha = 0.15f))
        Row(
            Modifier
                .fillMaxWidth()
                .toggleable(
                    value = preferences.showTranslation,
                    enabled = enabled,
                    role = Role.Switch,
                    onValueChange = { preferences.showTranslation = it },
                )
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                SymbolIcon.vector("character.book.closed"),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(22.dp),
            )
            Text(
                stringResource(R.string.quran_reading_show_translation),
                fontSize = 14.sp,
                color = colors.title,
                modifier = Modifier.weight(1f),
            )
            Switch(
                checked = preferences.showTranslation,
                onCheckedChange = null,
                enabled = enabled,
                colors = SwitchDefaults.colors(
                    checkedTrackColor = colors.lightGreen,
                    checkedThumbColor = Color.White,
                    checkedBorderColor = colors.lightGreen,
                ),
            )
        }
        if (!showsNotes) return@Column
        HorizontalDivider(Modifier.padding(horizontal = 16.dp), color = colors.textGray.copy(alpha = 0.15f))
        // Hides the note cards under each ayah. The note button stays, so notes can still be
        // opened and written.
        Row(
            Modifier
                .fillMaxWidth()
                .toggleable(
                    value = preferences.showNotes,
                    enabled = enabled,
                    role = Role.Switch,
                    onValueChange = { preferences.showNotes = it },
                )
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                SymbolIcon.vector("note.text"),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(22.dp),
            )
            Text(
                stringResource(R.string.quran_reading_show_notes),
                fontSize = 14.sp,
                color = colors.title,
                modifier = Modifier.weight(1f),
            )
            Switch(
                checked = preferences.showNotes,
                onCheckedChange = null,
                enabled = enabled,
                colors = SwitchDefaults.colors(
                    checkedTrackColor = colors.lightGreen,
                    checkedThumbColor = Color.White,
                    checkedBorderColor = colors.lightGreen,
                ),
            )
        }
        // In Mushaf mode the switch has its own card, which stays usable.
        if (!showsTajweedRow) return@Column
        HorizontalDivider(Modifier.padding(horizontal = 16.dp), color = colors.textGray.copy(alpha = 0.15f))
        TajweedRow(preferences, enabled, includesHeavyLetters = false)
    }
}

/** The Tajweed Colors switch, with the colour key below it while it is on. */
@Composable
private fun ColumnScope.TajweedRow(preferences: ReadingPreferences, enabled: Boolean = true, includesHeavyLetters: Boolean) {
    val colors = AppColors.current
    Row(
        Modifier
            .fillMaxWidth()
            .toggleable(
                value = preferences.showTajweed,
                enabled = enabled,
                role = Role.Switch,
                onValueChange = { preferences.showTajweed = it },
            )
            .padding(horizontal = 16.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            SymbolIcon.vector("paintpalette"),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.size(22.dp),
        )
        Text(
            stringResource(R.string.quran_reading_show_tajweed),
            fontSize = 14.sp,
            color = colors.title,
            modifier = Modifier.weight(1f),
        )
        Switch(
            checked = preferences.showTajweed,
            onCheckedChange = null,
            enabled = enabled,
            colors = SwitchDefaults.colors(
                checkedTrackColor = colors.lightGreen,
                checkedThumbColor = Color.White,
                checkedBorderColor = colors.lightGreen,
            ),
        )
    }
    AnimatedVisibility(preferences.showTajweed) {
        TajweedLegend(Modifier.padding(start = 46.dp, end = 16.dp, bottom = 16.dp), includesHeavyLetters)
    }
}

/**
 * Mushaf pages take tajweed colours too, so in Mushaf mode the switch gets its own card, usable
 * while the text settings are greyed out.
 */
@Composable
private fun MushafTajweedCard(preferences: ReadingPreferences) {
    // The Mushaf colours heavy letters too.
    Column(Modifier.settingsCard()) { TajweedRow(preferences, includesHeavyLetters = true) }
}

@Composable
private fun CardTitle(text: String, modifier: Modifier = Modifier) {
    Text(text, fontSize = 14.sp, fontWeight = FontWeight.Medium, color = AppColors.current.title, modifier = modifier)
}

@Composable
private fun Note(text: String) {
    Text(text, fontSize = 12.sp, lineHeight = 16.sp, color = AppColors.current.textGray)
}

@Composable
private fun CardDivider() {
    HorizontalDivider(Modifier.padding(vertical = 6.dp), color = AppColors.current.textGray.copy(alpha = 0.15f))
}

/** A Material segmented row in the app's colours. */
@Composable
fun SegmentedPicker(
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = AppColors.current
    SingleChoiceSegmentedButtonRow(modifier.fillMaxWidth()) {
        options.forEachIndexed { index, label ->
            SegmentedButton(
                selected = index == selectedIndex,
                onClick = { onSelect(index) },
                shape = SegmentedButtonDefaults.itemShape(index, options.size),
                colors = SegmentedButtonDefaults.colors(
                    activeContainerColor = colors.lightGreen.copy(alpha = 0.18f),
                    activeContentColor = colors.title,
                    inactiveContainerColor = Color.Transparent,
                    inactiveContentColor = colors.title,
                    activeBorderColor = colors.textGray.copy(alpha = 0.3f),
                    inactiveBorderColor = colors.textGray.copy(alpha = 0.3f),
                ),
                label = { Text(label, fontSize = 13.sp, maxLines = 1) },
            )
        }
    }
}
