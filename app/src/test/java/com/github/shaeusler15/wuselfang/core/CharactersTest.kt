package com.github.shaeusler15.wuselfang.core

import com.github.shaeusler15.wuselfang.net.Protocol
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Charaktere (v0.15.0): Persönlichkeit, Sprüche, Protokoll. */
class CharactersTest {

    @Test
    fun `Acht Charaktere mit eigener Persoenlichkeit`() {
        assertEquals(8, CharacterKind.entries.size)
        for (character in CharacterKind.entries) {
            assertTrue(character.personality.isNotBlank())
            assertTrue(character.trickName.isNotBlank())
            assertTrue(character.idleSayings.isNotEmpty())
            assertTrue(character.tapSayings.isNotEmpty())
        }
    }

    @Test
    fun `Begruessung kennt Tageszeit und Rueckkehr`() {
        val morning = CharacterLogic.greeting(
            CharacterKind.FROSCH, "Simon", 8, returning = false
        )
        assertTrue(morning.contains("Guten Morgen"))
        assertTrue(morning.contains("Simon"))
        val eveningBack = CharacterLogic.greeting(
            CharacterKind.EULE, "Simon", 20, returning = true
        )
        assertTrue(eveningBack.contains("Guten Abend"))
        assertTrue(eveningBack.contains("vermisst"))
        val night = CharacterLogic.greeting(
            CharacterKind.KATZE, "", 23, returning = false
        )
        assertTrue(night.contains("Noch wach"))
    }

    @Test
    fun `Sprueche sind charaktereigen`() {
        assertTrue(
            CharacterLogic.idleSaying(CharacterKind.FROSCH, 0)
                .contains("Quak")
        )
        assertTrue(
            CharacterLogic.tapSaying(CharacterKind.KATZE, 0)
                .contains("Miau")
        )
    }

    @Test
    fun `Dreifach-Tipp loest versteckte Reaktion aus`() {
        assertTrue(
            CharacterLogic.isTripleTap(listOf(0L, 300L, 700L))
        )
        assertFalse(
            CharacterLogic.isTripleTap(listOf(0L, 600L, 1400L))
        )
        assertFalse(CharacterLogic.isTripleTap(listOf(0L, 100L)))
    }

    @Test
    fun `Streicheln macht erst gluecklich dann Trick`() {
        assertEquals(
            CharacterLogic.PetLevel.NONE,
            CharacterLogic.petLevel(100.0)
        )
        assertEquals(
            CharacterLogic.PetLevel.HAPPY,
            CharacterLogic.petLevel(400.0)
        )
        assertEquals(
            CharacterLogic.PetLevel.TRICK,
            CharacterLogic.petLevel(1200.0)
        )
    }

    @Test
    fun `Charakter ueberlebt Protokoll-Rundreise`() {
        val figure = FigureConfig(
            character = CharacterKind.PANDA,
            accessories = setOf(Accessory.BOW, Accessory.CAP)
        )
        val decoded = Protocol.decodeFigure(
            Protocol.encodeFigure(figure)
        )
        assertEquals(CharacterKind.PANDA, decoded?.character)
        assertEquals(figure.accessories, decoded?.accessories)
    }

    @Test
    fun `Altes Protokoll ohne Charakter faellt auf Wusel`() {
        // Format vor v0.15.0: farbe.shape.ears.eyes.mouth.acc
        val decoded = Protocol.decodeFigure(
            "4294943824.0.1.0.0.1"
        )
        assertEquals(CharacterKind.WUSEL, decoded?.character)
        assertEquals(
            setOf(Accessory.BOW), decoded?.accessories
        )
        // Kaputtes Charakter-Feld: kein Absturz, Standard.
        val broken = Protocol.decodeFigure(
            "4294943824.0.1.0.0.1.c99"
        )
        assertEquals(CharacterKind.WUSEL, broken?.character)
    }
}
