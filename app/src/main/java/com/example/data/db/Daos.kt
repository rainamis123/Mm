package com.example.data.db

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface PasteboxDao {
    @Query("SELECT * FROM pastebox_items ORDER BY pinned DESC, createdAt DESC")
    fun observeAll(): Flow<List<PasteboxItem>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: PasteboxItem): Long

    @Update
    suspend fun update(item: PasteboxItem)

    @Delete
    suspend fun delete(item: PasteboxItem)

    @Query("DELETE FROM pastebox_items WHERE pinned = 0")
    suspend fun clearUnpinned()

    @Query("SELECT COUNT(*) FROM pastebox_items WHERE content = :content")
    suspend fun countExact(content: String): Int
}

@Dao
interface CalcHistoryDao {
    @Query("SELECT * FROM calc_history ORDER BY createdAt DESC LIMIT 100")
    fun observeAll(): Flow<List<CalcHistoryItem>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: CalcHistoryItem)

    @Query("DELETE FROM calc_history")
    suspend fun clearAll()
}

@Dao
interface TranslationHistoryDao {
    @Query("SELECT * FROM translation_history ORDER BY createdAt DESC LIMIT 150")
    fun observeAll(): Flow<List<TranslationHistoryItem>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: TranslationHistoryItem)

    @Delete
    suspend fun delete(item: TranslationHistoryItem)

    @Query("DELETE FROM translation_history")
    suspend fun clearAll()
}

@Dao
interface QrHistoryDao {
    @Query("SELECT * FROM qr_history ORDER BY createdAt DESC LIMIT 100")
    fun observeAll(): Flow<List<QrHistoryItem>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: QrHistoryItem)

    @Delete
    suspend fun delete(item: QrHistoryItem)

    @Query("DELETE FROM qr_history")
    suspend fun clearAll()
}

@Dao
interface ScreenshotHistoryDao {
    @Query("SELECT * FROM screenshot_history ORDER BY createdAt DESC LIMIT 100")
    fun observeAll(): Flow<List<ScreenshotHistoryItem>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: ScreenshotHistoryItem)

    @Delete
    suspend fun delete(item: ScreenshotHistoryItem)

    @Query("DELETE FROM screenshot_history")
    suspend fun clearAll()
}
