package com.github.shaeusler15.wuselfang.ui

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import com.github.shaeusler15.wuselfang.core.Accessory
import com.github.shaeusler15.wuselfang.core.BodyShape
import com.github.shaeusler15.wuselfang.core.CharacterKind
import com.github.shaeusler15.wuselfang.core.Ears
import com.github.shaeusler15.wuselfang.core.Eyes
import com.github.shaeusler15.wuselfang.core.FigureConfig
import com.github.shaeusler15.wuselfang.core.figureBounds
import com.github.shaeusler15.wuselfang.core.fitFigure
import com.github.shaeusler15.wuselfang.core.Mouth
import com.github.shaeusler15.wuselfang.core.Role
import kotlin.math.cos
import kotlin.math.sin

/** Farben für den Figur-Editor (ARGB), zentral in der Kernlogik. */
val BODY_COLORS: List<Long> =
    com.github.shaeusler15.wuselfang.core.FIGURE_BODY_COLORS

private val INK = Color(0xFF3B2F2F)
private val CHEEK = Color(0xFFFF9E9E)
private val SCARF_RED = Color(0xFFE63946)

private fun lighten(color: Color, factor: Float = 0.45f): Color = Color(
    red = color.red + (1f - color.red) * factor,
    green = color.green + (1f - color.green) * factor,
    blue = color.blue + (1f - color.blue) * factor,
    alpha = color.alpha
)

private fun darken(color: Color, factor: Float = 0.18f): Color = Color(
    red = color.red * (1f - factor),
    green = color.green * (1f - factor),
    blue = color.blue * (1f - factor),
    alpha = color.alpha
)

/**
 * Vorschau einer Figur, z. B. im Editor und auf dem Podium.
 * Die Figur wird je nach Konfiguration (Fühler, Partyhut, Accessoires)
 * so skaliert und zentriert, dass sie immer komplett mit etwas Luft
 * in die Canvas passt – nichts wird abgeschnitten (Simons Wunsch,
 * 2026-12-21). In der Arena wird dagegen direkt gezeichnet.
 */
@Composable
fun FigurePreview(
    figure: FigureConfig,
    modifier: Modifier = Modifier,
    role: Role = Role.RUNNER
) {
    Canvas(modifier = modifier) {
        val fit = fitFigure(figureBounds(figure, role), size.width, size.height)
        drawFigure(
            figure,
            Offset(fit.centerX, fit.centerY),
            fit.radius,
            role,
            wobble = 0f
        )
    }
}

/**
 * Zeichnet eine niedliche Figur komplett per Canvas (keine Bild-Assets).
 * [radius] ist der Körperradius, [wobble] ein Lauf-Wackelwert (-1..1).
 */
fun DrawScope.drawFigure(
    figure: FigureConfig,
    center: Offset,
    radius: Float,
    role: Role = Role.RUNNER,
    wobble: Float = 0f
) {
    // Versteinert = grau wie eine Statue (dazu 🗿 + Sockel in der Arena).
    val body = if (role == Role.FROZEN) {
        Color(0xFF9E9E9E)
    } else {
        Color(figure.bodyColorArgb)
    }
    val belly = lighten(body, 0.5f)
    val squash = 1f + wobble * 0.06f
    val rx = radius * squash
    val ry = radius / squash

    // Charakter bestimmt die Ohren (v0.15.0), Wusel nutzt
    // die freie Ohren-Auswahl. Füßchen zuerst (hinterm Körper
    // unten), dann Körper mit weicher Schattierung.
    drawFeet(center, rx, ry, darken(body, 0.12f))
    if (figure.character == CharacterKind.WUSEL) {
        drawEars(figure.ears, center, rx, ry, body)
    } else {
        drawCharacterEars(figure.character, center, rx, ry, body)
    }
    drawBody(figure.bodyShape, center, rx, ry, body)
    // Weiches Licht oben links (3D-Gefühl, v0.15.0).
    drawOval(
        color = Color.White.copy(alpha = 0.28f),
        topLeft = Offset(center.x - rx * 0.62f, center.y - ry * 0.88f),
        size = Size(rx * 0.95f, ry * 0.72f)
    )

    // Bauch
    drawOval(
        color = belly,
        topLeft = Offset(center.x - rx * 0.52f, center.y + ry * 0.12f),
        size = Size(rx * 1.04f, ry * 0.78f)
    )

    // Wangen
    drawCircle(CHEEK.copy(alpha = 0.75f), rx * 0.16f, Offset(center.x - rx * 0.58f, center.y + ry * 0.08f))
    drawCircle(CHEEK.copy(alpha = 0.75f), rx * 0.16f, Offset(center.x + rx * 0.58f, center.y + ry * 0.08f))

    drawCharacterFace(figure.character, center, rx, ry, body)
    drawEyes(figure.eyes, center, rx, ry)
    drawMouth(figure.mouth, center, rx, ry)
    drawAccessories(figure.accessories, center, rx, ry)

    if (role == Role.CATCHER) {
        drawScarf(center, rx, ry)
    }
}

