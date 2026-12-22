package com.github.shaeusler15.wuselfang.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.github.shaeusler15.wuselfang.core.Balance
import com.github.shaeusler15.wuselfang.core.CatchEffect
import com.github.shaeusler15.wuselfang.core.BodyShape
import com.github.shaeusler15.wuselfang.core.BotController
import com.github.shaeusler15.wuselfang.core.BotSkill
import com.github.shaeusler15.wuselfang.core.botRoster
import com.github.shaeusler15.wuselfang.core.Ears
import com.github.shaeusler15.wuselfang.core.Eyes
import com.github.shaeusler15.wuselfang.core.EndReason
import com.github.shaeusler15.wuselfang.core.FigureConfig
import com.github.shaeusler15.wuselfang.core.FREED_EFFECT_PARTICLES
import com.github.shaeusler15.wuselfang.core.Game
import com.github.shaeusler15.wuselfang.core.GameModeType
import com.github.shaeusler15.wuselfang.core.GameEvent
import com.github.shaeusler15.wuselfang.core.GamePhase
import com.github.shaeusler15.wuselfang.core.Mouth
import com.github.shaeusler15.wuselfang.core.PlayerInput
import com.github.shaeusler15.wuselfang.core.PlayerProfile
import com.github.shaeusler15.wuselfang.core.Haptics
import com.github.shaeusler15.wuselfang.core.liveRank
import com.github.shaeusler15.wuselfang.core.partyLiveRank
import com.github.shaeusler15.wuselfang.core.PlayerState
import com.github.shaeusler15.wuselfang.core.RoundCountdown
import com.github.shaeusler15.wuselfang.core.SoundId
import com.github.shaeusler15.wuselfang.core.Role
import com.github.shaeusler15.wuselfang.core.Vec2
import com.github.shaeusler15.wuselfang.data.JoystickSide
import kotlin.math.ceil
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

private const val HUMAN_ID = 0

/** Effekt-Index der 💣-Signatur (Explosion). */
const val BOMB_EFFECT_INDEX = 11

private fun botPlayers(count: Int): List<PlayerState> =
    botRoster().take(Balance.clampTrainingBots(count))
        .mapIndexed { index, botProfile ->
            PlayerState(
                index + 1, botProfile.name, botProfile.figure,
                isBot = true, catchEffect = botProfile.catchEffect
            )
        }

/** Was die Arena zum Zeichnen braucht – egal ob Bot-Spiel oder LAN. */
data class RenderPlayer(
    val id: Int,
    val name: String,
    val figure: FigureConfig,
    val pos: Vec2,
    val vel: Vec2,
    val role: Role,
    val immune: Boolean,
    /** Bombenfangen: Dringlichkeit 0..1 für die Blinkfrequenz. */
    val bombUrgency: Double = 0.0
)

