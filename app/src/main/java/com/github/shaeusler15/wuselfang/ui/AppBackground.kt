package com.github.shaeusler15.wuselfang.ui

import android.graphics.BitmapFactory
import android.provider.Settings
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.platform.LocalContext
import com.github.shaeusler15.wuselfang.core.BackgroundSettings
import com.github.shaeusler15.wuselfang.core.BackgroundTheme
import com.github.shaeusler15.wuselfang.core.RoomKind
import com.github.shaeusler15.wuselfang.core.RoomAssetCamera
import com.github.shaeusler15.wuselfang.core.RoomParallax
import com.github.shaeusler15.wuselfang.core.SeasonalAtmosphere
import com.github.shaeusler15.wuselfang.core.SeasonalAtmosphereLogic
import com.github.shaeusler15.wuselfang.core.WindowTapLogic
import androidx.compose.ui.geometry.Rect
import java.util.Calendar
import com.github.shaeusler15.wuselfang.R
import kotlin.math.PI
import kotlin.math.sin

/**
 * Room backgrounds (v0.24.0, Simon): the landscape
 * themes are gone, every background is a room variant
 * for a target group. The children's room is Simon's
 * approved panorama picture (docs/ASSETS.md), the other
 * rooms are drawn on canvas in ui/RoomVariants.kt, each
 * with a real window and seasonal atmosphere. The
 * winter-morning room (v0.25.0) is a second painted
 * picture: cozy window, snowy village at sunrise and
 * Wusel on the sill, panning across the tabs like the
 * children's panorama. Bright
 * enough that cards, header and text stay readable.
 *
 * Animation nur im Vordergrund (Frame-Schleife, ~20 fps
 * gedrosselt), abschaltbar in den Einstellungen und
 * respektiert die System-Animationsskala (0 = aus).
 * Im Spiel ([reduced]) steht das Bild still und liegt
 * unter einem hellen Schleier – Arena bleibt Fokus.
 */
