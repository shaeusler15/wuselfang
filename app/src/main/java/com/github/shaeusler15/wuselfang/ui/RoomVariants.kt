package com.github.shaeusler15.wuselfang.ui

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import com.github.shaeusler15.wuselfang.core.BackgroundTheme
import com.github.shaeusler15.wuselfang.core.RoomKind
import com.github.shaeusler15.wuselfang.core.SeasonalAtmosphere
import kotlin.math.PI
import kotlin.math.sin

/**
 * Room variants (v0.24.0, Simon): the landscape
 * backgrounds are gone, every background is a cozy
 * room for a target group - children's room (the
 * approved panorama, drawn in AppBackground), teen
 * rooms for boys and girls, living room for adults,
 * grandparents, gamer room, nature room, baby room
 * and a cool neutral room. Each canvas room has the
 * same real window with the seasonal atmosphere, soft
 * shadows and warm light, so switching rooms still
 * feels like one home. Walls stay light enough for
 * dark ink on the translucent cards.
 */

private data class RoomPalette(
    val wallTop: Color,
    val wallBottom: Color,
    val floorTop: Color,
    val floorBottom: Color,
    val curtain: Color,
    val rug: Color,
    val accent: Color,
    val accentSoft: Color
)

private fun paletteFor(theme: BackgroundTheme): RoomPalette =
    when (theme) {
        BackgroundTheme.CHILDREN -> RoomPalette(
            Color(0xFFFDF0DC), Color(0xFFF7DFC2),
            Color(0xFFD9A066), Color(0xFFB97F4C),
            Color(0xFFE58BB1), Color(0xFFE58BB1),
            Color(0xFFE07840), Color(0xFFF2C14E)
        )
        BackgroundTheme.TEEN_BOY -> RoomPalette(
            Color(0xFFE3ECF5), Color(0xFFC9D9EA),
            Color(0xFFB98A5E), Color(0xFF96703F),
            Color(0xFF3E5E7E), Color(0xFF4E7CA1),
            Color(0xFFE63946), Color(0xFF6BA8C9)
        )
        BackgroundTheme.TEEN_GIRL -> RoomPalette(
            Color(0xFFFDEDF3), Color(0xFFF9DCE8),
            Color(0xFFDDB08A), Color(0xFFC08F5E),
            Color(0xFFF2A7C3), Color(0xFFF2A7C3),
            Color(0xFFC96F96), Color(0xFFB8A9E8)
        )
        BackgroundTheme.ADULTS -> RoomPalette(
            Color(0xFFF5EFE4), Color(0xFFEADFCB),
            Color(0xFFC49A6C), Color(0xFFA37C50),
            Color(0xFF8FA998), Color(0xFFB5C4B1),
            Color(0xFF7A6A53), Color(0xFFD9C7A7)
        )
        BackgroundTheme.GRANDPARENTS -> RoomPalette(
            Color(0xFFFBF3E2), Color(0xFFF3E3C3),
            Color(0xFFC99B6A), Color(0xFFA87B4C),
            Color(0xFFC96F6F), Color(0xFFD9A7A0),
            Color(0xFF9C6644), Color(0xFFE8CBA8)
        )
        BackgroundTheme.GAMER -> RoomPalette(
            Color(0xFFE6E8F5), Color(0xFFCDD2EC),
            Color(0xFF8E7CC3), Color(0xFF6E5AA8),
            Color(0xFF4A4E8C), Color(0xFF6C63B8),
            Color(0xFF00B4A2), Color(0xFFFF6B9D)
        )
        BackgroundTheme.NATURE -> RoomPalette(
            Color(0xFFF1F7E8), Color(0xFFDFEED2),
            Color(0xFFC49A6C), Color(0xFFA37C50),
            Color(0xFF7FB069), Color(0xFFA8C686),
            Color(0xFF3E7C4F), Color(0xFFF2C14E)
        )
        BackgroundTheme.BABY -> RoomPalette(
            Color(0xFFFFF6EC), Color(0xFFFDEBD2),
            Color(0xFFE3BC8F), Color(0xFFC99B6A),
            Color(0xFFBFE6F7), Color(0xFFFFD9C4),
            Color(0xFFF2A65A), Color(0xFFA8D8EA)
        )
        BackgroundTheme.COOL -> RoomPalette(
            Color(0xFFF2F2F0), Color(0xFFE2E4E1),
            Color(0xFFB8B0A4), Color(0xFF968C7E),
            Color(0xFF5A6B73), Color(0xFF9FB3BA),
            Color(0xFF2F3E46), Color(0xFF84A98C)
        )
        // Canvas fallback only; the painted winter
        // morning picture is the real background.
        BackgroundTheme.WINTER_MORNING -> RoomPalette(
            Color(0xFFFFF6E8), Color(0xFFF7E3C8),
            Color(0xFFD9B48A), Color(0xFFBE9668),
            Color(0xFFF3E7D3), Color(0xFFF1E4CE),
            Color(0xFFB08968), Color(0xFFE8CFA8)
        )
        // Canvas fallbacks only; painted pictures are
        // the real Easter/Christmas event rooms.
        BackgroundTheme.EASTER -> RoomPalette(
            Color(0xFFFFF7E8), Color(0xFFFDEBD2),
            Color(0xFFD9B48A), Color(0xFFBE9668),
            Color(0xFFF7C8D8), Color(0xFFF7C8D8),
            Color(0xFF7FB069), Color(0xFFF2C14E)
        )
        BackgroundTheme.CHRISTMAS -> RoomPalette(
            Color(0xFFFFF3E0), Color(0xFFF7DFC2),
            Color(0xFFC99B6A), Color(0xFFA87B4C),
            Color(0xFFC96F6F), Color(0xFFC96F6F),
            Color(0xFF2E7D4F), Color(0xFFF2C14E)
        )
    }

/** Window glass area of a canvas room, in screen space. */
internal fun roomWindowRect(size: Size): Rect = Rect(
    size.width * 0.065f,
    size.height * 0.135f,
    size.width * 0.375f,
    size.height * 0.445f
)

/**
 * Draw one canvas room variant. The children's room is
 * only a fallback here (panorama is the real thing).
 */
