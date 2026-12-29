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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import kotlinx.coroutines.delay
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
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.github.shaeusler15.wuselfang.core.PodiumGuard
import com.github.shaeusler15.wuselfang.core.AccessibilityLogic
import com.github.shaeusler15.wuselfang.core.NameHygiene
import com.github.shaeusler15.wuselfang.core.Balance
import com.github.shaeusler15.wuselfang.core.CameraLogic
import com.github.shaeusler15.wuselfang.core.CameraMode
import com.github.shaeusler15.wuselfang.core.ThreeDControlLogic
import com.github.shaeusler15.wuselfang.core.ThreeDControlMode
import com.github.shaeusler15.wuselfang.core.CameraView
import com.github.shaeusler15.wuselfang.core.FieldSnack
import com.github.shaeusler15.wuselfang.core.SnackKind
import com.github.shaeusler15.wuselfang.core.ArenaForm
import com.github.shaeusler15.wuselfang.core.ArenaShape
import com.github.shaeusler15.wuselfang.core.preferredInput
import com.github.shaeusler15.wuselfang.core.CatchEffect
import com.github.shaeusler15.wuselfang.core.Cheat
import com.github.shaeusler15.wuselfang.core.CheatLogic
import com.github.shaeusler15.wuselfang.core.ControlSettings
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
import com.github.shaeusler15.wuselfang.core.ModifierSettings
import com.github.shaeusler15.wuselfang.core.Mouth
import com.github.shaeusler15.wuselfang.core.Obstacle
import com.github.shaeusler15.wuselfang.core.ObstacleKind
import com.github.shaeusler15.wuselfang.core.PowerUpKind
import com.github.shaeusler15.wuselfang.core.SafeIsland
import com.github.shaeusler15.wuselfang.core.PlayerInput
import com.github.shaeusler15.wuselfang.core.PlayerProfile
import com.github.shaeusler15.wuselfang.core.Haptics
import com.github.shaeusler15.wuselfang.core.KidSayings
import com.github.shaeusler15.wuselfang.core.LifetimeLogic
import com.github.shaeusler15.wuselfang.core.SessionState
import com.github.shaeusler15.wuselfang.core.OwnRoundStats
import com.github.shaeusler15.wuselfang.core.OwnWuselVisibility
import com.github.shaeusler15.wuselfang.core.PingLogic
import com.github.shaeusler15.wuselfang.core.PlayerRoundStats
import com.github.shaeusler15.wuselfang.core.Sticker
import com.github.shaeusler15.wuselfang.core.assignTitles
import com.github.shaeusler15.wuselfang.core.liveRank
import com.github.shaeusler15.wuselfang.core.partyLiveRank
import com.github.shaeusler15.wuselfang.core.PlayerState
import com.github.shaeusler15.wuselfang.core.RoundCountdown
import com.github.shaeusler15.wuselfang.core.SoundId
import com.github.shaeusler15.wuselfang.core.Role
import com.github.shaeusler15.wuselfang.core.Vec2
import com.github.shaeusler15.wuselfang.data.JoystickSide
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.atan2
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

private const val HUMAN_ID = 0

/** Welt-/Bild-Punkt (core) → Compose-Offset. */
private fun Vec2.toOffset(): Offset =
    Offset(x.toFloat(), y.toFloat())

/** Effekt-Index der 💣-Signatur (Explosion). */
const val BOMB_EFFECT_INDEX = 11