@Composable
fun AppBackground(
    settings: BackgroundSettings,
    reduced: Boolean,
    modifier: Modifier = Modifier,
    /** Raum beim Räume-Hintergrund (v0.14.0). */
    room: RoomKind = RoomKind.STAGE,
    /**
     * Kontinuierliche Inhalts-Position im Kinderzimmer
     * 0..3 (v0.16.1): Kuschel-, Ankleide-, Regal- und
     * Spielecke desselben Raums nebeneinander, gleiche
     * Wand/Boden/Girlande. Der Hintergrund folgt mit
     * Parallax nur 75 % dieser Strecke (v0.17.0,
     * [RoomParallax]). Null = fester Bereich.
     */
    roomPosition: Float? = null
) {
    val context = LocalContext.current
    val systemScale = remember {
        Settings.Global.getFloat(
            context.contentResolver,
            Settings.Global.ANIMATOR_DURATION_SCALE,
            1f
        )
    }
    var timeSec by remember { mutableFloatStateOf(0f) }
    // Seasonal window atmosphere (v0.23.0): simulated
    // from the local date/time, no internet needed.
    val baseAtmosphere = remember {
        currentSeasonalAtmosphere()
    }
    // Window tap (v0.25.2, Simon): tapping the window
    // cycles day part and weather for this session.
    var tappedAtmosphere by remember {
        mutableStateOf<SeasonalAtmosphere?>(null)
    }
    val atmosphere = tappedAtmosphere ?: baseAtmosphere
    var tapLabel by remember { mutableStateOf<String?>(null) }
    var tapCount by remember { mutableIntStateOf(0) }
    LaunchedEffect(tapCount) {
        if (tapCount > 0) {
            delay(1800)
            tapLabel = null
        }
    }
    // Event rooms (v0.25.1): Easter/Christmas rooms
    // switch on automatically in season unless the
    // user opted out in the options.
    val theme = settings.effectiveTheme(baseAtmosphere.holiday)
    val animate = settings.animated && !reduced &&
        systemScale > 0f && !LocalReducedMotion.current
    LaunchedEffect(animate) {
        if (!animate) return@LaunchedEffect
        var startMs = -1L
        var lastMs = 0L
        while (true) {
            withFrameMillis { frameMs ->
                if (startMs < 0L) startMs = frameMs
                if (frameMs - lastMs >= 50L) {
                    lastMs = frameMs
                    timeSec = (frameMs - startMs) / 1000f *
                        systemScale.coerceIn(0.2f, 2f)
                }
            }
        }
    }
    val position = roomPosition
        ?: RoomKind.entries.indexOf(room).toFloat()
    var canvasSize by remember { mutableStateOf(Size.Zero) }
    Box(modifier = modifier) {
    if (theme == BackgroundTheme.CHILDREN ||
        theme == BackgroundTheme.WINTER_MORNING ||
        theme == BackgroundTheme.EASTER ||
        theme == BackgroundTheme.CHRISTMAS
    ) {
        // Kinderzimmer-Panorama (v0.17.0, Simons
        // freigegebenes Bild): Blick aus oberer Raumecke
        // schräg nach unten, EIN Raum mit vier Bereichen
        // links nach rechts – Bett/Fenster (Home),
        // Schrank/Spiegel (Wusel), Bücherregal (Album),
        // Spielkonsole/Zahnräder (Optionen). Tabs fahren
        // als Kamera-Schwenk durchs Panorama (Ausschnitt
        // je Bereich, Parallax-Fortschritt 75 %, siehe
        // RoomAssetCamera). Canvas bleibt nur Fallback,
        // falls das Asset technisch nicht lädt.
        val bitmap = rememberRoomBitmap(theme)
        Canvas(
            modifier = Modifier.fillMaxSize()
                .onSizeChanged {
                    canvasSize = Size(
                        it.width.toFloat(), it.height.toFloat()
                    )
                }
        ) {
            val veil = if (reduced) 0.55f else 0.05f
            if (bitmap != null) {
                drawRoomAsset(
                    bitmap, position, veil, atmosphere,
                    timeSec,
                    window = when (theme) {
                        BackgroundTheme.WINTER_MORNING ->
                            WINTER_MORNING_WINDOW
                        BackgroundTheme.EASTER ->
                            EASTER_WINDOW
                        BackgroundTheme.CHRISTMAS ->
                            CHRISTMAS_WINDOW
                        else -> PANORAMA_WINDOW
                    },
                    paintedWindow = theme !=
                        BackgroundTheme.CHILDREN
                )
            } else {
                RoomKind.entries.forEachIndexed { index, kind ->
                    val offset = RoomParallax.roomOffsetPx(
                        index, position, size.width
                    )
                    if (kotlin.math.abs(offset) < size.width) {
                        translate(left = offset) {
                            drawRoom(kind, timeSec, veil)
                        }
                    }
                }
                // Canvas fallback window (cozy corner).
                val offset = RoomParallax.roomOffsetPx(
                    0, position, size.width
                )
                val base = roomWindowRect(size)
                drawSeasonalAtmosphere(
                    atmosphere, timeSec,
                    Rect(
                        offset + base.left, base.top,
                        offset + base.right, base.bottom
                    )
                )
            }
        }
    } else {
    // Room variants (v0.24.0): canvas rooms for the
    // other target groups, each with the same window.
    Canvas(
        modifier = Modifier.fillMaxSize()
            .onSizeChanged {
                canvasSize = Size(
                    it.width.toFloat(), it.height.toFloat()
                )
            }
    ) {
        drawRoomVariant(
            theme = theme,
            room = room,
            timeSec = timeSec,
            veilAlpha = if (reduced) 0.52f else 0.05f,
            atmosphere = atmosphere
        )
    }
    }
    // Window tap observer: initial pass, never consumes,
    // so buttons and scrolling above keep working; a
    // short tap inside the window cycles the outside.
    val windowRect = windowRectForTap(
        theme, position, canvasSize
    )
    if (!reduced && windowRect != null) {
        Box(
            modifier = Modifier.fillMaxSize()
                .testTag("window_tap")
                .semantics {
                    contentDescription =
                        "Fenster antippen: Tageszeit " +
                            "und Wetter wechseln"
                }
                .pointerInput(windowRect, atmosphere) {
                    awaitPointerEventScope {
                        while (true) {
                            val downEvent = awaitPointerEvent(
                                PointerEventPass.Initial
                            )
                            val down = downEvent.changes
                                .firstOrNull { it.pressed }
                                ?: continue
                            if (!windowRect.contains(
                                    down.position
                                )
                            ) {
                                continue
                            }
                            val start = down.position
                            val startMs = down.uptimeMillis
                            var tapped = false
                            var waiting = true
                            while (waiting) {
                                val event = awaitPointerEvent(
                                    PointerEventPass.Initial
                                )
                                val change = event.changes
                                    .firstOrNull {
                                        it.id == down.id
                                    }
                                if (change == null ||
                                    !change.pressed
                                ) {
                                    waiting = false
                                    tapped = change != null &&
                                        (change.position - start)
                                            .getDistance() < 48f &&
                                        change.uptimeMillis -
                                            startMs < 450L
                                } else if (
                                    (change.position - start)
                                        .getDistance() >= 48f
                                ) {
                                    waiting = false
                                }
                            }
                            if (tapped) {
                                val next = WindowTapLogic
                                    .tapped(atmosphere)
                                tappedAtmosphere = next
                                tapLabel = WindowTapLogic
                                    .label(next)
                                tapCount++
                            }
                        }
                    }
                }
        )
    }
    tapLabel?.let { label ->
        val density = LocalDensity.current
        val labelOffset = with(density) {
            val rect = windowRect
            if (rect == null) {
                16.dp to 84.dp
            } else {
                (rect.left.toDp() + 8.dp)
                    .coerceAtLeast(8.dp) to
                    (rect.bottom.toDp() + 10.dp)
                        .coerceAtMost(
                            (canvasSize.height.toDp() -
                                120.dp).coerceAtLeast(84.dp)
                        )
            }
        }
        Box(
            modifier = Modifier
                .align(Alignment.TopStart)
                .offset(
                    x = labelOffset.first,
                    y = labelOffset.second
                )
                .clip(RoundedCornerShape(16.dp))
                .background(Color.White.copy(alpha = 0.96f))
                .padding(horizontal = 12.dp, vertical = 7.dp)
                .testTag("window_tap_label")
        ) {
            Text(
                label,
                fontSize = 15.sp,
                fontWeight = FontWeight.ExtraBold,
                color = Color(0xFF3B2F2F)
            )
        }
    }
    }
}

