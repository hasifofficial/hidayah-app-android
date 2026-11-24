package com.hasifofficial.hidayah.features.tracker.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridItemSpan
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.hasifofficial.hidayah.R
import com.hasifofficial.hidayah.app.LocalAppContainer
import com.hasifofficial.hidayah.core.models.TaskDetails
import com.hasifofficial.hidayah.features.tracker.components.TrackerCategoryCard
import com.hasifofficial.hidayah.features.tracker.components.TrackerSummaryCard
import com.hasifofficial.hidayah.features.tracker.taskeditor.AddCategorySheet
import com.hasifofficial.hidayah.features.tracker.taskeditor.AddTaskSheet
import com.hasifofficial.hidayah.features.tracker.taskeditor.EditTaskSheet
import com.hasifofficial.hidayah.shared.services.AppHaptics
import com.hasifofficial.hidayah.shared.ui.components.AppTopBar
import com.hasifofficial.hidayah.shared.ui.components.ContentWidth
import com.hasifofficial.hidayah.shared.ui.components.Illustration
import com.hasifofficial.hidayah.shared.ui.components.IllustrationImage
import com.hasifofficial.hidayah.shared.ui.components.SettingsButton
import com.hasifofficial.hidayah.shared.ui.components.SymbolIcon
import com.hasifofficial.hidayah.shared.ui.components.gridColumns
import com.hasifofficial.hidayah.shared.ui.modifiers.loadAnimation
import com.hasifofficial.hidayah.shared.ui.theme.AppColors
import kotlinx.coroutines.launch
import java.util.UUID

