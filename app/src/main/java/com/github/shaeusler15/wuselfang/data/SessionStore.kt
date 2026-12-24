package com.github.shaeusler15.wuselfang.data

import android.content.Context
import com.github.shaeusler15.wuselfang.core.SessionState

/** Sitzungs-Stand lokal persistieren (Familien-Anbindung). */
class SessionStore(context: Context) {
    private val prefs = context.getSharedPreferences(
        "wuselfang_session", Context.MODE_PRIVATE
    )

    fun load(): SessionState =
        SessionState.decode(prefs.getString(KEY, null))

    fun save(session: SessionState) {
        prefs.edit().putString(KEY, session.encode()).apply()
    }

    private companion object {
        const val KEY = "session"
    }
}
