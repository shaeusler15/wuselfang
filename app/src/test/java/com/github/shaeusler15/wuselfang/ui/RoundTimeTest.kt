package com.github.shaeusler15.wuselfang.ui

import com.github.shaeusler15.wuselfang.core.Balance
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RoundTimeTest {

    @Test
    fun `Restzeit als Minuten Sekunden`() {
        assertEquals("1:30", remainingTimeText(90.0))
        assertEquals("0:45", remainingTimeText(45.0))
        assertEquals("5:00", remainingTimeText(300.0))
        assertEquals("0:00", remainingTimeText(0.0))
        // Aufgerundet: erst bei wirklich abgelaufener Zeit 0:00.
        assertEquals("0:01", remainingTimeText(0.2))
        assertEquals("1:30", remainingTimeText(89.1))
    }

    @Test
    fun `Letzte Sekunden werden hervorgehoben`() {
        assertTrue(isFinalSeconds(10.0))
        assertTrue(isFinalSeconds(3.5))
        assertFalse(isFinalSeconds(10.5))
        assertFalse(isFinalSeconds(60.0))
    }

    @Test
    fun `Dauer-Format fuer Einstellungen`() {
        assertEquals("45 s", formatRoundDuration(45))
        assertEquals("1:30 min", formatRoundDuration(90))
        assertEquals("5:00 min", formatRoundDuration(300))
    }

    @Test
    fun `Freie Dauer bleibt im Bereich und in 5er-Schritten`() {
        assertEquals(30, Balance.clampRoundSeconds(5))
        assertEquals(30, Balance.clampRoundSeconds(30))
        assertEquals(75, Balance.clampRoundSeconds(74))
        assertEquals(105, Balance.clampRoundSeconds(105))
        assertEquals(300, Balance.clampRoundSeconds(999))
        // Presets bleiben unverändert gültig.
        Balance.ROUND_SECONDS_PRESETS.forEach { preset ->
            assertEquals(preset, Balance.clampRoundSeconds(preset))
        }
    }
}
