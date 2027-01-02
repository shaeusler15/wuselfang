package com.github.shaeusler15.wuselfang.core

/**
 * Selectable room backgrounds (v0.24.0, Simon): the old
 * landscape themes (sunset, mountains, desert, meadow)
 * are gone. Every background is now a cozy room variant
 * for a target group, each with a real window showing
 * the seasonal atmosphere. The children's room keeps
 * Simon's approved panorama picture; the other rooms are
 * drawn on canvas (ui/RoomVariants.kt), no foreign
 * assets. The winter-morning room (v0.25.0) is a
 * second painted panorama. Pure logic for tests;
 * drawing lives in ui/.
 */
enum class BackgroundTheme(val emoji: String, val label: String) {
    CHILDREN("🧸", "Kinderzimmer"),
    TEEN_BOY("🎸", "Jugendzimmer Jungs"),
    TEEN_GIRL("🌸", "Jugendzimmer Mädchen"),
    ADULTS("🛋️", "Wohnzimmer"),
    GRANDPARENTS("🧶", "Großeltern"),
    GAMER("🎮", "Gamer-Zimmer"),
    NATURE("🌿", "Naturzimmer"),
    BABY("🍼", "Babyzimmer"),
    COOL("😎", "Cool & neutral"),
    WINTER_MORNING("❄️", "Wintermorgen"),
    EASTER("🐣", "Ostern"),
    CHRISTMAS("🎄", "Weihnachten");

    companion object {
        /** Default is the children's room panorama. */
        val DEFAULT = CHILDREN

        /**
         * Stored value to theme, including the v0.24.0
         * migration: the removed landscape themes land in
         * the closest room variant instead of resetting,
         * and the old ROOMS choice becomes the children's
         * room it always showed.
         */
        fun fromStored(name: String?): BackgroundTheme =
            when (name) {
                "ROOMS" -> CHILDREN
                "SUNSET" -> ADULTS
                "MOUNTAINS" -> COOL
                "DESERT" -> GRANDPARENTS
                "MEADOW" -> NATURE
                else -> entries.firstOrNull { it.name == name }
                    ?: DEFAULT
            }
    }
}

/**
 * Background choice plus animation switch (default on).
 * Animation only runs in the foreground and is strongly
 * reduced in game (the arena stays the focus).
 */
data class BackgroundSettings(
    val theme: BackgroundTheme = BackgroundTheme.DEFAULT,
    val animated: Boolean = true,
    /** Event rooms switch on in season (opt-out). */
    val autoEventRooms: Boolean = true
) {
    /**
     * Theme actually shown: with auto event rooms on,
     * Easter/Christmas rooms take over in their season
     * (same windows as the window decoration); manual
     * choice stays stored and returns afterwards.
     * Turning the switch off is the opt-out.
     */
    fun effectiveTheme(
        holiday: SeasonalHoliday
    ): BackgroundTheme = if (!autoEventRooms) {
        theme
    } else {
        when (holiday) {
            SeasonalHoliday.EASTER -> BackgroundTheme.EASTER
            SeasonalHoliday.CHRISTMAS ->
                BackgroundTheme.CHRISTMAS
            SeasonalHoliday.NONE -> theme
        }
    }

    companion object {
        fun fromStored(
            themeName: String?,
            animated: Boolean,
            autoEventRooms: Boolean = true
        ): BackgroundSettings = BackgroundSettings(
            theme = BackgroundTheme.fromStored(themeName),
            animated = animated,
            autoEventRooms = autoEventRooms
        )
    }
}

/**
 * Die Räume des Räume-Hintergrunds (v0.14.0): Home ist
 * die gemütliche Bühne für die Figur, Figur die Ankleide
 * mit Spiegel, Album das Sammelzimmer mit Regal und
 * Albumtisch, Optionen die Werkstatt/Schaltzentrale.
 * Spiel-Einstellungen und Elternbereich gehören zur
 * Werkstatt, Lobby/Spiel bleiben ruhig auf der Bühne.
 */
enum class RoomKind {
    STAGE, DRESSING, COLLECTION, WORKSHOP;

