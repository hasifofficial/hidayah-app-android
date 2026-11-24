package com.hasifofficial.hidayah.shared.ui.reader

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hasifofficial.hidayah.shared.ui.theme.AppColors
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * The green seal with a white number that starts each reader row (iOS `NumberSealBadge`).
 *
 * @param size the seal's diameter; iOS uses 32 in readers and 30 in the reading-settings preview.
 */
@Composable
fun NumberSealBadge(
    number: Int,
    modifier: Modifier = Modifier,
    size: Dp = 32.dp,
    fontSize: TextUnit = 13.sp,
    color: Color = AppColors.current.lightGreen,
) {
    Box(modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) { drawPath(sealPath(this.size.minDimension / 2f, center), color) }
        Text(
            text = number.toString(),
            color = Color.White,
            fontSize = fontSize,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
        )
    }
}

/** A scalloped seal (like SF Symbol `seal.fill`): 12 soft points around a circle. */
private fun sealPath(radius: Float, center: Offset): Path {
    val points = 12
    val outer = radius
    val inner = radius * 0.86f
    val path = Path()
    val steps = points * 2
    fun point(i: Int, r: Float): Offset {
        val angle = (i.toDouble() / steps) * 2 * PI - PI / 2
        return Offset(center.x + (r * cos(angle)).toFloat(), center.y + (r * sin(angle)).toFloat())
    }
    // Curves through the inner points, pulled out towards each outer point.
    val start = point(1, inner)
    path.moveTo(start.x, start.y)
    for (i in 1..points) {
        val control = point(i * 2, outer * 1.08f)
        val end = point(i * 2 + 1, inner)
        path.quadraticTo(control.x, control.y, end.x, end.y)
    }
    path.close()
    return path
}