/**
 * Window rectangle in screen space for tap hit
 * testing, mapped through the same panorama crop
 * the drawing uses (v0.25.2).
 */
private fun windowRectForTap(
    theme: BackgroundTheme,
    position: Float,
    size: Size
): Rect? {
    if (size.width <= 0f || size.height <= 0f) return null
    val painted = theme == BackgroundTheme.CHILDREN ||
        theme == BackgroundTheme.WINTER_MORNING ||
        theme == BackgroundTheme.EASTER ||
        theme == BackgroundTheme.CHRISTMAS
    if (!painted) return roomWindowRect(size)
    val window = when (theme) {
        BackgroundTheme.WINTER_MORNING ->
            WINTER_MORNING_WINDOW
        BackgroundTheme.EASTER -> EASTER_WINDOW
        BackgroundTheme.CHRISTMAS -> CHRISTMAS_WINDOW
        else -> PANORAMA_WINDOW
    }
    val imageAspect = when (theme) {
        BackgroundTheme.WINTER_MORNING -> 1792f / 1050f
        BackgroundTheme.EASTER,
        BackgroundTheme.CHRISTMAS -> 2048f / 960f
        else -> RoomAssetCamera.IMAGE_ASPECT
    }
    val crop = RoomAssetCamera.cropForPage(
        pagePosition = position,
        viewportAspect = size.width / size.height,
        imageAspect = imageAspect
    )
    val rect = Rect(
        left = (window.left - crop.left) /
            crop.width * size.width,
        top = (window.top - crop.top) /
            crop.height * size.height,
        right = (window.right - crop.left) /
            crop.width * size.width,
        bottom = (window.bottom - crop.top) /
            crop.height * size.height
    )
    // Only tappable while the window is on screen.
    return if (rect.right > 0f && rect.left < size.width &&
        rect.bottom > 0f && rect.top < size.height
    ) {
        rect
    } else {
        null
    }
}

/**
 * Panorama-Asset einmalig laden: Kinderzimmer
 * (2048x973 WebP) oder Wintermorgen (1792x1050 WebP,
 * v0.25.0). Null, falls das Asset nicht lädt - dann
 * zeichnet der Canvas-Fallback den Raum.
 */
@Composable
private fun rememberRoomBitmap(
    theme: BackgroundTheme
): ImageBitmap? {
    val context = LocalContext.current
    return remember(theme) {
        try {
            BitmapFactory.decodeResource(
                context.resources,
                when (theme) {
                    BackgroundTheme.WINTER_MORNING ->
                        R.drawable.wintermorgen
                    BackgroundTheme.EASTER ->
                        R.drawable.ostern
                    BackgroundTheme.CHRISTMAS ->
                        R.drawable.weihnachten
                    else -> R.drawable.kinderzimmer
                }
            )?.asImageBitmap()
        } catch (e: Exception) {
            null
        }
    }
}

/**
 * Kinderzimmer-Bild als Hintergrund: Ausschnitt folgt
 * der Tab-Position (Parallax-Schwenk), heller Schleier
 * für Text-Lesbarkeit unter transparenten Karten.
 */
private fun DrawScope.drawRoomAsset(
    bitmap: ImageBitmap,
    pagePosition: Float,
    veilAlpha: Float,
    atmosphere: SeasonalAtmosphere? = null,
    timeSec: Float = 0f,
    window: Rect = PANORAMA_WINDOW,
    paintedWindow: Boolean = false
) {
    if (size.width <= 0f || size.height <= 0f) return
    val crop = RoomAssetCamera.cropForPage(
        pagePosition = pagePosition,
        viewportAspect = size.width / size.height,
        imageAspect = bitmap.width.toFloat() / bitmap.height
    )
    drawImage(
        image = bitmap,
        srcOffset = IntOffset(
            (crop.left * bitmap.width).toInt(),
            (crop.top * bitmap.height).toInt()
        ),
        srcSize = IntSize(
            (crop.width * bitmap.width).toInt().coerceAtLeast(1),
            (crop.height * bitmap.height).toInt().coerceAtLeast(1)
        ),
        dstSize = IntSize(
            size.width.toInt().coerceAtLeast(1),
            size.height.toInt().coerceAtLeast(1)
        )
    )
    if (atmosphere != null) {
        // Map the panorama window glass into screen space
        // through the same crop, so weather/birds/decor
        // sit exactly in the window while panning.
        val windowRect = Rect(
            left = (window.left - crop.left) /
                crop.width * size.width,
            top = (window.top - crop.top) /
                crop.height * size.height,
            right = (window.right - crop.left) /
                crop.width * size.width,
            bottom = (window.bottom - crop.top) /
                crop.height * size.height
        )
        drawSeasonalAtmosphere(
            atmosphere, timeSec, windowRect,
            paintedWindow = paintedWindow
        )
    }
    if (veilAlpha > 0f) {
        drawRect(
            color = Color(0xFFFFF9EC).copy(alpha = veilAlpha),
            size = size
        )
    }
}

