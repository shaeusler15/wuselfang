package com.github.shaeusler15.wuselfang.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.github.shaeusler15.wuselfang.core.Balance
import kotlin.math.ceil

private val INK = Color(0xFF3B2F2F)
private val GREEN_DARK = Color(0xFF2E7D4F)
private val GREEN_BG = Color(0xFFEAF7E3)
private val RED = Color(0xFFE63946)
private val RED_BG = Color(0xFFFFE0E0)

/** Ab so vielen Restsekunden wird die Zeitanzeige rot hervorgehoben. */
const val FINAL_SECONDS_HIGHLIGHT = 10

/** Sekunden als „m:ss“ (z. B. 90 -> „1:30“, 45 -> „0:45“). */
fun formatMinutesSeconds(totalSeconds: Int): String {
    val seconds = totalSeconds.coerceAtLeast(0)
    return "%d:%02d".format(seconds / 60, seconds % 60)
}

/**
 * Restzeit als „m:ss“. Aufgerundet, damit die Anzeige erst bei
 * wirklich abgelaufener Zeit auf 0:00 springt.
 */
fun remainingTimeText(timeLeftSeconds: Double): String =
    formatMinutesSeconds(ceil(timeLeftSeconds.coerceAtLeast(0.0)).toInt())

/** true in den letzten Sekunden der Runde (Hervorhebung). */
fun isFinalSeconds(timeLeftSeconds: Double): Boolean =
    timeLeftSeconds in 0.0..FINAL_SECONDS_HIGHLIGHT.toDouble()

/** Dauer für Einstellungen, z. B. „1:30 min“ oder „45 s“. */
fun formatRoundDuration(seconds: Int): String =
    if (seconds < 60) "$seconds s" else "${formatMinutesSeconds(seconds)} min"

/**
 * Rundendauer einstellen: feste Presets (60/90/120 s) bleiben,
 * daneben freie Einstellung per Slider (30 s bis 5 min, 5-s-Schritte).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RoundDurationPicker(
    roundSeconds: Int,
    onRoundSeconds: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Balance.ROUND_SECONDS_PRESETS.forEach { seconds ->
                FilterChip(
                    selected = roundSeconds == seconds,
                    onClick = { onRoundSeconds(seconds) },
                    label = { Text("$seconds s", fontSize = 17.sp) }
                )
            }
            Text(
                "oder frei:",
                fontSize = 15.sp,
                color = Color(0xFF5D5348)
            )
            Text(
                formatRoundDuration(roundSeconds),
                fontSize = 20.sp,
                fontWeight = FontWeight.ExtraBold,
                color = INK
            )
        }
        Slider(
            value = roundSeconds.toFloat(),
            onValueChange = { onRoundSeconds(Balance.clampRoundSeconds(it.toInt())) },
            valueRange = Balance.MIN_ROUND_SECONDS.toFloat()..Balance.MAX_ROUND_SECONDS.toFloat(),
            steps = (Balance.MAX_ROUND_SECONDS - Balance.MIN_ROUND_SECONDS) /
                Balance.ROUND_SECONDS_STEP - 1,
            modifier = Modifier.fillMaxWidth()
        )
        Row(modifier = Modifier.fillMaxWidth()) {
            Text(
                formatRoundDuration(Balance.MIN_ROUND_SECONDS),
                fontSize = 13.sp,
                color = Color(0xFF5D5348)
            )
            Box(modifier = Modifier.weight(1f))
            Text(
                formatRoundDuration(Balance.MAX_ROUND_SECONDS),
                fontSize = 13.sp,
                color = Color(0xFF5D5348)
            )
        }
    }
}

/**
 * Gut sichtbare Restzeit während der Runde (Host, Client und
 * Bot-Training gleich): große „m:ss“-Anzeige als Pille plus
 * Fortschrittsbalken. In den letzten Sekunden rot hervorgehoben.
 * Die Zeit kommt host-autoritativ aus dem Snapshot bzw. der
 * lokalen Simulation.
 */
@Composable
fun RemainingTimeBadge(
    timeLeftSeconds: Double,
    roundSeconds: Double,
    modifier: Modifier = Modifier
) {
    val finalSeconds = isFinalSeconds(timeLeftSeconds)
    val fraction = if (roundSeconds > 0.0) {
        (timeLeftSeconds / roundSeconds).coerceIn(0.0, 1.0).toFloat()
    } else {
        0f
    }
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(16.dp))
                .background(if (finalSeconds) RED_BG else GREEN_BG)
                .border(
                    2.dp,
                    if (finalSeconds) RED else Color(0xFF8FD694),
                    RoundedCornerShape(16.dp)
                )
                .padding(horizontal = 10.dp, vertical = 2.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "⏰ ${remainingTimeText(timeLeftSeconds)}",
                fontSize = if (finalSeconds) 24.sp else 20.sp,
                fontWeight = FontWeight.ExtraBold,
                color = if (finalSeconds) RED else INK
            )
        }
        LinearProgressIndicator(
            progress = { fraction },
            modifier = Modifier
                .fillMaxWidth()
                .height(4.dp)
                .clip(RoundedCornerShape(3.dp)),
            color = if (finalSeconds) RED else GREEN_DARK,
            trackColor = Color(0xFFE8DFCF)
        )
    }
}
