package com.github.shaeusler15.wuselfang.core

/**
 * In-app release log (v0.24.0, Simon): what is new in
 * each version, readable right in the options instead
 * of only on GitHub. Newest first; every release adds
 * one entry at the top. The texts are deliberately
 * short and friendly - the full technical changelog
 * stays in CHANGELOG.md in the repository.
 */
data class ReleaseLogEntry(
    val version: String,
    /** Display date, e.g. "30.12.2026". */
    val date: String,
    val title: String,
    val highlights: List<String>
)

object ReleaseLog {

    val entries: List<ReleaseLogEntry> = listOf(
        ReleaseLogEntry(
            version = "0.25.2",
            date = "02.01.2027",
            title = "Wusel flitzt & Fenster-Tipp",
            highlights = listOf(
                "🐾 Wechselst du zwischen Home und " +
                    "Wusel, flitzt dein Wusel kurz " +
                    "doppelt mit schnellen Füßchen " +
                    "rüber und nimmt drüben seinen " +
                    "Platz ein.",
                "📖 Aufgeklappt zeigt das Foldable " +
                    "jetzt zwei Seiten: Home und Wusel " +
                    "nebeneinander, ein Wisch weiter " +
                    "Album und Optionen.",
                "🪟 Im Wintermorgen lebt es jetzt " +
                    "draußen: Rauch aus den Schorn-" +
                    "steinen, funkelnde Fenster und " +
                    "Nebel über dem Dorf. Im Kinder-" +
                    "zimmer steht draußen ein niedliches " +
                    "Dörfchen mit Zaun und Blumen.",
                "👆 Tipp aufs Fenster: Tageszeit und " +
                    "Wetter wechseln weiter – Morgen, " +
                    "Tag, Abend, Nacht und dazu Schnee, " +
                    "Regen oder Nebel."
            )
        ),
        ReleaseLogEntry(
            version = "0.25.1",
            date = "02.01.2027",
            title = "Ostern & Weihnachten",
            highlights = listOf(
                "🐣🎄 Zwei neue Event-Räume „Ostern“ und " +
                    "„Weihnachten“ in den Optionen, im " +
                    "Panorama wie das Kinderzimmer, " +
                    "mit großem Fenster.",
                "🏠 Jeder Raum hat seine Bereiche je " +
                    "Tab: Home-Kuschelecke, Spiegel bei " +
                    "Wusel, Sammelregal im Album und " +
                    "Werkstatt mit Werkbank und " +
                    "Zahnrädern bei den Optionen. " +
                    "Draußen vor dem Fenster lebt es " +
                    "dezent und echt: Wetter, ferne " +
                    "Vögel und warmes Licht.",
                "🗓️ In der Saison schalten sich die " +
                    "Event-Räume automatisch ein – " +
                    "abschaltbar in den Optionen bei " +
                    "„Event-Räume automatisch“."
            )
        ),
        ReleaseLogEntry(
            version = "0.25.0",
            date = "02.01.2027",
            title = "Wintermorgen",
            highlights = listOf(
                "❄️ Neuer Hintergrund „Wintermorgen“ in " +
                    "den Optionen: ein gemütliches Zimmer " +
                    "am Wintermorgen, draußen ein " +
                    "verschneites Dorf im Sonnenaufgang " +
                    "und drei Wusel auf der Fensterbank, " +
                    "die mit einer Meise hinausschauen.",
                "🪟 Beim Wischen zwischen den Tabs fährt " +
                    "das Bild als ruhiger Schwenk mit, und " +
                    "auf der Scheibe liegen weiter Wetter " +
                    "und Glas-Effekte nach Jahreszeit."
            )
        ),
        ReleaseLogEntry(
            version = "0.24.6",
            date = "31.12.2026",
            title = "Werkstatt-Pflege",
            highlights = listOf(
                "🔧 Keine sichtbare Änderung: Das " +
                    "Bau-Werkzeug wurde weiter vorsichtig " +
                    "aktualisiert, Schritt für Schritt."
            )
        ),
        ReleaseLogEntry(
            version = "0.24.5",
            date = "31.12.2026",
            title = "Werkstatt-Pflege",
            highlights = listOf(
                "🔧 Keine sichtbare Änderung: Das " +
                    "Bau-Werkzeug wurde weiter vorsichtig " +
                    "aktualisiert, Schritt für Schritt."
            )
        ),
        ReleaseLogEntry(
            version = "0.24.4",
            date = "31.12.2026",
            title = "Werkstatt-Pflege",
            highlights = listOf(
                "🔧 Keine sichtbare Änderung: Das " +
                    "Bau-Werkzeug wurde weiter vorsichtig " +
                    "aktualisiert, Schritt für Schritt."
            )
        ),
        ReleaseLogEntry(
            version = "0.24.3",
            date = "31.12.2026",
            title = "Werkstatt-Pflege",
            highlights = listOf(
                "🔧 Keine sichtbare Änderung: Das " +
                    "Bau-Werkzeug wurde weiter vorsichtig " +
                    "aktualisiert, Schritt für Schritt."
            )
        ),
        ReleaseLogEntry(
            version = "0.24.2",
            date = "31.12.2026",
            title = "Werkstatt-Pflege",
            highlights = listOf(
                "🔧 Keine sichtbare Änderung: Das " +
                    "Bau-Werkzeug wurde vorsichtig " +
                    "aktualisiert, Schritt für Schritt."
            )
        ),
        ReleaseLogEntry(
            version = "0.24.1",
            date = "30.12.2026",
            title = "Werkstatt-Pflege",
            highlights = listOf(
                "🔧 Keine sichtbare Änderung: Die " +
                    "Bau-Pipeline ist jetzt sicherer " +
                    "und strenger geprüft, damit neue " +
                    "Versionen zuverlässig ankommen."
            )
        ),
        ReleaseLogEntry(
            version = "0.24.0",
            date = "30.12.2026",
            title = "Räume für alle & echtes Fenster",
            highlights = listOf(
                "📋 Neu: dieses Release-Log in den Optionen – " +
                    "alle Neuerungen je Version zum Nachlesen.",
                "🏠 Die alten Landschafts-Hintergründe sind " +
                    "weg. Stattdessen gibt es Raum-Varianten: " +
                    "Kinderzimmer, Jugendzimmer für Jungs und " +
                    "Mädchen, Wohnzimmer, Großeltern, " +
                    "Gamer-Zimmer, Naturzimmer, Babyzimmer " +
                    "und Cool & neutral.",
                "🪟 Das Fenster ist jetzt eine echte " +
                    "Glasscheibe: Spiegelung, beschlagene " +
                    "Ecken und Frost im Winter, Regentropfen " +
                    "auf der Scheibe, warmes Licht auf der " +
                    "Fensterbank und viel niedlichere Vögel.",
                "🎄 Jedes Zimmer zeigt draußen Wetter nach " +
                    "Jahreszeit und Tageszeit, zu Weihnachten " +
                    "und Ostern mit passender Deko."
            )
        ),
        ReleaseLogEntry(
            version = "0.23.0",
            date = "30.12.2026",
            title = "Jahreszeiten am Fenster",
            highlights = listOf(
                "🪟 Das Kinderzimmer-Fenster zeigt Wetter " +
                    "nach Jahreszeit und Tageszeit: Schnee im " +
                    "Winter, Regen im Herbst, Sonne im Sommer, " +
                    "Mond und Sterne nachts.",
                "🐦 Im Frühling und Sommer besuchen süße " +
                    "Vögel das Fenster.",
                "🎄 Weihnachtslichter im Dezember, " +
                    "Ostereier und ein Häschen rund um Ostern."
            )
        ),
        ReleaseLogEntry(
            version = "0.22.0",
            date = "29.12.2026",
            title = "Startrolle wählen",
            highlights = listOf(
                "🗿 Der Host kann in der Lobby wählen, wer " +
                    "versteinert, infiziert startet, fängt, " +
                    "die Krone oder die Bombe trägt – Zufall " +
                    "bleibt Standard.",
                "🎉 Gilt auch für jede Party-Mix-Runde, bis " +
                    "der Host es in der Lobby ändert."
            )
        ),
        ReleaseLogEntry(
            version = "0.21.5",
            date = "29.12.2026",
            title = "Kamera & Joystick repariert",
            highlights = listOf(
                "📷 Der Kamera-Knopf bleibt an seinem Platz " +
                    "und schaltet endlos durch Totale, Nah " +
                    "dran und 3D.",
                "🕹️ Am Joystick-Rand gibt es jetzt immer " +
                    "volle Geschwindigkeit, egal welche " +
                    "Empfindlichkeit eingestellt ist.",
                "✕ Der Schließen-Knopf im Spiel reagiert " +
                    "wieder zuverlässig.",
                "▭⭕ Arena-Form wählbar: eckig wie jetzt " +
                    "oder rund wie früher."
            )
        ),
        ReleaseLogEntry(
            version = "0.20.0",
            date = "26.12.2026",
            title = "Hilfe & Barrierefreiheit",
            highlights = listOf(
                "❓ Hilfe und Datenschutz direkt in den " +
                    "Optionen: Mitspielen in 3 Schritten.",
                "🃏 Modi als Bildkarten mit Erklärung.",
                "🏆 Live-Rang ausblendbar, weniger Bewegung " +
                    "einstellbar, größere Spiel-Symbole und " +
                    "TalkBack-Ansagen im Spiel.",
                "✏️ Doppelte Namen werden als Leo, Leo 2 " +
                    "unterschieden, Beleidigungen im Namen " +
                    "werden ersetzt."
            )
        ),
        ReleaseLogEntry(
            version = "0.19.11",
            date = "26.12.2026",
            title = "Cheats & eckige Arena",
            highlights = listOf(
                "🕵️ Versteckte Cheats zum Rätseln: " +
                    "Rätsel des Tages im Album und Hinweise " +
                    "in den Sprechblasen.",
                "▭ Die Arena füllt den Bildschirm, Ecken " +
                    "sind echte Spielfläche.",
                "🗿 Versteinern mit eigenem Effekt, Sound " +
                    "und Statistik, wie oft man jemanden " +
                    "versteinert hat.",
                "📡 Ping-Anzeige im Spiel und automatisches " +
                    "Wiederverbinden, wenn das WLAN wackelt.",
                "👀 Der eigene Wusel ist normal sichtbar, " +
                    "die anderen etwas blasser – so findet " +
                    "man sich leichter."
            )
        ),
        ReleaseLogEntry(
            version = "0.18.0",
            date = "26.12.2026",
            title = "Große Schrift & Durchblick",
            highlights = listOf(
                "🔎 Für große Schrift und große Anzeige: " +
                    "lange Texte hinter einem Info-Symbol, " +
                    "kurze Beschriftungen, nichts scrollt " +
                    "sich zu Tode.",
                "🪟 Karten sind durchscheinender, Texte " +
                    "bleiben gut lesbar."
            )
        ),
        ReleaseLogEntry(
            version = "0.17.0",
            date = "26.12.2026",
            title = "Ein Kinderzimmer & Familienzeit",
            highlights = listOf(
                "🏠 Ein gemütliches Kinderzimmer als " +
                    "Hintergrund, die Tabs schwenken sanft " +
                    "durch denselben Raum.",
                "💛 Eltern-Modus neu: Basiszeit, die nie " +
                    "als Strafe gestrichen wird, Beiträge " +
                    "werden gefeiert statt bezahlt, " +
                    "Familienabsprache und Zusatzzeit nur " +
                    "als Extra."
            )
        ),
        ReleaseLogEntry(
            version = "0.16.0",
            date = "25.12.2026",
            title = "Online-Wusel",
            highlights = listOf(
                "🐾 Andere Wusel aus dem gleichen WLAN " +
                    "besuchen den Home-Bildschirm, winken, " +
                    "lachen und machen Tricks.",
                "🎭 Persönlichkeit bestimmt Sprechblasen " +
                    "und Verhalten, nie das Aussehen."
            )
        ),
        ReleaseLogEntry(
            version = "0.15.0",
            date = "25.12.2026",
            title = "3D-Steuerung & niedlichere Wusel",
            highlights = listOf(
                "🎮 3D-Kamera mit mehreren Steuerungen, " +
                    "auch mit zwei Daumen.",
                "💖 Wusel sind runder und lebendiger: " +
                    "atmen, blinzeln, streicheln mit Herzen, " +
                    "Tricks und Begrüßungen."
            )
        ),
        ReleaseLogEntry(
            version = "0.14.0",
            date = "25.12.2026",
            title = "Räume & Multiplayer-Feinschliff",
            highlights = listOf(
                "🏠 Räume-Hintergrund und viele " +
                    "Multiplayer-Korrekturen aus dem " +
                    "Familientest."
            )
        ),
        ReleaseLogEntry(
            version = "0.13.0",
            date = "25.12.2026",
            title = "Echte Kinderstimmen",
            highlights = listOf(
                "🎈 Soundpakete mit kurzen echten " +
                    "Kinderaufnahmen statt künstlicher Töne, " +
                    "weich und nicht nervig.",
                "🏠 Home aufgeräumt: nur noch Spiel " +
                    "erstellen und Spiel beitreten."
            )
        ),
        ReleaseLogEntry(
            version = "0.12.0",
            date = "24.12.2026",
            title = "Update-Hinweis & Album",
            highlights = listOf(
                "🔄 Die App meldet neue Versionen und hat " +
                    "einen Update-Knopf in den Optionen.",
                "📖 Sticker-Album, Tagesüberraschung, " +
                    "Podium-Titel und Statistiken."
            )
        ),
        ReleaseLogEntry(
            version = "0.11.0",
            date = "24.12.2026",
            title = "3D-Kamera",
            highlights = listOf(
                "🧊 Die Arena auch in 3D, dazu " +
                    "Lebenszeit-Punkte und kleine " +
                    "Überraschungen."
            )
        ),
        ReleaseLogEntry(
            version = "0.10.0",
            date = "24.12.2026",
            title = "Tabs & warmer Look",
            highlights = listOf(
                "🗂️ Home, Wusel, Album und Optionen als " +
                    "Tabs zum Wischen, wärmeres Design."
            )
        ),
        ReleaseLogEntry(
            version = "0.9.0",
            date = "24.12.2026",
            title = "Naschen & Nah-Kamera",
            highlights = listOf(
                "🍓 Beeren, Äpfel und Kekse in der Arena " +
                    "sammeln, goldene Beere klauen.",
                "🔍 Kamera „Nah dran“ mit Minimap."
            )
        ),
        ReleaseLogEntry(
            version = "0.8.0",
            date = "24.12.2026",
            title = "Sprüche, Sticker & Musik",
            highlights = listOf(
                "💬 Lebendige Begrüßungen und Sprüche, " +
                    "Sticker-Album, Tagesüberraschung, " +
                    "Menü-Musik und Familien-Wochenübersicht."
            )
        ),
        ReleaseLogEntry(
            version = "0.7.0",
            date = "23.12.2026",
            title = "Eltern-Modus",
            highlights = listOf(
                "👨‍👩‍👧 Kinderprofile mit PIN und Spielzeit " +
                    "(später in 0.17.0 liebevoll umgebaut)."
            )
        ),
        ReleaseLogEntry(
            version = "0.6.0",
            date = "23.12.2026",
            title = "Extras",
            highlights = listOf(
                "🎁 Schrumpfendes Feld, Freimal-Insel, " +
                    "Hindernisse und Power-ups, mit allen " +
                    "Modi kombinierbar."
            )
        ),
        ReleaseLogEntry(
            version = "0.5.0",
            date = "23.12.2026",
            title = "Erste öffentliche Version",
            highlights = listOf(
                "📲 Signierte Releases, Sounds und " +
                    "Vibration, Live-Rang im Spiel."
            )
        ),
        ReleaseLogEntry(
            version = "0.4.1",
            date = "23.12.2026",
            title = "Krone, Bombe & Party",
            highlights = listOf(
                "👑 Kronenklau, 💣 Bombenfangen und " +
                    "🎉 Party-Mix mit Gesamtrangliste."
            )
        ),
        ReleaseLogEntry(
            version = "0.3.2",
            date = "22.12.2026",
            title = "Fang-Effekte",
            highlights = listOf(
                "⭐ Zwölf Fang-Effekte, von Sternen bis " +
                    "zur echten Bomben-Explosion."
            )
        )
    )

    /** Entry for a version, or null if not listed. */
    fun entryFor(version: String): ReleaseLogEntry? =
        entries.firstOrNull { it.version == version }

    /** Newest entry is the running version's entry. */
    fun isCurrent(entry: ReleaseLogEntry): Boolean =
        entry.version == AppVersion.NAME
}
