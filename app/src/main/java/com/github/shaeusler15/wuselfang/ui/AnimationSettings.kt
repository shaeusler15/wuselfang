package com.github.shaeusler15.wuselfang.ui

import android.provider.Settings
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext

/**
 * System-Animationsskala respektieren (Barrierefreiheit +
 * Testbarkeit): 0 = Animationen aus. Endlos-Animationen
 * (Atmen, Hüpfen, Online-Wusel) laufen dann gar nicht erst
 * als Frame-Schleife – sonst wird Compose nie idle und
 * Emulator-Journeys laufen in ComposeNotIdle-Timeouts.
 */
@Composable
fun rememberAnimationsEnabled(): Boolean {
    val context = LocalContext.current
    return remember {
        Settings.Global.getFloat(
            context.contentResolver,
            Settings.Global.ANIMATOR_DURATION_SCALE,
            1f
        ) > 0f
    }
}