/**
 * The Tracker tab (iOS `TrackerListView`): today's summary, then a card per category with
 * tasks to tick off. The + button adds a task or a category; calendar, achievements and
 * settings are in the bar. Category cards flow into columns on wide screens.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TrackerListScreen(
    onOpenCalendar: () -> Unit, onOpenAchievements: () -> Unit, onOpenLevels: () -> Unit, onOpenSettings: () -> Unit,
) {
    val container = LocalAppContainer.current
    val viewModel = viewModel { TrackerListViewModel(container.taskManager) }
    val colors = AppColors.current
    val view = LocalView.current
    val resources = LocalResources.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    var showingAddTask by rememberSaveable { mutableStateOf(false) }
    var showingAddCategory by rememberSaveable { mutableStateOf(false) }
    var editingTaskId by rememberSaveable { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) { viewModel.refresh() }

    val toggle: (TaskDetails) -> Unit = { task ->
        AppHaptics.tap(view)
        if (viewModel.toggle(task)) {
            AppHaptics.success(view)
            scope.launch {
                snackbarHostState.currentSnackbarData?.dismiss()
                snackbarHostState.showSnackbar(resources.getString(R.string.home_tracker_summary_done))
            }
        }
    }

    // A tab root, so a large title like the other tabs (iOS default for a stack's root).
    val topBarBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    Scaffold(
        modifier = Modifier.nestedScroll(topBarBehavior.nestedScrollConnection),
        containerColor = colors.appBackground,
        topBar = {
            AppTopBar(
                title = stringResource(R.string.tracker_list_header_title),
                large = true,
                scrollBehavior = topBarBehavior,
                actions = {
                    IconButton(onClick = onOpenCalendar) {
                        Icon(SymbolIcon.vector("calendar"), contentDescription = stringResource(R.string.tracker_calendar_title))
                    }
                    IconButton(onClick = onOpenAchievements) {
                        Icon(SymbolIcon.vector("trophy"), contentDescription = stringResource(R.string.tracker_achievements_title))
                    }
                    SettingsButton(onOpenSettings)
                },
            )
        },
        floatingActionButton = {
            AddMenuButton(
                onAddTask = { showingAddTask = true },
                onAddCategory = { showingAddCategory = true },
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { padding ->
        val sections = viewModel.sections
        // Clip below the bar: it is transparent, so content must not scroll under the title.
        ContentWidth(maxWidth = 1200.dp, modifier = Modifier.fillMaxSize().padding(top = padding.calculateTopPadding())) {
            LazyVerticalStaggeredGrid(
                columns = StaggeredGridCells.Fixed(gridColumns),
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = 8.dp,
                    bottom = padding.calculateBottomPadding() + 100.dp,
                ),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalItemSpacing = 16.dp,
                modifier = Modifier.fillMaxSize(),
            ) {
                item(key = "summary", span = StaggeredGridItemSpan.FullLine) {
                    TrackerSummaryCard(
                        taskManager = viewModel.taskManager,
                        onSelectLevel = onOpenLevels,
                        modifier = Modifier.loadAnimation(offset = 14.dp),
                    )
                }
                item(key = "header", span = StaggeredGridItemSpan.FullLine) {
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp)
                            .padding(top = 4.dp)
                            .loadAnimation(delayMillis = 50),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            stringResource(R.string.tracker_today_tasks_title),
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = colors.title,
                            modifier = Modifier.weight(1f).semantics { heading() },
                        )
                        Text(
                            "${viewModel.completedCount}/${viewModel.tasks.size}",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.textGray,
                        )
                    }
                }
                if (viewModel.tasks.isEmpty()) {
                    item(key = "empty", span = StaggeredGridItemSpan.FullLine) {
                        EmptyState(Modifier.loadAnimation(delayMillis = 80))
                    }
                } else {
                    sections.forEachIndexed { index, (category, tasks) ->
                        item(key = category.id) {
                            TrackerCategoryCard(
                                category = category,
                                tasks = tasks,
                                onToggle = toggle,
                                onEdit = { editingTaskId = it.id.toString() },
                                onDelete = { viewModel.delete(it) },
                                modifier = Modifier
                                    .animateItem()
                                    .loadAnimation(delayMillis = minOf(index * 40, 350), offset = 14.dp),
                            )
                        }
                    }
                }
            }
        }
    }

    if (showingAddTask) {
        AddTaskSheet(taskManager = container.taskManager, onDismiss = { showingAddTask = false })
    }
    if (showingAddCategory) {
        AddCategorySheet(taskManager = container.taskManager, onDismiss = { showingAddCategory = false })
    }
    editingTaskId?.let { id ->
        val task = runCatching { UUID.fromString(id) }.getOrNull()?.let(viewModel::task)
        if (task == null) {
            LaunchedEffect(id) { editingTaskId = null }
        } else {
            EditTaskSheet(taskManager = container.taskManager, task = task, onDismiss = { editingTaskId = null })
        }
    }
}

/** The green + button with its Add Task / Add Category menu (iOS floating `Menu`). */
@Composable
private fun AddMenuButton(onAddTask: () -> Unit, onAddCategory: () -> Unit) {
    val colors = AppColors.current
    var expanded by remember { mutableStateOf(false) }
    Box {
        FloatingActionButton(
            onClick = { expanded = true },
            shape = CircleShape,
            containerColor = colors.lightGreen,
            contentColor = Color.White,
            elevation = FloatingActionButtonDefaults.elevation(0.dp, 0.dp, 0.dp, 0.dp),
            modifier = Modifier
                .padding(end = 4.dp, bottom = 8.dp)
                .size(58.dp)
                .shadow(12.dp, CircleShape, ambientColor = colors.lightGreen, spotColor = colors.lightGreen),
        ) {
            Icon(SymbolIcon.vector("plus"), contentDescription = stringResource(R.string.tracker_add_button), modifier = Modifier.size(26.dp))
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            DropdownMenuItem(
                text = { Text(stringResource(R.string.tracker_list_add_task_floating_button)) },
                leadingIcon = { Icon(SymbolIcon.vector("plus.circle"), contentDescription = null) },
                onClick = {
                    expanded = false
                    onAddTask()
                },
            )
            DropdownMenuItem(
                text = { Text(stringResource(R.string.tracker_list_add_category_floating_button)) },
                leadingIcon = { Icon(SymbolIcon.vector("square.grid.2x2"), contentDescription = null) },
                onClick = {
                    expanded = false
                    onAddCategory()
                },
            )
        }
    }
}

@Composable
private fun EmptyState(modifier: Modifier = Modifier) {
    val colors = AppColors.current
    Column(
        modifier.fillMaxWidth().padding(vertical = 32.dp, horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        IllustrationImage(Illustration.tracker, Illustration.emptyStateSize)
        Text(
            stringResource(R.string.tracker_empty_title),
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
            color = colors.title,
            textAlign = TextAlign.Center,
        )
        Text(
            stringResource(R.string.tracker_empty_subtitle),
            fontSize = 14.sp,
            color = colors.textGray,
            textAlign = TextAlign.Center,
        )
    }
}
