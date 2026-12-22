package com.github.shaeusler15.wuselfang.core

import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/**
 * Wie gut die Bots sind (Simons Wunsch, 2026-12-20). [FLOTT] ist das
 * bisherige Verhalten. [GEMUETLICH] ist für Kinder deutlich schaffbar
 * (langsamere Reaktion, größere Zielfehler, selten Dash, Eingabe-
 * Stärke unter 1 = Bots laufen langsamer als Menschen). [TURBO] ist
 * spürbar fordernder, läuft aber nie schneller als ein Mensch –
 * nur präziser, mit schnellerer Reaktion und klügerem Dash.
 */
enum class BotSkill(
    val label: String,
    val description: String,
    /** Reaktionszeit: Basis + Zufallsanteil in Sekunden. */
    val reactionBaseSeconds: Double,
    val reactionSpanSeconds: Double,
    /** Maximaler Zielfehler beim Jagen / Fliehen in Grad. */
    val chaseNoiseDegrees: Double,
    val fleeNoiseDegrees: Double,
    /** Wie weit Bots die Zielbewegung vorhersagen (Sekunden). */
    val predictionSeconds: Double,
    /** Dash-Wahrscheinlichkeit pro Entscheidung (Jagen / Fliehen). */
    val chaseDashChance: Double,
    val fleeDashChance: Double,
    /** Länge des Bewegungsvektors (1 = volle Menschengeschwindigkeit). */
    val moveStrength: Double,
    /** Wie stark die Wander-Richtung beim Fliehen schwankt. */
    val wanderSwing: Double,
    /** Distanzfenster, in dem Fänger-Bots dashen. */
    val chaseDashMinDistance: Double,
    val chaseDashMaxDistance: Double,
    /** Unter dieser Distanz dashen Läufer-Bots weg. */
    val fleeDashDistance: Double
) {
    GEMUETLICH(
        label = "Gemütlich 🐢",
        description = "Für kleine Wusel: Bots trödeln ein bisschen.",
        reactionBaseSeconds = 0.45,
        reactionSpanSeconds = 0.45,
        chaseNoiseDegrees = 38.0,
        fleeNoiseDegrees = 40.0,
        predictionSeconds = 0.0,
        chaseDashChance = 0.12,
        fleeDashChance = 0.25,
        moveStrength = 0.72,
        wanderSwing = 2.2,
        chaseDashMinDistance = 16.0,
        chaseDashMaxDistance = 24.0,
        fleeDashDistance = 12.0
    ),
    FLOTT(
        label = "Flott 🐾",
        description = "Genau richtig zum Üben und für die Gruppe.",
        reactionBaseSeconds = 0.16,
        reactionSpanSeconds = 0.22,
        chaseNoiseDegrees = 14.0,
        fleeNoiseDegrees = 18.0,
        predictionSeconds = 0.22,
        chaseDashChance = 0.55,
        fleeDashChance = 0.70,
        moveStrength = 1.0,
        wanderSwing = 1.4,
        chaseDashMinDistance = 13.0,
        chaseDashMaxDistance = 30.0,
        fleeDashDistance = 17.0
    ),
    TURBO(
        label = "Turbo 🚀",
        description = "Achtung, die sind richtig gut!",
        reactionBaseSeconds = 0.05,
        reactionSpanSeconds = 0.09,
        chaseNoiseDegrees = 5.0,
        fleeNoiseDegrees = 7.0,
        predictionSeconds = 0.32,
        chaseDashChance = 0.90,
        fleeDashChance = 0.92,
        moveStrength = 1.0,
        wanderSwing = 0.8,
        chaseDashMinDistance = 10.0,
        chaseDashMaxDistance = 36.0,
        fleeDashDistance = 22.0
    )
}

/**
 * Einfache, niedlich-chaotische Bot-KI: Fänger-Bots jagen den nächsten
 * Läufer, Läufer-Bots fliehen. Mit Reaktionsverzögerung und Zufallsfehlern,
 * damit es fair bleibt und nicht wie ein Roboter wirkt. Die Stärke
 * ([skill]) kann jederzeit gewechselt werden, z. B. in der Host-Lobby.
 */
