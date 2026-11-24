package com.hasifofficial.hidayah.features.home.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hasifofficial.hidayah.R
import com.hasifofficial.hidayah.features.tracker.components.TrackerColors
import com.hasifofficial.hidayah.features.tracker.components.TrackerHomeProgressRing
import com.hasifofficial.hidayah.features.tracker.components.TrackerLevelPill
import com.hasifofficial.hidayah.shared.ui.components.Illustration
import com.hasifofficial.hidayah.shared.ui.components.IllustrationImage
import com.hasifofficial.hidayah.shared.ui.components.SymbolIcon
import com.hasifofficial.hidayah.shared.ui.theme.AppColors

/** A Home section title with an optional "See all" button on the right. */
@Composable
fun HomeSectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    seeAllLabel: String? = null,
    onSeeAll: (() -> Unit)? = null,
) {
    val colors = AppColors.current
    Row(
        modifier
            .fillMaxWidth()
            .padding(start = 20.dp, end = 12.dp, top = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            title,
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold,
            color = colors.title,
            modifier = Modifier.weight(1f).semantics { heading() },
        )
        if (onSeeAll != null) {
            val label = seeAllLabel ?: stringResource(R.string.home_see_all)
            Text(
                stringResource(R.string.home_see_all),
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                color = colors.lightGreen,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(onClick = onSeeAll)
                    .clearAndSetSemantics {
                        contentDescription = label
                        role = Role.Button
                    }
                    .padding(horizontal = 8.dp, vertical = 4.dp),
            )
        }
    }
}

/**
 * Today's tracker progress: a ring, a summary line, the streak and level, opening the Tracker
 * tab (iOS `HomeView.trackerCard`). [reflection] is the on-device message when one is ready.
 */
@Composable
fun HomeTrackerCard(
    completed: Int,
    total: Int,
    streak: Int,
    level: Int,
    summary: String,
    reflection: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = AppColors.current
    val shape = RoundedCornerShape(20.dp)
    Row(
        modifier
            .padding(horizontal = 16.dp)
            .fillMaxWidth()
            .clip(shape)
            .background(colors.backgroundGray)
            .border(1.dp, colors.lightGreen.copy(alpha = 0.08f), shape)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(16.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        TrackerHomeProgressRing(completed = completed, total = total)

        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                stringResource(R.string.tracker_list_header_title),
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
                color = colors.title,
            )
            AnimatedContent(
                targetState = reflection,
                transitionSpec = { fadeIn(tween(250)) togetherWith fadeOut(tween(250)) },
                label = "homeReflection",
            ) { message ->
                if (message != null) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(
                            SymbolIcon.vector("sparkles"),
                            contentDescription = null,
                            tint = colors.lightGreen,
                            modifier = Modifier.padding(top = 2.dp).size(13.dp),
                        )
                        Text(message, fontSize = 13.sp, color = colors.title)
                    }
                } else {
                    Text(summary, fontSize = 13.sp, color = colors.title)
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Row(
                    Modifier.weight(1f, fill = false),
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        SymbolIcon.vector("flame.fill"),
                        contentDescription = null,
                        tint = TrackerColors.orange,
                        modifier = Modifier.size(13.dp),
                    )
                    Text(
                        stringResource(R.string.home_tracker_streak_format, streak),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = colors.textGray,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                TrackerLevelPill(level)
            }
        }

        Icon(
            SymbolIcon.vector("chevron.right"),
            contentDescription = null,
            tint = colors.textGray,
            modifier = Modifier.size(20.dp),
        )
    }
}

/** The "See more" card ending Home's bookmark row when there are more bookmarks than shown. */
@Composable
fun HomeSeeMoreCard(onClick: () -> Unit, modifier: Modifier = Modifier) {
    val colors = AppColors.current
    val shape = RoundedCornerShape(18.dp)
    val label = stringResource(R.string.home_see_more_bookmarks_accessibility)
    Column(
        modifier
            .fillMaxHeight()
            .clip(shape)
            .background(colors.backgroundGray)
            .border(1.dp, colors.lightGreen.copy(alpha = 0.14f), shape)
            .clickable(onClick = onClick)
            .clearAndSetSemantics {
                contentDescription = label
                role = Role.Button
            }
            .padding(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterVertically),
    ) {
        Box(
            Modifier.size(40.dp).background(colors.lightGreen.copy(alpha = 0.14f), CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                SymbolIcon.vector("arrow.right"),
                contentDescription = null,
                tint = colors.lightGreen,
                modifier = Modifier.size(18.dp),
            )
        }
        Text(
            stringResource(R.string.home_see_more),
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            color = colors.title,
        )
    }
}

/** Shown in the Bookmarks section until the user saves an ayah. */
@Composable
fun HomeBookmarksEmptyState(modifier: Modifier = Modifier) {
    val colors = AppColors.current
    Row(
        modifier
            .padding(horizontal = 16.dp)
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(colors.backgroundGray)
            .padding(16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IllustrationImage(Illustration.bookmark, size = 46.dp)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                stringResource(R.string.home_bookmarks_empty),
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                color = colors.title,
            )
            Text(
                stringResource(R.string.bookmark_list_empty_list_subtitle),
                fontSize = 13.sp,
                color = colors.textGray,
            )
        }
    }
}
