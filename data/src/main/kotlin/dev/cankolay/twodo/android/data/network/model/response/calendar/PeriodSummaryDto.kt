package dev.cankolay.twodo.android.data.network.model.response.calendar

import dev.cankolay.twodo.android.domain.model.api.calendar.CycleHistory
import dev.cankolay.twodo.android.domain.model.api.calendar.CycleRange
import dev.cankolay.twodo.android.domain.model.api.calendar.DateWindow
import dev.cankolay.twodo.android.domain.model.api.calendar.FlowLevel
import dev.cankolay.twodo.android.domain.model.api.calendar.PeriodPrediction
import dev.cankolay.twodo.android.domain.model.api.calendar.PeriodPredictionReliability
import dev.cankolay.twodo.android.domain.model.api.calendar.PeriodSummary
import dev.cankolay.twodo.android.domain.model.api.calendar.PeriodSymptom
import kotlinx.serialization.Serializable
import java.time.LocalDate

@Serializable
data class DateWindowDto(
    val startDate: String,
    val endDate: String,
)

@Serializable
data class PeriodPredictionDto(
    val available: Boolean,
    val reliability: String? = null,
    val nextPeriodWindow: DateWindowDto? = null,
    val ovulationWindow: DateWindowDto? = null,
    val daysUntil: Int? = null,
    val cycleLengthDays: Int? = null,
    val periodDurationDays: Int? = null,
    val disclaimer: String? = null,
)

@Serializable
data class CycleRangeDto(
    val startDate: String,
    val endDate: String,
    val durationDays: Int,
    val isComplete: Boolean = true,
    val flowLevels: List<String> = emptyList(),
    val symptoms: List<String> = emptyList(),
)

@Serializable
data class CycleHistoryDto(
    val periodStartDate: String,
    val periodEndDate: String,
    val periodDurationDays: Int = 0,
    val cycleLengthDays: Int? = null,
)

@Serializable
data class PeriodSummaryDto(
    val date: String,
    val prediction: PeriodPredictionDto,
    val ranges: List<CycleRangeDto> = emptyList(),
    val cycles: List<CycleHistoryDto> = emptyList(),
)

fun DateWindowDto.toDomain(): DateWindow? {
    val start = parseDate(value = startDate) ?: return null
    val end = parseDate(value = endDate) ?: return null
    return DateWindow(startDate = start, endDate = end)
}

fun PeriodPredictionDto.toDomain() =
    PeriodPrediction(
        available = available,
        reliability =
            reliability?.let { PeriodPredictionReliability.fromValue(value = it) }
                ?: PeriodPredictionReliability.UNKNOWN,
        nextPeriodWindow = nextPeriodWindow?.toDomain(),
        ovulationWindow = ovulationWindow?.toDomain(),
        daysUntil = daysUntil,
        cycleLengthDays = cycleLengthDays,
        periodDurationDays = periodDurationDays,
        disclaimer = disclaimer,
    )

fun CycleRangeDto.toDomain(): CycleRange? {
    val start = parseDate(value = startDate) ?: return null
    val end = parseDate(value = endDate) ?: return null
    return CycleRange(
        startDate = start,
        endDate = end,
        durationDays = durationDays,
        isComplete = isComplete,
        flowLevels = flowLevels.map { FlowLevel.fromValue(value = it) },
        symptoms = symptoms.map { PeriodSymptom.fromValue(value = it) },
    )
}

fun CycleHistoryDto.toDomain(): CycleHistory? {
    val start = parseDate(value = periodStartDate) ?: return null
    val end = parseDate(value = periodEndDate) ?: return null
    return CycleHistory(
        periodStartDate = start,
        periodEndDate = end,
        periodDurationDays = periodDurationDays,
        cycleLengthDays = cycleLengthDays,
    )
}

fun PeriodSummaryDto.toDomain() =
    PeriodSummary(
        date = LocalDate.parse(date),
        prediction = prediction.toDomain(),
        ranges = ranges.mapNotNull { it.toDomain() },
        cycles = cycles.mapNotNull { it.toDomain() },
    )

private fun parseDate(value: String): LocalDate? = runCatching {
    LocalDate.parse(value)
}.getOrNull()
