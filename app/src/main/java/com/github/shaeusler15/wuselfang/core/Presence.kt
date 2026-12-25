package com.github.shaeusler15.wuselfang.core

import com.github.shaeusler15.wuselfang.net.Protocol
import java.util.Base64

/**
 * Online-Wusel auf Home (v0.16.0): „Online“ heißt hier nur
 * „App geöffnet im gleichen WLAN“ – kein Server, kein Konto,
 * nichts geht ins Internet. Geräte rufen alle paar Sekunden
 * per UDP-Broadcast im lokalen Netz „Ich bin da!“ mit Name,
 * Wusel-Aussehen (wie konfiguriert), Persönlichkeit (nur
 * Verhalten), Version und Status; wer länger als
 * [PresenceProtocol.TIMEOUT_MS] nichts hört, lässt den Wusel
 * sanft verschwinden. Abschaltbar in den Einstellungen
 * (Standard an), nur im Vordergrund, Akku-schonend.
 *
 * Diese Datei ist reines Kotlin (Protokoll + Buchführung),
 * damit alles ohne Android unit-testbar ist. Das eigentliche
 * Senden/Empfangen macht net/PresenceService.kt auf einem
 * eigenen Thread (nie auf dem Main-Thread).
 *
 * Drahtformat (eine Zeile, Felder mit „|“ getrennt):
 * `WUSELPRESENCE|1|HELLO|<sessionId>|<name-b64>|<figur>|<version-b64>|<status>`
 * bzw. `…|BYE|…` beim sauberen Verlassen. Die Figur nutzt
 * [Protocol.encodeFigure] wie im Spiel-Protokoll, der Name
 * ist Base64url, damit Sonderzeichen nichts kaputt machen.
 * Fremde/kaputte Pakete werden still verworfen.
 */

/** Wo sich ein Wusel gerade aufhält (für Anzeige + Dialog). */
enum class PresenceStatus(val wire: String, val label: String) {
    HOME("home", "ist auf dem Startbildschirm 🏠"),
    LOBBY("lobby", "wartet in einer Lobby 🎉"),
    PLAYING("spielt", "spielt gerade 🏃");

    companion object {
        fun fromWire(text: String?): PresenceStatus =
            entries.firstOrNull { it.wire == text } ?: HOME
    }
}

/** Was ein Gerät über sich selbst ankündigt. */
data class PresenceSelf(
    val name: String,
    val figure: FigureConfig,
    val version: String,
    val status: PresenceStatus,
    /** Persönlichkeit: nur Verhalten, nie Aussehen. */
    val personality: Personality = Personality.DEFAULT
)

/** Ein anderer Wusel im gleichen WLAN. */
data class PresencePeer(
    /** Zufällige ID pro App-Start (eigenes Gerät filtern). */
    val sessionId: String,
    val name: String,
    /** Aussehen, wie vom Spieler konfiguriert. */
    val figure: FigureConfig,
    val version: String,
    val status: PresenceStatus,
    /** Persönlichkeit: nur Verhalten, nie Aussehen. */
    val personality: Personality = Personality.DEFAULT,
    /** Absender-IP aus dem UDP-Paket (nicht aus dem Inhalt). */
    val address: String? = null,
    /** Wann er zum ersten Mal auftauchte (Einblenden). */
    val firstSeenMs: Long = 0L,
    /** Letztes Lebenszeichen (Timeout + Ausblenden). */
    val lastSeenMs: Long = 0L
)

/** Ein gelesenes Presence-Paket (HELLO oder BYE). */
data class PresencePacket(
    val peer: PresencePeer,
    val isBye: Boolean
)

object PresenceProtocol {

    /** UDP-Port für die Anwesenheits-Rufe (Spiel: 47821). */
    const val PORT = 47822

    /** Protokoll-Version auf dem Draht. */
    const val VERSION = 1

    /** Erkennungs-Wort: fremde Pakete fallen sofort raus. */
    const val MAGIC = "WUSELPRESENCE"

    /** Ruf-Intervall: alle ~4 s (plus kleiner Jitter). */
    const val SEND_INTERVAL_MS = 4_000L

    /** Nach ~12 s Stille verschwindet ein Wusel sanft. */
    const val TIMEOUT_MS = 12_000L

    /** Größere Pakete sind nie von uns (Missbrauchs-Schutz). */
    const val MAX_PACKET_BYTES = 1_024

