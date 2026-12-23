package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "downloads")
data class DownloadEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val title: String,
    val fileName: String,
    val sourceUrl: String,
    val downloadUrl: String,
    val platformId: String,
    val mediaKind: String,
    val qualityLabel: String,
    val mimeType: String,
    val extension: String,
    val thumbnailUrl: String? = null,
    val localUri: String? = null,
    val relativePath: String = "",
    val totalBytes: Long = -1L,
    val downloadedBytes: Long = 0L,
    val status: String,
    val errorMessage: String? = null,
    val author: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val completedAt: Long? = null,
)
