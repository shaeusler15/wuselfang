package com.github.shaeusler15.wuselfang.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Update-Hinweis (v0.12.0): Versionsvergleich, GitHub-
 * Antwort lesen, Drosselung 1×/Tag, Eltern-Gate.
 */
class UpdateCheckTest {

    @Test
    fun `Versionsvergleich ordnet richtig`() {
        assertTrue(
            UpdateLogic.compareVersions("0.12.0", "0.11.2") > 0
        )
        assertTrue(
            UpdateLogic.compareVersions("v0.12.0", "0.12.0") == 0
        )
        assertTrue(
            UpdateLogic.compareVersions("0.11.2", "0.12.0") < 0
        )
        assertTrue(
            UpdateLogic.compareVersions("1.0", "0.99.9") > 0
        )
        assertTrue(
            UpdateLogic.compareVersions("0.12", "0.12.0") == 0
        )
        assertTrue(
            UpdateLogic.compareVersions("0.12.1", "0.12") > 0
        )
    }

    @Test
    fun `tag_name aus GitHub-Antwort lesen`() {
        val json = """{"tag_name":"v0.13.0","name":"Wuselfang"}"""
        assertEquals("0.13.0", UpdateLogic.parseLatestTag(json))
        val spaced = """{ "tag_name" : "v1.2.3" }"""
        assertEquals("1.2.3", UpdateLogic.parseLatestTag(spaced))
    }

    @Test
    fun `kaputte Antworten ergeben null statt Absturz`() {
        assertNull(UpdateLogic.parseLatestTag(null))
        assertNull(UpdateLogic.parseLatestTag(""))
        assertNull(UpdateLogic.parseLatestTag("kein json"))
        assertNull(UpdateLogic.parseLatestTag("""{"x":1}"""))
        assertNull(
            UpdateLogic.parseLatestTag("""{"tag_name":"beta"}""")
        )
    }

    @Test
    fun `Pruefung hoechstens einmal am Tag`() {
        val now = 1_000_000_000_000L
        assertTrue(UpdateLogic.checkDue(0, now))
        assertFalse(UpdateLogic.checkDue(now - 60_000, now))
        assertFalse(
            UpdateLogic.checkDue(
                now - UpdateLogic.CHECK_INTERVAL_MILLIS + 1, now
            )
        )
        assertTrue(
            UpdateLogic.checkDue(
                now - UpdateLogic.CHECK_INTERVAL_MILLIS, now
            )
        )
    }

    @Test
    fun `Karte nur bei neuerer Version und nicht weggeklickt`() {
        assertTrue(
            UpdateLogic.shouldShow("0.13.0", "0.12.0", null, false)
        )
        assertFalse(
            UpdateLogic.shouldShow("0.12.0", "0.12.0", null, false)
        )
        assertFalse(
            UpdateLogic.shouldShow("0.11.0", "0.12.0", null, false)
        )
        assertFalse(
            UpdateLogic.shouldShow(
                "0.13.0", "0.12.0", "0.13.0", false
            )
        )
        assertFalse(
            UpdateLogic.shouldShow(null, "0.12.0", null, false)
        )
    }

    @Test
    fun `Eltern-Gate - Kinder sehen den Hinweis nie`() {
        assertFalse(
            UpdateLogic.shouldShow("0.13.0", "0.12.0", null, true)
        )
    }
}
