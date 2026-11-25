package com.hasifofficial.hidayah.widget.tracker

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import androidx.compose.ui.unit.sp
import androidx.glance.ColorFilter
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalContext
import androidx.glance.LocalSize
import androidx.glance.action.actionParametersOf
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.PreviewSizeMode
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.appWidgetBackground
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.ContentScale
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxHeight
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.semantics.contentDescription
import androidx.glance.semantics.semantics
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import com.hasifofficial.hidayah.R
import com.hasifofficial.hidayah.widget.shared.WidgetStyle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * The Istiqamah Tracker widget. Small sizes show today's progress ring; wider sizes add the
 * tasks still to do, and tapping one ticks it off. Tapping elsewhere opens the Tracker tab.
 */
class TrackerWidget : GlanceAppWidget() {
    // Exact, so the layout can fit as many tasks as the widget's real height allows.
    override val sizeMode: SizeMode = SizeMode.Exact

    // Picker previews render at the minimum size unless told otherwise, which is too small for the logo.
    override val previewSizeMode: PreviewSizeMode = SizeMode.Responsive(setOf(DpSize(160.dp, 160.dp)))

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val container = WidgetStyle.container(context)
        // The app only moves to a new tracker day when something asks, so ask before drawing.
        withContext(Dispatchers.Main) { container.taskManager.refreshForCurrentDay() }
        container.widgetRefresher.scheduleTrackerDayStart()
        provideContent { TrackerWidgetContent(TrackerWidgetState.from(container.taskManager)) }
    }

    override suspend fun providePreview(context: Context, widgetCategory: Int) {
        provideContent { TrackerWidgetContent(TrackerWidgetState.sample, interactive = false) }
    }

    companion object {
        const val DEEP_LINK = "hidayahapp://inAppDeeplink/tracker"

        /** From this width the task list fits beside the ring. */
        val MediumMinWidth = 240.dp
    }
}

class TrackerWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = TrackerWidget()
}

/**
 * The widget's content, also used for the live preview in the Widget Guide.
 * @param interactive false for previews, where tapping should do nothing.
 */
@Composable
fun TrackerWidgetContent(state: TrackerWidgetState, interactive: Boolean = true) {
    val context = LocalContext.current
    val size = LocalSize.current
    var modifier = GlanceModifier
        .fillMaxSize()
        .appWidgetBackground()
        .background(ImageProvider(R.drawable.widget_background))
    if (interactive) modifier = modifier.clickable(WidgetStyle.openDeepLink(context, TrackerWidget.DEEP_LINK))
    Box(modifier) {
        if (size.width >= TrackerWidget.MediumMinWidth) {
            MediumLayout(state, size, interactive)
        } else {
            SmallLayout(state, size)
        }
    }
}

@Composable
private fun SmallLayout(state: TrackerWidgetState, size: DpSize) {
    val showsLogo = size.height >= 130.dp
    val ring = min(size.width - 28.dp, size.height - 28.dp - if (showsLogo) 38.dp else 0.dp).coerceIn(56.dp, 112.dp)
    Column(
        GlanceModifier.fillMaxSize().padding(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (showsLogo) {
            Logo(width = 56)
            Spacer(GlanceModifier.height(10.dp))
        }
        ProgressRing(state, ringSize = ring.value.toInt(), detail = LocalContext.current.getString(R.string.widget_tasks_count_format, state.completedTasks, state.totalTasks))
    }
}

@Composable
private fun MediumLayout(state: TrackerWidgetState, size: DpSize, interactive: Boolean) {
    val context = LocalContext.current
    val ring = (size.height - 28.dp - 35.dp).coerceIn(56.dp, 90.dp)
    // As many 22dp rows as fit under the header (14dp padding top and bottom, ~18dp title, 6dp gap).
    val rows = ((size.height.value - 28 - 18 - 6) / TaskRowHeight.value).toInt().coerceIn(1, MaxRows)
    Row(GlanceModifier.fillMaxSize().padding(14.dp)) {
        Column(
            GlanceModifier.width(102.dp).fillMaxHeight(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Logo(width = 58)
            Spacer(GlanceModifier.height(6.dp))
            ProgressRing(state, ringSize = ring.value.toInt(), detail = "${state.completedTasks}/${state.totalTasks}")
        }
        Spacer(GlanceModifier.width(14.dp))
        Column(GlanceModifier.defaultWeight().fillMaxHeight()) {
            Row(GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    context.getString(R.string.widget_upcoming_title),
                    style = TextStyle(color = WidgetStyle.title, fontSize = 13.sp, fontWeight = FontWeight.Bold),
                    modifier = GlanceModifier.defaultWeight(),
                )
                Text(
                    "${state.completedTasks}/${state.totalTasks}",
                    style = TextStyle(color = WidgetStyle.textGray, fontSize = 10.sp, fontWeight = FontWeight.Medium),
                )
            }
            Spacer(GlanceModifier.height(6.dp))
            if (state.upcomingTasks.isEmpty()) {
                CompletedState(state)
            } else {
                val tasks = state.upcomingTasks
                // When they don't all fit, the last row says how many are left instead.
                val shown = if (tasks.size > rows) (rows - 1).coerceAtLeast(1) else tasks.size
                Column(GlanceModifier.fillMaxWidth()) {
                    tasks.take(shown).forEach { task -> TaskRow(task, interactive) }
                    if (tasks.size > shown) MoreRow(tasks.size - shown)
                }
            }
        }
    }
}

@Composable
private fun TaskRow(task: TrackerWidgetState.UpcomingTask, interactive: Boolean) {
    val context = LocalContext.current
    var modifier = GlanceModifier.fillMaxWidth().height(TaskRowHeight)
    if (interactive) {
        val description = context.getString(R.string.widget_toggle_task_accessibility, task.name)
        modifier = modifier
            .clickable(actionRunCallback<ToggleTaskAction>(actionParametersOf(ToggleTaskAction.TaskId to task.id)))
            .semantics { contentDescription = description }
    }
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        Image(
            ImageProvider(R.drawable.widget_task_circle),
            contentDescription = null,
            colorFilter = ColorFilter.tint(WidgetStyle.lightGreen),
            modifier = GlanceModifier.size(14.dp),
        )
        Spacer(GlanceModifier.width(7.dp))
        Text(task.name, style = TextStyle(color = WidgetStyle.title, fontSize = 12.sp), maxLines = 1)
    }
}