class BotController(
    private val random: Random = Random.Default,
    skill: BotSkill = BotSkill.FLOTT
) {
    var skill: BotSkill = skill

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
                brain.decideIn = skill.reactionBaseSeconds +
                    random.nextDouble() * skill.reactionSpanSeconds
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
        return when (bot.role) {
            // Versteinerte Bots stehen still und warten auf Rettung.
            Role.FROZEN -> PlayerInput()
            // Fänger und Infizierte jagen Läufer.
            Role.CATCHER -> chase(game, bot)
            // Kronenträger flieht vor den Jägern.
            Role.CROWN -> flee(game, bot, brain) { it.role == Role.RUNNER }
            // Bombenträger jagt den nächsten Läufer, um die Bombe
            // loszuwerden – dringlicher, je schneller sie blinkt.
            Role.BOMB -> chase(game, bot, urgency = game.bombUrgency)
            else -> when (game.modeType) {
                // Kronenklau: Alle jagen den Träger.
                GameModeType.CROWN -> chaseTarget(game, bot) {
                    it.role == Role.CROWN
                }
                // Bombenfangen: Alle fliehen vor dem Träger.
                GameModeType.BOMB ->
                    flee(game, bot, brain) { it.role == Role.BOMB }
                else -> rescueOrFlee(game, bot, brain)
            }
        }
    }

    /**
     * Versteinern: Läufer-Bots befreien Versteinerte, wenn der
     * Fänger weit genug weg ist – sonst lieber fliehen.
     */
    private fun rescueOrFlee(
        game: Game,
        bot: PlayerState,
        brain: BotBrain
    ): PlayerInput {
        val frozen = game.players
            .filter { it.role == Role.FROZEN }
            .minByOrNull { it.pos.distanceTo(bot.pos) }
        if (frozen != null) {
            val catcherDistance = game.players
                .filter { it.role == Role.CATCHER }
                .minOfOrNull { it.pos.distanceTo(bot.pos) }
                ?: Double.MAX_VALUE
            val frozenDistance = frozen.pos.distanceTo(bot.pos)
            // Sicher genug: Fänger deutlich weiter weg als der
            // Versteinerte, oder ohnehin weit entfernt.
            val safe = catcherDistance > frozenDistance + 14.0 ||
                catcherDistance > 34.0
            if (safe) {
                val direction = rotate(
                    frozen.pos - bot.pos,
                    noiseAngle(skill.chaseNoiseDegrees / 2.0)
                )
                val dash = frozenDistance > 20.0 && bot.dashReady(game.time) &&
                    random.nextDouble() < skill.chaseDashChance
                return PlayerInput(
                    move = direction.normalized() * skill.moveStrength,
                    dash = dash
                )
            }
        }
        return flee(game, bot, brain) { it.role == Role.CATCHER }
    }

    private fun chase(
        game: Game,
        bot: PlayerState,
        urgency: Double = 0.0
    ): PlayerInput = chaseTarget(game, bot, urgency) {
        it.role == Role.RUNNER && !it.isImmune(game.time)
    }

    /** Nächstes Ziel mit [predicate] jagen (mit Vorhersage + Fehler). */
    private fun chaseTarget(
        game: Game,
        bot: PlayerState,
        urgency: Double = 0.0,
        predicate: (PlayerState) -> Boolean
    ): PlayerInput {
        val target = game.players
            .filter { it.id != bot.id && predicate(it) }
            .minByOrNull { it.pos.distanceTo(bot.pos) }
            ?: return PlayerInput()

        // Ziel leicht vorhersagen, aber mit Fehler – sonst unschlagbar.
        val predicted = target.pos + target.vel * skill.predictionSeconds
        val direction = rotate(predicted - bot.pos, noiseAngle(skill.chaseNoiseDegrees))
        val distance = target.pos.distanceTo(bot.pos)
        // Dringlichkeit (Bombe tickt): früher und öfter dashen.
        val dashMax = skill.chaseDashMaxDistance + urgency * 14.0
        val dashChance = (skill.chaseDashChance + urgency * 0.35)
            .coerceAtMost(1.0)
        val dash = distance >= skill.chaseDashMinDistance &&
            distance <= dashMax &&
            bot.dashReady(game.time) && random.nextDouble() < dashChance
        return PlayerInput(move = direction.normalized() * skill.moveStrength, dash = dash)
    }

    /** Vor der nächsten Bedrohung ([isThreat]) fliehen. */
    private fun flee(
        game: Game,
        bot: PlayerState,
        brain: BotBrain,
        isThreat: (PlayerState) -> Boolean
    ): PlayerInput {
        val catcher = game.players
            .filter { it.id != bot.id && isThreat(it) }
            .minByOrNull { it.pos.distanceTo(bot.pos) }

        brain.wanderAngle += (random.nextDouble() - 0.5) * skill.wanderSwing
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
            dash = distance < skill.fleeDashDistance && !bot.isImmune(game.time) &&
                bot.dashReady(game.time) && random.nextDouble() < skill.fleeDashChance
        }

        // Nicht in die Ecke drängen lassen: nahe am Rand zur Mitte ziehen.
        val distFromCenter = bot.pos.length
        if (distFromCenter > game.fieldRadius * 0.78) {
            direction += (Vec2.ZERO - bot.pos).normalized() * 0.9
        }

        val move = rotate(direction, noiseAngle(skill.fleeNoiseDegrees)).normalized() *
            skill.moveStrength
        return PlayerInput(move = move, dash = dash)
    }

    private fun noiseAngle(maxDegrees: Double): Double =
        Math.toRadians((random.nextDouble() * 2.0 - 1.0) * maxDegrees)

    private fun rotate(v: Vec2, angleRad: Double): Vec2 {
        val c = cos(angleRad)
        val s = sin(angleRad)
        return Vec2(v.x * c - v.y * s, v.x * s + v.y * c)
    }
}

