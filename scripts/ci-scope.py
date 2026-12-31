"""Select checks for the PR merge commit. An explicit manual run checks everything."""
import os
import subprocess

manual = os.environ["GITHUB_EVENT_NAME"] == "workflow_dispatch"
# HEAD^1 is the base branch. Include both sides of moves between components.
paths = [] if manual else subprocess.check_output(
    ["git", "diff", "--name-only", "--no-renames", "-z", "HEAD^1", "HEAD"]
).decode(errors="surrogateescape").split("\0")


def changed(*prefixes):
    return any(path.startswith(prefixes) and not path.endswith("/README.md") for path in paths)


full = manual or changed(".github/workflows/ci.yml", "scripts/ci-scope.py")
release = full or changed(
    "scripts/release-candidate.sh", "scripts/record-release.py", "scripts/check-release-contents.ps1",
    "gradle", "app/proguard-rules.pro", "analysis/edax/src/main/cpp/", "third_party/",
) or any(path.endswith(".gradle.kts") for path in paths)
android = release or changed(
    "app/", "analysis/", "core/", "feature/", "scripts/check-boundaries.ps1", "tools/check_opponent_baseline.py",
)
admin = full or changed("cloudflare-admin/", "core/game/src/test/resources/research-validator-v1.properties")
people = full or changed("cloudflare-people-play/", "protocol/people-play/")
landing = full or changed("landing-page/")
db = full or changed("supabase/")
sql = db or changed("scripts/check-sql-security.ps1", ".github/workflows/research-batch.yml", "cloudflare-admin/src/index.ts")

for name, enabled in {
    "android": android, "release": release, "node": admin or people or landing,
    "admin": admin, "people": people, "landing": landing, "sql": sql, "db": db,
}.items():
    print(f"{name}={str(enabled).lower()}")
