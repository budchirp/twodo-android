package dev.cankolay.twodo.android.presentation.viewmodel.calendar

import dev.cankolay.twodo.android.domain.model.api.ApiResult
import dev.cankolay.twodo.android.domain.model.api.calendar.CalendarEntry
import dev.cankolay.twodo.android.domain.model.api.calendar.CalendarEntryInput
import dev.cankolay.twodo.android.domain.model.api.calendar.CalendarEntryType
import dev.cankolay.twodo.android.domain.model.api.calendar.FlowLevel
import dev.cankolay.twodo.android.domain.model.api.calendar.PeriodEvent
import dev.cankolay.twodo.android.domain.model.api.calendar.PeriodInput
import dev.cankolay.twodo.android.domain.model.api.calendar.PeriodSymptom
import dev.cankolay.twodo.android.domain.usecase.api.calendar.CreateCalendarEntryUseCase
import dev.cankolay.twodo.android.domain.usecase.api.calendar.DeleteCalendarEntryUseCase
import dev.cankolay.twodo.android.domain.usecase.api.calendar.UpdateCalendarEntryUseCase
import dev.cankolay.twodo.android.presentation.R
import dev.cankolay.twodo.android.presentation.core.OperationState
import dev.cankolay.twodo.android.presentation.core.toOperationState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate

data class CalendarEntryFormState(
    val entry: CalendarEntry? = null,
    val date: LocalDate,
    val type: CalendarEntryType = CalendarEntryType.NOTE,
    val notes: String = "",
    val periodEvent: PeriodEvent = PeriodEvent.DAY,
    val flowLevel: FlowLevel = FlowLevel.MEDIUM,
    val symptoms: Set<PeriodSymptom> = emptySet(),
    val title: String = "",
    val submitted: Boolean = false,
) {
    val isEvent: Boolean get() = type == CalendarEntryType.EVENT

    val textError: Int?
        get() = when {
            isEvent && submitted && title.isBlank() -> R.string.title_required
            isEvent && titleLength > 1000 -> R.string.calendar_title_limit
            !isEvent && notesLength > 1000 -> R.string.calendar_notes_limit
            else -> null
        }

    val editing: Boolean
        get() = entry != null

    val titleLength: Int
        get() = title.trim().let { it.codePointCount(0, it.length) }

    val notesLength: Int
        get() = notes.codePointCount(0, notes.length)
}

internal class CalendarEntryEditor(
    private val scope: CoroutineScope,
    private val _uiState: MutableStateFlow<CalendarUiState>,
    private val createEntry: CreateCalendarEntryUseCase,
    private val updateEntry: UpdateCalendarEntryUseCase,
    private val deleteEntry: DeleteCalendarEntryUseCase,
) {
    private var job: Job? = null
    private val busy: Boolean get() = job?.isActive == true || _uiState.value.taskResult.isLoading

    fun cancel() {
        job?.cancel()
    }

    fun openForm() {
        if (busy) return

        _uiState.update {
            it.copy(
                form = CalendarEntryFormState(date = it.date),
                sheet = CalendarSheet.Entry,
                result = OperationState.Idle,
            )
        }
    }

    fun openForm(entry: CalendarEntry) {
        if (
            busy ||
            !entry.canManage(canTrackPeriods = _uiState.value.canTrackPeriods)
        )
            return

        _uiState.update {
            it.copy(
                date = entry.date,
                result = OperationState.Idle,
                sheet = CalendarSheet.Entry,
                form =
                    CalendarEntryFormState(
                        entry = entry,
                        date = entry.date,
                        type = entry.type,
                        notes = entry.notes.orEmpty(),
                        title = entry.title.orEmpty(),
                        periodEvent = entry.period?.event ?: PeriodEvent.DAY,
                        flowLevel = entry.period?.flowLevel ?: FlowLevel.MEDIUM,
                        symptoms = entry.period?.symptoms.orEmpty().toSet(),
                    ),
            )
        }
    }

    fun updateForm(form: CalendarEntryFormState) {
        if (_uiState.value.result.isLoading || _uiState.value.sheet != CalendarSheet.Entry) return

        _uiState.update { it.copy(form = form, result = OperationState.Idle) }
    }

    fun dismiss() {
        if (_uiState.value.result.isLoading) return

        _uiState.update { it.copy(sheet = null, result = OperationState.Idle) }
    }

    fun askDelete() {
        if (_uiState.value.result.isLoading || _uiState.value.form.entry == null) return

        _uiState.update { it.copy(sheet = CalendarSheet.Delete, result = OperationState.Idle) }
    }

    fun save() {
        if (_uiState.value.sheet != CalendarSheet.Entry) return

        val form = _uiState.value.form.copy(submitted = true)

        if (!form.type.canCreate(canTrackPeriods = _uiState.value.canTrackPeriods)) return

        _uiState.update { it.copy(form = form) }

        if (form.textError != null) return

        val input =
            CalendarEntryInput(
                date = form.date,
                type = form.type,
                notes = if (form.type == CalendarEntryType.EVENT) null else form.notes,
                title = if (form.type == CalendarEntryType.EVENT) form.title.trim() else null,
                period =
                    if (form.type == CalendarEntryType.PERIOD)
                        PeriodInput(
                            event = form.periodEvent,
                            flowLevel = form.flowLevel,
                            symptoms = form.symptoms.toList(),
                        )
                    else null,
            )

        submit {
            if (form.entry != null) updateEntry(id = form.entry.id, input = input)
            else createEntry(input = input)
        }
    }

    fun delete() {
        val entry = _uiState.value.form.entry ?: return

        if (!entry.canManage(canTrackPeriods = _uiState.value.canTrackPeriods)) return

        submit { deleteEntry(id = entry.id) }
    }

    private fun submit(block: suspend () -> ApiResult<*>) {
        if (busy) return

        _uiState.update { it.copy(result = OperationState.Loading) }

        job =
            scope.launch {
                val result = block()

                val status = result.toOperationState()
                _uiState.update {
                    if (status.succeeded) {
                        it.copy(sheet = null, result = OperationState.Idle)
                    } else {
                        it.copy(result = status)
                    }
                }
            }
    }
}

fun CalendarEntryType.canCreate(canTrackPeriods: Boolean): Boolean =
    when (this) {
        CalendarEntryType.NOTE,
        CalendarEntryType.EVENT -> true

        CalendarEntryType.PERIOD -> canTrackPeriods
    }

fun CalendarEntry.canManage(canTrackPeriods: Boolean): Boolean =
    createdBy != null && type.canCreate(canTrackPeriods = canTrackPeriods)