/** Current local date/time as seasonal atmosphere. */
private fun currentSeasonalAtmosphere(): SeasonalAtmosphere {
    val now = Calendar.getInstance()
    return SeasonalAtmosphereLogic.forDateTime(
        year = now.get(Calendar.YEAR),
        month = now.get(Calendar.MONTH) + 1,
        day = now.get(Calendar.DAY_OF_MONTH),
        hour = now.get(Calendar.HOUR_OF_DAY)
    )
}

/** Kleine Vorschau eines Themas für die Auswahl-Chips. */
@Composable
fun BackgroundPreview(
    theme: BackgroundTheme,
    modifier: Modifier = Modifier
) {
    val bitmap = if (
        theme == BackgroundTheme.CHILDREN ||
        theme == BackgroundTheme.WINTER_MORNING ||
        theme == BackgroundTheme.EASTER ||
        theme == BackgroundTheme.CHRISTMAS
    ) {
        rememberRoomBitmap(theme)
    } else {
        null
    }
    Canvas(modifier = modifier) {
        if (theme == BackgroundTheme.CHILDREN ||
            theme == BackgroundTheme.WINTER_MORNING ||
            theme == BackgroundTheme.EASTER ||
            theme == BackgroundTheme.CHRISTMAS
        ) {
            if (bitmap != null) {
                // Winter morning preview shows the window
                // with the Wusel on the sill (right half).
                drawRoomAsset(
                    bitmap,
                    pagePosition = if (
                        theme == BackgroundTheme.CHILDREN
                    ) {
                        0f
                    } else {
                        2.2f
                    },
                    veilAlpha = 0f,
                    atmosphere = currentSeasonalAtmosphere(),
                    timeSec = 14f,
                    window = when (theme) {
                        BackgroundTheme.WINTER_MORNING ->
                            WINTER_MORNING_WINDOW
                        BackgroundTheme.EASTER ->
                            EASTER_WINDOW
                        BackgroundTheme.CHRISTMAS ->
                            CHRISTMAS_WINDOW
                        else -> PANORAMA_WINDOW
                    },
                    paintedWindow = theme !=
                        BackgroundTheme.CHILDREN
                )
            } else {
                drawRoom(RoomKind.STAGE, timeSec = 14f, veilAlpha = 0f)
            }
        } else {
            drawRoomVariant(
                theme = theme,
                room = RoomKind.STAGE,
                timeSec = 14f,
                veilAlpha = 0f,
                atmosphere = currentSeasonalAtmosphere()
            )
        }
    }
}

private fun DrawScope.sky(colors: List<Color>) {
    drawRect(
        brush = Brush.verticalGradient(
            colors = colors,
            startY = 0f,
            endY = size.height
        ),
        size = size
    )
}

private fun DrawScope.sun(center: Offset, radius: Float, color: Color) {
    drawCircle(
        color = color.copy(alpha = 0.22f),
        radius = radius * 1.9f,
        center = center
    )
    drawCircle(
        color = color.copy(alpha = 0.35f),
        radius = radius * 1.35f,
        center = center
    )
    drawCircle(color = color, radius = radius, center = center)
}

private fun frac(value: Float): Float = value - kotlin.math.floor(value)

// ---------- Räume (v0.14.0) ----------

/**
 * EIN gemütliches Kinderzimmer (v0.16.1, Simon war mit den
 * getrennten Räumen total unzufrieden): gleiche Wandfarbe,
 * gleicher Holzboden, gleiches Fensterlicht und eine
 * durchgehende Girlande über alle vier Bereiche – man
 * wischt durch denselben Raum, nicht durch ein Haus.
 * Home = Kuschel-Ecke (Fenster, Bett, Teppich, Lampe,
 * Spielsachen), Wusel = Ankleide-/Spiegel-Ecke,
 * Album = Sammel-/Bücherregal-Ecke, Optionen =
 * Schaltzentrale als Spielecke im selben Zimmer.
 * Keine Bühne, keine Türbögen, keine getrennten Räume.
 * Wände bleiben hell genug für dunkle Tinte auf leicht
 * transparenten Karten; Möbel sitzen an Rändern/unten.
 */
private fun DrawScope.drawRoom(
    room: RoomKind,
    timeSec: Float,
    veilAlpha: Float
) {
    val w = size.width
    val h = size.height
    if (w <= 0f || h <= 0f) return
    // Gleiche warme Wand in jedem Bereich.
    sky(listOf(Color(0xFFFDF0DC), Color(0xFFF7DFC2)))
    // Tapeten-Sterne, in jedem Bereich gleiches Muster.
    for (i in 0 until 36) {
        val x = frac(sin(i * 149.3f) * 27183.1f) * w
        val y = frac(sin(i * 83.9f) * 15431.7f) * h * 0.68f
        drawCircle(
            color = Color(0xFFF2C14E).copy(alpha = 0.22f),
            radius = minOf(w, h) * 0.007f + 1.5f,
            center = Offset(x, y)
        )
    }
    // Fensterlicht von links oben, überall gleich.
    drawRect(
        brush = Brush.linearGradient(
            listOf(
                Color(0xFFFFF3C4).copy(alpha = 0.35f),
                Color.Transparent
            ),
            start = Offset(0f, 0f),
            end = Offset(w * 0.9f, h * 0.8f)
        ),
        size = size
    )
    when (room) {
        RoomKind.STAGE -> drawCozyCorner(timeSec)
        RoomKind.DRESSING -> drawDressingCorner(timeSec)
        RoomKind.COLLECTION -> drawShelfCorner(timeSec)
        RoomKind.WORKSHOP -> drawPlayControlCorner(timeSec)
    }
    drawWoodFloor()
    drawGarland(timeSec)
    if (veilAlpha > 0f) {
        drawRect(
            color = Color(0xFFFFF9EC).copy(alpha = veilAlpha),
            size = size
        )
    }
}

