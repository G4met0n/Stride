package com.meatproxy.habittracker.features.backup.domain

import java.io.File

/**
 * Clean repository contract ready for optional user-owned cloud sync (e.g., Google Drive AppData)
 * without bundling any cloud SDKs or telemetry into the offline core.
 */
interface CloudSyncRepository {
    val providerName: String
    suspend fun isConnected(): Boolean
    suspend fun uploadBackup(archiveFile: File): Result<String>
    suspend fun downloadLatestBackup(destinationFile: File): Result<File>
    suspend fun disconnect(): Result<Unit>
}
