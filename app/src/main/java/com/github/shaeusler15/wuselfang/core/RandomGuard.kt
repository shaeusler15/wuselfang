package com.github.shaeusler15.wuselfang.core

/**
 * Zufall-Schutz (v0.12.2, Simon): Versehentliches 🎲 darf
 * eine liebevoll gestaltete Figur nicht unwiederbringlich
 * löschen. Vor dem Würfeln wird gefragt, danach kann man
 * mit „Rückgängig“ die alte Figur zurückholen.
 */
object RandomGuard {
    const val TITLE = "Wusel wirklich zufällig ändern? 🎲"
    const val MESSAGE =
        "Dein gestalteter Wusel geht dann verloren. " +
            "Keine Sorge: Danach kannst du sie mit " +
            "„Rückgängig“ wieder zurückholen. 💖"
    const val CONFIRM = "Ändern 🎲"
    const val CANCEL = "Abbrechen"
    const val UNDO = "↩️ Rückgängig – alter Wusel zurück"
}

/** Merkt das Profil vor dem Würfeln für Undo. */
data class RandomUndo(val previous: PlayerProfile) {
    fun undo(): PlayerProfile = previous
}
