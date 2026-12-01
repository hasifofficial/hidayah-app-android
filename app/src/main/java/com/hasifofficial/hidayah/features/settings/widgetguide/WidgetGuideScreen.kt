package com.hasifofficial.hidayah.features.settings.widgetguide

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.widget.FrameLayout
import android.widget.RemoteViews
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.glance.appwidget.ExperimentalGlanceRemoteViewsApi
import androidx.glance.appwidget.GlanceRemoteViews
import androidx.lifecycle.viewmodel.compose.viewModel
import com.hasifofficial.hidayah.R
import com.hasifofficial.hidayah.app.LocalAppContainer
import com.hasifofficial.hidayah.core.featureflags.LocalFeatureAvailability
import com.hasifofficial.hidayah.core.models.prayer.PrayerSchedule
import com.hasifofficial.hidayah.shared.ui.components.IllustrationImage
import com.hasifofficial.hidayah.shared.ui.components.SettingsSectionHeader
import com.hasifofficial.hidayah.shared.ui.components.SymbolIcon
import com.hasifofficial.hidayah.shared.ui.theme.AppColors
import com.hasifofficial.hidayah.widget.prayer.PrayerWidgetRenderer
import com.hasifofficial.hidayah.widget.quicksurah.QuickSurahCatalog
import com.hasifofficial.hidayah.widget.quicksurah.QuickSurahWidgetContent
import com.hasifofficial.hidayah.widget.tracker.TrackerWidgetRenderer
import com.hasifofficial.hidayah.widget.tracker.TrackerWidgetState
import java.time.Instant

/**
 * Settings › Widget Guide: a live preview of each widget, a button that asks the launcher
 * to add it, and the manual steps for launchers that can't.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WidgetGuideScreen(onBack: () -> Unit) {
    val container = LocalAppContainer.current
    val viewModel = viewModel { WidgetGuideViewModel(container.taskManager, container.prayerManager) }
    val colors = AppColors.current
    val context = LocalContext.current
    val widgetManager = remember { AppWidgetManager.getInstance(context) }
    val canPin = remember { widgetManager.isRequestPinAppWidgetSupported }

    Scaffold(
        containerColor = colors.sheetBackground,
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text(stringResource(R.string.setting_widgets_action_title), fontWeight = FontWeight.SemiBold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(SymbolIcon.vector("chevron.backward"), contentDescription = stringResource(R.string.common_back))
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = colors.sheetBackground,
                    scrolledContainerColor = colors.sheetBackground,
                ),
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
            Column(
                Modifier
                    .widthIn(max = 720.dp)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .navigationBarsPadding()
                    .padding(bottom = 24.dp),
            ) {
                SettingsSectionHeader(stringResource(R.string.widget_guide_select_title), topPadding = 16.dp)
                Row(
                    Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    viewModel.kinds(LocalFeatureAvailability.current).forEach { kind ->
                        KindPill(kind, isSelected = viewModel.selected == kind, onClick = { viewModel.select(kind) })
                    }
                }

                SettingsSectionHeader(stringResource(R.string.widget_guide_preview))
                Text(
                    stringResource(viewModel.selected.bodyRes),
                    fontSize = 14.sp,
                    color = colors.textGray,
                    modifier = Modifier.padding(horizontal = 16.dp),
                )
                WidgetPreview(
                    kind = viewModel.selected,
                    trackerState = viewModel.trackerState,
                    prayerSchedule = viewModel.prayerSchedule,
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                )

                if (canPin) {
                    Button(
                        onClick = { widgetManager.requestPinAppWidget(ComponentName(context, viewModel.selected.receiver), null, null) },
                        colors = ButtonDefaults.buttonColors(containerColor = colors.lightGreen),
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp).height(48.dp),
                    ) {
                        Icon(SymbolIcon.vector("plus"), contentDescription = null, modifier = Modifier.size(18.dp))
                        Text(stringResource(R.string.widget_guide_add_button), fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(start = 8.dp))
                    }
                } else {
                    Note(stringResource(R.string.widget_guide_add_unsupported))
                }

                SettingsSectionHeader(stringResource(R.string.widget_guide_add_title))
                Steps(
                    R.string.widget_guide_add_step_1, R.string.widget_guide_add_step_2,
                    R.string.widget_guide_add_step_3, R.string.widget_guide_add_step_4,
                )

                if (viewModel.selected == WidgetGuideKind.QUICK_SURAHS) {
                    SettingsSectionHeader(stringResource(R.string.widget_guide_configure_title))
                    Note(stringResource(R.string.widget_guide_configure_body))
                    Steps(
                        R.string.widget_guide_configure_step_1, R.string.widget_guide_configure_step_2,
                        R.string.widget_guide_configure_step_3,
                    )
                }

                Note(stringResource(R.string.widget_guide_footer), Modifier.padding(top = 16.dp))
            }
        }
    }
}

/**
 * The real widget, drawn by the same code the home screen uses, at a typical 4x2 size
 * (narrower on small phones). Not tappable.
 */
