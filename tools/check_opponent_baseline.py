"""Verify the APK baseline offline and compare matching immutable published releases."""
import argparse
import hashlib
import json
import zipfile
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("--content-root", type=Path)
    args = parser.parse_args()
    baseline = ROOT / "app/src/main/assets/opponents"
    index = json.loads((baseline / "index.json").read_text())
    published = {}
    if args.content_root:
        catalog = json.loads((args.content_root / "opponents/index.json").read_text())
        published = {item["id"]: item for item in catalog["packs"]}
    for descriptor in index["packs"]:
        pack_id, version = descriptor["id"], descriptor["version"]
        name = f"{pack_id}-v{version}.zip"
        archive = baseline / name
        raw = archive.read_bytes()
        if len(raw) != descriptor["sizeBytes"] or hashlib.sha256(raw).hexdigest() != descriptor["sha256"]:
            raise ValueError(f"Bundled archive size or hash mismatch for {name}")
        with zipfile.ZipFile(archive) as zip_file:
            manifest = json.loads(zip_file.read("manifest.json"))
            if manifest["id"] != pack_id or manifest["version"] != version:
                raise ValueError(f"Bundled manifest identity mismatch for {name}")

        # A newer catalog need not list or retain an old archive in this checkout.
        release = published.get(pack_id)
        if release and release["version"] < version:
            raise ValueError(f"Published version is older than the APK baseline for {pack_id}")
        if args.content_root:
            counterpart = args.content_root / "opponents/dist" / name
            if counterpart.exists() or (release and release["version"] == version):
                if raw != counterpart.read_bytes():
                    raise ValueError(f"Bundled and published bytes differ for {name}")
    print(f"Verified {len(index['packs'])} opponent baseline archives")


if __name__ == "__main__":
    main()
