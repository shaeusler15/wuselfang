package com.github.shaeusler15.wuselfang.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.github.shaeusler15.wuselfang.core.WarmPalette

/**
 * Warme Bausteine (v0.10.0 Design-Überarbeitung): Knöpfe wie
 * aus Kinder-Apps (Magic Sort/Duolingo) – groß, rund, mit
 * 3D-Kante unten, die beim Drücken sichtbar nachgibt
 * (sofortiges Feedback, Kinder sehen: „Es hat geklappt!“).
 */

val WarmInk = Color(WarmPalette.INK)
val WarmMuted = Color(WarmPalette.MUTED)
val WarmCream = Color(WarmPalette.CREAM)
val WarmCard = Color(WarmPalette.CARD)
val WarmBorder = Color(WarmPalette.CARD_BORDER)
val WarmMeadow = Color(WarmPalette.MEADOW)
val WarmMeadowDark = Color(WarmPalette.MEADOW_DARK)
val WarmMeadowSoft = Color(WarmPalette.MEADOW_SOFT)
val WarmHoney = Color(WarmPalette.HONEY)
val WarmPeach = Color(WarmPalette.PEACH)
val WarmPeachSoft = Color(WarmPalette.PEACH_SOFT)
val WarmBerrySoft = Color(WarmPalette.BERRY_SOFT)

/**
 * Großer warmer Haupt-Knopf: Farbverlauf, weicher Schatten,
 * dunklere Kante unten; federt beim Drücken ein.
 */
@Composable
fun WarmButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    topColor: Color = WarmMeadow,
    bottomColor: Color = WarmMeadowDark,
    contentColor: Color = Color.White,
    heightDp: Int = 64,
    /** false = Breite kommt vom Modifier (z. B. weight in einer Row). */
    fillWidth: Boolean = true
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.97f else 1f,
        animationSpec = spring(dampingRatio = 0.55f),
        label = "warmButtonScale"
    )
    val edgeOffset = if (pressed) 1.dp else 4.dp
    Box(
        modifier = modifier
            .then(if (fillWidth) Modifier.fillMaxWidth() else Modifier)
            .height(heightDp.dp)
            .scale(scale)
    ) {
        // 3D-Kante unten (dunkler), Knopf liegt darauf.
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(heightDp.dp)
                .offset(y = edgeOffset)
                .clip(RoundedCornerShape(32.dp))
                .background(
                    bottomColor.copy(
                        alpha = WarmPalette.BUTTON_ALPHA
                    )
                )
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(heightDp.dp)
                .shadow(6.dp, RoundedCornerShape(32.dp))
                .clip(RoundedCornerShape(32.dp))
                .background(
                    Brush.verticalGradient(
                        listOf(
                            topColor.copy(
                                alpha = WarmPalette.BUTTON_ALPHA
                            ),
                            bottomColor.copy(
                                alpha = WarmPalette.BUTTON_ALPHA
                            )
                        )
                    )
                )
                .clickable(
                    interactionSource = interaction,
                    indication = null
                ) { onClick() }
                .padding(horizontal = 20.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text,
                fontSize = 20.sp,
                fontWeight = FontWeight.ExtraBold,
                color = contentColor,
                // 55%-Knopf (v0.18.0): Schatten trägt die
                // Lesbarkeit über hellen Raumstellen.
                style = TextStyle(
                    shadow = Shadow(
                        color = Color(0xFF1E3A28),
                        offset = Offset(0f, 2f),
                        blurRadius = 4f
                    )
                ),
                textAlign = TextAlign.Center,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/** Warme Karte: Creme statt Weiß, runde Ecken, weiche Kante,
 * leicht transparent, damit der Hintergrund durchkommt. */
@Composable
fun WarmCardBox(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(28.dp))
            // Leicht transparent (v0.14.0): Hintergrund
            // scheint durch, Text bleibt lesbar.
            .background(
                WarmCard.copy(alpha = WarmPalette.CARD_ALPHA)
            )
            .border(
                2.dp, WarmBorder.copy(alpha = WarmPalette.SURFACE_ALPHA),
                RoundedCornerShape(28.dp)
            )
            .padding(18.dp)
    ) {
        content()
    }
}