@Composable
fun GameScreen(
    profile: PlayerProfile,
    feedback: FeedbackPlayer? = null,
    joystickSide: JoystickSide,
    roundSeconds: Int = Balance.DEFAULT_ROUND_SECONDS.toInt(),
    botSkill: BotSkill = BotSkill.FLOTT,
    botCount: Int = Balance.DEFAULT_TRAINING_BOTS,
    mode: GameModeType = GameModeType.CLASSIC,
    /** Party-Mix: Rundennummer (0 = keine Party). */
    partyRound: Int = 0,
    /** Party-Mix: bisherige Gesamtpunkte (für Gesamt-Platz live). */
    partyTotals: List<Pair<Int, Double>> = emptyList(),
    onRoundEnd: (Game) -> Unit,
    onExit: () -> Unit
) {
    val game = remember {
        val human = PlayerState(
            id = HUMAN_ID,
            name = profile.name.ifBlank { "Wusel" },
            figure = profile.figure,
            isBot = false,
            catchEffect = profile.catchEffect
        )
        Game(
            players = listOf(human) + botPlayers(botCount),
            mode = mode.create(),
            roundSeconds = roundSeconds.toDouble()
        )
    }
    val botController = remember { BotController(skill = botSkill) }
    val joystickValue = remember { mutableStateOf(Vec2.ZERO) }
    val arenaTouchValue = remember { mutableStateOf(Vec2.ZERO) }
    val dashRequested = remember { mutableStateOf(false) }
    var paused by remember { mutableStateOf(false) }
    // Laufende Fang-Effekte (Emoji-Animationen in der Arena).
    var effects by remember { mutableStateOf<List<ActiveCatchEffect>>(emptyList()) }

    // Runde pausiert, wenn die App in den Hintergrund geht – sonst
    // stehen die Figuren beim Zurückkommen woanders.
    val activity = LocalContext.current as? androidx.activity.ComponentActivity
    DisposableEffect(activity) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_PAUSE -> paused = true
                Lifecycle.Event.ON_RESUME -> paused = false
                else -> Unit
            }
        }
        activity?.lifecycle?.addObserver(observer)
        onDispose { activity?.lifecycle?.removeObserver(observer) }
    }
    var tick by remember { mutableIntStateOf(0) }
    // Start-Countdown „3…2…1…Los!“: Simulation startet erst bei 0.
    var countdownRemaining by remember {
        mutableStateOf(RoundCountdown.DURATION_SECONDS)
    }
    var lastTimeTickSecond by remember { mutableIntStateOf(-1) }
    var lastBombTickAt by remember { mutableStateOf(0.0) }

    LaunchedEffect(Unit) {
        // Erster Countdown-Tick für die „3“.
        feedback?.play(SoundId.COUNTDOWN_TICK)
        feedback?.vibrate(Haptics.COUNTDOWN_TICK)
        var lastFrame = 0L
        var finishedFrames = 0
        while (true) {
            withFrameNanos { frame ->
                if (paused) {
                    lastFrame = 0L
                } else if (lastFrame != 0L) {
                    val dt = ((frame - lastFrame) / 1_000_000_000.0).coerceIn(0.0, 0.05)
                    if (countdownRemaining > -0.6) {
                        val oldCountdown = countdownRemaining
                        countdownRemaining =
                            RoundCountdown.advance(countdownRemaining, dt)
                        feedback?.onCountdownCrossed(
                            oldCountdown, countdownRemaining
                        )
                        if (countdownRemaining > 0.0) {
                            // Noch Countdown: Arena steht, Eingaben
                            // werden verworfen (kein Dash-Puffer).
                            dashRequested.value = false
                            lastFrame = frame
                            tick++
                            return@withFrameNanos
                        }
                    }
                    val inputs = HashMap(botController.inputsFor(game, dt))
                    val moveInput = if (joystickValue.value.length > 0.05) {
                        joystickValue.value
                    } else {
                        arenaTouchValue.value
                    }
                    inputs[HUMAN_ID] = PlayerInput(
                        move = moveInput,
                        dash = dashRequested.value
                    )
                    dashRequested.value = false
                    game.step(dt, inputs)
                    game.drainEvents().forEach { event ->
                        when (event) {
                            is GameEvent.Caught -> {
                                // Effekt des Fängers am Gefangenen.
                                val catcher = game.playerById(event.catcherId)
                                val caught = game.playerById(event.caughtId)
                                if (catcher != null && caught != null) {
                                    effects = effects + ActiveCatchEffect(
                                        pos = caught.pos,
                                        effect = catcher.catchEffect,
                                        startSeconds = game.time,
                                        targetId = caught.id
                                    )
                                }
                                feedback?.onGameEvent(
                                    event, HUMAN_ID,
                                    catcher?.catchEffect?.emojiIndex ?: 0
                                )
                            }

                            is GameEvent.Freed -> {
                                // Dezenter Effekt des Befreiers.
                                val rescuer = game.playerById(event.rescuerId)
                                val freed = game.playerById(event.freedId)
                                if (rescuer != null && freed != null) {
                                    effects = effects + ActiveCatchEffect(
                                        pos = freed.pos,
                                        effect = rescuer.catchEffect,
                                        startSeconds = game.time,
                                        particleCount = FREED_EFFECT_PARTICLES,
                                        targetId = freed.id
                                    )
                                }
                                feedback?.onGameEvent(
                                    event, HUMAN_ID,
                                    rescuer?.catchEffect?.emojiIndex ?: 0
                                )
                            }

                            is GameEvent.CrownStolen -> {
                                // Effekt des Klauenden am alten Träger.
                                val thief = game.playerById(event.thiefId)
                                val victim = game.playerById(event.victimId)
                                if (thief != null && victim != null) {
                                    effects = effects + ActiveCatchEffect(
                                        pos = victim.pos,
                                        effect = thief.catchEffect,
                                        startSeconds = game.time,
                                        targetId = victim.id
                                    )
                                }
                                feedback?.onGameEvent(
                                    event, HUMAN_ID,
                                    thief?.catchEffect?.emojiIndex ?: 0
                                )
                            }

                            is GameEvent.BombPassed -> {
                                // Effekt des Weitergebenden am Empfänger.
                                val from = game.playerById(event.fromId)
                                val to = game.playerById(event.toId)
                                if (from != null && to != null) {
                                    effects = effects + ActiveCatchEffect(
                                        pos = to.pos,
                                        effect = from.catchEffect,
                                        startSeconds = game.time,
                                        targetId = to.id
                                    )
                                }
                                feedback?.onGameEvent(
                                    event, HUMAN_ID,
                                    from?.catchEffect?.emojiIndex ?: 0
                                )
                            }

                            is GameEvent.BombExploded -> {
                                // Explosion immer als 💣-Signatur.
                                val carrier = game.playerById(event.playerId)
                                if (carrier != null) {
                                    effects = effects + ActiveCatchEffect(
                                        pos = carrier.pos,
                                        effect = CatchEffect(BOMB_EFFECT_INDEX),
                                        startSeconds = game.time,
                                        targetId = carrier.id
                                    )
                                }
                                feedback?.onGameEvent(
                                    event, HUMAN_ID, BOMB_EFFECT_INDEX
                                )
                            }

                            GameEvent.RoundOver -> Unit
                        }
                    }
                    effects = effects.filter { !it.isDone(game.time) }
                    // Letzte 10 Sekunden: leises Ticken pro Sekunde.
                    if (game.phase == GamePhase.RUNNING &&
                        game.timeLeft in 0.05..10.0
                    ) {
                        val second = ceil(game.timeLeft).toInt()
                        if (second != lastTimeTickSecond) {
                            lastTimeTickSecond = second
                            feedback?.play(SoundId.TIME_TICK)
                        }
                    }
                    // Bombe tickt dringend: nur für den Träger, leise,
                    // Intervall schrumpft mit der Dringlichkeit.
                    val humanNow = game.playerById(HUMAN_ID)
                    if (game.phase == GamePhase.RUNNING &&
                        humanNow?.role == Role.BOMB &&
                        game.bombUrgency > 0.55
                    ) {
                        val interval = 0.85 - game.bombUrgency * 0.55
                        if (game.time - lastBombTickAt >= interval) {
                            lastBombTickAt = game.time
                            feedback?.play(SoundId.BOMB_TICK)
                        }
                    }
                }
                lastFrame = frame
                tick++
            }
            if (game.phase == GamePhase.FINISHED) {
                finishedFrames++
                if (finishedFrames > 45) {
                    onRoundEnd(game)
                    break
                }
            }
        }
    }

    // tick lesen, damit die UI jeden Frame neu zeichnet.
    if (tick < 0) return

    val human = game.playerById(HUMAN_ID)!!

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 14.dp, vertical = 10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            RemainingTimeBadge(
                timeLeftSeconds = game.timeLeft,
                roundSeconds = game.roundSeconds,
                modifier = Modifier.width(118.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            // Live-Platzierung (bei Party zusätzlich Gesamt-Platz).
            val roundScores = game.players.associate { it.id to it.score }
            RankPill(
                rank = liveRank(roundScores, HUMAN_ID),
                totalRank = if (partyRound > 0) {
                    partyLiveRank(
                        partyTotals.toMap(), roundScores, HUMAN_ID
                    )
                } else {
                    null
                }
            )
            Spacer(modifier = Modifier.weight(1f))
            TextButton(onClick = onExit) { Text("Abbrechen") }
        }
        Row(modifier = Modifier.fillMaxWidth()) {
            ModePill(mode, partyRound)
        }

        val hint = modeHint(
            mode = mode,
            role = human.role,
            immune = human.isImmune(game.time),
            finished = game.phase == GamePhase.FINISHED
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(
                    if (human.role == Role.CATCHER || human.role == Role.BOMB) {
                    Color(0xFFFFE0E0)
                } else {
                    Color(0xFFEAF7E3)
                }
                )
                .padding(vertical = 8.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(hint, fontSize = 17.sp, fontWeight = FontWeight.Bold, color = Color(0xFF3B2F2F))
        }

        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
        ArenaCanvas(
            players = game.players.map { player ->
                RenderPlayer(
                    id = player.id,
                    name = player.name,
                    figure = player.figure,
                    pos = player.pos,
                    vel = player.vel,
                    role = player.role,
                    immune = player.isImmune(game.time),
                    bombUrgency = if (player.role == Role.BOMB) {
                        game.bombUrgency
                    } else {
                        0.0
                    }
                )
            },
            fieldRadius = game.fieldRadius,
            time = game.time,
            mode = mode,
            effects = effects,
            effectTime = game.time,
            ownId = HUMAN_ID,
            inputVector = if (joystickValue.value.length > 0.05) {
                joystickValue.value
            } else {
                arenaTouchValue.value
            },
            onTouchInput = { arenaTouchValue.value = it },
            modifier = Modifier.fillMaxSize()
        )
        CountdownOverlay(
            remainingSeconds = countdownRemaining,
            modifier = Modifier.fillMaxSize()
        )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (joystickSide == JoystickSide.LEFT) {
                Joystick(value = joystickValue)
                Spacer(modifier = Modifier.weight(1f))
                DashButton(
                    ready = human.dashReady(game.time),
                    remainingSeconds = (human.dashReadyAt - game.time).coerceAtLeast(0.0),
                    onDash = {
                        dashRequested.value = true
                        feedback?.play(SoundId.DASH)
                        feedback?.vibrate(Haptics.DASH)
                    }
                )
            } else {
                DashButton(
                    ready = human.dashReady(game.time),
                    remainingSeconds = (human.dashReadyAt - game.time).coerceAtLeast(0.0),
                    onDash = {
                        dashRequested.value = true
                        feedback?.play(SoundId.DASH)
                        feedback?.vibrate(Haptics.DASH)
                    }
                )
                Spacer(modifier = Modifier.weight(1f))
                Joystick(value = joystickValue)
            }
        }
    }
}

