package com.github.shaeusler15.wuselfang.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.github.shaeusler15.wuselfang.core.ArenaForm
import com.github.shaeusler15.wuselfang.core.GameModifier
import com.github.shaeusler15.wuselfang.core.ModifierSettings
import com.github.shaeusler15.wuselfang.core.Vec2
import kotlin.math.cos
import kotlin.math.sin

private val MODIFIER_INK = Color(0xFF3B2F2F)
private val MODIFIER_MUTED = Color(0xFF6B5B4A)
private val MODIFIER_GREEN = Color(0xFF2E7D4F)
private val MODIFIER_GREEN_BG = Color(0xFFEAF7E3)
private val MODIFIER_BORDER = Color(0xFFE8DFCF)

/** Nur die Symbole der aktiven Modifier, z. B. „🌀 🏝️“ (leer = keine). */
fun ModifierSettings.emojiSummary(): String =
    enabledModifiers().joinToString(" ") { it.emoji }

/** Aktive Modifier als Text, z. B. „Freimal 🏝️ · Power-ups ⭐“. */
fun ModifierSettings.summaryText(): String =
    if (anyEnabled) {
        enabledModifiers().joinToString(" · ") { it.displayName }
    } else {
        "Keine Extras"
    }

/**
 * Die vier Modifier-Schalter (Spiel-Einstellungen + Host-Lobby):
 * einzeln schaltbar, mit Emoji, Name und kurzer Regel-Erklärung.
 * Die ganze Zeile ist antippbar, nicht nur der Schalter.
 */
@Composable
fun ModifierPicker(
    modifiers: ModifierSettings,
    onChange: (ModifierSettings) -> Unit,
    enabled: Boolean = true
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        GameModifier.entries.forEach { modifier ->
            val checked = modifiers.isEnabled(modifier)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(
                        if (checked) MODIFIER_GREEN_BG else Color.White
                    )
                    .border(
                        1.5.dp,
                        if (checked) {
                            Color(0xFF8FD694)
                        } else {
                            MODIFIER_BORDER
                        },
                        RoundedCornerShape(18.dp)
                    )
                    .clickable(enabled = enabled) {
                        onChange(modifiers.toggled(modifier))
                    }
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(modifier.emoji, fontSize = 28.sp)
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        modifier.label,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                        color = MODIFIER_INK
                    )
                    Text(
                        modifier.description,
                        fontSize = 14.sp,
                        color = MODIFIER_MUTED
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Switch(
                    checked = checked,
                    onCheckedChange = { isChecked ->
                        onChange(modifiers.with(modifier, isChecked))
                    },
                    enabled = enabled
                )
            }
        }
    }
}

/**
 * Aktive Modifier nur anzeigen (Client-Lobby): Symbole + Name +
 * kurze Erklärung, damit alle die Regeln kennen. Keine Schalter –
 * der Host entscheidet.
 */
@Composable
fun ModifierSummary(
    modifiers: ModifierSettings,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        if (!modifiers.anyEnabled) {
            Text(
                "Extras: keine",
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = MODIFIER_INK
            )
        } else {
            Text(
                "Extras: ${modifiers.emojiSummary()}",
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
                color = MODIFIER_INK
            )
            modifiers.enabledModifiers().forEach { active ->
                Text(
                    "${active.displayName} – ${active.description}",
                    fontSize = 14.sp,
                    color = MODIFIER_MUTED
                )
            }
        }
    }
}

/**
 * Kleine Symbol-Pille oben im Spiel neben der Modus-Pille.
 * Ohne aktive Modifier wird nichts gezeigt.
 */
@Composable
fun ModifierPill(modifiers: ModifierSettings) {
    if (!modifiers.anyEnabled) return
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(14.dp))
            .background(MODIFIER_GREEN_BG)
            .border(1.5.dp, Color(0xFFB8E4C0), RoundedCornerShape(14.dp))
            .padding(horizontal = 8.dp, vertical = 3.dp)
    ) {
        Text(
            modifiers.emojiSummary(),
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            color = MODIFIER_GREEN
        )
    }
}

/**
 * Kleine Animation am Spieler, wenn ein Power-up eingesammelt
 * wurde ([emoji] = 👟/🛡️/✨) oder ein Schutzschild einen Fang
 * abgeprallt hat ([shieldBlock] = true, dann zusätzlich 💥).
 * Bewusst getrennt vom Fang-Effekt des Akteurs: Hier feiert das
 * Sternchen bzw. das Schild, nicht der Fänger.
 */
data class ModifierBurst(
    /** Position beim Ereignis (Weltkoordinaten). */
    val pos: Vec2,
    val emoji: String,
    /** Startzeit auf der Effekt-Uhr der jeweiligen Ansicht. */
    val startSeconds: Double,
    /** Figur, der die Animation folgt (falls noch sichtbar). */
    val targetId: Int = -1,
    val shieldBlock: Boolean = false
) {
    val durationSeconds: Double get() = if (shieldBlock) 0.95 else 0.85

    fun progress(nowSeconds: Double): Double =
        ((nowSeconds - startSeconds) / durationSeconds).coerceIn(0.0, 1.0)

    fun isDone(nowSeconds: Double): Boolean =
        nowSeconds - startSeconds >= durationSeconds
}

