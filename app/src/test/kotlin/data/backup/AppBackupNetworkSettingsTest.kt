// Copyright 2026, AsteriskBOX contributors
// SPDX-License-Identifier: GPL-3.0

package data.backup

import app.AppState
import app.modes.MainSwitchLocationHomeCard
import app.modes.MainSwitchLocationNavigationBar
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AppBackupNetworkSettingsTest {
    @Test
    fun restoresSwitchLocationAndVpnBypassFromBackup() {
        val backup = AppState(
            mainSwitchLocation = MainSwitchLocationHomeCard,
            enableVpnPrivateAddressBypass = true,
        ).toAppBackupFile(0, "test", 1)

        val restored = decodeAppBackup(encodeAppBackup(backup)).toRestorePreview().restoredState
        assertEquals(MainSwitchLocationHomeCard, restored.mainSwitchLocation)
        assertTrue(restored.enableVpnPrivateAddressBypass)
    }

    @Test
    fun olderBackupsUseDefaultsForMissingSettings() {
        val backup = AppState().toAppBackupFile(0, "test", 1)
        val legacyJson = encodeAppBackup(backup).lineSequence()
            .filterNot { "\"mainSwitchLocation\"" in it || "\"enableVpnPrivateAddressBypass\"" in it }
            .joinToString("\n")

        val restored = decodeAppBackup(legacyJson).toRestorePreview().restoredState
        assertEquals(MainSwitchLocationNavigationBar, restored.mainSwitchLocation)
        assertFalse(restored.enableVpnPrivateAddressBypass)
    }
}
