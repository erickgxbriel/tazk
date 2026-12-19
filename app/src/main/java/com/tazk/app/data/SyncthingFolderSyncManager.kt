package com.tazk.app.data

import android.content.Context
import android.net.Uri
import androidx.documentfile.provider.DocumentFile

sealed interface SyncthingSyncResult {
    data class Success(val peerCount: Int) : SyncthingSyncResult
    data object NoFolderSelected : SyncthingSyncResult
    data object PermissionRevoked : SyncthingSyncResult
    data class Failure(val detail: String? = null) : SyncthingSyncResult
}

/**
 * Offline Syncthing folder sync through SAF (`DocumentFile`).
 *
 * Reads peer `tazk-*.json` snapshots (excluding `tazk-android.json`), merges them with the local
 * snapshot using [SyncthingSyncManager] LWW rules, imports the merged result and writes
 * `tazk-android.json` back to the selected folder.
 */
class SyncthingFolderSyncManager(
    context: Context,
    private val repository: TazkRepository
) {
    private val appContext = context.applicationContext

    suspend fun syncNow(treeUriString: String?): SyncthingSyncResult {
        if (treeUriString.isNullOrBlank()) return SyncthingSyncResult.NoFolderSelected
        val treeUri = runCatching { Uri.parse(treeUriString) }.getOrNull()
            ?: return SyncthingSyncResult.NoFolderSelected
        val tree = runCatching { DocumentFile.fromTreeUri(appContext, treeUri) }.getOrNull()
            ?: return SyncthingSyncResult.PermissionRevoked

        return try {
            if (!tree.exists() || !tree.isDirectory || !tree.canRead() || !tree.canWrite()) {
                return SyncthingSyncResult.PermissionRevoked
            }

            var merged = repository.exportSnapshot()
            var peerCount = 0
            for (document in tree.listFiles()) {
                val name = document.name ?: continue
                if (!document.isFile || !isPeerSnapshot(name)) continue
                val raw = appContext.contentResolver.openInputStream(document.uri)
                    ?.use { it.bufferedReader(Charsets.UTF_8).readText() }
                    ?: continue
                val peer = runCatching { BackupManager.fromJson(raw) }.getOrNull() ?: continue
                merged = SyncthingSyncManager.mergeSnapshots(merged, peer)
                peerCount++
            }

            if (peerCount > 0) {
                repository.importSnapshot(merged)
            }
            writeSnapshot(tree, merged)
            SyncthingSyncResult.Success(peerCount)
        } catch (_: SecurityException) {
            SyncthingSyncResult.PermissionRevoked
        } catch (e: Exception) {
            SyncthingSyncResult.Failure(e.message)
        }
    }

    private fun isPeerSnapshot(name: String): Boolean =
        name.startsWith("tazk-") &&
            name.endsWith(".json") &&
            name != SyncthingSyncManager.ANDROID_SYNC_FILE

    private fun writeSnapshot(tree: DocumentFile, snapshot: BackupSnapshot) {
        val target = tree.findFile(SyncthingSyncManager.ANDROID_SYNC_FILE)
            ?: tree.createFile("application/json", SyncthingSyncManager.ANDROID_SYNC_FILE)
            ?: error("Could not create ${SyncthingSyncManager.ANDROID_SYNC_FILE}")
        val json = BackupManager.toJson(snapshot)
        appContext.contentResolver.openOutputStream(target.uri, "wt")?.use { out ->
            out.write(json.toByteArray(Charsets.UTF_8))
            out.flush()
        } ?: error("Could not open output stream for ${SyncthingSyncManager.ANDROID_SYNC_FILE}")
    }
}
