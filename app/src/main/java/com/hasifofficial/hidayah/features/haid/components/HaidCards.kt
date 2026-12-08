package com.hasifofficial.hidayah.features.haid.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.offset
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import com.hasifofficial.hidayah.features.explore.AppFeature
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hasifofficial.hidayah.R
import com.hasifofficial.hidayah.core.models.fasting.QadaYear
import com.hasifofficial.hidayah.core.models.haid.BleedingKind
import com.hasifofficial.hidayah.features.haid.HaidViewModel
import com.hasifofficial.hidayah.features.tracker.components.TrackerColors
import com.hasifofficial.hidayah.features.tracker.components.TrackerRing
import com.hasifofficial.hidayah.shared.ui.components.Illustration
import com.hasifofficial.hidayah.shared.ui.components.IllustrationImage
import com.hasifofficial.hidayah.shared.ui.components.SymbolIcon
import com.hasifofficial.hidayah.shared.ui.forms.AppPrimaryButton
import com.hasifofficial.hidayah.shared.ui.forms.AppSecondaryButton
import com.hasifofficial.hidayah.shared.ui.theme.AppColors

/** What is happening now, with the buttons to start or end a period. */
@Composable
fun HaidStatusCard(
    status: HaidViewModel.Status,
    canReopen: Boolean,
    onStart: () -> Unit,
    onGaveBirth: () -> Unit,
    onEnd: () -> Unit,
    onReopen: () -> Unit,
) {
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(HaidPalette.cardFill)
            .padding(18.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        val progress = status.progress
        if (progress != null) {
            Box(contentAlignment = Alignment.Center, modifier = Modifier.clearAndSetSemantics { }) {
                TrackerRing(
                    progress = progress,
                    size = 96.dp,
                    lineWidth = 8.dp,
                    color = HaidPalette.rose,
                    trackAlpha = 0.25f,
                    trackColor = HaidPalette.nifas,
                )
                IllustrationImage(Illustration.nifas, 68.dp)
            }
        } else {
            val idle = status.kind == null
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.height(if (idle) 120.dp else 96.dp).clearAndSetSemantics { },
            ) {
                HeroBackdrop()
                IllustrationImage(Illustration.haid, if (idle) 104.dp else 84.dp)
            }
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
            if (status.kind == BleedingKind.NIFAS) {
                Text(
                    stringResource(R.string.haid_nifas_congratulations),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    color = HaidPalette.rose,
                    textAlign = TextAlign.Center,
                )
            }
            Text(
                status.title,
                fontSize = if (status.kind == null) 18.sp else 26.sp,
                fontWeight = FontWeight.Bold,
                color = HaidPalette.roseText,
                textAlign = TextAlign.Center,
            )
            Text(status.detail, fontSize = 13.sp, color = HaidPalette.rose, textAlign = TextAlign.Center)
            status.expectedEnd?.let { expectedEnd ->
                Row(
                    Modifier
                        .padding(top = 4.dp)
                        .clip(CircleShape)
                        .background(HaidPalette.rose.copy(alpha = 0.12f))
                        .padding(horizontal = 10.dp, vertical = 5.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(SymbolIcon.vector("calendar.badge.clock"), contentDescription = null, tint = HaidPalette.roseText, modifier = Modifier.size(15.dp))
                    Text(expectedEnd, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = HaidPalette.roseText)
                }
            }
        }

        if (status.kind != null) {
            HaidFilledButton(stringResource(R.string.haid_action_end), onEnd)
        } else {
            HaidFilledButton(stringResource(R.string.haid_action_start), onStart)
            HaidOutlineButton(stringResource(R.string.haid_action_gave_birth), onGaveBirth)
            if (canReopen) HaidOutlineButton(stringResource(R.string.haid_action_reopen), onReopen)
        }
    }
}

