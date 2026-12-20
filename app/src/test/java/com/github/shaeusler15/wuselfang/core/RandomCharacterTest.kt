package com.github.shaeusler15.wuselfang.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class RandomCharacterTest {

    @Test
    fun `Name kommt aus der Liste und Figur ist gueltig`() {
        for (seed in 1..200) {
            val profile = RandomCharacter.create(Random(seed))
            assertTrue(
                "Name ${profile.name} muss in der Liste stehen",
                profile.name in RandomCharacter.NAMES
            )
            assertTrue(profile.figure.bodyColorArgb in FIGURE_BODY_COLORS)
            assertTrue(profile.figure.bodyShape in BodyShape.entries)
            assertTrue(profile.figure.ears in Ears.entries)
            assertTrue(profile.figure.eyes in Eyes.entries)
            assertTrue(profile.figure.mouth in Mouth.entries)
            assertTrue(profile.figure.accessory in Accessory.entries)
        }
    }

    @Test
    fun `Mit Seed reproduzierbar`() {
        val first = RandomCharacter.create(Random(42))
        val second = RandomCharacter.create(Random(42))
        assertEquals(first, second)
    }

    @Test
    fun `Namensliste gross genug und ohne Bot-Namen`() {
        assertTrue(
            "Mindestens 30 Namen, sind ${RandomCharacter.NAMES.size}",
            RandomCharacter.NAMES.size >= 30
        )
        assertEquals(
            "Keine doppelten Namen",
            RandomCharacter.NAMES.size,
            RandomCharacter.NAMES.toSet().size
        )
        val botNames = botRoster().map { it.name }.toSet()
        assertTrue(
            "Keine Bot-Namen in der Zufallsliste",
            RandomCharacter.NAMES.none { it in botNames }
        )
    }

    @Test
    fun `Wuerfeln erzeugt Abwechslung`() {
        val names = (1..100).map { RandomCharacter.create(Random(it)).name }.toSet()
        assertTrue("Viele verschiedene Namen erwartet, waren ${names.size}", names.size >= 20)
    }
}
