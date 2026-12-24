package com.github.shaeusler15.wuselfang.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RandomGuardTest {
    @Test
    fun undoRestoresPreviousProfile() {
        val designed = PlayerProfile(name = "Schwester")
        val undo = RandomUndo(designed)
        assertEquals(designed, undo.undo())
    }

    @Test
    fun dialogTextIsChildFriendlyAndClear() {
        assertTrue(RandomGuard.TITLE.contains("wirklich"))
        assertTrue(RandomGuard.MESSAGE.contains("verloren"))
        assertTrue(RandomGuard.MESSAGE.contains("Rückgängig"))
        assertEquals("Abbrechen", RandomGuard.CANCEL)
    }

    @Test
    fun musicIsOffByDefault() {
        assertEquals(false, FeedbackSettings().musicEnabled)
    }
}
