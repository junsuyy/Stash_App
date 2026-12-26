package com.stash.app.data.local

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Relation

@Entity(
    tableName = "notes",
    foreignKeys = [
        ForeignKey(
            entity = CategoryEntity::class,
            parentColumns = ["id"],
            childColumns = ["categoryId"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [
        Index(value = ["categoryId"]),
        Index(value = ["type", "isCompleted", "createdAt"]),
        Index(value = ["completedAt"])
    ]
)
data class NoteEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val type: ItemType,
    val title: String = "",
    val content: String = "",
    // Always internal app paths under filesDir/stash_media; never content:// URIs.
    val mediaPath: String? = null,
    val audioPath: String? = null,
    val categoryId: Long? = null,
    val isCompleted: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val completedAt: Long? = null,
    val snoozedUntil: Long? = null,
    val overdueNotified: Boolean = false,
    val dueAt: Long? = null,
    val deadlineNotified: Boolean = false
)

@Entity(
    tableName = "note_media",
    foreignKeys = [
        ForeignKey(
            entity = NoteEntity::class,
            parentColumns = ["id"],
            childColumns = ["noteId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["noteId"])]
)
data class NoteMediaEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val noteId: Long,
    val type: ItemType,
    val filePath: String,
    val sortOrder: Int = 0
)

data class NoteWithDetails(
    @Embedded
    val note: NoteEntity,
    @Relation(
        parentColumn = "categoryId",
        entityColumn = "id"
    )
    val category: CategoryEntity?,
    @Relation(
        parentColumn = "id",
        entityColumn = "noteId"
    )
    val subTasks: List<SubTaskEntity>,
    @Relation(
        parentColumn = "id",
        entityColumn = "noteId"
    )
    val mediaItems: List<NoteMediaEntity> = emptyList()
) {
    fun orderedMediaItems(): List<NoteMediaEntity> {
        if (mediaItems.isNotEmpty()) return mediaItems.sortedBy { it.sortOrder }
        return buildList {
            note.mediaPath?.let { path ->
                val visualType = if (note.type == ItemType.VIDEO) ItemType.VIDEO else ItemType.IMAGE
                add(NoteMediaEntity(noteId = note.id, type = visualType, filePath = path, sortOrder = 0))
            }
            note.audioPath?.let { path ->
                add(NoteMediaEntity(noteId = note.id, type = ItemType.AUDIO, filePath = path, sortOrder = 1))
            }
        }
    }
}
