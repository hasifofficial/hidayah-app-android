package com.hasifofficial.hidayah.features.qibla.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.StartOffset
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hasifofficial.hidayah.shared.ui.components.SymbolIcon
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * A centred icon, message and optional button for the states before the compass can point:
 * permission, denied, location off, no compass (iOS `QiblaMessageView`).
 */
@Composable
fun QiblaMessageView(
    icon: String,
    title: String,
    message: String,
    modifier: Modifier = Modifier,
    actionTitle: String? = null,
    action: (() -> Unit)? = null,
) {
    Column(
        modifier
            .verticalScroll(rememberScrollState())
            .widthIn(max = 520.dp)
            .padding(horizontal = 32.dp, vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Icon(
            SymbolIcon.vector(icon),
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier.padding(bottom = 6.dp).size(56.dp),
        )
        Text(
            title,
            fontSize = 22.sp,
            fontWeight = FontWeight.Bold,
            color = Color.White,
            textAlign = TextAlign.Center,
            modifier = Modifier.semantics { heading() },
        )
        Text(
            message,
            fontSize = 17.sp,
            lineHeight = 23.sp,
            color = Color.White.copy(alpha = 0.7f),
            textAlign = TextAlign.Center,
        )
        if (actionTitle != null && action != null) {
            Text(
                actionTitle,
                fontSize = 17.sp,
                fontWeight = FontWeight.SemiBold,
                color = Color.Black,
                modifier = Modifier
                    .padding(top = 10.dp)
                    .clip(CircleShape)
                    .background(Color.White)
                    .clickable(role = Role.Button, onClick = action)
                    .padding(horizontal = 28.dp, vertical = 14.dp),
            )
        }
    }
}

private data class Dot(val x: Float, val y: Float, val group: Int)

private val Dots: List<Dot> = List(36) { index ->
    val angle = index * 2.399963 // golden angle
    val radius = sqrt(index / 36.0)
    Dot((cos(angle) * radius).toFloat(), (sin(angle) * radius).toFloat(), index % 6)
}

/** The scattered, gently pulsing dots shown while the compass is still finding the location (iOS `QiblaSearchingDots`). */
@Composable
fun QiblaSearchingDots(modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "dots")
    // Six delay groups, 0.18s apart, each pulsing for 1.1s back and forth.
    val phases = List(6) { group ->
        transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                tween(1100, easing = FastOutSlowInEasing),
                RepeatMode.Reverse,
                initialStartOffset = StartOffset(group * 180),
            ),
            label = "group$group",
        )
    }
    Canvas(modifier.fillMaxWidth().clearAndSetSemantics { }) {
        val half = min(size.width, size.height) * 0.42f
        val center = Offset(size.width / 2, size.height / 2)
        for (dot in Dots) {
            val phase = phases[dot.group].value
            val alpha = 0.15f + 0.70f * phase
            val scale = 0.7f + 0.5f * phase
            drawCircle(
                Color.White.copy(alpha = alpha),
                radius = 3.dp.toPx() * scale,
                center = Offset(center.x + dot.x * half, center.y + dot.y * half),
            )
        }
    }
}