@Composable
fun DashButton(ready: Boolean, remainingSeconds: Double, onDash: () -> Unit) {
    val remaining = remainingSeconds
    val fraction = if (ready) 1f else (1.0 - remaining / Balance.DASH_COOLDOWN_SECONDS).toFloat()

    Box(
        modifier = Modifier
            .size(104.dp)
            .clip(CircleShape)
            .background(if (ready) Color(0xFFFFB84D) else Color(0xFFE8DFCF))
            .border(3.dp, Color(0xFFE08A2E), CircleShape)
            .clickable(enabled = ready) { onDash() },
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            if (!ready) {
                drawArc(
                    color = Color(0xFFFFB84D),
                    startAngle = -90f,
                    sweepAngle = 360f * fraction,
                    useCenter = true,
                    size = size
                )
            }
        }
        Text(
            text = if (ready) "Flitz! 💨" else ceil(remaining).toInt().toString(),
            fontSize = if (ready) 19.sp else 26.sp,
            fontWeight = FontWeight.ExtraBold,
            color = Color(0xFF3B2F2F)
        )
    }
}

/** Kleine Modus-Pille oben im Spiel (bei Party mit Rundennummer). */
@Composable
fun ModePill(mode: GameModeType, partyRound: Int = 0) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(14.dp))
            .background(Color(0xFFFFF3D6))
            .border(1.5.dp, Color(0xFFE8DFCF), RoundedCornerShape(14.dp))
            .padding(horizontal = 10.dp, vertical = 4.dp)
    ) {
        Text(
            if (partyRound > 0) {
                "🎉 Runde $partyRound · ${mode.displayName}"
            } else {
                mode.displayName
            },
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

/** Hinweis-Text je Modus und eigener Rolle (niedlich-kindlich). */
fun modeHint(
    mode: GameModeType,
    role: Role?,
    immune: Boolean,
    finished: Boolean
): String = when {
    finished -> "Runde vorbei!"
    role == Role.FROZEN -> "Du bist versteinert! 🗿 Warte auf Rettung!"
    mode == GameModeType.INFECTION && role == Role.CATCHER ->
        "Du bist infiziert! 🦠 Fang die anderen an!"

    mode == GameModeType.INFECTION && immune -> "Du bist kurz geschützt ✨"
    mode == GameModeType.INFECTION -> "Lauf weg vor den Infizierten! 🦠"
    mode == GameModeType.FREEZE && role == Role.CATCHER ->
        "Du bist der Fänger! Versteinere alle! 🗿"

    mode == GameModeType.FREEZE && immune -> "Du bist kurz geschützt ✨"
    mode == GameModeType.FREEZE ->
        "Lauf weg – und befreie Versteinerte durch Berührung! 🗿"

    mode == GameModeType.CROWN && role == Role.CROWN ->
        "Du hast die Krone! 👑 Lauf weg und sammle Punkte!"

    mode == GameModeType.CROWN && immune -> "Klauschutz! ✨ Die Krone ist kurz sicher."
    mode == GameModeType.CROWN -> "Klau die Krone durch Berührung! 👑"
    mode == GameModeType.BOMB && role == Role.BOMB ->
        "Du hast die Bombe! 💣 Gib sie schnell weiter!"

    mode == GameModeType.BOMB -> "Lauf weg von der Bombe! 💣"
    role == Role.CATCHER -> "Du bist der Fänger! Fang die anderen! 🏃"
    immune -> "Du bist kurz geschützt ✨"
    else -> "Lauf weg vom roten Schal!"
}

@Composable
fun ArenaCanvas(
    players: List<RenderPlayer>,
    fieldRadius: Double,
    time: Double,
    ownId: Int,
    inputVector: Vec2,
    onTouchInput: (Vec2) -> Unit,
    modifier: Modifier = Modifier,
    mode: GameModeType = GameModeType.CLASSIC,
    effects: List<ActiveCatchEffect> = emptyList(),
    effectTime: Double = time
) {
    // Aktuelle Werte für den Pointer-Input (dessen Block läuft nur einmal).
    val ownPosState = rememberUpdatedState(
        players.firstOrNull { it.id == ownId }?.pos ?: Vec2.ZERO
    )
    val fieldRadiusState = rememberUpdatedState(fieldRadius)
    val onTouchInputState = rememberUpdatedState(onTouchInput)
    val textMeasurer = rememberTextMeasurer()
    val density = LocalDensity.current.density
    // Feste Blümchen-Deko auf der Wiese (deterministisch).
    val flowers = remember {
        val random = Random(42)
        List(26) {
            val angle = random.nextDouble() * 2.0 * Math.PI
            val dist = 0.15 + random.nextDouble() * 0.8
            Vec2(
                kotlin.math.cos(angle) * dist,
                sin(angle) * dist
            ) to random.nextInt(3)
        }
    }

    Canvas(
        modifier = modifier.pointerInput(Unit) {
            // Alternativ-Steuerung: Finger aufs Feld halten/ziehen,
            // die eigene Figur läuft in diese Richtung.
            awaitPointerEventScope {
                while (true) {
                    val down = awaitFirstDown()
                    down.consume()
                    var pressed = true
                    var position = down.position
                    while (pressed) {
                        val scale = (min(size.width, size.height) / 2f) /
                            (fieldRadiusState.value.toFloat() * 1.07f)
                        val center = Offset(size.width / 2f, size.height / 2f)
                        val ownPos = ownPosState.value
                        val ownPx = Offset(
                            center.x + ownPos.x.toFloat() * scale,
                            center.y + ownPos.y.toFloat() * scale
                        )
                        val delta = position - ownPx
                        val full = min(size.width, size.height) * 0.22f
                        onTouchInputState.value(
                            Vec2(
                                (delta.x / full).toDouble(),
                                (delta.y / full).toDouble()
                            ).clamped(1.0)
                        )
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == down.id }
                        if (change == null || !change.pressed) {
                            pressed = false
                        } else {
                            change.consume()
                            position = change.position
                        }
                    }
                    onTouchInputState.value(Vec2.ZERO)
                }
            }
        }
    ) {
        val scale = (min(size.width, size.height) / 2f) / (fieldRadius.toFloat() * 1.07f)
        val center = Offset(size.width / 2f, size.height / 2f)
        val fieldPx = fieldRadius.toFloat() * scale

        fun toPx(pos: Vec2): Offset =
            Offset(center.x + pos.x.toFloat() * scale, center.y + pos.y.toFloat() * scale)

        // Wiese: weiche Farbfläche mit Ringen und hellem Rand-Glanz.
        drawCircle(Color(0xFF8FD694).copy(alpha = 0.35f), fieldPx * 1.045f, center)
        drawCircle(Color(0xFF9BD97E), fieldPx, center)
        drawCircle(Color(0xFFAEE39A), fieldPx * 0.72f, center)
        drawCircle(Color(0xFF9BD97E), fieldPx * 0.45f, center)
        drawCircle(Color(0xFFAEE39A), fieldPx * 0.2f, center)
        drawCircle(
            color = Color.White.copy(alpha = 0.10f),
            radius = fieldPx * 0.55f,
            center = Offset(center.x - fieldPx * 0.25f, center.y - fieldPx * 0.3f)
        )
        drawCircle(
            color = Color.White,
            radius = fieldPx,
            center = center,
            style = Stroke(width = 5f)
        )
        drawCircle(
            color = Color(0xFF57A773),
            radius = fieldPx,
            center = center,
            style = Stroke(width = 2.5f)
        )

        val flowerColors = listOf(Color(0xFFFFAFCC), Color(0xFFFFD93D), Color.White)
        flowers.forEach { (pos, colorIndex) ->
            val px = toPx(pos * fieldRadius)
            // Blümchen mit fünf Blütenblättern, dezent.
            for (petal in 0 until 5) {
                val angle = petal * 2.0 * Math.PI / 5.0
                drawCircle(
                    flowerColors[colorIndex].copy(alpha = 0.85f),
                    3.4f,
                    Offset(
                        px.x + (kotlin.math.cos(angle) * 4.2).toFloat(),
                        px.y + (sin(angle) * 4.2).toFloat()
                    )
                )
            }
            drawCircle(Color(0xFFFFB703), 2.4f, px)
        }
        // Grasbüschel am Rand (kleine Striche, stören die Lesbarkeit nicht).
        for (i in 0 until 36) {
            val angle = i * 2.0 * Math.PI / 36.0 + 0.09
            val base = toPx(
                Vec2(
                    kotlin.math.cos(angle) * fieldRadius * 0.965,
                    sin(angle) * fieldRadius * 0.965
                )
            )
            val tip = Offset(
                base.x + (kotlin.math.cos(angle) * -7.0).toFloat(),
                base.y + (sin(angle) * -7.0).toFloat() - 5f
            )
            drawLine(
                color = Color(0xFF57A773).copy(alpha = 0.55f),
                start = base,
                end = tip,
                strokeWidth = 2.5f
            )
        }

        val playerPx = Balance.PLAYER_RADIUS.toFloat() * scale
        val nameStyle = TextStyle(
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            color = Color(0xFF3B2F2F)
        )
        val bangStyle = TextStyle(
            fontSize = 26.sp,
            fontWeight = FontWeight.ExtraBold,
            color = Color(0xFFE63946)
        )

        // Von hinten nach vorne zeichnen (y-Reihenfolge).
        players.sortedBy { it.pos.y }.forEach { player ->
            // Effekt-Wirkung auf die gefangene Figur (Wackeln bei
            // 💣, Umarmungs-Druck bei 💖, Eis-Schleier bei ❄️).
            val effectFrame = effects
                .firstOrNull { it.targetId == player.id }
                ?.frame(effectTime)
            val squash = effectFrame?.squash?.toFloat() ?: 1f
            val shakePx = (effectFrame?.shakeX?.toFloat() ?: 0f) * playerPx
            val basePx = toPx(player.pos)
            val px = Offset(basePx.x + shakePx, basePx.y)
            val figurePx = playerPx * squash

            // Schatten
            drawOval(
                color = Color.Black.copy(alpha = 0.16f),
                topLeft = Offset(px.x - playerPx * 0.85f, px.y + playerPx * 0.68f),
                size = Size(playerPx * 1.7f, playerPx * 0.45f)
            )

            // Eigene Figur markieren
            if (player.id == ownId) {
                drawCircle(
                    color = Color.White.copy(alpha = 0.9f),
                    radius = playerPx * 1.22f,
                    center = px,
                    style = Stroke(width = 3.5f)
                )
            }

            // Schutzblase bei Immunität
            if (player.immune) {
                drawCircle(
                    color = Color(0xFF6EC6E8).copy(alpha = 0.35f),
                    radius = playerPx * 1.3f,
                    center = px
                )
            }

            // Goldener Ring für den Kronenträger.
            if (player.role == Role.CROWN) {
                val pulse = 1f + (sin(time * 5.0) * 0.06).toFloat()
                drawCircle(
                    color = Color(0xFFFFC300),
                    radius = playerPx * 1.28f * pulse,
                    center = px,
                    style = Stroke(width = 5f)
                )
                drawCircle(
                    color = Color(0xFFFFE082).copy(alpha = 0.35f),
                    radius = playerPx * 1.28f * pulse,
                    center = px
                )
            }

            // Roter Warnring für den Bombenträger, blinkt mit der
            // Dringlichkeit immer schneller (keine Sekundenanzeige).
            if (player.role == Role.BOMB) {
                val urgency = player.bombUrgency.coerceIn(0.0, 1.0)
                val blinkHz = 1.0 + urgency * 7.0
                val blink = 0.5 + 0.5 * sin(time * blinkHz * 2.0 * Math.PI)
                drawCircle(
                    color = Color(0xFFE63946).copy(
                        alpha = (0.25 + 0.65 * blink).toFloat()
                    ),
                    radius = playerPx * (1.22f + (blink * 0.14).toFloat()),
                    center = px,
                    style = Stroke(width = 5f)
                )
            }

            // Eingabe-Richtung anzeigen (sichtbares Feedback zur Steuerung)
            if (player.id == ownId && inputVector.length > 0.05) {
                val dir = inputVector.normalized()
                val tip = Offset(
                    px.x + dir.x.toFloat() * playerPx * 1.7f,
                    px.y + dir.y.toFloat() * playerPx * 1.7f
                )
                drawLine(
                    color = Color(0xFF2E7D4F),
                    start = px,
                    end = tip,
                    strokeWidth = 5f
                )
                drawCircle(Color(0xFF2E7D4F), radius = 8f, center = tip)
            }

            // Sockel für Versteinerte (Statuen-Look).
            if (player.role == Role.FROZEN) {
                drawRoundRect(
                    color = Color(0xFF8D8D8D),
                    topLeft = Offset(px.x - playerPx * 0.95f, px.y + playerPx * 0.72f),
                    size = Size(playerPx * 1.9f, playerPx * 0.42f),
                    cornerRadius = CornerRadius(6f, 6f)
                )
            }

            val speedRatio = (player.vel.length / Balance.BASE_SPEED).coerceIn(0.0, 1.5)
            val wobble = (sin(time * 15.0 + player.id * 1.7) * speedRatio).toFloat()
            drawFigure(player.figure, px, figurePx, player.role, wobble)

            // Farbschleier des Effekts (z. B. Eisblau bei ❄️).
            if (effectFrame != null && effectFrame.overlayAlpha > 0.01) {
                drawCircle(
                    color = Color(effectFrame.overlayArgb).copy(
                        alpha = effectFrame.overlayAlpha.toFloat()
                    ),
                    radius = figurePx * 1.18f,
                    center = px
                )
            }

            // Name über der Figur
            val nameLayout = textMeasurer.measure(AnnotatedString(player.name), nameStyle)
            val nameTopLeft = Offset(
                px.x - nameLayout.size.width / 2f,
                px.y - playerPx * 1.85f - nameLayout.size.height
            )
            drawRoundRect(
                color = Color.White.copy(alpha = 0.78f),
                topLeft = Offset(nameTopLeft.x - 6f, nameTopLeft.y - 2f),
                size = Size(
                    nameLayout.size.width + 12f,
                    nameLayout.size.height + 4f
                ),
                cornerRadius = CornerRadius(10f, 10f)
            )
            drawText(nameLayout, topLeft = nameTopLeft)

            // Rollen-Zeichen über dem Kopf (nicht nur Farbe):
            // „!“ Fänger, 🦠 Infizierte, 🗿 Versteinerte.
            val marker = when {
                player.role == Role.FROZEN -> "🗿"
                player.role == Role.CROWN -> "👑"
                player.role == Role.BOMB -> "💣"
                player.role == Role.CATCHER &&
                    mode == GameModeType.INFECTION -> "🦠"

                player.role == Role.CATCHER -> "!"
                else -> null
            }
            if (marker != null) {
                val markerLayout =
                    textMeasurer.measure(AnnotatedString(marker), bangStyle)
                val bounce = if (player.role == Role.FROZEN) {
                    0f
                } else {
                    (sin(time * 6.0) * 4.0).toFloat()
                }
                // Bombe blinkt immer schneller, je dringender es wird.
                val markerAlpha = if (player.role == Role.BOMB) {
                    val urgency = player.bombUrgency.coerceIn(0.0, 1.0)
                    val blinkHz = 1.0 + urgency * 7.0
                    (0.35 + 0.65 *
                        (0.5 + 0.5 * sin(time * blinkHz * 2.0 * Math.PI)))
                        .toFloat()
                } else {
                    1f
                }
                drawText(
                    markerLayout,
                    topLeft = Offset(
                        px.x - markerLayout.size.width / 2f,
                        nameTopLeft.y - markerLayout.size.height - 4f + bounce
                    ),
                    alpha = markerAlpha
                )
            }
        }

        // Fang-Effekte (Emojis des Fängers) über allem.
        drawCatchEffects(
            effects = effects,
            nowSeconds = effectTime,
            playerPx = playerPx,
            fontSizeSp = playerPx / density * 0.95f,
            textMeasurer = textMeasurer,
            toPx = { pos -> toPx(pos) }
        )
    }
}

/** Ein Eintrag auf dem Podium (Bot-Spiel wie LAN). */
data class ResultEntry(
    val name: String,
    val figure: FigureConfig,
    val score: Double,
    val isOwn: Boolean,
    /** Zusatzinfo, z. B. Kronenzeit/Klau-Aktionen. */
    val detail: String? = null
)

@Composable
fun ResultScreen(
    game: Game,
    onAgain: () -> Unit,
    onHome: () -> Unit,
    feedback: FeedbackPlayer? = null
) {
    ResultScreen(
        feedback = feedback,
        entries = game.ranking().map { player ->
            ResultEntry(
                player.name, player.figure, player.score,
                player.id == HUMAN_ID,
                detail = crownDetail(
                    game.modeType, player.crownSeconds, player.crownSteals
                )
            )
        },
        mode = game.modeType,
        endReason = game.endReason,
        onAgain = onAgain,
        onHome = onHome
    )
}

@Composable
fun ResultScreen(
    entries: List<ResultEntry>,
    feedback: FeedbackPlayer? = null,
    onAgain: (() -> Unit)?,
    mode: GameModeType = GameModeType.CLASSIC,
    endReason: EndReason? = null,
    onHome: () -> Unit,
    againLabel: String = "Nochmal! 🐾",
    homeLabel: String = "Zum Start",
    waitingText: String? = null,
    onSecondary: (() -> Unit)? = null,
    secondaryLabel: String = "",
    /** Party-Mix: Gesamtrangliste (leer = keine Party). */
    totalEntries: List<ResultEntry> = emptyList(),
    /** Party-Mix: Rundennummer (0 = keine Party). */
    partyRound: Int = 0,
    /** Party-Mix: bisherige Gesamtpunkte (für Gesamt-Platz live). */
    partyTotals: List<Pair<Int, Double>> = emptyList(),
    /** Party-Mix: angekündigter nächster Modus. */
    nextMode: GameModeType? = null
) {
    val ranking = entries
    val humanRank = ranking.indexOfFirst { it.isOwn } + 1
    val headline = when (humanRank) {
        1 -> "Du hast gewonnen! 🎉"
        2 -> "Knapp daneben – Platz 2! 🌟"
        3 -> "Platz 3, stark! 🌼"
        else -> "Runde vorbei! 🐾"
    }

    // Podium-Jingle + Haptik genau einmal beim Erscheinen.
    LaunchedEffect(Unit) {
        feedback?.play(
            if (humanRank == 1) SoundId.ROUND_END_WIN else SoundId.ROUND_END
        )
        feedback?.vibrate(Haptics.ROUND_END)
    }

    Box(modifier = Modifier.fillMaxSize()) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 22.dp, vertical = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text(headline, fontSize = 30.sp, fontWeight = FontWeight.ExtraBold, color = Color(0xFF2E7D4F))
        Text(
            text = (if (partyRound > 0) {
                "Party-Mix 🎉 Runde $partyRound · ${mode.displayName}"
            } else {
                mode.displayName
            }) + if (endReason != null) " · ${endReason.label}" else "",
            fontSize = 17.sp,
            fontWeight = FontWeight.Bold,
            color = Color(0xFF5D5348)
        )

        // Sieger-Figur groß
        ranking.firstOrNull()?.let { winner ->
            FigurePreview(figure = winner.figure, modifier = Modifier.size(150.dp))
            Text(
                "${winner.name} gewinnt mit ${winner.score.toInt()} Punkten! 🏆",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold
            )
        }

        Spacer(modifier = Modifier.height(4.dp))

        if (partyRound > 0) {
            Text(
                "Rundenpunkte",
                fontSize = 19.sp,
                fontWeight = FontWeight.ExtraBold,
                color = Color(0xFF2E7D4F)
            )
        }
        RankingRows(ranking)

        if (totalEntries.isNotEmpty()) {
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                "Gesamtrangliste 🎉",
                fontSize = 19.sp,
                fontWeight = FontWeight.ExtraBold,
                color = Color(0xFF2E7D4F)
            )
            RankingRows(totalEntries)
        }

        if (nextMode != null) {
            Text(
                "Nächste Runde: ${nextMode.displayName}",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF5D5348)
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        if (waitingText != null) {
            Text(
                waitingText,
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF5D5348)
            )
        }
        if (onAgain != null) {
            Button(
                onClick = onAgain,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(60.dp),
                shape = RoundedCornerShape(30.dp)
            ) {
                Text(againLabel, fontSize = 20.sp, fontWeight = FontWeight.Bold)
            }
        }
        if (onSecondary != null) {
            OutlinedButton(
                onClick = onSecondary,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp),
                shape = RoundedCornerShape(27.dp)
            ) {
                Text(secondaryLabel, fontSize = 17.sp)
            }
        }
        OutlinedButton(
            onClick = onHome,
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp),
            shape = RoundedCornerShape(27.dp)
        ) {
            Text(homeLabel, fontSize = 17.sp)
        }
    }
    ConfettiOverlay(modifier = Modifier.fillMaxSize())
    }
}