/** Girlande oben, läuft über alle Bereiche weiter. */
private fun DrawScope.drawGarland(timeSec: Float) {
    val w = size.width
    val h = size.height
    val colors = listOf(
        Color(0xFFE07840), Color(0xFF7FB069),
        Color(0xFFF2C14E), Color(0xFF6BA8C9),
        Color(0xFFE58BB1)
    )
    for (i in 0 until 10) {
        val x = w * (0.03f + i * 0.105f)
        val sag = sin(i / 9f * PI.toFloat()) * h * 0.018f
        val sway = sin(timeSec * 1.4f + i) * 2f
        val flag = Path().apply {
            moveTo(x, h * 0.02f + sag)
            lineTo(x + w * 0.07f, h * 0.02f + sag)
            lineTo(x + w * 0.035f + sway, h * 0.075f + sag)
            close()
        }
        drawPath(flag, color = colors[i % colors.size]
            .copy(alpha = 0.85f))
    }
}

/** Holzboden unten mit Dielen + Fußleiste (ein Raum). */
private fun DrawScope.drawWoodFloor() {
    val w = size.width
    val h = size.height
    val floorTop = h * 0.80f
    drawRect(
        brush = Brush.verticalGradient(
            listOf(Color(0xFFD9A066), Color(0xFFB97F4C)),
            startY = floorTop, endY = h
        ),
        topLeft = Offset(0f, floorTop),
        size = Size(w, h - floorTop)
    )
    drawRect(
        color = Color(0xFF9C6B3F),
        topLeft = Offset(0f, floorTop - h * 0.012f),
        size = Size(w, h * 0.012f)
    )
    for (i in 1..5) {
        val x = w * i / 6f
        drawLine(
            color = Color(0xFF9C6B3F).copy(alpha = 0.4f),
            start = Offset(x, floorTop),
            end = Offset(x - w * 0.04f, h),
            strokeWidth = 2f
        )
    }
}

/** Runder Teppich auf dem Boden. */
private fun DrawScope.drawRug(color: Color) {
    val w = size.width
    val h = size.height
    drawOval(
        color = color.copy(alpha = 0.75f),
        topLeft = Offset(w * 0.16f, h * 0.835f),
        size = Size(w * 0.68f, h * 0.125f)
    )
    drawOval(
        color = Color.White.copy(alpha = 0.35f),
        topLeft = Offset(w * 0.26f, h * 0.855f),
        size = Size(w * 0.48f, h * 0.085f)
    )
}

/** Bilderrahmen an der Wand. */
private fun DrawScope.drawPicture(
    x: Float, y: Float, pw: Float, ph: Float, inner: Color
) {
    drawRoundRect(
        color = Color(0xFFB08968),
        topLeft = Offset(x, y),
        size = Size(pw, ph),
        cornerRadius = androidx.compose.ui.geometry
            .CornerRadius(6f, 6f)
    )
    drawRect(
        color = inner,
        topLeft = Offset(x + pw * 0.08f, y + ph * 0.08f),
        size = Size(pw * 0.84f, ph * 0.84f)
    )
    drawCircle(
        color = Color(0xFFF2C14E),
        radius = pw * 0.14f,
        center = Offset(x + pw * 0.32f, y + ph * 0.34f)
    )
    val hill = Path().apply {
        moveTo(x + pw * 0.08f, y + ph * 0.92f)
        quadraticBezierTo(
            x + pw * 0.45f, y + ph * 0.45f,
            x + pw * 0.92f, y + ph * 0.92f
        )
        close()
    }
    drawPath(hill, color = Color(0xFF7FB069).copy(alpha = 0.8f))
}

