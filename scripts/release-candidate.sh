#!/usr/bin/env bash
# Reproduce and record artifact identity. Nothing in this script publishes anything.
set -euo pipefail
cd "$(dirname "$0")/.."
mode=${1:-unsigned}
[[ "$mode" = unsigned || "$mode" = signed ]] || { echo 'Usage: release-candidate.sh [unsigned|signed]' >&2; exit 2; }
command -v pwsh >/dev/null
command -v python3 >/dev/null
test -n "${ANDROID_HOME:-${ANDROID_SDK_ROOT:-}}"
commit=$(git rev-parse --verify HEAD)
clean_tree() {
    [[ "$(git rev-parse HEAD)" = "$commit" && -z "$(git status --porcelain --untracked-files=normal)" ]] ||
        { echo 'Release requires a clean, unchanged Git checkout.' >&2; exit 1; }
}
clean_tree
tasks=(test lint :app:assembleDebug :app:assembleDebugAndroidTest :app:assembleRelease :app:bundleRelease)
apk=app/build/outputs/apk/release/app-release-unsigned.apk
if [[ "$mode" = signed ]]; then
    tasks+=(:app:verifyPlayReleaseSigning)
    apk=app/build/outputs/apk/release/app-release.apk
elif env | grep '^CHANRIVA_UPLOAD_' >/dev/null; then
    echo 'Unset upload credentials before building an unsigned candidate.' >&2
    exit 2
fi
aab=app/build/outputs/bundle/release/app-release.aab
./gradlew "${tasks[@]}" --console=plain
pwsh -NoProfile -File scripts/check-boundaries.ps1
pwsh -NoProfile -File scripts/check-release-contents.ps1 -ArtifactPath "$apk"
pwsh -NoProfile -File scripts/check-release-contents.ps1 -ArtifactPath "$aab"
clean_tree
python3 scripts/record-release.py "$commit" "$mode" "$apk" "$aab"
