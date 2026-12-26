package com.github.shaeusler15.wuselfang.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.github.shaeusler15.wuselfang.core.SessionSummary
import com.github.shaeusler15.wuselfang.core.WarmPalette

/**
 * Warme Hinweis-Karten auf Home (v0.12.0): Update-Hinweis
 * und Sitzungs-Abschluss. Gleiche Design-Sprache wie
 * v0.10.0 (Creme/Pfirsich/Honig, runde Formen), ein Tipp
 * bzw. Wischen/✕ schließt sie – nie im Weg, nie überladen.
 */
@Composable
fun UpdateCard(
    newVersion: String,
    onOpen: () -> Unit,
    onDismiss: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(WarmMeadowSoft.copy(alpha = WarmPalette.SURFACE_ALPHA))
            .border(2.dp, WarmMeadow, RoundedCornerShape(24.dp))
            .clickable { onOpen() }
            .padding(horizontal = 16.dp, vertical = 12.dp)
            .testTag("update_card"),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "🎉 Neue Version v$newVersion ist da!",
                fontSize = 17.sp,
                fontWeight = FontWeight.ExtraBold,
                color = WarmInk
            )
            Text(
                text = "Tippen zum Herunterladen 🐾",
                fontSize = 14.sp,
                color = WarmMuted
            )
        }
        DismissButton(onDismiss)
    }
}

@Composable
fun SessionSummaryCard(
    summary: SessionSummary,
    onDismiss: () -> Unit
) {
    var dragTotal = 0f
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(WarmPeachSoft.copy(alpha = WarmPalette.SURFACE_ALPHA))
            .border(2.dp, WarmHoney, RoundedCornerShape(24.dp))
            .pointerInput(summary) {
                // Wegwischen schließt die Karte (✕ geht auch).
                detectHorizontalDragGestures(
                    onDragEnd = {
                        if (kotlin.math.abs(dragTotal) > 120f) {
                            onDismiss()
                        }
                        dragTotal = 0f
                    },
                    onDragCancel = { dragTotal = 0f }
                ) { _, dragAmount -> dragTotal += dragAmount }
            }
            .padding(horizontal = 16.dp, vertical = 12.dp)
            .testTag("session_summary_card"),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "👑 ${summary.winnerName} gewinnt die Sitzung!",
                fontSize = 17.sp,
                fontWeight = FontWeight.ExtraBold,
                color = WarmInk
            )
            Text(
                text = "⏰ ${summary.durationMinutes} Min. · " +
                    "🎮 ${summary.rounds} Runden · " +
                    "🪙 ${summary.totalPoints} Punkte",
                fontSize = 14.sp,
                color = WarmMuted
            )
        }
        DismissButton(onDismiss)
    }
}

@Composable
private fun DismissButton(onDismiss: () -> Unit) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable { onDismiss() }
            .padding(horizontal = 10.dp, vertical = 8.dp)
            .testTag("card_dismiss"),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = "✕",
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            color = WarmMuted
        )
    }
}
