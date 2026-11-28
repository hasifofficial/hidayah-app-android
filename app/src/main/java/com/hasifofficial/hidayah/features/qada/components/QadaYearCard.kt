package com.hasifofficial.hidayah.features.qada.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.Spring
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hasifofficial.hidayah.core.models.fasting.QadaYear
import com.hasifofficial.hidayah.shared.ui.components.Illustration
import com.hasifofficial.hidayah.shared.ui.components.IllustrationImage
import com.hasifofficial.hidayah.shared.ui.components.SymbolIcon
import com.hasifofficial.hidayah.shared.ui.theme.AppColors

/** One Ramadan: a bead for every day owed, filled in as each is made up. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun QadaYearCard(
    year: QadaYear,
    title: String,
    detail: String,
    isNext: Boolean,
    nextLabel: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = AppColors.current
    val shape = RoundedCornerShape(20.dp)
    Column(
        modifier
            .fillMaxWidth()
            .clip(shape)
            .background(colors.backgroundGray)
            .border(
                if (isNext) 1.5.dp else 1.dp,
                if (isNext) colors.lightGreen.copy(alpha = 0.35f) else colors.textGray.copy(alpha = 0.06f),
                shape,
            )
            .clickable(role = Role.Button, onClick = onClick)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
            Crossfade(targetState = year.isComplete, label = "qadaYearIllustration") { complete ->
                IllustrationImage(if (complete) Illustration.qadaMoonFull else Illustration.qadaMoon, 46.dp)
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(title, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = colors.title)
                Text(
                    detail,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    color = if (year.isComplete) colors.lightGreen else colors.textGray,
                )
            }
            if (isNext) {
                Text(
                    nextLabel.uppercase(),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = colors.lightGreen,
                    modifier = Modifier
                        .background(colors.lightGreen.copy(alpha = 0.14f), CircleShape)
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                )
            }
            Icon(
                SymbolIcon.vector("chevron.right"),
                contentDescription = null,
                tint = colors.textGray.copy(alpha = 0.6f),
                modifier = Modifier.size(14.dp),
            )
        }

        FlowRow(
            Modifier.fillMaxWidth().clearAndSetSemantics { },
            horizontalArrangement = Arrangement.spacedBy(7.dp),
            verticalArrangement = Arrangement.spacedBy(7.dp),
        ) {
            repeat(year.owedDays) { index -> QadaBead(isFilled = index < year.madeUpDays) }
        }
    }
}

@Composable
private fun QadaBead(isFilled: Boolean) {
    val green = AppColors.current.lightGreen
    val ringColor by animateColorAsState(
        if (isFilled) Color.Transparent else green.copy(alpha = 0.45f),
        spring(dampingRatio = 0.6f, stiffness = Spring.StiffnessMediumLow),
        label = "qadaBeadRing",
    )
    Box(Modifier.size(24.dp), contentAlignment = Alignment.Center) {
        Canvas(Modifier.size(24.dp)) {
            if (isFilled) {
                drawCircle(Brush.linearGradient(listOf(green.copy(alpha = 0.85f), green)))
            } else {
                drawCircle(green.copy(alpha = 0.08f))
            }
            val width = 1.5.dp.toPx()
            drawCircle(
                ringColor,
                radius = size.minDimension / 2 - width / 2,
                style = Stroke(width, pathEffect = PathEffect.dashPathEffect(floatArrayOf(3.dp.toPx(), 2.5.dp.toPx()))),
            )
        }
        AnimatedVisibility(isFilled, enter = scaleIn() + fadeIn(), exit = scaleOut() + fadeOut()) {
            Icon(SymbolIcon.vector("checkmark"), contentDescription = null, tint = Color.White, modifier = Modifier.size(13.dp))
        }
    }
}