internal fun DrawScope.drawRoomVariant(
    theme: BackgroundTheme,
    room: RoomKind,
    timeSec: Float,
    veilAlpha: Float,
    atmosphere: SeasonalAtmosphere
) {
    val w = size.width
    val h = size.height
    if (w <= 0f || h <= 0f) return
    val palette = paletteFor(theme)
    // Wall with a soft vertical gradient and pattern.
    drawRect(
        brush = Brush.verticalGradient(
            listOf(palette.wallTop, palette.wallBottom),
            startY = 0f, endY = h * 0.82f
        ),
        size = Size(w, h * 0.82f)
    )
    drawWallPattern(theme, palette)
    // Window light washing in from the left.
    drawRect(
        brush = Brush.linearGradient(
            listOf(
                Color(0xFFFFF3C4).copy(alpha = 0.30f),
                Color.Transparent
            ),
            start = Offset(0f, 0f),
            end = Offset(w * 0.9f, h * 0.8f)
        ),
        size = size
    )
    // Floor with planks and skirting board.
    drawVariantFloor(palette)
    // The window with seasonal atmosphere and glass.
    val window = roomWindowRect(size)
    drawSeasonalAtmosphere(atmosphere, timeSec, window)
    drawCurtains(window, palette)
    // Furniture and decor of this target group.
    when (theme) {
        BackgroundTheme.CHILDREN ->
            drawChildrenDecor(palette, timeSec)
        BackgroundTheme.TEEN_BOY ->
            drawTeenBoyDecor(palette, timeSec)
        BackgroundTheme.TEEN_GIRL ->
            drawTeenGirlDecor(palette, timeSec)
        BackgroundTheme.ADULTS ->
            drawAdultsDecor(palette, timeSec)
        BackgroundTheme.GRANDPARENTS ->
            drawGrandparentsDecor(palette, timeSec)
        BackgroundTheme.GAMER ->
            drawGamerDecor(palette, timeSec)
        BackgroundTheme.NATURE ->
            drawNatureDecor(palette, timeSec)
        BackgroundTheme.BABY ->
            drawBabyDecor(palette, timeSec)
        BackgroundTheme.COOL ->
            drawCoolDecor(palette, timeSec)
        BackgroundTheme.WINTER_MORNING,
        BackgroundTheme.EASTER,
        BackgroundTheme.CHRISTMAS ->
            drawChildrenDecor(palette, timeSec)
    }
    // Small tab accent: mirror, shelf or desk corner
    // hints which area of the room you are in.
    drawTabAccent(room, palette, timeSec)
    if (veilAlpha > 0f) {
        drawRect(
            color = Color(0xFFFFF9EC).copy(alpha = veilAlpha),
            size = size
        )
    }
}

private fun DrawScope.drawWallPattern(
    theme: BackgroundTheme,
    palette: RoomPalette
) {
    val w = size.width
    val h = size.height
    val color = palette.accentSoft.copy(alpha = 0.20f)
    for (i in 0 until 30) {
        val x = frac(sin(i * 149.3f) * 27183.1f) * w
        val y = frac(sin(i * 83.9f) * 15431.7f) * h * 0.66f
        when (theme) {
            BackgroundTheme.GAMER,
            BackgroundTheme.COOL -> drawRect(
                color = color,
                topLeft = Offset(x, y),
                size = Size(w * 0.012f + 2f, w * 0.012f + 2f)
            )
            BackgroundTheme.NATURE,
            BackgroundTheme.GRANDPARENTS -> drawOval(
                color = color,
                topLeft = Offset(x, y),
                size = Size(w * 0.02f + 3f, w * 0.012f + 2f)
            )
            else -> drawCircle(
                color = color,
                radius = w * 0.007f + 1.5f,
                center = Offset(x, y)
            )
        }
    }
}

private fun DrawScope.drawVariantFloor(palette: RoomPalette) {
    val w = size.width
    val h = size.height
    val floorTop = h * 0.80f
    drawRect(
        brush = Brush.verticalGradient(
            listOf(palette.floorTop, palette.floorBottom),
            startY = floorTop, endY = h
        ),
        topLeft = Offset(0f, floorTop),
        size = Size(w, h - floorTop)
    )
    drawRect(
        color = palette.floorBottom,
        topLeft = Offset(0f, floorTop - h * 0.012f),
        size = Size(w, h * 0.012f)
    )
    for (i in 1..5) {
        val x = w * i / 6f
        drawLine(
            color = palette.floorBottom.copy(alpha = 0.4f),
            start = Offset(x, floorTop),
            end = Offset(x - w * 0.04f, h),
            strokeWidth = 2f
        )
    }
    // Soft rug with a lighter inner oval.
    drawOval(
        color = palette.rug.copy(alpha = 0.70f),
        topLeft = Offset(w * 0.16f, h * 0.835f),
        size = Size(w * 0.68f, h * 0.125f)
    )
    drawOval(
        color = Color.White.copy(alpha = 0.30f),
        topLeft = Offset(w * 0.26f, h * 0.855f),
        size = Size(w * 0.48f, h * 0.085f)
    )
}

/** Curtains with folds and a rod, framing the window. */
private fun DrawScope.drawCurtains(
    window: Rect,
    palette: RoomPalette
) {
    val w = size.width
    val h = size.height
    val rodY = window.top - h * 0.028f
    drawLine(
        color = Color(0xFF8A5A38),
        start = Offset(window.left - w * 0.045f, rodY),
        end = Offset(window.right + w * 0.045f, rodY),
        strokeWidth = (w * 0.008f).coerceAtLeast(2.5f),
        cap = androidx.compose.ui.graphics.StrokeCap.Round
    )
    for (side in 0..1) {
        val x = if (side == 0) {
            window.left - w * 0.055f
        } else {
            window.right - w * 0.015f
        }
        val curtainW = w * 0.07f
        val curtainH = window.height * 1.12f
        // Gathered curtain: wavy outer edge, fold shading.
        val path = Path().apply {
            moveTo(x, rodY)
            lineTo(x + curtainW, rodY)
            quadraticBezierTo(
                x + curtainW * 0.72f, rodY + curtainH * 0.55f,
                x + curtainW * 0.92f, rodY + curtainH
            )
            lineTo(x + curtainW * 0.08f, rodY + curtainH)
            quadraticBezierTo(
                x + curtainW * 0.28f, rodY + curtainH * 0.55f,
                x, rodY
            )
            close()
        }
        drawPath(
            path = path,
            brush = Brush.horizontalGradient(
                listOf(
                    palette.curtain.copy(alpha = 0.85f),
                    palette.curtain,
                    palette.curtain.copy(alpha = 0.75f)
                ),
                startX = x, endX = x + curtainW
            )
        )
        for (fold in 1..2) {
            drawLine(
                color = Color.Black.copy(alpha = 0.10f),
                start = Offset(
                    x + curtainW * fold / 3f, rodY + 4f
                ),
                end = Offset(
                    x + curtainW * fold / 3f,
                    rodY + curtainH * 0.96f
                ),
                strokeWidth = 2f
            )
        }
        // Tie-back band.
        drawRect(
            color = palette.accentSoft,
            topLeft = Offset(
                x + curtainW * 0.08f, rodY + curtainH * 0.62f
            ),
            size = Size(curtainW * 0.84f, h * 0.014f)
        )
    }
}

