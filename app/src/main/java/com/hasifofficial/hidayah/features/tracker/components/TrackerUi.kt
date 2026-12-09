package com.hasifofficial.hidayah.features.tracker.components

import android.icu.util.ULocale
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hasifofficial.hidayah.R
import com.hasifofficial.hidayah.shared.services.AppLocale
import com.hasifofficial.hidayah.shared.ui.components.LevelColor
import com.hasifofficial.hidayah.shared.ui.components.SymbolIcon
import com.hasifofficial.hidayah.shared.ui.theme.AppColors
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Date
import java.util.Locale

/** The system-style colours the tracker uses for stats and medals. */
object TrackerColors {
    val orange = Color(0xFFFF9500)
    val yellow = Color(0xFFFFCC00)
    val red = Color(0xFFFF3B30)
    val teal = Color(0xFF30B0C7)
    val brown = Color(0xFFA2845E)
    val gold = Color(0.83f, 0.64f, 0.22f)
}

/** Dates as the tracker shows them: "24 November 2026" and the Hijri date in the app's language. */
object TrackerDateText {
    fun gregorian(date: LocalDate, locale: Locale = Locale.getDefault()): String =
        date.format(DateTimeFormatter.ofPattern("d MMMM yyyy", locale))

    fun islamic(date: LocalDate, locale: Locale = AppLocale.current()): String {
        val calendarLocale = ULocale.forLocale(locale).setKeywordValue("calendar", "islamic")
        val formatter = android.icu.text.SimpleDateFormat("d MMMM yyyy", calendarLocale)
        return formatter.format(Date.from(date.atStartOfDay(ZoneId.systemDefault()).toInstant()))
    }

    fun month(month: YearMonth, locale: Locale = Locale.getDefault()): String =
        month.format(DateTimeFormatter.ofPattern("LLLL yyyy", locale))
}

/**
 * A circular progress ring with a faint track, drawn from 12 o'clock.
 * Put the label inside with [content].
 */
@Composable
fun TrackerRing(
    progress: Double,
    modifier: Modifier = Modifier,
    size: Dp = 92.dp,
    lineWidth: Dp = 8.dp,
    color: Color = AppColors.current.lightGreen,
    trackAlpha: Float = 0.16f,
    trackColor: Color = color,
    animationMillis: Int = 350,
    content: @Composable BoxScope.() -> Unit = {},
) {
    val animated by animateFloatAsState(
        targetValue = progress.toFloat().coerceIn(0f, 1f),
        animationSpec = tween(animationMillis),
        label = "trackerRing",
    )
    Box(modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(Modifier.size(size)) {
            val stroke = lineWidth.toPx()
            val inset = stroke / 2
            val arcSize = Size(this.size.width - stroke, this.size.height - stroke)
            drawArc(
                color = trackColor.copy(alpha = trackAlpha),
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(stroke),
            )
            if (animated > 0f) {
                drawArc(
                    color = color,
                    startAngle = -90f,
                    sweepAngle = 360f * animated,
                    useCenter = false,
                    topLeft = Offset(inset, inset),
                    size = arcSize,
                    style = Stroke(stroke, cap = StrokeCap.Round),
                )
            }
        }
        content()
    }
}

/**
 * Home's small tracker ring: today's "3/12" inside a 58dp ring.
 * TalkBack reads "3 of 12 done".
 */
@Composable
fun TrackerHomeProgressRing(completed: Int, total: Int, modifier: Modifier = Modifier) {
    val colors = AppColors.current
    val progress = if (total > 0) completed.toDouble() / total else 0.0
    val description = stringResource(R.string.home_tracker_progress_format, completed, total)
    TrackerRing(
        progress = progress,
        size = 58.dp,
        lineWidth = 6.dp,
        animationMillis = 400,
        modifier = modifier.clearAndSetSemantics { contentDescription = description },
    ) {
        Text(
            "$completed/$total",
            fontSize = if (total >= 100) 10.sp else 12.sp,
            fontWeight = FontWeight.Bold,
            color = colors.title,
            maxLines = 1,
            modifier = Modifier.padding(9.dp),
        )
    }
}