@Composable
private fun HeroBackdrop() {
    Box(contentAlignment = Alignment.Center) {
        Box(Modifier.size(130.dp).blur(24.dp, BlurredEdgeTreatment.Unbounded).background(HaidPalette.rose.copy(alpha = 0.18f), CircleShape))
        Box(Modifier.size(96.dp).blur(6.dp, BlurredEdgeTreatment.Unbounded).background(Color.White.copy(alpha = 0.35f), CircleShape))
    }
}

/** A short note: guidance while a period is ongoing, or a notice about one. */
@Composable
fun HaidNoteCard(icon: String, text: String, tint: Color = AppColors.current.textGray) {
    val colors = AppColors.current
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(colors.backgroundGray)
            .padding(14.dp)
            .semantics(mergeDescendants = true) { },
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Icon(SymbolIcon.vector(icon), contentDescription = null, tint = tint, modifier = Modifier.size(18.dp))
        Text(text, fontSize = 13.sp, lineHeight = 18.sp, color = colors.title, modifier = Modifier.weight(1f))
    }
}

/** Shown once a period ends, until she taps Done. */
@Composable
fun HaidGhuslCard(reason: String?, onDone: () -> Unit) {
    val colors = AppColors.current
    val green = HaidPalette.ghuslGreen
    val shape = RoundedCornerShape(22.dp)
    var showsInfo by rememberSaveable { mutableStateOf(false) }

    Box(
        Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(Brush.linearGradient(listOf(green.copy(alpha = 0.16f), green.copy(alpha = 0.05f))))
            .border(1.dp, green.copy(alpha = 0.14f), shape),
    ) {
        // A faint drop in the corner, so the card doesn't feel flat.
        Icon(
            SymbolIcon.vector("drop.fill"),
            contentDescription = null,
            tint = green.copy(alpha = 0.07f),
            modifier = Modifier
                .align(Alignment.TopEnd)
                .offset(x = 10.dp, y = (-8).dp)
                .size(84.dp)
                .rotate(18f),
        )
        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(70.dp).clearAndSetSemantics { }, contentAlignment = Alignment.Center) {
                    Box(
                        Modifier
                            .size(84.dp)
                            .blur(16.dp, BlurredEdgeTreatment.Unbounded)
                            .background(green.copy(alpha = 0.22f), CircleShape),
                    )
                    Box(
                        Modifier
                            .size(62.dp)
                            .blur(4.dp, BlurredEdgeTreatment.Unbounded)
                            .background(Color.White.copy(alpha = 0.55f), CircleShape),
                    )
                    IllustrationImage(Illustration.ghusl, 58.dp)
                }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    reason?.let {
                        Text(
                            it,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = green,
                            modifier = Modifier
                                .padding(bottom = 2.dp)
                                .background(green.copy(alpha = 0.12f), CircleShape)
                                .padding(horizontal = 8.dp, vertical = 3.dp),
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(stringResource(R.string.haid_ghusl_title), fontSize = 20.sp, fontWeight = FontWeight.Bold, color = colors.title)
                        val infoLabel = stringResource(R.string.haid_ghusl_info_title)
                        Box(
                            Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .clickable(role = Role.Button) { showsInfo = true }
                                .semantics { contentDescription = infoLabel },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(SymbolIcon.vector("info.circle"), contentDescription = null, tint = green, modifier = Modifier.size(18.dp))
                        }
                    }
                    Text(stringResource(R.string.haid_ghusl_message), fontSize = 13.sp, lineHeight = 18.sp, color = colors.textGray)
                }
            }
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(green)
                    .clickable(role = Role.Button, onClick = onDone)
                    .padding(vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(SymbolIcon.vector("checkmark"), contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                Text(stringResource(R.string.haid_ghusl_done), fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = Color.White)
            }
        }
    }

    if (showsInfo) HaidGhuslInfoSheet(onDismiss = { showsInfo = false })
}