/** Soft contact shadow under furniture. */
private fun DrawScope.softShadow(
    centerX: Float,
    baseY: Float,
    width: Float
) {
    drawOval(
        color = Color(0xFF5B4632).copy(alpha = 0.16f),
        topLeft = Offset(
            centerX - width / 2f, baseY - size.height * 0.012f
        ),
        size = Size(width, size.height * 0.028f)
    )
}

private fun DrawScope.poster(
    x: Float, y: Float, pw: Float, ph: Float,
    frame: Color, inner: Color, accent: Color
) {
    drawRoundRect(
        color = frame,
        topLeft = Offset(x, y), size = Size(pw, ph),
        cornerRadius = CornerRadius(6f, 6f)
    )
    drawRect(
        color = inner,
        topLeft = Offset(x + pw * 0.08f, y + ph * 0.08f),
        size = Size(pw * 0.84f, ph * 0.84f)
    )
    drawCircle(
        color = accent, radius = pw * 0.16f,
        center = Offset(x + pw * 0.34f, y + ph * 0.36f)
    )
    val hill = Path().apply {
        moveTo(x + pw * 0.08f, y + ph * 0.92f)
        quadraticBezierTo(
            x + pw * 0.48f, y + ph * 0.42f,
            x + pw * 0.92f, y + ph * 0.92f
        )
        close()
    }
    drawPath(hill, color = accent.copy(alpha = 0.55f))
}

private fun DrawScope.floorLamp(
    x: Float, baseY: Float, height: Float,
    shadeColor: Color, timeSec: Float
) {
    val glow = 0.16f + 0.04f * sin(timeSec * 2f)
    drawCircle(
        brush = Brush.radialGradient(
            listOf(
                Color(0xFFFFE3B3).copy(alpha = glow + 0.10f),
                Color.Transparent
            ),
            center = Offset(x, baseY - height * 0.88f),
            radius = size.width * 0.17f
        ),
        radius = size.width * 0.17f,
        center = Offset(x, baseY - height * 0.88f)
    )
    drawLine(
        color = Color(0xFF8A5A38),
        start = Offset(x, baseY),
        end = Offset(x, baseY - height * 0.82f),
        strokeWidth = 6f,
        cap = androidx.compose.ui.graphics.StrokeCap.Round
    )
    val shade = Path().apply {
        moveTo(x - size.width * 0.055f, baseY - height * 0.80f)
        lineTo(x + size.width * 0.055f, baseY - height * 0.80f)
        lineTo(x + size.width * 0.035f, baseY - height)
        lineTo(x - size.width * 0.035f, baseY - height)
        close()
    }
    drawPath(shade, color = shadeColor)
}

private fun DrawScope.plant(
    x: Float, baseY: Float, scale: Float, pot: Color
) {
    // Leaves first, pot on top of the stems.
    for (i in 0 until 7) {
        val angle = -PI.toFloat() / 2f +
            (i - 3) * 0.38f
        val leafLen = scale * (0.75f + (i % 3) * 0.18f)
        val tip = Offset(
            x + kotlin.math.cos(angle) * leafLen,
            baseY - scale * 0.42f + sin(angle) * leafLen
        )
        drawLine(
            color = Color(0xFF3E7C4F),
            start = Offset(x, baseY - scale * 0.42f),
            end = tip, strokeWidth = scale * 0.05f,
            cap = androidx.compose.ui.graphics.StrokeCap.Round
        )
        drawOval(
            color = Color(0xFF57A773).copy(alpha = 0.92f),
            topLeft = tip - Offset(scale * 0.16f, scale * 0.10f),
            size = Size(scale * 0.32f, scale * 0.20f)
        )
    }
    val potPath = Path().apply {
        moveTo(x - scale * 0.30f, baseY - scale * 0.48f)
        lineTo(x + scale * 0.30f, baseY - scale * 0.48f)
        lineTo(x + scale * 0.22f, baseY)
        lineTo(x - scale * 0.22f, baseY)
        close()
    }
    drawPath(potPath, color = pot)
    drawRect(
        color = pot.copy(alpha = 0.8f),
        topLeft = Offset(x - scale * 0.33f, baseY - scale * 0.56f),
        size = Size(scale * 0.66f, scale * 0.10f)
    )
}

private fun DrawScope.sofa(
    x: Float, baseY: Float, width: Float,
    color: Color, cushion: Color
) {
    val h = size.height
    softShadow(x + width / 2f, baseY, width * 1.05f)
    // Back, seat, arms, cushions with soft shading.
    drawRoundRect(
        color = color,
        topLeft = Offset(x, baseY - h * 0.20f),
        size = Size(width, h * 0.15f),
        cornerRadius = CornerRadius(18f, 18f)
    )
    drawRoundRect(
        color = color.copy(alpha = 0.92f),
        topLeft = Offset(x - width * 0.03f, baseY - h * 0.13f),
        size = Size(width * 0.13f, h * 0.13f),
        cornerRadius = CornerRadius(14f, 14f)
    )
    drawRoundRect(
        color = color.copy(alpha = 0.92f),
        topLeft = Offset(
            x + width * 0.90f, baseY - h * 0.13f
        ),
        size = Size(width * 0.13f, h * 0.13f),
        cornerRadius = CornerRadius(14f, 14f)
    )
    drawRoundRect(
        color = color.copy(alpha = 0.85f),
        topLeft = Offset(x + width * 0.08f, baseY - h * 0.085f),
        size = Size(width * 0.84f, h * 0.075f),
        cornerRadius = CornerRadius(14f, 14f)
    )
    for (i in 0 until 2) {
        drawRoundRect(
            color = cushion,
            topLeft = Offset(
                x + width * (0.16f + i * 0.42f),
                baseY - h * 0.175f
            ),
            size = Size(width * 0.24f, h * 0.085f),
            cornerRadius = CornerRadius(12f, 12f)
        )
    }
}

