package com.github.shaeusler15.wuselfang.core

/**
 * Sitzungs-Erkennung + Sitzungs-Rangliste (Simons Wunsch,
 * 2026-12-24): Spielen Menschen gemeinsam per WLAN, erkennt
 * die App automatisch eine Spiel-Sitzung und fasst alle
 * Runden darin zusammen – nur das Wesentliche, nicht
 * überladen. Bot-Training allein startet keine Sitzung
 * (Sitzung = gemeinsam mit echten Menschen).
 */
data class SessionPlayerTotals(
    val name: String,
    val points: Int = 0,
    val wins: Int = 0,
    val catches: Int = 0,
    val snacks: Int = 0,
    val rounds: Int = 0
)

data class SessionState(
    val startedAtMillis: Long = 0,
    val lastRoundAtMillis: Long = 0,
    val rounds: Int = 0,
    val players: Map<String, SessionPlayerTotals> = emptyMap(),
    /** Letzte Runde, deren Abschluss-Karte weggeklickt wurde. */
    val summaryDismissedForLastRound: Long = 0
) {
    val active: Boolean get() = rounds > 0

    fun durationMinutes(nowMillis: Long): Int =
        if (!active) {
            0
        } else {
            ((nowMillis - startedAtMillis) / 60_000L)
                .toInt().coerceAtLeast(1)
        }

    /** Rangliste: Punkte, dann Siege. */
    fun ranking(): List<SessionPlayerTotals> =
        players.values.sortedWith(
            compareByDescending<SessionPlayerTotals> { it.points }
                .thenByDescending { it.wins }
                .thenBy { it.name.lowercase() }
        )

    fun encode(): String = buildString {
        append("start=$startedAtMillis;last=$lastRoundAtMillis")
        append(";rounds=$rounds")
        append(";dismissed=$summaryDismissedForLastRound")
        for ((name, totals) in players) {
            append(";p=")
            append(name.replace(";", " ").replace("=", " ")
                .replace(",", " "))
            append(",${totals.points},${totals.wins}")
            append(",${totals.catches},${totals.snacks}")
            append(",${totals.rounds}")
        }
    }

    companion object {
        fun decode(text: String?): SessionState {
            if (text.isNullOrBlank()) return SessionState()
            var start = 0L
            var last = 0L
            var rounds = 0
            var dismissed = 0L
            val players = mutableMapOf<String, SessionPlayerTotals>()
            for (part in text.split(";")) {
                val idx = part.indexOf('=')
                if (idx <= 0) continue
                val key = part.substring(0, idx)
                val value = part.substring(idx + 1)
                when (key) {
                    "start" -> start = value.toLongOrNull() ?: 0
                    "last" -> last = value.toLongOrNull() ?: 0
                    "rounds" -> rounds = value.toIntOrNull() ?: 0
                    "dismissed" ->
                        dismissed = value.toLongOrNull() ?: 0
                    "p" -> {
                        val fields = value.split(",")
                        if (fields.size == 6) {
                            val name = fields[0]
                            players[name] = SessionPlayerTotals(
                                name = name,
                                points = fields[1].toIntOrNull() ?: 0,
                                wins = fields[2].toIntOrNull() ?: 0,
                                catches = fields[3].toIntOrNull() ?: 0,
                                snacks = fields[4].toIntOrNull() ?: 0,
                                rounds = fields[5].toIntOrNull() ?: 0
                            )
                        }
                    }
                }
            }
            return SessionState(
                start, last, rounds, players, dismissed
            )
        }
    }
}

/** Ein Runden-Ergebnis für die Sitzung (nur echte Spieler). */
data class SessionRoundEntry(
    val name: String,
    val points: Int,
    val won: Boolean,
    val catches: Int,
    val snacks: Int
)

object SessionLogic {

    /** Pause, ab der eine neue Sitzung beginnt: 10 Minuten. */
    const val GAP_MILLIS = 10L * 60L * 1000L

    /**
     * Runde in Sitzung aufnehmen. Startet automatisch neu,
     * wenn keine Sitzung läuft oder die Pause zu lang war.
     * Spieler, die dazukommen/gehen, werden sauber geführt
     * (ihre bisherigen Summen bleiben stehen).
     */
    fun recordRound(
        current: SessionState,
        entries: List<SessionRoundEntry>,
        nowMillis: Long
    ): SessionState {
        if (entries.isEmpty()) return current
        val fresh = !current.active ||
            nowMillis - current.lastRoundAtMillis > GAP_MILLIS
        val base = if (fresh) {
            SessionState(startedAtMillis = nowMillis)
        } else {
            current
        }
        val players = base.players.toMutableMap()
        for (entry in entries) {
            val old = players[entry.name]
                ?: SessionPlayerTotals(entry.name)
            players[entry.name] = old.copy(
                points = old.points + entry.points.coerceAtLeast(0),
                wins = old.wins + if (entry.won) 1 else 0,
                catches = old.catches + entry.catches,
                snacks = old.snacks + entry.snacks,
                rounds = old.rounds + 1
            )
        }
        return base.copy(
            lastRoundAtMillis = nowMillis,
            rounds = base.rounds + 1,
            players = players
        )
    }

    /** Sitzung vorbei? (lange Pause) */
    fun isOver(session: SessionState, nowMillis: Long): Boolean =
        session.active &&
            nowMillis - session.lastRoundAtMillis > GAP_MILLIS

    /**
     * Abschluss-Karte für Home (v0.12.0): nur nach beendeter
     * Sitzung, nur einmal (weggeklickt = weg), nur das
     * Wesentliche – Sieger, Dauer, Runden, Gesamtpunkte.
     */
    fun summaryToShow(
        session: SessionState,
        nowMillis: Long
    ): SessionSummary? {
        if (!isOver(session, nowMillis)) return null
        if (session.summaryDismissedForLastRound ==
            session.lastRoundAtMillis
        ) {
            return null
        }
        val winner = session.ranking().firstOrNull() ?: return null
        val duration = (
            (session.lastRoundAtMillis - session.startedAtMillis) /
                60_000L
            ).toInt().coerceAtLeast(1)
        return SessionSummary(
            winnerName = winner.name,
            durationMinutes = duration,
            rounds = session.rounds,
            totalPoints = session.players.values.sumOf { it.points }
        )
    }

    /** Abschluss-Karte wegklicken/wischen. */
    fun dismissSummary(session: SessionState): SessionState =
        session.copy(
            summaryDismissedForLastRound = session.lastRoundAtMillis
        )
}

/** Kurze Sitzungs-Bilanz für die Home-Karte. */
data class SessionSummary(
    val winnerName: String,
    val durationMinutes: Int,
    val rounds: Int,
    val totalPoints: Int
)
