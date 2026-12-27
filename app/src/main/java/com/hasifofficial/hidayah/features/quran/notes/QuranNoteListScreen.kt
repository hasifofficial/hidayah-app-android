package com.hasifofficial.hidayah.features.quran.notes

import com.hasifofficial.hidayah.shared.ui.components.openRow
import com.hasifofficial.hidayah.shared.ui.components.LocalOpenReading
import androidx.compose.runtime.LaunchedEffect
import com.hasifofficial.hidayah.app.navigation.AppRoute
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SearchBarDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.viewmodel.compose.viewModel
import com.hasifofficial.hidayah.R
import com.hasifofficial.hidayah.app.LocalAppContainer
import com.hasifofficial.hidayah.features.quran.components.QuranEmptyState
import com.hasifofficial.hidayah.shared.ui.components.AppTopBar
import com.hasifofficial.hidayah.shared.ui.components.Illustration
import com.hasifofficial.hidayah.shared.ui.components.IllustrationImage
import com.hasifofficial.hidayah.shared.ui.components.SettingsButton
import com.hasifofficial.hidayah.shared.ui.components.SymbolIcon
import com.hasifofficial.hidayah.shared.ui.modifiers.loadAnimation
import com.hasifofficial.hidayah.shared.ui.theme.AppColors

/**
 * Every note the reader has written, searchable by its text, the surah or a reference such as
 * "18:10". Tapping a note opens the reader on its ayah; a long press edits or deletes it.
 */
@Composable
fun QuranNoteListScreen(
    onSelect: (surahNumber: Int, title: String?, ayah: Int) -> Unit,
    onEdit: (surahNumber: Int, ayah: Int) -> Unit,
    onOpenSettings: () -> Unit,
    onBack: () -> Unit,
) {
    val container = LocalAppContainer.current
    val colors = AppColors.current
    val viewModel = viewModel {
        QuranNoteListViewModel(
            catalog = container.surahCatalog,
            store = container.store,
            fallbackName = { container.context.getString(R.string.quran_mushaf_surah_fallback, it) },
        )
    }

    // Runs when the screen appears, and again when returning from the reader or the editor.
    LifecycleResumeEffect(viewModel) {
        viewModel.refresh()
        onPauseOrDispose { }
    }

    // Notes can change in the surah open beside the list.
    val marksVersion = container.store.quranMarksVersion
    LaunchedEffect(marksVersion) { viewModel.refresh() }
    val openReading = LocalOpenReading.current as? AppRoute.SurahDetail

    Scaffold(
        containerColor = colors.appBackground,
        topBar = {
            Column {
                AppTopBar(
                    title = stringResource(R.string.quran_note_list_header_title),
                    onBack = onBack,
                    actions = { SettingsButton(onOpenSettings) },
                )
                if (viewModel.notes.isNotEmpty()) {
                    NoteSearchField(
                        query = viewModel.query,
                        onQueryChange = { viewModel.query = it },
                        modifier = Modifier
                            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
                            .fillMaxWidth()
                            .wrapContentWidth(Alignment.CenterHorizontally)
                            .widthIn(max = 760.dp)
                            .padding(horizontal = 16.dp)
                            .padding(bottom = 8.dp),
                    )
                }
            }
        },
    ) { padding ->
        val contentModifier = Modifier
            .fillMaxSize()
            .padding(padding)
            .consumeWindowInsets(padding)
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
            .wrapContentWidth(Alignment.CenterHorizontally)
            .widthIn(max = 760.dp)
        val filtered = viewModel.filteredNotes
        when {
            viewModel.notes.isEmpty() -> QuranEmptyState(
                title = stringResource(R.string.quran_note_list_empty_title),
                description = stringResource(R.string.quran_note_list_empty_subtitle),
                illustration = Illustration.note,
                modifier = contentModifier,
            )
            filtered.isEmpty() -> QuranEmptyState(
                title = stringResource(R.string.quran_note_list_no_results_title, viewModel.query.trim()),
                description = stringResource(R.string.quran_note_list_no_results_subtitle),
                illustration = Illustration.search,
                modifier = contentModifier,
            )
            else -> LazyColumn(modifier = contentModifier, contentPadding = PaddingValues(top = 8.dp, bottom = 32.dp)) {
                if (!viewModel.isSearching) {
                    item(key = "summary") {
                        NoteSummary(
                            count = viewModel.notes.size,
                            modifier = Modifier.loadAnimation().padding(bottom = 6.dp),
                        )
                    }
                }
                itemsIndexed(filtered, key = { _, item -> item.id }) { index, item ->
                    QuranNoteRow(
                        item = item,
                        onClick = { onSelect(item.note.surahNumber, item.surahName, item.note.numberInSurah) },
                        onEdit = { onEdit(item.note.surahNumber, item.note.numberInSurah) },
                        onDelete = { viewModel.delete(item) },
                        modifier = Modifier.animateItem().loadAnimation(delayMillis = minOf(index * 25, 300), offset = 10.dp).openRow(
                            openReading != null && openReading.surahNumber == item.note.surahNumber &&
                                openReading.bookmarkedAyah == item.note.numberInSurah,
                        ),
                    )
                }
            }
        }
    }
}