/** Offers to add the Ramadan days in a period to Qada Fasting. The number can be changed first. */
@Composable
fun HaidQadaOfferCard(
    message: String,
    daysText: String,
    days: Int,
    onDaysChange: (Int) -> Unit,
    onAdd: () -> Unit,
    onSkip: () -> Unit,
) {
    val colors = AppColors.current
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(colors.backgroundGray)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
            // Qada Fasting's own illustration, so it's clear where the days go.
            IllustrationImage(AppFeature.QADA.illustration, 32.dp)
            Text(stringResource(R.string.haid_qada_title), fontSize = 15.sp, fontWeight = FontWeight.Bold, color = colors.title)
        }
        Text(message, fontSize = 13.sp, lineHeight = 18.sp, color = colors.textGray)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(daysText, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = colors.title, modifier = Modifier.weight(1f))
            DayStepper(days, 1..QadaYear.MAX_OWED_DAYS, onDaysChange)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            AppPrimaryButton(
                title = stringResource(R.string.haid_qada_add),
                icon = "plus",
                isEnabled = true,
                onClick = onAdd,
                modifier = Modifier.weight(1f),
            )
            AppSecondaryButton(
                title = stringResource(R.string.haid_qada_skip),
                icon = "xmark",
                onClick = onSkip,
                modifier = Modifier.weight(1f),
            )
        }
        Text(stringResource(R.string.haid_qada_skip_hint), fontSize = 11.sp, lineHeight = 15.sp, color = colors.textGray)
    }
}

/** A − / + pair, like a SwiftUI Stepper. */
@Composable
private fun DayStepper(value: Int, range: IntRange, onValueChange: (Int) -> Unit) {
    val colors = AppColors.current
    val buttonColors = IconButtonDefaults.filledTonalIconButtonColors(
        containerColor = colors.lightGreen.copy(alpha = 0.14f),
        contentColor = colors.lightGreen,
    )
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        FilledTonalIconButton(
            onClick = { onValueChange(value - 1) },
            enabled = value > range.first,
            colors = buttonColors,
            modifier = Modifier.size(36.dp),
        ) {
            Icon(SymbolIcon.vector("minus"), contentDescription = stringResource(R.string.qada_days_decrease), modifier = Modifier.size(16.dp))
        }
        FilledTonalIconButton(
            onClick = { onValueChange(value + 1) },
            enabled = value < range.last,
            colors = buttonColors,
            modifier = Modifier.size(36.dp),
        ) {
            Icon(SymbolIcon.vector("plus"), contentDescription = stringResource(R.string.qada_days_increase), modifier = Modifier.size(16.dp))
        }
    }
}

/** When the next haid may start, or what she needs to log before it can say. */
@Composable
fun HaidEstimateCardView(card: HaidViewModel.EstimateCard) {
    val colors = AppColors.current
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(HaidPalette.cardFill)
            .padding(16.dp)
            .semantics(mergeDescendants = true) { },
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(card.title, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = HaidPalette.rose)
            card.headline?.let { Text(it, fontSize = 22.sp, fontWeight = FontWeight.Bold, color = HaidPalette.roseText) }
            card.countdown?.let { countdown ->
                if (card.isLate) {
                    Row(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(SymbolIcon.vector("clock.badge.exclamationmark"), contentDescription = null, tint = TrackerColors.orange, modifier = Modifier.size(16.dp))
                        Text(countdown, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = TrackerColors.orange)
                    }
                } else {
                    Text(countdown, fontSize = 14.sp, fontWeight = FontWeight.Medium, color = HaidPalette.roseText)
                }
            }
            card.detail?.let { Text(it, fontSize = 12.sp, lineHeight = 16.sp, color = HaidPalette.rose) }
            if (card.isLate) {
                Text(stringResource(R.string.haid_estimate_late_note), fontSize = 12.sp, lineHeight = 16.sp, color = colors.title)
            }
            if (card.mayFallInRamadan) {
                Row(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(SymbolIcon.vector("moon.stars"), contentDescription = null, tint = colors.lightGreen, modifier = Modifier.size(14.dp))
                    Text(stringResource(R.string.haid_estimate_ramadan), fontSize = 12.sp, fontWeight = FontWeight.Medium, color = colors.lightGreen)
                }
            }
            if (card.headline != null) {
                Text(
                    stringResource(R.string.haid_estimate_disclaimer),
                    fontSize = 11.sp,
                    lineHeight = 15.sp,
                    color = colors.textGray,
                    modifier = Modifier.padding(top = 2.dp),
                )
            }
        }
        IllustrationImage(Illustration.haidCalendar, 58.dp)
    }
}

