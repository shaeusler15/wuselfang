package com.github.shaeusler15.wuselfang.core

/**
 * Ping-/Verbindungsanzeige (Simon, 2026-12-26): Beim
 * Spielen weit weg vom WLAN-Repeater laggt es manchmal –
 * man soll sehen, wie stabil/schnell die Verbindung ist.
 *
 * Gemessen wird über die Spielverbindung selbst
 * (Client -> Host -> Client, einmal pro Sekunde), kein
 * ICMP. Der Client zeigt seine eigene Laufzeit, der Host
 * die des langsamsten Clients (der bestimmt, wie zäh es
 * sich für alle anfühlt). Reine Logik, per Unit-Test
 * prüfbar; Anzeige in der HUD-Pille.
 */
object PingLogic {
    /** Ping-Takt des Clients in Millisekunden. */
    const val INTERVAL_MS = 1_000L

    /**
     * Ab so viel Stille ohne Pong gilt die Anzeige als
     * veraltet (rot), auch wenn der letzte Wert gut war.
     */
    const val STALE_MS = 3_500L

    /** Grün bis hierhin (LAN, nah am Repeater). */
    const val GREEN_MAX_MS = 60

    /** Gelb bis hierhin, darüber rot (spürbares Lag). */
    const val YELLOW_MAX_MS = 150

    enum class Quality { UNKNOWN, GOOD, OK, BAD }

    /**
     * Ampel für einen Ping-Wert. [ageMs] = wie alt die
     * letzte Messung ist; zu alt oder kein Wert = UNKNOWN
     * bzw. BAD, wenn schon mal gemessen wurde und es
     * jetzt still ist (Verbindung hängt).
     */
    fun quality(pingMs: Int?, ageMs: Long): Quality = when {
        pingMs == null -> Quality.UNKNOWN
        ageMs > STALE_MS -> Quality.BAD
        pingMs <= GREEN_MAX_MS -> Quality.GOOD
        pingMs <= YELLOW_MAX_MS -> Quality.OK
        else -> Quality.BAD
    }

    /** Ampel-Punkt für die Anzeige. */
    fun dot(quality: Quality): String = when (quality) {
        Quality.GOOD -> "🟢"
        Quality.OK -> "🟡"
        Quality.BAD -> "🔴"
        Quality.UNKNOWN -> "⚪"
    }

    /**
     * Anzeige-Text der Pille, z. B. „🟢 24 ms“. Ohne
     * Messung (alter Host/Client) nur „⚪ – ms“, damit
     * klar ist: noch keine Daten, nicht „alles gut“.
     */
    fun label(pingMs: Int?, ageMs: Long): String {
        val q = quality(pingMs, ageMs)
        return if (pingMs == null) {
            "${dot(q)} – ms"
        } else {
            "${dot(q)} $pingMs ms"
        }
    }

    /**
     * Messwert glätten (EMA), damit die Zahl nicht bei
     * jedem Ping springt: neuer Wert zählt 40 %.
     * Erster Wert zählt voll. Ergebnis 1..9999 ms.
     */
    fun smooth(previousMs: Int?, measuredMs: Long): Int {
        val measured = measuredMs.coerceIn(1L, 9_999L).toInt()
        if (previousMs == null) return measured
        val blended = previousMs * 0.6 + measured * 0.4
        return blended.toInt().coerceIn(1, 9_999)
    }

    /**
     * Host-Anzeige: langsamster (größter) Ping aller
     * Clients mit frischer Messung; null, wenn keiner
     * (allein mit Bots / alte Clients ohne Ping).
     */
    fun worstOf(clientPingsMs: Collection<Int?>): Int? =
        clientPingsMs.filterNotNull().maxOrNull()
}

/**
 * Deckkraft anderer Wusel in der Arena (Simon,
 * 2026-12-26): Der eigene Wusel bleibt normal deckend,
 * alle anderen etwas durchscheinender, damit man den
 * eigenen nicht aus den Augen verliert. Kein weißer
 * Ring, kein „Das bist du“-Moment (beides abgelehnt).
 * Nur auf dem eigenen Handy (reine Anzeige), Namen und
 * Rollen-Zeichen bleiben voll deckend lesbar.
 */
object OwnWuselVisibility {
    /** Eigener Wusel: normale Deckkraft. */
    const val OWN_ALPHA = 1f

    /** Andere Wusel: etwas niedriger, noch klar erkennbar. */
    const val OTHER_ALPHA = 0.78f

    fun alphaFor(isOwn: Boolean): Float =
        if (isOwn) OWN_ALPHA else OTHER_ALPHA
}
