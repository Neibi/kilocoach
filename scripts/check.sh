#!/usr/bin/env bash
# Gesamtprüfung in der Sandbox (D-2): assembleDebug, testDebugUnitTest, :core-domain:test, lintDebug.
# Das Voll-Log liegt in $HOME/kilocoach-build/last-check.log; auf stdout erscheinen nur OK/FEHLER,
# eine kurze Zusammenfassung und die Fehlerzeilen (FAILED, "e: " mit Datei:Zeile, "error:", Lint).
# Der Exit-Code ist der des Gradle-Builds (pipefail bzw. gespeichert, nichts wird verschluckt).
set -uo pipefail

here="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
root="$(dirname "$here")"
log="$HOME/kilocoach-build/last-check.log"
mkdir -p "$(dirname "$log")"

start=$SECONDS
"$here/gradle.sh" assembleDebug testDebugUnitTest :core-domain:test lintDebug --continue \
    --console=plain > "$log" 2>&1
code=$?
secs=$((SECONDS - start))

executed=$(grep -c '^> Task .*' "$log" || true)
failed_tasks=$(grep -c '^> Task .* FAILED' "$log" || true)

if [ "$code" -eq 0 ]; then
    echo "OK (${secs}s, Exit 0): ${executed} Tasks, Log: $log"
else
    echo "FEHLER (${secs}s, Exit ${code}): ${executed} Tasks, ${failed_tasks} fehlgeschlagen, Log: $log"
    grep -E '^e: |error:|^> Task .* FAILED$|^Lint found|: Error:|^\s+[A-Za-z]+Test.* FAILED$| FAILED$' "$log" \
        | sed "s#file://$root/##" | awk '!seen[$0]++' | head -n 15 || true
fi
exit "$code"
