package com.stash.app.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.stash.app.data.local.CategoryEntity
import com.stash.app.data.local.NoteWithDetails
import com.stash.app.data.local.dao.BentoStats
import com.stash.app.data.repository.StashRepository
import com.stash.app.data.repository.TaskToggleHold
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.ZoneId

data class HomeUiState(
    val userName: String = "User",
    val avatarPath: String? = null,
    val bento: BentoStats = BentoStats(),
    val dailyCounts: Map<LocalDate, Int> = emptyMap(),
    val streakDays: Int = 0,
    val priorityTasks: List<NoteWithDetails> = emptyList(),
    val recentCompletedTasks: List<NoteWithDetails> = emptyList(),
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
    private val bucketHold = TaskToggleHold(viewModelScope)
    private var expiryJob: Job? = null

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
            repository.observeCategories(),
            bucketHold.heldBuckets
        ) { values ->
            val profile = values[0] as com.stash.app.data.prefs.UserProfile
            val bento = values[1] as BentoStats
            @Suppress("UNCHECKED_CAST")
            val timestamps = values[2] as List<Long>
            @Suppress("UNCHECKED_CAST")
            val allTasks = values[3] as List<NoteWithDetails>
            @Suppress("UNCHECKED_CAST")
            val categories = values[4] as List<CategoryEntity>
            @Suppress("UNCHECKED_CAST")
            val heldBuckets = values[5] as Map<Long, Boolean>

            val dailyCounts = StashRepository.bucketCompletionsByDay(timestamps)
            val streakDays = StashRepository.calculateStreakDays(dailyCounts)
            val (pending, recentCompletedAll) = StashRepository.partitionTasksWithHold(
                tasks = allTasks,
                heldBuckets = heldBuckets,
                nowMs = nowMs
            )
            scheduleNextExpiry(recentCompletedAll)
            val overdue = allTasks.filter {
                !it.note.isCompleted && (nowMs - it.note.createdAt) >= StashRepository.OVERDUE_AGE_MS
            }
            HomeUiState(
                userName = profile.name,
                avatarPath = profile.avatarPath,
                bento = bento,
                dailyCounts = dailyCounts,
                streakDays = streakDays,
                priorityTasks = pending.take(3),
                recentCompletedTasks = recentCompletedAll.take(5),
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
                errorMessage = throwable.message ?: repository.currentStrings().errLoadDashboard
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
        bucketHold.holdForToggle(taskId, completed)
        viewModelScope.launch {
            runCatching { repository.toggleTaskCompleted(taskId, completed) }
                .onFailure { actionErrorFlow.value = repository.currentStrings().errUpdateTask }
        }
    }

    private fun scheduleNextExpiry(recentCompleted: List<NoteWithDetails>) {
        expiryJob?.cancel()
        val earliestCompletedAt = recentCompleted.mapNotNull { it.note.completedAt }.minOrNull() ?: return
        val delayMs = (earliestCompletedAt + StashRepository.RECENT_COMPLETED_WINDOW_MS - System.currentTimeMillis())
            .coerceAtLeast(1_000L)
        expiryJob = viewModelScope.launch {
            delay(delayMs)
            refreshTimeWindow()
        }
    }

    fun snoozeTaskThreeDays(taskId: Long) {
        viewModelScope.launch {
            runCatching { repository.snoozeTaskThreeDays(taskId) }
                .onFailure { actionErrorFlow.value = repository.currentStrings().errSnoozeTask }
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