/** Her cycle in numbers: average lengths, range and regularity, two to a row. */
@Composable
fun HaidStatsCardView(card: HaidViewModel.StatsCard) {
    val colors = AppColors.current
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(colors.backgroundGray)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(stringResource(R.string.haid_stats_title), fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = HaidPalette.rose)
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            card.tiles.chunked(2).forEach { row ->
                Row(Modifier.height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    row.forEach { tile ->
                        Column(
                            Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(14.dp))
                                .background(HaidPalette.rose.copy(alpha = 0.08f))
                                .padding(12.dp)
                                .semantics(mergeDescendants = true) { },
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Text(tile.value, fontSize = 18.sp, fontWeight = FontWeight.Bold, color = HaidPalette.roseText, maxLines = 1)
                            Text(tile.label, fontSize = 12.sp, lineHeight = 16.sp, color = colors.textGray)
                        }
                    }
                    if (row.size == 1) Box(Modifier.weight(1f))
                }
            }
        }
        Text(card.footnote, fontSize = 11.sp, lineHeight = 15.sp, color = colors.textGray)
    }
}

/** One period in a list: its dates, kind and length. */
@Composable
fun HaidHistoryRow(row: HaidViewModel.HistoryRow, onClick: () -> Unit) {
    val colors = AppColors.current
    val noticeLabel = stringResource(R.string.haid_history_has_notice)
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(vertical = 10.dp)
            .semantics(mergeDescendants = true) { if (row.hasNotice) contentDescription = "${row.title}, ${row.detail}, $noticeLabel" },
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(10.dp).background(HaidPalette.color(row.kind), CircleShape))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(row.title, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = colors.title)
            Text(row.detail, fontSize = 12.sp, color = colors.textGray)
        }
        if (row.hasNotice) {
            Icon(SymbolIcon.vector("exclamationmark.circle"), contentDescription = null, tint = TrackerColors.orange, modifier = Modifier.size(18.dp))
        }
        Icon(SymbolIcon.vector("chevron.right"), contentDescription = null, tint = colors.textGray, modifier = Modifier.size(12.dp))
    }
}

@Composable
fun HaidFilledButton(title: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Box(
        modifier
            .fillMaxWidth()
            .heightIn(min = 46.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(HaidPalette.rose)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(vertical = 12.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(title, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = Color.White, textAlign = TextAlign.Center)
    }
}

@Composable
fun HaidOutlineButton(title: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(14.dp)
    Box(
        modifier
            .fillMaxWidth()
            .heightIn(min = 46.dp)
            .clip(shape)
            .border(1.dp, HaidPalette.rose.copy(alpha = 0.6f), shape)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(vertical = 11.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(title, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = HaidPalette.roseText, textAlign = TextAlign.Center)
    }
}

/** An error under a form field. */
@Composable
fun HaidFormError(message: String?) {
    message ?: return
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(
            SymbolIcon.vector("exclamationmark.circle.fill"),
            contentDescription = null,
            tint = TrackerColors.orange,
            modifier = Modifier.size(16.dp),
        )
        Text(message, fontSize = 13.sp, fontWeight = FontWeight.Medium, color = TrackerColors.orange)
    }
}
