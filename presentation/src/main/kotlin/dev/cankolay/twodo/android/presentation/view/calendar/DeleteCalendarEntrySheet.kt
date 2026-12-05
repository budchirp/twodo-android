package dev.cankolay.twodo.android.presentation.view.calendar

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import dev.cankolay.twodo.android.presentation.R
import dev.cankolay.twodo.android.presentation.composable.app.layout.DestructiveConfirmationSheet
import dev.cankolay.twodo.android.presentation.core.OperationState

@Composable
internal fun DeleteCalendarEntrySheet(result: OperationState, actions: CalendarActions) {

    DestructiveConfirmationSheet(
        title = stringResource(id = R.string.delete_calendar_entry),
        description = stringResource(id = R.string.delete_calendar_entry_desc),
        confirmText = stringResource(id = R.string.delete),
        result = result,
        onDismiss = actions.onDismiss,
        onConfirm = actions.onDelete,
    )
}