private fun botPlayers(count: Int): List<PlayerState> =
    botRoster().take(Balance.clampTrainingBots(count))
        .mapIndexed { index, botProfile ->
            PlayerState(
                index + 1, botProfile.name, botProfile.figure,
                isBot = true, catchEffect = botProfile.catchEffect,
                personality = botProfile.personality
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
    val bombUrgency: Double = 0.0,
    /** Freimal: steht die Figur auf der Insel? */
    val onSafeIsland: Boolean = false,
    /** Freimal-Schutz aktiv (Ring + 🏝️-Badge über der Figur). */
    val islandProtected: Boolean = false,
    /** Rest-Schutzzeit auf dem Freimal in Sekunden. */
    val islandProtectionLeft: Double = 0.0,
    /** Rest-Abklingzeit des Freimals in Sekunden. */
    val islandCooldownLeft: Double = 0.0,
    /** Schutzschild bereit (🛡️-Badge + Blase). */
    val hasShield: Boolean = false,
    /** Restzeit Turbo-Schuh in Sekunden (0 = keiner). */
    val turboLeft: Double = 0.0,
    /** Restzeit Doppelpunkte in Sekunden (0 = keine). */
    val doublePointsLeft: Double = 0.0,
    /** Getragenes besonderes Item (Naschen, goldener Ring). */
    val carriedTreat: SnackKind? = null,
    /** Wirkende Cheats (dezent als Badge). */
    val cheats: Set<Cheat> = emptySet(),
    val lastPlaceCheat: Cheat? = null,
    /** Spur-Positionen (Cheat). */
    val trail: List<Vec2> = emptyList()
)

/** Leckerei, wie die Arena sie zeichnet (Training + LAN). */
data class RenderSnack(
    val id: Int,
    val pos: Vec2,
    val kind: SnackKind,
    val remainingSeconds: Double,
    val dropped: Boolean = false
) {
    companion object {
        fun fromField(snack: FieldSnack, now: Double): RenderSnack =
            RenderSnack(
                snack.id, snack.pos, snack.kind,
                snack.remainingSeconds(now), snack.dropped
            )
    }
}

/** Punkte-Popup über einer Figur (Naschen, steigt + verblasst). */
data class ScorePopup(
    val pos: Vec2,
    val text: String,
    val startSeconds: Double,
    val targetId: Int = -1
) {
    fun isDone(now: Double): Boolean = now - startSeconds > 0.95
}

/** Power-up-Sternchen, wie die Arena es zeichnet (Training + LAN). */
data class RenderPowerUp(
    val pos: Vec2,
    val kind: PowerUpKind,
    /** Restzeit bis zum Verschwinden in Sekunden. */
    val remainingSeconds: Double,
    /** Gesamt-Lebensdauer für den Restzeit-Ring. */
    val totalSeconds: Double = Balance.POWER_UP_LIFETIME_SECONDS
)

@Composable
fun GameScreen(
    profile: PlayerProfile,
    feedback: FeedbackPlayer? = null,
    joystickSide: JoystickSide,
    controls: ControlSettings = ControlSettings(),
    roundSeconds: Int = Balance.DEFAULT_ROUND_SECONDS.toInt(),
    botSkill: BotSkill = BotSkill.FLOTT,
    botCount: Int = Balance.DEFAULT_TRAINING_BOTS,
    mode: GameModeType = GameModeType.CLASSIC,
    /** Party-Mix: Rundennummer (0 = keine Party). */
    partyRound: Int = 0,
    /** Party-Mix: bisherige Gesamtpunkte (für Gesamt-Platz live). */
    partyTotals: List<Pair<Int, Double>> = emptyList(),
    /** Gewählte Extras (Schrumpfen/Freimal/Hindernisse/Power-ups). */
    modifiers: ModifierSettings = ModifierSettings.NONE,
    arenaForm: ArenaForm = ArenaForm.DEFAULT,
    /** Eltern-Timer für die Kopfzeile, falls aktiv (v0.7.4). */
    parentTimerText: String? = null,
    parentTimerAlert: Boolean = false,
    /** Kamera pro Spieler (v0.9.0), nur lokale Ansicht. */
    cameraMode: CameraMode = CameraMode.DEFAULT,
    onToggleCamera: (() -> Unit)? = null,
    threeDControlMode: ThreeDControlMode =
        ThreeDControlMode.DEFAULT,
    onCycleThreeDControl: (() -> Unit)? = null,
    /** Nur Tests: Spielzeit raffen (Standard 1 = Echtzeit). */
    timeScale: Double = 1.0,
    /** Live-Rang zeigen (v0.20.0, ausblendbar)? */
    showLiveRank: Boolean = true,
    onRoundEnd: (Game) -> Unit,
    onExit: () -> Unit
) {
    val game = remember {
        val human = PlayerState(
            id = HUMAN_ID,
            name = profile.name.ifBlank { "Wusel" },
            figure = profile.figure,
            isBot = false,
            catchEffect = profile.catchEffect,
            personality = profile.personality,
            cheats = profile.cheats
        )
        Game(
            players = listOf(human) + botPlayers(botCount),
            mode = mode.create(),
            roundSeconds = roundSeconds.toDouble(),
            modifiers = modifiers,
            arenaForm = arenaForm
        )
    }
    val botController = remember { BotController(skill = botSkill) }
    val joystickValue = remember { mutableStateOf(Vec2.ZERO) }
    val arenaTouchValue = remember { mutableStateOf(Vec2.ZERO) }
    // Gemeinsame 3D-Blickrichtung (v0.15.0): Arena setzt sie,
    // Eingabe wird damit bildschirmrelativ gedreht.
    val threeDHeading = remember {
        mutableStateOf(ThreeDControlLogic.FIXED_HEADING_RAD)
    }
    val cameraModeForInput = rememberUpdatedState(cameraMode)
    fun worldInput(raw: Vec2): Vec2 =
        if (cameraModeForInput.value == CameraMode.THREE_D) {
            ThreeDControlLogic.screenInputToWorld(
                raw, threeDHeading.value
            )
        } else {
            raw
        }
    val dashRequested = remember { mutableStateOf(false) }
    var paused by remember { mutableStateOf(false) }
    // Laufende Fang-Effekte (Emoji-Animationen in der Arena).
    var effects by remember { mutableStateOf<List<ActiveCatchEffect>>(emptyList()) }
    // Laufende Modifier-Animationen (Sternchen/Schild-Abpraller).
    var modifierBursts by remember {
        mutableStateOf<List<ModifierBurst>>(emptyList())
    }
    // Punkte-Popups vom Naschen.
    var scorePopups by remember {
        mutableStateOf<List<ScorePopup>>(emptyList())
    }
    // TalkBack-Ansage (v0.20.0): Rolle/Fang/Zeit.
    var announcement by remember {
        mutableStateOf(AccessibilityLogic.roundStartAnnouncement(mode))
    }
    // Zustandsübergänge für Freimal-/Schrumpf-Sounds (nur eigene
    // Figur, dosiert): null = noch nicht beobachtet.
    val islandProtectedBefore = remember { mutableStateOf<Boolean?>(null) }
    val shrinkAnnounced = remember { mutableStateOf(false) }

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
        mutableStateOf(RoundCountdown.TOTAL_SECONDS)
    }
    var lastTimeTickSecond by remember { mutableIntStateOf(-1) }
    var lastBombTickAt by remember { mutableStateOf(0.0) }

    LaunchedEffect(Unit) {
        // Erster Countdown-Tick für die „3“.
        feedback?.play(SoundId.COUNTDOWN_TICK)
        feedback?.vibrate(Haptics.COUNTDOWN_TICK)
        var lastFrame = 0L
        var finishedSinceNanos = 0L
        while (true) {
            withFrameNanos { frame ->
                if (paused) {
                    lastFrame = 0L
                } else if (lastFrame != 0L) {
                    // dt-Kappe gegen Tunneln bei Jank; timeScale
                    // (Tests) danach, Schritt unten subgeteilt.
                    val dt = ((frame - lastFrame) / 1_000_000_000.0)
                        .coerceIn(0.0, 0.05) * timeScale.coerceAtLeast(0.1)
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
                    val moveInput = worldInput(
                        preferredInput(
                            joystickValue.value,
                            arenaTouchValue.value
                        )
                    )
                    inputs[HUMAN_ID] = PlayerInput(
                        move = moveInput,
                        dash = dashRequested.value
                    )
                    dashRequested.value = false
                    // Subschritte <= 50 ms: Physik bleibt gleich,
                    // auch wenn Tests die Zeit raffen.
                    var remaining = dt
                    while (remaining > 0.0) {
                        val stepDt = minOf(remaining, 0.05)
                        game.step(stepDt, inputs)
                        remaining -= stepDt
                    }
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
                                        targetId = caught.id,
                                        stoneFreeze = event.frozen
                                    )
                                }
                                feedback?.onGameEvent(
                                    event, HUMAN_ID,
                                    catcher?.catchEffect?.emojiIndex ?: 0
                                )
                                if (event.catcherId == HUMAN_ID &&
                                    caught != null
                                ) {
                                    announcement =
                                        AccessibilityLogic
                                            .caughtAnnouncement(
                                                caught.name
                                            )
                                } else if (
                                    event.caughtId == HUMAN_ID &&
                                    catcher != null
                                ) {
                                    announcement =
                                        AccessibilityLogic
                                            .wasCaughtAnnouncement(
                                                catcher.name
                                            )
                                }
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
                                if (event.freedId == HUMAN_ID &&
                                    rescuer != null
                                ) {
                                    announcement =
                                        AccessibilityLogic
                                            .freedAnnouncement(
                                                rescuer.name
                                            )
                                } else if (
                                    event.rescuerId == HUMAN_ID &&
                                    freed != null
                                ) {
                                    announcement =
                                        AccessibilityLogic
                                            .freedOtherAnnouncement(
                                                freed.name
                                            )
                                }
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

                            is GameEvent.PowerUpCollected -> {
                                // Sternchen-Animation am Einsammler
                                // (nicht der Fang-Effekt), Sound/
                                // Haptik über onGameEvent.
                                val collector =
                                    game.playerById(event.playerId)
                                if (collector != null) {
                                    modifierBursts = modifierBursts +
                                        ModifierBurst(
                                            pos = collector.pos,
                                            emoji = event.kind.emoji,
                                            startSeconds = game.time,
                                            targetId = collector.id
                                        )
                                }
                                feedback?.onGameEvent(
                                    event, HUMAN_ID, 0
                                )
                            }

                            is GameEvent.ShieldBlocked -> {
                                // Schild-Animation am Opfer (🛡️+💥),
                                // nicht der Effekt des Angreifers.
                                val victim =
                                    game.playerById(event.victimId)
                                if (victim != null) {
                                    modifierBursts = modifierBursts +
                                        ModifierBurst(
                                            pos = victim.pos,
                                            emoji = "🛡️",
                                            startSeconds = game.time,
                                            targetId = victim.id,
                                            shieldBlock = true
                                        )
                                }
                                feedback?.onGameEvent(
                                    event, HUMAN_ID, 0
                                )
                            }

                            is GameEvent.SnackEaten -> {
                                val eater =
                                    game.playerById(event.playerId)
                                if (eater != null) {
                                    scorePopups = scorePopups +
                                        ScorePopup(
                                            pos = eater.pos,
                                            text = "+${event.points.toInt()} " +
                                                event.kind.emoji,
                                            startSeconds = game.time,
                                            targetId = eater.id
                                        )
                                }
                                feedback?.onGameEvent(
                                    event, HUMAN_ID, 0
                                )
                            }

                            is GameEvent.TreatPickedUp -> {
                                val carrier =
                                    game.playerById(event.playerId)
                                if (carrier != null) {
                                    scorePopups = scorePopups +
                                        ScorePopup(
                                            pos = carrier.pos,
                                            text = "+${event.points.toInt()} " +
                                                event.kind.emoji,
                                            startSeconds = game.time,
                                            targetId = carrier.id
                                        )
                                    modifierBursts = modifierBursts +
                                        ModifierBurst(
                                            pos = carrier.pos,
                                            emoji = event.kind.emoji,
                                            startSeconds = game.time,
                                            targetId = carrier.id
                                        )
                                }
                                feedback?.onGameEvent(
                                    event, HUMAN_ID, 0
                                )
                            }

                            is GameEvent.TreatDropped -> {
                                val loser =
                                    game.playerById(event.playerId)
                                if (loser != null) {
                                    modifierBursts = modifierBursts +
                                        ModifierBurst(
                                            pos = loser.pos,
                                            emoji = event.kind.emoji,
                                            startSeconds = game.time,
                                            targetId = loser.id
                                        )
                                }
                                feedback?.onGameEvent(
                                    event, HUMAN_ID, 0
                                )
                            }

                            GameEvent.RoundOver -> Unit
                        }
                    }
                    effects = effects.filter { !it.isDone(game.time) }
                    modifierBursts = modifierBursts.filter {
                        !it.isDone(game.time)
                    }
                    scorePopups = scorePopups.filter {
                        !it.isDone(game.time)
                    }
                    // Freimal betreten/verlassen + Schrumpf-Start
                    // aus Zustandsübergängen ableiten (nur eigene
                    // Figur, je Übergang genau einmal).
                    val ownForSounds = game.playerById(HUMAN_ID)
                    if (ownForSounds != null &&
                        game.phase == GamePhase.RUNNING
                    ) {
                        val protectedNow = ownForSounds.islandProtected
                        val protectedBefore = islandProtectedBefore.value
                        if (protectedBefore != null &&
                            protectedNow != protectedBefore
                        ) {
                            if (protectedNow) {
                                feedback?.play(SoundId.SAFE_ISLAND)
                                feedback?.vibrate(Haptics.SAFE_ISLAND)
                            } else {
                                feedback?.play(SoundId.SAFE_ISLAND_END)
                            }
                        }
                        islandProtectedBefore.value = protectedNow
                    }
                    if (game.modifiers.shrinkingField &&
                        !shrinkAnnounced.value &&
                        game.shrinkFactor < 0.999
                    ) {
                        shrinkAnnounced.value = true
                        feedback?.play(SoundId.FIELD_SHRINK)
                    }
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
                // 0,75 s Echtzeit statt 45 Frames: auf langsamem
                // Emulator waren 45 Frames viele Sekunden pro Modus.
                if (finishedSinceNanos == 0L) {
                    finishedSinceNanos = System.nanoTime()
                } else if (System.nanoTime() - finishedSinceNanos >
                    750_000_000L / timeScale.coerceAtLeast(0.1).toLong().coerceAtLeast(1)
                ) {
                    onRoundEnd(game)
                    break
                }
            }
        }
    }

    // tick lesen, damit die UI jeden Frame neu zeichnet.
    if (tick < 0) return

    val human = game.playerById(HUMAN_ID)!!

    val hint = modeHint(
        mode = mode,
        role = human.role,
        immune = human.isImmune(game.time),
        finished = game.phase == GamePhase.FINISHED,
        islandProtected = human.islandProtected
    )
    // Haptik, wenn der Dash wieder bereit ist (v0.7.1).
    var dashWasReady by remember { mutableStateOf(true) }
    val dashReadyNow = human.dashReady(game.time)
    LaunchedEffect(dashReadyNow) {
        if (dashReadyNow && !dashWasReady) {
            feedback?.vibrate(Haptics.DASH_READY)
        }
        dashWasReady = dashReadyNow
    }
    // TalkBack: eigene Rolle und feste Zeitpunkte.
    var lastRole by remember { mutableStateOf(human.role) }
    LaunchedEffect(human.role) {
        if (human.role != lastRole) {
            lastRole = human.role
            announcement =
                AccessibilityLogic.roleAnnouncement(human.role)
        }
    }
    val secondsLeft = ceil(game.timeLeft).toInt()
    LaunchedEffect(secondsLeft) {
        AccessibilityLogic.timeAnnouncement(secondsLeft)
            ?.let { announcement = it }
    }
    GameLayout(
        roundKey = System.identityHashCode(game),
        exitLabel = "Abbrechen",
        onExit = onExit,
        joystickSide = joystickSide,
        joystickValue = joystickValue,
        dashReady = human.dashReady(game.time),
        dashRemainingSeconds =
            (human.dashReadyAt - game.time).coerceAtLeast(0.0),
        onDash = {
            dashRequested.value = true
            feedback?.play(SoundId.DASH)
            feedback?.vibrate(Haptics.DASH)
        },
        parentTimerText = parentTimerText,
        parentTimerAlert = parentTimerAlert,
        cameraMode = cameraMode,
        onToggleCamera = onToggleCamera,
        threeDControlMode = threeDControlMode,
        onCycleThreeDControl = onCycleThreeDControl,
        onLookDrag = { dragXPx ->
            threeDHeading.value =
                ThreeDControlLogic.yawAfterDrag(
                    threeDHeading.value, dragXPx
                )
        },
        hud = {
            // Kompakte Kopfzeile (v0.7.4): Restzeit + Platz
            // in einer Zeile, bricht auf schmalen Displays
            // um statt abzuschneiden.
            RemainingTimeBadge(
                timeLeftSeconds = game.timeLeft,
                roundSeconds = game.roundSeconds,
                modifier = Modifier.width(104.dp)
            )
            val roundScores =
                game.players.associate { it.id to it.score }
            if (showLiveRank) RankPill(
                rank = liveRank(roundScores, HUMAN_ID),
                totalRank = if (partyRound > 0) {
                    partyLiveRank(
                        partyTotals.toMap(), roundScores, HUMAN_ID
                    )
                } else {
                    null
                }
            )
        },
        pills = {
            ModePill(mode, partyRound)
            ModifierPill(game.modifiers)
        },
        hintText = hint,
        hintAlert = human.role == Role.CATCHER ||
            human.role == Role.BOMB,
        controls = controls,
        onSwipeDash = { direction ->
            // Wisch-Dash: Richtung als Input setzen, dann Dash –
            // die Simulation nutzt beides im nächsten Tick.
            joystickValue.value = direction
            dashRequested.value = true
            feedback?.play(SoundId.DASH)
            feedback?.vibrate(Haptics.DASH)
        },
        arena = {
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
                },
                onSafeIsland = player.onSafeIsland,
                islandProtected = player.islandProtected,
                islandProtectionLeft =
                    player.islandProtectionLeft(game.time),
                islandCooldownLeft =
                    player.islandCooldownLeft(game.time),
                hasShield = player.hasShield,
                turboLeft = player.turboLeft(game.time),
                doublePointsLeft = player.doublePointsLeft(game.time),
                carriedTreat = player.carriedTreat,
                cheats = game.activeCheats(player),
                lastPlaceCheat = if (game.cheatsEnabled) {
                    player.lastPlaceCheat
                } else {
                    null
                },
                trail = if (game.cheatsEnabled) {
                    player.trailTracker.trail
                } else {
                    emptyList()
                }
            )
        },
        fieldRadius = game.fieldRadius,
        baseFieldRadius = game.baseFieldRadius,
        modifiers = game.modifiers,
        arenaForm = game.arenaForm,
        safeIsland = game.safeIsland,
        obstacles = game.obstacles,
        powerUp = game.powerUp?.let { star ->
            RenderPowerUp(
                pos = star.pos,
                kind = star.kind,
                remainingSeconds = star.remainingSeconds(game.time)
            )
        },
        modifierBursts = modifierBursts,
        snacks = game.snacks.map {
            RenderSnack.fromField(it, game.time)
        },
        scorePopups = scorePopups,
        cameraMode = cameraMode,
        threeDControlMode = threeDControlMode,
        threeDHeadingState = threeDHeading,
        time = game.time,
        mode = mode,
        effects = effects,
        effectTime = game.time,
        ownId = HUMAN_ID,
        inputVector = worldInput(
            preferredInput(
                joystickValue.value,
                arenaTouchValue.value
            )
        ),
        onTouchInput = { arenaTouchValue.value = it },
        modifier = Modifier.fillMaxSize()
    )
    CountdownOverlay(
        remainingSeconds = countdownRemaining,
        modifier = Modifier.fillMaxSize()
    )
    TalkBackAnnouncement(announcement)
        }
    )
}

@Composable
fun DashButton(
    ready: Boolean,
    remainingSeconds: Double,
    onDash: () -> Unit,
    compact: Boolean = false
) {
    val remaining = remainingSeconds
    val fraction = if (ready) 1f else (1.0 - remaining / Balance.DASH_COOLDOWN_SECONDS).toFloat()

    Box(
        modifier = Modifier
            .size(if (compact) 60.dp else 68.dp)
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
            text = if (ready) "💨" else ceil(remaining).toInt().toString(),
            fontSize = if (ready) 30.sp else 24.sp,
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
            .padding(horizontal = 8.dp, vertical = 3.dp)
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

/**
 * Ping-Pille im HUD (v0.18.4, Simon): Ampel + ms in der
 * Kopfzeile, damit man bei Lag weit weg vom Repeater
 * sieht, wie stabil/schnell die Verbindung ist. Client:
 * eigene Laufzeit zum Host; Host: langsamster Client.
 * Kein Wert (allein/Bots/alter Peer) = „⚪ – ms“.
 */
@Composable
fun PingPill(pingMs: Int?, pingAtNanos: Long) {
    val ageMs = if (pingAtNanos == 0L) {
        Long.MAX_VALUE
    } else {
        (System.nanoTime() - pingAtNanos) / 1_000_000L
    }
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(14.dp))
            .background(Color(0xFFFFF3D6))
            .border(1.5.dp, Color(0xFFE8DFCF), RoundedCornerShape(14.dp))
            .padding(horizontal = 8.dp, vertical = 3.dp)
    ) {
        Text(
            PingLogic.label(pingMs, ageMs),
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold,
            color = Color(0xFF3B2F2F)
        )
    }
}

