package com.stash.app.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.stash.app.data.local.NoteEntity
import com.stash.app.data.local.NoteMediaEntity
import com.stash.app.data.local.NoteWithDetails
import com.stash.app.data.local.SubTaskEntity
import kotlinx.coroutines.flow.Flow

data class BentoStats(
    val notesCount: Int = 0,
    val activeTasksCount: Int = 0,
    val overdueTasksCount: Int = 0,
    val completedTasksCount: Int = 0,
    val totalTasksCount: Int = 0
)

data class CompletedTaskStamp(
    val createdAt: Long,
    val completedAt: Long
)

@Dao
interface NoteDao {
    @Transaction
    @Query("SELECT * FROM notes WHERE type != 'TASK' ORDER BY createdAt DESC")
    fun observeNotesFeed(): Flow<List<NoteWithDetails>>

    @Transaction
    @Query(
        """
        SELECT * FROM notes
        WHERE type IN ('IMAGE', 'VIDEO')
           OR (type != 'TASK' AND (mediaPath IS NOT NULL OR EXISTS(
               SELECT 1 FROM note_media m WHERE m.noteId = notes.id AND m.type IN ('IMAGE', 'VIDEO')
           )))
        ORDER BY createdAt DESC
        """
    )
    fun observeMediaNotes(): Flow<List<NoteWithDetails>>

    @Transaction
    @Query(
        """
        SELECT * FROM notes
        WHERE type = 'AUDIO'
           OR (type != 'TASK' AND (audioPath IS NOT NULL OR EXISTS(
               SELECT 1 FROM note_media m WHERE m.noteId = notes.id AND m.type = 'AUDIO'
           )))
        ORDER BY createdAt DESC
        """
    )
    fun observeAudioNotes(): Flow<List<NoteWithDetails>>

    @Transaction
    @Query(
        """
        SELECT * FROM notes
        WHERE type != 'TASK'
          AND (title LIKE '%' || :query || '%' OR content LIKE '%' || :query || '%')
        ORDER BY createdAt DESC
        """
    )
    fun searchNotes(query: String): Flow<List<NoteWithDetails>>

    @Transaction
    @Query(
        """
        SELECT * FROM notes
        WHERE title LIKE '%' || :query || '%' OR content LIKE '%' || :query || '%'
        ORDER BY createdAt DESC
        """
    )
    fun searchAll(query: String): Flow<List<NoteWithDetails>>

    @Transaction
    @Query("SELECT * FROM notes WHERE type = 'TASK' ORDER BY isCompleted ASC, createdAt ASC")
    fun observeTasks(): Flow<List<NoteWithDetails>>

    @Query(
        """
        SELECT
            COALESCE(SUM(CASE WHEN type != 'TASK' THEN 1 ELSE 0 END), 0) AS notesCount,
            COALESCE(SUM(CASE WHEN type = 'TASK' AND isCompleted = 0 THEN 1 ELSE 0 END), 0) AS activeTasksCount,
            COALESCE(SUM(CASE WHEN type = 'TASK' AND isCompleted = 0 AND createdAt <= :overdueCutoffMs THEN 1 ELSE 0 END), 0) AS overdueTasksCount,
            COALESCE(SUM(CASE WHEN type = 'TASK' AND isCompleted = 1 THEN 1 ELSE 0 END), 0) AS completedTasksCount,
            COALESCE(SUM(CASE WHEN type = 'TASK' THEN 1 ELSE 0 END), 0) AS totalTasksCount
        FROM notes
        """
    )
    fun observeBentoStats(overdueCutoffMs: Long): Flow<BentoStats>

    @Query(
        """
        SELECT createdAt, completedAt FROM notes
        WHERE type = 'TASK'
          AND isCompleted = 1
          AND completedAt IS NOT NULL
          AND completedAt >= :sinceMs
        """
    )
    fun observeCompletedTaskRecords(sinceMs: Long): Flow<List<CompletedTaskStamp>>

