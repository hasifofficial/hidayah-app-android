package com.hasifofficial.hidayah.features.tracker.achievements

import android.content.Context
import android.content.Intent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.hasifofficial.hidayah.R
import com.hasifofficial.hidayah.app.LocalAppContainer
import com.hasifofficial.hidayah.core.models.tracker.TrackerBadge
import com.hasifofficial.hidayah.core.models.tracker.TrackerStats
import com.hasifofficial.hidayah.features.tracker.components.TrackerColors
import com.hasifofficial.hidayah.features.tracker.components.TrackerProgressBar
import com.hasifofficial.hidayah.features.tracker.components.trackerCard
import com.hasifofficial.hidayah.features.tracker.components.trackerHeroCard
import com.hasifofficial.hidayah.shared.ui.components.AppTopBar
import com.hasifofficial.hidayah.shared.ui.components.ContentWidth
import com.hasifofficial.hidayah.shared.ui.components.LevelColor
import com.hasifofficial.hidayah.shared.ui.components.SymbolIcon
import com.hasifofficial.hidayah.shared.ui.components.isWideLayout
import com.hasifofficial.hidayah.shared.ui.modifiers.loadAnimation
import com.hasifofficial.hidayah.shared.ui.modifiers.rememberReduceMotion
import com.hasifofficial.hidayah.shared.ui.theme.AppColors

/**
 * Achievements (iOS `TrackerAchievementsView`): the level card (opens Levels), streak and
 * task stats, and the badge medals, each unlocked one shareable.
 */
@Composable
fun TrackerAchievementsScreen(
    onOpenLevels: () -> Unit, onBack: () -> Unit,
) {
    val container = LocalAppContainer.current
    val viewModel = viewModel { TrackerAchievementsViewModel(container.taskManager) }
    val context = LocalContext.current
    val resources = LocalResources.current
    val stats = viewModel.stats
    val columns = if (isWideLayout) 4 else 2

    Scaffold(
        containerColor = AppColors.current.appBackground,
        topBar = {
            AppTopBar(
                title = stringResource(R.string.tracker_achievements_title),
                onBack = onBack,
                actions = {
                    IconButton(onClick = { share(context, viewModel.shareSummary(resources)) }) {
                        Icon(SymbolIcon.vector("square.and.arrow.up"), contentDescription = stringResource(R.string.tracker_share_achievements))
                    }
                },
            )
        },
    ) { padding ->
        ContentWidth(maxWidth = 1000.dp, modifier = Modifier.fillMaxSize().padding(padding)) {
            Column(
                Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 32.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp),
            ) {
                LevelCard(stats, onOpenLevels, Modifier.loadAnimation(offset = 14.dp))
                SummaryGrid(stats, columns, Modifier.loadAnimation(delayMillis = 50))
                Column(Modifier.loadAnimation(delayMillis = 100), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            stringResource(R.string.tracker_badges_title),
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold,
                            color = AppColors.current.title,
                            modifier = Modifier.weight(1f).semantics { heading() },
                        )
                        Text(
                            stringResource(R.string.tracker_badges_unlocked_count, stats.unlockedBadges.size, viewModel.badges.size),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = AppColors.current.textGray,
                        )
                    }
                    viewModel.badges.chunked(columns).forEach { row ->
                        Row(Modifier.height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            row.forEach { badge ->
                                BadgeCard(
                                    badge = badge,
                                    stats = stats,
                                    onShare = { share(context, viewModel.shareText(badge, resources)) },
                                    modifier = Modifier.weight(1f).fillMaxHeight(),
                                )
                            }
                            repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
                        }
                    }
                }
            }
        }
    }
}

private fun share(context: Context, text: String) {
    val send = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text)
    runCatching { context.startActivity(Intent.createChooser(send, null)) }
}

@Composable
private fun LevelCard(stats: TrackerStats, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val colors = AppColors.current
    val levelColor = LevelColor.forLevel(stats.level)
    val levelsLabel = stringResource(R.string.tracker_levels_title)
    Column(
        modifier
            .fillMaxWidth()
            .trackerHeroCard(tint = levelColor, cornerRadius = 20.dp, borderAlpha = 0.2f)
            .clickable(role = Role.Button, onClickLabel = levelsLabel, onClick = onClick)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    stringResource(R.string.tracker_level_format, stats.level),
                    fontSize = 21.sp,
                    fontWeight = FontWeight.Bold,
                    color = colors.title,
                )
                Text(stringResource(R.string.tracker_points_format, stats.totalPoints), fontSize = 13.sp, color = colors.textGray)
            }
            Box(contentAlignment = Alignment.Center) {
                Box(Modifier.size(64.dp).blur(12.dp).background(levelColor.copy(alpha = 0.22f), CircleShape))
                BadgeMedal(icon = "trophy.fill", medalColors = listOf(levelColor, levelColor.copy(alpha = 0.7f)), unlocked = true, size = 62.dp)
            }
            Icon(SymbolIcon.vector("chevron.right"), contentDescription = null, tint = colors.textGray, modifier = Modifier.size(18.dp))
        }
        TrackerProgressBar(stats.progressToNextLevel, color = levelColor, height = 4.dp)
        stats.nextLevelPoints?.let {
            Text(stringResource(R.string.tracker_next_level_format, it), fontSize = 12.sp, color = colors.textGray)
        }
    }
}