/** Die festen Bot-Wusel (Training und LAN-Auffüllung), jeder mit eigenem Fang-Effekt. */
fun botRoster(): List<PlayerProfile> = listOf(
    PlayerProfile(
        "Mimi",
        FigureConfig(0xFFFF8FA3, BodyShape.ROUND, Ears.ROUND, Eyes.HAPPY, Mouth.CAT, setOf(Accessory.BOW, Accessory.GLASSES)),
        CatchEffect(2)
    ),
    PlayerProfile(
        "Poldi",
        FigureConfig(0xFF6EC6E8, BodyShape.SQUARE, Ears.NONE, Eyes.DOTS, Mouth.GRIN, setOf(Accessory.CAP)),
        CatchEffect(5)
    ),
    PlayerProfile(
        "Lotti",
        FigureConfig(0xFF7ED6A5, BodyShape.PEAR, Ears.ANTENNA, Eyes.STARS, Mouth.SMILE, setOf(Accessory.FLOWER, Accessory.BOW)),
        CatchEffect(3)
    ),
    PlayerProfile(
        "Fips",
        FigureConfig(0xFFFFF176, BodyShape.OVAL, Ears.HORNS, Eyes.DOTS, Mouth.OPEN, setOf(Accessory.PARTY_HAT, Accessory.GLASSES)),
        CatchEffect(1)
    ),
    PlayerProfile(
        "Nono",
        FigureConfig(0xFFB39DDB, BodyShape.ROUND, Ears.POINTY, Eyes.SLEEPY, Mouth.SMILE, setOf(Accessory.GLASSES, Accessory.FLOWER)),
        CatchEffect(7)
    ),
    PlayerProfile(
        "Kiki",
        FigureConfig(0xFFFF7043, BodyShape.PEAR, Ears.POINTY, Eyes.HAPPY, Mouth.GRIN, setOf(Accessory.BOW)),
        CatchEffect(0)
    ),
    PlayerProfile(
        "Bodo",
        FigureConfig(0xFF90A4AE, BodyShape.SQUARE, Ears.ROUND, Eyes.SLEEPY, Mouth.SMILE, setOf(Accessory.CAP, Accessory.GLASSES)),
        CatchEffect(9)
    ),
    PlayerProfile(
        "Tilda",
        FigureConfig(0xFF4DB6AC, BodyShape.OVAL, Ears.HORNS, Eyes.STARS, Mouth.CAT, setOf(Accessory.FLOWER, Accessory.GLASSES)),
        CatchEffect(4)
    )
)