    /** Mehr Wusel merken wir uns nicht (Anzeige deckelt früher). */
    const val MAX_PEERS = 24

    /** Einblenden nach dem Auftauchen. */
    const val FADE_IN_MS = 600L

    /** Ausblenden in den letzten Sekunden vor dem Timeout. */
    const val FADE_OUT_MS = 3_000L

    private val SESSION_ID_PATTERN = Regex("[A-Za-z0-9_-]{8,64}")

    fun isValidSessionId(id: String?): Boolean =
        id != null && SESSION_ID_PATTERN.matches(id)

    /**
     * Session-ID aus Zufalls-Bytes (Hex). Der Service nutzt
     * SecureRandom; pro App-Start neu, damit man niemanden
     * über Starts hinweg wiedererkennen kann.
     */
    fun sessionIdFromBytes(bytes: ByteArray): String =
        bytes.joinToString("") { "%02x".format(it) }

    /**
     * Sende-Intervall mit festem Jitter aus der Session-ID
     * (±500 ms), damit viele Geräte nicht im Gleichtakt rufen
     * und sich gegenseitig die Pakete zerschießen.
     */
    fun sendIntervalMs(sessionId: String): Long {
        val jitter = (sessionId.hashCode() and 0x7fffffff) % 1_001 - 500
        return SEND_INTERVAL_MS + jitter
    }

    /** HELLO-Paket bauen (UTF-8-Bytes für den UDP-Versand). */
    fun encodeHello(sessionId: String, self: PresenceSelf): ByteArray =
        encode(sessionId, self, bye = false)

    /** BYE-Paket bauen (App geht in den Hintergrund/aus). */
    fun encodeBye(sessionId: String, self: PresenceSelf): ByteArray =
        encode(sessionId, self, bye = true)

    private fun encode(
        sessionId: String,
        self: PresenceSelf,
        bye: Boolean
    ): ByteArray {
        val line = listOf(
            MAGIC,
            VERSION.toString(),
            if (bye) "BYE" else "HELLO",
            sessionId,
            b64(sanitizeName(self.name)),
            Protocol.encodeFigure(self.figure, self.personality),
            b64(self.version.take(24)),
            self.status.wire
        ).joinToString("|")
        return line.toByteArray(Charsets.UTF_8)
    }

    /**
     * Paket lesen. Rückgabe null bei allem, was nicht sauber
     * von einer anderen Wuselfang-App kommt: fremdes Magic,
     * kaputte Felder, zu groß, eigene Session-ID (das eigene
     * Broadcast-Echo) oder unlesbares Base64. Nie Absturz.
     */
    fun decode(
        bytes: ByteArray,
        length: Int,
        ownSessionId: String,
        nowMs: Long,
        sourceAddress: String? = null
    ): PresencePacket? {
        if (length <= 0 || length > MAX_PACKET_BYTES ||
            length > bytes.size
        ) {
            return null
        }
        val line = try {
            String(bytes, 0, length, Charsets.UTF_8)
        } catch (e: Exception) {
            return null
        }
        val parts = line.trim().split("|")
        if (parts.size < 8) return null
        if (parts[0] != MAGIC) return null
        // Zukunfts-Versionen mit gleichen Feldern lesen wir
        // weiter; Unsinn (0/negativ/Text) fliegt raus.
        val version = parts[1].toIntOrNull() ?: return null
        if (version < 1) return null
        val isBye = when (parts[2]) {
            "HELLO" -> false
            "BYE" -> true
            else -> return null
        }
        val sessionId = parts[3]
        if (!isValidSessionId(sessionId)) return null
        if (sessionId == ownSessionId) return null
        val name = unb64(parts[4]) ?: return null
        val figure = Protocol.decodeFigure(parts[5]) ?: return null
        val appVersion = unb64(parts[6]) ?: return null
        return PresencePacket(
            peer = PresencePeer(
                sessionId = sessionId,
                name = sanitizeName(name),
                figure = figure,
                version = appVersion.take(24),
                status = PresenceStatus.fromWire(parts[7]),
                // Alt-Pakete mit "c<ordinal>" (Tier-Charakter)
                // mappen auf die Persönlichkeit; Aussehen
                // bleibt die konfigurierte Gestalt.
                personality = Protocol.decodePersonality(parts[5]),
                address = sourceAddress,
                firstSeenMs = nowMs,
                lastSeenMs = nowMs
            ),
            isBye = isBye
        )
    }

