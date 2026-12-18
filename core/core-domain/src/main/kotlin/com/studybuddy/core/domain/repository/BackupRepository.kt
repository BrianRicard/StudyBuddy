package com.studybuddy.core.domain.repository

interface BackupRepository {
    suspend fun createBackup(): String
    suspend fun validateBackup(json: String)
    suspend fun restoreBackup(json: String)

    /** Only used by the explicit, parent-confirmed app reset. */
    suspend fun resetDatabase()
    suspend fun exportPdf(profileId: String): ByteArray
    suspend fun exportCsv(profileId: String): String
    suspend fun importCsv(
        csvContent: String,
        profileId: String,
    ): Int
    suspend fun sync()
}
