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
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.github.shaeusler15.wuselfang.core.Accessory
import com.github.shaeusler15.wuselfang.core.Balance
import com.github.shaeusler15.wuselfang.core.BodyShape
import com.github.shaeusler15.wuselfang.core.BotController
import com.github.shaeusler15.wuselfang.core.ClassicMode
import com.github.shaeusler15.wuselfang.core.Ears
import com.github.shaeusler15.wuselfang.core.Eyes
import com.github.shaeusler15.wuselfang.core.FigureConfig
import com.github.shaeusler15.wuselfang.core.Game
import com.github.shaeusler15.wuselfang.core.GameEvent
import com.github.shaeusler15.wuselfang.core.GamePhase
import com.github.shaeusler15.wuselfang.core.Mouth
import com.github.shaeusler15.wuselfang.core.PlayerInput
import com.github.shaeusler15.wuselfang.core.PlayerProfile
import com.github.shaeusler15.wuselfang.core.PlayerState
import com.github.shaeusler15.wuselfang.core.Role
import com.github.shaeusler15.wuselfang.core.Vec2
import com.github.shaeusler15.wuselfang.data.JoystickSide
import kotlin.math.ceil
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

private const val HUMAN_ID = 0

private fun botPlayers(): List<PlayerState> = listOf(
    PlayerState(
        1, "Mimi",
        FigureConfig(0xFFFF8FA3, BodyShape.ROUND, Ears.ROUND, Eyes.HAPPY, Mouth.CAT, Accessory.BOW),
        isBot = true
    ),
    PlayerState(
        2, "Poldi",
        FigureConfig(0xFF6EC6E8, BodyShape.SQUARE, Ears.NONE, Eyes.DOTS, Mouth.GRIN, Accessory.CAP),
        isBot = true
    ),
    PlayerState(
        3, "Lotti",
        FigureConfig(0xFF7ED6A5, BodyShape.PEAR, Ears.ANTENNA, Eyes.STARS, Mouth.SMILE, Accessory.FLOWER),
        isBot = true
    ),
    PlayerState(
        4, "Fips",
        FigureConfig(0xFFFFF176, BodyShape.OVAL, Ears.HORNS, Eyes.DOTS, Mouth.OPEN, Accessory.PARTY_HAT),
        isBot = true
    ),
    PlayerState(
        5, "Nono",
        FigureConfig(0xFFB39DDB, BodyShape.ROUND, Ears.POINTY, Eyes.SLEEPY, Mouth.SMILE, Accessory.GLASSES),
        isBot = true
    )
)

