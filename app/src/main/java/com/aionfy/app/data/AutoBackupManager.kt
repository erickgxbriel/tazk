package com.aionfy.app.data

import android.content.Context
import android.net.Uri
import android.provider.DocumentsContract

object AutoBackupPolicy {
    const val AUTO_BACKUP_INTERVAL_MILLIS: Long = 24L * 60L * 60L * 1_000L
    const val OVERDUE_REMINDER_MILLIS: Long = 30L * 24L * 60L * 60L * 1_000L

    fun shouldRunAutoBackup(
        enabled: Boolean,
        folderUri: String?,
        lastBackupMillis: Long,
        nowMillis: Long
    ): Boolean {
        if (!enabled || folderUri.isNullOrBlank()) return false
        if (lastBackupMillis <= 0L) return true
        return (nowMillis - lastBackupMillis) >= AUTO_BACKUP_INTERVAL_MILLIS
    }

    fun isBackupReminderDue(lastBackupMillis: Long, nowMillis: Long): Boolean {
        if (lastBackupMillis <= 0L) return false
        return (nowMillis - lastBackupMillis) >= OVERDUE_REMINDER_MILLIS
    }
}

class AutoBackupManager(
    context: Context,
    private val repository: AionfyRepository,
    private val userPreferences: UserPreferences
) {
    private val appContext = context.applicationContext

    suspend fun runIfDue(nowMillis: Long = System.currentTimeMillis()): Boolean {
        val shouldRun = AutoBackupPolicy.shouldRunAutoBackup(
            enabled = userPreferences.autoBackupEnabled.value,
            folderUri = userPreferences.autoBackupTreeUri.value,
            lastBackupMillis = userPreferences.lastBackupMillis.value,
            nowMillis = nowMillis
        )
        if (!shouldRun) return false
        return runBackupNow(nowMillis)
    }

    suspend fun runBackupNow(nowMillis: Long = System.currentTimeMillis()): Boolean {
        val rawTreeUri = userPreferences.autoBackupTreeUri.value ?: return false
        val ok = runCatching {
            val treeUri = Uri.parse(rawTreeUri)
            val targetDocUri = findOrCreateBackupDocument(treeUri)
                ?: error("Failed to create SAF backup file")
            val json = BackupManager.toJson(repository.exportSnapshot())
            appContext.contentResolver.openOutputStream(targetDocUri, "wt")?.use { out ->
                out.write(json.toByteArray(Charsets.UTF_8))
                out.flush()
            } ?: error("Failed to open output stream for SAF backup")
        }.isSuccess
        if (ok) {
            userPreferences.setLastBackupMillis(nowMillis)
        }
        return ok
    }

    private fun findOrCreateBackupDocument(treeUri: Uri): Uri? {
        val resolver = appContext.contentResolver
        val treeDocId = DocumentsContract.getTreeDocumentId(treeUri)
        val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, treeDocId)
        val projection = arrayOf(
            DocumentsContract.Document.COLUMN_DOCUMENT_ID,
            DocumentsContract.Document.COLUMN_DISPLAY_NAME
        )

        resolver.query(childrenUri, projection, null, null, null)?.use { cursor ->
            val idIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DOCUMENT_ID)
            val nameIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DISPLAY_NAME)
            while (cursor.moveToNext()) {
                val name = if (nameIdx >= 0) cursor.getString(nameIdx) else null
                val docId = if (idIdx >= 0) cursor.getString(idIdx) else null
                if (name == AUTO_BACKUP_FILE_NAME && !docId.isNullOrBlank()) {
                    return DocumentsContract.buildDocumentUriUsingTree(treeUri, docId)
                }
            }
        }

        val parentDocUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, treeDocId)
        return DocumentsContract.createDocument(
            resolver,
            parentDocUri,
            "application/json",
            AUTO_BACKUP_FILE_NAME
        )
    }

    private companion object {
        const val AUTO_BACKUP_FILE_NAME = "tazk-auto-backup.json"
    }
}