/** Home: Kuschel-Ecke mit Fenster, Bett, Lampe, Spielzeug. */
private fun DrawScope.drawCozyCorner(timeSec: Float) {
    val w = size.width
    val h = size.height
    // Fenster links mit Vorhängen und Sonne.
    val winX = w * 0.05f
    val winY = h * 0.12f
    val winW = w * 0.34f
    val winH = h * 0.34f
    drawRoundRect(
        color = Color(0xFFB08968),
        topLeft = Offset(winX, winY),
        size = Size(winW, winH),
        cornerRadius = androidx.compose.ui.geometry
            .CornerRadius(14f, 14f)
    )
    drawRect(
        brush = Brush.verticalGradient(
            listOf(Color(0xFFBFE6F7), Color(0xFFE8F7FF)),
            startY = winY, endY = winY + winH
        ),
        topLeft = Offset(winX + 6f, winY + 6f),
        size = Size(winW - 12f, winH - 12f)
    )
    sun(
        Offset(winX + winW * 0.72f, winY + winH * 0.28f),
        winW * 0.13f, Color(0xFFFFD93D)
    )
    drawLine(
        color = Color(0xFFB08968),
        start = Offset(winX + winW / 2f, winY),
        end = Offset(winX + winW / 2f, winY + winH),
        strokeWidth = 5f
    )
    for (side in 0..1) {
        val cx = if (side == 0) winX - w * 0.015f
        else winX + winW - w * 0.055f
        drawRoundRect(
            color = Color(0xFFE58BB1).copy(alpha = 0.9f),
            topLeft = Offset(cx, winY - h * 0.015f),
            size = Size(w * 0.07f, winH * 1.08f),
            cornerRadius = androidx.compose.ui.geometry
                .CornerRadius(10f, 10f)
        )
    }
    // Bilder rechts.
    drawPicture(w * 0.68f, h * 0.14f, w * 0.20f, h * 0.15f,
        Color(0xFFE8F7FF))
    drawPicture(w * 0.80f, h * 0.34f, w * 0.15f, h * 0.11f,
        Color(0xFFFFF3C4))
    // Bett unten links: Rahmen, Matratze, Decke, Kissen.
    val bedY = h * 0.66f
    drawRoundRect(
        color = Color(0xFFB08968),
        topLeft = Offset(w * 0.03f, bedY - h * 0.10f),
        size = Size(w * 0.07f, h * 0.24f),
        cornerRadius = androidx.compose.ui.geometry
            .CornerRadius(10f, 10f)
    )
    drawRoundRect(
        color = Color.White,
        topLeft = Offset(w * 0.06f, bedY),
        size = Size(w * 0.52f, h * 0.075f),
        cornerRadius = androidx.compose.ui.geometry
            .CornerRadius(12f, 12f)
    )
    drawRoundRect(
        color = Color(0xFF8FC1A9),
        topLeft = Offset(w * 0.24f, bedY + h * 0.012f),
        size = Size(w * 0.34f, h * 0.085f),
        cornerRadius = androidx.compose.ui.geometry
            .CornerRadius(12f, 12f)
    )
    drawRoundRect(
        color = Color(0xFFFFF6E8),
        topLeft = Offset(w * 0.085f, bedY - h * 0.035f),
        size = Size(w * 0.16f, h * 0.055f),
        cornerRadius = androidx.compose.ui.geometry
            .CornerRadius(14f, 14f)
    )
    drawRect(
        color = Color(0xFF9C6B3F),
        topLeft = Offset(w * 0.06f, bedY + h * 0.075f),
        size = Size(w * 0.52f, h * 0.03f)
    )
    // Lampe rechts mit warmem Schein.
    val lampX = w * 0.86f
    val glow = 0.20f + 0.04f * sin(timeSec * 2f)
    drawCircle(
        color = Color(0xFFFFE3B3).copy(alpha = glow),
        radius = w * 0.16f,
        center = Offset(lampX, h * 0.58f)
    )
    drawLine(
        color = Color(0xFF8A5A38),
        start = Offset(lampX, h * 0.80f),
        end = Offset(lampX, h * 0.60f),
        strokeWidth = 6f
    )
    val shade = Path().apply {
        moveTo(lampX - w * 0.055f, h * 0.60f)
        lineTo(lampX + w * 0.055f, h * 0.60f)
        lineTo(lampX + w * 0.035f, h * 0.52f)
        lineTo(lampX - w * 0.035f, h * 0.52f)
        close()
    }
    drawPath(shade, color = Color(0xFFF2C14E))
    // Spielsachen: Bauklötze + Ball auf dem Teppich.
    drawRug(Color(0xFFE58BB1))
    val blocks = listOf(
        Triple(0.66f, 0.885f, Color(0xFFE07840)),
        Triple(0.72f, 0.885f, Color(0xFF6BA8C9)),
        Triple(0.69f, 0.845f, Color(0xFF7FB069))
    )
    for ((bx, by, color) in blocks) {
        drawRoundRect(
            color = color,
            topLeft = Offset(w * bx, h * by),
            size = Size(w * 0.055f, h * 0.04f),
            cornerRadius = androidx.compose.ui.geometry
                .CornerRadius(5f, 5f)
        )
    }
    drawCircle(
        color = Color(0xFFE63946),
        radius = w * 0.032f,
        center = Offset(w * 0.60f, h * 0.915f)
    )
    drawCircle(
        color = Color.White.copy(alpha = 0.7f),
        radius = w * 0.011f,
        center = Offset(w * 0.59f, h * 0.905f)
    )
}

