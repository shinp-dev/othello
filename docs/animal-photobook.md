# Animal photobook

The Standard-mode animal catalog uses the stable `animal` pack and its existing opponent IDs, unlocks, match progression and AI strengths. A photo page is presentation-only: selecting a photo never changes the player selected for a match.

Offline assets:

- `app/src/main/res/drawable-nodpi/animal_gallery_<id>_<1..3>.webp`
- `app/src/main/res/drawable-nodpi/animal_companion_<id>.webp`

For the Android resource name replace hyphens in the player ID with underscores. Companion WebPs have transparent backgrounds; their fixed lane above the board always clips the image during the hide/peek cycle. An unavailable resource falls back to artwork already installed with the opponent pack.

The optional independently versioned CMS manifest is `opponents/photobook/animals.json` of `shinp-dev/chanriva-content`. It leaves the pack-cover manifest unchanged:

```json
{
  "schemaVersion": 1,
  "players": {
    "chick": [
      "https://raw.githubusercontent.com/shinp-dev/chanriva-content/main/opponents/photobook/animals/chick-window-v1.webp",
      "https://raw.githubusercontent.com/shinp-dev/chanriva-content/main/opponents/photobook/animals/chick-table-v1.webp"
    ]
  }
}
```

A player may list up to eight ordered, unique photos. Use a versioned file name starting with the exact opponent ID. The app rejects off-origin, unversioned, cross-opponent, oversized, and non-WebP assets. Missing manifests and download failures keep the matching local photos visible. Locked opponents retain their existing unlock prerequisites.

The starter gallery includes three generated photographs for each of the eight existing animals: a portrait, play at the board, and the evening scene. The home chapter photos and the seated transparent companion art were generated for this app. The photographs are fictional, not documentary records.