private fun DrawScope.drawBody(shape: BodyShape, center: Offset, rx: Float, ry: Float, color: Color) {
    when (shape) {
        BodyShape.ROUND -> drawOval(
            color = color,
            topLeft = Offset(center.x - rx, center.y - ry),
            size = Size(rx * 2f, ry * 2f)
        )
        BodyShape.OVAL -> drawOval(
            color = color,
            topLeft = Offset(center.x - rx * 0.82f, center.y - ry * 1.08f),
            size = Size(rx * 1.64f, ry * 2.16f)
        )
        BodyShape.SQUARE -> drawRoundRect(
            color = color,
            topLeft = Offset(center.x - rx * 0.92f, center.y - ry * 0.92f),
            size = Size(rx * 1.84f, ry * 1.84f),
            cornerRadius = CornerRadius(rx * 0.45f, ry * 0.45f)
        )
        BodyShape.PEAR -> {
            val path = Path().apply {
                moveTo(center.x, center.y - ry * 1.05f)
                cubicTo(
                    center.x + rx * 0.55f, center.y - ry * 1.05f,
                    center.x + rx * 1.05f, center.y - ry * 0.1f,
                    center.x + rx * 1.02f, center.y + ry * 0.45f
                )
                cubicTo(
                    center.x + rx * 0.98f, center.y + ry * 0.95f,
                    center.x + rx * 0.5f, center.y + ry * 1.02f,
                    center.x, center.y + ry * 1.02f
                )
                cubicTo(
                    center.x - rx * 0.5f, center.y + ry * 1.02f,
                    center.x - rx * 0.98f, center.y + ry * 0.95f,
                    center.x - rx * 1.02f, center.y + ry * 0.45f
                )
                cubicTo(
                    center.x - rx * 1.05f, center.y - ry * 0.1f,
                    center.x - rx * 0.55f, center.y - ry * 1.05f,
                    center.x, center.y - ry * 1.05f
                )
                close()
            }
            drawPath(path, color)
        }
    }
}

private fun DrawScope.drawEars(ears: Ears, center: Offset, rx: Float, ry: Float, body: Color) {
    val darker = darken(body)
    when (ears) {
        Ears.NONE -> Unit
        Ears.POINTY -> {
            listOf(-1f, 1f).forEach { side ->
                val path = Path().apply {
                    moveTo(center.x + side * rx * 0.78f, center.y - ry * 0.55f)
                    lineTo(center.x + side * rx * 0.95f, center.y - ry * 1.25f)
                    lineTo(center.x + side * rx * 0.28f, center.y - ry * 0.92f)
                    close()
                }
                drawPath(path, darker)
            }
        }
        Ears.ROUND -> {
            listOf(-1f, 1f).forEach { side ->
                val earCenter = Offset(center.x + side * rx * 0.72f, center.y - ry * 0.82f)
                drawCircle(darker, rx * 0.34f, earCenter)
                drawCircle(lighten(body, 0.55f), rx * 0.18f, earCenter)
            }
        }
        Ears.HORNS -> {
            listOf(-1f, 1f).forEach { side ->
                val path = Path().apply {
                    moveTo(center.x + side * rx * 0.62f, center.y - ry * 0.78f)
                    cubicTo(
                        center.x + side * rx * 0.95f, center.y - ry * 1.05f,
                        center.x + side * rx * 0.9f, center.y - ry * 1.3f,
                        center.x + side * rx * 0.55f, center.y - ry * 1.32f
                    )
                    cubicTo(
                        center.x + side * rx * 0.72f, center.y - ry * 1.05f,
                        center.x + side * rx * 0.45f, center.y - ry * 0.95f,
                        center.x + side * rx * 0.32f, center.y - ry * 0.88f
                    )
                    close()
                }
                drawPath(path, Color(0xFFFFE3B3))
            }
        }
        Ears.ANTENNA -> {
            listOf(-1f, 1f).forEach { side ->
                val base = Offset(center.x + side * rx * 0.35f, center.y - ry * 0.92f)
                val tip = Offset(center.x + side * rx * 0.62f, center.y - ry * 1.42f)
                drawLine(darker, base, tip, strokeWidth = rx * 0.09f, cap = StrokeCap.Round)
                drawCircle(Color(0xFFFFD93D), rx * 0.16f, tip)
            }
        }
    }
}

