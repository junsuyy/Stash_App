package com.stash.app.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverter
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.stash.app.data.local.dao.CategoryDao
import com.stash.app.data.local.dao.NoteDao

class Converters {
    @TypeConverter
    fun fromItemType(value: ItemType): String = value.name

    @TypeConverter
    fun toItemType(value: String): ItemType = ItemType.valueOf(value)
}

@Database(
    entities = [NoteEntity::class, CategoryEntity::class, SubTaskEntity::class, NoteMediaEntity::class],
    version = 3,
    exportSchema = false
)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun noteDao(): NoteDao
    abstract fun categoryDao(): CategoryDao

    companion object {
        @Volatile
        private var instance: AppDatabase? = null

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS note_media (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        noteId INTEGER NOT NULL,
                        type TEXT NOT NULL,
                        filePath TEXT NOT NULL,
                        sortOrder INTEGER NOT NULL,
                        FOREIGN KEY(noteId) REFERENCES notes(id) ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS index_note_media_noteId ON note_media(noteId)")
                db.execSQL(
                    """
                    INSERT INTO note_media (noteId, type, filePath, sortOrder)
                    SELECT id,
                           CASE WHEN type = 'VIDEO' THEN 'VIDEO' ELSE 'IMAGE' END,
                           mediaPath,
                           0
                    FROM notes
                    WHERE mediaPath IS NOT NULL AND mediaPath != ''
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    INSERT INTO note_media (noteId, type, filePath, sortOrder)
                    SELECT id, 'AUDIO', audioPath, 1
                    FROM notes
                    WHERE audioPath IS NOT NULL AND audioPath != ''
                    """.trimIndent()
                )
            }
        }

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE notes ADD COLUMN dueAt INTEGER DEFAULT NULL")
                db.execSQL("ALTER TABLE notes ADD COLUMN deadlineNotified INTEGER NOT NULL DEFAULT 0")
            }
        }

        fun getInstance(context: Context): AppDatabase {
            return instance ?: synchronized(this) {
                instance ?: buildDatabase(context.applicationContext).also { instance = it }
            }
        }

        private fun buildDatabase(context: Context): AppDatabase {
            return Room.databaseBuilder(
                context,
                AppDatabase::class.java,
                "stash.db"
            )
                .addMigrations(MIGRATION_1_2, MIGRATION_2_3)
                .addCallback(SeedCategoriesCallback)
                .build()
        }

        private object SeedCategoriesCallback : Callback() {
            override fun onCreate(db: SupportSQLiteDatabase) {
                super.onCreate(db)
                // Seed synchronously on DB creation to avoid a race with initial Flow collectors.
                val defaults = listOf(
                    Triple("Urgent", 0xFFEF4444L, 1),
                    Triple("Work", 0xFF2563EBL, 1),
                    Triple("Kuliah", 0xFFF59E0BL, 1),
                    Triple("Personal", 0xFF0F172AL, 1)
                )
                defaults.forEach { (name, colorHex, isDefault) ->
                    db.execSQL(
                        "INSERT OR IGNORE INTO categories (name, colorHex, isDefault) VALUES (?, ?, ?)",
                        arrayOf<Any>(name, colorHex, isDefault)
                    )
                }
            }
        }
    }
}
