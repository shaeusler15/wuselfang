#!/usr/bin/env bash
# Gleicher Qualitäts-Check wie CI (ohne Emulator/Release).
set -euo pipefail
cd "$(dirname "$0")/.."

if [ -x ./gradlew ]; then
  GRADLE=./gradlew
elif command -v gradle >/dev/null 2>&1; then
  GRADLE=gradle
else
  echo "Kein Gradle gefunden. Einmalig Wrapper erzeugen:"
  echo "  gradle wrapper --gradle-version 8.14.3"
  exit 1
fi

"$GRADLE" :app:lintDebug :app:testDebugUnitTest \
  :app:createDebugUnitTestCoverageReport :app:assembleDebug

if command -v trivy >/dev/null 2>&1; then
  trivy fs --scanners vuln,secret,misconfig \
    --severity HIGH,CRITICAL --exit-code 1 .
else
  echo "Hinweis: Trivy lokal nicht installiert, Scan läuft in CI."
fi
