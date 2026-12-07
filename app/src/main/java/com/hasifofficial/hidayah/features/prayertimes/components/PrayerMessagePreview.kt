package com.hasifofficial.hidayah.features.prayertimes.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hasifofficial.hidayah.R
import com.hasifofficial.hidayah.core.models.prayer.AzanSound
import com.hasifofficial.hidayah.shared.ui.theme.AppColors

/** A prayer notification as it will read, drawn like one. */
@Composable
fun PrayerMessagePreview(title: String, message: String, modifier: Modifier = Modifier) {
    val colors = AppColors.current
    val shape = RoundedCornerShape(18.dp)
    Row(
        modifier
            .fillMaxWidth()
            .clip(shape)
            .background(colors.backgroundGray)
            .border(1.dp, colors.lightGreen.copy(alpha = 0.14f), shape)
            .semantics(mergeDescendants = true) { }
            .padding(14.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Image(
            painterResource(R.drawable.hidayah_logo),
            contentDescription = null,
            modifier = Modifier.size(38.dp).background(Color.White, RoundedCornerShape(9.dp)).padding(4.dp),
        )
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = colors.title)
            Text(message, fontSize = 13.sp, lineHeight = 18.sp, color = colors.title.copy(alpha = 0.85f))
        }
    }
}

/** The icon beside an azan choice. */
val AzanSound.icon: String
    get() = when (this) {
        AzanSound.SYSTEM -> "iphone.radiowaves.left.and.right"
        AzanSound.SILENT -> "speaker.slash"
        else -> "speaker.wave.2"
    }
