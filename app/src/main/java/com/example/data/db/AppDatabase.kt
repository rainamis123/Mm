package com.example.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        PasteboxItem::class,
        CalcHistoryItem::class,
        TranslationHistoryItem::class,
        QrHistoryItem::class,
        ScreenshotHistoryItem::class
    ],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun pasteboxDao(): PasteboxDao
    abstract fun calcHistoryDao(): CalcHistoryDao
    abstract fun translationHistoryDao(): TranslationHistoryDao
    abstract fun qrHistoryDao(): QrHistoryDao
    abstract fun screenshotHistoryDao(): ScreenshotHistoryDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun get(context: Context): AppDatabase =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "floating_toolbox.db"
                ).fallbackToDestructiveMigration(dropAllTables = true).build()
                    .also { INSTANCE = it }
            }
    }
}
