package com.github.shaeusler15.wuselfang.data

import android.content.Context
import com.github.shaeusler15.wuselfang.core.ParentModeCodec
import com.github.shaeusler15.wuselfang.core.ParentModeState
import java.security.SecureRandom

/**
 * Eltern-Modus-Daten lokal speichern (kein Konto, keine Cloud).
 * Eigenes SharedPreferences-File, damit das Normalspiel und seine
 * Einstellungen komplett unberührt bleiben.
 */
class ParentModeStore(context: Context) {

    private val prefs = context.getSharedPreferences(
        "wuselfang_parent_mode", Context.MODE_PRIVATE
    )

    fun load(): ParentModeState =
        ParentModeCodec.decode(prefs.getString(KEY_STATE, null))

    fun save(state: ParentModeState) {
        prefs.edit()
            .putString(KEY_STATE, ParentModeCodec.encode(state))
            .apply()
    }

    private companion object {
        const val KEY_STATE = "state_v1"
    }
}

/** Zufälliges Salz für PIN-Hashes (Hex). */
fun newPinSalt(): String {
    val bytes = ByteArray(16)
    SecureRandom().nextBytes(bytes)
    return bytes.joinToString("") { "%02x".format(it) }
}

/** Eindeutige ID für Kinder/Aufgaben (lokal, kein Konto nötig). */
fun newLocalId(prefix: String): String =
    prefix + System.currentTimeMillis().toString(36) +
        (0..9999).random().toString(36)