    @Query(
        """
        SELECT completedAt FROM notes
        WHERE type = 'TASK'
          AND isCompleted = 1
          AND completedAt IS NOT NULL
          AND completedAt >= :sinceMs
        """
    )
    fun observeCompletedTaskTimestamps(sinceMs: Long): Flow<List<Long>>

    @Query(
        """
        SELECT completedAt FROM notes
        WHERE type = 'TASK'
          AND isCompleted = 1
          AND completedAt IS NOT NULL
          AND completedAt >= :sinceMs
        """
    )
    suspend fun getCompletedTaskTimestampsOnce(sinceMs: Long): List<Long>

    @Transaction
    @Query(
        """
        SELECT * FROM notes
        WHERE (completedAt >= :startMs AND completedAt < :endMs)
           OR (type != 'TASK' AND createdAt >= :startMs AND createdAt < :endMs)
        ORDER BY COALESCE(completedAt, createdAt) DESC
        """
    )
    fun observeItemsInRange(startMs: Long, endMs: Long): Flow<List<NoteWithDetails>>

    @Query(
        """
        SELECT * FROM notes
        WHERE type = 'TASK'
          AND isCompleted = 0
          AND overdueNotified = 0
          AND createdAt <= :overdueCutoffMs
          AND (snoozedUntil IS NULL OR snoozedUntil <= :nowMs)
        """
    )
    suspend fun getUnnotifiedOverdueTasks(overdueCutoffMs: Long, nowMs: Long): List<NoteEntity>

    @Query(
        """
        SELECT * FROM notes
        WHERE type = 'TASK'
          AND isCompleted = 0
          AND dueAt IS NOT NULL
          AND deadlineNotified = 0
          AND dueAt > :nowMs
          AND dueAt <= :reminderCutoffMs
        """
    )
    suspend fun getUnnotifiedDeadlineTasks(nowMs: Long, reminderCutoffMs: Long): List<NoteEntity>

    @Query("SELECT * FROM notes WHERE id = :id LIMIT 1")
    suspend fun getNoteById(id: Long): NoteEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertNote(note: NoteEntity): Long

    @Update
    suspend fun updateNote(note: NoteEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertNoteMedia(items: List<NoteMediaEntity>)

    @Query("DELETE FROM note_media WHERE noteId = :noteId")
    suspend fun deleteMediaForNote(noteId: Long)

    @Query("SELECT filePath FROM note_media WHERE noteId = :noteId")
    suspend fun getMediaPathsForNote(noteId: Long): List<String>

    @Query("DELETE FROM notes WHERE id = :id")
    suspend fun deleteNoteById(id: Long)

    @Query("UPDATE notes SET isCompleted = :completed, completedAt = :completedAt WHERE id = :taskId")
    suspend fun setTaskCompleted(taskId: Long, completed: Boolean, completedAt: Long?)

    @Query("UPDATE notes SET snoozedUntil = :snoozedUntil, overdueNotified = 0 WHERE id = :taskId")
    suspend fun snoozeTask(taskId: Long, snoozedUntil: Long)

    @Query("UPDATE notes SET overdueNotified = 1 WHERE id = :taskId")
    suspend fun markOverdueNotified(taskId: Long)

    @Query("UPDATE notes SET deadlineNotified = 1 WHERE id = :taskId")
    suspend fun markDeadlineNotified(taskId: Long)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSubTask(subTask: SubTaskEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSubTasks(subTasks: List<SubTaskEntity>)

    @Query("UPDATE sub_tasks SET isCompleted = :completed WHERE id = :subTaskId")
    suspend fun setSubTaskCompleted(subTaskId: Long, completed: Boolean)

    @Query("DELETE FROM sub_tasks WHERE id = :subTaskId")
    suspend fun deleteSubTaskById(subTaskId: Long)

    @Query("DELETE FROM sub_tasks WHERE noteId = :noteId")
    suspend fun deleteSubTasksForNote(noteId: Long)
}
