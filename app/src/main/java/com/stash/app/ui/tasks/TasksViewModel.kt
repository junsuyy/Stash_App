package com.stash.app.ui.tasks

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.stash.app.data.local.CategoryEntity
import com.stash.app.data.local.NoteWithDetails
import com.stash.app.data.repository.StashRepository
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

    val uiState: StateFlow<TasksUiState> = combine(
        repository.observeTasks(),
        repository.observeCategories(),
        selectedCategoryIdFlow,
        nowMsFlow,
        actionErrorFlow
    ) { allTasks, categories, selectedCategoryId, nowMs, actionError ->
        val effectiveCategoryId = selectedCategoryId?.takeIf { id ->
            categories.any { it.id == id }
        }
        val filtered = if (effectiveCategoryId == null) {
            allTasks
        } else {
            allTasks.filter { it.note.categoryId == effectiveCategoryId }
        }
        val pending = filtered.filter { !it.note.isCompleted }
        val completed = filtered.filter { it.note.isCompleted }
            .sortedByDescending { it.note.completedAt ?: it.note.createdAt }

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
                errorMessage = throwable.message ?: "Gagal memuat daftar task."
            )
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = TasksUiState()
    )

    fun refreshTimeWindow() {
        nowMsFlow.value = System.currentTimeMillis()
    }

    fun selectCategory(categoryId: Long?) {
        selectedCategoryIdFlow.value = categoryId
    }

    fun toggleTaskCompleted(taskId: Long, completed: Boolean) {
        viewModelScope.launch {
            runCatching { repository.toggleTaskCompleted(taskId, completed) }
                .onFailure { actionErrorFlow.value = "Gagal memperbarui status task." }
        }
    }

    fun snoozeTaskThreeDays(taskId: Long) {
        viewModelScope.launch {
            runCatching { repository.snoozeTaskThreeDays(taskId) }
                .onFailure { actionErrorFlow.value = "Gagal menunda task." }
        }
    }

    fun deleteTask(taskId: Long) {
        viewModelScope.launch {
            runCatching { repository.deleteNote(taskId) }
                .onFailure { actionErrorFlow.value = "Gagal menghapus task." }
        }
    }

    fun toggleSubTaskCompleted(subTaskId: Long, completed: Boolean) {
        viewModelScope.launch {
            runCatching { repository.toggleSubTaskCompleted(subTaskId, completed) }
                .onFailure { actionErrorFlow.value = "Gagal memperbarui sub-task." }
        }
    }

    fun addSubTask(noteId: Long, title: String, sortOrder: Int) {
        if (title.isBlank()) return
        viewModelScope.launch {
            runCatching { repository.addSubTask(noteId, title, sortOrder) }
                .onFailure { actionErrorFlow.value = "Gagal menambahkan sub-task." }
        }
    }

    fun deleteSubTask(subTaskId: Long) {
        viewModelScope.launch {
            runCatching { repository.deleteSubTask(subTaskId) }
                .onFailure { actionErrorFlow.value = "Gagal menghapus sub-task." }
        }
    }

    fun addCategory(name: String, colorHex: Long) {
        if (name.isBlank()) return
        viewModelScope.launch {
            runCatching { repository.addCategory(name, colorHex) }
                .onSuccess { insertedId ->
                    if (insertedId <= 0L) {
                        actionErrorFlow.value = "Nama kategori sudah digunakan."
                    }
                }
                .onFailure { actionErrorFlow.value = "Gagal menambahkan kategori." }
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
