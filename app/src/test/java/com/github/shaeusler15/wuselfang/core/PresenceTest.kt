package com.github.shaeusler15.wuselfang.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Online-Wusel (v0.16.0): Presence-Protokoll + Buchführung.
 * Fremde/kaputte Pakete, eigene ID, Timeout, BYE, Deckel.
 */
class PresenceTest {

    private val figure = FigureConfig(
        bodyColorArgb = 0xFF6EC6E8,
        bodyShape = BodyShape.PEAR,
        ears = Ears.HORNS,
        eyes = Eyes.STARS,
        mouth = Mouth.GRIN,
        accessories = setOf(Accessory.PARTY_HAT, Accessory.GLASSES)
    )

    private fun self(
        name: String = "Mia",
        status: PresenceStatus = PresenceStatus.HOME
    ) = PresenceSelf(
        name, figure, "0.16.0", status,
        personality = Personality.FRECH
    )

    private fun decode(
        bytes: ByteArray,
        own: String = "eigene-id-1234",
        now: Long = 10_000L
    ) = PresenceProtocol.decode(
        bytes, bytes.size, own, now, "192.168.1.42"
    )

    @Test
    fun `Hello Roundtrip mit Figur Status und Sonderzeichen`() {
        val bytes = PresenceProtocol.encodeHello(
            "fremde-id-5678",
            self("M|ia; 🐾\n", PresenceStatus.LOBBY)
        )
        val packet = decode(bytes)
        assertNotNull(packet)
        packet!!
        assertFalse(packet.isBye)
        assertEquals("fremde-id-5678", packet.peer.sessionId)
        // Steuerzeichen raus, Rest bleibt.
        assertEquals("M|ia; 🐾", packet.peer.name)
        // Aussehen wie konfiguriert, Persönlichkeit getrennt.
        assertEquals(figure, packet.peer.figure)
        assertEquals(Personality.FRECH, packet.peer.personality)
        assertEquals("0.16.0", packet.peer.version)
        assertEquals(PresenceStatus.LOBBY, packet.peer.status)
        assertEquals("192.168.1.42", packet.peer.address)
        assertEquals(10_000L, packet.peer.firstSeenMs)
        assertEquals(10_000L, packet.peer.lastSeenMs)
    }

    @Test
    fun `Alle Status-Werte ueberleben den Draht`() {
        for (status in PresenceStatus.entries) {
            val packet = decode(
                PresenceProtocol.encodeHello(
                    "fremde-id-5678", self(status = status)
                )
            )
            assertEquals(status, packet!!.peer.status)
        }
        // Unbekannter Status fällt freundlich auf Home zurück.
        val raw = String(
            PresenceProtocol.encodeHello("fremde-id-5678", self()),
            Charsets.UTF_8
        ).replace("|home", "|irgendwas")
        assertEquals(
            PresenceStatus.HOME,
            decode(raw.toByteArray(Charsets.UTF_8))!!.peer.status
        )
    }

    @Test
    fun `Bye wird erkannt`() {
        val packet = decode(
            PresenceProtocol.encodeBye("fremde-id-5678", self())
        )
        assertTrue(packet!!.isBye)
    }

    @Test
    fun `Eigene Session-ID wird gefiltert`() {
        val bytes = PresenceProtocol.encodeHello(
            "eigene-id-1234", self()
        )
        assertNull(decode(bytes))
    }

