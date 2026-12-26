package com.github.shaeusler15.wuselfang.core

import com.github.shaeusler15.wuselfang.BuildConfig

/**
 * Update-Hinweis (v0.12.0, Simons Wunsch): Die App fragt
 * höchstens einmal am Tag anonym bei GitHub nach dem
 * neuesten Release. Kein Konto, keine persönlichen Daten,
 * ohne Internet passiert still gar nichts – gespielt wird
 * weiter komplett offline im WLAN.
 */
object AppVersion {
    /** Immer aus versionName, nie von Hand pflegen. */
    val NAME: String = BuildConfig.VERSION_NAME
    const val DOWNLOAD_URL =
        "https://github.com/shaeusler15/wuselfang/releases/" +
            "latest/download/wuselfang.apk"
    const val LATEST_RELEASE_API =
        "https://api.github.com/repos/shaeusler15/wuselfang/" +
            "releases/latest"
}

object UpdateLogic {

    /** Höchstens eine Prüfung pro Tag. */
    const val CHECK_INTERVAL_MILLIS = 24L * 60L * 60L * 1000L

    /**
     * Versionsnummern vergleichen ("v0.12.0" > "0.11.2").
     * Unparsbare Teile zählen als 0, fehlende als 0.
     * Rückgabe: negativ / 0 / positiv wie compareTo.
     */
    fun compareVersions(a: String, b: String): Int {
        val pa = parse(a)
        val pb = parse(b)
        for (i in 0 until maxOf(pa.size, pb.size)) {
            val va = pa.getOrElse(i) { 0 }
            val vb = pb.getOrElse(i) { 0 }
            if (va != vb) return va.compareTo(vb)
        }
        return 0
    }

    private fun parse(version: String): List<Int> =
        version.trim().removePrefix("v").removePrefix("V")
            .split(".")
            .map { part ->
                part.takeWhile { it.isDigit() }.toIntOrNull() ?: 0
            }

    /**
     * tag_name aus der GitHub-Releases-Antwort lesen
     * (z. B. "v0.13.0"). Bewusst ohne JSON-Abhängigkeit:
     * ein Feld reicht. null = nichts Brauchbares gefunden.
     */
    fun parseLatestTag(json: String?): String? {
        if (json.isNullOrBlank()) return null
        val match = Regex(
            "\"tag_name\"\\s*:\\s*\"([^\"]+)\""
        ).find(json) ?: return null
        val tag = match.groupValues[1].trim()
        // Nur echte Versions-Tags akzeptieren (v + Ziffern/Punkte).
        return if (tag.matches(Regex("v?\\d+(\\.\\d+)*"))) {
            tag.removePrefix("v")
        } else {
            null
        }
    }

    /** Ist wieder eine Prüfung fällig? (Drosselung 1×/Tag) */
    fun checkDue(lastCheckMillis: Long, nowMillis: Long): Boolean =
        lastCheckMillis <= 0 ||
            nowMillis - lastCheckMillis >= CHECK_INTERVAL_MILLIS

    /**
     * Karte zeigen? Nur wenn neuer als installiert, nicht
     * weggeklickt – und im Eltern-Modus nie den Kindern
     * zeigen (nur Eltern sehen den Hinweis, also wenn der
     * Eltern-Modus aus ist bzw. kein Kind aktiv spielt).
     */
    /** Ergebnis der manuellen Prüfung (v0.12.1, Button). */
    enum class ManualResult {
        CHECKING, UP_TO_DATE, UPDATE_AVAILABLE, ERROR
    }

    fun manualResult(
        latestVersion: String?,
        currentVersion: String
    ): ManualResult = when {
        latestVersion.isNullOrBlank() -> ManualResult.ERROR
        compareVersions(latestVersion, currentVersion) > 0 ->
            ManualResult.UPDATE_AVAILABLE
        else -> ManualResult.UP_TO_DATE
    }

    fun manualMessage(
        result: ManualResult,
        latestVersion: String?
    ): String = when (result) {
        ManualResult.CHECKING -> "Ich schaue kurz nach … 🔍"
        ManualResult.UP_TO_DATE ->
            "Du hast die neueste Version 🎉"
        ManualResult.UPDATE_AVAILABLE ->
            "Neue Version v$latestVersion ist da! 🎁"
        ManualResult.ERROR ->
            "Gerade keine Verbindung – versuch es später " +
                "nochmal 📡"
    }

    fun shouldShow(
        latestVersion: String?,
        currentVersion: String,
        dismissedVersion: String?,
        parentModeActive: Boolean
    ): Boolean {
        if (parentModeActive) return false
        if (latestVersion.isNullOrBlank()) return false
        if (latestVersion == dismissedVersion) return false
        return compareVersions(latestVersion, currentVersion) > 0
    }
}
