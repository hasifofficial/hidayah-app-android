package com.hasifofficial.hidayah.features.tracker.levels

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.hasifofficial.hidayah.R
import com.hasifofficial.hidayah.app.LocalAppContainer
import com.hasifofficial.hidayah.core.models.tracker.TrackerLevel
import com.hasifofficial.hidayah.core.models.tracker.TrackerLevelCatalog
import com.hasifofficial.hidayah.core.models.tracker.TrackerStats
import com.hasifofficial.hidayah.features.tracker.components.TrackerColors
import com.hasifofficial.hidayah.features.tracker.components.TrackerRing
import com.hasifofficial.hidayah.features.tracker.components.trackerHeroCard
import com.hasifofficial.hidayah.shared.ui.components.AppTopBar
import com.hasifofficial.hidayah.shared.ui.components.ContentWidth
import com.hasifofficial.hidayah.shared.ui.components.LevelColor
import com.hasifofficial.hidayah.shared.ui.components.SymbolIcon
import com.hasifofficial.hidayah.shared.ui.modifiers.loadAnimation
import com.hasifofficial.hidayah.shared.ui.theme.AppColors

/**
 * The Levels screen (iOS `TrackerLevelsView`): the current level with progress to the next,
 * how points are earned, and a timeline of all ten levels in their colours.
 */
@Composable
fun TrackerLevelsScreen(
    onBack: () -> Unit,
) {
    val container = LocalAppContainer.current
    val viewModel = viewModel { TrackerLevelsViewModel(container.taskManager) }
    val stats = viewModel.stats
    val levels = viewModel.levels

    Scaffold(
        containerColor = AppColors.current.appBackground,
        topBar = { AppTopBar(title = stringResource(R.string.tracker_levels_title), onBack = onBack) },
    ) { padding ->
        ContentWidth(modifier = Modifier.fillMaxSize().padding(padding)) {
            Column(
                Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                SummaryCard(stats, Modifier.loadAnimation(offset = 14.dp))
                HowToEarnCard(Modifier.loadAnimation(delayMillis = 50))
                Column {
                    levels.forEachIndexed { index, level ->
                        LevelRow(
                            level = level,
                            stats = stats,
                            isLast = index == levels.lastIndex,
                            modifier = Modifier.loadAnimation(delayMillis = minOf(index * 30, 300), offset = 10.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SummaryCard(stats: TrackerStats, modifier: Modifier = Modifier) {
    val colors = AppColors.current
    val color = LevelColor.forLevel(stats.level)
    Column(
        modifier
            .fillMaxWidth()
            .trackerHeroCard(tint = color, tintAlpha = 0.16f, borderAlpha = 0.2f)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    stringResource(R.string.tracker_level_format, stats.level),
                    fontSize = 23.sp,
                    fontWeight = FontWeight.Bold,
                    color = colors.title,
                    modifier = Modifier.semantics { heading() },
                )
                Text(stringResource(R.string.tracker_points_format, stats.totalPoints), fontSize = 13.sp, color = colors.textGray)
            }
            TrackerRing(progress = stats.progressToNextLevel, size = 64.dp, lineWidth = 7.dp, color = color, trackAlpha = 0.18f) {
                Text("${stats.level}", fontSize = 19.sp, fontWeight = FontWeight.Bold, color = colors.title)
            }
        }
        stats.nextLevelPoints?.let {
            Text(
                stringResource(R.string.tracker_next_level_format, it),
                fontSize = 12.sp,
                color = colors.textGray,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun HowToEarnCard(modifier: Modifier = Modifier) {
    val colors = AppColors.current
    Row(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(colors.backgroundGray)
            .padding(14.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Box(
            Modifier.size(36.dp).background(TrackerColors.yellow.copy(alpha = 0.16f), RoundedCornerShape(10.dp)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(SymbolIcon.vector("bolt.fill"), contentDescription = null, tint = TrackerColors.yellow, modifier = Modifier.size(18.dp))
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(
                stringResource(R.string.tracker_levels_how_to_earn_title),
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                color = colors.title,
            )
            Text(stringResource(R.string.tracker_levels_how_to_earn_body), fontSize = 12.sp, color = colors.textGray)
        }
    }
}

@Composable
private fun LevelRow(level: TrackerLevel, stats: TrackerStats, isLast: Boolean, modifier: Modifier = Modifier) {
    val colors = AppColors.current
    val isUnlocked = stats.level >= level.number
    val isCurrent = stats.level == level.number
    val color = level.color
    val shape = RoundedCornerShape(16.dp)

    Row(
        modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min)
            .padding(bottom = if (isLast) 0.dp else 4.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(Modifier.width(32.dp).fillMaxHeight(), horizontalAlignment = Alignment.CenterHorizontally) {
            Box(Modifier.size(32.dp), contentAlignment = Alignment.Center) {
                if (isCurrent) {
                    Canvas(Modifier.size(32.dp)) {
                        drawCircle(color.copy(alpha = 0.3f), radius = size.minDimension / 2 * 1.18f, style = Stroke(5.dp.toPx()))
                    }
                }
                Box(
                    Modifier.size(32.dp).background(if (isUnlocked) color else color.copy(alpha = 0.16f), CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    if (isUnlocked) {
                        Text("${level.number}", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color.White)
                    } else {
                        Icon(SymbolIcon.vector("lock.fill"), contentDescription = null, tint = color, modifier = Modifier.size(12.dp))
                    }
                }
            }
            if (!isLast) {
                Box(
                    Modifier
                        .padding(vertical = 4.dp)
                        .width(2.dp)
                        .weight(1f)
                        .background(color.copy(alpha = if (isUnlocked) 0.35f else 0.12f)),
                )
            }
        }

        Column(
            Modifier
                .weight(1f)
                .alpha(if (isUnlocked) 1f else 0.55f)
                .clip(shape)
                .background(Brush.linearGradient(listOf(color.copy(alpha = if (isUnlocked) 0.14f else 0.06f), colors.backgroundGray)))
                .border(1.dp, color.copy(alpha = if (isCurrent) 0.45f else 0.12f), shape)
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    stringResource(TrackerLevelCatalog.titleRes(level.number)),
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (isUnlocked) colors.title else colors.textGray,
                )
                if (isCurrent) {
                    Text(
                        stringResource(R.string.tracker_levels_current),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = color,
                        modifier = Modifier
                            .background(color.copy(alpha = 0.14f), CircleShape)
                            .padding(horizontal = 7.dp, vertical = 3.dp),
                    )
                }
                Spacer(Modifier.weight(1f))
                if (isUnlocked && !isCurrent) {
                    Icon(SymbolIcon.vector("checkmark.circle.fill"), contentDescription = null, tint = color, modifier = Modifier.size(16.dp))
                }
            }
            val end = level.endPoints
            Text(
                if (end != null) {
                    stringResource(R.string.tracker_levels_points_range_format, level.startPoints, end)
                } else {
                    stringResource(R.string.tracker_levels_points_plus_format, level.startPoints)
                },
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                color = colors.textGray,
            )
            if (isCurrent) {
                Text(stringResource(R.string.tracker_levels_you_are_here), fontSize = 11.sp, color = color)
            } else if (!isUnlocked) {
                Text(stringResource(R.string.tracker_levels_reach_points_format, level.startPoints), fontSize = 11.sp, color = colors.textGray)
            }
        }
    }
}
