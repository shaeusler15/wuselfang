package com.github.shaeusler15.wuselfang.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PingTest {

    @Test
    fun `Ampel Schwellen gruen gelb rot`() {
        assertEquals(
            PingLogic.Quality.GOOD, PingLogic.quality(24, 0)
        )
        assertEquals(
            PingLogic.Quality.GOOD,
            PingLogic.quality(PingLogic.GREEN_MAX_MS, 0)
        )
        assertEquals(
            PingLogic.Quality.OK,
            PingLogic.quality(PingLogic.GREEN_MAX_MS + 1, 0)
        )
        assertEquals(
            PingLogic.Quality.OK,
            PingLogic.quality(PingLogic.YELLOW_MAX_MS, 0)
        )
        assertEquals(
            PingLogic.Quality.BAD,
            PingLogic.quality(PingLogic.YELLOW_MAX_MS + 1, 0)
        )
    }

    @Test
    fun `kein Wert unbekannt veralteter Wert rot`() {
        assertEquals(
            PingLogic.Quality.UNKNOWN, PingLogic.quality(null, 0)
        )
        assertEquals(
            PingLogic.Quality.BAD,
            PingLogic.quality(20, PingLogic.STALE_MS + 1)
        )
        assertEquals("⚪ – ms", PingLogic.label(null, 0))
        assertEquals("🟢 24 ms", PingLogic.label(24, 0))
        assertEquals("🔴 20 ms", PingLogic.label(20, 99_999))
    }

    @Test
    fun `Glaettung erster Wert voll dann EMA`() {
        assertEquals(50, PingLogic.smooth(null, 50))
        // 50*0.6 + 100*0.4 = 70
        assertEquals(70, PingLogic.smooth(50, 100))
        assertEquals(1, PingLogic.smooth(null, 0))
        assertEquals(9999, PingLogic.smooth(null, 50_000))
    }

    @Test
    fun `Host zeigt langsamsten Client`() {
        assertNull(PingLogic.worstOf(emptyList()))
        assertNull(PingLogic.worstOf(listOf(null, null)))
        assertEquals(180, PingLogic.worstOf(listOf(24, null, 180, 60)))
    }

    @Test
    fun `eigener Wusel normal andere durchscheinender`() {
        assertEquals(1f, OwnWuselVisibility.alphaFor(true), 0f)
        val other = OwnWuselVisibility.alphaFor(false)
        assertTrue(other in 0.7f..0.85f)
        assertTrue(other < OwnWuselVisibility.OWN_ALPHA)
    }
}
