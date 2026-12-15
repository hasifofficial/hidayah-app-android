package com.hasifofficial.hidayah.widget.quicksurah

import android.appwidget.AppWidgetManager
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import com.hasifofficial.hidayah.shared.ui.theme.AppAppearanceActivity
import android.content.Context
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SearchBarDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.state.getAppWidgetState
import androidx.glance.state.PreferencesGlanceStateDefinition
import androidx.lifecycle.lifecycleScope
import com.hasifofficial.hidayah.R
import com.hasifofficial.hidayah.shared.ui.components.SymbolIcon
import com.hasifofficial.hidayah.shared.ui.theme.AppColors
import com.hasifofficial.hidayah.shared.ui.theme.AppFonts
import com.hasifofficial.hidayah.shared.ui.theme.HidayahTheme
import kotlinx.coroutines.launch

/**
 * Chooses the surahs for one Quick Surahs widget. The launcher opens it when the widget is
 * added (on older Android versions) and from the widget's Customise option.
 */
class QuickSurahConfigureActivity : ComponentActivity() {
    private val viewModel: QuickSurahConfigureViewModel by viewModels()

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(newBase)
        AppAppearanceActivity.applyTo(this, newBase)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        val appWidgetId = intent?.extras?.getInt(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID)
            ?: AppWidgetManager.INVALID_APPWIDGET_ID
        // Backing out without saving must not add the widget.
        setResult(RESULT_CANCELED, resultIntent(appWidgetId))
        if (appWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID) {
            finish()
            return
        }
        val glanceId = GlanceAppWidgetManager(this).getGlanceIdBy(appWidgetId)

        lifecycleScope.launch {
            val state = getAppWidgetState(this@QuickSurahConfigureActivity, PreferencesGlanceStateDefinition, glanceId)
            viewModel.load(QuickSurahSelection.read(state))
        }

        setContent {
            HidayahTheme {
                QuickSurahConfigureScreen(
                    viewModel = viewModel,
                    onClose = ::finish,
                    onSave = {
                        lifecycleScope.launch {
                            QuickSurahSelection.save(this@QuickSurahConfigureActivity, glanceId, viewModel.selected)
                            QuickSurahWidget().update(this@QuickSurahConfigureActivity, glanceId)
                            setResult(RESULT_OK, resultIntent(appWidgetId))
                            finish()
                        }
                    },
                )
            }
        }
    }

    private fun resultIntent(appWidgetId: Int) = Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun QuickSurahConfigureScreen(viewModel: QuickSurahConfigureViewModel, onClose: () -> Unit, onSave: () -> Unit) {
    val colors = AppColors.current
    Scaffold(
        containerColor = colors.appBackground,
        topBar = {
            Column(Modifier.background(colors.appBackground)) {
                CenterAlignedTopAppBar(
                    title = { Text(stringResource(R.string.widget_quick_access_configure_title), fontWeight = FontWeight.SemiBold) },
                    navigationIcon = {
                        IconButton(onClick = onClose) {
                            Icon(SymbolIcon.vector("xmark"), contentDescription = stringResource(R.string.common_close))
                        }
                    },
                    actions = {
                        TextButton(onClick = onSave, enabled = viewModel.canSave) {
                            Text(stringResource(R.string.widget_quick_access_save), fontWeight = FontWeight.SemiBold)
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
                )
                Column(
                    Modifier
                        .fillMaxWidth()
                        .wrapContentWidth(Alignment.CenterHorizontally)
                        .widthIn(max = 760.dp)
                        .padding(horizontal = 16.dp)
                        .padding(bottom = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        stringResource(R.string.widget_quick_access_selected_format, viewModel.selected.size, viewModel.limit),
                        fontSize = 13.sp,
                        color = colors.textGray,
                    )
                    TextField(
                        value = viewModel.query,
                        onValueChange = viewModel::updateQuery,
                        modifier = Modifier.fillMaxWidth(),
                        placeholder = { Text(stringResource(R.string.widget_quick_access_search_placeholder), maxLines = 1) },
                        leadingIcon = { Icon(SymbolIcon.vector("magnifyingglass"), contentDescription = null) },
                        singleLine = true,
                        shape = SearchBarDefaults.inputFieldShape,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        colors = TextFieldDefaults.colors(
                            focusedContainerColor = colors.backgroundGray,
                            unfocusedContainerColor = colors.backgroundGray,
                            focusedIndicatorColor = Color.Transparent,
                            unfocusedIndicatorColor = Color.Transparent,
                            cursorColor = colors.lightGreen,
                            focusedPlaceholderColor = colors.textGray,
                            unfocusedPlaceholderColor = colors.textGray,
                        ),
                    )
                }
            }
        },
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .wrapContentWidth(Alignment.CenterHorizontally)
                .widthIn(max = 760.dp),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = padding.calculateTopPadding(),
                bottom = padding.calculateBottomPadding() + 24.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (!viewModel.isSearching && viewModel.selectedSurahs.isNotEmpty()) {
                item(key = "selected-header") { SectionHeader(stringResource(R.string.widget_quick_access_selected_title)) }
                items(viewModel.selectedSurahs, key = { "selected-${it.number}" }) { surah ->
                    SurahChoiceRow(surah = surah, selected = true, enabled = true, onToggle = { viewModel.toggle(surah.number) })
                }
                item(key = "all-header") { SectionHeader(stringResource(R.string.surah_list_all_title)) }
            }
            items(viewModel.results, key = { it.number }) { surah ->
                SurahChoiceRow(
                    surah = surah,
                    selected = viewModel.isSelected(surah.number),
                    enabled = viewModel.canToggle(surah.number),
                    onToggle = { viewModel.toggle(surah.number) },
                )
            }
        }
    }
}

@Composable
private fun SectionHeader(title: String) {
    Text(
        title,
        fontSize = 16.sp,
        fontWeight = FontWeight.Bold,
        color = AppColors.current.title,
        modifier = Modifier.padding(start = 4.dp, top = 12.dp, bottom = 2.dp),
    )
}

@Composable
private fun SurahChoiceRow(surah: QuickSurah, selected: Boolean, enabled: Boolean, onToggle: () -> Unit) {
    val colors = AppColors.current
    val shape = RoundedCornerShape(16.dp)
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp)
            .clip(shape)
            .background(if (selected) colors.lightGreen.copy(alpha = 0.12f) else colors.backgroundGray)
            .toggleable(value = selected, enabled = enabled, role = Role.Checkbox, onValueChange = { onToggle() })
            .padding(start = 4.dp, end = 16.dp, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Checkbox(
            checked = selected,
            onCheckedChange = null,
            enabled = enabled,
            colors = CheckboxDefaults.colors(checkedColor = colors.lightGreen),
            modifier = Modifier.padding(12.dp),
        )
        Column(Modifier.weight(1f)) {
            Text(
                surah.englishName,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                color = if (enabled) colors.title else colors.textGray,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(surah.number.toString(), fontSize = 12.sp, color = colors.textGray)
        }
        val ligature = AppFonts.surahNameLigature(surah.number)
        Text(
            ligature ?: surah.arabicName,
            fontFamily = if (ligature != null) AppFonts.surahName else AppFonts.kitab,
            fontSize = if (ligature != null) 34.sp else 18.sp,
            color = colors.lightGreen.copy(alpha = if (enabled) 1f else 0.4f),
            maxLines = 1,
        )
    }
}
