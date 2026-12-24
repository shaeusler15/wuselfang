package com.github.shaeusler15.wuselfang.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * Sitzungs-Abschluss-Karte (v0.12.0): nur nach beendeter
 * Sitzung, einmalig, wegklickbar, Persistenz rückwärts-
 * kompatibel (alte Daten ohne dismissed-Feld).
 */
class SessionSummaryTest {

    private val start = 1_000_000L
    private fun session(): SessionState {
        var state = SessionLogic.recordRound(
            SessionState(),
            listOf(
                SessionRoundEntry("Simon", 100, true, 3, 5),
                SessionRoundEntry("Mia", 80, false, 2, 4)
            ),
            start
        )
        state = SessionLogic.recordRound(
            state,
            listOf(
                SessionRoundEntry("Simon", 50, false, 1, 2),
                SessionRoundEntry("Mia", 90, true, 4, 6)
            ),
            start + 20 * 60_000L
        )
        return state
    }

    @Test
    fun `keine Karte solange Sitzung laeuft`() {
        val state = session()
        assertNull(
            SessionLogic.summaryToShow(
                state, state.lastRoundAtMillis + 60_000L
            )
        )
    }

    @Test
    fun `Karte nach Pause mit Sieger und Bilanz`() {
        val state = session()
        val summary = SessionLogic.summaryToShow(
            state,
            state.lastRoundAtMillis + SessionLogic.GAP_MILLIS + 1
        )
        assertEquals("Mia", summary?.winnerName)
        assertEquals(20, summary?.durationMinutes)
        assertEquals(2, summary?.rounds)
        assertEquals(320, summary?.totalPoints)
    }

    @Test
    fun `weggeklickt bleibt weg, neue Sitzung zeigt wieder`() {
        val state = session()
        val later =
            state.lastRoundAtMillis + SessionLogic.GAP_MILLIS + 1
        val dismissed = SessionLogic.dismissSummary(state)
        assertNull(SessionLogic.summaryToShow(dismissed, later))
        // Persistenz: dismissed überlebt encode/decode.
        val decoded = SessionState.decode(dismissed.encode())
        assertNull(SessionLogic.summaryToShow(decoded, later))
        // Neue Sitzung danach: Karte kommt wieder.
        val fresh = SessionLogic.recordRound(
            decoded,
            listOf(
                SessionRoundEntry("Simon", 10, true, 1, 0),
                SessionRoundEntry("Mia", 5, false, 0, 0)
            ),
            later + 60_000L
        )
        val again = SessionLogic.summaryToShow(
            fresh,
            fresh.lastRoundAtMillis + SessionLogic.GAP_MILLIS + 1
        )
        assertEquals("Simon", again?.winnerName)
    }

    @Test
    fun `alte Daten ohne dismissed-Feld laden weiter`() {
        val old = "start=$start;last=${start + 60_000L}" +
            ";rounds=1;p=Simon,100,1,3,5,1;p=Mia,80,0,2,4,1"
        val decoded = SessionState.decode(old)
        assertEquals(1, decoded.rounds)
        assertEquals(0L, decoded.summaryDismissedForLastRound)
    }
}
