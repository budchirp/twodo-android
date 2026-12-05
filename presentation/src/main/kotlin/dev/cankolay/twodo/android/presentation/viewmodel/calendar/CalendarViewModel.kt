package dev.cankolay.twodo.android.presentation.viewmodel.calendar

import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dev.cankolay.twodo.android.domain.model.api.ApiResult
import dev.cankolay.twodo.android.domain.model.api.calendar.CalendarEntry
import dev.cankolay.twodo.android.domain.model.api.task.Task
import dev.cankolay.twodo.android.domain.model.api.user.Gender
import dev.cankolay.twodo.android.domain.model.application.SessionOwner
import dev.cankolay.twodo.android.domain.model.application.SessionState
import dev.cankolay.twodo.android.domain.model.application.sessionOwner
import dev.cankolay.twodo.android.domain.usecase.api.calendar.CreateCalendarEntryUseCase
import dev.cankolay.twodo.android.domain.usecase.api.calendar.DeleteCalendarEntryUseCase
import dev.cankolay.twodo.android.domain.usecase.api.calendar.GetCalendarUseCase
import dev.cankolay.twodo.android.domain.usecase.api.calendar.GetPeriodsUseCase
import dev.cankolay.twodo.android.domain.usecase.api.calendar.ObserveCalendarRevisionUseCase
import dev.cankolay.twodo.android.domain.usecase.api.calendar.ObserveCalendarUseCase
import dev.cankolay.twodo.android.domain.usecase.api.calendar.UpdateCalendarEntryUseCase
import dev.cankolay.twodo.android.domain.usecase.api.task.SetTaskCompletionUseCase
import dev.cankolay.twodo.android.domain.usecase.application.session.ObserveSessionUseCase
import dev.cankolay.twodo.android.presentation.core.BaseViewModel
import dev.cankolay.twodo.android.presentation.core.OperationState
import dev.cankolay.twodo.android.presentation.core.toOperationState
import dev.cankolay.twodo.android.presentation.viewmodel.task.TaskCompletionAction
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.YearMonth
import javax.inject.Inject

@HiltViewModel
class CalendarViewModel
@Inject
constructor(
    private val observeEntries: ObserveCalendarUseCase,
    private val getEntries: GetCalendarUseCase,
    private val getPrediction: GetPeriodsUseCase,
    createEntry: CreateCalendarEntryUseCase,
    updateEntry: UpdateCalendarEntryUseCase,
    deleteEntry: DeleteCalendarEntryUseCase,
    private val observeSession: ObserveSessionUseCase,
    observeRevision: ObserveCalendarRevisionUseCase,
    setTaskCompletion: SetTaskCompletionUseCase,
) : BaseViewModel<CalendarUiState>(initialState = CalendarUiState()) {
    private val editor = CalendarEntryEditor(
        viewModelScope, _uiState, createEntry, updateEntry, deleteEntry,
    )
    private var loadJob: Job? = null
    private var requestDate: LocalDate? = null
    private var predictionJob: Job? = null
    private val completion = TaskCompletionAction(viewModelScope, setTaskCompletion) { status ->
        _uiState.update { it.copy(taskResult = status) }
    }
    private var owner: SessionOwner? = null

    init {
        viewModelScope.launch {
            observeSession().collect { state ->
                val user = (state as? SessionState.Active)?.user
                val next =
                    user?.sessionOwner

                if (owner != null && next != owner) {
                    loadJob?.cancel()
                    predictionJob?.cancel()
                    completion.cancel()
                    editor.cancel()
                    _uiState.value = CalendarUiState()
                }

                owner = next

                _uiState.update {
                    it.copy(
                        canTrackPeriods =
                            (state as? SessionState.Active)?.user?.gender == Gender.FEMALE
                    )
                }
            }
        }

        viewModelScope.launch {
            observeRevision().drop(1).collect {
                loadJob?.cancel()
                predictionJob?.cancel()
                fetch(forceRefresh = true)
                if (uiState.value.sheet == CalendarSheet.Prediction) {
                    openPrediction(forceRefresh = true)
                }
            }
        }

        viewModelScope.launch {
            observeEntries().collect { data ->
                _uiState.update {
                    when {
                        data == null ->
                            it.copy(
                                entries = null,
                                projections = emptyList(),
                                load = if (it.entries != null) OperationState.Idle else it.load,
                                prediction = null,
                                predictionLoad = if (it.entries != null) OperationState.Idle else it.predictionLoad,
                            )

                        data.startDate == it.month.atDay(1) &&
                                data.endDate == it.month.atEndOfMonth() ->
                            it.copy(
                                entries = data.entries,
                                projections =
                                    if (data.prediction.available) data.projections else emptyList(),
                            )

                        else -> it
                    }
                }
            }
        }

        fetch()
    }

    fun openPrediction(forceRefresh: Boolean = false) {
        if (uiState.value.result.isLoading) return

        _uiState.update { it.copy(sheet = CalendarSheet.Prediction, result = OperationState.Idle) }
        if (predictionJob?.isActive == true) return

        _uiState.update { it.copy(predictionLoad = OperationState.Loading) }

        predictionJob =
            viewModelScope.launch {
                val result = getPrediction(date = LocalDate.now(), forceRefresh = forceRefresh)

                _uiState.update {
                    it.copy(
                        prediction =
                            if (result is ApiResult.Success) result.data else it.prediction,
                        predictionLoad = result.toOperationState(),
                    )
                }
            }
    }

    fun openForm() = editor.openForm()
    fun openForm(entry: CalendarEntry) = editor.openForm(entry)
    fun updateForm(form: CalendarEntryFormState) = editor.updateForm(form)
    fun dismiss() = editor.dismiss()
    fun askDelete() = editor.askDelete()

    fun select(date: LocalDate) {
        val monthChanged = uiState.value.month != YearMonth.from(date)
        _uiState.update { it.copy(date = date) }
        if (monthChanged) {
            loadJob?.cancel()
            fetch()
        }
    }

    fun move(months: Int) {
        select(uiState.value.date.plusMonths(months.toLong()))
    }

    fun fetch(forceRefresh: Boolean = false) {
        val date = LocalDate.now()
        if (loadJob?.isActive == true && requestDate == date) return

        loadJob?.cancel()
        requestDate = date

        val month = uiState.value.month

        if (uiState.value.sheet == CalendarSheet.Prediction && uiState.value.prediction?.date != date) {
            openPrediction(forceRefresh = true)
        }

        _uiState.update { it.copy(load = OperationState.Loading) }

        loadJob =
            viewModelScope.launch {
                val result =
                    getEntries(
                        date = date,
                        startDate = month.atDay(1),
                        endDate = month.atEndOfMonth(),
                        forceRefresh = forceRefresh,
                    )

                _uiState.update { it.copy(load = result.toOperationState()) }
            }
    }

    fun save() = editor.save()
    fun delete() = editor.delete()

    fun toggleTask(task: Task) {
        if (!uiState.value.result.isLoading) completion.toggle(task)
    }

    fun retryTask() {
        if (!uiState.value.result.isLoading) completion.retry()
    }
}
