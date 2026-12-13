#!/usr/bin/env bash
# Gradle-Aufruf für die Sandbox (D-2): immer statt ./gradlew verwenden. Setzt den SDK-Pfad,
# legt Project-Cache, Kotlin-Daten und alle Build-Verzeichnisse (per scripts/sandbox-init.gradle.kts,
# auch für build-logic) unter $HOME/kilocoach-build ab; im Repo entstehen so weder build/ noch
# .gradle/ noch .kotlin/. Nichts davon steht in gradle.properties, damit Android Studio unter
# Windows unbeeinflusst bleibt.
#
# sdk.dir-Problem: local.properties enthält einen Windows-Pfad (sdk.dir=C\:\\Users\\...) und darf
# nicht geändert werden. Experiment (AGP 9.5.3, Kopie des Projekts mit unveränderter local.properties,
# ANDROID_HOME=/opt/android-sdk): AGP verwirft den ungültigen Windows-Pfad und fällt auf ANDROID_HOME
# zurück, der Build fand das SDK und lief weiter. Daher genügt hier die Umgebungsvariable; weder
# Init-Script-Property noch Overlay-Verzeichnis mit Symlinks sind nötig.
#
# Configuration Cache: gradle.properties schaltet ihn für Android Studio ein. Hier wird er mit
# --no-configuration-cache abgeschaltet, weil Gradle seinen Bericht fest nach <Repo>/build/reports/
# schreibt (die Verlegung der Build-Verzeichnisse greift dafür nicht) und so Artefakte im Repo entstünden.
set -euo pipefail

root="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
out="$HOME/kilocoach-build"
mkdir -p "$out"

export ANDROID_HOME=/opt/android-sdk
export ANDROID_SDK_ROOT=/opt/android-sdk

# Nach compose down/up fehlen die SDK-Pakete; das Setup installiert sie dann nach (sonst no-op).
"$root/scripts/sandbox-setup.sh"

cd "$root"
exec ./gradlew \
    --project-cache-dir "$out/.project-cache" \
    -I "$root/scripts/sandbox-init.gradle.kts" \
    -Pkotlin.project.persistent.dir="$out/.kotlin" \
    --no-configuration-cache \
    "$@"
