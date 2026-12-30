"""Record the exact checkout and bytes after the release checks have passed."""
import hashlib
import json
import subprocess
import sys
from pathlib import Path
from zipfile import ZipFile

commit, mode, apk_name, aab_name = sys.argv[1:]
apk, aab = Path(apk_name), Path(aab_name)
if subprocess.check_output(["git", "rev-parse", "HEAD"], text=True).strip() != commit:
    sys.exit("Commit changed while building")
metadata = json.loads(apk.with_name("output-metadata.json").read_text())
element, = metadata["elements"]
if (element["outputFile"] != apk.name or metadata["variantName"] != "release" or
        metadata["applicationId"] != "com.shinpstudio.chanriva"):
    sys.exit("Unexpected release package or variant")
identity, = Path("app/build/generated/source/buildConfig/release").rglob("BuildConfig.java")
config = identity.read_text()
for flag in (f'CHANRIVA_GIT_SHA = "{commit[:8]}";', "CHANRIVA_GIT_DIRTY = false;",
             f'VERSION_CODE = {element["versionCode"]};', f'VERSION_NAME = "{element["versionName"]}";'):
    if flag not in config:
        sys.exit("Build identity mismatch: " + flag)
with ZipFile(aab) as archive:
    signed = any(name.upper().startswith("META-INF/") and name.upper().endswith((".RSA", ".DSA", ".EC"))
                 for name in archive.namelist())
    if mode not in ("signed", "unsigned") or signed != (mode == "signed"):
        sys.exit("Unexpected AAB signing state")
artifacts = [apk, aab, Path("app/build/outputs/mapping/release/mapping.txt")]
manifest = dict(applicationId=metadata["applicationId"], versionCode=element["versionCode"],
                versionName=element["versionName"], gitCommit=commit, signing=mode,
                sha256={path.name: hashlib.sha256(path.read_bytes()).hexdigest() for path in artifacts})
out = Path("app/build/outputs") / f'release-{element["versionCode"]}-{commit[:8]}-{mode}.json'
out.write_text(json.dumps(manifest, indent=2) + "\n")
print(out)
