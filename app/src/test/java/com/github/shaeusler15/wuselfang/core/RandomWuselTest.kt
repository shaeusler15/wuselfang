package com.github.shaeusler15.wuselfang.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class RandomWuselTest {

    @Test
    fun `Name kommt aus der Liste und Figur ist gueltig`() {
        for (seed in 1..200) {
            val profile = RandomWusel.create(Random(seed))
            assertTrue(
                "Name ${profile.name} muss in der Liste stehen",
                profile.name in RandomWusel.NAMES
            )
            assertTrue(profile.figure.bodyColorArgb in FIGURE_BODY_COLORS)
            assertTrue(profile.figure.bodyShape in BodyShape.entries)
            assertTrue(profile.figure.ears in Ears.entries)
            assertTrue(profile.figure.eyes in Eyes.entries)
            assertTrue(profile.figure.mouth in Mouth.entries)
            assertTrue(profile.figure.accessories.size in 0..3)
            assertTrue(Accessory.NONE !in profile.figure.accessories)
            assertTrue(
                profile.figure.accessories.all { it in Accessory.entries }
            )
            assertTrue(profile.personality in Personality.entries)
        }
    }

    @Test
    fun `Mit Seed reproduzierbar`() {
        val first = RandomWusel.create(Random(42))
        val second = RandomWusel.create(Random(42))
        assertEquals(first, second)
    }

    @Test
    fun `Namensliste gross genug und ohne Bot-Namen`() {
        assertTrue(
            "Mindestens 30 Namen, sind ${RandomWusel.NAMES.size}",
            RandomWusel.NAMES.size >= 30
        )
        assertEquals(
            "Keine doppelten Namen",
            RandomWusel.NAMES.size,
            RandomWusel.NAMES.toSet().size
        )
        val botNames = botRoster().map { it.name }.toSet()
        assertTrue(
            "Keine Bot-Namen in der Zufallsliste",
            RandomWusel.NAMES.none { it in botNames }
        )
    }

    @Test
    fun `Wuerfeln erzeugt Abwechslung`() {
        val names = (1..100).map { RandomWusel.create(Random(it)).name }.toSet()
        assertTrue("Viele verschiedene Namen erwartet, waren ${names.size}", names.size >= 20)
    }

    @Test
    fun `Accessoires gewichtet null bis drei ohne Duplikate`() {
        val counts = (1..400).map {
            RandomWusel.create(Random(it)).figure.accessories.size
        }
        assertTrue("Auch mal keins", counts.any { it == 0 })
        assertTrue("Auch mal mehrere", counts.any { it >= 2 })
        assertTrue("Nie mehr als drei", counts.all { it <= 3 })
        // Meist 1-2: Anteil groesser als Haelfte (gewichtet 70 %).
        val oneOrTwo = counts.count { it in 1..2 }
        assertTrue(
            "Meist 1-2 Accessoires, waren $oneOrTwo von ${counts.size}",
            oneOrTwo > counts.size / 2
        )
    }
}