@OptIn(ExperimentalGlanceRemoteViewsApi::class)
@Composable
private fun WidgetPreview(
    kind: WidgetGuideKind,
    trackerState: TrackerWidgetState,
    prayerSchedule: PrayerSchedule,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    BoxWithConstraints(modifier, contentAlignment = Alignment.Center) {
        val size = DpSize(min(maxWidth, 340.dp), 170.dp)
        var remoteViews by remember { mutableStateOf<RemoteViews?>(null) }
        LaunchedEffect(kind, trackerState, prayerSchedule, size) {
            remoteViews = when (kind) {
                WidgetGuideKind.TRACKER ->
                    TrackerWidgetRenderer.layout(context, trackerState, size.width.value, size.height.value, interactive = false)
                WidgetGuideKind.QUICK_SURAHS -> GlanceRemoteViews().compose(context, size) {
                    QuickSurahWidgetContent(QuickSurahCatalog.defaultNumbers, interactive = false)
                }.remoteViews
                WidgetGuideKind.PRAYER -> PrayerWidgetRenderer.layout(
                    context, prayerSchedule, Instant.now(), size.width.value, size.height.value, interactive = false,
                )
            }
        }
        val shape = RoundedCornerShape(16.dp)
        val outline = AppColors.current.lightGreen.copy(alpha = 0.18f)
        // Outlined, since the widget's white background would otherwise melt into the white sheet.
        Box(Modifier.size(size).clip(shape).border(1.dp, outline, shape)) {
            remoteViews?.let { views ->
                AndroidView(
                    factory = { FrameLayout(it) },
                    update = { frame ->
                        frame.removeAllViews()
                        frame.addView(views.apply(frame.context, frame))
                    },
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }
    }
}

@Composable
private fun KindPill(kind: WidgetGuideKind, isSelected: Boolean, onClick: () -> Unit) {
    val colors = AppColors.current
    Row(
        Modifier
            .height(40.dp)
            .clip(CircleShape)
            .background(if (isSelected) colors.lightGreen else colors.backgroundGray)
            .selectable(selected = isSelected, role = Role.Tab, onClick = onClick)
            .padding(horizontal = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IllustrationImage(kind.illustration, 22.dp)
        Text(
            stringResource(kind.titleRes),
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            color = if (isSelected) Color.White else colors.title,
        )
    }
}

@Composable
private fun Steps(vararg steps: Int) {
    val colors = AppColors.current
    Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        steps.forEachIndexed { index, step ->
            Row(verticalAlignment = Alignment.Top) {
                Box(
                    Modifier.size(24.dp).clip(CircleShape).background(colors.lightGreen.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Text("${index + 1}", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = colors.lightGreen)
                }
                Text(
                    stringResource(step),
                    fontSize = 14.sp,
                    color = colors.title,
                    modifier = Modifier.padding(start = 12.dp, top = 2.dp),
                )
            }
        }
    }
}

@Composable
private fun Note(text: String, modifier: Modifier = Modifier) {
    Text(
        text,
        fontSize = 13.sp,
        color = AppColors.current.textGray,
        modifier = modifier.padding(horizontal = 16.dp, vertical = 8.dp),
    )
}