/** Ranglisten-Zeilen fürs Podium (Runde wie Party-Gesamt). */
@Composable
private fun RankingRows(ranking: List<ResultEntry>) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        ranking.forEachIndexed { index, player ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(
                        if (player.isOwn) Color(0xFFEAF7E3) else Color.White
                    )
                    .border(
                        1.5.dp,
                        if (player.isOwn) Color(0xFF8FD694) else Color(0xFFE8DFCF),
                        RoundedCornerShape(18.dp)
                    )
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = when (index) {
                        0 -> "🥇"
                        1 -> "🥈"
                        2 -> "🥉"
                        else -> "${index + 1}."
                    },
                    fontSize = 20.sp,
                    modifier = Modifier.width(40.dp)
                )
                FigurePreview(figure = player.figure, modifier = Modifier.size(46.dp))
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = player.name + if (player.isOwn) " (du)" else "",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )
                    if (player.detail != null) {
                        Text(
                            text = player.detail,
                            fontSize = 14.sp,
                            color = Color(0xFF5D5348)
                        )
                    }
                }
                Text(
                    "⭐ ${player.score.toInt()}",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

/** Kronenklau-Statistik fürs Podium (nur in diesem Modus). */
fun crownDetail(
    mode: GameModeType,
    crownSeconds: Double,
    crownSteals: Int
): String? = if (mode == GameModeType.CROWN) {
    "👑 ${crownSeconds.toInt()} s Krone · $crownSteals× geklaut"
} else {
    null
}