private fun DrawScope.drawEyes(eyes: Eyes, center: Offset, rx: Float, ry: Float) {
    val eyeY = center.y - ry * 0.18f
    val eyeDx = rx * 0.36f
    listOf(-1f, 1f).forEach { side ->
        val eyeCenter = Offset(center.x + side * eyeDx, eyeY)
        when (eyes) {
            Eyes.DOTS -> {
                drawCircle(INK, rx * 0.145f, eyeCenter)
                drawCircle(
                    Color.White, rx * 0.055f,
                    Offset(eyeCenter.x + rx * 0.05f, eyeCenter.y - ry * 0.05f)
                )
                drawCircle(
                    Color.White.copy(alpha = 0.8f), rx * 0.028f,
                    Offset(eyeCenter.x - rx * 0.04f, eyeCenter.y + ry * 0.05f)
                )
            }
            Eyes.HAPPY -> drawArc(
                color = INK,
                startAngle = 180f,
                sweepAngle = 180f,
                useCenter = false,
                topLeft = Offset(eyeCenter.x - rx * 0.14f, eyeCenter.y - ry * 0.1f),
                size = Size(rx * 0.28f, ry * 0.24f),
                style = Stroke(width = rx * 0.07f, cap = StrokeCap.Round)
            )
            Eyes.SLEEPY -> drawArc(
                color = INK,
                startAngle = 20f,
                sweepAngle = 140f,
                useCenter = false,
                topLeft = Offset(eyeCenter.x - rx * 0.14f, eyeCenter.y - ry * 0.14f),
                size = Size(rx * 0.28f, ry * 0.24f),
                style = Stroke(width = rx * 0.07f, cap = StrokeCap.Round)
            )
            Eyes.STARS -> {
                val path = Path()
                val outer = rx * 0.17f
                val inner = rx * 0.075f
                for (i in 0 until 10) {
                    val angle = -Math.PI / 2 + i * Math.PI / 5
                    val r = if (i % 2 == 0) outer else inner
                    val px = eyeCenter.x + (cos(angle) * r).toFloat()
                    val py = eyeCenter.y + (sin(angle) * r).toFloat()
                    if (i == 0) path.moveTo(px, py) else path.lineTo(px, py)
                }
                path.close()
                drawPath(path, Color(0xFFFFB703))
            }
        }
    }
}

private fun DrawScope.drawMouth(mouth: Mouth, center: Offset, rx: Float, ry: Float) {
    val mouthY = center.y + ry * 0.14f
    when (mouth) {
        Mouth.SMILE -> drawArc(
            color = INK,
            startAngle = 25f,
            sweepAngle = 130f,
            useCenter = false,
            topLeft = Offset(center.x - rx * 0.2f, mouthY - ry * 0.16f),
            size = Size(rx * 0.4f, ry * 0.32f),
            style = Stroke(width = rx * 0.07f, cap = StrokeCap.Round)
        )
        Mouth.OPEN -> drawOval(
            color = INK,
            topLeft = Offset(center.x - rx * 0.11f, mouthY - ry * 0.05f),
            size = Size(rx * 0.22f, ry * 0.26f)
        )
        Mouth.GRIN -> {
            drawRoundRect(
                color = Color.White,
                topLeft = Offset(center.x - rx * 0.24f, mouthY - ry * 0.02f),
                size = Size(rx * 0.48f, ry * 0.2f),
                cornerRadius = CornerRadius(rx * 0.08f, ry * 0.08f)
            )
            drawRoundRect(
                color = INK,
                topLeft = Offset(center.x - rx * 0.24f, mouthY - ry * 0.02f),
                size = Size(rx * 0.48f, ry * 0.2f),
                cornerRadius = CornerRadius(rx * 0.08f, ry * 0.08f),
                style = Stroke(width = rx * 0.045f)
            )
            drawLine(
                INK,
                Offset(center.x, mouthY - ry * 0.02f),
                Offset(center.x, mouthY + ry * 0.18f),
                strokeWidth = rx * 0.04f
            )
        }
        Mouth.CAT -> {
            listOf(-1f, 1f).forEach { side ->
                drawArc(
                    color = INK,
                    startAngle = if (side < 0) 15f else 35f,
                    sweepAngle = 130f,
                    useCenter = false,
                    topLeft = Offset(
                        center.x + side * rx * 0.13f - rx * 0.13f,
                        mouthY - ry * 0.13f
                    ),
                    size = Size(rx * 0.26f, ry * 0.24f),
                    style = Stroke(width = rx * 0.06f, cap = StrokeCap.Round)
                )
            }
        }
    }
}