private fun DrawScope.bookshelf(
    x: Float, topY: Float, width: Float, height: Float,
    wood: Color
) {
    drawRoundRect(
        color = wood,
        topLeft = Offset(x, topY), size = Size(width, height),
        cornerRadius = CornerRadius(10f, 10f)
    )
    val colors = listOf(
        Color(0xFFE07840), Color(0xFF7FB069),
        Color(0xFF6BA8C9), Color(0xFFE58BB1),
        Color(0xFFF2C14E), Color(0xFF9B7EBD)
    )
    for (row in 0 until 3) {
        val shelfY = topY + height * (0.10f + row * 0.30f)
        for (i in 0 until 5) {
            val bw = width * 0.11f
            val bh = height * (0.16f + (i % 3) * 0.02f)
            drawRoundRect(
                color = colors[(i + row * 2) % colors.size],
                topLeft = Offset(
                    x + width * 0.08f + i * width * 0.14f,
                    shelfY + height * 0.20f - bh
                ),
                size = Size(bw, bh),
                cornerRadius = CornerRadius(3f, 3f)
            )
        }
        drawRect(
            color = Color(0xFF8A5A38),
            topLeft = Offset(x, shelfY + height * 0.20f),
            size = Size(width, height * 0.025f)
        )
    }
}

private fun DrawScope.deskWithScreen(
    x: Float, baseY: Float, width: Float,
    wood: Color, screen: Color, timeSec: Float
) {
    val h = size.height
    softShadow(x + width / 2f, baseY, width)
    // Monitor with a soft glow and simple game shapes.
    val screenW = width * 0.52f
    val screenH = h * 0.15f
    val screenX = x + width * 0.24f
    val screenY = baseY - h * 0.34f
    drawCircle(
        brush = Brush.radialGradient(
            listOf(
                screen.copy(alpha = 0.22f), Color.Transparent
            ),
            center = Offset(
                screenX + screenW / 2f, screenY + screenH / 2f
            ),
            radius = screenW * 0.9f
        ),
        radius = screenW * 0.9f,
        center = Offset(
            screenX + screenW / 2f, screenY + screenH / 2f
        )
    )
    drawRoundRect(
        color = Color(0xFF2F3E46),
        topLeft = Offset(screenX, screenY),
        size = Size(screenW, screenH),
        cornerRadius = CornerRadius(8f, 8f)
    )
    drawRect(
        brush = Brush.verticalGradient(
            listOf(screen, screen.copy(alpha = 0.65f)),
            startY = screenY, endY = screenY + screenH
        ),
        topLeft = Offset(
            screenX + screenW * 0.04f, screenY + screenH * 0.06f
        ),
        size = Size(screenW * 0.92f, screenH * 0.88f)
    )
    // Little jumping character on the screen.
    val jump = (0.5f + 0.5f * sin(timeSec * 2.4f)) *
        screenH * 0.16f
    drawCircle(
        color = Color.White,
        radius = screenW * 0.07f,
        center = Offset(
            screenX + screenW * 0.38f,
            screenY + screenH * 0.72f - jump
        )
    )
    drawRect(
        color = Color.White.copy(alpha = 0.75f),
        topLeft = Offset(
            screenX + screenW * 0.08f, screenY + screenH * 0.82f
        ),
        size = Size(screenW * 0.84f, screenH * 0.05f)
    )
    drawRect(
        color = Color(0xFF2F3E46),
        topLeft = Offset(
            screenX + screenW * 0.44f, screenY + screenH
        ),
        size = Size(screenW * 0.12f, h * 0.035f)
    )
    // Desk top and legs.
    drawRoundRect(
        color = wood,
        topLeft = Offset(x, baseY - h * 0.16f),
        size = Size(width, h * 0.028f),
        cornerRadius = CornerRadius(6f, 6f)
    )
    for (side in 0..1) {
        drawRect(
            color = wood.copy(alpha = 0.85f),
            topLeft = Offset(
                x + width * (0.04f + side * 0.88f),
                baseY - h * 0.135f
            ),
            size = Size(width * 0.05f, h * 0.135f)
        )
    }
    // Keyboard.
    drawRoundRect(
        color = Color(0xFFF2F2F0),
        topLeft = Offset(
            x + width * 0.30f, baseY - h * 0.185f
        ),
        size = Size(width * 0.40f, h * 0.022f),
        cornerRadius = CornerRadius(5f, 5f)
    )
}

private fun DrawScope.drawChildrenDecor(
    palette: RoomPalette, timeSec: Float
) {
    val w = size.width
    val h = size.height
    poster(
        w * 0.66f, h * 0.14f, w * 0.20f, h * 0.15f,
        Color(0xFFB08968), Color(0xFFE8F7FF),
        Color(0xFF7FB069)
    )
    // Bed with blanket and pillow.
    softShadow(w * 0.30f, h * 0.80f, w * 0.58f)
    drawRoundRect(
        color = Color(0xFFB08968),
        topLeft = Offset(w * 0.03f, h * 0.56f),
        size = Size(w * 0.07f, h * 0.24f),
        cornerRadius = CornerRadius(10f, 10f)
    )
    drawRoundRect(
        color = Color.White,
        topLeft = Offset(w * 0.06f, h * 0.66f),
        size = Size(w * 0.52f, h * 0.075f),
        cornerRadius = CornerRadius(12f, 12f)
    )
    drawRoundRect(
        color = Color(0xFF8FC1A9),
        topLeft = Offset(w * 0.24f, h * 0.672f),
        size = Size(w * 0.34f, h * 0.085f),
        cornerRadius = CornerRadius(12f, 12f)
    )
    drawRoundRect(
        color = Color(0xFFFFF6E8),
        topLeft = Offset(w * 0.085f, h * 0.625f),
        size = Size(w * 0.16f, h * 0.055f),
        cornerRadius = CornerRadius(14f, 14f)
    )
    floorLamp(w * 0.88f, h * 0.80f, h * 0.28f,
        Color(0xFFF2C14E), timeSec)
    // Toy blocks and a ball.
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
            cornerRadius = CornerRadius(5f, 5f)
        )
    }
    drawCircle(
        color = Color(0xFFE63946), radius = w * 0.032f,
        center = Offset(w * 0.60f, h * 0.915f)
    )
}

