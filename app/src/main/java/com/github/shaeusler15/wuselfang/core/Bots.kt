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
        val base = when (bot.role) {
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
        return applyModifiers(game, bot, base)
    }

    /**
     * Modifier-Verhalten der Bots (nur wenn aktiv, sonst bleibt
     * die bisherige Entscheidung unverändert):
     * - Freimal: bei naher Gefahr zur Insel, rechtzeitig wieder
     *   runter (vor Schutz-Ende oder wenn die Gefahr weg ist),
     *   Fänger/Bombenträger bleiben nicht drauf (bringt nichts).
     * - Power-ups: Sternchen einsammeln, wenn es nah ist und
     *   keine akute Flucht/Jagd läuft.
     * - Hindernisse: Richtung tangential um Bäume/Steine lenken.
     * - Schrumpfendes Feld: aktuellen Rand respektieren (die
     *   Flucht-Logik nutzt schon den aktuellen Feldradius, hier
     *   kommt noch ein sanfter Zug nach innen nahe am Rand dazu).
     */
    private fun applyModifiers(
        game: Game,
        bot: PlayerState,
        base: PlayerInput
    ): PlayerInput {
        if (!game.modifiers.anyEnabled || bot.role == Role.FROZEN) {
            return base
        }
        var move = base.move
        var dash = base.dash
        val islandInput = islandDecision(game, bot)
        if (islandInput != null) {
            move = islandInput.move
            dash = islandInput.dash
        } else {
            // Besonderes Item zuerst, dann Sternchen, dann
            // normale Leckereien – alles nur ohne akute Gefahr.
            val snackInput = snackDecision(game, bot)
            val powerUpInput = if (snackInput == null) {
                powerUpDecision(game, bot)
            } else {
                null
            }
            val chosen = snackInput ?: powerUpInput
            if (chosen != null) {
                move = chosen.move
                dash = chosen.dash
            }
        }
        if (game.obstacles.isNotEmpty() && move.length > 1e-9) {
            move = steerAroundObstacles(bot.pos, move, game.obstacles)
        }
        if (game.modifiers.shrinkingField) {
            val distFromCenter = bot.pos.length
            val edgeStart = game.fieldRadius * 0.82
            if (distFromCenter > edgeStart && distFromCenter > 1e-9) {
                val pull = ((distFromCenter - edgeStart) /
                    (game.fieldRadius * 0.18).coerceAtLeast(1.0))
                    .coerceIn(0.0, 1.0)
                move += (Vec2.ZERO - bot.pos).normalized() * pull
            }
        }
        if (move.length < 1e-9) return PlayerInput()
        // Kleine Bewegungen (auf der Insel stehen bleiben) nicht
        // auf volle Stärke normieren, sonst zappelt die Figur.
        val finalMove = if (move.length < 0.25) {
            move
        } else {
            move.normalized() * skill.moveStrength
        }
        return PlayerInput(move = finalMove, dash = dash)
    }

    /** Nächste Bedrohung für einen fliehenden Bot (null = Jäger). */
    private fun threatFor(game: Game, bot: PlayerState): PlayerState? {
        val predicate: (PlayerState) -> Boolean = when (bot.role) {
            Role.CROWN -> { it: PlayerState -> it.role == Role.RUNNER }
            Role.RUNNER -> when (game.modeType) {
                GameModeType.BOMB -> { it: PlayerState ->
                    it.role == Role.BOMB
                }
                GameModeType.CROWN -> return null
                else -> { it: PlayerState -> it.role == Role.CATCHER }
            }
            else -> return null
        }
        return game.players
            .filter { it.id != bot.id && predicate(it) }
            .minByOrNull { it.pos.distanceTo(bot.pos) }
    }

    /**
     * Freimal-Entscheidung oder null (normale Logik weiter).
     * Siehe [applyModifiers].
     */
    private fun islandDecision(
        game: Game,
        bot: PlayerState
    ): PlayerInput? {
        val island = game.safeIsland ?: return null
        val threat = threatFor(game, bot)
        val threatDistance = threat?.pos?.distanceTo(bot.pos)
            ?: Double.MAX_VALUE
        if (bot.islandProtected) {
            val leaveInTime =
                bot.islandProtectionLeft(game.time) < 0.8
            val dangerGone = threat == null || threatDistance > 34.0 ||
                (bot.role == Role.CROWN && threatDistance > 20.0)
            if (!leaveInTime && !dangerGone) {
                // Sicher: nahe der Inselmitte bleiben, nicht zappeln.
                val toCenter = island.pos - bot.pos
                val strength = (toCenter.length / island.radius)
                    .coerceIn(0.0, 0.35)
                return PlayerInput(
                    move = toCenter.normalized() * strength
                )
            }
            // Rechtzeitig runter, weg von der Gefahr (ggf. über
            // die Insel zur anderen Seite statt der Gefahr entgegen).
            var direction = (bot.pos - island.pos).normalized() * 0.4
            if (threat != null) {
                direction += (bot.pos - threat.pos).normalized() * 1.2
            }
            if (direction.length < 1e-9) direction = Vec2(1.0, 0.0)
            val dash = threatDistance < skill.fleeDashDistance &&
                bot.dashReady(game.time) &&
                random.nextDouble() < skill.fleeDashChance
            return PlayerInput(
                move = direction.normalized() * skill.moveStrength,
                dash = dash
            )
        }
        if (bot.onSafeIsland) {
            // Ungeschützt auf der Insel (Abklingzeit oder Jäger):
            // runter, hier gibt es nichts zu holen. Ausnahme:
            // Versteinerter auf der Insel wird gerade befreit.
            val rescuing = game.modeType == GameModeType.FREEZE &&
                bot.role == Role.RUNNER && game.players.any {
                    it.role == Role.FROZEN && it.onSafeIsland &&
                        it.pos.distanceTo(bot.pos) <
                        Balance.CATCH_DISTANCE + 6.0
                }
            if (rescuing) return null
            var direction = (bot.pos - island.pos).normalized()
            if (direction.length < 1e-9 && threat != null) {
                direction = (bot.pos - threat.pos).normalized()
            }
            if (direction.length < 1e-9) direction = Vec2(1.0, 0.0)
            return PlayerInput(
                move = direction.normalized() * skill.moveStrength
            )
        }
        // Nicht auf der Insel: nur Fliehende suchen Schutz, und
        // nur bei naher Gefahr und erreichbarer Insel.
        if (threat == null) return null
        if (bot.islandCooldownLeft(game.time) > 0.0) return null
        val islandDistance = bot.pos.distanceTo(island.pos)
        val dangerNear = threatDistance < 30.0
        val reachable = islandDistance < 44.0 &&
            islandDistance < threatDistance * 1.7 + 12.0
        if (!dangerNear || !reachable) return null
        val dash = islandDistance > 16.0 && threatDistance < 18.0 &&
            bot.dashReady(game.time) &&
            random.nextDouble() < skill.fleeDashChance
        return PlayerInput(
            move = (island.pos - bot.pos).normalized() *
                skill.moveStrength,
            dash = dash
        )
    }

    /**
     * Power-up-Entscheidung oder null. Bots holen das Sternchen,
     * wenn es nah ist, sie den Effekt noch brauchen und keine
     * akute Flucht (Bedrohung nah) oder Jagd (Ziel nah, Bombe
     * dringend) läuft.
     */
    private fun powerUpDecision(
        game: Game,
        bot: PlayerState
    ): PlayerInput? {
        val star = game.powerUp ?: return null
        if (bot.islandProtected) return null
        val distance = bot.pos.distanceTo(star.pos)
        if (distance > 32.0) return null
        val alreadyHas = when (star.kind) {
            PowerUpKind.TURBO -> bot.turboLeft(game.time) > 2.0
            PowerUpKind.SHIELD -> bot.hasShield
            PowerUpKind.DOUBLE_POINTS ->
                bot.doublePointsLeft(game.time) > 3.0
        }
        if (alreadyHas) return null
        val threatDistance = threatFor(game, bot)
            ?.pos?.distanceTo(bot.pos) ?: Double.MAX_VALUE
        if (threatDistance < 22.0) return null
        if (threatDistance < 30.0 && distance > 18.0) return null
        if (bot.role == Role.BOMB && game.bombUrgency > 0.65) {
            return null
        }
        // Akute Jagd nicht für ein Sternchen abbrechen.
        val targetDistance = game.players
            .filter { it.id != bot.id && !it.islandProtected }
            .filter {
                when (bot.role) {
                    Role.CATCHER, Role.BOMB -> it.role == Role.RUNNER
                    Role.RUNNER ->
                        game.modeType == GameModeType.CROWN &&
                            it.role == Role.CROWN
                    else -> false
                }
            }
            .minOfOrNull { it.pos.distanceTo(bot.pos) }
            ?: Double.MAX_VALUE
        if (targetDistance < 18.0) return null
        val dash = distance > 20.0 && bot.dashReady(game.time) &&
            random.nextDouble() < skill.chaseDashChance * 0.5
        return PlayerInput(
            move = (star.pos - bot.pos).normalized() *
                skill.moveStrength,
            dash = dash
        )
    }

    /**
     * Naschen-Entscheidung oder null (v0.9.0). Bots naschen,
     * wenn eine Leckerei nah ist und keine akute Flucht/Jagd
     * läuft – Fangverhalten bleibt wichtiger. Besonderes
     * Item wird weiter verfolgt als normale Leckereien.
     */
    private fun snackDecision(
        game: Game,
        bot: PlayerState
    ): PlayerInput? {
        if (!game.modifiers.snacks || bot.islandProtected) {
            return null
        }
        val threatDistance = threatFor(game, bot)
            ?.pos?.distanceTo(bot.pos) ?: Double.MAX_VALUE
        if (threatDistance < 17.0) return null
        if (bot.role == Role.BOMB && game.bombUrgency > 0.6) {
            return null
        }
        // Akute Jagd nicht fürs Naschen abbrechen.
        val targetDistance = game.players
            .filter { it.id != bot.id && !it.islandProtected }
            .filter {
                when (bot.role) {
                    Role.CATCHER, Role.BOMB -> it.role == Role.RUNNER
                    Role.RUNNER ->
                        game.modeType == GameModeType.CROWN &&
                            it.role == Role.CROWN
                    else -> false
                }
            }
            .minOfOrNull { it.pos.distanceTo(bot.pos) }
            ?: Double.MAX_VALUE
        if (targetDistance < 14.0) return null
        val snack = game.snacks
            .filter { snack ->
                snack.canPickUp(bot.id, game.time) &&
                    (bot.carriedTreat == null || !snack.kind.special)
            }
            .filter { snack ->
                val dist = bot.pos.distanceTo(snack.pos)
                if (snack.kind.special) dist < 44.0 else dist < 28.0
            }
            .minByOrNull { snack ->
                val dist = bot.pos.distanceTo(snack.pos)
                // Besonderes Item zählt wie viel näher.
                if (snack.kind.special) dist * 0.4 else dist
            } ?: return null
        val distance = bot.pos.distanceTo(snack.pos)
        if (threatDistance < 26.0 && distance > 15.0 &&
            !snack.kind.special
        ) {
            return null
        }
        val dash = snack.kind.special && distance > 22.0 &&
            bot.dashReady(game.time) &&
            random.nextDouble() < skill.chaseDashChance * 0.5
        return PlayerInput(
            move = (snack.pos - bot.pos).normalized() *
                skill.moveStrength,
            dash = dash
        )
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
        val candidates = game.players
            .filter { it.id != bot.id && predicate(it) }
        val target = candidates
            .filter { !it.islandProtected }
            .minByOrNull {
                // Naschen: Item-Träger sind lohnende Ziele
                // (Item fällt und kann geklaut werden).
                val dist = it.pos.distanceTo(bot.pos)
                if (game.modifiers.snacks &&
                    it.carriedTreat != null
                ) {
                    dist * 0.65
                } else {
                    dist
                }
            }
        if (target == null) {
            // Alle Ziele sind auf dem Freimal geschützt: am
            // Inselrand warten statt sinnlos draufzulaufen.
            val island = game.safeIsland ?: return PlayerInput()
            if (candidates.isEmpty()) return PlayerInput()
            var outward = (bot.pos - island.pos).normalized()
            if (outward.length < 1e-9) {
                outward = (candidates.first().pos - island.pos)
                    .normalized()
            }
            if (outward.length < 1e-9) outward = Vec2(1.0, 0.0)
            val waitPos = island.pos + outward *
                (island.radius + Balance.PLAYER_RADIUS + 3.0)
            val toWait = waitPos - bot.pos
            return if (toWait.length < 2.0) {
                PlayerInput(move = toWait.normalized() * 0.2)
            } else {
                PlayerInput(
                    move = toWait.normalized() *
                        skill.moveStrength * 0.7
                )
            }
        }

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

/** Die festen Bot-Wusel (Training und LAN-Auffüllung), jeder mit eigenem Fang-Effekt und eigener Persönlichkeit (nur Verhalten/Sprüche, Aussehen steht in der Figur). */
fun botRoster(): List<PlayerProfile> = listOf(
    PlayerProfile(
        "Mimi",
        FigureConfig(0xFFFF8FA3, BodyShape.ROUND, Ears.ROUND, Eyes.HAPPY, Mouth.CAT, setOf(Accessory.BOW, Accessory.GLASSES)),
        CatchEffect(2),
        Personality.FROEHLICH
    ),
    PlayerProfile(
        "Poldi",
        FigureConfig(0xFF6EC6E8, BodyShape.SQUARE, Ears.NONE, Eyes.DOTS, Mouth.GRIN, setOf(Accessory.CAP)),
        CatchEffect(5),
        Personality.MUTIG
    ),
    PlayerProfile(
        "Lotti",
        FigureConfig(0xFF7ED6A5, BodyShape.PEAR, Ears.ANTENNA, Eyes.STARS, Mouth.SMILE, setOf(Accessory.FLOWER, Accessory.BOW)),
        CatchEffect(3),
        Personality.VERTRAEUMT
    ),
    PlayerProfile(
        "Fips",
        FigureConfig(0xFFFFF176, BodyShape.OVAL, Ears.HORNS, Eyes.DOTS, Mouth.OPEN, setOf(Accessory.PARTY_HAT, Accessory.GLASSES)),
        CatchEffect(1),
        Personality.ALBERN
    ),
    PlayerProfile(
        "Nono",
        FigureConfig(0xFFB39DDB, BodyShape.ROUND, Ears.POINTY, Eyes.SLEEPY, Mouth.SMILE, setOf(Accessory.GLASSES, Accessory.FLOWER)),
        CatchEffect(7),
        Personality.RUHIG
    ),
    PlayerProfile(
        "Kiki",
        FigureConfig(0xFFFF7043, BodyShape.PEAR, Ears.POINTY, Eyes.HAPPY, Mouth.GRIN, setOf(Accessory.BOW)),
        CatchEffect(0),
        Personality.FRECH
    ),
    PlayerProfile(
        "Bodo",
        FigureConfig(0xFF90A4AE, BodyShape.SQUARE, Ears.ROUND, Eyes.SLEEPY, Mouth.SMILE, setOf(Accessory.CAP, Accessory.GLASSES)),
        CatchEffect(9),
        Personality.SCHUECHTERN
    ),
    PlayerProfile(
        "Tilda",
        FigureConfig(0xFF4DB6AC, BodyShape.OVAL, Ears.HORNS, Eyes.STARS, Mouth.CAT, setOf(Accessory.FLOWER, Accessory.GLASSES)),
        CatchEffect(4),
        Personality.NEUGIERIG
    )
)
