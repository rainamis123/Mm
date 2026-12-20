package com.example.data.db

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "pastebox_items")
data class PasteboxItem(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val content: String,
    val category: String = "General",
    val pinned: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "calc_history")
data class CalcHistoryItem(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val expression: String,
    val result: String,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "translation_history")
data class TranslationHistoryItem(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val sourceText: String,
    val translatedText: String,
    val sourceLang: String,
    val targetLang: String,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "qr_history")
data class QrHistoryItem(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val rawValue: String,
    val format: String,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "screenshot_history")
data class ScreenshotHistoryItem(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val uri: String,
    val isSelection: Boolean,
    val width: Int,
    val height: Int,
    val createdAt: Long = System.currentTimeMillis()
)
