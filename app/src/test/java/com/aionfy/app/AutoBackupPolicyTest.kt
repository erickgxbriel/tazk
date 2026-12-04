package com.aionfy.app

import com.aionfy.app.data.AutoBackupPolicy
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AutoBackupPolicyTest {

    @Test
    fun `shouldRunAutoBackup respects enabled flag and folder uri`() {
        val now = 10_000_000_000L
        assertFalse(AutoBackupPolicy.shouldRunAutoBackup(enabled = false, folderUri = "content://tree", lastBackupMillis = 0L, nowMillis = now))
        assertFalse(AutoBackupPolicy.shouldRunAutoBackup(enabled = true, folderUri = null, lastBackupMillis = 0L, nowMillis = now))
        assertFalse(AutoBackupPolicy.shouldRunAutoBackup(enabled = true, folderUri = "   ", lastBackupMillis = 0L, nowMillis = now))
    }

    @Test
    fun `shouldRunAutoBackup triggers only when never saved or after 24h`() {
        val now = 10_000_000_000L
        assertTrue(AutoBackupPolicy.shouldRunAutoBackup(true, "content://tree", 0L, now))
        assertFalse(
            AutoBackupPolicy.shouldRunAutoBackup(
                enabled = true,
                folderUri = "content://tree",
                lastBackupMillis = now - (AutoBackupPolicy.AUTO_BACKUP_INTERVAL_MILLIS - 1_000L),
                nowMillis = now
            )
        )
        assertTrue(
            AutoBackupPolicy.shouldRunAutoBackup(
                enabled = true,
                folderUri = "content://tree",
                lastBackupMillis = now - AutoBackupPolicy.AUTO_BACKUP_INTERVAL_MILLIS,
                nowMillis = now
            )
        )
    }

    @Test
    fun `isBackupReminderDue returns true only after 30 days from a saved backup`() {
        val now = 10_000_000_000L
        assertFalse(AutoBackupPolicy.isBackupReminderDue(0L, now))
        assertFalse(
            AutoBackupPolicy.isBackupReminderDue(
                lastBackupMillis = now - (AutoBackupPolicy.OVERDUE_REMINDER_MILLIS - 1_000L),
                nowMillis = now
            )
        )
        assertTrue(
            AutoBackupPolicy.isBackupReminderDue(
                lastBackupMillis = now - AutoBackupPolicy.OVERDUE_REMINDER_MILLIS,
                nowMillis = now
            )
        )
    }
}