private fun DrawScope.drawTeenBoyDecor(
    palette: RoomPalette, timeSec: Float
) {
    val w = size.width
    val h = size.height
    poster(
        w * 0.58f, h * 0.13f, w * 0.17f, h * 0.22f,
        Color(0xFF2F3E46), Color(0xFF3E5E7E),
        Color(0xFFF2C14E)
    )
    poster(
        w * 0.79f, h * 0.16f, w * 0.14f, h * 0.17f,
        Color(0xFF2F3E46), Color(0xFFE63946),
        Color.White
    )
    deskWithScreen(
        w * 0.52f, h * 0.80f, w * 0.44f,
        Color(0xFF8A5A38), Color(0xFF6BA8C9), timeSec
    )
    // Guitar leaning by the desk.
    val gx = w * 0.46f
    val gy = h * 0.80f
    drawLine(
        color = Color(0xFF8A5A38),
        start = Offset(gx, gy - h * 0.10f),
        end = Offset(gx + w * 0.05f, gy - h * 0.30f),
        strokeWidth = w * 0.018f,
        cap = androidx.compose.ui.graphics.StrokeCap.Round
    )
    drawCircle(
        color = Color(0xFFC96F3B), radius = w * 0.055f,
        center = Offset(gx, gy - h * 0.055f)
    )
    drawCircle(
        color = Color(0xFF5B3A22), radius = w * 0.022f,
        center = Offset(gx, gy - h * 0.055f)
    )
    // Skateboard on the rug.
    drawRoundRect(
        color = palette.accent,
        topLeft = Offset(w * 0.14f, h * 0.905f),
        size = Size(w * 0.26f, h * 0.018f),
        cornerRadius = CornerRadius(10f, 10f)
    )
    for (wheel in 0..1) {
        drawCircle(
            color = Color(0xFF2F3E46), radius = w * 0.014f,
            center = Offset(
                w * (0.19f + wheel * 0.16f), h * 0.932f
            )
        )
    }
    // Beanbag.
    drawOval(
        color = palette.accentSoft.copy(alpha = 0.9f),
        topLeft = Offset(w * 0.06f, h * 0.70f),
        size = Size(w * 0.30f, h * 0.11f)
    )
}

private fun DrawScope.drawTeenGirlDecor(
    palette: RoomPalette, timeSec: Float
) {
    val w = size.width
    val h = size.height
    // Fairy lights swag on the wall.
    var previous: Offset? = null
    for (i in 0 until 9) {
        val x = w * (0.48f + i * 0.06f)
        val y = h * 0.14f +
            sin(i / 8f * PI.toFloat()) * h * 0.035f
        val point = Offset(x, y)
        previous?.let {
            drawLine(
                color = Color(0xFFB08968).copy(alpha = 0.6f),
                start = it, end = point, strokeWidth = 1.6f
            )
        }
        previous = point
        val twinkle = 0.6f + 0.4f *
            (0.5f + 0.5f * sin(timeSec * 2.2f + i * 1.4f))
        drawCircle(
            color = Color(0xFFFFE3B3).copy(alpha = 0.35f * twinkle),
            radius = w * 0.022f, center = point
        )
        drawCircle(
            color = Color(0xFFFFD93D).copy(alpha = twinkle),
            radius = w * 0.009f + 1.5f, center = point
        )
    }
    // Vanity: arched mirror, table, stool, bottles.
    val mirrorX = w * 0.62f
    drawRoundRect(
        color = Color(0xFFC99B6A),
        topLeft = Offset(mirrorX, h * 0.24f),
        size = Size(w * 0.20f, h * 0.34f),
        cornerRadius = CornerRadius(w * 0.10f, w * 0.10f)
    )
    drawRoundRect(
        brush = Brush.verticalGradient(
            listOf(Color(0xFFFDEDF3), Color(0xFFCDEBF5)),
            startY = h * 0.24f, endY = h * 0.58f
        ),
        topLeft = Offset(mirrorX + w * 0.015f, h * 0.255f),
        size = Size(w * 0.17f, h * 0.31f),
        cornerRadius = CornerRadius(w * 0.085f, w * 0.085f)
    )
    softShadow(w * 0.72f, h * 0.80f, w * 0.40f)
    drawRoundRect(
        color = Color.White,
        topLeft = Offset(w * 0.54f, h * 0.60f),
        size = Size(w * 0.36f, h * 0.03f),
        cornerRadius = CornerRadius(6f, 6f)
    )
    for (side in 0..1) {
        drawRect(
            color = Color(0xFFE8CBA8),
            topLeft = Offset(
                w * (0.56f + side * 0.30f), h * 0.63f
            ),
            size = Size(w * 0.03f, h * 0.17f)
        )
    }
    val bottles = listOf(
        Color(0xFFE58BB1), Color(0xFFB8A9E8),
        Color(0xFFF2C14E)
    )
    bottles.forEachIndexed { i, color ->
        drawRoundRect(
            color = color,
            topLeft = Offset(
                w * (0.58f + i * 0.045f), h * 0.555f
            ),
            size = Size(w * 0.028f, h * 0.045f),
            cornerRadius = CornerRadius(4f, 4f)
        )
    }
    drawOval(
        color = palette.curtain,
        topLeft = Offset(w * 0.64f, h * 0.70f),
        size = Size(w * 0.16f, h * 0.05f)
    )
    // Bed with heart pillow.
    sofa(
        w * 0.05f, h * 0.80f, w * 0.40f,
        Color(0xFFF9DCE8), Color(0xFFE58BB1)
    )
    val heart = Path().apply {
        val cx = w * 0.25f
        val cy = h * 0.68f
        val s = w * 0.035f
        moveTo(cx, cy + s * 1.2f)
        cubicTo(
            cx - s * 2f, cy - s * 0.2f,
            cx - s * 0.9f, cy - s * 1.6f, cx, cy - s * 0.5f
        )
        cubicTo(
            cx + s * 0.9f, cy - s * 1.6f,
            cx + s * 2f, cy - s * 0.2f, cx, cy + s * 1.2f
        )
        close()
    }
    drawPath(heart, color = Color(0xFFE63946))
    plant(w * 0.94f, h * 0.80f, h * 0.16f,
        Color(0xFFE58BB1))
}

