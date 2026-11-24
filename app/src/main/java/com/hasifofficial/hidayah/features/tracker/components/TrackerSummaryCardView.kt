package com.hasifofficial.hidayah.features.tracker.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hasifofficial.hidayah.R
import com.hasifofficial.hidayah.core.models.tracker.TrackerStats
import com.hasifofficial.hidayah.core.tracker.TaskManager
import com.hasifofficial.hidayah.shared.ui.components.LevelColor
import com.hasifofficial.hidayah.shared.ui.theme.AppColors
import java.time.LocalDate

/**
 * Today's tracker summary (iOS `TrackerSummaryCardView`): a progress ring with the percentage,
 * today's Gregorian and Hijri dates, and streak / level / points tiles. Tapping the level tile
 * calls [onSelectLevel].
 */
@Composable
fun TrackerSummaryCard(
    completed: Int,
    total: Int,
    stats: TrackerStats,
    modifier: Modifier = Modifier,
    onSelectLevel: () -> Unit = {},
) {
    val colors = AppColors.current
    val progress = if (total > 0) completed.toDouble() / total else 0.0
    val today = LocalDate.now()
    val gregorian = remember(today) { TrackerDateText.gregorian(today) }
    val islamic = remember(today) { TrackerDateText.islamic(today) }

    Column(
        modifier
            .fillMaxWidth()
            .trackerHeroCard()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
            TrackerRing(progress = progress) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("${(progress * 100).toInt()}%", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = colors.title)
                    Text("$completed/$total", fontSize = 10.sp, fontWeight = FontWeight.Medium, color = colors.textGray)
                }
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    stringResource(R.string.tracker_today_title).uppercase(),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = colors.textGray,
                )
                Text(
                    gregorian,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = colors.title,
                    modifier = Modifier.semantics { heading() },
                )
                Text(islamic, fontSize = 12.sp, color = colors.textGray)
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TrackerStatTile(
                icon = "flame.fill",
                value = "${stats.currentStreak}",
                label = stringResource(R.string.tracker_streak_label),
                color = TrackerColors.orange,
                modifier = Modifier.weight(1f),
            )
            TrackerStatTile(
                icon = "star.circle.fill",
                value = "${stats.level}",
                label = stringResource(R.string.tracker_level_label),
                color = LevelColor.forLevel(stats.level),
                modifier = Modifier.weight(1f),
                onClick = onSelectLevel,
            )
            TrackerStatTile(
                icon = "bolt.fill",
                value = "${stats.totalPoints}",
                label = stringResource(R.string.tracker_points_label),
                color = TrackerColors.yellow,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

/** [TrackerSummaryCard] for today's tasks in [taskManager]; recomposes as they change. */
@Composable
fun TrackerSummaryCard(
    taskManager: TaskManager,
    modifier: Modifier = Modifier,
    onSelectLevel: () -> Unit = {},
) {
    val tasks = taskManager.tasks
    TrackerSummaryCard(
        completed = tasks.count { it.isCompleted },
        total = tasks.size,
        stats = taskManager.stats,
        modifier = modifier,
        onSelectLevel = onSelectLevel,
    )
}
