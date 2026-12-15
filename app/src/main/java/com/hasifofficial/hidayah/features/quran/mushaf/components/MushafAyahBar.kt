package com.hasifofficial.hidayah.features.quran.mushaf.components

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hasifofficial.hidayah.R
import com.hasifofficial.hidayah.shared.ui.components.SymbolIcon
import com.hasifofficial.hidayah.shared.ui.theme.AppColors

/** The floating bar under the page for the selected ayah: play from it, bookmark it or write a note on it. */
@Composable
fun MushafAyahBar(
    title: String,
    isBookmarked: Boolean,
    hasNote: Boolean,
    onPlay: () -> Unit,
    onBookmark: () -> Unit,
    onNote: (() -> Unit)?,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    MushafBar(modifier) {
        BarTitle(title, Modifier.weight(1f).padding(start = 14.dp))
        BarButton(SymbolIcon.vector("play.fill"), stringResource(R.string.quran_mushaf_ayah_play), onPlay)
        BarButton(
            SymbolIcon.vector(if (isBookmarked) "bookmark.fill" else "bookmark"),
            stringResource(if (isBookmarked) R.string.surah_detail_remove_bookmark_ayah else R.string.surah_detail_bookmark_ayah),
            onBookmark,
        )
        if (onNote != null) {
            BarButton(
                SymbolIcon.vector(if (hasNote) "note.text" else "note.text.badge.plus"),
                stringResource(if (hasNote) R.string.surah_detail_edit_note_ayah else R.string.surah_detail_add_note_ayah),
                onNote,
            )
        }
        BarButton(
            SymbolIcon.vector("xmark"),
            stringResource(R.string.quran_mushaf_ayah_close),
            onClose,
            tint = AppColors.current.textGray,
        )
    }
}

/** The floating bar while the recitation plays: the ayah being read, pause and stop. */
@Composable
fun MushafRecitationBar(
    title: String,
    isPaused: Boolean,
    isLoading: Boolean,
    onPauseResume: () -> Unit,
    onStop: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = AppColors.current
    MushafBar(modifier) {
        Icon(
            Icons.Filled.GraphicEq,
            contentDescription = null,
            tint = colors.lightGreen.copy(alpha = if (isPaused || isLoading) 0.5f else 1f),
            modifier = Modifier.padding(start = 14.dp).size(18.dp),
        )
        BarTitle(title, Modifier.weight(1f).padding(start = 6.dp))
        if (isLoading) {
            Box(Modifier.size(44.dp), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(Modifier.size(20.dp), color = colors.lightGreen, strokeWidth = 2.dp)
            }
        } else {
            BarButton(
                SymbolIcon.vector(if (isPaused) "play.fill" else "pause.fill"),
                stringResource(if (isPaused) R.string.quran_mushaf_recitation_resume else R.string.quran_mushaf_recitation_pause),
                onPauseResume,
            )
        }
        BarButton(Icons.Filled.Stop, stringResource(R.string.quran_mushaf_recitation_stop), onStop)
    }
}

/** A pill like the toolbar's, floating over the page. */
@Composable
private fun MushafBar(modifier: Modifier, content: @Composable RowScope.() -> Unit) {
    val colors = AppColors.current
    Surface(
        modifier = modifier
            .padding(horizontal = 16.dp)
            .widthIn(max = 420.dp)
            .fillMaxWidth()
            .border(0.5.dp, colors.textGray.copy(alpha = 0.12f), CircleShape),
        shape = CircleShape,
        color = if (colors.isDark) colors.sheetBackground.copy(alpha = 0.94f) else colors.appBackground.copy(alpha = 0.94f),
        shadowElevation = 6.dp,
    ) {
        Row(Modifier.padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically, content = content)
    }
}

@Composable
private fun BarTitle(title: String, modifier: Modifier) {
    Text(
        title,
        modifier = modifier,
        fontSize = 13.sp,
        fontWeight = FontWeight.SemiBold,
        color = AppColors.current.title,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
    )
}

@Composable
private fun BarButton(icon: ImageVector, label: String, onClick: () -> Unit, tint: Color = AppColors.current.lightGreen) {
    IconButton(onClick = onClick, modifier = Modifier.size(44.dp)) {
        Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(20.dp))
    }
}
