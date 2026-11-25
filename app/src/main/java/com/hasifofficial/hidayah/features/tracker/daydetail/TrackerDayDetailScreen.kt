package com.hasifofficial.hidayah.features.tracker.daydetail

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridItemSpan
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.hasifofficial.hidayah.R
import com.hasifofficial.hidayah.app.LocalAppContainer
import com.hasifofficial.hidayah.core.models.tracker.TrackerDayRecord
import com.hasifofficial.hidayah.features.tracker.components.TrackerCategoryIconTile
import com.hasifofficial.hidayah.features.tracker.components.TrackerColors
import com.hasifofficial.hidayah.features.tracker.components.TrackerProgressBar
import com.hasifofficial.hidayah.features.tracker.components.TrackerRing
import com.hasifofficial.hidayah.features.tracker.components.trackerCard
import com.hasifofficial.hidayah.features.tracker.components.trackerHeroCard
import com.hasifofficial.hidayah.shared.ui.components.AppTopBar
import com.hasifofficial.hidayah.shared.ui.components.ContentWidth
import com.hasifofficial.hidayah.shared.ui.components.Illustration
import com.hasifofficial.hidayah.shared.ui.components.IllustrationImage
import com.hasifofficial.hidayah.shared.ui.components.SymbolIcon
import com.hasifofficial.hidayah.shared.ui.modifiers.loadAnimation
import com.hasifofficial.hidayah.shared.ui.theme.AppColors

/**
 * A day's saved progress: dates, completion ring, tasks and
 * points, then that day's tasks by category.
 */
@Composable
fun TrackerDayDetailScreen(
    dayKey: String, onBack: () -> Unit,
) {
    val container = LocalAppContainer.current
    val viewModel = viewModel { TrackerDayDetailViewModel(container.taskManager, dayKey) }
    val resources = LocalResources.current
    val record = viewModel.record
    val groups = viewModel.groupedTasks

    Scaffold(
        containerColor = AppColors.current.appBackground,
        topBar = { AppTopBar(title = stringResource(R.string.tracker_day_detail_title), onBack = onBack) },
    ) { padding ->
        // One vertical list on every screen size; on tablets it is centred and kept to a readable width.
        ContentWidth(maxWidth = 760.dp, modifier = Modifier.fillMaxSize()) {
            LazyVerticalStaggeredGrid(
                columns = StaggeredGridCells.Fixed(1),
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = padding.calculateTopPadding() + 16.dp,
                    bottom = padding.calculateBottomPadding() + 16.dp,
                ),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalItemSpacing = 16.dp,
                modifier = Modifier.fillMaxSize(),
            ) {
                item(key = "hero", span = StaggeredGridItemSpan.FullLine) {
                    HeroCard(viewModel, record, Modifier.loadAnimation(offset = 14.dp))
                }
                if (record == null) {
                    item(key = "empty", span = StaggeredGridItemSpan.FullLine) {
                        EmptyState(Modifier.loadAnimation(delayMillis = 80))
                    }
                } else {
                    groups.forEachIndexed { index, group ->
                        item(key = group.categoryID) {
                            CategoryCard(
                                name = viewModel.categoryName(group, resources),
                                group = group,
                                modifier = Modifier.loadAnimation(delayMillis = minOf(index * 40, 300), offset = 12.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HeroCard(viewModel: TrackerDayDetailViewModel, record: TrackerDayRecord?, modifier: Modifier = Modifier) {
    val colors = AppColors.current
    val progress = record?.progress ?: 0.0
    Column(
        modifier
            .fillMaxWidth()
            .trackerHeroCard()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
            TrackerRing(progress = progress, size = 78.dp, lineWidth = 7.dp) {
                Text("${(progress * 100).toInt()}%", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = colors.title)
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    viewModel.gregorianDateText,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = colors.title,
                    modifier = Modifier.semantics { heading() },
                )
                Text(viewModel.islamicDateText, fontSize = 12.sp, color = colors.textGray)
                if (record?.isPerfectDay == true) {
                    Row(
                        Modifier.padding(top = 2.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(SymbolIcon.vector("star.fill"), contentDescription = null, tint = TrackerColors.orange, modifier = Modifier.size(13.dp))
                        Text(
                            stringResource(R.string.tracker_day_perfect_title),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = TrackerColors.orange,
                        )
                    }
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            MetricTile(
                value = "${record?.completedCount ?: 0}/${record?.totalCount ?: 0}",
                label = stringResource(R.string.tracker_day_tasks_label),
                icon = "checkmark.circle.fill",
                color = colors.lightGreen,
                modifier = Modifier.weight(1f),
            )
            MetricTile(
                value = "${record?.points ?: 0}",
                label = stringResource(R.string.tracker_day_points_label),
                icon = "bolt.fill",
                color = TrackerColors.yellow,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun MetricTile(value: String, label: String, icon: String, color: androidx.compose.ui.graphics.Color, modifier: Modifier = Modifier) {
    val colors = AppColors.current
    Row(
        modifier
            .clip(RoundedCornerShape(12.dp))
            .background(colors.appBackground.copy(alpha = 0.45f))
            .padding(horizontal = 12.dp, vertical = 9.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(SymbolIcon.vector(icon), contentDescription = null, tint = color, modifier = Modifier.size(16.dp))
        Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
            Text(value, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = colors.title)
            Text(label, fontSize = 10.sp, fontWeight = FontWeight.Medium, color = colors.textGray)
        }
    }
}

@Composable
private fun CategoryCard(name: String, group: TrackerDayGroup, modifier: Modifier = Modifier) {
    val colors = AppColors.current
    Column(
        modifier
            .fillMaxWidth()
            .trackerCard()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
            TrackerCategoryIconTile(group.icon)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    name,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.title,
                    modifier = Modifier.semantics { heading() },
                )
                Text(
                    stringResource(R.string.tracker_tasks_completed_format, group.completed, group.tasks.size),
                    fontSize = 11.sp,
                    color = colors.textGray,
                )
            }
        }
        TrackerProgressBar(group.progress)
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            group.tasks.forEach { task ->
                Row(
                    Modifier.padding(vertical = 5.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        SymbolIcon.vector(if (task.isCompleted) "checkmark.circle.fill" else "circle"),
                        contentDescription = null,
                        tint = if (task.isCompleted) colors.lightGreen else colors.textGray.copy(alpha = 0.5f),
                        modifier = Modifier.size(22.dp),
                    )
                    Text(
                        task.name,
                        fontSize = 14.sp,
                        color = if (task.isCompleted) colors.textGray else colors.title,
                        textDecoration = if (task.isCompleted) TextDecoration.LineThrough else null,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

@Composable
private fun EmptyState(modifier: Modifier = Modifier) {
    val colors = AppColors.current
    Column(
        modifier.fillMaxWidth().padding(vertical = 24.dp, horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        IllustrationImage(Illustration.calendar, Illustration.emptyStateSize)
        Text(
            stringResource(R.string.tracker_day_empty_title),
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
            color = colors.title,
            textAlign = TextAlign.Center,
        )
        Text(stringResource(R.string.tracker_day_empty_subtitle), fontSize = 14.sp, color = colors.textGray, textAlign = TextAlign.Center)
    }
}
