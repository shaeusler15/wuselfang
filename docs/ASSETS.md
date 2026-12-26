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
