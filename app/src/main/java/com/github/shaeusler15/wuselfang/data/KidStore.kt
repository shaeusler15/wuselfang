package com.github.shaeusler15.wuselfang.data

import android.content.Context
import com.github.shaeusler15.wuselfang.core.KidProgress

/**
 * Stickeralbum-/Wochen-Fortschritt lokal speichern (v0.8.0):
 * pro Kinderprofil (Schlüssel = Kind-ID) bzw. "local" ohne
 * Eltern-Modus. Kein Konto, keine Cloud, kein Shop.
 */
class KidStore(context: Context) {

    private val prefs = context.getSharedPreferences(
        "wuselfang_kids", Context.MODE_PRIVATE
    )

    fun load(profileKey: String): KidProgress =
        KidProgress.decode(prefs.getString(key(profileKey), null))

    fun save(profileKey: String, progress: KidProgress) {
        prefs.edit().putString(key(profileKey), progress.encode())
            .apply()
    }

    /** Alle gespeicherten Profile für die Familien-Übersicht. */
    fun loadAll(): Map<String, KidProgress> =
        prefs.all.entries
            .filter { it.key.startsWith(PREFIX) }
            .associate { entry ->
                entry.key.removePrefix(PREFIX) to
                    KidProgress.decode(entry.value as? String)
            }

    private fun key(profileKey: String) = PREFIX + profileKey

    private companion object {
        const val PREFIX = "kid_"
    }
}
