# Release veröffentlichen

Releases werden von GitHub Actions gebaut, mit einem festen Release-Key
signiert und als `wuselfang.apk` (fester Name) plus
`wuselfang-<version>.apk` (Versionsname) an ein GitHub Release gehängt.
Dadurch bleibt der Download-Link in der README immer gleich:

`https://github.com/shaeusler15/wuselfang/releases/latest/download/wuselfang.apk`

## Neues Release

1. In `app/build.gradle.kts` `versionCode` um 1 erhöhen und `versionName`
   anpassen (z. B. `0.6.0`).
2. Änderung auf `main` pushen.
3. Entweder einen Tag `v0.6.0` pushen oder den Workflow **Android Build**
   manuell starten und als Version `v0.6.0` eingeben.
4. Der Workflow baut die signierte Release-APK und veröffentlicht sie
   automatisch als GitHub Release.

## Signing

Die Release-APK wird nur signiert, wenn diese GitHub-Actions-Secrets
gesetzt sind:

- `RELEASE_KEYSTORE_BASE64` – der Keystore (PKCS12) als Base64
- `RELEASE_KEYSTORE_PASSWORD` – das Keystore-Passwort

Der Key-Alias ist fest `wuselfang`; Key- und Keystore-Passwort sind
identisch.

> **Wichtig:** Der Keystore darf niemals ins Repository committet werden
> und muss zusätzlich sicher gesichert sein. Geht er verloren, lassen
> sich keine Updates mehr veröffentlichen, die sich über die installierte
> App installieren lassen – Nutzer müssten dann deinstallieren und neu
> installieren.