@Composable
private fun MoreRow(count: Int) {
    Row(GlanceModifier.fillMaxWidth().height(TaskRowHeight), verticalAlignment = Alignment.CenterVertically) {
        Spacer(GlanceModifier.width(21.dp))
        Text(
            LocalContext.current.getString(R.string.widget_remaining_format, count),
            style = TextStyle(color = WidgetStyle.textGray, fontSize = 11.sp, fontWeight = FontWeight.Medium),
            maxLines = 1,
        )
    }
}

private val TaskRowHeight = 22.dp

/** Glance allows at most 10 children in a column. */
private const val MaxRows = 10

@Composable
private fun CompletedState(state: TrackerWidgetState) {
    val context = LocalContext.current
    val hasTasks = state.totalTasks > 0
    val title = if (hasTasks) R.string.widget_complete_title else R.string.widget_no_tasks_title
    val detail = if (hasTasks) completionMessage(context) else context.getString(R.string.widget_add_tasks_hint)
    Row(GlanceModifier.fillMaxWidth().padding(vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
        Image(
            ImageProvider(if (hasTasks) R.drawable.widget_complete else R.drawable.widget_add_tasks),
            contentDescription = null,
            colorFilter = ColorFilter.tint(WidgetStyle.lightGreen),
            modifier = GlanceModifier.size(20.dp),
        )
        Spacer(GlanceModifier.width(8.dp))
        Column(GlanceModifier.defaultWeight()) {
            Text(
                context.getString(title),
                style = TextStyle(color = WidgetStyle.title, fontSize = 12.sp, fontWeight = FontWeight.Medium),
                maxLines = 1,
            )
            Text(detail, style = TextStyle(color = WidgetStyle.textGray, fontSize = 10.sp), maxLines = 2)
        }
    }
}

/** One of five encouraging lines, changing every 15 minutes. */
private fun completionMessage(context: Context): String {
    val messages = listOf(
        R.string.widget_completion_1, R.string.widget_completion_2, R.string.widget_completion_3,
        R.string.widget_completion_4, R.string.widget_completion_5,
    )
    val seed = (System.currentTimeMillis() / (15 * 60 * 1000)).toInt()
    return context.getString(messages[Math.floorMod(seed, messages.size)])
}

@Composable
private fun ProgressRing(state: TrackerWidgetState, ringSize: Int, detail: String) {
    val context = LocalContext.current
    Box(GlanceModifier.size(ringSize.dp), contentAlignment = Alignment.Center) {
        Image(
            ImageProvider(WidgetStyle.progressRing(context, state.progress, ringSize)),
            contentDescription = null,
            modifier = GlanceModifier.fillMaxSize(),
        )
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                "${state.percent}%",
                style = TextStyle(color = WidgetStyle.title, fontSize = if (ringSize >= 80) 20.sp else 16.sp, fontWeight = FontWeight.Bold),
            )
            Text(detail, style = TextStyle(color = WidgetStyle.textGray, fontSize = 10.sp), maxLines = 1)
        }
    }
}

@Composable
internal fun Logo(width: Int) {
    Image(
        ImageProvider(R.drawable.hidayah_logo),
        contentDescription = null,
        contentScale = ContentScale.Fit,
        modifier = GlanceModifier.width(width.dp).height((width / 2).dp),
    )
}
