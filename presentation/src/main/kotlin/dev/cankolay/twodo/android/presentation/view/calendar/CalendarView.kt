package dev.cankolay.twodo.android.presentation.view.calendar

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Event
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.adaptive.ExperimentalMaterial3AdaptiveApi
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import dev.cankolay.twodo.android.domain.model.api.calendar.CalendarEntry
import dev.cankolay.twodo.android.domain.model.api.calendar.CalendarEntryType
import dev.cankolay.twodo.android.domain.model.api.calendar.CalendarTask
import dev.cankolay.twodo.android.domain.model.api.task.Task
import dev.cankolay.twodo.android.presentation.R
import dev.cankolay.twodo.android.presentation.composable.ErrorCard
import dev.cankolay.twodo.android.presentation.composable.app.AppIconButton
import dev.cankolay.twodo.android.presentation.composable.app.AppLinearProgressIndicator
import dev.cankolay.twodo.android.presentation.composable.app.Icon
import dev.cankolay.twodo.android.presentation.composable.app.MarkdownEditor
import dev.cankolay.twodo.android.presentation.composable.app.SettingCard
import dev.cankolay.twodo.android.presentation.composable.app.SettingItem
import dev.cankolay.twodo.android.presentation.composable.app.SettingsGroup
import dev.cankolay.twodo.android.presentation.composable.app.layout.AppLayout
import dev.cankolay.twodo.android.presentation.composable.app.layout.AppLazyColumn
import dev.cankolay.twodo.android.presentation.composable.app.layout.AppPane
import dev.cankolay.twodo.android.presentation.composable.app.layout.AppPaneDefaults
import dev.cankolay.twodo.android.presentation.composable.app.layout.AppTopAppBar
import dev.cankolay.twodo.android.presentation.composable.app.layout.currentPaneDirective
import dev.cankolay.twodo.android.presentation.navigation.route.Route
import dev.cankolay.twodo.android.presentation.util.DateUtils
import dev.cankolay.twodo.android.presentation.viewmodel.calendar.CalendarEntryFormState
import dev.cankolay.twodo.android.presentation.viewmodel.calendar.CalendarSheet
import dev.cankolay.twodo.android.presentation.viewmodel.calendar.CalendarUiState
import dev.cankolay.twodo.android.presentation.viewmodel.calendar.CalendarViewModel
import dev.cankolay.twodo.android.presentation.viewmodel.calendar.canManage
import kotlinx.coroutines.delay
import java.time.LocalDate