    @Test
    fun `Fremde und kaputte Pakete fliegen raus`() {
        val good = String(
            PresenceProtocol.encodeHello("fremde-id-5678", self()),
            Charsets.UTF_8
        )
        val cases = listOf(
            "",
            "Hallo WLAN!",
            "WUSELFANG|1|HELLO|fremde-id-5678|x|y|z|home",
            good.replace("WUSELPRESENCE", "FREMD"),
            good.replace("|1|HELLO|", "|x|HELLO|"),
            good.replace("|1|HELLO|", "|0|HELLO|"),
            good.replace("|HELLO|", "|WINK|"),
            // Session-ID zu kurz / mit Sonderzeichen.
            good.replace("fremde-id-5678", "kurz"),
            good.replace("fremde-id-5678", "mit|pipe-12345"),
            // Kaputtes Base64 im Namen.
            good.replace("|TWlh|", "|!!!nicht-b64!!!|"),
            // Figur unlesbar.
            good.replace(
                Regex("\\|[^|]*\\|[^|]*\\|home$"),
                "|kaputt|kaputt|home"
            ),
            // Zu wenige Felder.
            "WUSELPRESENCE|1|HELLO|fremde-id-5678"
        )
        for (case in cases) {
            assertNull(
                "muss verworfen werden: $case",
                decode(case.toByteArray(Charsets.UTF_8))
            )
        }
        // Zu groß ist nie von uns.
        val huge = ByteArray(PresenceProtocol.MAX_PACKET_BYTES + 1) {
            'A'.code.toByte()
        }
        assertNull(
            PresenceProtocol.decode(
                huge, huge.size, "eigene-id-1234", 0L
            )
        )
        // Länge lügt (größer als Puffer).
        assertNull(
            PresenceProtocol.decode(
                good.toByteArray(Charsets.UTF_8),
                good.length + 100, "eigene-id-1234", 0L
            )
        )
        // Zufalls-Bytes.
        assertNull(decode(byteArrayOf(0, 1, 2, 3, -1, -2, 42)))
    }

    @Test
    fun `Name wird gesaeubert und gedeckelt`() {
        assertEquals("Wusel", PresenceProtocol.sanitizeName(""))
        assertEquals("Wusel", PresenceProtocol.sanitizeName("  \n\t "))
        assertEquals(
            "Anna", PresenceProtocol.sanitizeName("  Anna  ")
        )
        assertEquals(
            16, PresenceProtocol.sanitizeName("A".repeat(40)).length
        )
    }

    @Test
    fun `Sende-Intervall um vier Sekunden mit Jitter`() {
        for (id in listOf("aaaaaaaa", "bbbbbbbb", "12345678")) {
            val interval = PresenceProtocol.sendIntervalMs(id)
            assertTrue(interval in 3_500L..4_500L)
            // Deterministisch pro ID.
            assertEquals(interval, PresenceProtocol.sendIntervalMs(id))
        }
        assertEquals(4_000L, PresenceProtocol.SEND_INTERVAL_MS)
        assertEquals(12_000L, PresenceProtocol.TIMEOUT_MS)
        assertEquals(47822, PresenceProtocol.PORT)
    }

    @Test
    fun `Registry traegt ein aktualisiert und bye entfernt`() {
        val registry = PresenceRegistry("eigene-id-1234")
        val hello = decode(
            PresenceProtocol.encodeHello("fremde-id-5678", self()),
            now = 1_000L
        )!!
        assertTrue(registry.onPacket(hello, 1_000L))
        assertEquals(1, registry.snapshot(1_000L).size)

        // Gleicher Ruf später: kein sichtbarer Wechsel, aber
        // Lebenszeichen frisch, erster Auftritt bleibt.
        val again = decode(
            PresenceProtocol.encodeHello("fremde-id-5678", self()),
            now = 5_000L
        )!!
        assertFalse(registry.onPacket(again, 5_000L))
        val peer = registry.snapshot(5_000L).single()
        assertEquals(1_000L, peer.firstSeenMs)
        assertEquals(5_000L, peer.lastSeenMs)

        // Statuswechsel ist ein sichtbarer Wechsel.
        val lobby = decode(
            PresenceProtocol.encodeHello(
                "fremde-id-5678",
                self(status = PresenceStatus.LOBBY)
            ),
            now = 6_000L
        )!!
        assertTrue(registry.onPacket(lobby, 6_000L))
        assertEquals(
            PresenceStatus.LOBBY,
            registry.snapshot(6_000L).single().status
        )

        // BYE entfernt sofort.
        val bye = decode(
            PresenceProtocol.encodeBye("fremde-id-5678", self()),
            now = 7_000L
        )!!
        assertTrue(registry.onPacket(bye, 7_000L))
        assertTrue(registry.snapshot(7_000L).isEmpty())
        // Zweites BYE: nichts mehr zu tun.
        assertFalse(registry.onPacket(bye, 7_100L))
    }