    /**
     * Namen für die Anzeige säubern: Steuerzeichen raus,
     * kürzen, leer = „Wusel“ (wie sonst in der App).
     */
    fun sanitizeName(raw: String): String {
        val cleaned = raw
            .filter { !it.isISOControl() }
            .trim()
            .take(16)
            .trim()
        return cleaned.ifBlank { "Wusel" }
    }

    /**
     * Sichtbarkeit 0..1 für sanftes Ein-/Ausblenden: frisch
     * aufgetaucht blendet ein, kurz vor dem Timeout aus.
     * Nach dem Timeout ist der Wusel weg (0).
     */
    fun freshnessAlpha(peer: PresencePeer, nowMs: Long): Float {
        val age = nowMs - peer.lastSeenMs
        if (age >= TIMEOUT_MS) return 0f
        val fadeIn = if (FADE_IN_MS <= 0) {
            1f
        } else {
            ((nowMs - peer.firstSeenMs).toFloat() / FADE_IN_MS)
                .coerceIn(0f, 1f)
        }
        val fadeOut = if (age <= TIMEOUT_MS - FADE_OUT_MS) {
            1f
        } else {
            ((TIMEOUT_MS - age).toFloat() / FADE_OUT_MS)
                .coerceIn(0f, 1f)
        }
        return minOf(fadeIn, fadeOut)
    }

    private fun b64(text: String): String =
        Base64.getUrlEncoder().withoutPadding()
            .encodeToString(text.toByteArray(Charsets.UTF_8))

    private fun unb64(text: String): String? = try {
        String(Base64.getUrlDecoder().decode(text), Charsets.UTF_8)
    } catch (e: Exception) {
        null
    }
}

/**
 * Buchführung der gesehenen Wusel: HELLO trägt ein/aktualisiert
 * (erster Auftritt bleibt fürs Einblenden), BYE entfernt sofort,
 * [prune] räumt nach dem Timeout auf. Gedeckelt auf
 * [PresenceProtocol.MAX_PEERS], damit ein fremdes Gerät das
 * WLAN nicht mit Fake-Wuseln fluten kann.
 */
class PresenceRegistry(
    private val ownSessionId: String,
    private val timeoutMs: Long = PresenceProtocol.TIMEOUT_MS,
    private val maxPeers: Int = PresenceProtocol.MAX_PEERS
) {
    private val peers = LinkedHashMap<String, PresencePeer>()

    /** Paket verarbeiten; true = Liste hat sich geändert. */
    fun onPacket(packet: PresencePacket, nowMs: Long): Boolean {
        val incoming = packet.peer
        if (incoming.sessionId == ownSessionId) return false
        if (packet.isBye) {
            return peers.remove(incoming.sessionId) != null
        }
        val existing = peers[incoming.sessionId]
        if (existing == null && peers.size >= maxPeers) {
            return false
        }
        val updated = incoming.copy(
            firstSeenMs = existing?.firstSeenMs ?: nowMs,
            lastSeenMs = nowMs
        )
        val changed = existing == null ||
            existing.name != updated.name ||
            existing.figure != updated.figure ||
            existing.personality != updated.personality ||
            existing.version != updated.version ||
            existing.status != updated.status ||
            existing.address != updated.address
        peers[incoming.sessionId] = updated
        return changed
    }

    /** Abgelaufene Wusel entfernen; true = etwas entfernt. */
    fun prune(nowMs: Long): Boolean {
        val expired = peers.values
            .filter { nowMs - it.lastSeenMs >= timeoutMs }
            .map { it.sessionId }
        expired.forEach { peers.remove(it) }
        return expired.isNotEmpty()
    }

    fun clear() {
        peers.clear()
    }

    /**
     * Aktuelle Wusel, stabil sortiert (wer zuerst da war,
     * bleibt vorne – die Bühne springt nicht bei jedem Ruf).
     * Abgelaufene sind schon gefiltert, auch ohne [prune].
     */
    fun snapshot(nowMs: Long): List<PresencePeer> =
        peers.values
            .filter { nowMs - it.lastSeenMs < timeoutMs }
            .sortedWith(
                compareBy<PresencePeer> { it.firstSeenMs }
                    .thenBy { it.sessionId }
            )
}
