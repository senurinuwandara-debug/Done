package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        EffectPresetEntity::class,
        KeyOverrideEntity::class,
        DictionaryWordEntity::class,
        WordShortcutEntity::class,
        CustomThemeEntity::class,
        ClipboardEntryEntity::class,
    ],
    version = 2,
    exportSchema = false,
)
abstract class MathraDatabase : RoomDatabase() {
    abstract fun mathraDao(): MathraDao

    companion object {
        @Volatile
        private var INSTANCE: MathraDatabase? = null

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `dictionary_words` (
                        `word` TEXT NOT NULL PRIMARY KEY,
                        `language` TEXT NOT NULL,
                        `frequency` INTEGER NOT NULL,
                        `lastUsedAt` INTEGER NOT NULL,
                        `isCustom` INTEGER NOT NULL
                    )
                    """.trimIndent(),
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `word_shortcuts` (
                        `shortcut` TEXT NOT NULL PRIMARY KEY,
                        `expansion` TEXT NOT NULL,
                        `language` TEXT NOT NULL
                    )
                    """.trimIndent(),
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `custom_themes` (
                        `id` TEXT NOT NULL PRIMARY KEY,
                        `name` TEXT NOT NULL,
                        `themeJson` TEXT NOT NULL,
                        `createdAt` INTEGER NOT NULL
                    )
                    """.trimIndent(),
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `clipboard_entries` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `text` TEXT NOT NULL,
                        `pinned` INTEGER NOT NULL,
                        `createdAt` INTEGER NOT NULL
                    )
                    """.trimIndent(),
                )
            }
        }

        fun getInstance(context: Context): MathraDatabase =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    MathraDatabase::class.java,
                    "mathra_effects.db",
                ).addMigrations(MIGRATION_1_2)
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
    }
}
