package com.stash.app.data.repository

import android.net.Uri
import com.stash.app.data.local.CategoryEntity
import com.stash.app.data.local.ItemType
import com.stash.app.data.local.NoteEntity
import com.stash.app.data.local.NoteMediaEntity
import com.stash.app.data.local.NoteWithDetails
import com.stash.app.data.local.SubTaskEntity
import com.stash.app.data.local.dao.BentoStats
import com.stash.app.data.local.dao.CategoryDao
import com.stash.app.data.local.dao.CompletedTaskStamp
import com.stash.app.data.local.dao.NoteDao
import com.stash.app.data.media.MediaStorageHelper
import com.stash.app.data.prefs.AppLanguage
import com.stash.app.data.prefs.AppThemeMode
import com.stash.app.data.prefs.ProfilePreferences
import com.stash.app.data.prefs.UserProfile
import com.stash.app.ui.theme.StashStrings
import com.stash.app.ui.theme.stringsFor
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch
import java.io.File
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

data class MediaDraft(
    val type: ItemType,
    val uri: Uri? = null,
    val internalPath: String? = null,
    val label: String = ""
)

data class SubTaskDraft(
    val id: Long? = null,
    val title: String,
    val isCompleted: Boolean = false
)

class StashRepository(
    private val noteDao: NoteDao,
    private val categoryDao: CategoryDao,
    private val mediaHelper: MediaStorageHelper,
    private val profilePrefs: ProfilePreferences,
    private val onTasksChanged: suspend () -> Unit = {},
    private val onTaskSettled: (Long) -> Unit = {},
    private val onNotificationSettingsChanged: (Boolean, Int) -> Unit = { _, _ -> }
) {
    @Volatile
    var latestLanguage: AppLanguage = AppLanguage.EN
        private set

    val profileFlow: Flow<UserProfile> = profilePrefs.profileFlow.onEach { profile ->
        latestLanguage = profile.language
    }

    fun currentStrings(): StashStrings = stringsFor(latestLanguage)

    fun observeCategories(): Flow<List<CategoryEntity>> = categoryDao.observeAll()

    fun observeNotesFeed(): Flow<List<NoteWithDetails>> = noteDao.observeNotesFeed()

    fun observeMediaNotes(): Flow<List<NoteWithDetails>> = noteDao.observeMediaNotes()

    fun observeAudioNotes(): Flow<List<NoteWithDetails>> = noteDao.observeAudioNotes()

    fun searchNotes(query: String): Flow<List<NoteWithDetails>> = noteDao.searchNotes(query)

    fun searchAll(query: String): Flow<List<NoteWithDetails>> = noteDao.searchAll(query)

    fun observeTasks(): Flow<List<NoteWithDetails>> = noteDao.observeTasks()

    fun observeBentoStats(nowMs: Long = System.currentTimeMillis()): Flow<BentoStats> =
        noteDao.observeBentoStats(nowMs - OVERDUE_AGE_MS)

    fun observeCompletedTimestamps(sinceMs: Long): Flow<List<Long>> =
        noteDao.observeCompletedTaskTimestamps(sinceMs)

    fun observeCompletedRecords(sinceMs: Long): Flow<List<CompletedTaskStamp>> =
        noteDao.observeCompletedTaskRecords(sinceMs)

    fun observeItemsForDay(
        date: LocalDate,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): Flow<List<NoteWithDetails>> {
        val startMs = date.atStartOfDay(zoneId).toInstant().toEpochMilli()
        val endMs = date.plusDays(1).atStartOfDay(zoneId).toInstant().toEpochMilli()
        return noteDao.observeItemsInRange(startMs, endMs)
    }

    suspend fun getCompletedTimestampsSince(sinceMs: Long): List<Long> =
        noteDao.getCompletedTaskTimestampsOnce(sinceMs)

    suspend fun getUnnotifiedOverdueTasks(nowMs: Long = System.currentTimeMillis()): List<NoteEntity> =
        noteDao.getUnnotifiedOverdueTasks(nowMs - OVERDUE_AGE_MS, nowMs)

    suspend fun getUnnotifiedDeadlineTasks(
        nowMs: Long = System.currentTimeMillis(),
        reminderCutoffMs: Long
    ): List<NoteEntity> = noteDao.getUnnotifiedDeadlineTasks(nowMs, reminderCutoffMs)

    suspend fun saveNote(
        type: ItemType,
        title: String = "",
        content: String = "",
        mediaUri: Uri? = null,
        internalAudioPath: String? = null,
        mediaDrafts: List<MediaDraft> = emptyList(),
        categoryId: Long? = null,
        subTaskTitles: List<String> = emptyList(),
        dueAt: Long? = null
    ): Long {
        val rawDrafts = if (mediaDrafts.isNotEmpty()) {
            mediaDrafts.take(MAX_MEDIA_ATTACHMENTS)
        } else {
            buildList {
                if (mediaUri != null && type != ItemType.AUDIO) {
                    val visualType = if (type == ItemType.VIDEO) ItemType.VIDEO else ItemType.IMAGE
                    add(MediaDraft(type = visualType, uri = mediaUri))
                }
                if (internalAudioPath != null) {
                    add(MediaDraft(type = ItemType.AUDIO, internalPath = internalAudioPath))
                } else if (mediaUri != null && type == ItemType.AUDIO) {
                    add(MediaDraft(type = ItemType.AUDIO, uri = mediaUri))
                }
            }
        }

        val resolvedPaths = rawDrafts.mapNotNull { draft ->
            val path = when {
                !draft.internalPath.isNullOrBlank() -> draft.internalPath
                draft.uri != null && draft.type == ItemType.AUDIO -> {
                    mediaHelper.copyUriToInternalStorage(draft.uri, prefix = "voice", fallbackExt = "m4a")
                }
                draft.uri != null -> mediaHelper.copyUriToInternalStorage(draft.uri)
                else -> null
            }
            path?.let { draft.type to it }
        }

        if (rawDrafts.isNotEmpty() && resolvedPaths.isEmpty() && title.isBlank() && content.isBlank()) {
            throw IllegalStateException("Media file could not be copied to internal storage.")
        }

        val firstVisualPath = resolvedPaths.firstOrNull { it.first == ItemType.IMAGE || it.first == ItemType.VIDEO }?.second
        val firstAudioPath = resolvedPaths.firstOrNull { it.first == ItemType.AUDIO }?.second

        val noteId = noteDao.insertNote(
            NoteEntity(
                type = type,
                title = title.trim(),
                content = content.trim(),
                mediaPath = firstVisualPath,
                audioPath = firstAudioPath,
                categoryId = categoryId,
                dueAt = if (type == ItemType.TASK) dueAt else null
            )
        )
        if (resolvedPaths.isNotEmpty()) {
            noteDao.insertNoteMedia(
                resolvedPaths.mapIndexed { index, (mediaType, path) ->
                    NoteMediaEntity(
                        noteId = noteId,
                        type = mediaType,
                        filePath = path,
                        sortOrder = index
                    )
                }
            )
        }
        val cleanSubTasks = subTaskTitles
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .mapIndexed { index, subTitle ->
                SubTaskEntity(noteId = noteId, title = subTitle, sortOrder = index)
            }
        if (cleanSubTasks.isNotEmpty()) {
            noteDao.insertSubTasks(cleanSubTasks)
        }
        if (type == ItemType.TASK) onTasksChanged()
        return noteId
    }

    suspend fun updateNote(
        existingItem: NoteWithDetails,
        type: ItemType,
        title: String,
        content: String,
        mediaDrafts: List<MediaDraft> = emptyList(),
        categoryId: Long? = null,
        subTaskDrafts: List<SubTaskDraft> = emptyList(),
        dueAt: Long? = null
    ) {
        val existingNote = existingItem.note
        val rawDrafts = mediaDrafts.take(MAX_MEDIA_ATTACHMENTS)
        val resolvedPaths = rawDrafts.mapNotNull { draft ->
            val path = when {
                !draft.internalPath.isNullOrBlank() -> draft.internalPath
                draft.uri != null && draft.type == ItemType.AUDIO -> {
                    mediaHelper.copyUriToInternalStorage(draft.uri, prefix = "voice", fallbackExt = "m4a")
                }
                draft.uri != null -> mediaHelper.copyUriToInternalStorage(draft.uri)
                else -> null
            }
            path?.let { draft.type to it }
        }

        if (rawDrafts.isNotEmpty() && resolvedPaths.isEmpty() && title.isBlank() && content.isBlank()) {
            throw IllegalStateException("Media file could not be copied to internal storage.")
        }

        val keptPathSet = resolvedPaths.mapTo(mutableSetOf()) { it.second }
        val oldPaths = existingItem.orderedMediaItems().map { it.filePath }.distinct()
        oldPaths.filter { it !in keptPathSet }.forEach { removedPath ->
            mediaHelper.deleteFileIfInternal(removedPath)
        }

        val firstVisualPath = resolvedPaths.firstOrNull {
            it.first == ItemType.IMAGE || it.first == ItemType.VIDEO
        }?.second
        val firstAudioPath = resolvedPaths.firstOrNull { it.first == ItemType.AUDIO }?.second
        val normalizedDueAt = if (type == ItemType.TASK) dueAt else null
        val deadlineChanged = normalizedDueAt != existingNote.dueAt

        noteDao.updateNote(
            existingNote.copy(
                type = type,
                title = title.trim(),
                content = content.trim(),
                mediaPath = firstVisualPath,
                audioPath = firstAudioPath,
                categoryId = if (type == ItemType.TASK) categoryId else null,
                dueAt = normalizedDueAt,
                deadlineNotified = if (deadlineChanged) false else existingNote.deadlineNotified
            )
        )

        noteDao.deleteMediaForNote(existingNote.id)
        if (resolvedPaths.isNotEmpty()) {
            noteDao.insertNoteMedia(
                resolvedPaths.mapIndexed { index, (mediaType, path) ->
                    NoteMediaEntity(
                        noteId = existingNote.id,
                        type = mediaType,
                        filePath = path,
                        sortOrder = index
                    )
                }
            )
        }

        if (type == ItemType.TASK) {
            noteDao.deleteSubTasksForNote(existingNote.id)
            val cleanSubTasks = subTaskDrafts
                .mapNotNull { draft ->
                    val trimmed = draft.title.trim()
                    if (trimmed.isEmpty()) null else draft.copy(title = trimmed)
                }
                .mapIndexed { index, draft ->
                    SubTaskEntity(
                        id = draft.id ?: 0L,
                        noteId = existingNote.id,
                        title = draft.title,
                        isCompleted = draft.isCompleted,
                        sortOrder = index
                    )
                }
            if (cleanSubTasks.isNotEmpty()) {
                noteDao.insertSubTasks(cleanSubTasks)
            }
            onTasksChanged()
        }
    }

    suspend fun toggleTaskCompleted(taskId: Long, completed: Boolean) {
        val completedAt = if (completed) System.currentTimeMillis() else null
        noteDao.setTaskCompleted(taskId, completed, completedAt)
        if (completed) onTaskSettled(taskId)
        onTasksChanged()
    }

    suspend fun snoozeTaskThreeDays(taskId: Long, nowMs: Long = System.currentTimeMillis()) {
        noteDao.snoozeTask(taskId, nowMs + SNOOZE_DURATION_MS)
        onTaskSettled(taskId)
        onTasksChanged()
    }

    suspend fun markOverdueNotified(taskId: Long) {
        noteDao.markOverdueNotified(taskId)
    }

    suspend fun markDeadlineNotified(taskId: Long) {
        noteDao.markDeadlineNotified(taskId)
    }

    suspend fun deleteNote(noteId: Long) {
        val existing = noteDao.getNoteById(noteId)
        val extraMediaPaths = noteDao.getMediaPathsForNote(noteId)
        noteDao.deleteNoteById(noteId)
        mediaHelper.deleteFileIfInternal(existing?.mediaPath)
        mediaHelper.deleteFileIfInternal(existing?.audioPath)
        extraMediaPaths.forEach { mediaHelper.deleteFileIfInternal(it) }
        if (existing?.type == ItemType.TASK) {
            onTaskSettled(noteId)
            onTasksChanged()
        }
    }

    suspend fun clearCompletedTasks() {
        val completed = noteDao.observeTasks().firstOrNull().orEmpty()
            .filter { it.note.isCompleted }
        completed.forEach { deleteNote(it.note.id) }
    }

    suspend fun addSubTask(noteId: Long, title: String, sortOrder: Int = 0): Long {
        val trimmed = title.trim()
        if (trimmed.isEmpty()) return -1L
        return noteDao.insertSubTask(SubTaskEntity(noteId = noteId, title = trimmed, sortOrder = sortOrder))
    }

    suspend fun toggleSubTaskCompleted(subTaskId: Long, completed: Boolean) {
        noteDao.setSubTaskCompleted(subTaskId, completed)
    }

    suspend fun deleteSubTask(subTaskId: Long) {
        noteDao.deleteSubTaskById(subTaskId)
    }

    suspend fun addCategory(name: String, colorHex: Long): Long {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return -1L
        return categoryDao.insert(CategoryEntity(name = trimmed, colorHex = colorHex, isDefault = false))
    }

    suspend fun updateCategory(category: CategoryEntity) {
        categoryDao.update(category)
        onTasksChanged()
    }

    suspend fun deleteCategory(category: CategoryEntity) {
        categoryDao.delete(category)
        onTasksChanged()
    }

    fun createAudioOutputFile(): File = mediaHelper.createAudioFile()

    fun createCameraOutputFile(isVideo: Boolean): File = mediaHelper.createCameraFile(isVideo)

    suspend fun updateProfileName(name: String) = profilePrefs.updateName(name)

    suspend fun updateProfileAvatarFromUri(uri: Uri): String? {
        val previousPath = profilePrefs.profileFlow.firstOrNull()?.avatarPath
        val path = mediaHelper.copyUriToInternalStorage(uri, prefix = "avatar", fallbackExt = "jpg")
        if (path != null) {
            profilePrefs.updateAvatarPath(path)
            if (previousPath != path) {
                mediaHelper.deleteFileIfInternal(previousPath)
            }
        }
        return path
    }

    suspend fun updateNotificationSettings(enabled: Boolean, hour: Int) {
        profilePrefs.updateNotificationSettings(enabled, hour)
        onNotificationSettingsChanged(enabled, hour)
    }

    suspend fun updateThemeMode(mode: AppThemeMode) {
        profilePrefs.updateThemeMode(mode)
        onTasksChanged()
    }

    suspend fun updateLanguage(language: AppLanguage) {
        latestLanguage = language
        profilePrefs.updateLanguage(language)
        onTasksChanged()
    }

    suspend fun refreshCachedLanguage() {
        latestLanguage = profilePrefs.profileFlow.firstOrNull()?.language ?: AppLanguage.EN
    }

    companion object {
        const val MAX_MEDIA_ATTACHMENTS: Int = 5
        const val OVERDUE_AGE_MS: Long = 7L * 24L * 60L * 60L * 1000L
        const val SNOOZE_DURATION_MS: Long = 3L * 24L * 60L * 60L * 1000L
        const val RECENT_COMPLETED_WINDOW_MS: Long = 24L * 60L * 60L * 1000L

        fun endOfLocalDayMillis(
            date: LocalDate,
            zoneId: ZoneId = ZoneId.systemDefault()
        ): Long = date.plusDays(1).atStartOfDay(zoneId).toInstant().toEpochMilli() - 1L

        fun partitionTasksWithHold(
            tasks: List<NoteWithDetails>,
            heldBuckets: Map<Long, Boolean>,
            nowMs: Long? = null
        ): Pair<List<NoteWithDetails>, List<NoteWithDetails>> {
            val pending = tasks.filter { !(heldBuckets[it.note.id] ?: it.note.isCompleted) }
            val completed = tasks.filter { item ->
                val hold = heldBuckets[item.note.id]
                when {
                    hold != null -> hold
                    nowMs == null -> item.note.isCompleted
                    else -> {
                        val doneAt = item.note.completedAt
                        item.note.isCompleted &&
                            doneAt != null &&
                            (nowMs - doneAt) < RECENT_COMPLETED_WINDOW_MS
                    }
                }
            }.sortedByDescending { it.note.completedAt ?: it.note.createdAt }
            return pending to completed
        }

        fun filterRecentCompletedTasks(
            tasks: List<NoteWithDetails>,
            nowMs: Long
        ): List<NoteWithDetails> = partitionTasksWithHold(tasks, emptyMap(), nowMs).second

        fun bucketCompletionsByDay(
            timestamps: List<Long>,
            zoneId: ZoneId = ZoneId.systemDefault()
        ): Map<LocalDate, Int> {
            return timestamps.groupingBy { ts ->
                Instant.ofEpochMilli(ts).atZone(zoneId).toLocalDate()
            }.eachCount()
        }

        fun overdueCompletionDays(
            records: List<CompletedTaskStamp>,
            zoneId: ZoneId = ZoneId.systemDefault()
        ): Set<LocalDate> {
            return records.mapNotNull { record ->
                if (record.completedAt - record.createdAt >= OVERDUE_AGE_MS) {
                    Instant.ofEpochMilli(record.completedAt).atZone(zoneId).toLocalDate()
                } else {
                    null
                }
            }.toSet()
        }

        // Counts consecutive days with >= 1 completed task ending today, or yesterday if today has 0 yet.
        fun calculateStreakDays(
            dailyCounts: Map<LocalDate, Int>,
            today: LocalDate = LocalDate.now()
        ): Int {
            var cursor = when {
                (dailyCounts[today] ?: 0) > 0 -> today
                (dailyCounts[today.minusDays(1)] ?: 0) > 0 -> today.minusDays(1)
                else -> return 0
            }
            var streak = 0
            while ((dailyCounts[cursor] ?: 0) > 0) {
                streak++
                cursor = cursor.minusDays(1)
            }
            return streak
        }
    }
}

/**
 * Anchors a toggled task in its pre-toggle bucket briefly so the checkbox
 * and strikethrough transitions complete before the row transfers lists.
 */
class TaskToggleHold(
    private val scope: CoroutineScope,
    private val holdDurationMs: Long = 260L
) {
    private val _heldBuckets = MutableStateFlow<Map<Long, Boolean>>(emptyMap())
    val heldBuckets: StateFlow<Map<Long, Boolean>> = _heldBuckets.asStateFlow()
    private val jobs = mutableMapOf<Long, Job>()

    fun holdForToggle(taskId: Long, targetCompleted: Boolean) {
        val currentBucketCompleted = _heldBuckets.value[taskId] ?: !targetCompleted
        jobs.remove(taskId)?.cancel()
        _heldBuckets.value = _heldBuckets.value + (taskId to currentBucketCompleted)
        jobs[taskId] = scope.launch {
            delay(holdDurationMs)
            jobs.remove(taskId)
            _heldBuckets.value = _heldBuckets.value - taskId
        }
    }
}
