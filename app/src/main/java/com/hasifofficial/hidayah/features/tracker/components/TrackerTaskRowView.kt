package com.hasifofficial.hidayah.features.tracker.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberSwipeToDismissBoxState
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
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hasifofficial.hidayah.R
import com.hasifofficial.hidayah.core.models.TaskDetails
import com.hasifofficial.hidayah.shared.ui.components.SymbolIcon
import com.hasifofficial.hidayah.shared.ui.theme.AppColors

/**
 * One task in a category card. Tapping toggles it, or opens the
 * editor while the card is in edit mode. Swipe left to delete; long-press for Edit / Delete.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun TrackerTaskRow(
    task: TaskDetails,
    isEditing: Boolean,
    onToggle: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
    moveActions: List<CustomAccessibilityAction> = emptyList(),
) {
    val colors = AppColors.current
    val haptics = LocalHapticFeedback.current
    var menuOpen by remember { mutableStateOf(false) }
    val editLabel = stringResource(R.string.tracker_edit)
    val deleteLabel = stringResource(R.string.common_delete)

    @Suppress("DEPRECATION")
    val swipeState = rememberSwipeToDismissBoxState(
        confirmValueChange = { value ->
            if (value == SwipeToDismissBoxValue.EndToStart) {
                onDelete()
                true
            } else {
                false
            }
        },
    )

    Box(modifier.fillMaxWidth()) {
        SwipeToDismissBox(
            state = swipeState,
            enableDismissFromStartToEnd = false,
            backgroundContent = {
                Box(
                    Modifier
                        .fillMaxSize()
                        .clip(RoundedCornerShape(10.dp))
                        .background(TrackerColors.red)
                        .padding(horizontal = 16.dp),
                    contentAlignment = Alignment.CenterEnd,
                ) {
                    Icon(SymbolIcon.vector("trash"), contentDescription = null, tint = Color.White)
                }
            },
        ) {
            val textColor by animateColorAsState(if (task.isCompleted) colors.textGray else colors.title, label = "taskText")
            Row(
                Modifier
                    .fillMaxWidth()
                    .background(colors.backgroundGray)
                    .combinedClickable(
                        role = if (isEditing) Role.Button else Role.Checkbox,
                        onClick = if (isEditing) onEdit else onToggle,
                        onLongClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            menuOpen = true
                        },
                    )
                    .semantics {
                        if (!isEditing) toggleableState = ToggleableState(task.isCompleted)
                        customActions = listOf(
                            CustomAccessibilityAction(editLabel) { onEdit(); true },
                            CustomAccessibilityAction(deleteLabel) { onDelete(); true },
                        ) + moveActions
                    }
                    .padding(vertical = 7.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (!isEditing) {
                    AnimatedContent(
                        targetState = task.isCompleted,
                        transitionSpec = {
                            (scaleIn(spring(dampingRatio = Spring.DampingRatioMediumBouncy), initialScale = 0.6f) + fadeIn())
                                .togetherWith(fadeOut())
                        },
                        label = "taskCheck",
                    ) { done ->
                        Icon(
                            SymbolIcon.vector(if (done) "checkmark.circle.fill" else "circle"),
                            contentDescription = null,
                            tint = if (done) colors.lightGreen else colors.textGray.copy(alpha = 0.55f),
                            modifier = Modifier.size(24.dp),
                        )
                    }
                }
                Text(
                    task.name,
                    fontSize = 15.sp,
                    color = textColor,
                    textDecoration = if (task.isCompleted) TextDecoration.LineThrough else null,
                    modifier = Modifier.weight(1f),
                )
                if (isEditing) {
                    Icon(
                        SymbolIcon.vector("chevron.right"),
                        contentDescription = null,
                        tint = colors.textGray,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }
        DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
            DropdownMenuItem(
                text = { Text(editLabel) },
                leadingIcon = { Icon(SymbolIcon.vector("pencil"), contentDescription = null) },
                onClick = {
                    menuOpen = false
                    onEdit()
                },
            )
            DropdownMenuItem(
                text = { Text(deleteLabel, color = TrackerColors.red) },
                leadingIcon = { Icon(SymbolIcon.vector("trash"), contentDescription = null, tint = TrackerColors.red) },
                onClick = {
                    menuOpen = false
                    onDelete()
                },
            )
        }
    }
}
