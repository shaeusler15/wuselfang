package com.github.shaeusler15.wuselfang

import androidx.test.platform.app.InstrumentationRegistry
import java.io.FileInputStream

/**
 * Gemeinsame Emulator-Vorbereitung aller Testklassen
 * (v0.19.1). Vorher hatten nur Journey/Parent das
 * Animations-Aus, Screenshot/Mode nicht – liefen sie
 * zuerst, waren Endlos-Animationen an und Compose
 * wurde nie idle (Reihenfolge-abhängig rot, 11 Min).
 * Shell-Kommando wird bis EOF gelesen: sofortiges
 * close() konnte es abbrechen, bevor es wirkte.
 */
object EmulatorTestSupport {

    fun disableAnimations() {
        val ui = InstrumentationRegistry
            .getInstrumentation().uiAutomation
        listOf(
            "animator_duration_scale",
            "transition_animation_scale",
            "window_animation_scale"
        ).forEach { key ->
            shell(ui, "settings put global $key 0")
            val value = shell(
                ui, "settings get global $key"
            ).trim()
            check(value == "0" || value == "0.0") {
                "Animationen nicht aus: $key=$value"
            }
        }
    }

    private fun shell(
        ui: android.app.UiAutomation,
        command: String
    ): String {
        val fd = ui.executeShellCommand(command)
        return FileInputStream(fd.fileDescriptor)
            .bufferedReader().use { it.readText() }
    }
}
