package com.github.shaeusler15.wuselfang.data

import android.content.Context
import com.github.shaeusler15.wuselfang.core.AppVersion
import com.github.shaeusler15.wuselfang.core.UpdateLogic
import java.net.HttpURLConnection
import java.net.URL

/**
 * Update-Stand lokal merken (letzte Prüfung, neueste
 * bekannte Version, weggeklickte Version) und die anonyme
 * GitHub-Abfrage ausführen (v0.12.0). Keine persönlichen
 * Daten, kein Konto; Fehler/offline = still null.
 */
class UpdateStore(context: Context) {
    private val prefs = context.getSharedPreferences(
        "wuselfang_update", Context.MODE_PRIVATE
    )

    val lastCheckMillis: Long
        get() = prefs.getLong(KEY_LAST_CHECK, 0L)

    val latestKnownVersion: String?
        get() = prefs.getString(KEY_LATEST, null)

    val dismissedVersion: String?
        get() = prefs.getString(KEY_DISMISSED, null)

    fun recordCheck(nowMillis: Long, latestVersion: String?) {
        val edit = prefs.edit().putLong(KEY_LAST_CHECK, nowMillis)
        if (latestVersion != null) {
            edit.putString(KEY_LATEST, latestVersion)
        }
        edit.apply()
    }

    fun dismiss(version: String) {
        prefs.edit().putString(KEY_DISMISSED, version).apply()
    }

    private companion object {
        const val KEY_LAST_CHECK = "last_check"
        const val KEY_LATEST = "latest_version"
        const val KEY_DISMISSED = "dismissed_version"
    }
}

object UpdateFetcher {

    /**
     * Neueste Release-Version von GitHub holen. Kurze
     * Timeouts, damit nie etwas hängt; jeder Fehler
     * (offline, Rate-Limit, kaputte Antwort) ergibt null.
     * Aufruf nur von einem Hintergrund-Thread aus.
     */
    fun fetchLatestVersion(): String? = try {
        val connection = URL(AppVersion.LATEST_RELEASE_API)
            .openConnection() as HttpURLConnection
        connection.connectTimeout = 4_000
        connection.readTimeout = 4_000
        connection.setRequestProperty(
            "Accept", "application/vnd.github+json"
        )
        connection.setRequestProperty(
            "User-Agent", "Wuselfang/${AppVersion.NAME}"
        )
        try {
            if (connection.responseCode != 200) {
                null
            } else {
                val body = connection.inputStream
                    .bufferedReader().use { it.readText() }
                UpdateLogic.parseLatestTag(body)
            }
        } finally {
            connection.disconnect()
        }
    } catch (e: Exception) {
        null
    }
}
