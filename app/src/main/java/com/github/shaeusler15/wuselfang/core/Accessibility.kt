package com.github.shaeusler15.wuselfang.core

/**
 * Barrierefreiheit-Logik (QA-Quick-Wins v0.20.0):
 * Weniger-Bewegung-Schalter und TalkBack-Ansagen als
 * reine, testbare Texte. Die Arena ist Canvas und für
 * TalkBack sonst praktisch stumm – Rolle, Fang, Bombe,
 * Zeit und Rundenende werden deshalb als Ansage-Text
 * erzeugt und in der UI per Live-Region vorgelesen.
 * Bewusst dosiert: nur eigene Ereignisse und wenige
 * Zeitpunkte, kein Dauer-Kommentar.
 */
object AccessibilityLogic {

    /**
     * Animationen laufen nur, wenn System sie erlaubt UND
     * der Weniger-Bewegung-Schalter aus ist. System aus
     * gewinnt immer (Barrierefreiheit + Testbarkeit).
     */
    fun animationsEnabled(
        systemEnabled: Boolean,
        reducedMotion: Boolean
    ): Boolean = systemEnabled && !reducedMotion

    /** Ansage bei eigener Rollenänderung, sonst null. */
    fun roleAnnouncement(role: Role): String = when (role) {
        Role.CATCHER -> "Du bist jetzt der Fänger! Fang die anderen!"
        Role.RUNNER -> "Du läufst wieder frei. Lauf weg!"
        Role.FROZEN ->
            "Du bist versteinert! Jemand kann dich durch " +
                "Berührung befreien."
        Role.CROWN ->
            "Du hast die Krone! Du sammelst doppelt Punkte."
        Role.BOMB ->
            "Du hast die Bombe! Gib sie schnell weiter!"
    }

    /** Ansage, wenn ich jemanden gefangen habe. */
    fun caughtAnnouncement(caughtName: String): String =
        "Gefangen! Du hast $caughtName erwischt."

    /** Ansage, wenn ich gefangen wurde. */
    fun wasCaughtAnnouncement(catcherName: String): String =
        "$catcherName hat dich gefangen!"

    /** Ansage bei Befreiung (Versteinern). */
    fun freedAnnouncement(freerName: String): String =
        "$freerName hat dich befreit! Lauf!"

    /** Ansage, wenn ich jemanden befreie. */
    fun freedOtherAnnouncement(freedName: String): String =
        "Du hast $freedName befreit!"

    /**
     * Zeit-Ansagen nur an festen Punkten (30 und 10
     * Sekunden), damit TalkBack nicht dauernd redet.
     * Rückgabe null, wenn gerade nichts anzusagen ist.
     */
    fun timeAnnouncement(secondsLeft: Int): String? = when (secondsLeft) {
        30 -> "Noch 30 Sekunden."
        10 -> "Noch 10 Sekunden!"
        else -> null
    }

    /** Ansage am Rundenende mit eigenem Platz. */
    fun roundEndAnnouncement(rank: Int, totalPlayers: Int): String =
        "Runde vorbei! Du bist Platz $rank von $totalPlayers."

    /** Ansage beim Rundenstart mit Modus. */
    fun roundStartAnnouncement(mode: GameModeType): String =
        "Los geht's! Modus ${mode.label}. ${mode.description}"
}

/**
 * Modus-Bildkarte (QA-Quick-Win): großes Emoji als Bild,
 * ein kurzer Satz für Kinder, darunter die volle
 * Erklärung. Vor Rundenstart in der Auswahl sichtbar,
 * besonders Bombe/Infektion für sensible Kinder.
 */
data class ModeCard(
    val mode: GameModeType,
    /** Großes Bild-Emoji für die Karte. */
    val picture: String,
    /** Ein Satz, den auch Jüngere verstehen. */
    val shortLine: String
) {
    val title: String get() = mode.displayName
    val description: String get() = mode.description
}

object ModeCards {
    val all: List<ModeCard> = listOf(
        ModeCard(
            GameModeType.CLASSIC, "🏃",
            "Einer fängt, alle laufen weg!"
        ),
        ModeCard(
            GameModeType.INFECTION, "🦠",
            "Gefangene fangen gleich mit!"
        ),
        ModeCard(
            GameModeType.FREEZE, "🗿",
            "Versteinert? Freunde befreien dich!"
        ),
        ModeCard(
            GameModeType.CROWN, "👑",
            "Krone tragen gibt viele Punkte!"
        ),
        ModeCard(
            GameModeType.BOMB, "💣",
            "Bombe schnell weitergeben!"
        ),
        ModeCard(
            GameModeType.PARTY, "🎉",
            "Jede Runde ein neues Spiel!"
        )
    )

    fun forMode(mode: GameModeType): ModeCard =
        all.first { it.mode == mode }
}
