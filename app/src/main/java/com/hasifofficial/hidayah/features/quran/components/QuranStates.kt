package com.hasifofficial.hidayah.features.quran.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hasifofficial.hidayah.shared.ui.components.Illustration
import com.hasifofficial.hidayah.shared.ui.components.IllustrationImage
import com.hasifofficial.hidayah.shared.ui.loading.ListRowPlaceholder
import com.hasifofficial.hidayah.shared.ui.theme.AppColors

/**
 * An empty state with an illustration, a title and a description (iOS `ContentUnavailableView`).
 * Scrollable, so it can sit inside a pull-to-refresh container.
 */
@Composable
fun QuranEmptyState(
    title: String,
    description: String,
    @DrawableRes illustration: Int,
    modifier: Modifier = Modifier,
) {
    val colors = AppColors.current
    Column(
        modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        IllustrationImage(illustration, size = Illustration.emptyStateSize)
        Text(
            title.trim(),
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
            color = colors.title,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 16.dp),
        )
        Text(
            description.trim(),
            fontSize = 15.sp,
            color = colors.textGray,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 8.dp).widthIn(max = 420.dp),
        )
    }
}

/** Ten shimmering row cards shown while a surah list loads. */
@Composable
fun QuranListLoadingState(modifier: Modifier = Modifier) {
    val colors = AppColors.current
    Column(modifier.fillMaxSize().padding(top = 8.dp)) {
        repeat(10) {
            ListRowPlaceholder(
                Modifier
                    .padding(horizontal = 16.dp, vertical = 4.dp)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(colors.backgroundGray),
            )
        }
    }
}
