package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface DownloadDao {
    @Query("SELECT * FROM downloads ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<DownloadEntity>>

    @Query("SELECT * FROM downloads WHERE status = 'completed' ORDER BY completedAt DESC, createdAt DESC")
    fun observeCompleted(): Flow<List<DownloadEntity>>

    @Query("SELECT * FROM downloads WHERE status != 'completed' ORDER BY createdAt DESC")
    fun observeQueue(): Flow<List<DownloadEntity>>

    @Query("SELECT * FROM downloads WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): DownloadEntity?

    @Query("SELECT * FROM downloads WHERE downloadUrl = :downloadUrl AND status = 'completed' LIMIT 1")
    suspend fun findCompletedByDownloadUrl(downloadUrl: String): DownloadEntity?

    @Query("SELECT COUNT(*) FROM downloads WHERE status IN ('queued', 'downloading')")
    fun observeActiveCount(): Flow<Int>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: DownloadEntity): Long

    @Update
    suspend fun update(entity: DownloadEntity)

    @Query(
        "UPDATE downloads SET status = :status, errorMessage = :errorMessage WHERE id = :id"
    )
    suspend fun updateStatus(id: Long, status: String, errorMessage: String? = null)

    @Query(
        "UPDATE downloads SET downloadedBytes = :downloaded, totalBytes = :total WHERE id = :id"
    )
    suspend fun updateProgress(id: Long, downloaded: Long, total: Long)

    @Query(
        "UPDATE downloads SET status = 'completed', localUri = :localUri, relativePath = :relativePath, downloadedBytes = :finalSize, totalBytes = :finalSize, completedAt = :completedAt, errorMessage = NULL WHERE id = :id"
    )
    suspend fun markCompleted(
        id: Long,
        localUri: String,
        relativePath: String,
        finalSize: Long,
        completedAt: Long = System.currentTimeMillis(),
    )

    @Query("DELETE FROM downloads WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM downloads WHERE status = 'failed'")
    suspend fun clearFailed()

    @Query("DELETE FROM downloads WHERE status = 'completed'")
    suspend fun clearCompleted()

    @Query("UPDATE downloads SET status = 'paused' WHERE status IN ('downloading', 'queued')")
    suspend fun pauseAllActive()
}