@Composable
fun GameScreen(
    profile: PlayerProfile,
    joystickSide: JoystickSide,
    onRoundEnd: (Game) -> Unit,
    onExit: () -> Unit
) {
    val game = remember {
        val human = PlayerState(
            id = HUMAN_ID,
            name = profile.name.ifBlank { "Wusel" },
            figure = profile.figure,
            isBot = false
        )
        Game(
            players = listOf(human) + botPlayers(),
            mode = ClassicMode(),
            roundSeconds = Balance.DEFAULT_ROUND_SECONDS
        )
    }
    val botController = remember { BotController() }
    val joystickValue = remember { mutableStateOf(Vec2.ZERO) }
    val arenaTouchValue = remember { mutableStateOf(Vec2.ZERO) }
    val dashRequested = remember { mutableStateOf(false) }
    var paused by remember { mutableStateOf(false) }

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
    val haptic = LocalHapticFeedback.current
    var tick by remember { mutableIntStateOf(0) }

    LaunchedEffect(Unit) {
        var lastFrame = 0L
        var finishedFrames = 0
        while (true) {
            withFrameNanos { frame ->
                if (paused) {
                    lastFrame = 0L
                } else if (lastFrame != 0L) {
                    val dt = ((frame - lastFrame) / 1_000_000_000.0).coerceIn(0.0, 0.05)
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
                        if (event is GameEvent.Caught &&
                            (event.catcherId == HUMAN_ID || event.caughtId == HUMAN_ID)
                        ) {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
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
    val secondsLeft = ceil(game.timeLeft).toInt()
    val timeText = "%d:%02d".format(secondsLeft / 60, secondsLeft % 60)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 14.dp, vertical = 10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("⏰ $timeText", fontSize = 20.sp, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.width(16.dp))
            Text("⭐ ${human.score.toInt()}", fontSize = 20.sp, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.weight(1f))
            TextButton(onClick = onExit) { Text("Abbrechen") }
        }

        val hint = when {
            game.phase == GamePhase.FINISHED -> "Runde vorbei!"
            human.role == Role.CATCHER -> "Du bist der Fänger! Fang die anderen! 🏃"
            human.isImmune(game.time) -> "Du bist kurz geschützt ✨"
            else -> "Lauf weg vom roten Schal!"
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(
                    if (human.role == Role.CATCHER) Color(0xFFFFE0E0) else Color(0xFFEAF7E3)
                )
                .padding(vertical = 8.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(hint, fontSize = 17.sp, fontWeight = FontWeight.Bold, color = Color(0xFF3B2F2F))
        }

        ArenaCanvas(
            game = game,
            inputVector = if (joystickValue.value.length > 0.05) {
                joystickValue.value
            } else {
                arenaTouchValue.value
            },
            onTouchInput = { arenaTouchValue.value = it },
            modifier = Modifier.weight(1f).fillMaxWidth()
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (joystickSide == JoystickSide.LEFT) {
                Joystick(value = joystickValue)
                Spacer(modifier = Modifier.weight(1f))
                DashButton(game = game, human = human, onDash = { dashRequested.value = true })
            } else {
                DashButton(game = game, human = human, onDash = { dashRequested.value = true })
                Spacer(modifier = Modifier.weight(1f))
                Joystick(value = joystickValue)
            }
        }
    }
}

@Composable
private fun DashButton(game: Game, human: PlayerState, onDash: () -> Unit) {
    val ready = human.dashReady(game.time)
    val remaining = (human.dashReadyAt - game.time).coerceAtLeast(0.0)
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

@Composable
private fun ArenaCanvas(
    game: Game,
    inputVector: Vec2,
    onTouchInput: (Vec2) -> Unit,
    modifier: Modifier = Modifier
) {
    val textMeasurer = rememberTextMeasurer()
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
                            (game.fieldRadius.toFloat() * 1.07f)
                        val center = Offset(size.width / 2f, size.height / 2f)
                        val human = game.playerById(HUMAN_ID)
                        if (human != null) {
                            val humanPx = Offset(
                                center.x + human.pos.x.toFloat() * scale,
                                center.y + human.pos.y.toFloat() * scale
                            )
                            val delta = position - humanPx
                            val full = min(size.width, size.height) * 0.22f
                            onTouchInput(
                                Vec2(
                                    (delta.x / full).toDouble(),
                                    (delta.y / full).toDouble()
                                ).clamped(1.0)
                            )
                        }
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == down.id }
                        if (change == null || !change.pressed) {
                            pressed = false
                        } else {
                            change.consume()
                            position = change.position
                        }
                    }
                    onTouchInput(Vec2.ZERO)
                }
            }
        }
    ) {
        val scale = (min(size.width, size.height) / 2f) / (game.fieldRadius.toFloat() * 1.07f)
        val center = Offset(size.width / 2f, size.height / 2f)
        val fieldPx = game.fieldRadius.toFloat() * scale

        fun toPx(pos: Vec2): Offset =
            Offset(center.x + pos.x.toFloat() * scale, center.y + pos.y.toFloat() * scale)

        // Wiese mit Ringen
        drawCircle(Color(0xFF9BD97E), fieldPx, center)
        drawCircle(Color(0xFFAEE39A), fieldPx * 0.72f, center)
        drawCircle(Color(0xFF9BD97E), fieldPx * 0.45f, center)
        drawCircle(Color(0xFFAEE39A), fieldPx * 0.2f, center)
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
            val px = toPx(pos * game.fieldRadius)
            drawCircle(flowerColors[colorIndex], 4.5f, px)
            drawCircle(Color(0xFFFFB703), 2f, px)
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
        game.players.sortedBy { it.pos.y }.forEach { player ->
            val px = toPx(player.pos)

            // Schatten
            drawOval(
                color = Color.Black.copy(alpha = 0.16f),
                topLeft = Offset(px.x - playerPx * 0.85f, px.y + playerPx * 0.68f),
                size = Size(playerPx * 1.7f, playerPx * 0.45f)
            )

            // Eigene Figur markieren
            if (player.id == HUMAN_ID) {
                drawCircle(
                    color = Color.White.copy(alpha = 0.9f),
                    radius = playerPx * 1.22f,
                    center = px,
                    style = Stroke(width = 3.5f)
                )
            }

            // Schutzblase bei Immunität
            if (player.isImmune(game.time)) {
                drawCircle(
                    color = Color(0xFF6EC6E8).copy(alpha = 0.35f),
                    radius = playerPx * 1.3f,
                    center = px
                )
            }

            // Eingabe-Richtung anzeigen (sichtbares Feedback zur Steuerung)
            if (player.id == HUMAN_ID && inputVector.length > 0.05) {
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

            val speedRatio = (player.vel.length / Balance.BASE_SPEED).coerceIn(0.0, 1.5)
            val wobble = (sin(game.time * 15.0 + player.id * 1.7) * speedRatio).toFloat()
            drawFigure(player.figure, px, playerPx, player.role, wobble)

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

            // Fänger-Ausrufezeichen
            if (player.role == Role.CATCHER) {
                val bangLayout = textMeasurer.measure(AnnotatedString("!"), bangStyle)
                val bounce = (sin(game.time * 6.0) * 4.0).toFloat()
                drawText(
                    bangLayout,
                    topLeft = Offset(
                        px.x - bangLayout.size.width / 2f,
                        nameTopLeft.y - bangLayout.size.height - 4f + bounce
                    )
                )
            }
        }
    }
}

