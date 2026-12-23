# Wuselfang auf iOS – Beratung (Stand 2026-12-23)

## Ausgangslage

Eine IPA-Datei einfach per Link zu verschicken wie die Android-APK
geht auf iOS nicht: Jede App muss von Apple signiert bzw. über ein
Provisioning-Profil freigegeben sein. Ohne Apple Developer Program
gibt es keinen praktikablen Weg, Wuselfang an andere iPhones zu
verteilen.

## Optionen

| Option | Aufwand (Schätzung) | Pflege | Hinweise |
|---|---|---|---|
| Nativ Swift neu schreiben | 15–25 Tage | doppelt (Android + iOS) | Beste iOS-Qualität, aber jede Funktion zweimal |
| KMP (Kotlin Multiplatform) Core + SwiftUI | 12–20 Tage | Logik einmal, UI zweimal | Guter Mittelweg, SwiftUI muss gelernt/gepflegt werden |
| **KMP + Compose Multiplatform (Empfehlung)** | **7–12 Tage** | **fast alles einmal** | UI + Logik teilen, Cross-Play Android↔iOS über Bonjour `_wuselfang._tcp`, Local-Network-Permission auf iOS nötig |
| Web-Client vom Android-Host per QR | 5–9 Tage | eine Web-UI zusätzlich | iPhone kann nur beitreten, nicht hosten; HTTPS-PWA→LAN ist auf iOS blockiert (Mixed Content, kein mDNS im Browser) |

## Verteilung

- **App Store / TestFlight** brauchen das Apple Developer Program:
  **99 USD/Jahr**. TestFlight-Builds laufen nach **90 Tagen** ab,
  müssen also regelmäßig erneuert werden, bis die App im Store ist.
- **AltStore/SideStore:** 7-Tage-Refresh, für normale Nutzer zu
  fummelig – keine Empfehlung für Familien.
- **EU-Web-Distribution** (DMA): für eine Einzelperson praktisch
  unerreichbar (u. a. hohe Installations-Schwellen/Gebühren).
- Im App Store erscheint der **Klarname als Verkäufer**, wenn kein
  Firmenkonto genutzt wird.

## Empfehlung

1. **KMP + Compose Multiplatform**, erst TestFlight, dann App Store.
   Cross-Play mit Android bleibt erhalten (gleiches LAN-Protokoll,
   Bonjour-Discovery statt NSD).
2. Falls kein Developer-Programm gewünscht ist: **Web-QR-Client als
   Brücke** (Android hostet, iPhone tritt per Browser bei) – mit der
   Einschränkung „beitreten ja, hosten nein“.

## Nächste Schritte / Simons Entscheidungen

- [ ] Sind 99 USD/Jahr fürs Apple Developer Program ok?
- [ ] Muss ein iPhone auch **hosten** können, oder reicht Beitreten?
- [ ] Steht ein **Test-iPhone** zur Verfügung?
- [ ] Ist der **Klarname als Verkäufer** im App Store ok?

Erst wenn diese vier Punkte klar sind, lohnt sich ein Sprint-Plan.
Bis dahin bleibt iOS bewusst out of scope (siehe `docs/SPEC.md`).