    @Test
    fun `Registry Timeout nach zwoelf Sekunden`() {
        val registry = PresenceRegistry("eigene-id-1234")
        val hello = decode(
            PresenceProtocol.encodeHello("fremde-id-5678", self()),
            now = 0L
        )!!
        registry.onPacket(hello, 0L)
        assertEquals(1, registry.snapshot(11_999L).size)
        assertTrue(registry.snapshot(12_000L).isEmpty())
        assertTrue(registry.prune(12_000L))
        assertFalse(registry.prune(13_000L))
    }

    @Test
    fun `Registry deckelt Fake-Flut und filtert eigene ID`() {
        val registry = PresenceRegistry(
            "eigene-id-1234", maxPeers = 3
        )
        for (i in 0 until 10) {
            val packet = decode(
                PresenceProtocol.encodeHello(
                    "fremde-id-$i-xxxx", self("Wusel$i")
                ),
                now = i.toLong()
            )!!
            registry.onPacket(packet, i.toLong())
        }
        assertEquals(3, registry.snapshot(100L).size)
        // Bekannte dürfen weiter aktualisieren.
        val known = decode(
            PresenceProtocol.encodeHello(
                "fremde-id-0-xxxx",
                self("Neu", PresenceStatus.PLAYING)
            ),
            now = 200L
        )!!
        assertTrue(registry.onPacket(known, 200L))
        assertEquals(3, registry.snapshot(200L).size)
    }

    @Test
    fun `Ein- und Ausblenden ist sanft`() {
        val peer = PresencePeer(
            sessionId = "fremde-id-5678",
            name = "Mia",
            figure = figure,
            version = "0.16.0",
            status = PresenceStatus.HOME,
            firstSeenMs = 1_000L,
            lastSeenMs = 1_000L
        )
        // Frisch aufgetaucht: noch durchsichtig, dann voll da.
        assertEquals(
            0f, PresenceProtocol.freshnessAlpha(peer, 1_000L), 0.01f
        )
        assertEquals(
            1f, PresenceProtocol.freshnessAlpha(peer, 2_000L), 0.01f
        )
        // Kurz vor Timeout: halb weg.
        val late = peer.copy(lastSeenMs = 1_000L)
        val alpha = PresenceProtocol.freshnessAlpha(
            late, 1_000L + 10_500L
        )
        assertTrue(alpha in 0.4f..0.6f)
        // Nach Timeout: weg.
        assertEquals(
            0f,
            PresenceProtocol.freshnessAlpha(late, 13_000L),
            0.01f
        )
    }

    @Test
    fun `Altes Paket mit Tier-Charakter mappt auf Persoenlichkeit`() {
        // v0.15.0-Paket: Figur-Feld endet auf ".c3" (Fuchs).
        // Heute: Persönlichkeit Frech, Aussehen unverändert
        // die konfigurierte Gestalt (Hörnchen bleiben).
        val current = String(
            PresenceProtocol.encodeHello("fremde-id-5678", self()),
            Charsets.UTF_8
        )
        assertTrue(current.contains(".p3|"))
        val legacy = current.replace(".p3|", ".c3|")
        val packet = decode(legacy.toByteArray(Charsets.UTF_8))!!
        assertEquals(figure, packet.peer.figure)
        assertEquals(Ears.HORNS, packet.peer.figure.ears)
        assertEquals(Personality.FRECH, packet.peer.personality)
        // Ganz altes Paket ohne Feld: Standard-Persönlichkeit.
        val ancient = current.replace(".p3|", "|")
        val oldPacket = decode(ancient.toByteArray(Charsets.UTF_8))!!
        assertEquals(figure, oldPacket.peer.figure)
        assertEquals(
            Personality.DEFAULT, oldPacket.peer.personality
        )
    }

    @Test
    fun `Session-ID aus Bytes ist gueltig`() {
        val id = PresenceProtocol.sessionIdFromBytes(
            byteArrayOf(0x0A, 0x1B, 0x2C, 0x3D, 0x4E, 0x5F)
        )
        assertEquals("0a1b2c3d4e5f", id)
        assertTrue(PresenceProtocol.isValidSessionId(id))
        assertFalse(PresenceProtocol.isValidSessionId("zu kurz"))
        assertFalse(PresenceProtocol.isValidSessionId(null))
    }
}
