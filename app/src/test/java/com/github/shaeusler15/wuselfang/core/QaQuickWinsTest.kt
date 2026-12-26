package com.github.shaeusler15.wuselfang.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** QA-Quick-Wins v0.20.0: Namen, Ansagen, Modus-Karten. */
class QaQuickWinsTest {

    @Test
    fun `normale Namen bleiben unveraendert`() {
        assertEquals("Leo", NameHygiene.clean("Leo"))
        assertEquals("Mia Rose", NameHygiene.clean("  Mia   Rose "))
        assertEquals("Wusel", NameHygiene.clean(""))
        assertEquals("Wusel", NameHygiene.clean("   "))
    }

    @Test
    fun `Steuerzeichen und Zeilenumbrueche fliegen raus`() {
        assertEquals("Leo", NameHygiene.clean("Le\u0000o"))
        assertEquals("Leo Mia", NameHygiene.clean("Leo\nMia"))
        assertEquals(
            16, NameHygiene.clean("EinVielZuLangerName123").length
        )
    }

    @Test
    fun `Beleidigungen werden ersetzt`() {
        assertEquals("Wusel", NameHygiene.clean("Arsch"))
        assertEquals("Leo Wusel", NameHygiene.clean("Leo Arsch"))
        assertEquals("Wusel", NameHygiene.clean("A.r.s.c.h"))
        assertEquals("Wusel", NameHygiene.clean("4rsch"))
        assertEquals("Wusel", NameHygiene.clean("FUCK"))
        assertTrue(NameHygiene.isBlocked("Wichser"))
        assertFalse(NameHygiene.isBlocked("Fuchs"))
        assertFalse(NameHygiene.isBlocked("Leo"))
    }

    @Test
    fun `doppelte Namen werden markiert`() {
        assertEquals(
            listOf("Leo", "Mia", "Leo 2", "leo 3"),
            NameHygiene.displayNames(
                listOf("Leo", "Mia", "Leo", "leo")
            )
        )
        assertEquals(
            listOf("Leo"),
            NameHygiene.displayNames(listOf("Leo"))
        )
        assertEquals(
            emptyList<String>(),
            NameHygiene.displayNames(emptyList())
        )
    }

    @Test
    fun `weniger Bewegung und System aus gewinnen`() {
        assertTrue(
            AccessibilityLogic.animationsEnabled(
                systemEnabled = true, reducedMotion = false
            )
        )
        assertFalse(
            AccessibilityLogic.animationsEnabled(
                systemEnabled = true, reducedMotion = true
            )
        )
        assertFalse(
            AccessibilityLogic.animationsEnabled(
                systemEnabled = false, reducedMotion = false
            )
        )
    }

    @Test
    fun `TalkBack Ansagen Rolle Fang Bombe Zeit Ende`() {
        assertTrue(
            AccessibilityLogic.roleAnnouncement(Role.CATCHER)
                .contains("Fänger")
        )
        assertTrue(
            AccessibilityLogic.roleAnnouncement(Role.BOMB)
                .contains("Bombe")
        )
        assertTrue(
            AccessibilityLogic.roleAnnouncement(Role.FROZEN)
                .contains("versteinert")
        )
        assertTrue(
            AccessibilityLogic.caughtAnnouncement("Mia")
                .contains("Mia")
        )
        assertTrue(
            AccessibilityLogic.wasCaughtAnnouncement("Leo")
                .contains("Leo")
        )
        assertEquals(
            "Noch 30 Sekunden.",
            AccessibilityLogic.timeAnnouncement(30)
        )
        assertEquals(
            "Noch 10 Sekunden!",
            AccessibilityLogic.timeAnnouncement(10)
        )
        assertNull(AccessibilityLogic.timeAnnouncement(29))
        assertTrue(
            AccessibilityLogic.roundEndAnnouncement(2, 6)
                .contains("Platz 2 von 6")
        )
        assertTrue(
            AccessibilityLogic
                .roundStartAnnouncement(GameModeType.BOMB)
                .contains("Bombenfangen")
        )
    }

    @Test
    fun `jeder Modus hat eine Bildkarte`() {
        assertEquals(
            GameModeType.entries.size, ModeCards.all.size
        )
        GameModeType.entries.forEach { mode ->
            val card = ModeCards.forMode(mode)
            assertTrue(card.picture.isNotBlank())
            assertTrue(card.shortLine.isNotBlank())
            assertEquals(mode.description, card.description)
        }
    }
}
