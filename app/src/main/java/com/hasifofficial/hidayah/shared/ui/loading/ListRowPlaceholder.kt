package com.hasifofficial.hidayah.shared.ui.loading

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.dp

/**
 * A 76dp loading row with three shimmering bars, shown in lists while data loads
 * (iOS `ListRowPlaceholder`). Repeat it a few times in a `LazyColumn`.
 */
@Composable
fun ListRowPlaceholder(modifier: Modifier = Modifier) {
    BoxWithConstraints(
        modifier
            .fillMaxWidth()
            .height(76.dp)
            .clearAndSetSemantics { },
    ) {
        val width = maxWidth
        Row(
            Modifier.fillMaxSize().padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                ShimmerBar(Modifier.width(width * 0.30f).height(12.dp))
                ShimmerBar(Modifier.width(width * 0.45f).height(12.dp))
            }
            Spacer(Modifier.weight(1f))
            ShimmerBar(Modifier.width(width * 0.30f).height(12.dp))
        }
    }
}
