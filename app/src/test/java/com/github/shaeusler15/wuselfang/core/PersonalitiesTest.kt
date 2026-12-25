package com.github.shaeusler15.wuselfang.core

import com.github.shaeusler15.wuselfang.net.Protocol
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Persönlichkeiten (Korrektur Simon, 2026-12-25): nur
 * Sprüche/Tricks/Reaktionen/Verhalten, niemals Aussehen.
 * Alte Tier-Charaktere (v0.15.0) migrieren per Ordinal/Name.
 */
class PersonalitiesTest {

    @Test
    fun `Acht Persoenlichkeiten mit Spruechen und Trick`() {
        assertEquals(8, Personality.entries.size)
        assertEquals(
            setOf(
                "Fröhlich", "Schüchtern", "Neugierig", "Frech",
                "Ruhig", "Albern", "Verträumt", "Mutig"
            ),
            Personality.entries.map { it.label }.toSet()
        )
        for (personality in Personality.entries) {
            assertTrue(personality.description.isNotBlank())
            assertTrue(personality.trickName.isNotBlank())
            assertTrue(personality.trickSaying.isNotBlank())
            assertTrue(personality.petSaying.isNotBlank())
            assertTrue(personality.hiddenSaying.isNotBlank())
            assertTrue(personality.idleSayings.isNotEmpty())
            assertTrue(personality.tapSayings.isNotEmpty())
        }
    }

    @Test
    fun `Keine Tier-Optik in Namen und Spruechen`() {
        // Die alten Tier-Charaktere dürfen nirgends mehr
        // als Aussehen auftauchen (Ohren/Schnauze/Patches).
        val forbidden = listOf(
            "Hase", "Katze", "Fuchs", "Panda", "Frosch",
            "Eule", "Dino", "Miau", "Quak", "Roaaar",
            "Bambus", "Möhren", "Federn", "Schnurrhaare",
            "Stacheln", "Schnabel"
        )
        for (personality in Personality.entries) {
            val texts = listOf(
                personality.label, personality.description,
                personality.trickName, personality.trickSaying,
                personality.petSaying, personality.hiddenSaying
            ) + personality.idleSayings + personality.tapSayings
            for (text in texts) {
                for (word in forbidden) {
                    assertFalse(
                        "${personality.label}: „$word“ in „$text“",
                        text.contains(word)
                    )
                }
            }
        }
    }