/** Wusel: Ankleide-/Spiegel-Ecke im selben Zimmer. */
private fun DrawScope.drawDressingCorner(timeSec: Float) {
    val w = size.width
    val h = size.height
    // Bogen-Spiegel links.
    val mirrorW = w * 0.32f
    val mirrorH = h * 0.52f
    val mx = w * 0.06f
    val my = h * 0.14f
    drawRoundRect(
        color = Color(0xFFB08968),
        topLeft = Offset(mx, my),
        size = Size(mirrorW, mirrorH),
        cornerRadius = androidx.compose.ui.geometry
            .CornerRadius(mirrorW / 2f, mirrorW / 2f)
    )
    drawRoundRect(
        brush = Brush.verticalGradient(
            listOf(Color(0xFFEAF7FF), Color(0xFFCDEBF5)),
            startY = my, endY = my + mirrorH
        ),
        topLeft = Offset(mx + w * 0.02f, my + h * 0.015f),
        size = Size(mirrorW - w * 0.04f, mirrorH - h * 0.03f),
        cornerRadius = androidx.compose.ui.geometry
            .CornerRadius(mirrorW / 2f, mirrorW / 2f)
    )
    for (i in 0 until 5) {
        val twinkle = 0.6f + 0.4f *
            sin(timeSec * 2.4f + i * 1.3f)
        drawCircle(
            color = Color(0xFFFFD93D).copy(alpha = twinkle),
            radius = minOf(w, h) * 0.011f + 2f,
            center = Offset(
                mx + mirrorW * (0.08f + i * 0.21f),
                my + h * 0.02f
            )
        )
    }
    // Kleiderschrank rechts, Tür einen Spalt offen.
    val wardX = w * 0.60f
    drawRoundRect(
        color = Color(0xFFC99B6A),
        topLeft = Offset(wardX, h * 0.16f),
        size = Size(w * 0.34f, h * 0.64f),
        cornerRadius = androidx.compose.ui.geometry
            .CornerRadius(12f, 12f)
    )
    drawRect(
        color = Color(0xFF8A5A38),
        topLeft = Offset(wardX + w * 0.165f, h * 0.16f),
        size = Size(4f, h * 0.64f)
    )
    for (side in 0..1) {
        drawCircle(
            color = Color(0xFF8A5A38),
            radius = 6f,
            center = Offset(
                wardX + w * (0.145f + side * 0.05f),
                h * 0.48f
            )
        )
    }
    // Kleiderstange mit bunten Sachen daneben.
    drawLine(
        color = Color(0xFF8A5A38),
        start = Offset(w * 0.44f, h * 0.30f),
        end = Offset(w * 0.58f, h * 0.30f),
        strokeWidth = 5f
    )
    val clothes = listOf(
        Color(0xFFE58BB1), Color(0xFF6BA8C9),
        Color(0xFFF2C14E)
    )
    clothes.forEachIndexed { i, color ->
        val cx = w * (0.455f + i * 0.045f)
        drawRoundRect(
            color = color.copy(alpha = 0.9f),
            topLeft = Offset(cx, h * 0.315f),
            size = Size(w * 0.038f, h * 0.16f),
            cornerRadius = androidx.compose.ui.geometry
                .CornerRadius(8f, 8f)
        )
    }
    drawPicture(w * 0.45f, h * 0.13f, w * 0.13f, h * 0.10f,
        Color(0xFFFFF3C4))
    drawRug(Color(0xFF8FC1A9))
}

/** Album: Sammel-/Bücherregal-Ecke im selben Zimmer. */
private fun DrawScope.drawShelfCorner(timeSec: Float) {
    val w = size.width
    val h = size.height
    // Großes Holzregal rechts mit Büchern + Album-Karten.
    val shelfX = w * 0.52f
    val shelfW = w * 0.42f
    drawRoundRect(
        color = Color(0xFFC99B6A),
        topLeft = Offset(shelfX, h * 0.14f),
        size = Size(shelfW, h * 0.66f),
        cornerRadius = androidx.compose.ui.geometry
            .CornerRadius(12f, 12f)
    )
    val bookColors = listOf(
        Color(0xFFE07840), Color(0xFF7FB069),
        Color(0xFF6BA8C9), Color(0xFFE58BB1),
        Color(0xFFF2C14E), Color(0xFF9B7EBD)
    )
    for (row in 0 until 3) {
        val shelfY = h * (0.20f + row * 0.20f)
        for (i in 0 until 6) {
            val bw = shelfW * 0.085f
            val bh = h * (0.11f + (i % 3) * 0.012f)
            drawRoundRect(
                color = bookColors[(i + row * 2) % 6],
                topLeft = Offset(
                    shelfX + shelfW * 0.06f + i * shelfW * 0.105f,
                    shelfY + h * 0.13f - bh
                ),
                size = Size(bw, bh),
                cornerRadius = androidx.compose.ui.geometry
                    .CornerRadius(4f, 4f)
            )
        }
        // Album-Karte am Regalbrett-Ende.
        drawRoundRect(
            color = Color.White,
            topLeft = Offset(
                shelfX + shelfW * 0.74f, shelfY
            ),
            size = Size(shelfW * 0.20f, h * 0.13f),
            cornerRadius = androidx.compose.ui.geometry
                .CornerRadius(6f, 6f)
        )
        drawCircle(
            color = Color(0xFFF2C14E),
            radius = shelfW * 0.045f,
            center = Offset(
                shelfX + shelfW * 0.84f, shelfY + h * 0.05f
            )
        )
        drawRect(
            color = Color(0xFF8A5A38),
            topLeft = Offset(shelfX, shelfY + h * 0.13f),
            size = Size(shelfW, h * 0.018f)
        )
    }
    // Lese-Ecke links: Sitzkissen + Bilder + Lampe.
    drawPicture(w * 0.07f, h * 0.15f, w * 0.20f, h * 0.15f,
        Color(0xFFE8F7FF))
    drawPicture(w * 0.30f, h * 0.20f, w * 0.14f, h * 0.11f,
        Color(0xFFFFF3C4))
    drawOval(
        color = Color(0xFF6BA8C9).copy(alpha = 0.85f),
        topLeft = Offset(w * 0.08f, h * 0.68f),
        size = Size(w * 0.30f, h * 0.13f)
    )
    drawOval(
        color = Color.White.copy(alpha = 0.35f),
        topLeft = Offset(w * 0.13f, h * 0.70f),
        size = Size(w * 0.20f, h * 0.07f)
    )
    val glow = 0.18f + 0.04f * sin(timeSec * 2f)
    drawCircle(
        color = Color(0xFFFFE3B3).copy(alpha = glow),
        radius = w * 0.13f,
        center = Offset(w * 0.42f, h * 0.55f)
    )
    drawRug(Color(0xFF6BA8C9))
}

