package com.hasifofficial.hidayah.features.tracker.arrange

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hasifofficial.hidayah.R
import com.hasifofficial.hidayah.app.LocalAppContainer
import com.hasifofficial.hidayah.core.models.displayName
import com.hasifofficial.hidayah.features.tracker.components.ReorderColumn
import com.hasifofficial.hidayah.features.tracker.settings.TrackerSettingsScaffold
import com.hasifofficial.hidayah.shared.ui.components.SymbolIcon
import com.hasifofficial.hidayah.shared.ui.theme.AppColors

/**
 * Drag categories into the order the tracker shows them. Tasks are dragged on their category's
 * card instead.
 */
@Composable
fun TrackerArrangeScreen(onBack: () -> Unit) {
    val taskManager = LocalAppContainer.current.taskManager
    val colors = AppColors.current
    val resources = LocalResources.current

    TrackerSettingsScaffold(title = stringResource(R.string.tracker_arrange_title), onBack = onBack) {
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(bottom = 16.dp)) {
            Text(
                stringResource(R.string.tracker_arrange_categories_note),
                fontSize = 12.sp,
                lineHeight = 16.sp,
                color = colors.textGray,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            )
            ReorderColumn(
                items = taskManager.allCategories(),
                id = { it.id },
                onMove = taskManager::moveCategory,
            ) { category ->
                val shape = RoundedCornerShape(12.dp)
                Row(
                    Modifier
                        .then(if (isDragging) Modifier.shadow(6.dp, shape) else Modifier)
                        .background(colors.sheetBackground, shape)
                        .fillMaxWidth()
                        .heightIn(min = 52.dp)
                        .semantics(mergeDescendants = true) { customActions = actions }
                        .padding(start = 16.dp, end = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        SymbolIcon.vector(category.icon),
                        contentDescription = null,
                        tint = colors.lightGreen,
                        modifier = Modifier.size(22.dp),
                    )
                    Text(
                        category.displayName(resources::getString),
                        fontSize = 14.sp,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f),
                    )
                    Handle()
                }
            }
        }
    }
}
