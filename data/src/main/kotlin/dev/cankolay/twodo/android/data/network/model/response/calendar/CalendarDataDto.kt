package dev.cankolay.twodo.android.data.network.model.response.calendar

import dev.cankolay.twodo.android.domain.model.api.calendar.CalendarData
import dev.cankolay.twodo.android.domain.model.api.calendar.CalendarItem
import dev.cankolay.twodo.android.domain.model.api.calendar.CalendarProjection
import dev.cankolay.twodo.android.domain.model.api.calendar.CalendarProjectionType
import dev.cankolay.twodo.android.domain.model.api.calendar.CalendarTask
import dev.cankolay.twodo.android.domain.model.api.task.updatedAtInstant
import kotlinx.serialization.Serializable
import java.time.LocalDate

@Serializable
data class CalendarDataDto(
    val date: String,
    val entries: List<CalendarItemDto>,
    val projections: List<CalendarProjectionDto>,
    val prediction: PeriodPredictionDto,
)

@Serializable
data class CalendarProjectionDto(
    val type: String,
    val startDate: String,
    val endDate: String,
    val label: String,
    val peakDate: String? = null,
)

fun CalendarDataDto.toDomain(startDate: LocalDate, endDate: LocalDate) =
    CalendarData(
        date = LocalDate.parse(date),
        startDate = startDate,
        endDate = endDate,
        entries = entries.toDomainItems(),
        projections =
            projections.map {
                CalendarProjection(
                    type = CalendarProjectionType.fromValue(it.type),
                    startDate = LocalDate.parse(it.startDate),
                    endDate = LocalDate.parse(it.endDate),
                    label = it.label,
                    peakDate = it.peakDate?.let(LocalDate::parse),
                )
            },
        prediction = prediction.toDomain(),
    )

private fun List<CalendarItemDto>.toDomainItems(): List<CalendarItem> {
    val items = map { it.toDomain() }
    val tasks = items.filterIsInstance<CalendarTask>()
        .sortedByDescending { it.task.updatedAtInstant }

    if (tasks.size < 2) return items

    var taskIndex = 0
    return items.map { item ->
        if (item is CalendarTask) tasks[taskIndex++] else item
    }
}
