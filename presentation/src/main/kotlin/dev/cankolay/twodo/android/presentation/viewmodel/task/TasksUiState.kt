package dev.cankolay.twodo.android.presentation.viewmodel.task

import dev.cankolay.twodo.android.domain.model.api.task.Task
import dev.cankolay.twodo.android.domain.model.api.task.TaskLimits
import dev.cankolay.twodo.android.domain.model.api.user.User
import dev.cankolay.twodo.android.presentation.R
import dev.cankolay.twodo.android.presentation.core.OperationState
import java.time.LocalDate

data class TasksUiState(
    val tasks: List<Task>? = null,
    val load: OperationState = OperationState.Idle,
    val toggle: OperationState = OperationState.Idle,
)

data class TaskEditorState(
    val original: Task? = null,
    val title: String = original?.title.orEmpty(),
    val description: String = original?.description.orEmpty(),
    val dueDate: LocalDate? = original?.dueDate,
    val assignedToUserId: String? = original?.assignedToUserId,
    val completed: Boolean = original?.completed ?: false,
    val validate: Boolean = false,
    val load: OperationState = OperationState.Idle,
    val save: OperationState = OperationState.Idle,
    val delete: OperationState = OperationState.Idle,
) {
    val busy: Boolean
        get() = load.isLoading || save.isLoading || delete.isLoading

    val titleLength: Int
        get() = title.trim().let { it.codePointCount(0, it.length) }

    val descriptionLength: Int
        get() = description.codePointCount(0, description.length)

    val valid: Boolean
        get() = title.isNotBlank() &&
                titleLength <= TaskLimits.TITLE &&
                descriptionLength <= TaskLimits.DESCRIPTION

    internal fun withTask(task: Task): TaskEditorState = copy(
        original = task,
        title = if (title == original?.title.orEmpty()) task.title else title,
        description = if (description == original?.description.orEmpty()) task.description else description,
        dueDate = if (dueDate == original?.dueDate) task.dueDate else dueDate,
        assignedToUserId = if (assignedToUserId == original?.assignedToUserId) task.assignedToUserId else assignedToUserId,
        completed = if (completed == (original?.completed ?: false)) task.completed else completed,
        load = OperationState.Success,
    )

    fun canEdit(creating: Boolean): Boolean = !busy && (creating || original != null)

    val titleError: Int?
        get() = when {
            validate && title.isBlank() -> R.string.title_required
            titleLength > TaskLimits.TITLE -> R.string.task_title_limit
            else -> null
        }

    val descriptionError: Int?
        get() = R.string.task_description_limit.takeIf { descriptionLength > TaskLimits.DESCRIPTION }

    val changed: Boolean
        get() = original == null ||
                title.trim() != original.title ||
                description != original.description ||
                dueDate != original.dueDate ||
                assignedToUserId != original.assignedToUserId ||
                completed != original.completed
}

data class TaskUiState(
    val editor: TaskEditorState = TaskEditorState(),
    val members: List<User> = emptyList(),
    val userId: String? = null,
    val membersLoad: OperationState = OperationState.Idle,
    val finished: Boolean = false,
)
