package com.github.shaeusler15.wuselfang.ui

import com.github.shaeusler15.wuselfang.core.GameModifier
import com.github.shaeusler15.wuselfang.core.ModifierSettings
import com.github.shaeusler15.wuselfang.core.Vec2
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ModifierUiTest {

    @Test
    fun `Emoji-Zusammenfassung nur aktive Modifier in fester Reihenfolge`() {
        assertEquals("", ModifierSettings.NONE.emojiSummary())
        assertEquals(
            "🌀 ⭐",
            ModifierSettings(shrinkingField = true, powerUps = true)
                .emojiSummary()
        )
        assertEquals(
            GameModifier.entries.joinToString(" ") { it.emoji },
            ModifierSettings.ALL.emojiSummary()
        )
    }

    @Test
    fun `Zusammenfassung als Text`() {
        assertEquals("Keine Extras", ModifierSettings.NONE.summaryText())
        assertEquals(
            "Freimal 🏝️ · Hindernisse 🌳",
            ModifierSettings(safeIsland = true, obstacles = true)
                .summaryText()
        )
    }

    @Test
    fun `Modifier-Animation endet nach ihrer Dauer`() {
        val powerUp = ModifierBurst(
            pos = Vec2.ZERO, emoji = "👟", startSeconds = 10.0
        )
        assertFalse(powerUp.isDone(10.0))
        assertFalse(powerUp.isDone(10.5))
        assertTrue(powerUp.isDone(10.9))
        assertEquals(0.0, powerUp.progress(9.0), 0.001)
        assertEquals(1.0, powerUp.progress(99.0), 0.001)

        val shield = ModifierBurst(
            pos = Vec2.ZERO,
            emoji = "🛡️",
            startSeconds = 10.0,
            shieldBlock = true
        )
        // Schild-Abpraller bleibt etwas länger sichtbar.
        assertTrue(shield.durationSeconds > powerUp.durationSeconds)
        assertFalse(shield.isDone(10.9))
        assertTrue(shield.isDone(11.0))
    }
}
