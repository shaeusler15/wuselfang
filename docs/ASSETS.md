# Assets – Herkunft und Lizenz

## Kinderzimmer-Panorama (`res/drawable-nodpi/kinderzimmer.webp`)

- **Was:** Hintergrundbild für den Räume-Hintergrund
  („Kinderzimmer“): ein gemütliches Kinderzimmer aus
  oberer Raumecke schräg nach unten, vier Bereiche
  links nach rechts (Bett/Fenster, Schrank/Spiegel,
  Bücherregal, Spielkonsole). Die Tabs fahren als
  Parallax-Schwenk (75 %) durch das Panorama
  (`core/Background.kt`, `RoomAssetCamera`).
- **Herkunft:** KI-generiertes Konzeptbild, für Simon
  erstellt und von ihm am 2026-12-25 ausdrücklich
  freigegeben („Super ja so umsetzen“). Keine fremden
  Assets, keine Stock-Fotos, keine Marken/Logos im Bild.
- **Original:** `media-generation-very-wide-panoramic-
  mobile-app-0-9ef4bb5e-ea16-4d1c-baf1-ee70b585f398.webp`
  (2288×1088, ~634 KB) aus Simons Imagine-Medien.
- **Eingebettet:** auf 2048×973 verkleinert und als
  WebP (Qualität 72) neu komprimiert, ~146 KB –
  APK-freundlich, Crop-Slices je Tab bleiben scharf.
- **Lizenz:** Verwendung in Wuselfang (MIT-Projekt) vom
  Ersteller/Auftraggeber Simon freigegeben. Das Bild
  ist Teil des Projekts; bei Weitergabe des Repos gilt
  dieselbe Freigabe für dieses Asset.
- **Fallback:** Lädt das Asset technisch nicht, zeichnet
  `ui/AppBackground.kt` den bisherigen Canvas-Raum –
  nur als Notfall, nicht als Design-Alternative.

## Wintermorgen (`res/drawable-nodpi/wintermorgen.webp`)

- **Was:** Hintergrundbild für die Raum-Variante
  „Wintermorgen“ (v0.25.0): gemütliches Zimmer am
  Wintermorgen, großes Fenster mit verschneitem Dorf
  im Sonnenaufgang, drei Wusel und eine Meise auf der
  Fensterbank. Tabs fahren als 75-%-Parallax-Schwenk
  über das Bild; Jahreszeiten-Wetter und Glasscheibe
  liegen als Overlay auf dem gemalten Fenster
  (`WINTER_MORNING_WINDOW` in `ui/SeasonalOverlay.kt`).
- **Herkunft:** KI-generiertes Neujahrsbild, für Simon
  erstellt (`workspace/proactivity/2027-01-01-neujahr/`,
  Original 1792×1344, ~628 KB). Keine fremden Assets,
  keine Stock-Fotos, keine Marken/Logos im Bild.
- **Eingebettet:** Der Schriftzug „Frohes neues Jahr,
  Simon 2027“ unten im Original wurde weggeschnitten
  (Crop auf die oberen 1792×1050), als WebP
  (Qualität 72) neu komprimiert, ~123 KB.
- **Lizenz:** Verwendung in Wuselfang (MIT-Projekt) vom
  Ersteller/Auftraggeber Simon freigegeben, wie beim
  Kinderzimmer-Panorama.
- **Fallback:** Lädt das Asset technisch nicht, zeichnet
  `ui/RoomVariants.kt` einen Canvas-Raum in passender
  Palette – nur als Notfall.
- **Upload:** Binärdatei, geht nicht über den
  Text-Snapshot-Push; vor dem Push per
  GitHub-Weboberfläche nach
  `app/src/main/res/drawable-nodpi/wintermorgen.webp`
  hochladen (siehe
  `wuselfang-v0.25.0-browser-upload/README.md`).

## Ostern / Weihnachten (Event-Räume, v0.25.1)

- **Was:** `ostern.webp` / `weihnachten.webp` in
  `res/drawable-nodpi/`: finales Panorama wie
  Kinderzimmer mit fest im Bild integrierten
  Tab-Bereichen (Home Bett/Kuschelecke, Wusel
  Schrank/Spiegel, Album Regal, Optionen
  Werkstatt/Werkzeug mit Werkbank, Hebeln,
  Zahnrädern) und großem Fenster in der Mitte
  (Frühlingsdorf bzw. verschneites Lichterdorf).
  Kein Canvas-Bereichs-Overlay mehr. Parallax
  75 %, Karten 55/96. Fenster-Leben nur dezent/
  foto-nah über dem gemalten Draußen: Glasscheibe,
  Wetter, ferne weiche Vogelsilhouetten,
  Wolkenlicht und warmes Lichtatmen
  (`EASTER_WINDOW` / `CHRISTMAS_WINDOW`,
  `drawPaintedWindowLife` in
  `ui/SeasonalOverlay.kt`), keine Cartoon-Szene.
- **Herkunft:** KI-generiert für Simon, von ihm
  2027-01-02 freigegeben, Originale 2320×1088 in
  `workspace/imagine_media/`
  (`...keep-integrat-0-6763fb0d...` Ostern,
  `...keep-integrat-0-2a5b3b19...` Weihnachten).
  Keine fremden Assets/Marken.
- **Eingebettet:** 2048×960, WebP Qualität 78,
  ~255/317 KB.
- **Lizenz/Upload:** wie Wintermorgen; Binärdateien
  vor dem Snapshot-Push per GitHub-Weboberfläche
  hochladen.
