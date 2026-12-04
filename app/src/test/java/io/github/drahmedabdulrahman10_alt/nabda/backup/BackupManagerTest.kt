package io.github.drahmedabdulrahman10_alt.nabda.backup

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BackupManagerTest {

    private val day = 24 * 60 * 60 * 1000L
    private val now = 1_796_368_320_000L

    @Test
    fun never_isNeverDue() {
        assertFalse(BackupManager.isDue(now, 0L, BackupManager.NEVER))
        assertFalse(BackupManager.isDue(now, now - 365 * day, BackupManager.NEVER))
        assertFalse(BackupManager.isDue(now, 0L, "something-else"))
    }

    @Test
    fun noBackupYet_isDue() {
        assertTrue(BackupManager.isDue(now, 0L, BackupManager.DAILY))
        assertTrue(BackupManager.isDue(now, 0L, BackupManager.WEEKLY))
        assertTrue(BackupManager.isDue(now, 0L, BackupManager.MONTHLY))
    }

    @Test
    fun daily() {
        assertTrue(BackupManager.isDue(now, now - day, BackupManager.DAILY))
        assertTrue(BackupManager.isDue(now, now - 3 * day, BackupManager.DAILY))
        assertFalse(BackupManager.isDue(now, now - day / 2, BackupManager.DAILY))
        // The midnight alarm a few seconds early still counts as a day.
        assertTrue(BackupManager.isDue(now, now - day + 5_000, BackupManager.DAILY))
    }

    @Test
    fun weekly() {
        assertTrue(BackupManager.isDue(now, now - 7 * day, BackupManager.WEEKLY))
        assertFalse(BackupManager.isDue(now, now - 6 * day, BackupManager.WEEKLY))
    }

    @Test
    fun monthly() {
        assertTrue(BackupManager.isDue(now, now - 30 * day, BackupManager.MONTHLY))
        assertFalse(BackupManager.isDue(now, now - 29 * day, BackupManager.MONTHLY))
    }

    @Test
    fun clockSetBack_isDue() {
        assertTrue(BackupManager.isDue(now, now + day, BackupManager.WEEKLY))
    }
}
