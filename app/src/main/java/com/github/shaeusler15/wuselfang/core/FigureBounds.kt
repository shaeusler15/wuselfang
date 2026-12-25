package com.github.shaeusler15.wuselfang.core

import kotlin.math.max
import kotlin.math.min

/**
 * Ausdehnung einer gezeichneten Figur relativ zum Körperradius und zur
 * Körpermitte (Faktoren, z. B. top = -1.58 heißt: reicht 1,58 Radien
 * über die Mitte). Reines Kotlin, damit die Vorschau-Einpassung in
 * Unit-Tests prüfbar ist.
 *
 * Die Werte spiegeln die Zeichenkoordinaten in ui/FigureDrawing.kt
 * (drawFigure mit wobble = 0, also rx = ry = Radius) inklusive
 * Strichstärken. Wer dort etwas vergrößert, muss hier nachziehen –
 * die Tests in FigureBoundsTest halten die bekannten Extremwerte fest.
 */
data class FigureBounds(
    val left: Float,
    val top: Float,
    val right: Float,
    val bottom: Float
) {
    val width: Float get() = right - left
    val height: Float get() = bottom - top
    val centerX: Float get() = (left + right) / 2f
    val centerY: Float get() = (top + bottom) / 2f

    fun union(other: FigureBounds): FigureBounds = FigureBounds(
        left = min(left, other.left),
        top = min(top, other.top),
        right = max(right, other.right),
        bottom = max(bottom, other.bottom)
    )
}

private fun bounds(left: Float, top: Float, right: Float, bottom: Float) =
    FigureBounds(left, top, right, bottom)

/** Bounds der Figur in [figure]; [role] = CATCHER nimmt den Schal dazu. */
fun figureBounds(figure: FigureConfig, role: Role = Role.RUNNER): FigureBounds {
    var result = when (figure.bodyShape) {
        BodyShape.ROUND -> bounds(-1f, -1f, 1f, 1f)
        BodyShape.OVAL -> bounds(-0.82f, -1.08f, 0.82f, 1.08f)
        BodyShape.SQUARE -> bounds(-0.92f, -0.92f, 0.92f, 0.92f)
        // Kontrollpunkte der Bézier-Kurven als sichere Hülle.
        BodyShape.PEAR -> bounds(-1.05f, -1.05f, 1.05f, 1.02f)
    }

    // Füßchen (v0.15.0) reichen unten bis 1,12.
    result = result.union(bounds(-0.82f, 0f, 0.82f, 1.12f))

    // Charakter-Ohren (v0.15.0) ersetzen die Ohren-Auswahl.
    if (figure.character != CharacterKind.WUSEL) {
        result = result.union(
            when (figure.character) {
                CharacterKind.HASE ->
                    bounds(-0.62f, -1.95f, 0.62f, 0f)
                CharacterKind.KATZE, CharacterKind.FUCHS ->
                    bounds(-0.98f, -1.25f, 0.98f, 0f)
                CharacterKind.PANDA ->
                    bounds(-1.10f, -1.20f, 1.10f, 0f)
                CharacterKind.FROSCH ->
                    bounds(-0.74f, -1.28f, 0.74f, 0f)
                CharacterKind.EULE ->
                    bounds(-0.98f, -1.18f, 0.98f, 0f)
                CharacterKind.DINO ->
                    bounds(-0.60f, -1.38f, 0.60f, 0f)
                CharacterKind.WUSEL -> result
            }
        )
    }

    result = result.union(
        when (figure.ears) {
            Ears.NONE -> result
            Ears.POINTY -> bounds(-0.95f, -1.25f, 0.95f, 0f)
            // Ohrkreise: Mitte (±0.72, -0.82), Radius 0.34.
            Ears.ROUND -> bounds(-1.06f, -1.16f, 1.06f, 0f)
            Ears.HORNS -> bounds(-0.95f, -1.32f, 0.95f, 0f)
            // Fühlerkugel: Mitte (±0.62, -1.42), Radius 0.16.
            Ears.ANTENNA -> bounds(-0.78f, -1.58f, 0.78f, 0f)
        }
    )

    // Mit Hut rücken Schleife und Blume nach außen/oben (siehe Zeichnung).
    val hasHat = Accessory.CAP in figure.accessories ||
        Accessory.PARTY_HAT in figure.accessories
    figure.accessories.forEach { accessory ->
        result = result.union(
            when (accessory) {
                Accessory.NONE -> result
                // Schleife: Mitte (0.55, -0.88) bzw. mit Hut (0.72, -0.95),
                // Flügel reichen 0.42 seitlich und 0.24 nach oben/unten.
                Accessory.BOW -> if (hasHat) {
                    bounds(0.3f, -1.19f, 1.14f, -0.71f)
                } else {
                    bounds(0.13f, -1.12f, 0.97f, -0.64f)
                }
                // Käppi-Bogen oben -1.18, Schirm reicht bis x = 1.13.
                Accessory.CAP -> bounds(-0.72f, -1.18f, 1.13f, -0.56f)
                // Blume: Blütenblätter 0.2 um die Mitte, Radius 0.17.
                Accessory.FLOWER -> if (hasHat) {
                    bounds(-1.15f, -1.09f, -0.41f, -0.35f)
                } else {
                    bounds(-0.99f, -1.19f, -0.25f, -0.45f)
                }
                // Brille: Kreise (±0.36, -0.18), Radius 0.26 + halbe
                // Strichstärke 0.03.
                Accessory.GLASSES -> bounds(-0.65f, -0.47f, 0.65f, 0.11f)
                // Partyhut-Spitze (0.1, -1.75) mit Kugel Radius 0.14.
                Accessory.PARTY_HAT -> bounds(-0.38f, -1.89f, 0.48f, -0.78f)
            }
        )
    }

    if (role == Role.CATCHER) {
        // Roter Schal: Bogen ±0.92 plus halbe Strichstärke 0.17,
        // unten bis 0.4 + 0.75 + 0.17 = 1.32.
        result = result.union(bounds(-1.09f, 0f, 1.09f, 1.32f))
    }
    return result
}

/** Ergebnis der Einpassung: Körperradius und Körpermitte in Pixeln. */
data class FigureFit(
    val radius: Float,
    val centerX: Float,
    val centerY: Float
)

/**
 * Skaliert und zentriert eine Figur mit [bounds] so in eine Canvas der
 * Größe [canvasWidth] × [canvasHeight] (Pixel), dass sie komplett
 * hineinpasst – mit [paddingFraction] Luft an jeder Seite (Anteil der
 * jeweiligen Canvas-Kante). Die Figur wird dabei so groß wie möglich.
 */
fun fitFigure(
    bounds: FigureBounds,
    canvasWidth: Float,
    canvasHeight: Float,
    paddingFraction: Float = 0.04f
): FigureFit {
    val usableWidth = canvasWidth * (1f - 2f * paddingFraction)
    val usableHeight = canvasHeight * (1f - 2f * paddingFraction)
    val radius = min(usableWidth / bounds.width, usableHeight / bounds.height)
    return FigureFit(
        radius = radius,
        centerX = canvasWidth / 2f - bounds.centerX * radius,
        centerY = canvasHeight / 2f - bounds.centerY * radius
    )
}
