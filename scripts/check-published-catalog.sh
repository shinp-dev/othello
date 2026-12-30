#!/usr/bin/env bash
# Usage: scripts/check-published-catalog.sh [path/to/chanriva-content]
# Requires the content project's Pillow dependency and a configured Android build.
set -euo pipefail
cd "$(dirname "$0")/.."
content=${1:-${CHANRIVA_CONTENT_ROOT:-../chanriva-content}}
if [[ ! -d "$content" && $# == 0 && -z "${CHANRIVA_CONTENT_ROOT:-}" ]]; then
    python3 tools/check_opponent_baseline.py
    echo "Skipping published catalog replay; supply a local chanriva-content checkout."
    exit 0
fi
CHANRIVA_CONTENT_ROOT=$(cd "$content" && pwd -P)
export CHANRIVA_CONTENT_ROOT

python3 tools/check_opponent_baseline.py --content-root "$CHANRIVA_CONTENT_ROOT"
python3 - "$CHANRIVA_CONTENT_ROOT" <<'PY'
import hashlib
import json
from pathlib import Path
import sys
from zipfile import ZipFile
from PIL import Image

root = Path(sys.argv[1]) / "opponents"
catalog = json.loads((root / "index.json").read_text())
images = 0
players = set()
for descriptor in catalog["packs"]:
    filename = f'{descriptor["id"]}-v{descriptor["version"]}.zip'
    archive = root / "dist" / filename
    if archive.parent != root / "dist" or archive.stat().st_size != descriptor["sizeBytes"]:
        raise ValueError(f"Invalid path or length for {filename}")
    if hashlib.sha256(archive.read_bytes()).hexdigest() != descriptor["sha256"]:
        raise ValueError(f"SHA-256 mismatch for {filename}")
    with ZipFile(archive) as contents:
        manifest = json.loads(contents.read("manifest.json"))
        if (manifest["id"], manifest["version"]) != (descriptor["id"], descriptor["version"]):
            raise ValueError(f"Manifest identity mismatch for {filename}")
        for player in manifest["players"]:
            key = (manifest["id"], player["id"])
            if key in players:
                raise ValueError(f"Duplicate player {key}")
            players.add(key)
        for entry in contents.infolist():
            if entry.filename == "manifest.json":
                continue
            with contents.open(entry) as stream, Image.open(stream) as image:
                if (image.format not in ("PNG", "JPEG", "WEBP") or image.n_frames != 1
                        or min(image.size) < 1 or max(image.size) > 2048):
                    raise ValueError(f"Invalid image in {filename}: {entry.filename}")
                image.load()
                images += 1
print(f'Checked {len(catalog["packs"])} archives, {len(players)} unique players and decoded {images} images.')
PY

# Fixture files live outside the app module. Force this test to run even when
# Gradle has cached a prior run with no local content checkout.
./gradlew --offline :app:testDebugUnitTest --tests com.example.othello.opponents.catalog.PublishedCatalogTest --rerun
