package com.stash.app.ui.home

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.stash.app.data.local.CategoryEntity
import com.stash.app.data.local.ItemType
import com.stash.app.data.local.NoteWithDetails
import com.stash.app.data.local.dao.BentoStats
import com.stash.app.data.repository.StashRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.File
import java.time.LocalDate
import java.time.ZoneId

data class HomeUiState(
    val userName: String = "User",
    val avatarPath: String? = null,
    val bento: BentoStats = BentoStats(),
    val dailyCounts: Map<LocalDate, Int> = emptyMap(),
    val streakDays: Int = 0,
    val priorityTasks: List<NoteWithDetails> = emptyList(),
    val overdueTasks: List<NoteWithDetails> = emptyList(),
    val categories: List<CategoryEntity> = emptyList(),
    val nowMs: Long = System.currentTimeMillis(),
    val selectedDate: LocalDate? = null,
    val selectedDayItems: List<NoteWithDetails> = emptyList(),
    val searchQuery: String = "",
    val searchResults: List<NoteWithDetails> = emptyList(),
    val isLoading: Boolean = true,
    val errorMessage: String? = null
)

@OptIn(ExperimentalCoroutinesApi::class)
class HomeViewModel(
    private val repository: StashRepository
) : ViewModel() {

    private val nowMsFlow = MutableStateFlow(System.currentTimeMillis())
    private val selectedDateFlow = MutableStateFlow<LocalDate?>(null)
    private val searchQueryFlow = MutableStateFlow("")
    private val actionErrorFlow = MutableStateFlow<String?>(null)

    private val dashboardFlow = nowMsFlow.flatMapLatest { nowMs ->
        val since14dMs = LocalDate.now()
            .minusDays(13)
            .atStartOfDay(ZoneId.systemDefault())
            .toInstant()
            .toEpochMilli()

        combine(
            repository.profileFlow,
            repository.observeBentoStats(nowMs),
            repository.observeCompletedTimestamps(since14dMs),
            repository.observeTasks(),
            repository.observeCategories()
        ) { profile, bento, timestamps, allTasks, categories ->
            val dailyCounts = StashRepository.bucketCompletionsByDay(timestamps)
            val streakDays = StashRepository.calculateStreakDays(dailyCounts)
            val pending = allTasks.filter { !it.note.isCompleted }
            val overdue = pending.filter { (nowMs - it.note.createdAt) >= StashRepository.OVERDUE_AGE_MS }
            HomeUiState(
                userName = profile.name,
                avatarPath = profile.avatarPath,
                bento = bento,
                dailyCounts = dailyCounts,
                streakDays = streakDays,
                priorityTasks = pending.take(3),
                overdueTasks = overdue,
                categories = categories,
                nowMs = nowMs,
                isLoading = false
            )
        }
    }

    private val selectedDayItemsFlow = selectedDateFlow.flatMapLatest { date ->
        if (date == null) flowOf(emptyList()) else repository.observeItemsForDay(date)
    }

    private val searchResultsFlow = searchQueryFlow.flatMapLatest { query ->
        val trimmed = query.trim()
        if (trimmed.isEmpty()) flowOf(emptyList()) else repository.searchAll(trimmed)
    }

    val uiState: StateFlow<HomeUiState> = combine(
        dashboardFlow,
        selectedDateFlow,
        selectedDayItemsFlow,
        searchQueryFlow,
        searchResultsFlow,
        actionErrorFlow
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        val dashboard = values[0] as HomeUiState
        val selectedDate = values[1] as LocalDate?
        @Suppress("UNCHECKED_CAST")
        val selectedDayItems = values[2] as List<NoteWithDetails>
        val query = values[3] as String
        @Suppress("UNCHECKED_CAST")
        val searchResults = values[4] as List<NoteWithDetails>
        val actionError = values[5] as String?
        dashboard.copy(
            selectedDate = selectedDate,
            selectedDayItems = selectedDayItems,
            searchQuery = query,
            searchResults = searchResults,
            errorMessage = actionError ?: dashboard.errorMessage
        )
    }.catch { throwable ->
        emit(
            HomeUiState(
                isLoading = false,
                errorMessage = throwable.message ?: "Gagal memuat dashboard."
            )
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = HomeUiState()
    )

    fun refreshTimeWindow() {
        nowMsFlow.value = System.currentTimeMillis()
    }

    fun selectHeatmapDate(date: LocalDate?) {
        selectedDateFlow.value = date
    }

    fun updateSearchQuery(query: String) {
        searchQueryFlow.value = query
    }

    fun clearError() {
        actionErrorFlow.value = null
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

    fun createAudioOutputFile(): File = repository.createAudioOutputFile()

    fun saveQuickCapture(
        type: ItemType,
        title: String,
        content: String,
        mediaUri: Uri?,
        internalAudioPath: String?,
        categoryId: Long?,
        subTaskTitles: List<String>,
        onResult: (Boolean) -> Unit
    ) {
        viewModelScope.launch {
            runCatching {
                repository.saveNote(
                    type = type,
                    title = title,
                    content = content,
                    mediaUri = mediaUri,
                    internalAudioPath = internalAudioPath,
                    categoryId = categoryId,
                    subTaskTitles = subTaskTitles
                )
            }.onSuccess {
                refreshTimeWindow()
                onResult(true)
            }.onFailure {
                actionErrorFlow.value = "Gagal menyimpan data ke penyimpanan lokal."
                onResult(false)
            }
        }
    }

    companion object {
        fun factory(repository: StashRepository): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return HomeViewModel(repository) as T
                }
            }
    }
}