private fun DrawScope.drawAdultsDecor(
    palette: RoomPalette, timeSec: Float
) {
    val w = size.width
    val h = size.height
    poster(
        w * 0.56f, h * 0.15f, w * 0.20f, h * 0.16f,
        Color(0xFF7A6A53), Color(0xFFF5EFE4),
        Color(0xFF8FA998)
    )
    poster(
        w * 0.80f, h * 0.18f, w * 0.13f, h * 0.13f,
        Color(0xFF7A6A53), Color(0xFFEADFCB),
        Color(0xFFD9A7A0)
    )
    sofa(
        w * 0.46f, h * 0.80f, w * 0.50f,
        Color(0xFF8FA998), Color(0xFFD9C7A7)
    )
    // Coffee table with a steaming cup and a book.
    softShadow(w * 0.71f, h * 0.88f, w * 0.34f)
    drawRoundRect(
        color = Color(0xFFA37C50),
        topLeft = Offset(w * 0.55f, h * 0.845f),
        size = Size(w * 0.32f, h * 0.022f),
        cornerRadius = CornerRadius(6f, 6f)
    )
    drawRoundRect(
        color = Color(0xFF6BA8C9),
        topLeft = Offset(w * 0.60f, h * 0.822f),
        size = Size(w * 0.10f, h * 0.023f),
        cornerRadius = CornerRadius(3f, 3f)
    )
    drawRoundRect(
        color = Color.White,
        topLeft = Offset(w * 0.76f, h * 0.818f),
        size = Size(w * 0.045f, h * 0.027f),
        cornerRadius = CornerRadius(4f, 4f)
    )
    val steam = sin(timeSec * 1.8f) * w * 0.006f
    drawArc(
        color = Color.White.copy(alpha = 0.7f),
        startAngle = 200f, sweepAngle = 140f,
        useCenter = false,
        topLeft = Offset(w * 0.765f + steam, h * 0.782f),
        size = Size(w * 0.035f, h * 0.035f),
        style = Stroke(width = 2.5f)
    )
    floorLamp(w * 0.10f, h * 0.80f, h * 0.34f,
        Color(0xFFD9C7A7), timeSec)
    plant(w * 0.94f, h * 0.80f, h * 0.20f,
        Color(0xFFB08968))
}

private fun DrawScope.drawGrandparentsDecor(
    palette: RoomPalette, timeSec: Float
) {
    val w = size.width
    val h = size.height
    // Wall clock with moving hands.
    val clock = Offset(w * 0.68f, h * 0.22f)
    drawCircle(
        color = Color(0xFF8A5A38), radius = w * 0.075f,
        center = clock
    )
    drawCircle(
        color = Color(0xFFFFF6E8), radius = w * 0.062f,
        center = clock
    )
    val minute = timeSec * 0.1f
    drawLine(
        color = Color(0xFF3B2F2F),
        start = clock,
        end = clock + Offset(
            sin(minute) * w * 0.045f,
            -kotlin.math.cos(minute) * w * 0.045f
        ),
        strokeWidth = 3f,
        cap = androidx.compose.ui.graphics.StrokeCap.Round
    )
    drawLine(
        color = Color(0xFF3B2F2F),
        start = clock,
        end = clock + Offset(w * 0.028f, w * 0.018f),
        strokeWidth = 4f,
        cap = androidx.compose.ui.graphics.StrokeCap.Round
    )
    poster(
        w * 0.83f, h * 0.15f, w * 0.13f, h * 0.16f,
        Color(0xFF9C6644), Color(0xFFFBF3E2),
        Color(0xFFC96F6F)
    )
    // Rocking armchair with a checked blanket.
    softShadow(w * 0.66f, h * 0.81f, w * 0.42f)
    sofa(
        w * 0.48f, h * 0.79f, w * 0.38f,
        Color(0xFFC96F6F), Color(0xFFF3E3C3)
    )
    drawArc(
        color = Color(0xFF8A5A38),
        startAngle = 15f, sweepAngle = 150f,
        useCenter = false,
        topLeft = Offset(w * 0.50f, h * 0.72f),
        size = Size(w * 0.34f, h * 0.12f),
        style = Stroke(width = 6f)
    )
    for (i in 0 until 3) {
        drawRect(
            color = Color.White.copy(alpha = 0.35f),
            topLeft = Offset(
                w * (0.56f + i * 0.07f), h * 0.64f
            ),
            size = Size(w * 0.035f, h * 0.13f)
        )
    }
    // Knitting basket with yarn balls.
    val basket = Path().apply {
        moveTo(w * 0.88f, h * 0.74f)
        lineTo(w * 0.98f, h * 0.74f)
        lineTo(w * 0.965f, h * 0.80f)
        lineTo(w * 0.895f, h * 0.80f)
        close()
    }
    drawPath(basket, color = Color(0xFFC99B6A))
    val yarn = listOf(
        Color(0xFFE58BB1), Color(0xFF6BA8C9),
        Color(0xFFF2C14E)
    )
    yarn.forEachIndexed { i, color ->
        drawCircle(
            color = color, radius = w * 0.026f,
            center = Offset(
                w * (0.905f + i * 0.032f), h * 0.735f
            )
        )
    }
    // Sleeping cat on the rug, breathing slowly.
    val breath = sin(timeSec * 1.2f) * h * 0.004f
    drawOval(
        color = Color(0xFFE8A15C),
        topLeft = Offset(w * 0.14f, h * 0.885f + breath),
        size = Size(w * 0.20f, h * 0.045f)
    )
    drawCircle(
        color = Color(0xFFE8A15C), radius = w * 0.038f,
        center = Offset(w * 0.325f, h * 0.895f + breath)
    )
    for (ear in -1..1 step 2) {
        val earPath = Path().apply {
            moveTo(
                w * 0.325f + ear * w * 0.028f,
                h * 0.868f + breath
            )
            lineTo(
                w * 0.325f + ear * w * 0.040f,
                h * 0.845f + breath
            )
            lineTo(
                w * 0.325f + ear * w * 0.008f,
                h * 0.862f + breath
            )
            close()
        }
        drawPath(earPath, color = Color(0xFFE8A15C))
    }
    floorLamp(w * 0.10f, h * 0.80f, h * 0.32f,
        Color(0xFFF3E3C3), timeSec)
}

