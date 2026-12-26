package com.github.shaeusler15.wuselfang.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * v0.13.0: Soundpakete – echte Kinderstimmen (CC0-Clips),
 * synthetisierte Kinderstimmen (Formant), Klassisch,
 * Tierisch. Auswahl persistiert über den Namen.
 */
class SoundPackTest {

    @Test
    fun `Standard ist echte Kinderstimmen und Auswahl bleibt`() {
        assertEquals(SoundPack.REAL_KIDS, SoundPack.DEFAULT)
        assertEquals(
            SoundPack.REAL_KIDS, FeedbackSettings().soundPack
        )
        SoundPack.entries.forEach { pack ->
            assertEquals(pack, SoundPack.fromStored(pack.name))
        }
        // Kaputt/fehlend = Standard statt Crash.
        assertEquals(SoundPack.DEFAULT, SoundPack.fromStored(null))
        assertEquals(SoundPack.DEFAULT, SoundPack.fromStored("quatsch"))
    }

    @Test
    fun `Jedes Paket hat alle Ereignisse und 12 Fang-Sounds`() {
        SoundPack.entries.forEach { pack ->
            SoundId.entries.forEach { id ->
                val def = eventSound(id, pack)
                assertTrue(
                    "$pack/$id Noten", def.notes.isNotEmpty()
                )
                assertTrue(
                    "$pack/$id Dauer ${def.durationSeconds}",
                    def.durationSeconds in 0.03..1.8
                )
                assertTrue(
                    "$pack/$id Rate-Limit",
                    def.minIntervalSeconds in 0.05..1.0
                )
            }
            val catches = (0..11).map { catchEffectSound(it, pack) }
            assertEquals(12, catches.size)
            // Jeder Effekt klingt anders.
            val signatures = catches.map { def ->
                def.notes.map {
                    listOf(
                        it.freqHz, it.startSeconds,
                        it.waveform.ordinal.toDouble(), it.freqEndHz
                    )
                }
            }
            assertEquals(12, signatures.toSet().size)
        }
    }

    @Test
    fun `Kinderstimmen sind Stimme statt Piepton`() {
        // Hui/Wow/Hihihi: Formant-Noten mit Vokal, Kinder-
        // Grundton, Glissando statt festem Piepton.
        val giggle = eventSound(SoundId.GIGGLE, SoundPack.KIDS_VOICE)
        assertTrue(giggle.notes.all {
            it.waveform == Waveform.VOICE && it.vowel != null
        })
        assertTrue(giggle.notes.size >= 3)
        val dash = eventSound(SoundId.DASH, SoundPack.KIDS_VOICE)
        assertTrue(dash.notes.any {
            it.waveform == Waveform.VOICE &&
                it.freqEndHz > it.freqHz * 1.5
        })
        // Klassisch bleibt unverändert der alte Sound.
        assertEquals(
            EVENT_SOUNDS.getValue(SoundId.GIGGLE),
            eventSound(SoundId.GIGGLE, SoundPack.CLASSIC)
        )
        assertNotEquals(
            eventSound(SoundId.CHEER, SoundPack.CLASSIC),
            eventSound(SoundId.CHEER, SoundPack.KIDS_VOICE)
        )
        // Ticken bleibt in jedem Paket leise (Raum-Tauglichkeit).
        SoundPack.entries.forEach { pack ->
            assertTrue(
                eventSound(SoundId.BOMB_TICK, pack)
                    .notes.all { it.volume <= 0.2 }
            )
            assertTrue(
                eventSound(SoundId.TIME_TICK, pack)
                    .notes.all { it.volume <= 0.2 }
            )
        }
    }

    @Test
    fun `Echte Clips existieren und sind kurz`() {
        // Alle referenzierten Clips sind eingebettet.
        SoundId.entries.forEach { id ->
            realKidClipFor(id)?.let { clip ->
                assertTrue(clip, clip in RealKidClips.NAMES)
            }
        }
        REAL_KID_CATCH_CLIPS.forEach { clip ->
            assertTrue(clip, clip in RealKidClips.NAMES)
        }
        assertEquals(12, REAL_KID_CATCH_CLIPS.size)
        // Base64-Größe im Rahmen (APK): zusammen < 90 KB Text.
        val totalChars = RealKidClips.CLIPS.values.sumOf { it.length }
        assertTrue("Clips $totalChars Zeichen", totalChars < 90_000)
        // Kern-Reaktionen sind echte Aufnahmen.
        assertEquals("kid_jubel", realKidClipFor(SoundId.CHEER))
        assertEquals("kid_hihihi", realKidClipFor(SoundId.GIGGLE))
        assertEquals("kid_hui", realKidClipFor(SoundId.DASH))
    }
    @Test
    fun `Naschen ist in allen Paketen weich und selten v0161`() {
        // Simon: Futter sammeln klang aggressiv. Naschen darf
        // in keinem Paket laut/hoch/haeufig sein (Raum!).
        SoundPack.entries.forEach { pack ->
            val def = eventSound(SoundId.SNACK, pack)
            assertTrue("$pack Intervall", def.minIntervalSeconds >= 0.18)
            assertTrue(
                "$pack Lautstaerke",
                def.notes.all { it.volume <= 0.45 }
            )
            assertTrue(
                "$pack Hoehe",
                def.notes.all { it.freqHz <= 650.0 }
            )
        }
    }

    @Test
    fun `Versteinern Sound in allen Paketen weich`() {
        SoundPack.entries.forEach { pack ->
            val def = eventSound(SoundId.FROZEN, pack)
            assertTrue("$pack Noten", def.notes.isNotEmpty())
            assertTrue(
                "$pack nicht aggressiv",
                def.notes.all { it.volume <= 0.6 }
            )
            assertTrue(
                "$pack Rate-Limit",
                def.minIntervalSeconds >= 0.3
            )
            assertTrue(
                "$pack Dauer",
                def.durationSeconds in 0.3..1.0
            )
        }
        // Kein echter Clip nötig: Synth-Stimme darunter.
        assertEquals(null, realKidClipFor(SoundId.FROZEN))
    }
}
