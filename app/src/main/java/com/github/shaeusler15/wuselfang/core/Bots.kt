package com.github.shaeusler15.wuselfang.core

import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/**
 * Einfache, niedlich-chaotische Bot-KI: Fänger-Bots jagen den nächsten
 * Läufer, Läufer-Bots fliehen. Mit Reaktionsverzögerung und Zufallsfehlern,
 * damit es fair bleibt und nicht wie ein Roboter wirkt.
 */
class BotController(private val random: Random = Random.Default) {

    private class BotBrain {
        var decideIn: Double = 0.0
        var currentInput: PlayerInput = PlayerInput()
        var wanderAngle: Double = 0.0
    }

    private val brains = mutableMapOf<Int, BotBrain>()

    /** Eingaben für alle Bots im Spiel; [dt] ist die Schrittweite. */
    fun inputsFor(game: Game, dt: Double): Map<Int, PlayerInput> {
        val result = mutableMapOf<Int, PlayerInput>()
        game.players.filter { it.isBot }.forEach { bot ->
            val brain = brains.getOrPut(bot.id) {
                BotBrain().apply { wanderAngle = random.nextDouble() * 2.0 * Math.PI }
            }
            brain.decideIn -= dt
            if (brain.decideIn <= 0.0) {
                // Reaktionszeit: Bots entscheiden nicht jeden Frame neu.
                brain.decideIn = 0.16 + random.nextDouble() * 0.22
                brain.currentInput = decide(game, bot, brain)
            } else if (brain.currentInput.dash) {
                // Dash nur einmal auslösen, nicht in jedem Schritt.
                brain.currentInput = brain.currentInput.copy(dash = false)
            }
            result[bot.id] = brain.currentInput
        }
        return result
    }

    private fun decide(game: Game, bot: PlayerState, brain: BotBrain): PlayerInput {
        return if (bot.role == Role.CATCHER) chase(game, bot) else flee(game, bot, brain)
    }

    private fun chase(game: Game, bot: PlayerState): PlayerInput {
        val target = game.players
            .filter { it.id != bot.id && it.role == Role.RUNNER && !it.isImmune(game.time) }
            .minByOrNull { it.pos.distanceTo(bot.pos) }
            ?: return PlayerInput()

        // Ziel leicht vorhersagen, aber mit Fehler – sonst unschlagbar.
        val predicted = target.pos + target.vel * 0.22
        val direction = rotate(predicted - bot.pos, noiseAngle(maxDegrees = 14.0))
        val distance = target.pos.distanceTo(bot.pos)
        val dash = distance in 13.0..30.0 && bot.dashReady(game.time) &&
            random.nextDouble() < 0.55
        return PlayerInput(move = direction.normalized(), dash = dash)
    }

    private fun flee(game: Game, bot: PlayerState, brain: BotBrain): PlayerInput {
        val catcher = game.players
            .filter { it.role == Role.CATCHER }
            .minByOrNull { it.pos.distanceTo(bot.pos) }

        brain.wanderAngle += (random.nextDouble() - 0.5) * 1.4
        var direction = Vec2(cos(brain.wanderAngle), sin(brain.wanderAngle)) * 0.35

        var dash = false
        if (catcher != null) {
            val away = bot.pos - catcher.pos
            val distance = away.length
            val panic = when {
                bot.isImmune(game.time) -> 0.25
                distance < 16.0 -> 1.6
                distance < 30.0 -> 1.0
                else -> 0.45
            }
            direction += away.normalized() * panic
            dash = distance < 17.0 && !bot.isImmune(game.time) &&
                bot.dashReady(game.time) && random.nextDouble() < 0.7
        }

        // Nicht in die Ecke drängen lassen: nahe am Rand zur Mitte ziehen.
        val distFromCenter = bot.pos.length
        if (distFromCenter > game.fieldRadius * 0.78) {
            direction += (Vec2.ZERO - bot.pos).normalized() * 0.9
        }

        return PlayerInput(move = rotate(direction, noiseAngle(maxDegrees = 18.0)).normalized(), dash = dash)
    }

    private fun noiseAngle(maxDegrees: Double): Double =
        Math.toRadians((random.nextDouble() * 2.0 - 1.0) * maxDegrees)

    private fun rotate(v: Vec2, angleRad: Double): Vec2 {
        val c = cos(angleRad)
        val s = sin(angleRad)
        return Vec2(v.x * c - v.y * s, v.x * s + v.y * c)
    }
}