/**
 * Alle gewählten Accessoires übereinander, in fester Reihenfolge:
 * Brille zuerst (Gesicht), dann Käppi/Partyhut, Blume und Schleife
 * zuletzt an den Seiten – so bleibt jede Kombination erkennbar.
 */
private fun DrawScope.drawAccessories(
    accessories: Set<Accessory>,
    center: Offset,
    rx: Float,
    ry: Float
) {
    val order = listOf(
        Accessory.GLASSES,
        Accessory.CAP,
        Accessory.PARTY_HAT,
        Accessory.FLOWER,
        Accessory.BOW
    )
    val hasHat = Accessory.CAP in accessories || Accessory.PARTY_HAT in accessories
    order.filter { it in accessories }.forEach { accessory ->
        drawAccessory(accessory, center, rx, ry, hasHat)
    }
}

private fun DrawScope.drawAccessory(
    accessory: Accessory,
    center: Offset,
    rx: Float,
    ry: Float,
    hasHat: Boolean = false
) {
    when (accessory) {
        Accessory.NONE -> Unit
        Accessory.BOW -> {
            // Mit Hut etwas weiter außen/oben, damit sie nicht darunter verschwindet.
            val bowCenter = if (hasHat) {
                Offset(center.x + rx * 0.72f, center.y - ry * 0.95f)
            } else {
                Offset(center.x + rx * 0.55f, center.y - ry * 0.88f)
            }
            listOf(-1f, 1f).forEach { side ->
                val path = Path().apply {
                    moveTo(bowCenter.x, bowCenter.y)
                    lineTo(bowCenter.x + side * rx * 0.42f, bowCenter.y - ry * 0.24f)
                    lineTo(bowCenter.x + side * rx * 0.42f, bowCenter.y + ry * 0.24f)
                    close()
                }
                drawPath(path, Color(0xFFFF5D8F))
            }
            drawCircle(Color(0xFFE63946), rx * 0.13f, bowCenter)
        }
        Accessory.CAP -> {
            drawArc(
                color = Color(0xFF4361EE),
                startAngle = 180f,
                sweepAngle = 180f,
                useCenter = true,
                topLeft = Offset(center.x - rx * 0.72f, center.y - ry * 1.18f),
                size = Size(rx * 1.44f, ry * 1.0f)
            )
            drawOval(
                color = Color(0xFF3A0CA3),
                topLeft = Offset(center.x + rx * 0.18f, center.y - ry * 0.78f),
                size = Size(rx * 0.95f, ry * 0.22f)
            )
        }
        Accessory.FLOWER -> {
            val flowerCenter = if (hasHat) {
                Offset(center.x - rx * 0.78f, center.y - ry * 0.72f)
            } else {
                Offset(center.x - rx * 0.62f, center.y - ry * 0.82f)
            }
            for (i in 0 until 5) {
                val angle = i * 2.0 * Math.PI / 5 - Math.PI / 2
                val petal = Offset(
                    flowerCenter.x + (cos(angle) * rx * 0.2f).toFloat(),
                    flowerCenter.y + (sin(angle) * ry * 0.2f).toFloat()
                )
                drawCircle(Color(0xFFFFAFCC), rx * 0.17f, petal)
            }
            drawCircle(Color(0xFFFFD93D), rx * 0.14f, flowerCenter)
        }
        Accessory.GLASSES -> {
            val eyeY = center.y - ry * 0.18f
            listOf(-1f, 1f).forEach { side ->
                drawCircle(
                    color = INK,
                    radius = rx * 0.26f,
                    center = Offset(center.x + side * rx * 0.36f, eyeY),
                    style = Stroke(width = rx * 0.06f)
                )
            }
            drawLine(
                INK,
                Offset(center.x - rx * 0.1f, eyeY),
                Offset(center.x + rx * 0.1f, eyeY),
                strokeWidth = rx * 0.06f
            )
        }
        Accessory.PARTY_HAT -> {
            val path = Path().apply {
                moveTo(center.x - rx * 0.38f, center.y - ry * 0.82f)
                lineTo(center.x + rx * 0.1f, center.y - ry * 1.75f)
                lineTo(center.x + rx * 0.48f, center.y - ry * 0.78f)
                close()
            }
            drawPath(path, Color(0xFF9D4EDD))
            drawCircle(
                Color(0xFFFFD93D), rx * 0.14f,
                Offset(center.x + rx * 0.1f, center.y - ry * 1.75f)
            )
        }
    }
}

