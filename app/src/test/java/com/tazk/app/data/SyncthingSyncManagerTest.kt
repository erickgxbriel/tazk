package com.tazk.app.data

import com.tazk.app.data.local.FocusMode
import com.tazk.app.data.local.FocusSessionEntity
import com.tazk.app.data.local.HabitEntity
import com.tazk.app.data.local.HabitLogEntity
import com.tazk.app.data.local.SubtaskEntity
import com.tazk.app.data.local.TaskEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SyncthingSyncManagerTest {

    @Test
    fun lwwPrefersNewerTombstoneAndRemapsForeignKeys() {
        val local = BackupSnapshot(
            version = 7,
            exportedAtMillis = 2_000L,
            tasks = listOf(
                TaskEntity(id = 10, title = "Old Linux", syncId = "t-shared", updatedAtMillis = 1_000L)
            ),
            focusSessions = emptyList(),
            habits = listOf(
                HabitEntity(id = 20, name = "Água", syncId = "h-shared", updatedAtMillis = 1_000L)
            ),
            habitLogs = emptyList()
        )

        val peer = BackupSnapshot(
            version = 7,
            exportedAtMillis = 5_000L,
            tasks = listOf(
                TaskEntity(
                    id = 1,
                    title = "Deleted on Linux",
                    syncId = "t-shared",
                    updatedAtMillis = 5_000L,
                    deletedAtMillis = 5_000L
                )
            ),
            subtasks = listOf(
                SubtaskEntity(id = 1, taskId = 1, title = "Sub", isCompleted = true, position = 0)
            ),
            focusSessions = listOf(
                FocusSessionEntity(
                    id = 1,
                    taskId = 1,
                    mode = FocusMode.POMODORO,
                    plannedSeconds = 1500,
                    netFocusSeconds = 1500,
                    pausedSeconds = 0,
                    startedAtMillis = 100L,
                    endedAtMillis = 1600L,
                    isCompleted = true
                )
            ),
            habits = listOf(
                HabitEntity(id = 2, name = "Água", syncId = "h-shared", updatedAtMillis = 2_000L)
            ),
            habitLogs = listOf(
                HabitLogEntity(id = 1, habitId = 2, epochDay = 20_000L, completedAtMillis = 3_000L, progressCount = 3)
            )
        )

        val merged = SyncthingSyncManager.mergeSnapshots(local, peer)
        assertEquals(1, merged.tasks.size)
        assertEquals(10L, merged.tasks.first().id)
        assertNotNull(merged.tasks.first().deletedAtMillis)
        assertEquals(10L, merged.subtasks.first().taskId)
        assertEquals(10L, merged.focusSessions.first().taskId)
        assertEquals(20L, merged.habitLogs.first().habitId)

        val mergedAgain = SyncthingSyncManager.mergeSnapshots(merged, peer)
        assertEquals(merged.tasks, mergedAgain.tasks)
        assertEquals(merged.subtasks, mergedAgain.subtasks)
        assertEquals(merged.habitLogs, mergedAgain.habitLogs)
    }

    @Test
    fun lwwTieBreakIsDeterministicAndOrderIndependent() {
        val alpha = BackupSnapshot(
            version = 7,
            exportedAtMillis = 1_000L,
            tasks = listOf(
                TaskEntity(id = 1, title = "Alpha", syncId = "t-tie", updatedAtMillis = 1_000L)
            ),
            focusSessions = emptyList(),
            habits = emptyList(),
            habitLogs = emptyList()
        )
        val beta = BackupSnapshot(
            version = 7,
            exportedAtMillis = 1_000L,
            tasks = listOf(
                TaskEntity(id = 1, title = "Beta", syncId = "t-tie", updatedAtMillis = 1_000L)
            ),
            focusSessions = emptyList(),
            habits = emptyList(),
            habitLogs = emptyList()
        )
        val newerAlpha = alpha.copy(
            tasks = listOf(
                TaskEntity(id = 1, title = "Alpha", syncId = "t-tie", updatedAtMillis = 2_000L)
            )
        )

        assertEquals("Beta", SyncthingSyncManager.mergeSnapshots(alpha, beta).tasks.single().title)
        assertEquals("Beta", SyncthingSyncManager.mergeSnapshots(beta, alpha).tasks.single().title)
        assertEquals("Alpha", SyncthingSyncManager.mergeSnapshots(newerAlpha, beta).tasks.single().title)
        assertEquals("Alpha", SyncthingSyncManager.mergeSnapshots(beta, newerAlpha).tasks.single().title)
    }

    @Test
    fun autoSyncPolicyRespectsToggleFolderAndThrottle() {
        val uri = "content://com.android.externalstorage.documents/tree/primary%3ATazk"
        assertFalse(SyncthingSyncPolicy.shouldRunAutoSync(enabled = false, folderUri = uri, lastSyncMillis = 0L, nowMillis = 100_000L))
        assertFalse(SyncthingSyncPolicy.shouldRunAutoSync(enabled = true, folderUri = null, lastSyncMillis = 0L, nowMillis = 100_000L))
        assertFalse(SyncthingSyncPolicy.shouldRunAutoSync(enabled = true, folderUri = "  ", lastSyncMillis = 0L, nowMillis = 100_000L))
        assertTrue(SyncthingSyncPolicy.shouldRunAutoSync(enabled = true, folderUri = uri, lastSyncMillis = 0L, nowMillis = 100_000L))
        assertFalse(
            SyncthingSyncPolicy.shouldRunAutoSync(
                enabled = true,
                folderUri = uri,
                lastSyncMillis = 100_000L,
                nowMillis = 100_000L + SyncthingSyncPolicy.AUTO_SYNC_INTERVAL_MILLIS - 1L
            )
        )
        assertTrue(
            SyncthingSyncPolicy.shouldRunAutoSync(
                enabled = true,
                folderUri = uri,
                lastSyncMillis = 100_000L,
                nowMillis = 100_000L + SyncthingSyncPolicy.AUTO_SYNC_INTERVAL_MILLIS
            )
        )
    }
}
