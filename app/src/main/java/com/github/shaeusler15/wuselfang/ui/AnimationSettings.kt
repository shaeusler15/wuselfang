package com.github.shaeusler15.wuselfang.ui

import android.provider.Settings
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import com.github.shaeusler15.wuselfang.core.AccessibilityLogic

/**
 * Weniger-Bewegung-Schalter (QA-Quick-Win v0.20.0),
 * appweit über CompositionLocal, damit jede Endlos-
 * Animation ihn ohne Parameter-Kette respektiert.
 * Gesetzt in MainActivity aus den Einstellungen.
 */
val LocalReducedMotion = compositionLocalOf { false }

/**
 * System-Animationsskala respektieren (Barrierefreiheit +
 * Testbarkeit): 0 = Animationen aus. Endlos-Animationen
 * (Atmen, Hüpfen, Online-Wusel) laufen dann gar nicht erst
 * als Frame-Schleife – sonst wird Compose nie idle und
 * Emulator-Journeys laufen in ComposeNotIdle-Timeouts.
 * Zusätzlich gilt der Weniger-Bewegung-Schalter der App
 * (v0.20.0): Partikel/Konfetti/Blinken ruhen dann auch
 * bei eingeschalteten System-Animationen.
 */
@Composable
fun rememberAnimationsEnabled(): Boolean {
    val context = LocalContext.current
    val reducedMotion = LocalReducedMotion.current
    val systemEnabled = remember {
        Settings.Global.getFloat(
            context.contentResolver,
            Settings.Global.ANIMATOR_DURATION_SCALE,
            1f
        ) > 0f
    }
    return AccessibilityLogic.animationsEnabled(
        systemEnabled, reducedMotion
    )
}
