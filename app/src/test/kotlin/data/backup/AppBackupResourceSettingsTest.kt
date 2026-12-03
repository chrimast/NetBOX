// Copyright 2026, AsteriskBOX contributors
// SPDX-License-Identifier: GPL-3.0

package data.backup

import app.AppState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AppBackupResourceSettingsTest {
    @Test
    fun coreUpdateSettingRoundTripsIndependentlyOfAppUpdates() {
        val backup = AppState(
            enableResourceCoreAutoUpdate = true,
            resourceAutoUpdateInterval = "1.5",
        ).toAppBackupFile(0, "test", 1)
        val restored = decodeAppBackup(encodeAppBackup(backup)).toRestorePreview().restoredState
        assertFalse(restored.enableResourceAutoUpdate)
        assertTrue(restored.enableResourceCoreAutoUpdate)
        assertEquals("1.5", restored.resourceAutoUpdateInterval)
    }

    @Test
    fun olderBackupsLeaveCoreUpdatesDisabled() {
        val backup = AppState(enableResourceAutoUpdate = true).toAppBackupFile(0, "test", 1)
        val legacy = encodeAppBackup(backup).lineSequence()
            .filterNot { "\"enableResourceCoreAutoUpdate\"" in it }
            .joinToString("\n")
        val restored = decodeAppBackup(legacy).toRestorePreview().restoredState
        assertTrue(restored.enableResourceAutoUpdate)
        assertFalse(restored.enableResourceCoreAutoUpdate)
    }
}
