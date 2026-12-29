package com.github.shaeusler15.wuselfang.core

import kotlin.random.Random

/**
 * Host choice for who starts with the special role
 * (catcher, infected, freezer, crown or bomb carrier).
 * A null [playerId] keeps the previous random draw.
 * The same choice applies to every round started from
 * the lobby, including every Party-Mix round, until the
 * host changes it. If the chosen player is no longer in
 * the round, the draw falls back to random instead of
 * blocking the start.
 */
data class StartRoleChoice(val playerId: Int? = null) {
    val isRandom: Boolean get() = playerId == null

    /**
     * Pick [count] starting special-role players: the
     * chosen player first (when present), any additional
     * catchers at large player counts are drawn randomly
     * from the rest.
     */
    fun resolve(
        players: List<PlayerState>,
        count: Int,
        random: Random
    ): List<PlayerState> {
        val wanted = count.coerceIn(1, players.size)
        val chosen = players.firstOrNull { it.id == playerId }
        val rest = players.filter { it !== chosen }.shuffled(random)
        return (listOfNotNull(chosen) + rest).take(wanted)
    }

    companion object {
        val RANDOM = StartRoleChoice()
    }
}

/** Child-friendly question for the lobby picker, per mode. */
val GameModeType.startRoleQuestion: String
    get() = when (this) {
        GameModeType.CLASSIC -> "Wer fängt an? 🏃"
        GameModeType.INFECTION -> "Wer startet infiziert? 🦠"
        GameModeType.FREEZE -> "Wer versteinert? 🗿"
        GameModeType.CROWN -> "Wer trägt die Krone zuerst? 👑"
        GameModeType.BOMB -> "Wer trägt die Bombe zuerst? 💣"
        GameModeType.PARTY ->
            "Wer startet mit der Sonderrolle? 🎉"
    }
