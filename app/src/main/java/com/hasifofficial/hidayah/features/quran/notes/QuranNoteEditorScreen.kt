package com.hasifofficial.hidayah.features.quran.notes

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hasifofficial.hidayah.R
import com.hasifofficial.hidayah.app.LocalAppContainer
import com.hasifofficial.hidayah.shared.ui.components.AppTopBar
import com.hasifofficial.hidayah.shared.ui.components.ContentWidth
import com.hasifofficial.hidayah.shared.ui.components.Illustration
import com.hasifofficial.hidayah.shared.ui.forms.AppDestructiveButton
import com.hasifofficial.hidayah.shared.ui.forms.AppFormHeader
import com.hasifofficial.hidayah.shared.ui.forms.AutoFocus
import com.hasifofficial.hidayah.shared.ui.reader.arabicTextStyle
import com.hasifofficial.hidayah.shared.ui.theme.AppColors
import kotlinx.coroutines.delay

private val destructiveRed = Color(0xFFFF3B30)

/**
 * Writes or edits the reader's note on one ayah. Pushed onto the current tab's stack from the
 * list reader, the Mushaf or the Notes list; those re-read their notes when they show again.
 *
 * Save sits in the bar rather than under the note, so it stays in reach above the keyboard.
 * Saving empty text is not offered; Delete Note removes a note after asking.
 *
 * @param arabic the ayah's Arabic, shown above the note when it is at hand.
 */
@Composable
fun QuranNoteEditorScreen(surahNumber: Int, numberInSurah: Int, arabic: String?, onBack: () -> Unit) {
    val container = LocalAppContainer.current
    val colors = AppColors.current
    val store = container.store
    val existing = remember(surahNumber, numberInSurah) { store.quranNote(surahNumber, numberInSurah) }
    val surahName = container.surahCatalog.surahs.firstOrNull { it.number == surahNumber }?.englishName
        ?: stringResource(R.string.quran_mushaf_surah_fallback, surahNumber)
    val isEditing = existing != null

    var text by rememberSaveable { mutableStateOf(existing?.text.orEmpty()) }
    var showingDeleteConfirmation by rememberSaveable { mutableStateOf(false) }
    val trimmed = text.trim()
    val canSave = trimmed.isNotEmpty() && trimmed != existing?.text

    val focusRequester = remember { FocusRequester() }
    if (!isEditing) {
        LaunchedEffect(Unit) {
            // Wait for the push animation, or the keyboard won't come up.
            delay(AutoFocus.DELAY_MILLIS)
            runCatching { focusRequester.requestFocus() }
        }
    }

    Scaffold(
        containerColor = colors.appBackground,
        topBar = {
            AppTopBar(
                title = stringResource(if (isEditing) R.string.quran_note_edit_title else R.string.quran_note_add_title),
                onBack = onBack,
                actions = {
                    TextButton(
                        enabled = canSave,
                        onClick = {
                            store.saveQuranNote(surahNumber, numberInSurah, trimmed)
                            onBack()
                        },
                    ) {
                        Text(
                            stringResource(R.string.quran_note_save_button),
                            fontWeight = FontWeight.SemiBold,
                            color = if (canSave) colors.lightGreen else colors.textGray.copy(alpha = 0.5f),
                        )
                    }
                },
            )
        },
    ) { padding ->
        ContentWidth(
            maxWidth = 640.dp,
            modifier = Modifier.fillMaxSize().padding(padding).consumeWindowInsets(padding).imePadding(),
        ) {
            Column(
                Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                AppFormHeader(
                    icon = if (isEditing) "note.text" else "note.text.badge.plus",
                    title = quranNoteTitle(surahName, numberInSurah),
                    subtitle = stringResource(R.string.quran_note_editor_subtitle),
                    illustration = if (isEditing) Illustration.noteEdit else Illustration.noteAdd,
                )

                if (!arabic.isNullOrBlank()) {
                    Text(
                        arabic,
                        style = arabicTextStyle(20f),
                        color = colors.title,
                        maxLines = 4,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
                    )
                }

                // Titled outside the card, like the Haid forms.
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    val sectionTitle = stringResource(R.string.quran_note_editor_section_title)
                    Text(
                        sectionTitle,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = colors.title,
                        modifier = Modifier.padding(horizontal = 4.dp).semantics { heading() },
                    )
                    val shape = RoundedCornerShape(18.dp)
                    BasicTextField(
                        value = text,
                        onValueChange = { text = it },
                        textStyle = TextStyle(fontSize = 15.sp, lineHeight = 21.sp, color = colors.title),
                        cursorBrush = SolidColor(colors.lightGreen),
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                        modifier = Modifier
                            .fillMaxWidth()
                            .focusRequester(focusRequester)
                            .semantics { contentDescription = sectionTitle },
                        decorationBox = { inner ->
                            Box(
                                Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 150.dp)
                                    .background(colors.backgroundGray, shape)
                                    .border(1.dp, colors.textGray.copy(alpha = 0.06f), shape)
                                    .padding(16.dp),
                            ) {
                                if (text.isEmpty()) {
                                    Text(
                                        stringResource(R.string.quran_note_editor_placeholder),
                                        fontSize = 15.sp,
                                        color = colors.textGray.copy(alpha = 0.7f),
                                    )
                                }
                                inner()
                            }
                        },
                    )
                }

                if (isEditing) {
                    AppDestructiveButton(
                        title = stringResource(R.string.quran_note_delete_button),
                        icon = "trash",
                        onClick = { showingDeleteConfirmation = true },
                    )
                }
            }
        }
    }

    if (showingDeleteConfirmation && existing != null) {
        AlertDialog(
            onDismissRequest = { showingDeleteConfirmation = false },
            title = { Text(stringResource(R.string.quran_note_delete_confirmation_title)) },
            confirmButton = {
                TextButton(onClick = {
                    showingDeleteConfirmation = false
                    store.deleteQuranNote(existing.id)
                    onBack()
                }) {
                    Text(stringResource(R.string.quran_note_delete_button), color = destructiveRed)
                }
            },
            dismissButton = {
                TextButton(onClick = { showingDeleteConfirmation = false }) {
                    Text(stringResource(R.string.quran_note_cancel_button))
                }
            },
        )
    }
}
