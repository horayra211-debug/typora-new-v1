package com.example.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.example.data.model.ClipboardEntity
import com.example.data.model.DictionaryWordEntity
import com.example.data.model.PresetThemes
import com.example.data.model.ShortcutEntity
import com.example.data.model.ThemeEntity

@Database(
    entities = [
        ThemeEntity::class,
        ClipboardEntity::class,
        DictionaryWordEntity::class,
        ShortcutEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class TyporaDatabase : RoomDatabase() {
    abstract fun themeDao(): ThemeDao
    abstract fun clipboardDao(): ClipboardDao
    abstract fun dictionaryDao(): DictionaryDao
    abstract fun shortcutDao(): ShortcutDao

    suspend fun ensureSeeded() {
        if (themeDao().count() == 0) {
            themeDao().insertAllIgnore(PresetThemes.all)
        }
        if (shortcutDao().count() == 0) {
            shortcutDao().insertAll(PresetThemes.defaultShortcuts)
        }
        if (dictionaryDao().count() == 0) {
            dictionaryDao().insertAll(PresetThemes.defaultDictionaryWords)
        }
    }

    companion object {
        @Volatile
        private var INSTANCE: TyporaDatabase? = null

        fun getInstance(context: Context): TyporaDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    TyporaDatabase::class.java,
                    "typora_local.db"
                ).fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
