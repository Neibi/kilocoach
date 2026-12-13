#!/usr/bin/env bash
# Stellt die Sandbox-Build-Umgebung wieder her, wenn der Container neu erstellt wurde
# (docker compose down/up). Dabei geht alles in der Container-Schicht verloren, auch die
# SDK-Pakete unter /opt/android-sdk. Im Image sind nur die cmdline-tools enthalten.
# Das Skript ist idempotent: Fehlt nichts, endet es sofort. scripts/gradle.sh ruft es vor jedem
# Build auf, man muss es also nie von Hand starten.
# Die compileSdk-Version wird aus build-logic gelesen, damit ein späteres SDK-Upgrade hier
# nichts nachziehen muss. build-tools 36.0.0 ist die Standardversion von AGP.
set -euo pipefail

root="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
sdk=/opt/android-sdk
sdkmanager="$sdk/cmdline-tools/latest/bin/sdkmanager"

api=$(grep -oP 'COMPILE_SDK\s*=\s*\K[0-9]+' "$root/build-logic/convention/src/main/kotlin/KilocoachBuild.kt")
packages=("platforms;android-$api.0" "build-tools;36.0.0" "platform-tools")

missing=()
for p in "${packages[@]}"; do
    [ -d "$sdk/${p//;//}" ] || missing+=("$p")
done
[ ${#missing[@]} -eq 0 ] && exit 0

echo "Sandbox-Setup: fehlende SDK-Pakete werden installiert: ${missing[*]}" >&2
if [ ! -x "$sdkmanager" ]; then
    echo "FEHLER: $sdkmanager fehlt, das Image muss neu gebaut werden." >&2
    exit 1
fi
yes | "$sdkmanager" --sdk_root="$sdk" --licenses > /dev/null 2>&1 || true
"$sdkmanager" --sdk_root="$sdk" "${missing[@]}" > "$HOME/sandbox-setup.log" 2>&1 \
    || { echo "FEHLER: sdkmanager fehlgeschlagen, siehe $HOME/sandbox-setup.log" >&2; exit 1; }
echo "Sandbox-Setup: fertig." >&2