@Composable
fun ResultScreen(
    game: Game,
    onAgain: () -> Unit,
    onHome: () -> Unit
) {
    val ranking = game.ranking()
    val humanRank = ranking.indexOfFirst { it.id == HUMAN_ID } + 1
    val headline = when (humanRank) {
        1 -> "Du hast gewonnen! 🎉"
        2 -> "Knapp daneben – Platz 2! 🌟"
        3 -> "Platz 3, stark! 🌼"
        else -> "Runde vorbei! 🐾"
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 22.dp, vertical = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text(headline, fontSize = 30.sp, fontWeight = FontWeight.ExtraBold, color = Color(0xFF2E7D4F))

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

        ranking.forEachIndexed { index, player ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(
                        if (player.id == HUMAN_ID) Color(0xFFEAF7E3) else Color.White
                    )
                    .border(
                        1.5.dp,
                        if (player.id == HUMAN_ID) Color(0xFF8FD694) else Color(0xFFE8DFCF),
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
                Text(
                    text = player.name + if (player.id == HUMAN_ID) " (du)" else "",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                Text("⭐ ${player.score.toInt()}", fontSize = 18.sp, fontWeight = FontWeight.Bold)
            }
        }

        Spacer(modifier = Modifier.weight(1f))

        Button(
            onClick = onAgain,
            modifier = Modifier
                .fillMaxWidth()
                .height(60.dp),
            shape = RoundedCornerShape(30.dp)
        ) {
            Text("Nochmal! 🐾", fontSize = 20.sp, fontWeight = FontWeight.Bold)
        }
        OutlinedButton(
            onClick = onHome,
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp),
            shape = RoundedCornerShape(27.dp)
        ) {
            Text("Zum Start", fontSize = 17.sp)
        }
    }
}
