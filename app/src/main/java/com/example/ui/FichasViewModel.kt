package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.DateHelper
import com.example.data.FichasRepository
import com.example.data.LocalPrefsStore
import com.example.data.SubtaskItem
import com.example.data.TaskItem
import com.example.data.TaskList
import com.example.data.TaskPriority
import com.example.data.TaskRepeat
import com.example.data.UiState
import com.example.data.UserPreferences
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class FichasTab {
    TODAY,
    LISTS,
    SUMMARY,
    SETTINGS
}

data class AppMessage(
    val text: String,
    val actionLabel: String? = null,
    val onAction: (() -> Unit)? = null
)

data class SummaryMetrics(
    val totalCount: Int = 0,
    val pendingCount: Int = 0,
    val completedCount: Int = 0,
    val overdueCount: Int = 0,
    val dueTodayCount: Int = 0,
    val highCount: Int = 0,
    val mediumCount: Int = 0,
    val lowCount: Int = 0,
    val noneCount: Int = 0
) {
    val completionFraction: Float
        get() = if (totalCount == 0) 0f else completedCount.toFloat() / totalCount.toFloat()
}

class FichasViewModel(
    private val repository: FichasRepository,
    val currentUserId: String,
    val userDisplayName: String,
    val userEmail: String,
    private val localPrefsStore: LocalPrefsStore? = null,
    private val onScheduleReminder: (TaskItem) -> Unit = {},
    private val onCancelReminder: (String) -> Unit = {}
) : ViewModel() {

    fun loadTaskRepeat(taskId: String): TaskRepeat =
        localPrefsStore?.loadTaskRepeat(taskId) ?: TaskRepeat.NONE

    val tasksState: StateFlow<UiState<List<TaskItem>>> = repository.observeTasks(currentUserId)
        .map<List<TaskItem>, UiState<List<TaskItem>>> { raw ->
            val sorted = raw.sortedWith(
                compareBy<TaskItem>(
                    { it.completed },
                    { it.priorityEnum.sortRank },
                    { if (it.dueDate.isBlank()) "9999-99-99" else it.dueDate },
                    { it.dueTime.ifBlank { "99:99" } },
                    { -(it.createdAt?.seconds ?: 0L) }
                )
            )
            UiState.Success(sorted)
        }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing tasks", rootError)
            emit(UiState.Error(rootError.message ?: "No se pudieron cargar tus fichas."))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    val listsState: StateFlow<UiState<List<TaskList>>> = repository.observeLists(currentUserId)
        .map<List<TaskList>, UiState<List<TaskList>>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing lists", rootError)
            emit(UiState.Error(rootError.message ?: "No se pudieron cargar tus listas."))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    val preferencesState: StateFlow<UserPreferences> = repository.observePreferences(currentUserId)
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            Log.w(TAG, "Error observing preferences", firestoreError ?: error)
            emit(UserPreferences(userId = currentUserId))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UserPreferences(userId = currentUserId)
        )

    private val _selectedTab = MutableStateFlow(FichasTab.TODAY)
    val selectedTab: StateFlow<FichasTab> = _selectedTab.asStateFlow()

    // Empty string = "Todas"
    private val _selectedDateIso = MutableStateFlow("")
    val selectedDateIso: StateFlow<String> = _selectedDateIso.asStateFlow()

    // Empty string = all lists
    private val _selectedListId = MutableStateFlow("")
    val selectedListId: StateFlow<String> = _selectedListId.asStateFlow()

    // null = all priorities
    private val _selectedPriorityFilter = MutableStateFlow<TaskPriority?>(null)
    val selectedPriorityFilter: StateFlow<TaskPriority?> = _selectedPriorityFilter.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _selectedTaskId = MutableStateFlow<String?>(null)
    val selectedTaskId: StateFlow<String?> = _selectedTaskId.asStateFlow()

    private val _editingTask = MutableStateFlow<TaskItem?>(null)
    val editingTask: StateFlow<TaskItem?> = _editingTask.asStateFlow()

    private val _editorInitialDate = MutableStateFlow(DateHelper.todayIso())
    val editorInitialDate: StateFlow<String> = _editorInitialDate.asStateFlow()

    private val _isEditorOpen = MutableStateFlow(false)
    val isEditorOpen: StateFlow<Boolean> = _isEditorOpen.asStateFlow()

    private val _isSaving = MutableStateFlow(false)
    val isSaving: StateFlow<Boolean> = _isSaving.asStateFlow()

    private val _messages = MutableSharedFlow<AppMessage>(extraBufferCapacity = 4)
    val messages: SharedFlow<AppMessage> = _messages.asSharedFlow()

    private fun emitMessage(text: String, actionLabel: String? = null, onAction: (() -> Unit)? = null) {
        _messages.tryEmit(AppMessage(text = text, actionLabel = actionLabel, onAction = onAction))
    }

    fun selectTab(tab: FichasTab) {
        _selectedTab.value = tab
    }

    fun selectDateFilter(isoDate: String) {
        _selectedDateIso.value = isoDate
    }

    fun selectListFilter(listId: String) {
        _selectedListId.value = listId
    }

    fun selectPriorityFilter(priority: TaskPriority?) {
        _selectedPriorityFilter.value = if (_selectedPriorityFilter.value == priority) null else priority
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun openTaskDetail(taskId: String) {
        _selectedTaskId.value = taskId
    }

    fun closeTaskDetail() {
        _selectedTaskId.value = null
    }

    fun openNewTaskEditor(initialDate: String? = null) {
        _editingTask.value = null
        _editorInitialDate.value = when {
            initialDate != null -> initialDate
            _selectedDateIso.value.isNotBlank() -> _selectedDateIso.value
            else -> DateHelper.todayIso()
        }
        _isEditorOpen.value = true
    }

    fun openEditTaskEditor(task: TaskItem) {
        _editingTask.value = task
        _editorInitialDate.value = task.dueDate
        _isEditorOpen.value = true
    }

    fun closeEditor() {
        _isEditorOpen.value = false
        _editingTask.value = null
    }

    fun availableLists(customLists: List<TaskList>): List<TaskList> {
        val defaultList = TaskList(
            id = TaskItem.DEFAULT_LIST_ID,
            userId = currentUserId,
            name = TaskItem.DEFAULT_LIST_NAME,
            sortOrder = 0L
        )
        return listOf(defaultList) + customLists.filter { it.id != TaskItem.DEFAULT_LIST_ID }
    }

    fun computeMetrics(tasks: List<TaskItem>): SummaryMetrics {
        val today = DateHelper.todayIso()
        val pending = tasks.filter { !it.completed }
        return SummaryMetrics(
            totalCount = tasks.size,
            pendingCount = pending.size,
            completedCount = tasks.count { it.completed },
            overdueCount = pending.count { DateHelper.isOverdue(it.dueDate, false) },
            dueTodayCount = pending.count { it.dueDate == today },
            highCount = pending.count { it.priorityEnum == TaskPriority.HIGH },
            mediumCount = pending.count { it.priorityEnum == TaskPriority.MEDIUM },
            lowCount = pending.count { it.priorityEnum == TaskPriority.LOW },
            noneCount = pending.count { it.priorityEnum == TaskPriority.NONE }
        )
    }

    fun saveTask(
        existingTask: TaskItem?,
        title: String,
        notes: String,
        priority: TaskPriority,
        listId: String,
        listName: String,
        dueDate: String,
        dueTime: String,
        subtasks: List<SubtaskItem>,
        repeat: TaskRepeat = TaskRepeat.NONE
    ) {
        if (title.trim().isEmpty()) {
            emitMessage("Escribe un título para guardar la ficha.")
            return
        }
        _isSaving.value = true
        val result: Result<String> = if (existingTask == null) {
            repository.createTask(
                title = title,
                notes = notes,
                priority = priority,
                listId = listId,
                listName = listName,
                dueDate = dueDate,
                dueTime = dueTime,
                subtasks = subtasks,
                onServerError = { err ->
                    emitMessage(err.localizedMessage ?: "No se pudo guardar la ficha.")
                }
            )
        } else {
            repository.updateTask(
                taskId = existingTask.id,
                title = title,
                notes = notes,
                priority = priority,
                completed = existingTask.completed,
                listId = listId,
                listName = listName,
                dueDate = dueDate,
                dueTime = dueTime,
                subtasks = subtasks,
                onServerError = { err ->
                    emitMessage(err.localizedMessage ?: "No se pudo guardar la ficha.")
                }
            ).map { existingTask.id }
        }
        _isSaving.value = false
        result.onSuccess { savedTaskId ->
            localPrefsStore?.saveTaskRepeat(savedTaskId, repeat)
            val savedTask = TaskItem(
                id = savedTaskId,
                title = title.trim(),
                notes = notes.trim(),
                listName = listName.trim(),
                dueDate = dueDate.trim(),
                dueTime = dueTime.trim(),
                completed = existingTask?.completed ?: false
            )
            if (savedTask.completed) {
                onCancelReminder(savedTaskId)
            } else {
                onScheduleReminder(savedTask)
            }
            closeEditor()
        }.onFailure { err ->
            emitMessage(err.localizedMessage ?: "No se pudo guardar la ficha.")
        }
    }

    fun toggleTaskCompleted(task: TaskItem) {
        val nextCompleted = !task.completed
        repository.toggleTaskCompleted(
            taskId = task.id,
            completed = nextCompleted,
            onServerError = {
                emitMessage("No se pudo actualizar el estado de la ficha.")
            }
        ).onSuccess {
            if (nextCompleted) {
                onCancelReminder(task.id)
            } else {
                onScheduleReminder(task.copy(completed = false))
            }
            emitMessage(
                text = if (nextCompleted) "Ficha completada" else "Ficha marcada pendiente",
                actionLabel = "Deshacer",
                onAction = {
                    repository.toggleTaskCompleted(
                        taskId = task.id,
                        completed = task.completed,
                        onServerError = {
                            emitMessage("No se pudo deshacer el cambio.")
                        }
                    ).onSuccess {
                        if (task.completed) {
                            onCancelReminder(task.id)
                        } else {
                            onScheduleReminder(task.copy(completed = false))
                        }
                    }.onFailure {
                        emitMessage("No se pudo deshacer el cambio.")
                    }
                }
            )
        }.onFailure {
            emitMessage("No se pudo actualizar el estado de la ficha.")
        }
    }

    fun toggleSubtask(task: TaskItem, subtaskId: String) {
        val updated = task.subtasks.map { step ->
            if (step.id == subtaskId) step.copy(done = !step.done) else step
        }
        repository.updateSubtasks(
            taskId = task.id,
            subtasks = updated,
            onServerError = {
                emitMessage("No se pudo actualizar el paso.")
            }
        ).onFailure {
            emitMessage("No se pudo actualizar el paso.")
        }
    }

    fun addSubtaskToTask(task: TaskItem, title: String) {
        val clean = title.trim()
        if (clean.isEmpty()) return
        if (task.subtasks.size >= TaskItem.MAX_SUBTASKS) {
            emitMessage("Máximo ${TaskItem.MAX_SUBTASKS} pasos por ficha.")
            return
        }
        val updated = task.subtasks + SubtaskItem(title = clean, done = false)
        repository.updateSubtasks(
            taskId = task.id,
            subtasks = updated,
            onServerError = {
                emitMessage("No se pudo añadir el paso.")
            }
        ).onFailure {
            emitMessage("No se pudo añadir el paso.")
        }
    }

    fun removeSubtaskFromTask(task: TaskItem, subtaskId: String) {
        val updated = task.subtasks.filterNot { it.id == subtaskId }
        repository.updateSubtasks(
            taskId = task.id,
            subtasks = updated,
            onServerError = {
                emitMessage("No se pudo eliminar el paso.")
            }
        ).onFailure {
            emitMessage("No se pudo eliminar el paso.")
        }
    }

    fun deleteTask(task: TaskItem) {
        val savedRepeat = localPrefsStore?.loadTaskRepeat(task.id) ?: TaskRepeat.NONE
        repository.deleteTask(
            taskId = task.id,
            onServerError = {
                emitMessage("No se pudo eliminar la ficha.")
            }
        ).onSuccess {
            onCancelReminder(task.id)
            localPrefsStore?.deleteTaskRepeat(task.id)
            if (_selectedTaskId.value == task.id) {
                _selectedTaskId.value = null
            }
            emitMessage(
                text = "Ficha eliminada",
                actionLabel = "Deshacer",
                onAction = {
                    if (savedRepeat != TaskRepeat.NONE) {
                        localPrefsStore?.saveTaskRepeat(task.id, savedRepeat)
                    }
                    repository.restoreTask(
                        task = task,
                        onServerError = {
                            localPrefsStore?.deleteTaskRepeat(task.id)
                            onCancelReminder(task.id)
                            emitMessage("No se pudo restaurar la ficha.")
                        }
                    ).onSuccess {
                        if (!task.completed) {
                            onScheduleReminder(task)
                        }
                    }.onFailure {
                        localPrefsStore?.deleteTaskRepeat(task.id)
                        onCancelReminder(task.id)
                        emitMessage("No se pudo restaurar la ficha.")
                    }
                }
            )
        }.onFailure {
            emitMessage("No se pudo eliminar la ficha.")
        }
    }

    fun createList(name: String, currentCustomCount: Int) {
        val clean = name.trim()
        if (clean.isEmpty()) {
            emitMessage("Escribe un nombre para la lista.")
            return
        }
        repository.createList(
            name = clean,
            sortOrder = (currentCustomCount + 1).toLong(),
            onServerError = {
                emitMessage("No se pudo crear la lista.")
            }
        ).onSuccess { created ->
            _selectedListId.value = created.id
            emitMessage("Lista «${created.name}» creada")
        }.onFailure {
            emitMessage("No se pudo crear la lista.")
        }
    }

    fun deleteList(list: TaskList) {
        val currentTasks = (tasksState.value as? UiState.Success)?.data.orEmpty()
        val matchingTasks = currentTasks.filter { it.listId == list.id }
        repository.deleteListAndReassignTasks(
            listId = list.id,
            tasksInList = matchingTasks,
            onServerError = {
                emitMessage("No se pudo eliminar la lista.")
            }
        ).onSuccess {
            if (_selectedListId.value == list.id) {
                _selectedListId.value = ""
            }
            emitMessage("Lista eliminada")
        }.onFailure {
            emitMessage("No se pudo eliminar la lista.")
        }
    }

    fun updateShowCompleted(show: Boolean) {
        val currentDefault = preferencesState.value.defaultPriorityEnum
        viewModelScope.launch {
            repository.savePreferences(showCompleted = show, defaultPriority = currentDefault)
                .onFailure {
                    emitMessage("No se pudo guardar la preferencia.")
                }
        }
    }

    fun updateDefaultPriority(priority: TaskPriority) {
        val currentShow = preferencesState.value.showCompleted
        viewModelScope.launch {
            repository.savePreferences(showCompleted = currentShow, defaultPriority = priority)
                .onFailure {
                    emitMessage("No se pudo guardar la prioridad inicial.")
                }
        }
    }

    private companion object {
        const val TAG = "FichasVM"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
