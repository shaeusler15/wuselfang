package com.github.shaeusler15.wuselfang.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.sp
import com.github.shaeusler15.wuselfang.core.Accessory
import com.github.shaeusler15.wuselfang.core.Balance
import com.github.shaeusler15.wuselfang.core.CameraLogic
import com.github.shaeusler15.wuselfang.core.CameraMode
import com.github.shaeusler15.wuselfang.core.CharacterKind
import com.github.shaeusler15.wuselfang.core.Ears
import com.github.shaeusler15.wuselfang.core.Obstacle
import com.github.shaeusler15.wuselfang.core.ObstacleKind
import com.github.shaeusler15.wuselfang.core.Role
import com.github.shaeusler15.wuselfang.core.SafeIsland
import com.github.shaeusler15.wuselfang.core.ThreeDCamera
import com.github.shaeusler15.wuselfang.core.ThreeDControlLogic
import com.github.shaeusler15.wuselfang.core.ThreeDControlMode
import com.github.shaeusler15.wuselfang.core.ThreeDLogic
import com.github.shaeusler15.wuselfang.core.Vec2
import com.github.shaeusler15.wuselfang.core.Vec3
import kotlin.math.cos
import kotlin.math.sin

/**
 * Echtes 3D (v0.11.0): eigener Software-3D-Renderer auf
 * Canvas (keine Engine, kein OpenGL nötig – läuft überall,
 * Fallback ist damit eingebaut). Kamera hinter/über der
 * eigenen Figur, folgt sanft der Laufrichtung. Arena als
 * 3D-Wiese, Figuren als niedliche 3D-Körper in Spielerfarben
 * mit Ohren/Accessoire-Andeutungen, Bäume/Insel/Futter/
 * Items in 3D, Namensschilder als Billboards, Minimap und
 * Rand-Pfeile wie im Zoom. Simulation/Protokoll unverändert.
 */