@Composable
fun CalendarView(onTaskClick: (String) -> Unit, viewModel: CalendarViewModel = hiltViewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val lifecycle = LocalLifecycleOwner.current.lifecycle

    LaunchedEffect(lifecycle) {
        lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            viewModel.fetch()
            var date = LocalDate.now()

            while (true) {
                delay(60_000)
                if (date != LocalDate.now()) {
                    date = LocalDate.now()
                    viewModel.fetch(forceRefresh = true)
                }
            }
        }
    }

    CalendarContent(
        state = state,
        actions =
            CalendarActions(
                onPrediction = { viewModel.openPrediction() },
                onRefreshPrediction = { viewModel.openPrediction(forceRefresh = true) },
                onCreate = { viewModel.openForm() },
                onEdit = viewModel::openForm,
                onRefresh = { viewModel.fetch(forceRefresh = true) },
                onMove = viewModel::move,
                onSelect = viewModel::select,
                onDismiss = viewModel::dismiss,
                onDelete = viewModel::delete,
                onAskDelete = viewModel::askDelete,
                onSave = viewModel::save,
                onFormChange = viewModel::updateForm,
                onTask = { onTaskClick(it.id) },
                onToggleTask = viewModel::toggleTask,
                onRetryTask = viewModel::retryTask,
            ),
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun CalendarContent(state: CalendarUiState, actions: CalendarActions) {

    CalendarPanes(
        state = state,
        actions = actions,
        month = {
            CalendarGrid(
                state = state,
                actions = actions,
                modifier = Modifier.padding(horizontal = 16.dp),
            )
        },
        entries =
            if (state.entries != null) {
                { calendarEntries(state = state, actions = actions) }
            } else null,
    )

    when (state.sheet) {
        CalendarSheet.Prediction -> CalendarPredictionSheet(state = state, actions = actions)
        CalendarSheet.Entry -> CalendarEntrySheet(state = state, actions = actions)
        CalendarSheet.Delete -> DeleteCalendarEntrySheet(result = state.result, actions = actions)
        null -> Unit
    }
}

@OptIn(
    ExperimentalMaterial3Api::class,
    ExperimentalMaterial3ExpressiveApi::class,
    ExperimentalMaterial3AdaptiveApi::class,
)
@Composable
private fun CalendarPanes(
    state: CalendarUiState,
    actions: CalendarActions,
    month: @Composable () -> Unit,
    entries: (LazyListScope.() -> Unit)?,
) {
    val error = state.load.errorMessage
    val isLoading = state.result.isLoading || state.taskResult.isLoading

    val isExpanded = currentPaneDirective().maxHorizontalPartitions > 1

    val calendar: @Composable () -> Unit = {
        AppLayout(
            route = Route.Calendar,
            topBar = { context ->
                AppTopAppBar(
                    context = context,
                    trailingContent = {
                        AppIconButton(
                            icon = Icons.Default.AutoAwesome,
                            contentDescription = stringResource(id = R.string.period_tracker),
                            onClick = actions.onPrediction,
                            enabled = !isLoading,
                        )

                        AppIconButton(
                            icon = Icons.Default.Add,
                            contentDescription =
                                stringResource(id = R.string.create_calendar_entry),
                            onClick = actions.onCreate,
                            enabled = !isLoading,
                        )
                    },
                )
            },
        ) {
            AppLinearProgressIndicator(
                isLoading = state.load.isLoading || state.taskResult.isLoading
            )

            PullToRefreshBox(
                isRefreshing = (state.load.isLoading),
                onRefresh = actions.onRefresh,
                indicator = {},
            ) {
                AppLazyColumn {
                    if (!isExpanded && error != null) {
                        item {
                            ErrorCard(
                                modifier = Modifier.padding(horizontal = 16.dp),
                                error = error,
                                onRefresh = actions.onRefresh,
                            )
                        }
                    }
                    item(content = { month() })

                    if (!isExpanded) entries?.invoke(this)
                }
            }
        }
    }

    if (isExpanded) {
        Row(
            modifier =
                Modifier
                    .fillMaxSize()
                    .background(color = MaterialTheme.colorScheme.surfaceContainer),
            horizontalArrangement = Arrangement.spacedBy(space = AppPaneDefaults.Spacing),
        ) {
            Box(modifier = Modifier.weight(weight = 1f), content = { calendar() })

            AppPane(
                modifier = Modifier
                    .width(width = AppPaneDefaults.Width)
                    .fillMaxHeight()
            ) {
                Column(
                    modifier =
                        Modifier
                            .fillMaxSize()
                            .windowInsetsPadding(
                                insets = WindowInsets.systemBars.only(sides = WindowInsetsSides.Top)
                            )
                ) {
                    AppLazyColumn(modifier = Modifier.weight(weight = 1f)) {
                        if (error != null) {
                            item {
                                ErrorCard(
                                    modifier = Modifier.padding(horizontal = 16.dp),
                                    error = error,
                                    onRefresh = actions.onRefresh,
                                )
                            }
                        }
                        entries?.invoke(this)
                    }
                }
            }
        }
    } else {
        calendar()
    }
}

private fun LazyListScope.calendarEntries(state: CalendarUiState, actions: CalendarActions) {
    val groups = state.selectedEntryGroups
    val projections = state.selectedProjections

    val taskError = state.taskResult.errorMessage

    if (taskError != null) {
        item {
            ErrorCard(
                modifier = Modifier.padding(horizontal = 16.dp),
                error = taskError,
                onRefresh = actions.onRetryTask,
            )
        }
    }

    item {
        Text(
            modifier = Modifier.padding(horizontal = 16.dp),
            text =
                stringResource(
                    id = R.string.selected_day,
                    DateUtils.format(
                        date = state.date,
                        pattern = stringResource(id = R.string.calendar_date_pattern),
                    ),
                ),
            style = MaterialTheme.typography.titleMedium,
        )
    }

    if (groups.isEmpty() && projections.isEmpty()) {
        item {
            SettingCard(
                modifier = Modifier.padding(horizontal = 16.dp),
                title = stringResource(id = R.string.calendar_day_empty_title),
                description = stringResource(id = R.string.calendar_day_empty_desc),
                leadingContent = { Icon(icon = Icons.Default.CalendarMonth) },
            )
        }
    }

    items(items = groups) { group ->
        if ((group.first() as? CalendarEntry)?.type == CalendarEntryType.NOTE) {
            CalendarNotes(
                entries = group.filterIsInstance<CalendarEntry>(),
                state = state,
                actions = actions,
            )
        } else {
            SettingsGroup(
                modifier = Modifier.padding(horizontal = 16.dp),
                items =
                    group.map { entry ->
                        when (entry) {
                            is CalendarTask -> {
                                val task = entry.task
                                val completion =
                                    stringResource(
                                        id =
                                            if (task.completed) R.string.task_completed
                                            else R.string.task_incomplete
                                    )
                                val toggle =
                                    stringResource(
                                        id =
                                            if (task.completed) R.string.reopen_task
                                            else R.string.complete_task,
                                        task.title,
                                    )

                                SettingItem(
                                    title = task.title,
                                    enabled = !state.taskResult.isLoading,
                                    description =
                                        listOfNotNull(
                                            task.description.takeIf { it.isNotBlank() },
                                            if (task.assignedToUserId == null)
                                                stringResource(id = R.string.task_shared)
                                            else
                                                task.assignedTo?.name
                                                    ?: stringResource(
                                                        id = R.string.task_assigned
                                                    ),
                                        )
                                            .joinToString(separator = " · "),
                                    onClick = { actions.onTask(task) },
                                    leadingContent = {
                                        Checkbox(
                                            modifier =
                                                Modifier.semantics {
                                                    contentDescription = toggle
                                                    stateDescription = completion
                                                },
                                            checked = task.completed,
                                            enabled = !state.taskResult.isLoading,
                                            onCheckedChange = { actions.onToggleTask(task) },
                                        )
                                    },
                                )
                            }

                            is CalendarEntry ->
                                SettingItem(
                                    title =
                                        if (entry.type == CalendarEntryType.EVENT)
                                            entry.title.orEmpty()
                                        else stringResource(id = R.string.calendar_type_period),
                                    description =
                                        if (entry.type == CalendarEntryType.PERIOD) {
                                            listOfNotNull(
                                                entry.period?.event?.let {
                                                    stringResource(id = it.label)
                                                },
                                                entry.period?.flowLevel?.let {
                                                    stringResource(id = it.label)
                                                },
                                                entry.period
                                                    ?.symptoms
                                                    ?.takeIf { it.isNotEmpty() }
                                                    ?.map { stringResource(id = it.label) }
                                                    ?.joinToString(),
                                                entry.notes?.takeIf { it.isNotBlank() },
                                            )
                                                .joinToString(separator = " · ")
                                                .ifBlank { stringResource(id = R.string.no_notes) }
                                        } else null,
                                    leadingContent = { Icon(icon = Icons.Default.Event) },
                                    onClick =
                                        if (
                                            entry.canManage(canTrackPeriods = state.canTrackPeriods)
                                        )
                                            ({ actions.onEdit(entry) })
                                        else null,
                                )
                        }
                    },
            )
        }
    }

    items(items = projections) { projection ->
        SettingCard(
            modifier = Modifier.padding(horizontal = 16.dp),
            title = projection.label,
            leadingContent = { Icon(icon = Icons.Default.AutoAwesome) },
        )
    }
}

@Composable
private fun CalendarNotes(
    entries: List<CalendarEntry>,
    state: CalendarUiState,
    actions: CalendarActions,
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        entries.forEach { entry ->
            key(entry.key) {
                HorizontalDivider(color = MaterialTheme.colorScheme.surfaceContainer)

                Column(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .clickable(
                                enabled = entry.canManage(canTrackPeriods = state.canTrackPeriods),
                                onClick = { actions.onEdit(entry) },
                            )
                            .padding(all = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(space = 8.dp),
                ) {
                    Text(
                        text =
                            DateUtils.format(
                                value = entry.createdAt,
                                pattern = DateUtils.TIME_PATTERN,
                            ),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )

                    MarkdownEditor(markdown = entry.notes.orEmpty(), readOnly = true)
                }
            }
        }
    }
}

internal data class CalendarActions(
    val onPrediction: () -> Unit,
    val onRefreshPrediction: () -> Unit,
    val onCreate: () -> Unit,
    val onEdit: (CalendarEntry) -> Unit,
    val onRefresh: () -> Unit,
    val onMove: (Int) -> Unit,
    val onSelect: (LocalDate) -> Unit,
    val onDismiss: () -> Unit,
    val onDelete: () -> Unit,
    val onAskDelete: () -> Unit,
    val onSave: () -> Unit,
    val onFormChange: (CalendarEntryFormState) -> Unit,
    val onTask: (Task) -> Unit,
    val onToggleTask: (Task) -> Unit,
    val onRetryTask: () -> Unit,
)