@Composable
private fun SummaryGrid(stats: TrackerStats, columns: Int, modifier: Modifier = Modifier) {
    val items = listOf(
        SummaryItem(R.string.tracker_stats_current_streak, stats.currentStreak, "flame.fill", TrackerColors.orange),
        SummaryItem(R.string.tracker_stats_longest_streak, stats.longestStreak, "flame", TrackerColors.orange),
        SummaryItem(R.string.tracker_stats_perfect_days, stats.perfectDays, "star.circle.fill", TrackerColors.yellow),
        SummaryItem(R.string.tracker_stats_completed_tasks, stats.totalCompletedTasks, "checkmark.circle.fill", AppColors.current.lightGreen),
    )
    Column(modifier, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        items.chunked(columns).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                row.forEach { SummaryCard(it, Modifier.weight(1f)) }
            }
        }
    }
}

private data class SummaryItem(val titleRes: Int, val value: Int, val icon: String, val color: Color)

@Composable
private fun SummaryCard(item: SummaryItem, modifier: Modifier = Modifier) {
    val colors = AppColors.current
    Column(
        modifier
            .trackerCard(cornerRadius = 16.dp)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Icon(SymbolIcon.vector(item.icon), contentDescription = null, tint = item.color, modifier = Modifier.size(22.dp))
        Text("${item.value}", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = colors.title)
        Text(stringResource(item.titleRes), fontSize = 12.sp, color = colors.textGray, maxLines = 2, modifier = Modifier.fillMaxWidth())
    }
}

private val TrackerBadge.medalColors: List<Color>
    get() = when (this) {
        TrackerBadge.FIRST_STEP -> listOf(Color(0xFF47B881), TrackerColors.teal)
        TrackerBadge.STREAK3, TrackerBadge.STREAK7, TrackerBadge.STREAK30 -> listOf(TrackerColors.orange, TrackerColors.red)
        TrackerBadge.PERFECT_DAY, TrackerBadge.PERFECT_TEN -> listOf(TrackerColors.yellow, TrackerColors.orange)
        TrackerBadge.CENTURY, TrackerBadge.DEVOTED -> listOf(TrackerColors.gold, TrackerColors.brown)
    }

@Composable
private fun BadgeCard(badge: TrackerBadge, stats: TrackerStats, onShare: () -> Unit, modifier: Modifier = Modifier) {
    val colors = AppColors.current
    val unlocked = badge in stats.unlockedBadges
    val first = badge.medalColors.first()
    val shape = RoundedCornerShape(18.dp)
    Column(
        modifier
            .heightIn(min = 185.dp)
            .alpha(if (unlocked) 1f else 0.78f)
            .clip(shape)
            .background(
                if (unlocked) {
                    Brush.linearGradient(listOf(first.copy(alpha = 0.12f), colors.backgroundGray))
                } else {
                    Brush.linearGradient(listOf(colors.backgroundGray, colors.backgroundGray))
                },
            )
            .border(1.dp, if (unlocked) first.copy(alpha = 0.2f) else colors.textGray.copy(alpha = 0.06f), shape)
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(verticalAlignment = Alignment.Top) {
            BadgeMedal(icon = badge.icon, medalColors = badge.medalColors, unlocked = unlocked)
            Spacer(Modifier.weight(1f))
            if (unlocked) {
                Box(
                    Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .clickable(role = Role.Button, onClick = onShare),
                    contentAlignment = Alignment.Center,
                ) {
                    Box(Modifier.size(28.dp).background(colors.lightGreen.copy(alpha = 0.12f), CircleShape), contentAlignment = Alignment.Center) {
                        Icon(
                            SymbolIcon.vector("square.and.arrow.up"),
                            contentDescription = stringResource(R.string.tracker_share_badge),
                            tint = colors.lightGreen,
                            modifier = Modifier.size(14.dp),
                        )
                    }
                }
            } else {
                Box(Modifier.size(28.dp).background(colors.textGray.copy(alpha = 0.08f), CircleShape), contentAlignment = Alignment.Center) {
                    Icon(SymbolIcon.vector("lock.fill"), contentDescription = null, tint = colors.textGray.copy(alpha = 0.7f), modifier = Modifier.size(12.dp))
                }
            }
        }
        Text(
            stringResource(badge.titleRes),
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            color = if (unlocked) colors.title else colors.textGray,
        )
        Text(stringResource(badge.detailRes), fontSize = 11.sp, color = colors.textGray, maxLines = 3)
        if (!unlocked) {
            TrackerProgressBar(stats.progress(badge), height = 4.dp)
        }
    }
}