/** "★ Level 3" in a pill tinted with that level's colour, as on Home. */
@Composable
fun TrackerLevelPill(level: Int, modifier: Modifier = Modifier) {
    val color = LevelColor.forLevel(level)
    Row(
        modifier
            .background(color.copy(alpha = 0.14f), CircleShape)
            .padding(horizontal = 8.dp, vertical = 3.dp),
        horizontalArrangement = Arrangement.spacedBy(3.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(SymbolIcon.vector("star.circle.fill"), contentDescription = null, tint = color, modifier = Modifier.size(11.dp))
        Text(
            stringResource(R.string.home_tracker_level_format, level),
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            color = color,
            maxLines = 1,
        )
    }
}

/** A small stat: coloured icon, bold value and a grey label (summary card, calendar). */
@Composable
fun TrackerStatTile(
    icon: String,
    value: String,
    label: String,
    color: Color,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
) {
    val colors = AppColors.current
    val shape = RoundedCornerShape(12.dp)
    Column(
        modifier
            .clip(shape)
            .background(colors.appBackground.copy(alpha = 0.45f))
            .then(if (onClick != null) Modifier.clickable(role = Role.Button, onClick = onClick) else Modifier)
            .padding(vertical = 8.dp, horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        Icon(SymbolIcon.vector(icon), contentDescription = null, tint = color, modifier = Modifier.size(16.dp))
        Text(value, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = colors.title, maxLines = 1)
        Text(
            label,
            fontSize = 10.sp,
            fontWeight = FontWeight.Medium,
            color = colors.textGray,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/** A thin capsule progress bar (category cards, level and badge progress). */
@Composable
fun TrackerProgressBar(
    progress: Double,
    modifier: Modifier = Modifier,
    color: Color = AppColors.current.lightGreen,
    height: Dp = 5.dp,
) {
    val colors = AppColors.current
    val animated by animateFloatAsState(progress.toFloat().coerceIn(0f, 1f), tween(250), label = "trackerBar")
    Box(
        modifier
            .fillMaxWidth()
            .height(height)
            .clip(CircleShape)
            .background(colors.textGray.copy(alpha = 0.14f)),
    ) {
        if (animated > 0f) {
            Box(
                Modifier
                    .fillMaxWidth(animated)
                    .height(height)
                    .clip(CircleShape)
                    .background(color),
            )
        }
    }
}

/** The 36dp tinted rounded tile holding a category icon. */
@Composable
fun TrackerCategoryIconTile(icon: String, modifier: Modifier = Modifier, color: Color = AppColors.current.lightGreen) {
    Box(
        modifier.size(36.dp).background(color.copy(alpha = 0.12f), RoundedCornerShape(10.dp)),
        contentAlignment = Alignment.Center,
    ) {
        Icon(SymbolIcon.vector(icon), contentDescription = null, tint = color, modifier = Modifier.size(18.dp))
    }
}

/** The hero card look: a tint fading into grey, with a faint tinted border. */
@Composable
fun Modifier.trackerHeroCard(
    tint: Color = AppColors.current.lightGreen,
    cornerRadius: Dp = 24.dp,
    tintAlpha: Float = 0.14f,
    borderAlpha: Float = 0.16f,
): Modifier {
    val colors = AppColors.current
    val shape = RoundedCornerShape(cornerRadius)
    return this
        .clip(shape)
        .background(Brush.linearGradient(listOf(tint.copy(alpha = tintAlpha), colors.backgroundGray)))
        .border(1.dp, tint.copy(alpha = borderAlpha), shape)
}

/** The plain grey card used for categories and stats. */
@Composable
fun Modifier.trackerCard(cornerRadius: Dp = 20.dp): Modifier {
    val colors = AppColors.current
    val shape = RoundedCornerShape(cornerRadius)
    return this
        .clip(shape)
        .background(colors.backgroundGray)
        .border(1.dp, colors.textGray.copy(alpha = 0.06f), shape)
}
