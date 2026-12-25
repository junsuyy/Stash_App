package com.stash.app.ui.notes

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.stash.app.data.local.NoteWithDetails
import com.stash.app.data.repository.StashRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class NoteFilter(val label: String) {
    ALL("All"),
    MEDIA("Media"),
    AUDIO("Audio")
}

data class NotesUiState(
    val notes: List<NoteWithDetails> = emptyList(),
    val filter: NoteFilter = NoteFilter.ALL,
    val searchQuery: String = "",
    val isLoading: Boolean = true,
    val errorMessage: String? = null
)

@OptIn(ExperimentalCoroutinesApi::class)
class NotesViewModel(
    private val repository: StashRepository
) : ViewModel() {

    private val filterFlow = MutableStateFlow(NoteFilter.ALL)
    private val searchQueryFlow = MutableStateFlow("")
    private val actionErrorFlow = MutableStateFlow<String?>(null)

    private val notesFeedFlow = combine(filterFlow, searchQueryFlow) { filter, query ->
        filter to query.trim()
    }.flatMapLatest { (filter, trimmedQuery) ->
        when {
            filter == NoteFilter.ALL && trimmedQuery.isNotEmpty() -> repository.searchNotes(trimmedQuery)
            filter == NoteFilter.ALL -> repository.observeNotesFeed()
            filter == NoteFilter.MEDIA -> repository.observeMediaNotes().map { list ->
                filterLocally(list, trimmedQuery)
            }
            else -> repository.observeAudioNotes().map { list ->
                filterLocally(list, trimmedQuery)
            }
        }
    }

    val uiState: StateFlow<NotesUiState> = combine(
        notesFeedFlow,
        filterFlow,
        searchQueryFlow,
        actionErrorFlow
    ) { notes, filter, query, actionError ->
        NotesUiState(
            notes = notes,
            filter = filter,
            searchQuery = query,
            isLoading = false,
            errorMessage = actionError
        )
    }.catch { throwable ->
        emit(
            NotesUiState(
                isLoading = false,
                errorMessage = throwable.message ?: "Gagal memuat daftar catatan."
            )
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = NotesUiState()
    )

    fun setFilter(filter: NoteFilter) {
        filterFlow.value = filter
    }

    fun updateSearchQuery(query: String) {
        searchQueryFlow.value = query
    }

    fun deleteNote(noteId: Long) {
        viewModelScope.launch {
            runCatching { repository.deleteNote(noteId) }
                .onFailure { actionErrorFlow.value = "Gagal menghapus catatan." }
        }
    }

    fun clearError() {
        actionErrorFlow.value = null
    }

    private fun filterLocally(list: List<NoteWithDetails>, query: String): List<NoteWithDetails> {
        if (query.isEmpty()) return list
        return list.filter { item ->
            item.note.title.contains(query, ignoreCase = true) ||
                item.note.content.contains(query, ignoreCase = true)
        }
    }

    companion object {
        fun factory(repository: StashRepository): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return NotesViewModel(repository) as T
                }
            }
    }
}