/**
 * A glossy medal (iOS `BadgeMedalView`): gradient disc with a light rim and highlight, a
 * shimmer sweep and springy entrance when unlocked, and a small lock when not.
 */
@Composable
private fun BadgeMedal(icon: String, medalColors: List<Color>, unlocked: Boolean, size: Dp = 76.dp) {
    val colors = AppColors.current
    val reduceMotion = rememberReduceMotion()
    val scale = remember { Animatable(if (reduceMotion) 1f else 0.82f) }
    val shimmer = remember { Animatable(-1f) }
    val sizePx = with(LocalDensity.current) { size.toPx() }

    LaunchedEffect(Unit) {
        if (reduceMotion) return@LaunchedEffect
        scale.animateTo(1f, spring(dampingRatio = 0.65f, stiffness = Spring.StiffnessLow))
    }
    LaunchedEffect(unlocked) {
        if (unlocked && !reduceMotion) shimmer.animateTo(1f, tween(durationMillis = 1100, delayMillis = 200))
    }

    val fill = if (unlocked) medalColors else listOf(colors.textGray.copy(alpha = 0.28f), colors.textGray.copy(alpha = 0.12f))
    val rim = if (unlocked) {
        listOf(
            Color.White.copy(alpha = 0.8f),
            medalColors.first().copy(alpha = 0.3f),
            Color.White.copy(alpha = 0.45f),
            medalColors.last().copy(alpha = 0.25f),
            Color.White.copy(alpha = 0.8f),
        )
    } else {
        listOf(Color.White.copy(alpha = 0.35f), colors.textGray.copy(alpha = 0.2f), Color.White.copy(alpha = 0.25f))
    }

    Box(
        Modifier
            .size(size)
            .graphicsLayer {
                scaleX = scale.value
                scaleY = scale.value
                rotationX = -5f
                rotationY = -5f
                cameraDistance = 12f * density
            },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier
                .matchParentSize()
                .offset(y = 4.dp)
                .blur(5.dp)
                .background(Color.Black.copy(alpha = if (unlocked) 0.16f else 0.06f), CircleShape),
        )
        Box(
            Modifier
                .matchParentSize()
                .clip(CircleShape)
                .background(Brush.linearGradient(fill))
                .border(2.5.dp, Brush.sweepGradient(rim), CircleShape),
        ) {
            Canvas(Modifier.matchParentSize()) {
                drawCircle(
                    Brush.radialGradient(
                        listOf(Color.White.copy(alpha = if (unlocked) 0.3f else 0.12f), Color.Transparent),
                        center = Offset.Zero,
                        radius = this.size.minDimension * 0.7f,
                    ),
                )
            }
            if (unlocked) {
                Box(
                    Modifier
                        .align(Alignment.Center)
                        .width(size * 0.16f)
                        .fillMaxHeight()
                        .graphicsLayer {
                            translationX = shimmer.value * sizePx * 0.55f
                            rotationZ = 28f
                            scaleY = 1.5f
                        }
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.White.copy(alpha = 0f), Color.White.copy(alpha = 0.55f), Color.White.copy(alpha = 0f)),
                            ),
                        ),
                )
            }
        }
        Icon(
            SymbolIcon.vector(icon),
            contentDescription = null,
            tint = if (unlocked) Color.White else colors.textGray,
            modifier = Modifier.size(size * 0.36f),
        )
        if (!unlocked) {
            Box(
                Modifier
                    .offset(x = size * 0.28f, y = size * 0.28f)
                    .size(20.dp)
                    .border(2.dp, colors.backgroundGray, CircleShape)
                    .padding(2.dp)
                    .background(colors.textGray, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(SymbolIcon.vector("lock.fill"), contentDescription = null, tint = Color.White, modifier = Modifier.size(9.dp))
            }
        }
    }
}
