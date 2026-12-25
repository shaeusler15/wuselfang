# Sounds und Lizenzen (v0.13.0)

Wuselfang hat vier Soundpakete (Einstellungen → Ton &
Vibration, Antippen spielt eine Vorschau):

| Paket | Inhalt |
|---|---|
| 🎈 Echte Kinderstimmen (Standard) | Kurze echte Kinderaufnahmen für Fang, Jubel, Kichern, Hui, Wow, Yay; der Rest synthetisierte Kinderstimmen |
| 🗣️ Hui & Wow | Komplett synthetisierte Kinderstimmen (Formant-Synthese, keine Aufnahmen) |
| 🔊 Klassisch | Die bisherigen synthetisierten Sounds |
| 🐾 Tierisch | Miau, Wuff, Zwitschern, Quak (Synthese) |

Raum-Tauglichkeit: eigene Ereignisse klar, fremde leiser,
Rate-Limits pro Sound, keine Dauer-Sounds.

## Echte Aufnahmen: Quellen und Lizenz

Alle echten Clips stammen von Freesound und sind
**Creative Commons 0 (CC0)** – Kopieren, Ändern,
Verteilen und kommerzielle Nutzung ohne Erlaubnis und
ohne Namensnennung erlaubt. Die Clips wurden kurz
geschnitten (0,5–1,4 s), normalisiert, in Mono/16 kHz
als Ogg komprimiert (zusammen ca. 52 KB) und als
Base64 in `core/RealKidClips.kt` eingebettet.

| Clip in der App | Quelle (Freesound) | Autor | Lizenz | Schnitt |
|---|---|---|---|---|
| `kid_hui`, `kid_wow`, `kid_fang`, `kid_jubel`, `kid_hopp` | [Voice_Child_WowCelebration.wav](https://freesound.org/people/MrFossy/sounds/521900/) – „Celebratory sounds from a little kid!“ | MrFossy | CC0 | einzelne Ausrufe aus der 12,3-s-Aufnahme |
| `kid_hihihi`, `kid_lachen` | [Laugh Group of Children.wav](https://freesound.org/people/FunWithSound/sounds/416703/) – kleine Kindergruppe lacht/kichert im Raum | FunWithSound | CC0 | 2,0–3,4 s bzw. 3,4–4,6 s |
| `kid_yay` | [Baby Language - Yay.wav](https://freesound.org/people/FunWithSound/sounds/416696/) – Kleinkind sagt „yay!“ | FunWithSound | CC0 | 0,35–1,12 s, normalisiert |

Geprüft am 2026-12-25 auf den Freesound-Seiten
(CC0-Angabe je Sound). Openverse wurde ebenfalls
geprüft; die API war rate-limitiert (HTTP 429), die
Freesound-CC0-Funde oben waren ausreichend und eindeutig.

## Synthetisierte Sounds

Alle anderen Sounds (Hui & Wow, Klassisch, Tierisch,
Menü-Musik) sind im Code synthetisiert
(`core/Sounds.kt`, `core/SoundPacks.kt`,
Formant-Renderer in `ui/FeedbackPlayer.kt`) – keine
Audio-Dateien, keine fremden Rechte.

## Weicher + enthusiastischer (v0.16.1)

Simons Feedback: Alle Töne hatten etwas Aggressives
(z. B. Futter sammeln), Kinderstimmen sollten
enthusiastischer sein. Überarbeitet, ohne neue Clips
(gleiche CC0-Quellen wie oben):

- Synthese: 30-ms-Raised-Cosine-Attack, sanfteres
  Ausklingen + Release-Fade, warmer Tiefpass, weniger
  Obertöne bei Stimmen, weicheres Rauschen, Master
  leiser, max. 4 Sounds gleichzeitig, längere
  Rate-Limits. Naschen in allen Paketen tiefer,
  leiser, länger und seltener.
- Synthetisierte Kinderstimmen: größere
  Tonhöhen-Bögen (Hui/Wow/Juhu steigen weiter) =
  mehr Begeisterung, durch die weiche Hüllkurve
  trotzdem nicht schrill.
- Echte Clips neu bearbeitet: enger geschnitten,
  warm gefiltert (Höhen sanft abgesenkt), leicht
  komprimiert, lauter normalisiert (RMS ca. 5 dB
  höher, Peaks limitiert), weiche Fades.
