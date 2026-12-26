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
    val dueSoonTasks: List<NoteWithDetails> = emptyList(),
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

    private val todayFlow = MutableStateFlow(LocalDate.now())
    private val nowMsFlow = MutableStateFlow(System.currentTimeMillis())
    private val selectedDateFlow = MutableStateFlow<LocalDate?>(null)
    private val searchQueryFlow = MutableStateFlow("")
    private val actionErrorFlow = MutableStateFlow<String?>(null)
    private val bucketHold = TaskToggleHold(viewModelScope)
    private var expiryJob: Job? = null

    // Only rebuild Room queries when the calendar day changes, not on every tab resume.
    private val dayQueriesFlow = todayFlow.flatMapLatest { today ->
        val zone = ZoneId.systemDefault()
        val since14dMs = today.minusDays(13).atStartOfDay(zone).toInstant().toEpochMilli()
        val overdueCutoffAnchorMs = System.currentTimeMillis()
        combine(
            repository.profileFlow,
            repository.observeBentoStats(overdueCutoffAnchorMs),
            repository.observeCompletedTimestamps(since14dMs),
            repository.observeTasks(),
            repository.observeCategories()
        ) { profile, bento, timestamps, allTasks, categories ->
            DayBundle(profile, bento, timestamps, allTasks, categories)
        }
    }

    private val dashboardFlow = combine(
        dayQueriesFlow,
        nowMsFlow,
        bucketHold.heldBuckets
    ) { bundle, nowMs, heldBuckets ->
        val dailyCounts = StashRepository.bucketCompletionsByDay(bundle.timestamps)
        val streakDays = StashRepository.calculateStreakDays(dailyCounts)
        val (pending, recentCompletedAll) = StashRepository.partitionTasksWithHold(
            tasks = bundle.allTasks,
            heldBuckets = heldBuckets,
            nowMs = nowMs
        )
        scheduleNextExpiry(recentCompletedAll)
        val deadlineCutoffMs = StashRepository.endOfLocalDayMillis(LocalDate.now().plusDays(1))
        val dueSoon = bundle.allTasks
            .filter { item ->
                val due = item.note.dueAt
                !item.note.isCompleted && due != null && due <= deadlineCutoffMs
            }
            .sortedBy { it.note.dueAt }
        val overdue = bundle.allTasks.filter {
            !it.note.isCompleted && (nowMs - it.note.createdAt) >= StashRepository.OVERDUE_AGE_MS
        }
        HomeUiState(
            userName = bundle.profile.name,
            avatarPath = bundle.profile.avatarPath,
            bento = bundle.bento,
            dailyCounts = dailyCounts,
            streakDays = streakDays,
            priorityTasks = pending.take(3),
            recentCompletedTasks = recentCompletedAll.take(5),
            dueSoonTasks = dueSoon,
            overdueTasks = overdue,
            categories = bundle.categories,
            nowMs = nowMs,
            isLoading = false
        )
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
        val currentDay = LocalDate.now()
        if (todayFlow.value != currentDay) {
            todayFlow.value = currentDay
        }
        val now = System.currentTimeMillis()
        if (kotlin.math.abs(now - nowMsFlow.value) >= 60_000L) {
            nowMsFlow.value = now
        }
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

    private data class DayBundle(
        val profile: com.stash.app.data.prefs.UserProfile,
        val bento: BentoStats,
        val timestamps: List<Long>,
        val allTasks: List<NoteWithDetails>,
        val categories: List<CategoryEntity>
    )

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
