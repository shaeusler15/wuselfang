package com.github.shaeusler15.wuselfang.core

/**
 * Schutz gegen versehentliche Podium-Klicks (Simon,
 * 2026-12-26): Beim Rundenende hält der Daumen oft noch
 * den Joystick in der unteren Bildschirmhälfte – genau
 * dort erscheinen „Nochmal“, „Zur Lobby“ und „Raus“.
 * Ein noch gehaltener oder gerade losgelassener Daumen
 * darf keine Aktion auslösen. Die Knöpfe werden deshalb
 * erst nach kurzer Sperre aktiv; danach zählt nur ein
 * neuer, bewusster Touch.
 */
object PodiumGuard {
    const val LOCK_MS = 1_200L

    fun unlocked(elapsedMs: Long): Boolean =
        elapsedMs >= LOCK_MS
}