/** Roter Schal = Fänger-Erkennung (zusätzlich zum „!“ über dem Kopf). */
private fun DrawScope.drawScarf(center: Offset, rx: Float, ry: Float) {
    drawArc(
        color = SCARF_RED,
        startAngle = 15f,
        sweepAngle = 150f,
        useCenter = false,
        topLeft = Offset(center.x - rx * 0.92f, center.y - ry * 0.35f),
        size = Size(rx * 1.84f, ry * 1.5f),
        style = Stroke(width = ry * 0.34f, cap = StrokeCap.Round)
    )
    // Schalzipfel
    val tail = Path().apply {
        moveTo(center.x + rx * 0.45f, center.y + ry * 0.62f)
        lineTo(center.x + rx * 0.78f, center.y + ry * 0.55f)
        lineTo(center.x + rx * 0.7f, center.y + ry * 1.05f)
        lineTo(center.x + rx * 0.42f, center.y + ry * 0.98f)
        close()
    }
    drawPath(tail, darken(SCARF_RED, 0.12f))
}

/** Kleine Füßchen unten (v0.15.0, niedlicher). */
private fun DrawScope.drawFeet(
    center: Offset, rx: Float, ry: Float, color: Color
) {
    listOf(-1f, 1f).forEach { side ->
        drawOval(
            color = color,
            topLeft = Offset(
                center.x + side * rx * 0.52f - rx * 0.30f,
                center.y + ry * 0.82f
            ),
            size = Size(rx * 0.60f, ry * 0.30f)
        )
    }
}

/** Ohren je Charakter (v0.15.0). */
private fun DrawScope.drawCharacterEars(
    character: CharacterKind,
    center: Offset, rx: Float, ry: Float, body: Color
) {
    val darker = darken(body)
    when (character) {
        CharacterKind.WUSEL -> Unit
        CharacterKind.HASE -> listOf(-1f, 1f).forEach { side ->
            // Lange Hasenohren mit rosa Innenseite.
            drawOval(
                color = darker,
                topLeft = Offset(
                    center.x + side * rx * 0.42f - rx * 0.20f,
                    center.y - ry * 1.95f
                ),
                size = Size(rx * 0.40f, ry * 1.25f)
            )
            drawOval(
                color = Color(0xFFFFAFCC),
                topLeft = Offset(
                    center.x + side * rx * 0.42f - rx * 0.10f,
                    center.y - ry * 1.78f
                ),
                size = Size(rx * 0.20f, ry * 0.92f)
            )
        }
        CharacterKind.KATZE, CharacterKind.FUCHS ->
            drawEars(Ears.POINTY, center, rx, ry, body)
        CharacterKind.PANDA -> listOf(-1f, 1f).forEach { side ->
            drawCircle(
                Color(0xFF3B2F2F), rx * 0.36f,
                Offset(
                    center.x + side * rx * 0.74f,
                    center.y - ry * 0.84f
                )
            )
        }
        CharacterKind.FROSCH -> listOf(-1f, 1f).forEach { side ->
            // Augen-Hügel oben auf dem Kopf.
            drawCircle(
                body, rx * 0.30f,
                Offset(
                    center.x + side * rx * 0.44f,
                    center.y - ry * 0.98f
                )
            )
        }
        CharacterKind.EULE -> listOf(-1f, 1f).forEach { side ->
            val path = Path().apply {
                moveTo(center.x + side * rx * 0.85f, center.y - ry * 0.62f)
                lineTo(center.x + side * rx * 0.98f, center.y - ry * 1.18f)
                lineTo(center.x + side * rx * 0.42f, center.y - ry * 0.92f)
                close()
            }
            drawPath(path, darker)
        }
        CharacterKind.DINO -> {
            // Rücken-Stacheln als kleine Dreiecke oben.
            for (i in -1..1) {
                val path = Path().apply {
                    moveTo(center.x + i * rx * 0.42f - rx * 0.18f, center.y - ry * 0.92f)
                    lineTo(center.x + i * rx * 0.42f, center.y - ry * 1.38f)
                    lineTo(center.x + i * rx * 0.42f + rx * 0.18f, center.y - ry * 0.92f)
                    close()
                }
                drawPath(path, Color(0xFFFFE3B3))
            }
        }
    }
}

