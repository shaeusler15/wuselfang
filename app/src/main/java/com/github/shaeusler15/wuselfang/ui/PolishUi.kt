package com.github.shaeusler15.wuselfang.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.border
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.github.shaeusler15.wuselfang.core.GameEvent
import com.github.shaeusler15.wuselfang.core.Haptics
import com.github.shaeusler15.wuselfang.core.RoundCountdown
import com.github.shaeusler15.wuselfang.core.SoundId
import com.github.shaeusler15.wuselfang.core.WarmPalette
import com.github.shaeusler15.wuselfang.net.NetEffectEvent
import com.github.shaeusler15.wuselfang.net.NetEffectKind
import kotlin.math.sin
import kotlin.random.Random

/**
 * Große Countdown-Anzeige „3… 2… 1… Los!“ über der Arena.
 * [remainingSeconds] zählt von 3 herunter, kurz unter 0 steht
 * noch „Los!“; danach nichts mehr anzeigen.
 */
@Composable
fun CountdownOverlay(remainingSeconds: Double, modifier: Modifier = Modifier) {
    if (!RoundCountdown.isShowing(remainingSeconds) ||
        remainingSeconds > RoundCountdown.DURATION_SECONDS
    ) {
        return
    }
    val label = RoundCountdown.label(remainingSeconds)
    // Zahl poppt bei jedem Wechsel kurz größer.
    val step = RoundCountdown.step(remainingSeconds)
    val fractionInStep = if (step > 0) {
        (remainingSeconds - (step - 1)).coerceIn(0.0, 1.0)
    } else {
        (remainingSeconds + 0.6).coerceIn(0.0, 0.6) / 0.6
    }
    val pop = 1.0 + 0.35 * fractionInStep * fractionInStep
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(36.dp))
                .background(Color.White.copy(alpha = WarmPalette.SURFACE_ALPHA))
                .padding(horizontal = 34.dp, vertical = 14.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                fontSize = (if (step == 0) 54 else 72).sp,
                fontWeight = FontWeight.ExtraBold,
                color = if (step == 0) Color(0xFF2E7D4F) else Color(0xFF3B2F2F),
                modifier = Modifier.graphicsLayer {
                    scaleX = pop.toFloat()
                    scaleY = pop.toFloat()
                }
            )
        }
    }
}

/**
 * Sound/Haptik für Countdown-Schritte, die zwischen alter und neuer
 * Restzeit erreicht wurden (3→2→1 Tick, 0 = „Los!“).
 */
fun FeedbackPlayer.onCountdownCrossed(oldRemaining: Double, newRemaining: Double) {
    RoundCountdown.crossedSteps(oldRemaining, newRemaining).forEach { step ->
        if (step == 0) {
            play(SoundId.COUNTDOWN_GO)
            vibrate(Haptics.COUNTDOWN_GO)
        } else {
            // Start-Ruf bei der 3 (v0.8.0), sonst Tick.
            if (step == 3) play(SoundId.START_CALL)
            play(SoundId.COUNTDOWN_TICK)
            vibrate(Haptics.COUNTDOWN_TICK)
        }
    }
}

/** Sound/Haptik zu einem Netz-Ereignis (Host- und Client-Ansicht). */
fun FeedbackPlayer.onNetEffect(
    event: NetEffectEvent,
    ownId: Int,
    actorEffectIndex: Int
) {
    val gameEvent: GameEvent = when (event.kind) {
        NetEffectKind.CAUGHT -> GameEvent.Caught(event.actorId, event.targetId)
        NetEffectKind.FROZEN -> GameEvent.Caught(
            event.actorId, event.targetId, frozen = true
        )
        NetEffectKind.FREED -> GameEvent.Freed(event.actorId, event.targetId)
        NetEffectKind.CROWN -> GameEvent.CrownStolen(event.actorId, event.targetId)
        NetEffectKind.BOMB_PASS -> GameEvent.BombPassed(event.actorId, event.targetId)
        NetEffectKind.BOOM -> GameEvent.BombExploded(event.targetId)
        NetEffectKind.POWERUP -> GameEvent.PowerUpCollected(
            event.actorId,
            event.powerUpKind
                ?: com.github.shaeusler15.wuselfang.core.PowerUpKind.TURBO
        )
        NetEffectKind.SHIELD ->
            GameEvent.ShieldBlocked(event.actorId, event.targetId)
        NetEffectKind.SNACK -> GameEvent.SnackEaten(
            event.actorId,
            event.snackKind
                ?: com.github.shaeusler15.wuselfang.core.SnackKind.BERRY,
            event.points
        )
        NetEffectKind.TREAT -> GameEvent.TreatPickedUp(
            event.actorId,
            event.snackKind
                ?: com.github.shaeusler15.wuselfang.core.SnackKind.CAKE,
            event.points,
            event.stolen
        )
        NetEffectKind.TREAT_DROP -> GameEvent.TreatDropped(
            event.actorId,
            event.snackKind
                ?: com.github.shaeusler15.wuselfang.core.SnackKind.CAKE
        )
    }
    onGameEvent(gameEvent, ownId, actorEffectIndex)
}

/**
 * Konfetti-Regen fürs Podium: bunte Rechtecke fallen und drehen
 * sich, deterministisch gewürfelt, nach ~3 s vorbei.
 */
