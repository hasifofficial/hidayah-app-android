package com.hasifofficial.hidayah.features.quran.notes

import android.text.format.DateUtils
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hasifofficial.hidayah.R
import com.hasifofficial.hidayah.shared.ui.components.SymbolIcon
import com.hasifofficial.hidayah.shared.ui.theme.AppColors

private val destructiveRed = Color(0xFFFF3B30)

/** "Al-Kahf · Ayah 10" */
@Composable
fun quranNoteTitle(surahName: String, numberInSurah: Int): String =
    stringResource(R.string.quran_note_reference_format, surahName, numberInSurah)

/**
 * One note in the Notes list or Search: where it is, when it was last edited, and its first
 * lines. A long press offers Edit and Delete when [onEdit] and [onDelete] are given.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun QuranNoteRow(
    item: QuranNoteItem,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    onEdit: (() -> Unit)? = null,
    onDelete: (() -> Unit)? = null,
) {
    val colors = AppColors.current
    val haptics = LocalHapticFeedback.current
    val shape = RoundedCornerShape(16.dp)
    val hasMenu = onEdit != null || onDelete != null
    var menuOpen by remember { mutableStateOf(false) }
    val editLabel = stringResource(R.string.quran_note_edit_title)
    val deleteLabel = stringResource(R.string.quran_note_delete_button)
    val updated = DateUtils.getRelativeTimeSpanString(
        item.note.updatedAt,
        System.currentTimeMillis(),
        DateUtils.MINUTE_IN_MILLIS,
    ).toString()

    Box(modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp)) {
        Column(
            Modifier
                .fillMaxWidth()
                .clip(shape)
                .background(colors.backgroundGray)
                .border(1.dp, colors.textGray.copy(alpha = 0.06f), shape)
                .combinedClickable(
                    role = Role.Button,
                    onClick = onClick,
                    onLongClick = if (hasMenu) {
                        {
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            menuOpen = true
                        }
                    } else {
                        null
                    },
                )
                .semantics(mergeDescendants = true) {
                    customActions = buildList {
                        onEdit?.let { add(CustomAccessibilityAction(editLabel) { it(); true }) }
                        onDelete?.let { add(CustomAccessibilityAction(deleteLabel) { it(); true }) }
                    }
                }
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    quranNoteTitle(item.surahName, item.note.numberInSurah),
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.title,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Text(updated, fontSize = 11.sp, color = colors.textGray, maxLines = 1)
            }
            Text(
                item.note.text,
                fontSize = 14.sp,
                lineHeight = 19.sp,
                color = colors.title.copy(alpha = 0.85f),
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
            )
        }

        if (hasMenu) {
            DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                onEdit?.let { edit ->
                    DropdownMenuItem(
                        text = { Text(editLabel) },
                        leadingIcon = { Icon(SymbolIcon.vector("pencil"), contentDescription = null) },
                        onClick = {
                            menuOpen = false
                            edit()
                        },
                    )
                }
                onDelete?.let { delete ->
                    DropdownMenuItem(
                        text = { Text(deleteLabel, color = destructiveRed) },
                        leadingIcon = { Icon(SymbolIcon.vector("trash"), contentDescription = null, tint = destructiveRed) },
                        onClick = {
                            menuOpen = false
                            delete()
                        },
                    )
                }
            }
        }
    }
}

/**
 * The reader's note under the ayah it belongs to, in a soft green card. Tapping it edits the
 * note when [onClick] is given; the Reading Settings preview passes none.
 */
@Composable
fun QuranNoteCard(text: String, modifier: Modifier = Modifier, onClick: (() -> Unit)? = null) {
    val colors = AppColors.current
    val shape = RoundedCornerShape(14.dp)
    val description = stringResource(R.string.surah_detail_note_accessibility, text)
    val editLabel = stringResource(R.string.surah_detail_edit_note_ayah)
    Row(
        modifier
            .fillMaxWidth()
            .clip(shape)
            .background(colors.lightGreen.copy(alpha = 0.10f))
            .then(
                if (onClick != null) {
                    Modifier.clickable(role = Role.Button, onClickLabel = editLabel, onClick = onClick)
                } else {
                    Modifier
                },
            )
            .semantics(mergeDescendants = true) { contentDescription = description }
            .padding(12.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Icon(
            SymbolIcon.vector("note.text"),
            contentDescription = null,
            tint = colors.lightGreen,
            modifier = Modifier.padding(top = 2.dp).size(15.dp),
        )
        Text(text, fontSize = 14.sp, lineHeight = 20.sp, color = colors.title, modifier = Modifier.weight(1f))
    }
}