@Composable
private fun NoteSummary(count: Int, modifier: Modifier = Modifier) {
    val colors = AppColors.current
    val shape = RoundedCornerShape(20.dp)
    Row(
        modifier
            .padding(horizontal = 16.dp)
            .fillMaxWidth()
            .background(Brush.linearGradient(listOf(colors.lightGreen.copy(alpha = 0.14f), colors.backgroundGray)), shape)
            .border(1.dp, colors.lightGreen.copy(alpha = 0.16f), shape)
            .padding(14.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IllustrationImage(Illustration.note, size = 48.dp)
        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(
                stringResource(R.string.quran_note_list_saved_title),
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
                color = colors.title,
                modifier = Modifier.semantics { heading() },
            )
            Text(pluralStringResource(R.plurals.quran_note_list_count, count, count), fontSize = 12.sp, color = colors.textGray)
        }
    }
}

/** The search input, styled like the Search tab's. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun NoteSearchField(query: String, onQueryChange: (String) -> Unit, modifier: Modifier = Modifier) {
    val focusManager = LocalFocusManager.current
    val colors = AppColors.current
    Box(modifier.fillMaxWidth()) {
        TextField(
            value = query,
            onValueChange = onQueryChange,
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, colors.lightGreen.copy(alpha = 0.12f), SearchBarDefaults.inputFieldShape),
            placeholder = { Text(stringResource(R.string.quran_note_list_search_prompt), maxLines = 1) },
            leadingIcon = { Icon(SymbolIcon.vector("magnifyingglass"), contentDescription = null) },
            trailingIcon = {
                if (query.isNotEmpty()) {
                    IconButton(onClick = { onQueryChange("") }) {
                        Icon(SymbolIcon.vector("xmark.circle.fill"), contentDescription = stringResource(R.string.search_clear_accessibility))
                    }
                }
            },
            singleLine = true,
            shape = SearchBarDefaults.inputFieldShape,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = { focusManager.clearFocus() }),
            colors = TextFieldDefaults.colors(
                focusedContainerColor = colors.backgroundGray,
                unfocusedContainerColor = colors.backgroundGray,
                focusedIndicatorColor = Color.Transparent,
                unfocusedIndicatorColor = Color.Transparent,
                disabledIndicatorColor = Color.Transparent,
                cursorColor = colors.lightGreen,
                focusedLeadingIconColor = colors.textGray,
                unfocusedLeadingIconColor = colors.textGray,
                focusedPlaceholderColor = colors.textGray,
                unfocusedPlaceholderColor = colors.textGray,
            ),
        )
    }
}