    @Test
    fun `Persoenlichkeitswechsel aendert Aussehen nicht`() {
        // Kern der Korrektur: FigureConfig (und damit alle
        // Zeichenparameter/Bounds) bleibt unverändert, egal
        // welche Persönlichkeit gewählt wird – für jede
        // Gestalt-Kombination.
        val accessories = Accessory.entries
            .filter { it != Accessory.NONE }
        val subsets = (0 until (1 shl accessories.size)).map { mask ->
            accessories.filterIndexed { index, _ ->
                mask and (1 shl index) != 0
            }.toSet()
        }
        for (shape in BodyShape.entries) {
            for (ears in Ears.entries) {
                for (eyes in Eyes.entries) {
                    for (mouth in Mouth.entries) {
                        for (subset in subsets) {
                            val figure = FigureConfig(
                                bodyColorArgb = 0xFF6EC6E8,
                                bodyShape = shape,
                                ears = ears,
                                eyes = eyes,
                                mouth = mouth,
                                accessories = subset
                            )
                            val profile = PlayerProfile(
                                name = "Simon",
                                figure = figure
                            )
                            val bounds = figureBounds(figure)
                            val fit = fitFigure(bounds, 200f, 200f)
                            for (personality in Personality.entries) {
                                val changed = profile.copy(
                                    personality = personality
                                )
                                assertEquals(figure, changed.figure)
                                assertEquals(
                                    bounds,
                                    figureBounds(changed.figure)
                                )
                                assertEquals(
                                    fit,
                                    fitFigure(
                                        figureBounds(changed.figure),
                                        200f, 200f
                                    )
                                )
                                // Auch auf dem Draht: Aussehen
                                // dekodiert immer gleich.
                                assertEquals(
                                    figure,
                                    Protocol.decodeFigure(
                                        Protocol.encodeFigure(
                                            changed.figure,
                                            changed.personality
                                        )
                                    )
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    @Test
    fun `Alte Charakter-Namen migrieren auf Persoenlichkeiten`() {
        // Gespeicherte Auswahl bis v0.15.0 (Tier-Namen).
        assertEquals(
            Personality.FROEHLICH, Personality.fromStored("WUSEL")
        )
        assertEquals(
            Personality.SCHUECHTERN, Personality.fromStored("HASE")
        )
        assertEquals(
            Personality.NEUGIERIG, Personality.fromStored("KATZE")
        )
        assertEquals(
            Personality.FRECH, Personality.fromStored("FUCHS")
        )
        assertEquals(
            Personality.RUHIG, Personality.fromStored("PANDA")
        )
        assertEquals(
            Personality.ALBERN, Personality.fromStored("FROSCH")
        )
        assertEquals(
            Personality.VERTRAEUMT, Personality.fromStored("EULE")
        )
        assertEquals(
            Personality.MUTIG, Personality.fromStored("DINO")
        )
        // Neue Namen, fehlend und kaputt.
        for (personality in Personality.entries) {
            assertEquals(
                personality,
                Personality.fromStored(personality.name)
            )
            assertEquals(
                personality,
                Personality.fromStored(personality.legacyName)
            )
        }
        assertEquals(Personality.DEFAULT, Personality.fromStored(null))
        assertEquals(Personality.DEFAULT, Personality.fromStored(""))
        assertEquals(
            Personality.DEFAULT, Personality.fromStored("GIBTSNICHT")
        )
    }

    @Test
    fun `Begruessung kennt Tageszeit und Rueckkehr`() {
        val morning = PersonalityLogic.greeting(
            Personality.ALBERN, "Simon", 8, returning = false
        )
        assertTrue(morning.contains("Guten Morgen"))
        assertTrue(morning.contains("Simon"))
        val eveningBack = PersonalityLogic.greeting(
            Personality.VERTRAEUMT, "Simon", 20, returning = true
        )
        assertTrue(eveningBack.contains("Guten Abend"))
        assertTrue(eveningBack.contains("vermisst"))
        val night = PersonalityLogic.greeting(
            Personality.NEUGIERIG, "", 23, returning = false
        )
        assertTrue(night.contains("Noch wach"))
    }

    @Test
    fun `Sprueche sind persoenlichkeitseigen`() {
        assertTrue(
            PersonalityLogic.idleSaying(Personality.ALBERN, 0)
                .contains("gehüpft")
        )
        assertTrue(
            PersonalityLogic.tapSaying(Personality.NEUGIERIG, 0)
                .contains("streicheln")
        )
        // Jede Persönlichkeit klingt anders.
        val idle = Personality.entries.map {
            PersonalityLogic.idleSaying(it, 0)
        }
        assertEquals(idle.size, idle.toSet().size)
    }

    @Test
    fun `Dreifach-Tipp loest versteckte Reaktion aus`() {
        assertTrue(
            PersonalityLogic.isTripleTap(listOf(0L, 300L, 700L))
        )
        assertFalse(
            PersonalityLogic.isTripleTap(listOf(0L, 600L, 1400L))
        )
        assertFalse(PersonalityLogic.isTripleTap(listOf(0L, 100L)))
    }

    @Test
    fun `Streicheln macht erst gluecklich dann Trick`() {
        assertEquals(
            PersonalityLogic.PetLevel.NONE,
            PersonalityLogic.petLevel(100.0)
        )
        assertEquals(
            PersonalityLogic.PetLevel.HAPPY,
            PersonalityLogic.petLevel(400.0)
        )
        assertEquals(
            PersonalityLogic.PetLevel.TRICK,
            PersonalityLogic.petLevel(1200.0)
        )
    }

    @Test
    fun `Persoenlichkeit ueberlebt Protokoll-Rundreise`() {
        val figure = FigureConfig(
            ears = Ears.HORNS,
            accessories = setOf(Accessory.BOW, Accessory.CAP)
        )
        val encoded = Protocol.encodeFigure(
            figure, Personality.RUHIG
        )
        assertTrue(encoded.endsWith(".p4"))
        assertEquals(figure, Protocol.decodeFigure(encoded))
        assertEquals(
            Personality.RUHIG,
            Protocol.decodePersonality(encoded)
        )
    }

    @Test
    fun `Altes Protokoll mit Tier-Charakter mappt Persoenlichkeit`() {
        // v0.15.0: farbe.shape.ears.eyes.mouth.acc.c<ordinal>
        // c3 war Fuchs -> heute Frech; die Ohren bleiben die
        // konfigurierten (hier Hörnchen, keine Fuchsohren).
        val old = "4294943824.0.3.0.0.1.c3"
        val figure = Protocol.decodeFigure(old)
        assertEquals(Ears.HORNS, figure?.ears)
        assertEquals(
            setOf(Accessory.BOW), figure?.accessories
        )
        assertEquals(
            Personality.FRECH, Protocol.decodePersonality(old)
        )
        // Alle alten Ordinals mappen der Reihe nach.
        val expected = listOf(
            Personality.FROEHLICH, Personality.SCHUECHTERN,
            Personality.NEUGIERIG, Personality.FRECH,
            Personality.RUHIG, Personality.ALBERN,
            Personality.VERTRAEUMT, Personality.MUTIG
        )
        for ((ordinal, personality) in expected.withIndex()) {
            assertEquals(
                personality,
                Protocol.decodePersonality(
                    "4294943824.0.1.0.0.1.c$ordinal"
                )
            )
        }
    }

    @Test
    fun `Protokoll ohne oder mit kaputtem Feld faellt auf Standard`() {
        // Format vor v0.15.0: farbe.shape.ears.eyes.mouth.acc
        val decoded = Protocol.decodeFigure(
            "4294943824.0.1.0.0.1"
        )
        assertEquals(Ears.POINTY, decoded?.ears)
        assertEquals(
            setOf(Accessory.BOW), decoded?.accessories
        )
        assertEquals(
            Personality.DEFAULT,
            Protocol.decodePersonality("4294943824.0.1.0.0.1")
        )
        // Kaputte Felder: kein Absturz, Standard.
        assertEquals(
            Personality.DEFAULT,
            Protocol.decodePersonality("4294943824.0.1.0.0.1.c99")
        )
        assertEquals(
            Personality.DEFAULT,
            Protocol.decodePersonality("4294943824.0.1.0.0.1.p99")
        )
        assertEquals(
            Personality.DEFAULT,
            Protocol.decodePersonality("4294943824.0.1.0.0.1.px")
        )
    }

    @Test
    fun `Hello und Lobby tragen Persoenlichkeit und Gestalt getrennt`() {
        val figure = FigureConfig(
            ears = Ears.ANTENNA,
            accessories = setOf(Accessory.FLOWER)
        )
        val hello = Protocol.decode(
            Protocol.encode(
                Protocol.Message.Hello(
                    name = "Simon",
                    figure = figure,
                    personality = Personality.MUTIG
                )
            )
        ) as Protocol.Message.Hello
        assertEquals(figure, hello.figure)
        assertEquals(Personality.MUTIG, hello.personality)

        val lobby = Protocol.decode(
            Protocol.encode(
                Protocol.Message.Lobby(
                    roundSeconds = 90,
                    botCount = 0,
                    players = listOf(
                        Protocol.NetPlayer(
                            id = 1, name = "Simon",
                            figure = figure,
                            isBot = false, isHost = true,
                            personality = Personality.SCHUECHTERN
                        )
                    )
                )
            )
        ) as Protocol.Message.Lobby
        assertEquals(figure, lobby.players.single().figure)
        assertEquals(
            Personality.SCHUECHTERN,
            lobby.players.single().personality
        )
    }
}
