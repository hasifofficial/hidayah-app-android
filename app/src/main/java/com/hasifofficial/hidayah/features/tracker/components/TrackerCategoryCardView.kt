package com.hasifofficial.hidayah.features.tracker.components

import androidx.compose.animation.Crossfade
import androidx.compose.foundation.background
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hasifofficial.hidayah.R
import com.hasifofficial.hidayah.core.models.Category
import com.hasifofficial.hidayah.core.models.TaskDetails
import com.hasifofficial.hidayah.core.models.displayName
import com.hasifofficial.hidayah.shared.ui.components.SymbolIcon
import com.hasifofficial.hidayah.shared.ui.theme.AppColors

/**
 * A category's tasks for today: icon, name, "3 of 5
 * completed", a progress bar and the task rows. The pencil puts the card in edit mode, where
 * tapping a task calls [onEdit] instead of toggling it, and tasks can be dragged into order.
 */
@Composable
fun TrackerCategoryCard(
    category: Category,
    tasks: List<TaskDetails>,
    onToggle: (TaskDetails) -> Unit,
    onEdit: (TaskDetails) -> Unit,
    onDelete: (TaskDetails) -> Unit,
    onMove: (from: Int, to: Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = AppColors.current
    val resources = LocalResources.current
    var isEditing by rememberSaveable(category.id) { mutableStateOf(false) }
    val completed = tasks.count { it.isCompleted }
    val progress = if (tasks.isEmpty()) 0.0 else completed.toDouble() / tasks.size
    val editLabel = stringResource(if (isEditing) R.string.tracker_edit_done else R.string.tracker_edit)

    Column(
        modifier
            .fillMaxWidth()
            .trackerCard()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
            TrackerCategoryIconTile(category.icon)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    category.displayName(resources::getString),
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.title,
                    modifier = Modifier.semantics { heading() },
                )
                Text(
                    stringResource(R.string.tracker_tasks_completed_format, completed, tasks.size),
                    fontSize = 11.sp,
                    color = colors.textGray,
                )
            }
            Box(
                Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .clickable(role = Role.Button) { isEditing = !isEditing }
                    .semantics { contentDescription = editLabel },
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    Modifier.size(30.dp).background(colors.lightGreen.copy(alpha = 0.12f), CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Crossfade(isEditing, label = "editIcon") { editing ->
                        Icon(
                            SymbolIcon.vector(if (editing) "checkmark" else "pencil"),
                            contentDescription = null,
                            tint = colors.lightGreen,
                            modifier = Modifier.size(15.dp),
                        )
                    }
                }
            }
        }

        TrackerProgressBar(progress)

        ReorderColumn(items = tasks, id = { it.id.toString() }, onMove = onMove, spacing = 2.dp) { task ->
            val canMove = isEditing && tasks.size > 1
            val shape = RoundedCornerShape(10.dp)
            Row(
                Modifier
                    .then(if (isDragging) Modifier.shadow(6.dp, shape) else Modifier)
                    .background(colors.backgroundGray, shape),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TrackerTaskRow(
                    task = task,
                    isEditing = isEditing,
                    onToggle = { onToggle(task) },
                    onEdit = { onEdit(task) },
                    onDelete = { onDelete(task) },
                    moveActions = if (canMove) actions else emptyList(),
                    modifier = Modifier.weight(1f),
                )
                if (canMove) Handle()
            }
        }
    }
}