/** Schnauze/Patches/Schnabel je Charakter (v0.15.0). */
private fun DrawScope.drawCharacterFace(
    character: CharacterKind,
    center: Offset, rx: Float, ry: Float, body: Color
) {
    when (character) {
        CharacterKind.WUSEL, CharacterKind.HASE -> Unit
        CharacterKind.KATZE -> {
            // Schnurrhaare.
            listOf(-1f, 1f).forEach { side ->
                for (row in -1..1) {
                    drawLine(
                        INK.copy(alpha = 0.55f),
                        Offset(
                            center.x + side * rx * 0.42f,
                            center.y + ry * (0.10f + row * 0.09f)
                        ),
                        Offset(
                            center.x + side * rx * 0.98f,
                            center.y + ry * (0.04f + row * 0.14f)
                        ),
                        strokeWidth = rx * 0.03f,
                        cap = StrokeCap.Round
                    )
                }
            }
            drawCircle(
                Color(0xFFFF8FA3), rx * 0.07f,
                Offset(center.x, center.y + ry * 0.02f)
            )
        }
        CharacterKind.FUCHS -> {
            // Helle Schnauze + dunkle Nase.
            drawOval(
                color = Color.White.copy(alpha = 0.9f),
                topLeft = Offset(center.x - rx * 0.42f, center.y - ry * 0.02f),
                size = Size(rx * 0.84f, ry * 0.62f)
            )
            drawCircle(
                INK, rx * 0.09f,
                Offset(center.x, center.y + ry * 0.10f)
            )
        }
        CharacterKind.PANDA -> listOf(-1f, 1f).forEach { side ->
            // Augen-Patches.
            drawOval(
                color = Color(0xFF3B2F2F).copy(alpha = 0.85f),
                topLeft = Offset(
                    center.x + side * rx * 0.36f - rx * 0.24f,
                    center.y - ry * 0.46f
                ),
                size = Size(rx * 0.48f, ry * 0.58f)
            )
        }
        CharacterKind.FROSCH -> {
            // Breites Frosch-Lächeln.
            drawArc(
                color = INK,
                startAngle = 15f, sweepAngle = 150f,
                useCenter = false,
                topLeft = Offset(center.x - rx * 0.55f, center.y - ry * 0.28f),
                size = Size(rx * 1.1f, ry * 0.72f),
                style = Stroke(width = rx * 0.06f, cap = StrokeCap.Round)
            )
        }
        CharacterKind.EULE -> {
            // Herz-Gesicht + kleiner Schnabel.
            drawOval(
                color = Color.White.copy(alpha = 0.75f),
                topLeft = Offset(center.x - rx * 0.62f, center.y - ry * 0.62f),
                size = Size(rx * 1.24f, ry * 1.05f)
            )
            val beak = Path().apply {
                moveTo(center.x - rx * 0.14f, center.y + ry * 0.02f)
                lineTo(center.x + rx * 0.14f, center.y + ry * 0.02f)
                lineTo(center.x, center.y + ry * 0.26f)
                close()
            }
            drawPath(beak, Color(0xFFFFB703))
        }
        CharacterKind.DINO -> {
            // Helle Schnauze + Nasenlöcher.
            drawOval(
                color = lighten(body, 0.45f),
                topLeft = Offset(center.x - rx * 0.48f, center.y - ry * 0.02f),
                size = Size(rx * 0.96f, ry * 0.60f)
            )
            listOf(-1f, 1f).forEach { side ->
                drawCircle(
                    INK.copy(alpha = 0.7f), rx * 0.045f,
                    Offset(
                        center.x + side * rx * 0.16f,
                        center.y + ry * 0.08f
                    )
                )
            }
        }
    }
}