/** Alle laufenden Modifier-Animationen über die Arena zeichnen. */
fun DrawScope.drawModifierBursts(
    bursts: List<ModifierBurst>,
    nowSeconds: Double,
    playerPx: Float,
    fontSizeSp: Float,
    textMeasurer: TextMeasurer,
    toPx: (Vec2) -> Offset,
    playerPositions: Map<Int, Vec2> = emptyMap()
) {
    bursts.forEach { burst ->
        val progress = burst.progress(nowSeconds)
        if (progress >= 1.0) return@forEach
        // Der Figur folgen, solange sie da ist – sonst am Ort
        // des Ereignisses bleiben.
        val center = toPx(playerPositions[burst.targetId] ?: burst.pos)
        val fade = if (progress < 0.72) {
            1.0
        } else {
            (1.0 - progress) / 0.28
        }.toFloat().coerceIn(0f, 1f)

        // Ausbreitender Ring: Gold fürs Sternchen, Blau fürs Schild.
        val ringColor = if (burst.shieldBlock) {
            Color(0xFF4EA8DE)
        } else {
            Color(0xFFFFB703)
        }
        drawCircle(
            color = ringColor.copy(alpha = fade * 0.75f),
            radius = playerPx * (0.72f + 0.95f * progress.toFloat()),
            center = center,
            style = Stroke(
                width = playerPx * 0.11f * (1f - progress.toFloat()) + 2f
            )
        )

        // Funkel-Partikel rund um die Figur.
        val sparkleColors = listOf(
            Color(0xFFFFD93D), Color(0xFFFFAFCC),
            Color(0xFF7ED6A5), Color(0xFF6EC6E8)
        )
        val sparkleCount = if (burst.shieldBlock) 8 else 12
        for (index in 0 until sparkleCount) {
            val angle = index * 2.0 * Math.PI / sparkleCount +
                if (burst.shieldBlock) 0.4 else 0.0
            val distance = playerPx * (0.55 + 1.05 * progress)
            drawCircle(
                color = sparkleColors[index % sparkleColors.size]
                    .copy(alpha = fade),
                radius = playerPx * 0.10f *
                    (1f - progress.toFloat() * 0.45f),
                center = Offset(
                    center.x + (cos(angle) * distance).toFloat(),
                    center.y + (sin(angle) * distance).toFloat() -
                        playerPx * 0.35f * progress.toFloat()
                )
            )
        }

        // Das Symbol selbst poppt über der Figur hoch.
        val pop = 0.62 + 0.55 * sin(progress * Math.PI)
        val emojiCenter = Offset(
            center.x,
            center.y - playerPx * (1.18f + 0.55f * progress.toFloat())
        )
        drawBurstEmoji(
            emoji = burst.emoji,
            center = emojiCenter,
            fontSizeSp = fontSizeSp * 0.95f * pop.toFloat(),
            alpha = fade,
            textMeasurer = textMeasurer
        )
        if (burst.shieldBlock) {
            // Der Abpraller knallt klein daneben: 💥 am Schild.
            drawBurstEmoji(
                emoji = "💥",
                center = Offset(
                    center.x + playerPx * 0.82f,
                    center.y - playerPx *
                        (0.78f + 0.42f * progress.toFloat())
                ),
                fontSizeSp = fontSizeSp * 0.62f * pop.toFloat(),
                alpha = fade,
                textMeasurer = textMeasurer
            )
        }
    }
}

private fun DrawScope.drawBurstEmoji(
    emoji: String,
    center: Offset,
    fontSizeSp: Float,
    alpha: Float,
    textMeasurer: TextMeasurer
) {
    if (alpha <= 0.01f || fontSizeSp <= 1f) return
    val layout = textMeasurer.measure(
        AnnotatedString(emoji),
        TextStyle(fontSize = fontSizeSp.sp)
    )
    drawText(
        layout,
        topLeft = Offset(
            center.x - layout.size.width / 2f,
            center.y - layout.size.height / 2f
        ),
        alpha = alpha
    )
}

/**
 * Arena form picker (v0.21.0): rectangular (current, uses the
 * portrait screen) or round (the former circle). Host choice;
 * clients see it in the lobby summary.
 */
@Composable
fun ArenaFormPicker(
    selected: ArenaForm,
    onSelect: (ArenaForm) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        ArenaForm.entries.forEach { form ->
            val isSelected = form == selected
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(18.dp))
                    .background(
                        if (isSelected) {
                            MODIFIER_GREEN_BG
                        } else {
                            Color.White
                        }
                    )
                    .border(
                        1.5.dp,
                        if (isSelected) {
                            Color(0xFF8FD694)
                        } else {
                            MODIFIER_BORDER
                        },
                        RoundedCornerShape(18.dp)
                    )
                    .clickable { onSelect(form) }
                    .testTag("arena_form_${form.name.lowercase()}")
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(form.emoji, fontSize = 30.sp)
                Text(
                    form.label,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    color = MODIFIER_INK
                )
                Text(
                    if (form == ArenaForm.ROUND) {
                        "Wie früher, ein Kreis"
                    } else {
                        "Füllt den Bildschirm"
                    },
                    fontSize = 13.sp,
                    color = MODIFIER_MUTED
                )
            }
        }
    }
}
