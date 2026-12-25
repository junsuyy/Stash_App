package com.stash.app.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverter
import androidx.room.TypeConverters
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
    entities = [NoteEntity::class, CategoryEntity::class, SubTaskEntity::class],
    version = 1,
    exportSchema = false
)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun noteDao(): NoteDao
    abstract fun categoryDao(): CategoryDao

    companion object {
        @Volatile
        private var instance: AppDatabase? = null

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