private fun DrawScope.drawGamerDecor(
    palette: RoomPalette, timeSec: Float
) {
    val w = size.width
    val h = size.height
    // LED strip glow along the wall top.
    val ledColors = listOf(
        Color(0xFF00B4A2), Color(0xFF6C63B8),
        Color(0xFFFF6B9D), Color(0xFFF2C14E)
    )
    for (i in 0 until 16) {
        val pulse = 0.55f + 0.45f *
            (0.5f + 0.5f * sin(timeSec * 2f + i * 0.8f))
        val color = ledColors[i % ledColors.size]
        val center = Offset(
            w * (0.03f + i * 0.062f), h * 0.055f
        )
        drawCircle(
            color = color.copy(alpha = 0.25f * pulse),
            radius = w * 0.026f, center = center
        )
        drawCircle(
            color = color.copy(alpha = pulse),
            radius = w * 0.008f + 1.5f, center = center
        )
    }
    poster(
        w * 0.56f, h * 0.13f, w * 0.15f, h * 0.19f,
        Color(0xFF2F3E46), Color(0xFF4A4E8C),
        Color(0xFF00B4A2)
    )
    // Shelf with console, controller and trophies.
    bookshelf(
        w * 0.78f, h * 0.14f, w * 0.18f, h * 0.34f,
        Color(0xFF4A4E8C)
    )
    deskWithScreen(
        w * 0.46f, h * 0.80f, w * 0.48f,
        Color(0xFF2F3E46), Color(0xFF6C63B8), timeSec
    )
    // Gaming chair silhouette in front of the desk.
    softShadow(w * 0.70f, h * 0.88f, w * 0.26f)
    drawRoundRect(
        color = Color(0xFF2F3E46),
        topLeft = Offset(w * 0.62f, h * 0.66f),
        size = Size(w * 0.16f, h * 0.17f),
        cornerRadius = CornerRadius(20f, 20f)
    )
    drawRoundRect(
        color = palette.accentSoft,
        topLeft = Offset(w * 0.655f, h * 0.685f),
        size = Size(w * 0.09f, h * 0.05f),
        cornerRadius = CornerRadius(10f, 10f)
    )
    drawLine(
        color = Color(0xFF2F3E46),
        start = Offset(w * 0.70f, h * 0.83f),
        end = Offset(w * 0.70f, h * 0.87f),
        strokeWidth = 7f
    )
    // Beanbag with a controller on it.
    drawOval(
        color = palette.accent.copy(alpha = 0.85f),
        topLeft = Offset(w * 0.06f, h * 0.71f),
        size = Size(w * 0.30f, h * 0.10f)
    )
    drawRoundRect(
        color = Color(0xFF2F3E46),
        topLeft = Offset(w * 0.17f, h * 0.715f),
        size = Size(w * 0.09f, h * 0.028f),
        cornerRadius = CornerRadius(10f, 10f)
    )
}

private fun DrawScope.drawNatureDecor(
    palette: RoomPalette, timeSec: Float
) {
    val w = size.width
    val h = size.height
    // Hanging plants from the ceiling.
    for (i in 0 until 3) {
        val x = w * (0.55f + i * 0.17f)
        val sway = sin(timeSec * 0.9f + i * 1.7f) * w * 0.008f
        drawLine(
            color = Color(0xFF8A5A38).copy(alpha = 0.7f),
            start = Offset(x, 0f),
            end = Offset(x + sway, h * 0.14f),
            strokeWidth = 2f
        )
        plant(x + sway, h * 0.24f, h * 0.13f,
            Color(0xFFC96F3B))
    }
    bookshelf(
        w * 0.80f, h * 0.30f, w * 0.17f, h * 0.36f,
        Color(0xFFA37C50)
    )
    sofa(
        w * 0.42f, h * 0.80f, w * 0.44f,
        Color(0xFFA8C686), Color(0xFFF2C14E)
    )
    plant(w * 0.10f, h * 0.80f, h * 0.26f,
        Color(0xFFC96F3B))
    plant(w * 0.93f, h * 0.80f, h * 0.18f,
        Color(0xFF7FB069))
    // Watering can by the big plant.
    drawRoundRect(
        color = Color(0xFF6BA8C9),
        topLeft = Offset(w * 0.17f, h * 0.755f),
        size = Size(w * 0.07f, h * 0.045f),
        cornerRadius = CornerRadius(6f, 6f)
    )
    drawLine(
        color = Color(0xFF6BA8C9),
        start = Offset(w * 0.24f, h * 0.77f),
        end = Offset(w * 0.29f, h * 0.74f),
        strokeWidth = 5f,
        cap = androidx.compose.ui.graphics.StrokeCap.Round
    )
}

private fun DrawScope.drawBabyDecor(
    palette: RoomPalette, timeSec: Float
) {
    val w = size.width
    val h = size.height
    // Mobile over the crib, slowly turning.
    val mobileX = w * 0.70f
    drawLine(
        color = Color(0xFFB08968).copy(alpha = 0.7f),
        start = Offset(mobileX, 0f),
        end = Offset(mobileX, h * 0.16f),
        strokeWidth = 2f
    )
    val mobileColors = listOf(
        Color(0xFFF2C14E), Color(0xFFE58BB1),
        Color(0xFF6BA8C9), Color(0xFF7FB069)
    )
    for (i in 0 until 4) {
        val angle = timeSec * 0.35f + i * PI.toFloat() / 2f
        val x = mobileX + kotlin.math.cos(angle) * w * 0.11f
        val y = h * 0.20f + sin(angle) * h * 0.012f
        drawLine(
            color = Color(0xFFB08968).copy(alpha = 0.6f),
            start = Offset(mobileX, h * 0.16f),
            end = Offset(x, y), strokeWidth = 1.6f
        )
        drawCircle(
            color = mobileColors[i], radius = w * 0.022f,
            center = Offset(x, y + h * 0.025f)
        )
    }
    // Crib with bars, blanket and a teddy.
    softShadow(w * 0.70f, h * 0.80f, w * 0.52f)
    drawRoundRect(
        color = Color.White,
        topLeft = Offset(w * 0.46f, h * 0.60f),
        size = Size(w * 0.48f, h * 0.20f),
        cornerRadius = CornerRadius(14f, 14f)
    )
    drawRoundRect(
        color = Color(0xFFBFE6F7),
        topLeft = Offset(w * 0.50f, h * 0.68f),
        size = Size(w * 0.40f, h * 0.09f),
        cornerRadius = CornerRadius(12f, 12f)
    )
    for (i in 0 until 9) {
        drawLine(
            color = Color(0xFFE8CBA8),
            start = Offset(w * (0.49f + i * 0.052f), h * 0.60f),
            end = Offset(w * (0.49f + i * 0.052f), h * 0.80f),
            strokeWidth = 5f,
            cap = androidx.compose.ui.graphics.StrokeCap.Round
        )
    }
    drawRect(
        color = Color(0xFFE8CBA8),
        topLeft = Offset(w * 0.46f, h * 0.595f),
        size = Size(w * 0.48f, h * 0.018f)
    )
    // Teddy sitting in the crib.
    val teddy = Offset(w * 0.86f, h * 0.655f)
    for (ear in -1..1 step 2) {
        drawCircle(
            color = Color(0xFFC99B6A), radius = w * 0.018f,
            center = teddy + Offset(ear * w * 0.030f, -h * 0.028f)
        )
    }
    drawCircle(
        color = Color(0xFFC99B6A), radius = w * 0.040f,
        center = teddy
    )
    drawCircle(
        color = Color(0xFFF3E3C3), radius = w * 0.020f,
        center = teddy + Offset(0f, h * 0.012f)
    )
    drawCircle(
        color = Color(0xFF3B2F2F), radius = w * 0.006f,
        center = teddy + Offset(-w * 0.014f, -h * 0.008f)
    )
    drawCircle(
        color = Color(0xFF3B2F2F), radius = w * 0.006f,
        center = teddy + Offset(w * 0.014f, -h * 0.008f)
    )
    // Rocking chair for the parents.
    sofa(
        w * 0.05f, h * 0.79f, w * 0.34f,
        Color(0xFFFFD9C4), Color.White
    )
    drawArc(
        color = Color(0xFFB08968),
        startAngle = 15f, sweepAngle = 150f,
        useCenter = false,
        topLeft = Offset(w * 0.07f, h * 0.72f),
        size = Size(w * 0.30f, h * 0.11f),
        style = Stroke(width = 6f)
    )
    // Soft toy blocks on the rug.
    val blocks = listOf(
        Triple(0.44f, 0.89f, Color(0xFFF2A65A)),
        Triple(0.50f, 0.89f, Color(0xFFA8D8EA)),
        Triple(0.47f, 0.85f, Color(0xFFE58BB1))
    )
    for ((bx, by, color) in blocks) {
        drawRoundRect(
            color = color,
            topLeft = Offset(w * bx, h * by),
            size = Size(w * 0.055f, h * 0.04f),
            cornerRadius = CornerRadius(8f, 8f)
        )
    }
    poster(
        w * 0.52f, h * 0.14f, w * 0.14f, h * 0.14f,
        Color.White, Color(0xFFFFF6EC), Color(0xFFF2C14E)
    )
}