/** Optionen: Schaltzentrale als Spielecke im selben Zimmer. */
private fun DrawScope.drawPlayControlCorner(timeSec: Float) {
    val w = size.width
    val h = size.height
    // Holz-Spielpult rechts: Hebel, Knöpfe, Lichter.
    val deskX = w * 0.50f
    val deskY = h * 0.42f
    drawRoundRect(
        color = Color(0xFFC99B6A),
        topLeft = Offset(deskX, deskY),
        size = Size(w * 0.44f, h * 0.38f),
        cornerRadius = androidx.compose.ui.geometry
            .CornerRadius(16f, 16f)
    )
    drawRoundRect(
        color = Color(0xFF8FC1A9),
        topLeft = Offset(deskX + w * 0.03f, deskY + h * 0.03f),
        size = Size(w * 0.38f, h * 0.20f),
        cornerRadius = androidx.compose.ui.geometry
            .CornerRadius(12f, 12f)
    )
    val lights = listOf(
        Color(0xFFE63946), Color(0xFFF2C14E),
        Color(0xFF7FB069), Color(0xFF6BA8C9)
    )
    lights.forEachIndexed { i, color ->
        val blink = 0.55f + 0.45f *
            sin(timeSec * 3f + i * 1.6f)
        drawCircle(
            color = color.copy(alpha = blink),
            radius = w * 0.022f,
            center = Offset(
                deskX + w * (0.09f + i * 0.085f),
                deskY + h * 0.09f
            )
        )
    }
    // Zwei Hebel mit bunten Knäufen.
    for (i in 0..1) {
        val leverX = deskX + w * (0.13f + i * 0.20f)
        val tilt = sin(timeSec * 1.8f + i * 2f) * w * 0.02f
        drawLine(
            color = Color(0xFF6B5B4A),
            start = Offset(leverX, deskY + h * 0.20f),
            end = Offset(leverX + tilt, deskY + h * 0.10f),
            strokeWidth = 7f,
            cap = androidx.compose.ui.graphics.StrokeCap.Round
        )
        drawCircle(
            color = if (i == 0) Color(0xFFE63946)
            else Color(0xFF6BA8C9),
            radius = w * 0.028f,
            center = Offset(leverX + tilt, deskY + h * 0.095f)
        )
    }
    // Zahnräder als Wand-Deko über dem Pult.
    gear(Offset(w * 0.62f, h * 0.24f), w * 0.055f,
        Color(0xFFF2C14E), timeSec * 0.6f)
    gear(Offset(w * 0.76f, h * 0.20f), w * 0.04f,
        Color(0xFFE07840), -timeSec * 0.8f)
    gear(Offset(w * 0.87f, h * 0.27f), w * 0.048f,
        Color(0xFF7FB069), timeSec * 0.5f)
    // Spielecke links: Spielzeugkiste + Bilder.
    drawPicture(w * 0.07f, h * 0.15f, w * 0.18f, h * 0.14f,
        Color(0xFFE8F7FF))
    drawRoundRect(
        color = Color(0xFFE58BB1),
        topLeft = Offset(w * 0.06f, h * 0.66f),
        size = Size(w * 0.34f, h * 0.14f),
        cornerRadius = androidx.compose.ui.geometry
            .CornerRadius(12f, 12f)
    )
    drawRect(
        color = Color(0xFFC96F96),
        topLeft = Offset(w * 0.06f, h * 0.66f),
        size = Size(w * 0.34f, h * 0.03f)
    )
    drawCircle(
        color = Color(0xFFF2C14E),
        radius = w * 0.035f,
        center = Offset(w * 0.16f, h * 0.645f)
    )
    drawCircle(
        color = Color(0xFF6BA8C9),
        radius = w * 0.028f,
        center = Offset(w * 0.28f, h * 0.65f)
    )
    drawRug(Color(0xFFF2C14E))
}

/** Zahnrad-Deko (Schaltzentrale als Spielecke). */
private fun DrawScope.gear(
    center: Offset,
    radius: Float,
    color: Color,
    rotation: Float
) {
    for (i in 0 until 8) {
        val angle = rotation + i * PI.toFloat() / 4f
        drawCircle(
            color = color,
            radius = radius * 0.28f,
            center = Offset(
                center.x + kotlin.math.cos(angle) * radius,
                center.y + sin(angle) * radius
            )
        )
    }
    drawCircle(color = color, radius = radius, center = center)
    drawCircle(
        color = Color(0xFFFDF0DC),
        radius = radius * 0.38f,
        center = center
    )
}