/** Hinweis-Text je Modus und eigener Rolle (niedlich-kindlich). */
fun modeHint(
    mode: GameModeType,
    role: Role?,
    immune: Boolean,
    finished: Boolean,
    islandProtected: Boolean = false
): String = when {
    finished -> "Runde vorbei!"
    islandProtected ->
        "Freimal! 🏝️ Du bist kurz sicher – aber ohne Punkte!"
    role == Role.FROZEN ->
        "Du bist versteinert! 🗿 Jemand kann dich durch Berührung befreien!"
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

/**
 * Die Arena (Training + LAN gleich): Wiese, ggf. schrumpfendes
 * Feld, Freimal, Hindernisse, Power-up-Sternchen, Figuren mit
 * Effekt-Badges und Animationen.
 *
 * Skaliert wird auf [baseFieldRadius] (Feld ohne Schrumpfen),
 * damit das Schrumpfen sichtbar wird statt dass die Kamera
 * mitzoomt. [fieldRadius] ist der aktuelle, ggf. kleinere Radius.
 */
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
    effectTime: Double = time,
    baseFieldRadius: Double = fieldRadius,
    modifiers: ModifierSettings = ModifierSettings.NONE,
    arenaForm: ArenaForm = ArenaForm.DEFAULT,
    safeIsland: SafeIsland? = null,
    obstacles: List<Obstacle> = emptyList(),
    powerUp: RenderPowerUp? = null,
    modifierBursts: List<ModifierBurst> = emptyList(),
    burstTime: Double = effectTime,
    /** Leckereien auf dem Feld (Naschen 🍓). */
    snacks: List<RenderSnack> = emptyList(),
    scorePopups: List<ScorePopup> = emptyList(),
    /** Kamera pro Spieler (v0.9.0), nur lokale Ansicht. */
    cameraMode: CameraMode = CameraMode.DEFAULT,
    threeDControlMode: ThreeDControlMode =
        ThreeDControlMode.DEFAULT,
    threeDHeadingState:
        androidx.compose.runtime.MutableState<Double>? = null
) {
    // Echtes 3D (v0.11.0): eigener Renderer, gleiche Daten.
    if (cameraMode == CameraMode.THREE_D) {
        ThreeDArenaCanvas(
            players = players,
            snacks = snacks,
            obstacles = obstacles,
            safeIsland = safeIsland,
            powerUp = powerUp,
            fieldRadius = fieldRadius,
            baseFieldRadius = maxOf(baseFieldRadius, fieldRadius),
            ownId = ownId,
            time = time,
            arenaForm = arenaForm,
            modifier = modifier.fillMaxSize(),
            onTouchInput = onTouchInput,
            controlMode = threeDControlMode,
            headingState = threeDHeadingState
        )
        return
    }
    // Anzeige-Radius: Basis (ohne Schrumpfen), nie kleiner als
    // der aktuelle – alter Host ohne Basisradius zoomt wie früher.
    val displayRadius = maxOf(baseFieldRadius, fieldRadius)
        .coerceAtLeast(1.0)
    // Aktuelle Werte für den Pointer-Input (dessen Block läuft nur einmal).
    val ownPosState = rememberUpdatedState(
        players.firstOrNull { it.id == ownId }?.pos ?: Vec2.ZERO
    )
    val displayRadiusState = rememberUpdatedState(displayRadius)
    val onTouchInputState = rememberUpdatedState(onTouchInput)
    val textMeasurer = rememberTextMeasurer()
    // Text-Mess-Cache (v0.12.3): Namen/Badges/Marker wurden
    // jeden Frame neu vermessen – auf schwächeren Handys
    // spürbar. Gleiche Texte+Stile kommen aus dem Cache.
    val textLayoutCache = remember {
        HashMap<String, androidx.compose.ui.text.TextLayoutResult>()
    }
    val density = LocalDensity.current.density
    // Kamera-Mitte (Nah dran): fährt sanft hinter der eigenen
    // Figur her, eigener Bild-Takt gegen Ruckeln.
    var cameraCenter by remember { mutableStateOf<Vec2?>(null) }
    var lastCameraFrame by remember { mutableStateOf(0L) }
    val playersState = rememberUpdatedState(players)
    LaunchedEffect(cameraMode) {
        // Moduswechsel: sofort einrasten statt quer zu fahren.
        cameraCenter = null
        lastCameraFrame = 0L
    }
    LaunchedEffect(cameraMode, ownId) {
        if (cameraMode == CameraMode.CLOSE) {
            while (true) {
                withFrameNanos { frame ->
                    val own = playersState.value
                        .firstOrNull { it.id == ownId }
                    if (own != null) {
                        val current = cameraCenter
                        cameraCenter = if (current == null ||
                            lastCameraFrame == 0L
                        ) {
                            own.pos
                        } else {
                            val dt = ((frame - lastCameraFrame) /
                                1_000_000_000.0).coerceIn(0.0, 0.1)
                            CameraLogic.smoothCenter(
                                current, own.pos, dt
                            )
                        }
                        lastCameraFrame = frame
                    }
                }
            }
        }
    }
    val cameraCenterState = rememberUpdatedState(cameraCenter)
    val cameraModeState = rememberUpdatedState(cameraMode)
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
        modifier = modifier.fillMaxSize().pointerInput(Unit) {
            // Alternativ-Steuerung: Finger aufs Feld halten/ziehen,
            // die eigene Figur läuft in diese Richtung.
            awaitPointerEventScope {
                while (true) {
                    val down = awaitFirstDown()
                    down.consume()
                    var pressed = true
                    var position = down.position
                    while (pressed) {
                        val ownPos = ownPosState.value
                        val view = CameraLogic.viewFor(
                            mode = cameraModeState.value,
                            ownPos = cameraCenterState.value
                                ?: ownPos,
                            baseFieldRadius =
                                displayRadiusState.value,
                            screenWidthPx = size.width.toDouble(),
                            screenHeightPx = size.height.toDouble(),
                            arenaForm = arenaForm
                        )
                        val ownPx = view.worldToScreen(ownPos).toOffset()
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
        // Kamera (v0.9.0): Totale wie bisher, Nah dran zoomt
        // auf die eigene Figur und fährt mit. Alle Koordinaten
        // laufen über diese Sicht; Simulation unverändert.
        val ownPos = players.firstOrNull { it.id == ownId }?.pos
            ?: Vec2.ZERO
        val view = CameraLogic.viewFor(
            mode = cameraMode,
            ownPos = cameraCenter ?: ownPos,
            baseFieldRadius = displayRadius,
            screenWidthPx = size.width.toDouble(),
            screenHeightPx = size.height.toDouble(),
            arenaForm = arenaForm
        )
        val groundY = 1f
        val scale = view.scale.toFloat()
        val fieldPx = fieldRadius.toFloat() * scale
        val displayPx = displayRadius.toFloat() * scale

        fun toPx(pos: Vec2): Offset =
            view.worldToScreen(pos).toOffset()

        // Arena-Mitte in Weltkoordinaten (v0.12.1): Bei
        // „Nah dran“ wandert die ganze Wiese (Ringe, Rand,
        // Schrumpf-Ring) mit der Kamera statt statisch am
        // Bildschirm zu kleben – man spürt die Bewegung.
        // Totale/Schräg: Weltmitte = Bildschirmmitte.
        val center = toPx(Vec2.ZERO)

        // Boden-Rechteck (v0.18.5): radius = R*scale,
        // Halbmaße 0,80R x 1,20R, klare Ränder, runde Ecken.
        fun groundCircle(
            color: Color,
            radius: Float,
            at: Offset = center,
            style: androidx.compose.ui.graphics.drawscope.DrawStyle? =
                null
        ) {
            val halfW = radius *
                (ArenaShape.halfWidth(1.0, arenaForm)).toFloat()
            val halfH = radius *
                (ArenaShape.halfHeight(1.0, arenaForm)).toFloat()
            val corner = androidx.compose.ui.geometry.CornerRadius(
                28f, 28f
            )
            if (arenaForm == ArenaForm.ROUND) {
                if (style == null) {
                    drawCircle(color, radius, at)
                } else {
                    drawCircle(color, radius, at, style = style)
                }
            } else if (style == null) {
                drawRoundRect(
                    color = color,
                    topLeft = Offset(at.x - halfW, at.y - halfH),
                    size = Size(halfW * 2f, halfH * 2f),
                    cornerRadius = corner
                )
            } else {
                drawRoundRect(
                    color = color,
                    topLeft = Offset(at.x - halfW, at.y - halfH),
                    size = Size(halfW * 2f, halfH * 2f),
                    cornerRadius = corner,
                    style = style
                )
            }
        }

        // Nah dran: außerhalb der Arena dunkler, damit der
        // Arena-Rand im Ausschnitt klar erkennbar bleibt.
        if (cameraMode == CameraMode.CLOSE) {
            drawRect(
                color = Color(0xFF3E6B4F).copy(alpha = 0.55f),
                size = size
            )
        }

        // Wiese: weiche Farbfläche mit Ringen und hellem Rand-Glanz.
        // Immer in Basisgröße – das Schrumpfen legt danach eine
        // dunkle Schraffur über den verlorenen Außenring.
        groundCircle(
            Color(0xFF8FD694).copy(alpha = 0.35f), displayPx * 1.045f
        )
        groundCircle(Color(0xFF9BD97E), displayPx)
        groundCircle(Color(0xFFAEE39A), displayPx * 0.72f)
        groundCircle(Color(0xFF9BD97E), displayPx * 0.45f)
        groundCircle(Color(0xFFAEE39A), displayPx * 0.2f)
        groundCircle(
            Color.White.copy(alpha = 0.10f),
            displayPx * 0.55f,
            Offset(
                center.x - displayPx * 0.25f,
                center.y - displayPx * 0.3f * groundY
            )
        )
        groundCircle(
            Color.White, displayPx, center, Stroke(width = 5f)
        )
        groundCircle(
            Color(0xFF57A773), displayPx, center,
            Stroke(width = 2.5f)
        )

        // Weltverankerte Grasbüschel im Raster (v0.12.1):
        // Bei „Nah dran“ ziehen sie an der Figur vorbei und
        // machen Tempo/Richtung spürbar. Deterministisch,
        // nur sichtbare zeichnen.
        run {
            val step = displayRadius / 7.0
            var gx = -6
            while (gx <= 6) {
                var gy = -6
                while (gy <= 6) {
                    val world = Vec2(
                        gx * step + ((gx * 31 + gy * 17) % 5) * step * 0.07,
                        gy * step + ((gx * 13 + gy * 29) % 5) * step * 0.07
                    )
                    if (ArenaShape.contains(world, displayRadius * 0.94, form = arenaForm) &&
                        (cameraMode != CameraMode.CLOSE ||
                            view.isVisible(world, marginPx = 30.0))
                    ) {
                        val px = toPx(world)
                        val h = (scale * 1.6f).coerceIn(5f, 14f)
                        drawLine(
                            Color(0xFF57A773).copy(alpha = 0.5f),
                            Offset(px.x, px.y),
                            Offset(px.x - h * 0.35f, px.y - h),
                            strokeWidth = 2.2f
                        )
                        drawLine(
                            Color(0xFF57A773).copy(alpha = 0.5f),
                            Offset(px.x, px.y),
                            Offset(px.x + h * 0.35f, px.y - h * 0.85f),
                            strokeWidth = 2.2f
                        )
                    }
                    gy++
                }
                gx++
            }
        }

        val flowerColors = listOf(Color(0xFFFFAFCC), Color(0xFFFFD93D), Color.White)
        flowers.forEach { (pos, colorIndex) ->
            if (cameraMode == CameraMode.CLOSE &&
                !view.isVisible(Vec2(pos.x * ArenaShape.halfWidth(displayRadius, arenaForm), pos.y * ArenaShape.halfHeight(displayRadius, arenaForm)), marginPx = 40.0)
            ) {
                return@forEach
            }
            val px = toPx(
                Vec2(
                    pos.x * ArenaShape.halfWidth(displayRadius, arenaForm),
                    pos.y * ArenaShape.halfHeight(displayRadius, arenaForm)
                )
            )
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
                    kotlin.math.cos(angle) *
                        ArenaShape.halfWidth(displayRadius, arenaForm) * 0.965,
                    sin(angle) *
                        ArenaShape.halfHeight(displayRadius, arenaForm) * 0.965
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

        // Schrumpfendes Feld 🌀: Alles außerhalb des aktuellen
        // Radius wird dunkel/rot schraffiert, der neue Rand ist
        // deutlich rot-weiß. Die Kamera bleibt auf Basisgröße,
        // man sieht das Feld also wirklich kleiner werden.
        if (fieldPx < displayPx - 1.5f &&
            (modifiers.shrinkingField || fieldRadius < displayRadius)
        ) {
            val lostRing = Path().apply {
                fillType = PathFillType.EvenOdd
                val outerHalfW = displayPx *
                    ArenaShape.halfWidth(1.0, arenaForm).toFloat()
                val outerHalfH = displayPx *
                    ArenaShape.halfHeight(1.0, arenaForm).toFloat()
                val innerHalfW = fieldPx *
                    ArenaShape.halfWidth(1.0, arenaForm).toFloat()
                val innerHalfH = fieldPx *
                    ArenaShape.halfHeight(1.0, arenaForm).toFloat()
                if (arenaForm == ArenaForm.ROUND) {
                    addOval(
                        Rect(
                            center.x - outerHalfW,
                            center.y - outerHalfH,
                            center.x + outerHalfW,
                            center.y + outerHalfH
                        )
                    )
                    addOval(
                        Rect(
                            center.x - innerHalfW,
                            center.y - innerHalfH,
                            center.x + innerHalfW,
                            center.y + innerHalfH
                        )
                    )
                } else {
                    addRect(
                        Rect(
                            center.x - outerHalfW,
                            center.y - outerHalfH,
                            center.x + outerHalfW,
                            center.y + outerHalfH
                        )
                    )
                    addRect(
                        Rect(
                            center.x - innerHalfW,
                            center.y - innerHalfH,
                            center.x + innerHalfW,
                            center.y + innerHalfH
                        )
                    )
                }
            }
            drawPath(
                lostRing,
                Color(0xFF5B2333).copy(alpha = 0.52f)
            )
            clipPath(lostRing) {
                var hatch = -displayPx * 2f
                while (hatch < displayPx * 2f) {
                    drawLine(
                        color = Color(0xFFE63946).copy(alpha = 0.38f),
                        start = Offset(
                            center.x + hatch, center.y - displayPx
                        ),
                        end = Offset(
                            center.x + hatch + displayPx,
                            center.y + displayPx
                        ),
                        strokeWidth = 6f
                    )
                    hatch += 30f
                }
            }
            // Alter Rand nur noch blass, neuer Rand pulsiert rot.
            groundCircle(
                Color.White.copy(alpha = 0.35f), displayPx,
                center, Stroke(width = 3f)
            )
            val edgePulse = (0.72 + 0.28 * sin(time * 4.0)).toFloat()
            groundCircle(
                Color(0xFFE63946).copy(alpha = 0.18f),
                fieldPx - 7f, center, Stroke(width = 12f)
            )
            groundCircle(
                Color.White, fieldPx, center, Stroke(width = 7f)
            )
            groundCircle(
                Color(0xFFE63946).copy(alpha = edgePulse),
                fieldPx, center, Stroke(width = 3.5f)
            )
        }

        val basePlayerPx = Balance.PLAYER_RADIUS.toFloat() * scale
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
        fun measureCached(
            text: String,
            style: TextStyle
        ): androidx.compose.ui.text.TextLayoutResult {
            val key = text + "|" + style.fontSize.value + "|" +
                style.color.value + "|" + style.fontWeight?.weight
            if (textLayoutCache.size > 256) textLayoutCache.clear()
            return textLayoutCache.getOrPut(key) {
                textMeasurer.measure(AnnotatedString(text), style)
            }
        }

        // Freimal 🏝️, Hindernisse 🌳 und Sternchen ⭐ liegen auf
        // der Wiese, die Figuren laufen darüber (Lesbarkeit).
        if (safeIsland != null) {
            drawSafeIsland(
                island = safeIsland,
                toPx = { pos -> toPx(pos) },
                scale = scale,
                players = players,
                ownId = ownId,
                textMeasurer = textMeasurer
            )
        }
        // Schräg: Bäume/Insel/Sternchen mit Tiefen-Maßstab,
        // ihre Höhe (Stamm/Krone/Palme) wirkt dann räumlich.
        fun depthScaleAt(worldY: Double): Float = scale
        obstacles.sortedBy { it.pos.y }
            .forEachIndexed { index, obstacle ->
                drawObstacle(
                    obstacle = obstacle,
                    index = index,
                    toPx = { pos -> toPx(pos) },
                    scale = depthScaleAt(obstacle.pos.y)
                )
            }
        if (powerUp != null && powerUp.remainingSeconds > 0.0) {
            drawFieldPowerUp(
                powerUp = powerUp,
                toPx = { pos -> toPx(pos) },
                scale = depthScaleAt(powerUp.pos.y),
                time = time,
                density = density,
                textMeasurer = textMeasurer
            )
        }

        // Leckereien (Naschen 🍓) unter den Figuren.
        for (snack in snacks) {
            if (cameraMode == CameraMode.CLOSE &&
                !view.isVisible(snack.pos, marginPx = 60.0)
            ) {
                continue
            }
            drawSnack(
                snack, { pos -> toPx(pos) },
                depthScaleAt(snack.pos.y), time,
                density, textMeasurer
            )
        }

        // Von hinten nach vorne zeichnen (y-Reihenfolge).
        players.sortedBy { it.pos.y }.forEach { player ->
            if (cameraMode == CameraMode.CLOSE &&
                !view.isVisible(player.pos, marginPx = 160.0)
            ) {
                return@forEach
            }
            // Effekt-Wirkung auf die gefangene Figur (Wackeln bei
            // 💣, Umarmungs-Druck bei 💖, Eis-Schleier bei ❄️).
            val effectFrame = effects
                .firstOrNull { it.targetId == player.id }
                ?.frame(effectTime)
            val squash = effectFrame?.squash?.toFloat() ?: 1f
            val shakePx = (effectFrame?.shakeX?.toFloat() ?: 0f) * basePlayerPx
            val basePx = toPx(player.pos)
            val hopPx = if (Cheat.HOP in player.cheats &&
                player.vel.length > 1.0
            ) {
                (kotlin.math.abs(sin(time * 9.0 + player.id)) *
                    basePlayerPx * 0.55).toFloat()
            } else {
                0f
            }
            val px = Offset(basePx.x + shakePx, basePx.y - hopPx)
            val playerPx = basePlayerPx *
                CheatLogic.sizeFactor(player.cheats).toFloat()
            val figurePx = playerPx * squash
            // Spur/Schweif + Glitzer, älteste faden aus.
            if (player.trail.size >= 2) {
                val glitter = Cheat.GLITTER in player.cheats
                player.trail.forEachIndexed { index, point ->
                    val fraction = index.toFloat() /
                        (player.trail.size - 1).coerceAtLeast(1)
                    val trailPx = toPx(point)
                    drawCircle(
                        color = if (glitter) {
                            Color(0xFFFFD93D)
                        } else {
                            Color(player.figure.bodyColorArgb)
                        }.copy(alpha = 0.08f + 0.4f * fraction),
                        radius = basePlayerPx *
                            (0.18f + 0.5f * fraction),
                        center = trailPx
                    )
                    if (glitter && index % 2 == 0) {
                        drawCircle(
                            Color.White.copy(
                                alpha = 0.25f + 0.55f * fraction
                            ),
                            radius = basePlayerPx * 0.12f,
                            center = Offset(
                                trailPx.x + basePlayerPx * 0.3f,
                                trailPx.y - basePlayerPx * 0.3f
                            )
                        )
                    }
                }
            }

            // Schatten (bei anderen Wuseln mit ihrer
            // Deckkraft, eigener Wusel normal – Simon
            // 2026-12-26, kein weißer Ring mehr).
            var figureAlpha = OwnWuselVisibility.alphaFor(
                player.id == ownId
            )
            // Tarnkappe: unsichtbar bis zur Bewegung
            // (eigener Wusel bleibt für sich sichtbar).
            if (Cheat.INVISIBLE in player.cheats &&
                player.id != ownId &&
                player.vel.length <= 1.0
            ) {
                figureAlpha *= 0.12f
            }
            drawOval(
                color = Color.Black.copy(alpha = 0.16f * figureAlpha),
                topLeft = Offset(px.x - playerPx * 0.85f, px.y + playerPx * 0.68f),
                size = Size(playerPx * 1.7f, playerPx * 0.45f)
            )

            // Schutzblase bei Immunität
            if (player.immune) {
                drawCircle(
                    color = Color(0xFF6EC6E8).copy(alpha = 0.35f),
                    radius = playerPx * 1.3f,
                    center = px
                )
            }

            // Freimal-Schutz 🏝️: türkiser Ring um die Figur, der
            // goldene Bogen zeigt die restliche Schutzzeit.
            if (player.islandProtected) {
                drawCircle(
                    color = Color(0xFF2EC4B6).copy(alpha = 0.16f),
                    radius = playerPx * 1.36f,
                    center = px
                )
                drawCircle(
                    color = Color(0xFF2EC4B6),
                    radius = playerPx * 1.36f,
                    center = px,
                    style = Stroke(width = 5f)
                )
                val protectionFraction = (
                    player.islandProtectionLeft /
                        Balance.SAFE_ISLAND_MAX_SECONDS
                    ).coerceIn(0.0, 1.0)
                drawArc(
                    color = Color(0xFFFFC300),
                    startAngle = -90f,
                    sweepAngle = 360f * protectionFraction.toFloat(),
                    useCenter = false,
                    topLeft = Offset(
                        px.x - playerPx * 1.36f,
                        px.y - playerPx * 1.36f
                    ),
                    size = Size(playerPx * 2.72f, playerPx * 2.72f),
                    style = Stroke(
                        width = 5f, cap = StrokeCap.Round
                    )
                )
            } else if (player.onSafeIsland &&
                player.islandCooldownLeft > 0.0
            ) {
                // Auf der Insel, aber Schutz lädt noch: grauer
                // gestrichelter Ring statt Schutz-Ring.
                drawCircle(
                    color = Color(0xFF8D8D8D).copy(alpha = 0.75f),
                    radius = playerPx * 1.36f,
                    center = px,
                    style = Stroke(
                        width = 4f,
                        pathEffect = PathEffect.dashPathEffect(
                            floatArrayOf(11f, 9f)
                        )
                    )
                )
            }

            // Schutzschild 🛡️ bereit: hellblaue Blase um die Figur.
            if (player.hasShield) {
                drawCircle(
                    color = Color(0xFF4EA8DE).copy(alpha = 0.10f),
                    radius = playerPx * 1.46f,
                    center = px
                )
                drawCircle(
                    color = Color(0xFF4EA8DE).copy(alpha = 0.60f),
                    radius = playerPx * 1.46f,
                    center = px,
                    style = Stroke(width = 3.5f)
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

            // Naschen: Item-Träger mit goldenem Doppel-Ring,
            // für alle sichtbar (klauen lohnt sich!).
            if (player.carriedTreat != null) {
                val pulse = 1f + (sin(time * 7.0) * 0.07).toFloat()
                drawCircle(
                    color = Color(0xFFFFB703).copy(alpha = 0.95f),
                    radius = playerPx * 1.44f * pulse,
                    center = px,
                    style = Stroke(width = 6f)
                )
                drawCircle(
                    color = Color(0xFFFFE29A).copy(alpha = 0.85f),
                    radius = playerPx * 1.60f * pulse,
                    center = px,
                    style = Stroke(width = 3f)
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

            // Turbo-Schuh 👟: Windlinien hinter der Figur.
            if (player.turboLeft > 0.0 && player.vel.length > 1.0) {
                val dir = player.vel.normalized()
                val side = Vec2(-dir.y, dir.x)
                listOf(-0.48, 0.0, 0.48).forEach { offsetFactor ->
                    val start = Offset(
                        px.x - dir.x.toFloat() * playerPx * 1.05f +
                            side.x.toFloat() * playerPx *
                            offsetFactor.toFloat(),
                        px.y - dir.y.toFloat() * playerPx * 1.05f +
                            side.y.toFloat() * playerPx *
                            offsetFactor.toFloat()
                    )
                    drawLine(
                        color = Color(0xFF2EC4B6).copy(alpha = 0.65f),
                        start = start,
                        end = Offset(
                            start.x - dir.x.toFloat() * playerPx * 0.62f,
                            start.y - dir.y.toFloat() * playerPx * 0.62f
                        ),
                        strokeWidth = 4.5f,
                        cap = StrokeCap.Round
                    )
                }
            }

            val speedRatio = (player.vel.length / Balance.BASE_SPEED).coerceIn(0.0, 1.5)
            val wobble = (sin(time * 15.0 + player.id * 1.7) * speedRatio).toFloat()
            drawFigure(
                player.figure, px, figurePx, player.role, wobble,
                alpha = figureAlpha
            )

            // Doppelpunkte ✨: goldene Funkel kreisen um die Figur.
            if (player.doublePointsLeft > 0.0) {
                for (sparkle in 0 until 4) {
                    val angle = time * 3.6 + player.id * 1.3 +
                        sparkle * Math.PI / 2.0
                    val sparklePos = Offset(
                        px.x + (cos(angle) * playerPx * 1.28f).toFloat(),
                        px.y + (sin(angle) * playerPx * 1.28f).toFloat()
                    )
                    drawCircle(
                        Color(0xFFFFD93D), playerPx * 0.13f, sparklePos
                    )
                    drawCircle(
                        Color.White, playerPx * 0.055f, sparklePos
                    )
                }
            }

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
            val nameLayout = measureCached(player.name, nameStyle)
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

            // Aktive Extras als Badges über dem Namen, mit
            // Restzeit wo sie abläuft (🏝️/👟/✨), Schild ohne.
            val badges = buildList {
                if (player.islandProtected) {
                    add(
                        "🏝️ " + ceil(player.islandProtectionLeft)
                            .toInt().coerceAtLeast(1) to
                            Color(0xFFD9F6F1)
                    )
                }
                if (player.turboLeft > 0.0) {
                    add(
                        "👟 " + ceil(player.turboLeft).toInt() to
                            Color(0xFFD9F6F1)
                    )
                }
                if (player.hasShield) {
                    add("🛡️" to Color(0xFFDCEEFF))
                }
                if (player.doublePointsLeft > 0.0) {
                    add(
                        "✨ " + ceil(player.doublePointsLeft).toInt() to
                            Color(0xFFFFF3D6)
                    )
                }
                // Getragenes besonderes Item als Badge.
                player.carriedTreat?.let { treat ->
                    add(treat.emoji to Color(0xFFFFE29A))
                }
                // Cheats dezent anzeigen, Letzten-Bonus markiert.
                player.cheats.forEach { cheat ->
                    add(
                        cheat.emoji + if (
                            cheat == player.lastPlaceCheat
                        ) {
                            " 🆘"
                        } else {
                            ""
                        } to Color(0xFFE8DAFF)
                    )
                }
            }
            var badgesTopY = nameTopLeft.y
            if (badges.isNotEmpty()) {
                val badgeStyle = TextStyle(
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF3B2F2F)
                )
                val layouts = badges.map { (text, _) ->
                    measureCached(text, badgeStyle)
                }
                val badgeHeight =
                    (layouts.maxOf { it.size.height } + 8).toFloat()
                val badgeWidths = layouts.map { it.size.width + 14f }
                val totalWidth = badgeWidths.sum() +
                    6f * (badges.size - 1)
                badgesTopY = nameTopLeft.y - badgeHeight - 7f
                var badgeX = px.x - totalWidth / 2f
                badges.forEachIndexed { index, (_, badgeColor) ->
                    val layout = layouts[index]
                    val badgeWidth = badgeWidths[index]
                    drawRoundRect(
                        color = badgeColor.copy(alpha = 0.95f),
                        topLeft = Offset(badgeX, badgesTopY),
                        size = Size(badgeWidth, badgeHeight),
                        cornerRadius = CornerRadius(
                            badgeHeight / 2f, badgeHeight / 2f
                        )
                    )
                    drawRoundRect(
                        color = Color.White.copy(alpha = 0.9f),
                        topLeft = Offset(badgeX, badgesTopY),
                        size = Size(badgeWidth, badgeHeight),
                        cornerRadius = CornerRadius(
                            badgeHeight / 2f, badgeHeight / 2f
                        ),
                        style = Stroke(width = 2f)
                    )
                    drawText(
                        layout,
                        topLeft = Offset(
                            badgeX +
                                (badgeWidth - layout.size.width) / 2f,
                            badgesTopY +
                                (badgeHeight - layout.size.height) / 2f
                        )
                    )
                    badgeX += badgeWidth + 6f
                }
            }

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
                val markerLayout = measureCached(marker, bangStyle)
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
                        badgesTopY - markerLayout.size.height - 4f + bounce
                    ),
                    alpha = markerAlpha
                )
            }
        }

        // Fang-Effekte (Emojis des Fängers) über allem.
        drawCatchEffects(
            effects = effects,
            nowSeconds = effectTime,
            playerPx = basePlayerPx,
            fontSizeSp = basePlayerPx / density * 0.95f,
            textMeasurer = textMeasurer,
            toPx = { pos -> toPx(pos) }
        )

        // Modifier-Animationen (Sternchen/Schild) über allem,
        // der jeweiligen Figur folgend.
        drawModifierBursts(
            bursts = modifierBursts,
            nowSeconds = burstTime,
            playerPx = basePlayerPx,
            fontSizeSp = basePlayerPx / density * 0.95f,
            textMeasurer = textMeasurer,
            toPx = { pos -> toPx(pos) },
            playerPositions = players.associate { it.id to it.pos }
        )

        // Punkte-Popups vom Naschen steigen auf + verblassen.
        for (popup in scorePopups) {
            val age = (time - popup.startSeconds).coerceAtLeast(0.0)
            val anchor = players.firstOrNull {
                it.id == popup.targetId
            }?.pos ?: popup.pos
            if (cameraMode == CameraMode.CLOSE &&
                !view.isVisible(anchor, marginPx = 90.0)
            ) {
                continue
            }
            val alpha = (1.0 - age / 0.95).coerceIn(0.0, 1.0)
                .toFloat()
            val base = toPx(anchor)
            val layout = textMeasurer.measure(
                AnnotatedString(popup.text),
                TextStyle(
                    fontSize = (basePlayerPx / density * 0.95f).sp,
                    fontWeight = FontWeight.Black,
                    color = Color(0xFF2E7D4F).copy(alpha = alpha),
                    shadow = Shadow(
                        color = Color.White.copy(alpha = alpha),
                        offset = Offset(1.5f, 1.5f),
                        blurRadius = 2f
                    )
                )
            )
            drawText(
                layout,
                topLeft = Offset(
                    base.x - layout.size.width / 2f,
                    base.y - basePlayerPx * 2.5f -
                        (age * basePlayerPx * 1.1).toFloat()
                )
            )
        }

        // Orientierung im Zoom: Minimap + Rand-Pfeile.
        if (cameraMode == CameraMode.CLOSE) {
            drawMinimap(
                players, snacks, ownId, displayRadius, density,
                textMeasurer, arenaForm
            )
            drawEdgeArrows(
                players, view, ownId, time, density, textMeasurer
            )
        }
    }
}


/**
 * Freimal 🏝️: helle Sandinsel mit Palme und Sonnenschirm,
 * türkiser Wasserkante und Schutz-Ring. Der goldene Bogen zeigt
 * die längste laufende Schutzzeit, ein grauer Bogen die eigene
 * Abklingzeit, falls man gerade schutzlos draufsteht.
 */
private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawSafeIsland(
    island: SafeIsland,
    toPx: (Vec2) -> Offset,
    scale: Float,
    players: List<RenderPlayer>,
    ownId: Int,
    textMeasurer: TextMeasurer
) {
    val center = toPx(island.pos)
    val radiusPx = island.radius.toFloat() * scale

    // Schatten + Wasser-/Sandflächen.
    drawOval(
        color = Color.Black.copy(alpha = 0.14f),
        topLeft = Offset(
            center.x - radiusPx * 0.92f,
            center.y + radiusPx * 0.70f
        ),
        size = Size(radiusPx * 1.84f, radiusPx * 0.42f)
    )
    drawCircle(
        Color(0xFF2EC4B6).copy(alpha = 0.30f),
        radiusPx * 1.07f,
        center
    )
    drawCircle(Color(0xFFFFE3A3), radiusPx, center)
    drawCircle(Color(0xFFFFF3D6), radiusPx * 0.82f, center)
    drawCircle(
        Color(0xFFFFFBEB),
        radiusPx * 0.54f,
        Offset(center.x - radiusPx * 0.10f, center.y - radiusPx * 0.12f)
    )
    drawCircle(
        color = Color(0xFF1D9E8F).copy(alpha = 0.85f),
        radius = radiusPx * 0.99f,
        center = center,
        style = Stroke(
            width = 4f,
            pathEffect = PathEffect.dashPathEffect(
                floatArrayOf(16f, 11f)
            )
        )
    )

    // Schutz-Füllstand: goldener Bogen = Rest-Schutzzeit.
    val protectionLeft = players
        .filter { it.islandProtected }
        .maxOfOrNull { it.islandProtectionLeft } ?: 0.0
    if (protectionLeft > 0.0) {
        val fraction = (protectionLeft /
            Balance.SAFE_ISLAND_MAX_SECONDS).coerceIn(0.0, 1.0)
        drawArc(
            color = Color(0xFFFFC300),
            startAngle = -90f,
            sweepAngle = 360f * fraction.toFloat(),
            useCenter = false,
            topLeft = Offset(
                center.x - radiusPx * 1.04f,
                center.y - radiusPx * 1.04f
            ),
            size = Size(radiusPx * 2.08f, radiusPx * 2.08f),
            style = Stroke(width = 7f, cap = StrokeCap.Round)
        )
    } else {
        // Eigene Abklingzeit als grauer Bogen (nur wenn man
        // selbst schutzlos auf der Insel steht).
        val own = players.firstOrNull { it.id == ownId }
        if (own != null && own.onSafeIsland &&
            own.islandCooldownLeft > 0.0
        ) {
            val fraction = (own.islandCooldownLeft /
                Balance.SAFE_ISLAND_COOLDOWN_SECONDS)
                .coerceIn(0.0, 1.0)
            drawArc(
                color = Color(0xFF8D8D8D).copy(alpha = 0.75f),
                startAngle = -90f,
                sweepAngle = 360f * fraction.toFloat(),
                useCenter = false,
                topLeft = Offset(
                    center.x - radiusPx * 1.04f,
                    center.y - radiusPx * 1.04f
                ),
                size = Size(radiusPx * 2.08f, radiusPx * 2.08f),
                style = Stroke(width = 6f, cap = StrokeCap.Round)
            )
        }
    }

    // Palme links: gebogener Stamm, Wedel, Kokosnüsse.
    val palmBase = Offset(
        center.x - radiusPx * 0.50f,
        center.y + radiusPx * 0.46f
    )
    val palmTop = Offset(
        center.x - radiusPx * 0.64f,
        center.y - radiusPx * 0.40f
    )
    val trunk = Path().apply {
        moveTo(palmBase.x, palmBase.y)
        cubicTo(
            palmBase.x - radiusPx * 0.04f,
            palmBase.y - radiusPx * 0.34f,
            palmTop.x + radiusPx * 0.10f,
            palmTop.y + radiusPx * 0.30f,
            palmTop.x,
            palmTop.y
        )
    }
    drawPath(
        trunk,
        Color(0xFF9C6B30),
        style = Stroke(
            width = radiusPx * 0.10f, cap = StrokeCap.Round
        )
    )
    listOf(-2.85, -2.25, -1.55, -0.85, -0.20).forEach { angle ->
        val frondEnd = Offset(
            palmTop.x + (cos(angle) * radiusPx * 0.58f).toFloat(),
            palmTop.y + (sin(angle) * radiusPx * 0.40f).toFloat() +
                radiusPx * 0.16f
        )
        val frond = Path().apply {
            moveTo(palmTop.x, palmTop.y)
            cubicTo(
                palmTop.x + (cos(angle) * radiusPx * 0.30f).toFloat(),
                palmTop.y + (sin(angle) * radiusPx * 0.34f).toFloat() -
                    radiusPx * 0.10f,
                frondEnd.x - (cos(angle) * radiusPx * 0.16f).toFloat(),
                frondEnd.y - radiusPx * 0.14f,
                frondEnd.x,
                frondEnd.y
            )
        }
        drawPath(
            frond,
            Color(0xFF2E9E5B),
            style = Stroke(
                width = radiusPx * 0.075f, cap = StrokeCap.Round
            )
        )
    }
    drawCircle(
        Color(0xFF7A4E21), radiusPx * 0.09f,
        Offset(palmTop.x - radiusPx * 0.08f, palmTop.y + radiusPx * 0.08f)
    )
    drawCircle(
        Color(0xFF7A4E21), radiusPx * 0.09f,
        Offset(palmTop.x + radiusPx * 0.09f, palmTop.y + radiusPx * 0.10f)
    )

    // Sonnenschirm rechts: Stange + rot-weißer Schirm.
    val umbrellaBase = Offset(
        center.x + radiusPx * 0.52f,
        center.y + radiusPx * 0.48f
    )
    val umbrellaTop = Offset(
        center.x + radiusPx * 0.43f,
        center.y - radiusPx * 0.26f
    )
    drawLine(
        color = Color(0xFF9C6B30),
        start = umbrellaBase,
        end = umbrellaTop,
        strokeWidth = radiusPx * 0.055f,
        cap = StrokeCap.Round
    )
    val canopyTopLeft = Offset(
        umbrellaTop.x - radiusPx * 0.50f,
        umbrellaTop.y - radiusPx * 0.44f
    )
    val canopySize = Size(radiusPx * 1.0f, radiusPx * 0.88f)
    drawArc(
        color = Color(0xFFFF8FA3),
        startAngle = 180f,
        sweepAngle = 180f,
        useCenter = true,
        topLeft = canopyTopLeft,
        size = canopySize
    )
    drawArc(
        color = Color.White.copy(alpha = 0.90f),
        startAngle = 225f,
        sweepAngle = 45f,
        useCenter = true,
        topLeft = canopyTopLeft,
        size = canopySize
    )
    drawArc(
        color = Color.White.copy(alpha = 0.90f),
        startAngle = 315f,
        sweepAngle = 45f,
        useCenter = true,
        topLeft = canopyTopLeft,
        size = canopySize
    )
    drawCircle(
        Color(0xFFE63946), radiusPx * 0.055f,
        Offset(umbrellaTop.x, umbrellaTop.y - radiusPx * 0.46f)
    )

    // Beschriftung unten auf der Insel.
    val labelLayout = textMeasurer.measure(
        AnnotatedString("Freimal 🏝️"),
        TextStyle(
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            color = Color(0xFF8A5A2B)
        )
    )
    val labelTopLeft = Offset(
        center.x - labelLayout.size.width / 2f,
        center.y + radiusPx * 0.74f - labelLayout.size.height / 2f
    )
    drawRoundRect(
        color = Color.White.copy(alpha = 0.85f),
        topLeft = Offset(labelTopLeft.x - 7f, labelTopLeft.y - 2f),
        size = Size(
            labelLayout.size.width + 14f,
            labelLayout.size.height + 4f
        ),
        cornerRadius = CornerRadius(10f, 10f)
    )
    drawText(labelLayout, topLeft = labelTopLeft)
}

/**
 * Hindernis gezeichnet statt nur Emoji: Baum 🌳 mit Stamm,
 * Blätterkrone und Äpfeln oder Stein 🪨 mit Facetten, Moos und
 * kleinem Gesicht. Der gestrichelte Ring ist die Kollisions-
 * Grenze, an der Figuren entlanggleiten.
 */
private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawObstacle(
    obstacle: Obstacle,
    index: Int,
    toPx: (Vec2) -> Offset,
    scale: Float
) {
    val center = toPx(obstacle.pos)
    val radiusPx = obstacle.radius.toFloat() * scale

    drawOval(
        color = Color.Black.copy(alpha = 0.16f),
        topLeft = Offset(
            center.x - radiusPx * 0.88f,
            center.y + radiusPx * 0.66f
        ),
        size = Size(radiusPx * 1.76f, radiusPx * 0.40f)
    )
    drawCircle(
        color = Color(0xFF2E7D4F).copy(alpha = 0.35f),
        radius = radiusPx,
        center = center,
        style = Stroke(
            width = 3f,
            pathEffect = PathEffect.dashPathEffect(
                floatArrayOf(10f, 8f)
            )
        )
    )

    when (obstacle.kind) {
        ObstacleKind.TREE -> {
            // Stamm mit Wurzel-Andeutung.
            drawRoundRect(
                color = Color(0xFF9C6B30),
                topLeft = Offset(
                    center.x - radiusPx * 0.15f,
                    center.y + radiusPx * 0.02f
                ),
                size = Size(radiusPx * 0.30f, radiusPx * 0.86f),
                cornerRadius = CornerRadius(
                    radiusPx * 0.12f, radiusPx * 0.12f
                )
            )
            drawLine(
                color = Color(0xFF7A4E21),
                start = Offset(
                    center.x - radiusPx * 0.04f,
                    center.y + radiusPx * 0.16f
                ),
                end = Offset(
                    center.x - radiusPx * 0.04f,
                    center.y + radiusPx * 0.74f
                ),
                strokeWidth = radiusPx * 0.055f,
                cap = StrokeCap.Round
            )
            // Blätterkrone aus überlappenden Kreisen.
            val canopy = listOf(
                Triple(Offset(0f, -0.42f), 0.80f, Color(0xFF2E9E5B)),
                Triple(Offset(-0.50f, -0.12f), 0.58f, Color(0xFF35B36B)),
                Triple(Offset(0.50f, -0.12f), 0.58f, Color(0xFF35B36B)),
                Triple(Offset(-0.27f, -0.66f), 0.54f, Color(0xFF57C785)),
                Triple(Offset(0.29f, -0.64f), 0.52f, Color(0xFF57C785)),
                Triple(Offset(0f, -0.20f), 0.64f, Color(0xFF43BE74))
            )
            canopy.forEach { (offsetFactor, radiusFactor, color) ->
                drawCircle(
                    color,
                    radiusPx * radiusFactor,
                    Offset(
                        center.x + offsetFactor.x * radiusPx,
                        center.y + offsetFactor.y * radiusPx
                    )
                )
            }
            // Glanzpunkte + Äpfel (Position je Baum etwas anders).
            drawCircle(
                Color.White.copy(alpha = 0.20f),
                radiusPx * 0.30f,
                Offset(
                    center.x - radiusPx * 0.30f,
                    center.y - radiusPx * 0.62f
                )
            )
            for (apple in 0 until 5) {
                val angle = index * 1.35 + apple * 2.45
                val applePos = Offset(
                    center.x + (cos(angle) * radiusPx * 0.50f).toFloat(),
                    center.y - radiusPx * 0.34f +
                        (sin(angle) * radiusPx * 0.40f).toFloat()
                )
                drawCircle(Color(0xFFE63946), radiusPx * 0.095f, applePos)
                drawCircle(
                    Color(0xFF2E9E5B),
                    radiusPx * 0.045f,
                    Offset(
                        applePos.x + radiusPx * 0.07f,
                        applePos.y - radiusPx * 0.08f
                    )
                )
            }
        }

        ObstacleKind.ROCK -> {
            val outline = listOf(
                Offset(-0.86f, 0.58f), Offset(-0.96f, -0.04f),
                Offset(-0.56f, -0.64f), Offset(0f, -0.88f),
                Offset(0.58f, -0.62f), Offset(0.94f, -0.02f),
                Offset(0.84f, 0.58f)
            )
            val rock = Path().apply {
                outline.forEachIndexed { pointIndex, factor ->
                    val x = center.x + factor.x * radiusPx
                    val y = center.y + factor.y * radiusPx
                    if (pointIndex == 0) moveTo(x, y) else lineTo(x, y)
                }
                close()
            }
            drawPath(rock, Color(0xFF9AA3A8))
            // Helle Facette oben.
            val facet = Path().apply {
                val points = listOf(
                    Offset(-0.56f, -0.64f), Offset(0f, -0.88f),
                    Offset(0.58f, -0.62f), Offset(0.24f, -0.04f),
                    Offset(-0.32f, -0.02f)
                )
                points.forEachIndexed { pointIndex, factor ->
                    val x = center.x + factor.x * radiusPx
                    val y = center.y + factor.y * radiusPx
                    if (pointIndex == 0) moveTo(x, y) else lineTo(x, y)
                }
                close()
            }
            drawPath(facet, Color(0xFFC3CCD1))
            // Riss + Moos.
            drawLine(
                color = Color(0xFF6E7A80).copy(alpha = 0.8f),
                start = Offset(
                    center.x + radiusPx * 0.30f,
                    center.y - radiusPx * 0.34f
                ),
                end = Offset(
                    center.x + radiusPx * 0.52f,
                    center.y + radiusPx * 0.18f
                ),
                strokeWidth = radiusPx * 0.045f,
                cap = StrokeCap.Round
            )
            drawCircle(
                Color(0xFF57A773),
                radiusPx * 0.20f,
                Offset(
                    center.x - radiusPx * 0.62f,
                    center.y + radiusPx * 0.44f
                )
            )
            drawCircle(
                Color(0xFF7ED6A5),
                radiusPx * 0.14f,
                Offset(
                    center.x + radiusPx * 0.66f,
                    center.y + radiusPx * 0.46f
                )
            )
            // Kleines Gesicht, damit der Stein niedlich wirkt.
            drawCircle(
                Color(0xFF3B2F2F), radiusPx * 0.055f,
                Offset(
                    center.x - radiusPx * 0.18f,
                    center.y + radiusPx * 0.10f
                )
            )
            drawCircle(
                Color(0xFF3B2F2F), radiusPx * 0.055f,
                Offset(
                    center.x + radiusPx * 0.18f,
                    center.y + radiusPx * 0.10f
                )
            )
            drawArc(
                color = Color(0xFF3B2F2F),
                startAngle = 25f,
                sweepAngle = 130f,
                useCenter = false,
                topLeft = Offset(
                    center.x - radiusPx * 0.20f,
                    center.y + radiusPx * 0.02f
                ),
                size = Size(radiusPx * 0.40f, radiusPx * 0.34f),
                style = Stroke(
                    width = radiusPx * 0.045f, cap = StrokeCap.Round
                )
            )
        }
    }
}

/**
 * Power-up-Sternchen ⭐: pulsierender goldener Stern mit dem
 * Symbol der Art (👟/🛡️/✨) in der Mitte und Restzeit-Ring
 * (wird rot, wenn es gleich verschwindet).
 */
private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawFieldPowerUp(
    powerUp: RenderPowerUp,
    toPx: (Vec2) -> Offset,
    scale: Float,
    time: Double,
    density: Float,
    textMeasurer: TextMeasurer
) {
    val baseCenter = toPx(powerUp.pos)
    val bounce = (sin(time * 4.5) * scale * 0.7f).toFloat()
    val center = Offset(baseCenter.x, baseCenter.y - bounce)
    val pulse = 1f + (sin(time * 6.0) * 0.13).toFloat()
    val starRadius = Balance.PLAYER_RADIUS.toFloat() * scale * 0.80f * pulse

    // Schatten am Boden + Leuchten.
    drawOval(
        color = Color.Black.copy(alpha = 0.16f),
        topLeft = Offset(
            baseCenter.x - starRadius * 0.72f,
            baseCenter.y + starRadius * 0.78f
        ),
        size = Size(starRadius * 1.44f, starRadius * 0.34f)
    )
    drawCircle(
        Color(0xFFFFD93D).copy(
            alpha = (0.26 + 0.10 * sin(time * 6.0)).toFloat()
        ),
        starRadius * 1.58f,
        center
    )

    // Restzeit-Ring um das Sternchen.
    val ringRadius = starRadius * 1.30f
    drawCircle(
        color = Color.White.copy(alpha = 0.85f),
        radius = ringRadius,
        center = center,
        style = Stroke(width = 5f)
    )
    val fraction = if (powerUp.totalSeconds > 0.0) {
        (powerUp.remainingSeconds / powerUp.totalSeconds)
            .coerceIn(0.0, 1.0)
    } else {
        0.0
    }
    drawArc(
        color = if (powerUp.remainingSeconds < 3.0) {
            Color(0xFFE63946)
        } else {
            Color(0xFF1D9E8F)
        },
        startAngle = -90f,
        sweepAngle = 360f * fraction.toFloat(),
        useCenter = false,
        topLeft = Offset(center.x - ringRadius, center.y - ringRadius),
        size = Size(ringRadius * 2f, ringRadius * 2f),
        style = Stroke(width = 5f, cap = StrokeCap.Round)
    )

    // Sternform (gezeichnet, nicht nur Emoji).
    val star = Path().apply {
        val rotation = -Math.PI / 2.0 + sin(time * 2.2) * 0.10
        for (point in 0 until 10) {
            val angle = rotation + point * Math.PI / 5.0
            val pointRadius = if (point % 2 == 0) {
                starRadius
            } else {
                starRadius * 0.50f
            }
            val x = center.x + (cos(angle) * pointRadius).toFloat()
            val y = center.y + (sin(angle) * pointRadius).toFloat()
            if (point == 0) moveTo(x, y) else lineTo(x, y)
        }
        close()
    }
    drawPath(star, Color(0xFFFFD93D))
    drawPath(
        star,
        Color(0xFFE08A2E),
        style = Stroke(width = 3f)
    )

    // Art-Symbol in der Mitte (👟/🛡️/✨).
    val emojiLayout = textMeasurer.measure(
        AnnotatedString(powerUp.kind.emoji),
        TextStyle(fontSize = (starRadius / density * 0.92f).sp)
    )
    drawText(
        emojiLayout,
        topLeft = Offset(
            center.x - emojiLayout.size.width / 2f,
            center.y - emojiLayout.size.height / 2f
        )
    )

    // Kleine Funkel um das Sternchen.
    for (sparkle in 0 until 4) {
        val angle = time * 2.8 + sparkle * Math.PI / 2.0
        drawCircle(
            Color(0xFFFFF3D6),
            starRadius * 0.10f,
            Offset(
                center.x + (cos(angle) * ringRadius * 1.12f).toFloat(),
                center.y + (sin(angle) * ringRadius * 1.12f).toFloat()
            )
        )
    }
}

/**
 * Leckerei auf dem Feld (Naschen 🍓): Emoji mit Schatten,
 * besondere Items größer mit goldenem Leuchten + Pulsieren,
 * kurz vor dem Verschwinden verblassend.
 */
private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawSnack(
    snack: RenderSnack,
    toPx: (Vec2) -> Offset,
    scale: Float,
    time: Double,
    density: Float,
    textMeasurer: TextMeasurer
) {
    val center = toPx(snack.pos)
    val special = snack.kind.special
    val pulse = if (special) {
        1f + (sin(time * 5.5) * 0.10).toFloat()
    } else {
        1f + (sin(time * 3.0 + snack.id) * 0.04).toFloat()
    }
    val radius = Balance.PLAYER_RADIUS.toFloat() * scale *
        (if (special) 0.95f else 0.55f) * pulse
    val alpha = (snack.remainingSeconds / 2.0)
        .coerceIn(0.25, 1.0).toFloat()
    // Schatten + bei besonderen Items goldenes Leuchten.
    drawOval(
        color = Color.Black.copy(alpha = 0.16f * alpha),
        topLeft = Offset(
            center.x - radius * 0.75f,
            center.y + radius * 0.70f
        ),
        size = Size(radius * 1.5f, radius * 0.36f)
    )
    if (special) {
        drawCircle(
            color = Color(0xFFFFD93D).copy(
                alpha = (0.34 + 0.12 * sin(time * 5.5)).toFloat() *
                    alpha
            ),
            radius = radius * 1.55f,
            center = center
        )
        drawCircle(
            color = Color(0xFFFFB703).copy(alpha = 0.9f * alpha),
            radius = radius * 1.28f,
            center = center,
            style = Stroke(width = 4f)
        )
        // Gefallenes Item: Klau-Hinweis (5 Punkte).
        if (snack.dropped) {
            val hint = textMeasurer.measure(
                AnnotatedString("+5"),
                TextStyle(
                    fontSize = (radius / density * 0.72f).sp,
                    fontWeight = FontWeight.Black,
                    color = Color(0xFFB26A00).copy(alpha = alpha)
                )
            )
            drawText(
                hint,
                topLeft = Offset(
                    center.x - hint.size.width / 2f,
                    center.y - radius * 2.15f
                )
            )
        }
    }
    val layout = textMeasurer.measure(
        AnnotatedString(snack.kind.emoji),
        TextStyle(
            fontSize = (radius * 2f / density * 0.92f).sp,
            color = Color.Black.copy(alpha = alpha)
        )
    )
    drawText(
        layout,
        topLeft = Offset(
            center.x - layout.size.width / 2f,
            center.y - layout.size.height / 2f
        )
    )
}

/**
 * Minimap im Zoom (v0.9.0): kompakt oben links in der Arena,
 * verdeckt keine Steuerung. Alle Spieler als Punkte in ihrer
 * Farbe, Fänger/Bombe rot umringt, Item-Träger golden,
 * eigene Figur weiß umringt + größer. Besonderes Item auf
 * dem Feld als goldener Stern-Punkt.
 */
internal fun androidx.compose.ui.graphics.drawscope.DrawScope.drawMinimap(
    players: List<RenderPlayer>,
    snacks: List<RenderSnack>,
    ownId: Int,
    baseRadius: Double,
    density: Float,
    textMeasurer: TextMeasurer,
    arenaForm: ArenaForm = ArenaForm.DEFAULT
) {
    val mapHeight = (min(size.width, size.height) * 0.30f)
        .coerceIn(84f * density, 150f * density)
    // Round arena gets a square minimap, rectangular keeps 2:3.
    val mapSize = if (arenaForm == ArenaForm.ROUND) {
        mapHeight
    } else {
        mapHeight * 2f / 3f
    }
    val origin = Offset(10f * density, 10f * density)
    val corner = CornerRadius(14f * density, 14f * density)
    drawRoundRect(
        color = Color(0xFF2F5233).copy(alpha = 0.72f),
        topLeft = origin,
        size = Size(mapSize, mapHeight),
        cornerRadius = corner
    )
    drawRoundRect(
        color = Color.White.copy(alpha = 0.85f),
        topLeft = origin,
        size = Size(mapSize, mapHeight),
        cornerRadius = corner,
        style = Stroke(width = 2f)
    )
    // Arena form in the minimap.
    if (arenaForm == ArenaForm.ROUND) {
        drawCircle(
            color = Color(0xFFB8E4C0).copy(alpha = 0.30f),
            radius = mapSize / 2f,
            center = Offset(
                origin.x + mapSize / 2f,
                origin.y + mapHeight / 2f
            )
        )
    } else {
        drawRoundRect(
            color = Color(0xFFB8E4C0).copy(alpha = 0.30f),
            topLeft = origin,
            size = Size(mapSize, mapHeight),
            cornerRadius = corner
        )
    }
    fun mapPx(world: Vec2): Offset {
        val fraction = CameraLogic.minimapFraction(
            world, baseRadius, arenaForm
        )
        return Offset(
            origin.x + (fraction.x * mapSize).toFloat(),
            origin.y + (fraction.y * mapHeight).toFloat()
        )
    }
    // Besonderes Item auf dem Feld: goldener Punkt + ✨.
    snacks.firstOrNull { it.kind.special }?.let { treat ->
        val pos = mapPx(treat.pos)
        drawCircle(Color(0xFFFFD93D), 5f * density, pos)
        val layout = textMeasurer.measure(
            AnnotatedString("✨"),
            TextStyle(fontSize = 9.sp)
        )
        drawText(
            layout,
            topLeft = Offset(
                pos.x - layout.size.width / 2f,
                pos.y - layout.size.height - 2f
            )
        )
    }
    for (player in players) {
        val pos = mapPx(player.pos)
        val own = player.id == ownId
        val dotRadius = (if (own) 5.5f else 4.2f) * density
        drawCircle(
            color = Color(player.figure.bodyColorArgb),
            radius = dotRadius,
            center = pos
        )
        val ring = when {
            own -> Color.White
            player.carriedTreat != null -> Color(0xFFFFB703)
            player.role == Role.CATCHER ||
                player.role == Role.BOMB -> Color(0xFFE63946)
            player.role == Role.CROWN -> Color(0xFFFFD93D)
            else -> null
        }
        if (ring != null) {
            drawCircle(
                color = ring,
                radius = dotRadius + 2.2f * density,
                center = pos,
                style = Stroke(width = 2.4f * density)
            )
        }
    }
}

/**
 * Rand-Pfeile im Zoom (v0.9.0): zeigen zu Fängern/Bombe
 * (rot, mit Rollen-Emoji) und Item-Trägern (golden) außerhalb
 * des Bildes, damit man nicht blind in sie hineinläuft.
 */
internal fun androidx.compose.ui.graphics.drawscope.DrawScope.drawEdgeArrows(
    players: List<RenderPlayer>,
    view: CameraView,
    ownId: Int,
    time: Double,
    density: Float,
    textMeasurer: TextMeasurer
) {
    val targets = players.filter { player ->
        player.id != ownId &&
            (player.role == Role.CATCHER ||
                player.role == Role.BOMB ||
                player.carriedTreat != null)
    }
    for (target in targets) {
        val indicator = CameraLogic.edgeIndicator(
            view, target.pos, insetPx = 34.0 * density
        ) ?: continue
        val pos = indicator.screenPos.toOffset()
        val treatCarrier = target.carriedTreat != null &&
            target.role != Role.CATCHER && target.role != Role.BOMB
        val color = if (treatCarrier) {
            Color(0xFFFFB703)
        } else {
            Color(0xFFE63946)
        }
        val pulse = 1f + (sin(time * 6.0) * 0.08).toFloat()
        val radius = 17f * density * pulse
        // Pfeil-Dreieck in Zielrichtung.
        val angle = indicator.angleRad
        val tip = Offset(
            pos.x + (cos(angle) * radius * 1.25f).toFloat(),
            pos.y + (sin(angle) * radius * 1.25f).toFloat()
        )
        val leftAngle = angle + 2.55
        val rightAngle = angle - 2.55
        val arrow = Path().apply {
            moveTo(tip.x, tip.y)
            lineTo(
                pos.x + (cos(leftAngle) * radius).toFloat(),
                pos.y + (sin(leftAngle) * radius).toFloat()
            )
            lineTo(
                pos.x + (cos(rightAngle) * radius).toFloat(),
                pos.y + (sin(rightAngle) * radius).toFloat()
            )
            close()
        }
        drawCircle(
            color = Color.White.copy(alpha = 0.92f),
            radius = radius * 0.92f,
            center = pos
        )
        drawPath(arrow, color.copy(alpha = 0.92f))
        val emoji = target.carriedTreat?.emoji ?: when (target.role) {
            Role.BOMB -> "💣"
            else -> "🏃"
        }
        val layout = textMeasurer.measure(
            AnnotatedString(emoji),
            TextStyle(fontSize = 13.sp)
        )
        drawText(
            layout,
            topLeft = Offset(
                pos.x - layout.size.width / 2f,
                pos.y - layout.size.height / 2f
            )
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
    val detail: String? = null,
    /** Rundenstatistik für Titel/Sticker (v0.8.0). */
    val catches: Int = 0,
    val frees: Int = 0,
    val crownSeconds: Double = 0.0,
    val crownSteals: Int = 0,
    val bombPasses: Int = 0,
    val bombExplosions: Int = 0,
    val dashes: Int = 0,
    /** Naschen-Statistik (v0.9.0). */
    val snacksEaten: Int = 0,
    val snackPoints: Double = 0.0,
    val treatsCollected: Int = 0,
    val treatsStolen: Int = 0,
    /** Bot? (Sitzung zählt nur echte Menschen) */
    val isBot: Boolean = false,
    /** Wie oft versteinert (v0.18.4). */
    val freezes: Int = 0
)

@Composable
fun ResultScreen(
    game: Game,
    onAgain: () -> Unit,
    onHome: () -> Unit,
    feedback: FeedbackPlayer? = null,
    againEnabled: Boolean = true,
    parentTimerText: String? = null,
    onRoundAwarded: (OwnRoundStats) -> List<Sticker> = { emptyList() },
    lifetimeBefore: Long = 0,
    onSessionRound: (List<ResultEntry>) -> SessionState? =
        { null }
) {
    ResultScreen(
        feedback = feedback,
        entries = game.ranking().map { player ->
            ResultEntry(
                player.name, player.figure, player.score,
                player.id == HUMAN_ID,
                detail = listOfNotNull(
                    freezeDetail(
                        game.modeType, player.freezes,
                        player.frees
                    ),
                    crownDetail(
                        game.modeType, player.crownSeconds,
                        player.crownSteals
                    ),
                    snackDetail(
                        player.snacksEaten, player.snackPoints,
                        player.treatsCollected, player.treatsStolen
                    )
                ).joinToString(" · ").ifEmpty { null },
                catches = player.catches,
                frees = player.frees,
                crownSeconds = player.crownSeconds,
                crownSteals = player.crownSteals,
                bombPasses = player.bombPasses,
                bombExplosions = player.bombExplosions,
                dashes = player.dashes,
                snacksEaten = player.snacksEaten,
                snackPoints = player.snackPoints,
                treatsCollected = player.treatsCollected,
                treatsStolen = player.treatsStolen,
                isBot = player.isBot,
                freezes = player.freezes
            )
        },
        mode = game.modeType,
        endReason = game.endReason,
        onAgain = onAgain,
        onHome = onHome,
        againEnabled = againEnabled,
        parentTimerText = parentTimerText,
        onRoundAwarded = onRoundAwarded,
        lifetimeBefore = lifetimeBefore,
        onSessionRound = onSessionRound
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
    nextMode: GameModeType? = null,
    /** Familienabsprache: neue Runde nur mit Restzeit (laufende immer zu Ende). */
    againEnabled: Boolean = true,
    /** Spielzeit in der Kopfzeile, falls aktiv (v0.7.4). */
    parentTimerText: String? = null,
    /**
     * Sticker-Vergabe genau einmal beim Erscheinen (v0.8.0):
     * bekommt die eigene Rundenstatistik, liefert neue Sticker.
     */
    onRoundAwarded: (OwnRoundStats) -> List<Sticker> = { emptyList() },
    /** Konto-Stand vor dieser Runde (Lifetime-Animation). */
    lifetimeBefore: Long = 0,
    /** Sitzung: Runde melden, Stand für Podium-Karte. */
    onSessionRound: (List<ResultEntry>) -> SessionState? =
        { null }
) {
    // Doppelte Namen markieren (v0.20.0): Leo, Leo 2 …
    val displayNames = NameHygiene.displayNames(
        entries.map { it.name }
    )
    val ranking = entries.mapIndexed { index, entry ->
        entry.copy(name = displayNames[index])
    }
    val humanRank = ranking.indexOfFirst { it.isOwn } + 1
    TalkBackAnnouncement(
        if (humanRank > 0) {
            AccessibilityLogic.roundEndAnnouncement(
                humanRank, ranking.size
            )
        } else {
            ""
        }
    )
    val headline = when (humanRank) {
        1 -> "Du hast gewonnen! 🎉"
        2 -> "Knapp daneben – Platz 2! 🌟"
        3 -> "Platz 3, stark! 🌼"
        else -> "Runde vorbei! 🐾"
    }

    // Jeder gewinnt etwas (v0.8.0): Titel für alle Spieler.
    val titles = remember(ranking, mode) {
        assignTitles(
            ranking.map {
                PlayerRoundStats(
                    name = it.name, score = it.score,
                    catches = it.catches, freezes = it.freezes,
                    frees = it.frees,
                    crownSeconds = it.crownSeconds,
                    crownSteals = it.crownSteals,
                    bombPasses = it.bombPasses,
                    bombExplosions = it.bombExplosions,
                    dashes = it.dashes,
                    snacksEaten = it.snacksEaten,
                    treatsCollected = it.treatsCollected
                )
            },
            mode
        )
    }
    var newStickers by remember { mutableStateOf<List<Sticker>>(emptyList()) }
    // Klicksperre (v0.18.4): gehaltener Joystick-Daumen
    // darf beim Rundenende kein Podium-Knopf auslösen.
    var actionsUnlocked by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        delay(PodiumGuard.LOCK_MS)
        actionsUnlocked = true
    }
    var session by remember { mutableStateOf<SessionState?>(null) }

    // Podium-Jingle + Haptik + Sticker genau einmal.
    LaunchedEffect(Unit) {
        feedback?.play(
            if (humanRank == 1) SoundId.ROUND_END_WIN else SoundId.ROUND_END
        )
        feedback?.vibrate(Haptics.ROUND_END)
        val own = ranking.firstOrNull { it.isOwn }
        if (own != null) {
            val earned = onRoundAwarded(
                OwnRoundStats(
                    mode = mode,
                    catches = own.catches,
                    freezes = own.freezes,
                    frees = own.frees,
                    crownSteals = own.crownSteals,
                    crownSeconds = own.crownSeconds,
                    bombPasses = own.bombPasses,
                    bombExplosions = own.bombExplosions,
                    dashes = own.dashes,
                    snacksEaten = own.snacksEaten,
                    treatsCollected = own.treatsCollected,
                    treatsStolen = own.treatsStolen,
                    won = humanRank == 1,
                    party = partyRound > 0,
                    points = own.score.toInt().coerceAtLeast(0)
                )
            )
            if (earned.isNotEmpty()) {
                newStickers = earned
                feedback?.play(SoundId.CHEER)
            }
        }
        // Sitzung nur mit echten Mitspielern (kein Bot-Training).
        session = onSessionRound(ranking)
    }

    Box(modifier = Modifier.fillMaxSize()) {
    AdaptiveContent(
        bottomBar = {
            // Nochmal unten rechts, Zum Start unten links.
            ThumbNavBar(
                onBack = onHome,
                backEnabled = actionsUnlocked,
                secondaryEnabled = actionsUnlocked,
                backLabel = homeLabel,
                primaryLabel = if (onAgain != null) {
                    if (againEnabled) {
                        againLabel
                    } else {
                        "Zeit für heute um 🌅"
                    }
                } else {
                    null
                },
                onPrimary = onAgain,
                primaryEnabled = againEnabled && actionsUnlocked,
                // Alle drei Aktionen ohne Scrollen in der
                // Daumenzone (v0.15.0, Simon): Lobby verlassen
                // als schlankes Icon, Zur Lobby daneben.
                secondaryLabel = secondaryLabel
                    .takeIf { onSecondary != null },
                onSecondary = onSecondary,
                backIconOnly = onSecondary != null
            )
        }
    ) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(
                horizontal = LocalContentSidePadding.current + 2.dp,
                vertical = 20.dp
            ),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Einheitliche Kopfzeile (v0.7.4) statt eigener Titel.
        AppHeader(
            title = headline,
            subtitle = (if (partyRound > 0) {
                "Party-Mix 🎉 Runde $partyRound · ${mode.displayName}"
            } else {
                mode.displayName
            }) + if (endReason != null) {
                " · ${endReason.label}"
            } else {
                ""
            },
            large = true,
            trailing = if (parentTimerText != null) {
                {
                    Text(
                        parentTimerText,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color(0xFF2E7D4F)
                    )
                }
            } else {
                null
            }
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

        // Jubel-Sprechblase der eigenen Figur (v0.8.0).
        ranking.firstOrNull { it.isOwn }?.let { own ->
            Text(
                text = "💬 " + KidSayings.cheer(own.name),
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF2E7D4F)
            )
        }
        // Lifetime-Konto (v0.11.0): Punkte fliegen aufs Konto,
        // Zähler zählt hoch – wie bei Magic Sort.
        ranking.firstOrNull { it.isOwn }?.let { own ->
            LifetimeCelebration(
                before = remember { lifetimeBefore },
                earned = own.score.toInt().coerceAtLeast(0),
                feedback = feedback
            )
        }
        session?.let { current ->
            if (current.active && current.rounds >= 1) {
                SessionCard(current)
            }
        }
        if (newStickers.isNotEmpty()) {
            Text(
                text = "🎉 Neuer Sticker für dein Album: " +
                    newStickers.joinToString(" ") {
                        "${it.emoji} ${it.label}"
                    },
                fontSize = 17.sp,
                fontWeight = FontWeight.ExtraBold,
                color = Color(0xFFB5651D)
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
        RankingRows(ranking, titles)

        if (totalEntries.isNotEmpty()) {
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                "Gesamtrangliste 🎉",
                fontSize = 19.sp,
                fontWeight = FontWeight.ExtraBold,
                color = Color(0xFF2E7D4F)
            )
            RankingRows(
                totalEntries.mapIndexed { index, entry ->
                    entry.copy(
                        name = NameHygiene.displayNames(
                            totalEntries.map { it.name }
                        )[index]
                    )
                },
                assignTitles(
                    totalEntries.map {
                        PlayerRoundStats(it.name, it.score)
                    },
                    mode
                )
            )
        }

        if (nextMode != null) {
            Text(
                "Nächste Runde: ${nextMode.displayName}",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF6B5B4A)
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        if (waitingText != null) {
            Text(
                waitingText,
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF6B5B4A)
            )
        }
    }
    }
    ConfettiOverlay(modifier = Modifier.fillMaxSize())
    }
}

/** Ranglisten-Zeilen fürs Podium (Runde wie Party-Gesamt). */
@Composable
private fun RankingRows(
    ranking: List<ResultEntry>,
    titles: List<String> = emptyList()
) {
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
                    // Freundlicher Titel für jeden (v0.8.0).
                    titles.getOrNull(index)?.let { title ->
                        Text(
                            text = title,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF2E7D4F)
                        )
                    }
                    if (player.detail != null) {
                        Text(
                            text = player.detail,
                            fontSize = 14.sp,
                            color = Color(0xFF6B5B4A)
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

/** Versteinern-Statistik fürs Podium (Simon, v0.18.4). */
fun freezeDetail(
    mode: GameModeType,
    freezes: Int,
    frees: Int
): String? = if (mode == GameModeType.FREEZE) {
    "🗿 ${freezes}× versteinert · ${frees}× befreit"
} else {
    null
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

/** Naschen-Statistik fürs Podium (v0.9.0, null ohne Naschen). */
fun snackDetail(
    snacksEaten: Int,
    snackPoints: Double,
    treatsCollected: Int,
    treatsStolen: Int
): String? {
    if (snacksEaten <= 0) return null
    return buildString {
        append("🍓 $snacksEaten genascht (+${snackPoints.toInt()})")
        if (treatsCollected > 0) {
            append(" · ✨ ${treatsCollected}× Item")
            if (treatsStolen > 0) {
                append(" ($treatsStolen geklaut 🦝)")
            }
        }
    }
}

/**
 * Lifetime-Konto-Feier (v0.11.0): Sterne/Münzen fliegen
 * sichtbar zum Konto-Zähler, der hochzählt – Magic-Sort-
 * Gefühl. Reines Sammeln, keine Währung.
 */
@Composable
fun LifetimeCelebration(
    before: Long,
    earned: Int,
    feedback: FeedbackPlayer? = null
) {
    val progress = remember {
        androidx.compose.animation.core.Animatable(0f)
    }
    LaunchedEffect(before, earned) {
        if (earned > 0) {
            feedback?.play(SoundId.CHEER)
            progress.animateTo(
                1f,
                androidx.compose.animation.core.tween(
                    durationMillis = 1900,
                    easing = androidx.compose.animation.core
                        .FastOutSlowInEasing
                )
            )
            feedback?.vibrate(Haptics.ROUND_END)
        } else {
            progress.snapTo(1f)
        }
    }
    val shown = LifetimeLogic.countUpValue(
        before, before + earned, progress.value.toDouble()
    )
    val stars = LifetimeLogic.flyingStars(earned)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(118.dp),
        contentAlignment = Alignment.Center
    ) {
        // Fliegende Sterne/Münzen zum Zähler (Mitte).
        if (progress.value < 1f && stars > 0) {
            for (i in 0 until stars) {
                val angle = i * 2.0 * Math.PI / stars
                val startX = (kotlin.math.cos(angle) * 150).dp
                val startY = (kotlin.math.sin(angle) * 44).dp
                val p = ((progress.value * 1.25f) -
                    i * 0.03f).coerceIn(0f, 1f)
                val eased = 1f - (1f - p) * (1f - p)
                Text(
                    text = if (i % 3 == 0) "🪙" else "⭐",
                    fontSize = 24.sp,
                    modifier = Modifier.offset(
                        x = startX * (1f - eased),
                        y = startY * (1f - eased) -
                            (kotlin.math.sin(eased * Math.PI) * 18).dp
                    )
                )
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "🪙 Dein Punkte-Konto",
                fontSize = 16.sp,
                fontWeight = FontWeight.ExtraBold,
                color = Color(0xFFB26A00)
            )
            Text(
                text = LifetimeLogic.format(shown),
                fontSize = 40.sp,
                fontWeight = FontWeight.ExtraBold,
                color = Color(0xFF3B2F2F)
            )
            Text(
                text = if (earned > 0) {
                    "+$earned Punkte aus dieser Runde 🎉"
                } else {
                    "Jede Runde zählt aufs Konto 🐾"
                },
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF2E7D4F)
            )
        }
    }
}

/**
 * Kompakte Sitzungs-Karte auf dem Podium (v0.11.0): nur das
 * Wesentliche – Dauer, Runden, Mini-Rangliste.
 */
@Composable
fun SessionCard(session: SessionState) {
    val now = System.currentTimeMillis()
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                Color(0xFFFFF0DC),
                androidx.compose.foundation.shape.RoundedCornerShape(24.dp)
            )
            .padding(horizontal = 18.dp, vertical = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(
            text = "👨‍👩‍👧‍👦 Sitzung: ${session.durationMinutes(now)} Min" +
                " · ${session.rounds} " +
                if (session.rounds == 1) "Runde" else "Runden",
            fontSize = 17.sp,
            fontWeight = FontWeight.ExtraBold,
            color = Color(0xFF3B2F2F)
        )
        session.ranking().take(6).forEachIndexed { index, totals ->
            Text(
                text = "${index + 1}. ${totals.name} · " +
                    "${totals.points} Punkte · " +
                    "🏆 ${totals.wins} · 🎯 ${totals.catches}" +
                    if (totals.snacks > 0) {
                        " · 🍓 ${totals.snacks}"
                    } else {
                        ""
                    },
                fontSize = 15.sp,
                fontWeight = if (index == 0) {
                    FontWeight.ExtraBold
                } else {
                    FontWeight.Normal
                },
                color = Color(0xFF6B5B4A)
            )
        }
    }
}
