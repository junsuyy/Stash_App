package com.stash.app.ui.tasks

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.stash.app.data.local.CategoryEntity
import com.stash.app.data.local.NoteWithDetails
import com.stash.app.data.repository.StashRepository
import com.stash.app.data.repository.TaskToggleHold
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class TasksUiState(
    val categories: List<CategoryEntity> = emptyList(),
    val selectedCategoryId: Long? = null,
    val pendingTasks: List<NoteWithDetails> = emptyList(),
    val completedTasks: List<NoteWithDetails> = emptyList(),
    val totalTaskCount: Int = 0,
    val nowMs: Long = System.currentTimeMillis(),
    val isLoading: Boolean = true,
    val errorMessage: String? = null
)

class TasksViewModel(
    private val repository: StashRepository
) : ViewModel() {

    private val selectedCategoryIdFlow = MutableStateFlow<Long?>(null)
    private val nowMsFlow = MutableStateFlow(System.currentTimeMillis())
    private val actionErrorFlow = MutableStateFlow<String?>(null)
    private val bucketHold = TaskToggleHold(viewModelScope)

    val uiState: StateFlow<TasksUiState> = combine(
        repository.observeTasks(),
        repository.observeCategories(),
        selectedCategoryIdFlow,
        nowMsFlow,
        actionErrorFlow,
        bucketHold.heldBuckets
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        val allTasks = values[0] as List<NoteWithDetails>
        @Suppress("UNCHECKED_CAST")
        val categories = values[1] as List<CategoryEntity>
        val selectedCategoryId = values[2] as Long?
        val nowMs = values[3] as Long
        val actionError = values[4] as String?
        @Suppress("UNCHECKED_CAST")
        val heldBuckets = values[5] as Map<Long, Boolean>

        val effectiveCategoryId = selectedCategoryId?.takeIf { id ->
            categories.any { it.id == id }
        }
        val filtered = if (effectiveCategoryId == null) {
            allTasks
        } else {
            allTasks.filter { it.note.categoryId == effectiveCategoryId }
        }
        val (pending, completed) = StashRepository.partitionTasksWithHold(
            tasks = filtered,
            heldBuckets = heldBuckets,
            nowMs = null
        )

        TasksUiState(
            categories = categories,
            selectedCategoryId = effectiveCategoryId,
            pendingTasks = pending,
            completedTasks = completed,
            totalTaskCount = allTasks.size,
            nowMs = nowMs,
            isLoading = false,
            errorMessage = actionError
        )
    }.catch { throwable ->
        emit(
            TasksUiState(
                isLoading = false,
                errorMessage = throwable.message ?: repository.currentStrings().errLoadTasks
            )
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = TasksUiState()
    )

    fun refreshTimeWindow() {
        val now = System.currentTimeMillis()
        if (kotlin.math.abs(now - nowMsFlow.value) >= 60_000L) {
            nowMsFlow.value = now
        }
    }

    fun selectCategory(categoryId: Long?) {
        selectedCategoryIdFlow.value = categoryId
    }

    fun toggleTaskCompleted(taskId: Long, completed: Boolean) {
        bucketHold.holdForToggle(taskId, completed)
        viewModelScope.launch {
            runCatching { repository.toggleTaskCompleted(taskId, completed) }
                .onFailure { actionErrorFlow.value = repository.currentStrings().errUpdateTask }
        }
    }

    fun snoozeTaskThreeDays(taskId: Long) {
        viewModelScope.launch {
            runCatching { repository.snoozeTaskThreeDays(taskId) }
                .onFailure { actionErrorFlow.value = repository.currentStrings().errSnoozeTask }
        }
    }

    fun deleteTask(taskId: Long) {
        viewModelScope.launch {
            runCatching { repository.deleteNote(taskId) }
                .onFailure { actionErrorFlow.value = repository.currentStrings().errDeleteTask }
        }
    }

    fun clearCompletedTasks() {
        viewModelScope.launch {
            runCatching { repository.clearCompletedTasks() }
                .onFailure { actionErrorFlow.value = repository.currentStrings().errDeleteTask }
        }
    }

    fun toggleSubTaskCompleted(subTaskId: Long, completed: Boolean) {
        viewModelScope.launch {
            runCatching { repository.toggleSubTaskCompleted(subTaskId, completed) }
                .onFailure { actionErrorFlow.value = repository.currentStrings().errToggleSubTask }
        }
    }

    fun addSubTask(noteId: Long, title: String, sortOrder: Int) {
        if (title.isBlank()) return
        viewModelScope.launch {
            runCatching { repository.addSubTask(noteId, title, sortOrder) }
                .onFailure { actionErrorFlow.value = repository.currentStrings().errAddSubTask }
        }
    }

    fun deleteSubTask(subTaskId: Long) {
        viewModelScope.launch {
            runCatching { repository.deleteSubTask(subTaskId) }
                .onFailure { actionErrorFlow.value = repository.currentStrings().errDeleteSubTask }
        }
    }

    fun addCategory(name: String, colorHex: Long) {
        if (name.isBlank()) return
        viewModelScope.launch {
            runCatching { repository.addCategory(name, colorHex) }
                .onSuccess { insertedId ->
                    if (insertedId <= 0L) {
                        actionErrorFlow.value = repository.currentStrings().categoryDuplicateErr
                    }
                }
                .onFailure { actionErrorFlow.value = repository.currentStrings().errAddCategory }
        }
    }

    fun clearError() {
        actionErrorFlow.value = null
    }

    companion object {
        fun factory(repository: StashRepository): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return TasksViewModel(repository) as T
                }
            }
    }
}