@Composable
fun ConfettiOverlay(modifier: Modifier = Modifier) {
    // Ohne System-Animationen kein Frame-Loop
    // (Barrierefreiheit + Emulator-Idle, v0.19.1).
    if (!rememberAnimationsEnabled()) return
    var elapsed by remember { mutableStateOf(0.0) }
    LaunchedEffect(Unit) {
        var last = 0L
        while (elapsed < 3.2) {
            withFrameNanos { frame ->
                if (last != 0L) {
                    elapsed += (frame - last) / 1_000_000_000.0
                }
                last = frame
            }
        }
    }
    if (elapsed >= 3.2) return
    val pieces = remember {
        val random = Random(7)
        val colors = listOf(
            Color(0xFFFF8FA3), Color(0xFFFFB84D), Color(0xFF7ED6A5),
            Color(0xFF6EC6E8), Color(0xFFB39DDB), Color(0xFFFFF176)
        )
        List(90) {
            ConfettiPiece(
                xFraction = random.nextDouble(),
                delay = random.nextDouble() * 0.7,
                fallSeconds = 1.6 + random.nextDouble() * 1.1,
                swayPhase = random.nextDouble() * 6.28,
                rotationSpeed = (random.nextDouble() - 0.5) * 540.0,
                color = colors[random.nextInt(colors.size)],
                widthDp = 7.0 + random.nextDouble() * 6.0
            )
        }
    }
    Canvas(modifier = modifier.fillMaxSize()) {
        pieces.forEach { piece ->
            val t = ((elapsed - piece.delay) / piece.fallSeconds)
                .coerceIn(0.0, 1.0)
            if (t <= 0.0 || t >= 1.0) return@forEach
            val x = (piece.xFraction * size.width +
                sin(elapsed * 3.0 + piece.swayPhase) * 22.0).toFloat()
            val y = (-30.0 + t * (size.height + 60.0)).toFloat()
            val alpha = if (t > 0.8) ((1.0 - t) / 0.2).toFloat() else 1f
            val w = (piece.widthDp * density).toFloat()
            rotate(
                degrees = (piece.rotationSpeed * elapsed).toFloat(),
                pivot = Offset(x, y)
            ) {
                drawRect(
                    color = piece.color.copy(alpha = alpha),
                    topLeft = Offset(x - w / 2f, y - w / 4f),
                    size = Size(w, w / 2f)
                )
            }
        }
    }
}

private data class ConfettiPiece(
    val xFraction: Double,
    val delay: Double,
    val fallSeconds: Double,
    val swayPhase: Double,
    val rotationSpeed: Double,
    val color: Color,
    val widthDp: Double
)

/**
 * Live-Platz-Pille oben im Spiel: „🥈 Platz 2/6 · ⭐ 47“, bei
 * Party-Mix zusätzlich klein „Gesamt: 3.“. Platz 1 mit 👑.
 * Bei Platzwechsel pulsiert die Pille kurz.
 */
@Composable
fun RankPill(
    rank: com.github.shaeusler15.wuselfang.core.LiveRank,
    totalRank: com.github.shaeusler15.wuselfang.core.LiveRank? = null,
    modifier: Modifier = Modifier
) {
    var pulse by remember { mutableStateOf(0f) }
    var lastRank by remember { mutableIntStateOf(rank.rank) }
    val animationsEnabled = rememberAnimationsEnabled()
    LaunchedEffect(rank.rank, animationsEnabled) {
        if (animationsEnabled && rank.rank != lastRank) {
            lastRank = rank.rank
            // Kurzes Pulsieren über ~0,45 s.
            val start = System.nanoTime()
            while (true) {
                val elapsed = (System.nanoTime() - start) / 1_000_000_000.0
                if (elapsed > 0.45) break
                pulse = (1.0 - elapsed / 0.45).toFloat()
                withFrameNanos { }
            }
            pulse = 0f
        }
    }
    val medal = when (rank.rank) {
        1 -> "👑"
        2 -> "🥈"
        3 -> "🥉"
        else -> "🏆"
    }
    Box(
        modifier = modifier
            .graphicsLayer {
                val scale = 1f + pulse * 0.14f
                scaleX = scale
                scaleY = scale
            }
            .clip(RoundedCornerShape(16.dp))
            .background(
                if (rank.isFirst) {
                    Color(0xFFFFF3D6)
                } else {
                    Color.White.copy(alpha = WarmPalette.DENSE_SURFACE_ALPHA)
                }
            )
            .border(
                width = if (pulse > 0.05f) 2.5.dp else 1.5.dp,
                color = when {
                    pulse > 0.05f -> Color(0xFFFFB84D)
                    rank.isFirst -> Color(0xFFFFC300)
                    else -> Color(0xFFE8DFCF)
                },
                shape = RoundedCornerShape(16.dp)
            )
            .padding(horizontal = 9.dp, vertical = 3.dp)
    ) {
        Text(
            text = "$medal Platz ${rank.rank}/${rank.totalPlayers} · " +
                "⭐ ${rank.ownScore.toInt()}" +
                if (totalRank != null) {
                    " · Gesamt: ${totalRank.rank}."
                } else {
                    ""
                },
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold,
            color = Color(0xFF3B2F2F)
        )
    }
}

/**
 * TalkBack-Ansage (QA-Quick-Win v0.20.0): unsichtbare
 * Live-Region, Textwechsel wird vorgelesen. Für Rolle,
 * Fang, Bombe, Zeit und Rundenende in der Canvas-Arena.
 */
@Composable
fun TalkBackAnnouncement(text: String) {
    if (text.isBlank()) return
    Box(
        modifier = Modifier
            .size(1.dp)
            .semantics {
                liveRegion = LiveRegionMode.Polite
                contentDescription = text
            }
    ) {
        Text(text, fontSize = 1.sp, color = Color.Transparent)
    }
}