    companion object {
        /** Raum zu einem Tab (Durchschalten = Raum betreten). */
        fun forTab(tab: MainTab): RoomKind = when (tab) {
            MainTab.HOME -> STAGE
            MainTab.FIGURE -> DRESSING
            MainTab.ALBUM -> COLLECTION
            MainTab.SETTINGS -> WORKSHOP
        }
    }
}

/**
 * Parallax des Kinderzimmer-Panoramas (v0.17.0, Simon):
 * Beim Swipen zwischen Tabs verschiebt sich der
 * Hintergrund nur 75 % der Strecke des Inhalts
 * (Dreiviertel-Kameraschwenk) – der Raum wirkt tiefer,
 * die Bereiche desselben Zimmers gleiten ruhiger vorbei
 * als die Karten. Reine Funktion, per Test geprüft;
 * gezeichnet wird in ui/AppBackground.kt.
 */
object RoomParallax {
    /** Hintergrund-Strecke relativ zur Inhalts-Strecke. */
    const val FACTOR = 0.75f

    /**
     * Hintergrund-Position (in Seiten) zur Inhalts-Position
     * des Pagers (0..3, inkl. Zwischenständen beim Wischen).
     */
    fun offsetForPage(pagePosition: Float): Float =
        pagePosition.coerceIn(0f, 3f) * FACTOR

    /**
     * X-Offset eines Raum-Bereichs in Pixeln: Bereich
     * [index] liegt bei index * Breite im Panorama, die
     * Kamera steht bei offsetForPage(pagePosition) * Breite.
     */
    fun roomOffsetPx(
        index: Int, pagePosition: Float, widthPx: Float
    ): Float = (index - offsetForPage(pagePosition)) * widthPx
}

/** Ausschnitt des Kinderzimmer-Assets (Anteile 0..1). */
data class RoomAssetCrop(
    val left: Float,
    val top: Float,
    val width: Float,
    val height: Float
)

/**
 * Kamera-Ausschnitt über das Kinderzimmer-Panorama
 * (v0.17.0, von Simon freigegebenes Panorama-Bild,
 * siehe docs/ASSETS.md): EIN Raum aus oberer Ecke
 * schräg nach unten, vier Bereiche links nach rechts –
 * Home Bett/Fenster, Wusel Schrank/Spiegel/Stuhl,
 * Album Bücherregal/Kuschelkissen, Optionen
 * Spielkonsole/Zahnräder. Die Tabs fahren als ruhiger
 * Schwenk durchs Panorama; der Fortschritt folgt dem
 * Parallax-Faktor ([RoomParallax.offsetForPage],
 * 75 % der Inhalts-Strecke), normiert auf den
 * Bild-Ausschnitt. Hochformat zeigt eine schmale
 * Scheibe in voller Höhe (Girlande bis Boden), quer/
 * Foldable entsprechend mehr vom Raum.
 */
object RoomAssetCamera {
    /** Seitenverhältnis des Panorama-Assets (2048x973). */
    const val IMAGE_ASPECT = 2048f / 973f

    fun cropForPage(
        pagePosition: Float,
        viewportAspect: Float,
        imageAspect: Float = IMAGE_ASPECT
    ): RoomAssetCrop {
        val aspect = viewportAspect.coerceAtLeast(0.1f)
        // Hochformat: volle Bildhöhe, schmale Scheibe je
        // Bereich. Tablet leicht zoomen, damit der
        // Schwenk Bereiche trennt statt alles zu zeigen.
        val zoom = when {
            aspect < 0.75f -> 1.0f
            aspect < 1.3f -> 1.12f
            else -> 1.0f
        }
        val width = (aspect / imageAspect / zoom).coerceIn(0.1f, 1f)
        val height = (imageAspect / aspect / zoom).coerceIn(0.1f, 1f)
        val progress = RoomParallax.offsetForPage(pagePosition) /
            RoomParallax.offsetForPage(3f)
        return RoomAssetCrop(
            left = (1f - width) * progress,
            top = (1f - height) * 0.35f,
            width = width,
            height = height
        )
    }
}
