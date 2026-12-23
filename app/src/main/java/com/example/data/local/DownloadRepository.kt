package com.example.data.local

import kotlinx.coroutines.flow.Flow

class DownloadRepository(private val dao: DownloadDao) {
    val allDownloads: Flow<List<DownloadEntity>> = dao.observeAll()
    val completedDownloads: Flow<List<DownloadEntity>> = dao.observeCompleted()
    val queueDownloads: Flow<List<DownloadEntity>> = dao.observeQueue()
    val activeCount: Flow<Int> = dao.observeActiveCount()

    suspend fun getById(id: Long): DownloadEntity? = dao.getById(id)

    suspend fun findCompletedByDownloadUrl(url: String): DownloadEntity? =
        dao.findCompletedByDownloadUrl(url)

    suspend fun insert(entity: DownloadEntity): Long = dao.insert(entity)

    suspend fun updateStatus(id: Long, status: String, errorMessage: String? = null) =
        dao.updateStatus(id, status, errorMessage)

    suspend fun updateProgress(id: Long, downloaded: Long, total: Long) =
        dao.updateProgress(id, downloaded, total)

    suspend fun markCompleted(id: Long, localUri: String, relativePath: String, finalSize: Long) =
        dao.markCompleted(id, localUri, relativePath, finalSize)

    suspend fun deleteById(id: Long) = dao.deleteById(id)

    suspend fun clearFailed() = dao.clearFailed()

    suspend fun clearCompleted() = dao.clearCompleted()

    suspend fun pauseAllActive() = dao.pauseAllActive()
}
