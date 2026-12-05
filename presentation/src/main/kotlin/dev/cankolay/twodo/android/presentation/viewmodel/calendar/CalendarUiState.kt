package dev.cankolay.twodo.android.presentation.viewmodel.calendar

import dev.cankolay.twodo.android.domain.model.api.calendar.CalendarEntry
import dev.cankolay.twodo.android.domain.model.api.calendar.CalendarEntryType
import dev.cankolay.twodo.android.domain.model.api.calendar.CalendarItem
import dev.cankolay.twodo.android.domain.model.api.calendar.CalendarProjection
import dev.cankolay.twodo.android.domain.model.api.calendar.CalendarTask
import dev.cankolay.twodo.android.domain.model.api.calendar.PeriodSummary
import dev.cankolay.twodo.android.presentation.core.OperationState
import java.time.LocalDate
import java.time.YearMonth

enum class CalendarSheet {
    Prediction,
    Entry,
    Delete,
}

data class CalendarUiState(
    val entries: List<CalendarItem>? = null,
    val projections: List<CalendarProjection> = emptyList(),
    val load: OperationState = OperationState.Idle,
    val prediction: PeriodSummary? = null,
    val predictionLoad: OperationState = OperationState.Idle,
    val result: OperationState = OperationState.Idle,
    val taskResult: OperationState = OperationState.Idle,
    val date: LocalDate = LocalDate.now(),
    val form: CalendarEntryFormState = CalendarEntryFormState(date = date),
    val sheet: CalendarSheet? = null,
    val canTrackPeriods: Boolean = false,
) {
    val month: YearMonth
        get() = YearMonth.from(date)

    val entryTypes: List<CalendarEntryType>
        get() = CalendarEntryType.entries.filter { it.canCreate(canTrackPeriods) }

    val selectedEntryGroups: List<List<CalendarItem>>
        get() = entries.orEmpty()
            .filter { it.date == date }
            .groupBy {
                when (it) {
                    is CalendarEntry -> it.type.value
                    is CalendarTask -> "task"
                }
            }
            .values
            .toList()

    val selectedProjections: List<CalendarProjection>
        get() = projections.filter { date in it.startDate..it.endDate }
}