private fun DrawScope.drawCoolDecor(
    palette: RoomPalette, timeSec: Float
) {
    val w = size.width
    val h = size.height
    // Minimal line-art poster and a round mirror.
    poster(
        w * 0.58f, h * 0.15f, w * 0.16f, h * 0.21f,
        Color(0xFF2F3E46), Color.White, Color(0xFF84A98C)
    )
    val mirror = Offset(w * 0.86f, h * 0.26f)
    drawCircle(
        color = Color(0xFF2F3E46), radius = w * 0.085f,
        center = mirror
    )
    drawCircle(
        brush = Brush.linearGradient(
            listOf(Color(0xFFEAF7FF), Color(0xFFCDEBF5)),
            start = mirror - Offset(w * 0.07f, w * 0.07f),
            end = mirror + Offset(w * 0.07f, w * 0.07f)
        ),
        radius = w * 0.074f, center = mirror
    )
    drawLine(
        color = Color.White.copy(alpha = 0.8f),
        start = mirror + Offset(-w * 0.04f, w * 0.03f),
        end = mirror + Offset(w * 0.01f, -w * 0.045f),
        strokeWidth = w * 0.012f,
        cap = androidx.compose.ui.graphics.StrokeCap.Round
    )
    sofa(
        w * 0.44f, h * 0.80f, w * 0.50f,
        Color(0xFF9FB3BA), Color(0xFFF2F2F0)
    )
    // Floor lamp with a paper shade, plant, low shelf.
    floorLamp(w * 0.10f, h * 0.80f, h * 0.36f,
        Color.White, timeSec)
    plant(w * 0.94f, h * 0.80f, h * 0.22f,
        Color(0xFF2F3E46))
    bookshelf(
        w * 0.44f, h * 0.44f, w * 0.20f, h * 0.30f,
        Color(0xFF5A6B73)
    )
}

/** Tab hint: dressing mirror, shelf or control desk. */
private fun DrawScope.drawTabAccent(
    room: RoomKind,
    palette: RoomPalette,
    timeSec: Float
) {
    val w = size.width
    val h = size.height
    when (room) {
        RoomKind.STAGE -> Unit
        RoomKind.DRESSING -> {
            // Small arched mirror top right.
            drawRoundRect(
                color = Color(0xFFB08968).copy(alpha = 0.9f),
                topLeft = Offset(w * 0.88f, h * 0.10f),
                size = Size(w * 0.09f, h * 0.16f),
                cornerRadius = CornerRadius(w * 0.045f, w * 0.045f)
            )
            drawRoundRect(
                brush = Brush.verticalGradient(
                    listOf(Color(0xFFEAF7FF), Color(0xFFCDEBF5)),
                    startY = h * 0.10f, endY = h * 0.26f
                ),
                topLeft = Offset(w * 0.89f, h * 0.11f),
                size = Size(w * 0.07f, h * 0.14f),
                cornerRadius = CornerRadius(w * 0.035f, w * 0.035f)
            )
        }
        RoomKind.COLLECTION -> {
            // Floating shelf with three books top right.
            drawRect(
                color = Color(0xFF8A5A38),
                topLeft = Offset(w * 0.80f, h * 0.20f),
                size = Size(w * 0.17f, h * 0.016f)
            )
            val colors = listOf(
                palette.accent, palette.accentSoft,
                Color(0xFF6BA8C9)
            )
            colors.forEachIndexed { i, color ->
                drawRoundRect(
                    color = color,
                    topLeft = Offset(
                        w * (0.82f + i * 0.045f), h * 0.135f
                    ),
                    size = Size(w * 0.034f, h * 0.065f),
                    cornerRadius = CornerRadius(3f, 3f)
                )
            }
        }
        RoomKind.WORKSHOP -> {
            // Gear trio top right, slowly turning.
            gearAccent(
                Offset(w * 0.86f, h * 0.16f), w * 0.038f,
                palette.accentSoft, timeSec * 0.6f
            )
            gearAccent(
                Offset(w * 0.93f, h * 0.12f), w * 0.028f,
                palette.accent, -timeSec * 0.8f
            )
        }
    }
}

private fun DrawScope.gearAccent(
    center: Offset,
    radius: Float,
    color: Color,
    rotation: Float
) {
    for (i in 0 until 8) {
        val angle = rotation + i * PI.toFloat() / 4f
        drawCircle(
            color = color.copy(alpha = 0.9f),
            radius = radius * 0.28f,
            center = Offset(
                center.x + kotlin.math.cos(angle) * radius,
                center.y + sin(angle) * radius
            )
        )
    }
    drawCircle(color = color, radius = radius, center = center)
    drawCircle(
        color = Color(0xFFFDF0DC), radius = radius * 0.38f,
        center = center
    )
}

private fun frac(value: Float): Float =
    value - kotlin.math.floor(value)