@Composable
fun ThreeDArenaCanvas(
    players: List<RenderPlayer>,
    snacks: List<RenderSnack>,
    obstacles: List<Obstacle>,
    safeIsland: SafeIsland?,
    powerUp: RenderPowerUp?,
    fieldRadius: Double,
    baseFieldRadius: Double,
    ownId: Int,
    time: Double,
    modifier: Modifier = Modifier,
    /** Feld-Touch (feste Steuerung) wie in 2D, Bildschirm-Vektor. */
    onTouchInput: (Vec2) -> Unit = {},
    /** 3D-Steuerungsart (v0.15.0), Standard Ruhig. */
    controlMode: ThreeDControlMode = ThreeDControlMode.DEFAULT,
    /**
     * Gemeinsame Blickrichtung: Die Eingabe-Seite dreht den
     * Joystick damit in Weltkoordinaten, Frei/Zwei Daumen
     * setzen sie per Wisch.
     */
    headingState: MutableState<Double>? = null
) {
    val textMeasurer = rememberTextMeasurer()
    val density = LocalDensity.current.density
    val playersState = rememberUpdatedState(players)
    val ownHeading = remember {
        mutableStateOf(ThreeDControlLogic.FIXED_HEADING_RAD)
    }
    val headingHolder = headingState ?: ownHeading
    var heading by headingHolder
    var lastFrame by remember { mutableStateOf(0L) }
    val controlModeState = rememberUpdatedState(controlMode)

    LaunchedEffect(ownId) {
        while (true) {
            withFrameNanos { frame ->
                val own = playersState.value
                    .firstOrNull { it.id == ownId }
                val dt = if (lastFrame == 0L) {
                    0.016
                } else {
                    ((frame - lastFrame) / 1_000_000_000.0)
                        .coerceIn(0.0, 0.1)
                }
                // Blickrichtung je Steuerungsart (v0.15.0):
                // Ruhig gedämpft, Fest Norden, Frei/Zwei
                // Daumen bleibt der Fingerwinkel.
                heading = ThreeDControlLogic.headingFor(
                    controlModeState.value, heading,
                    own?.vel ?: Vec2.ZERO, dt
                )
                lastFrame = frame
            }
        }
    }

    Canvas(
        modifier = modifier.pointerInput(controlMode) {
            if (controlMode == ThreeDControlMode.TWO_THUMBS) {
                // Zwei Daumen: Die Ebene darüber trennt
                // Laufen (links) und Gucken (rechts).
                return@pointerInput
            }
            if (controlMode == ThreeDControlMode.FREE) {
                // Frei: Wisch auf der Arena dreht die Kamera.
                awaitPointerEventScope {
                    while (true) {
                        val down = awaitFirstDown()
                        down.consume()
                        var lastX = down.position.x
                        var pressed = true
                        while (pressed) {
                            val event = awaitPointerEvent()
                            val change = event.changes
                                .firstOrNull { it.id == down.id }
                            if (change == null || !change.pressed) {
                                pressed = false
                            } else {
                                change.consume()
                                headingHolder.value =
                                    ThreeDControlLogic.yawAfterDrag(
                                        headingHolder.value,
                                        (change.position.x - lastX)
                                            .toDouble()
                                    )
                                lastX = change.position.x
                            }
                        }
                    }
                }
                return@pointerInput
            }
            // Feld-Touch: Richtung relativ zur Bildmitte
            // (eigene Figur ist dort), wie in 2D nutzbar.
            awaitPointerEventScope {
                while (true) {
                    val down = awaitFirstDown()
                    down.consume()
                    var pressed = true
                    var position = down.position
                    while (pressed) {
                        val delta = position - Offset(
                            size.width / 2f, size.height * 0.62f
                        )
                        val full = minOf(size.width, size.height) *
                            0.22f
                        onTouchInput(
                            Vec2(
                                (delta.x / full).toDouble(),
                                (delta.y / full).toDouble()
                            ).clamped(1.0)
                        )
                        val event = awaitPointerEvent()
                        val change = event.changes
                            .firstOrNull { it.id == down.id }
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
        val own = players.firstOrNull { it.id == ownId }
        val ownPos = own?.pos ?: Vec2.ZERO
        val camera = ThreeDLogic.cameraFor(
            ownPos, heading,
            size.width.toDouble(), size.height.toDouble()
        )

        // Himmel warm wie Sonnenuntergang.
        drawRect(
            brush = Brush.verticalGradient(
                listOf(
                    Color(0xFFFFE3C2),
                    Color(0xFFDFF2FB),
                    Color(0xFFE3F4DC)
                )
            ),
            size = size
        )

        // Boden: Basis-Scheibe (dunkler bei Schrumpfen) +
        // Spielfeld-Scheibe + Ringe.
        drawGroundDisc(
            camera, baseFieldRadius, Color(0xFF7FBF6E)
        )
        if (fieldRadius < baseFieldRadius - 0.5) {
            drawGroundDisc(
                camera, fieldRadius, Color(0xFF9BD97E)
            )
        }
        for (ring in listOf(0.72, 0.45, 0.2)) {
            drawGroundRing(
                camera, baseFieldRadius * ring,
                Color.White.copy(alpha = 0.18f), 2f
            )
        }
        drawGroundRing(
            camera, fieldRadius, Color.White, 5f
        )

        // Alle Objekte tiefensortiert (Maler-Algorithmus).
        data class Entity(val depth: Double, val draw: () -> Unit)
        val entities = mutableListOf<Entity>()
        fun depthOf(pos: Vec2): Double =
            camera.project(Vec3(pos.x, pos.y, 0.0)).depth

        safeIsland?.let { island ->
            entities += Entity(depthOf(island.pos)) {
                drawIsland3D(camera, island)
            }
        }
        obstacles.forEach { obstacle ->
            entities += Entity(depthOf(obstacle.pos)) {
                drawObstacle3D(camera, obstacle)
            }
        }
        snacks.forEach { snack ->
            entities += Entity(depthOf(snack.pos)) {
                drawSnack3D(
                    camera, snack, time, density, textMeasurer
                )
            }
        }
        powerUp?.let { star ->
            entities += Entity(depthOf(star.pos)) {
                drawBillboard(
                    camera, star.pos, 5.0, star.kind.emoji,
                    7.0, density, textMeasurer
                )
            }
        }
        players.forEach { player ->
            entities += Entity(depthOf(player.pos)) {
                drawPlayer3D(
                    camera, player, player.id == ownId, time,
                    density, textMeasurer
                )
            }
        }
        entities.sortedByDescending { it.depth }
            .forEach { it.draw() }

        // Orientierung wie im Zoom: Minimap + Rand-Pfeile.
        val view = CameraLogic.viewFor(
            CameraMode.CLOSE, ownPos, baseFieldRadius,
            size.width.toDouble(), size.height.toDouble()
        )
        drawMinimap(
            players, snacks, ownId, baseFieldRadius, density,
            textMeasurer
        )
        drawEdgeArrows(
            players, view, ownId, time, density, textMeasurer
        )
    }
}

private fun DrawScope.groundPolygon(
    camera: ThreeDCamera,
    radius: Double,
    segments: Int = 56
): Path {
    val path = Path()
    var started = false
    for (i in 0..segments) {
        val angle = i * 2.0 * Math.PI / segments
        val point = camera.project(
            Vec3(cos(angle) * radius, sin(angle) * radius, 0.0)
        )
        if (!point.visible && point.depth < 0.5) continue
        val offset = Offset(
            point.screen.x.toFloat(), point.screen.y.toFloat()
        )
        if (!started) {
            path.moveTo(offset.x, offset.y)
            started = true
        } else {
            path.lineTo(offset.x, offset.y)
        }
    }
    path.close()
    return path
}

private fun DrawScope.drawGroundDisc(
    camera: ThreeDCamera,
    radius: Double,
    color: Color
) {
    drawPath(groundPolygon(camera, radius), color)
}

private fun DrawScope.drawGroundRing(
    camera: ThreeDCamera,
    radius: Double,
    color: Color,
    width: Float
) {
    drawPath(
        groundPolygon(camera, radius), color,
        style = Stroke(width = width)
    )
}

private fun DrawScope.shadowAt(
    camera: ThreeDCamera,
    pos: Vec2,
    radiusWorld: Double
) {
    val center = camera.project(Vec3(pos.x, pos.y, 0.0))
    if (!center.visible) return
    val rx = (radiusWorld * center.scale).toFloat()
    drawOval(
        color = Color.Black.copy(alpha = 0.20f),
        topLeft = Offset(
            center.screen.x.toFloat() - rx,
            center.screen.y.toFloat() - rx * 0.28f
        ),
        size = Size(rx * 2f, rx * 0.56f)
    )
}

private fun DrawScope.drawIsland3D(
    camera: ThreeDCamera,
    island: SafeIsland
) {
    // Sand-Scheibe als Polygon um die Inselmitte.
    val path = Path()
    val segments = 36
    for (i in 0..segments) {
        val angle = i * 2.0 * Math.PI / segments
        val point = camera.project(
            Vec3(
                island.pos.x + cos(angle) * island.radius,
                island.pos.y + sin(angle) * island.radius,
                0.4
            )
        )
        val offset = Offset(
            point.screen.x.toFloat(), point.screen.y.toFloat()
        )
        if (i == 0) path.moveTo(offset.x, offset.y)
        else path.lineTo(offset.x, offset.y)
    }
    path.close()
    drawPath(path, Color(0xFFFFE3A3))
    drawPath(
        path, Color(0xFF2EC4B6).copy(alpha = 0.7f),
        style = Stroke(width = 3f)
    )
    // Palme: Stamm + Wedel.
    val base = camera.project(
        Vec3(island.pos.x, island.pos.y, 0.0)
    )
    val top = camera.project(
        Vec3(island.pos.x + 1.5, island.pos.y, 11.0)
    )
    if (base.visible && top.visible) {
        drawLine(
            Color(0xFF9C6B30),
            Offset(base.screen.x.toFloat(), base.screen.y.toFloat()),
            Offset(top.screen.x.toFloat(), top.screen.y.toFloat()),
            strokeWidth = (0.7 * base.scale).toFloat()
                .coerceAtLeast(2f)
        )
        for (frond in 0 until 6) {
            val angle = frond * Math.PI / 3.0
            val end = camera.project(
                Vec3(
                    island.pos.x + 1.5 + cos(angle) * 5.0,
                    island.pos.y + sin(angle) * 5.0,
                    9.5
                )
            )
            drawLine(
                Color(0xFF2E9E5B),
                Offset(top.screen.x.toFloat(), top.screen.y.toFloat()),
                Offset(end.screen.x.toFloat(), end.screen.y.toFloat()),
                strokeWidth = (0.45 * base.scale).toFloat()
                    .coerceAtLeast(2f)
            )
        }
    }
}

private fun DrawScope.drawObstacle3D(
    camera: ThreeDCamera,
    obstacle: Obstacle
) {
    shadowAt(camera, obstacle.pos, obstacle.radius)
    val base = camera.project(
        Vec3(obstacle.pos.x, obstacle.pos.y, 0.0)
    )
    if (!base.visible) return
    val scale = base.scale.toFloat()
    val center = Offset(
        base.screen.x.toFloat(), base.screen.y.toFloat()
    )
    when (obstacle.kind) {
        ObstacleKind.TREE -> {
            val trunkTop = camera.project(
                Vec3(
                    obstacle.pos.x, obstacle.pos.y,
                    obstacle.radius * 1.1
                )
            )
            drawLine(
                Color(0xFF9C6B30), center,
                Offset(
                    trunkTop.screen.x.toFloat(),
                    trunkTop.screen.y.toFloat()
                ),
                strokeWidth = (obstacle.radius * 0.32 * scale)
                    .toFloat().coerceAtLeast(3f)
            )
            // Krone als Kugel-Schichten.
            val canopyCenter = camera.project(
                Vec3(
                    obstacle.pos.x, obstacle.pos.y,
                    obstacle.radius * 1.9
                )
            )
            val canopy = Offset(
                canopyCenter.screen.x.toFloat(),
                canopyCenter.screen.y.toFloat()
            )
            val r = (obstacle.radius * scale.toDouble()).toFloat()
            drawCircle(Color(0xFF2E9E5B), r, canopy)
            drawCircle(
                Color(0xFF57C785), r * 0.72f,
                Offset(canopy.x - r * 0.25f, canopy.y - r * 0.3f)
            )
            drawCircle(
                Color.White.copy(alpha = 0.25f), r * 0.35f,
                Offset(canopy.x - r * 0.35f, canopy.y - r * 0.45f)
            )
        }

        ObstacleKind.ROCK -> {
            val r = (obstacle.radius * scale.toDouble()).toFloat()
            val path = Path().apply {
                moveTo(center.x - r, center.y)
                lineTo(center.x - r * 0.6f, center.y - r * 1.1f)
                lineTo(center.x + r * 0.2f, center.y - r * 1.45f)
                lineTo(center.x + r, center.y - r * 0.5f)
                lineTo(center.x + r, center.y)
                close()
            }
            drawPath(path, Color(0xFFA1887F))
            drawPath(
                path, Color(0xFF6D4C41),
                style = Stroke(width = 2.5f)
            )
        }
    }
}

private fun DrawScope.drawBillboard(
    camera: ThreeDCamera,
    pos: Vec2,
    heightWorld: Double,
    emoji: String,
    sizeWorld: Double,
    density: Float,
    textMeasurer: TextMeasurer
) {
    shadowAt(camera, pos, sizeWorld * 0.45)
    val point = camera.project(Vec3(pos.x, pos.y, heightWorld))
    if (!point.visible) return
    val fontSp = (sizeWorld * point.scale / density).toFloat()
        .coerceIn(10f, 72f)
    val layout = textMeasurer.measure(
        AnnotatedString(emoji), TextStyle(fontSize = fontSp.sp)
    )
    drawText(
        layout,
        topLeft = Offset(
            point.screen.x.toFloat() - layout.size.width / 2f,
            point.screen.y.toFloat() - layout.size.height / 2f
        )
    )
}

private fun DrawScope.drawSnack3D(
    camera: ThreeDCamera,
    snack: RenderSnack,
    time: Double,
    density: Float,
    textMeasurer: TextMeasurer
) {
    val bob = 1.6 + sin(time * 3.5 + snack.id) * 0.5
    if (snack.kind.special) {
        val point = camera.project(
            Vec3(snack.pos.x, snack.pos.y, bob + 1.0)
        )
        if (point.visible) {
            drawCircle(
                Color(0xFFFFD93D).copy(alpha = 0.45f),
                (4.5 * point.scale).toFloat(),
                Offset(
                    point.screen.x.toFloat(),
                    point.screen.y.toFloat()
                )
            )
        }
    }
    drawBillboard(
        camera, snack.pos, bob + 1.0, snack.kind.emoji,
        if (snack.kind.special) 6.5 else 4.2,
        density, textMeasurer
    )
}

private fun DrawScope.drawPlayer3D(
    camera: ThreeDCamera,
    player: RenderPlayer,
    isOwn: Boolean,
    time: Double,
    density: Float,
    textMeasurer: TextMeasurer
) {
    shadowAt(camera, player.pos, Balance.PLAYER_RADIUS * 1.05)
    val hop = if (player.vel.length > 1.0) {
        kotlin.math.abs(sin(time * 10.0 + player.id)) * 0.7
    } else {
        0.0
    }
    val centerPoint = camera.project(
        Vec3(
            player.pos.x, player.pos.y,
            Balance.PLAYER_RADIUS + hop
        )
    )
    if (!centerPoint.visible) return
    val scale = centerPoint.scale.toFloat()
    val center = Offset(
        centerPoint.screen.x.toFloat(),
        centerPoint.screen.y.toFloat()
    )
    val r = (Balance.PLAYER_RADIUS * scale).toFloat()
        .coerceAtLeast(4f)
    val bodyColor = if (player.role == Role.FROZEN) {
        Color(0xFFB0BEC5)
    } else {
        Color(player.figure.bodyColorArgb)
    }

    // Füßchen (v0.15.0): zwei kleine Ovale am Boden.
    for (side in listOf(-1f, 1f)) {
        drawOval(
            color = bodyColor,
            topLeft = Offset(
                center.x + side * r * 0.48f - r * 0.30f,
                center.y + r * 0.78f
            ),
            size = Size(r * 0.60f, r * 0.30f)
        )
    }
    // Charakter-Ohren (v0.15.0) vor den freien Ohren.
    when (player.figure.character) {
        CharacterKind.HASE -> for (side in listOf(-1f, 1f)) {
            drawOval(
                color = bodyColor,
                topLeft = Offset(
                    center.x + side * r * 0.42f - r * 0.20f,
                    center.y - r * 1.95f
                ),
                size = Size(r * 0.40f, r * 1.25f)
            )
            drawOval(
                color = Color(0xFFFFAFCC),
                topLeft = Offset(
                    center.x + side * r * 0.42f - r * 0.10f,
                    center.y - r * 1.78f
                ),
                size = Size(r * 0.20f, r * 0.92f)
            )
        }
        CharacterKind.PANDA -> for (side in listOf(-1f, 1f)) {
            drawCircle(
                Color(0xFF3B2F2F), r * 0.36f,
                Offset(center.x + side * r * 0.74f, center.y - r * 0.84f)
            )
        }
        CharacterKind.FROSCH -> for (side in listOf(-1f, 1f)) {
            drawCircle(
                bodyColor, r * 0.30f,
                Offset(center.x + side * r * 0.44f, center.y - r * 0.98f)
            )
        }
        CharacterKind.DINO -> for (i in -1..1) {
            val spike = Path().apply {
                moveTo(center.x + i * r * 0.42f - r * 0.18f, center.y - r * 0.92f)
                lineTo(center.x + i * r * 0.42f, center.y - r * 1.38f)
                lineTo(center.x + i * r * 0.42f + r * 0.18f, center.y - r * 0.92f)
                close()
            }
            drawPath(spike, Color(0xFFFFE3B3))
        }
        else -> Unit
    }
    // Ohren/Hörner/Fühler hinter dem Körper (nur Wusel
    // nutzt die freie Auswahl, sonst Charakter-Ohren).
    when (if (player.figure.character ==
        CharacterKind.WUSEL
    ) {
        player.figure.ears
    } else if (player.figure.character ==
        CharacterKind.KATZE ||
        player.figure.character == CharacterKind.FUCHS ||
        player.figure.character == CharacterKind.EULE
    ) {
        Ears.POINTY
    } else {
        Ears.NONE
    }) {
        Ears.POINTY, Ears.HORNS -> {
            for (side in listOf(-1f, 1f)) {
                val ear = Path().apply {
                    moveTo(center.x + side * r * 0.75f, center.y - r * 0.55f)
                    lineTo(center.x + side * r * 1.05f, center.y - r * 1.45f)
                    lineTo(center.x + side * r * 0.25f, center.y - r * 0.95f)
                    close()
                }
                drawPath(ear, bodyColor)
            }
        }
        Ears.ROUND -> {
            for (side in listOf(-1f, 1f)) {
                drawCircle(
                    bodyColor, r * 0.38f,
                    Offset(
                        center.x + side * r * 0.8f,
                        center.y - r * 0.85f
                    )
                )
            }
        }
        Ears.ANTENNA -> {
            for (side in listOf(-1f, 1f)) {
                val tip = Offset(
                    center.x + side * r * 0.55f,
                    center.y - r * 1.7f
                )
                drawLine(
                    bodyColor,
                    Offset(center.x + side * r * 0.3f, center.y - r * 0.9f),
                    tip, strokeWidth = r * 0.09f
                )
                drawCircle(Color(0xFFFFD93D), r * 0.16f, tip)
            }
        }
        Ears.NONE -> Unit
    }

    // Körper als schattierte Kugel + Bauch + Glanz.
    drawCircle(bodyColor, r, center)
    drawCircle(
        Color.White.copy(alpha = 0.35f), r * 0.62f,
        Offset(center.x, center.y + r * 0.28f)
    )
    drawCircle(
        Color.White.copy(alpha = 0.55f), r * 0.30f,
        Offset(center.x - r * 0.35f, center.y - r * 0.42f)
    )
    // Wangen (v0.15.0).
    for (side in listOf(-1f, 1f)) {
        drawCircle(
            Color(0xFFFF9E9E).copy(alpha = 0.75f), r * 0.16f,
            Offset(center.x + side * r * 0.58f, center.y + r * 0.08f)
        )
    }
    // Schnauze Fuchs/Dino, Patches Panda, Schnabel Eule.
    when (player.figure.character) {
        CharacterKind.FUCHS, CharacterKind.DINO -> drawOval(
            color = Color.White.copy(alpha = 0.9f),
            topLeft = Offset(center.x - r * 0.42f, center.y - r * 0.02f),
            size = Size(r * 0.84f, r * 0.62f)
        )
        CharacterKind.PANDA -> for (side in listOf(-1f, 1f)) {
            drawOval(
                color = Color(0xFF3B2F2F).copy(alpha = 0.85f),
                topLeft = Offset(
                    center.x + side * r * 0.36f - r * 0.24f,
                    center.y - r * 0.46f
                ),
                size = Size(r * 0.48f, r * 0.58f)
            )
        }
        CharacterKind.EULE -> {
            val beak = Path().apply {
                moveTo(center.x - r * 0.14f, center.y + r * 0.02f)
                lineTo(center.x + r * 0.14f, center.y + r * 0.02f)
                lineTo(center.x, center.y + r * 0.26f)
                close()
            }
            drawPath(beak, Color(0xFFFFB703))
        }
        else -> Unit
    }
    // Fänger-Schal.
    if (player.role == Role.CATCHER) {
        drawArc(
            color = Color(0xFFE63946),
            startAngle = 15f, sweepAngle = 150f,
            useCenter = false,
            topLeft = Offset(center.x - r, center.y - r * 0.55f),
            size = Size(r * 2f, r * 1.1f),
            style = Stroke(width = r * 0.34f)
        )
    }
    // Augen + Mund (Billboard-Gesicht zur Kamera).
    for (side in listOf(-1f, 1f)) {
        drawCircle(
            Color(0xFF3B2F2F), r * 0.145f,
            Offset(center.x + side * r * 0.34f, center.y - r * 0.12f)
        )
        drawCircle(
            Color.White, r * 0.055f,
            Offset(
                center.x + side * r * 0.34f - r * 0.03f,
                center.y - r * 0.17f
            )
        )
    }
    drawArc(
        color = Color(0xFF3B2F2F),
        startAngle = 25f, sweepAngle = 130f,
        useCenter = false,
        topLeft = Offset(center.x - r * 0.34f, center.y - r * 0.05f),
        size = Size(r * 0.68f, r * 0.5f),
        style = Stroke(width = r * 0.07f)
    )
    // Accessoire-Andeutung als Emoji über dem Kopf.
    val accessoryEmoji = when {
        Accessory.PARTY_HAT in player.figure.accessories -> "🎉"
        Accessory.BOW in player.figure.accessories -> "🎀"
        Accessory.CAP in player.figure.accessories -> "🧢"
        Accessory.FLOWER in player.figure.accessories -> "🌸"
        Accessory.GLASSES in player.figure.accessories -> "👓"
        else -> null
    }
    if (accessoryEmoji != null) {
        drawBillboard(
            camera, player.pos,
            Balance.PLAYER_RADIUS * 2.35 + hop,
            accessoryEmoji, 4.5, density, textMeasurer
        )
    }
    // Getragenes Item: goldener Ring am Boden + Emoji.
    player.carriedTreat?.let { treat ->
        val ground = camera.project(
            Vec3(player.pos.x, player.pos.y, 0.2)
        )
        if (ground.visible) {
            val ringR = (Balance.PLAYER_RADIUS * 1.5 *
                ground.scale).toFloat()
            drawOval(
                color = Color(0xFFFFB703),
                topLeft = Offset(
                    ground.screen.x.toFloat() - ringR,
                    ground.screen.y.toFloat() - ringR * 0.3f
                ),
                size = Size(ringR * 2f, ringR * 0.6f),
                style = Stroke(width = 4f)
            )
        }
        drawBillboard(
            camera, player.pos + Vec2(3.5, 0.0),
            Balance.PLAYER_RADIUS * 2.2 + hop,
            treat.emoji, 5.0, density, textMeasurer
        )
    }
    // Rollen-Zeichen + Name als Schild.
    val marker = when (player.role) {
        Role.CROWN -> "👑"
        Role.BOMB -> "💣"
        Role.FROZEN -> "🗿"
        Role.CATCHER -> "!"
        Role.RUNNER -> null
    }
    if (marker != null) {
        drawBillboard(
            camera, player.pos,
            Balance.PLAYER_RADIUS * 2.9 + hop,
            marker, 5.0, density, textMeasurer
        )
    }
    val nameLayout = textMeasurer.measure(
        AnnotatedString(
            if (isOwn) "⭐ ${player.name}" else player.name
        ),
        TextStyle(
            fontSize = 13.sp, fontWeight = FontWeight.Bold,
            color = Color(0xFF3B2F2F)
        )
    )
    val nameTop = center.y - r * 1.95f - nameLayout.size.height
    drawRoundRect(
        color = Color.White.copy(alpha = 0.85f),
        topLeft = Offset(
            center.x - nameLayout.size.width / 2f - 6f,
            nameTop - 2f
        ),
        size = Size(
            nameLayout.size.width + 12f,
            nameLayout.size.height + 4f
        ),
        cornerRadius = androidx.compose.ui.geometry
            .CornerRadius(10f, 10f)
    )
    drawText(
        nameLayout,
        topLeft = Offset(
            center.x - nameLayout.size.width / 2f, nameTop
        )
    )
}
