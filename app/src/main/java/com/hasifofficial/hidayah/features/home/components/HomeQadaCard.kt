package com.hasifofficial.hidayah.features.home.components

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hasifofficial.hidayah.R
import com.hasifofficial.hidayah.core.models.fasting.QadaLedger
import com.hasifofficial.hidayah.features.qada.components.QadaMoon
import com.hasifofficial.hidayah.features.qada.components.QadaPalette
import com.hasifofficial.hidayah.features.tracker.components.TrackerColors
import com.hasifofficial.hidayah.shared.ui.components.SymbolIcon
import com.hasifofficial.hidayah.shared.ui.theme.AppColors

/** The Qada fasts still owed, on Home under the tracker card. Home only shows it while at least one fast is left. */
@Composable
fun HomeQadaCard(ledger: QadaLedger, daysUntilRamadan: Int?, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val colors = AppColors.current
    val context = LocalContext.current
    val shape = RoundedCornerShape(20.dp)
    Row(
        modifier
            .padding(horizontal = 16.dp)
            .fillMaxWidth()
            .clip(shape)
            .background(colors.backgroundGray)
            .border(1.dp, colors.lightGreen.copy(alpha = 0.08f), shape)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics(mergeDescendants = true) { }
            .padding(16.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .size(64.dp)
                .background(Brush.linearGradient(listOf(QadaPalette.nightTop, QadaPalette.nightBottom)), CircleShape)
                .clearAndSetSemantics { },
            contentAlignment = Alignment.Center,
        ) {
            QadaMoon(phase = ledger.progress, size = 40.dp)
        }

        // Takes exactly the room between the moon and the arrow, so wrapped text can't push the card wider.
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(stringResource(R.string.qada_header_title), fontSize = 17.sp, fontWeight = FontWeight.Bold, color = colors.title)
            Text(
                HomeQadaSummary.message(context, ledger.totalRemaining, ledger.totalMadeUp, ledger.totalOwed),
                fontSize = 13.sp,
                color = colors.title.copy(alpha = 0.8f),
            )
            daysUntilRamadan?.let { DeadlinePill(context, it) }
        }

        Icon(SymbolIcon.vector("chevron.right"), contentDescription = null, tint = colors.textGray, modifier = Modifier.size(14.dp))
    }
}

/** When the next Ramadan begins; orange in its last month, when the owed days are due. */
@Composable
private fun DeadlinePill(context: Context, days: Int) {
    val color = if (HomeQadaSummary.isDeadlineNear(days)) TrackerColors.orange else AppColors.current.lightGreen
    Row(
        Modifier
            .background(color.copy(alpha = 0.14f), CircleShape)
            .padding(horizontal = 8.dp, vertical = 3.dp),
        horizontalArrangement = Arrangement.spacedBy(3.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(SymbolIcon.vector("moon.stars.fill"), contentDescription = null, tint = color, modifier = Modifier.size(11.dp))
        Text(HomeQadaSummary.deadline(context, days), fontSize = 11.sp, fontWeight = FontWeight.Bold, color = color, maxLines = 1)
    }
}

/** The wording on Home's Qada card. */
object HomeQadaSummary {
    /** Days before Ramadan when the deadline pill turns orange. */
    const val NEAR_DEADLINE_DAYS = 30

    fun message(context: Context, remaining: Int, madeUp: Int, owed: Int): String {
        val left = context.getString(if (remaining == 1) R.string.home_qada_left_one else R.string.home_qada_left, remaining)
        if (madeUp <= 0) return left
        return left + " · " + context.getString(R.string.home_qada_done_format, madeUp, owed)
    }

    fun deadline(context: Context, days: Int): String = when {
        days <= 0 -> context.getString(R.string.home_qada_deadline_today)
        days == 1 -> context.getString(R.string.home_qada_deadline_tomorrow)
        else -> context.getString(R.string.home_qada_deadline_days, days)
    }

    fun isDeadlineNear(days: Int): Boolean = days <= NEAR_DEADLINE_DAYS
}
