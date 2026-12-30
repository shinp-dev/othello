# Audio provenance

## Opponent audio

The files matching `app/src/main/res/raw/opponent_*.ogg` do **not** contain third-party samples or downloaded sound effects.
They were synthesized specifically for Chanriva from deterministic mathematical waveforms by `tools/generate_opponent_audio.py` and encoded to OGG/Vorbis for app bundling.

The project dedicates these generated opponent audio assets to **Creative Commons Zero (CC0) 1.0 Universal**:

- License: https://creativecommons.org/publicdomain/zero/1.0/
- Attribution is not required, although preserving this provenance file is recommended.

Current generated assets:

| File | Purpose |
| --- | --- |
| `opponent_stone_place.ogg` | Disc placement |
| `opponent_appear.ogg` | Opponent entrance |
| `opponent_heartbeat.ogg` | Tension heartbeat; playback rate/volume varies by tension level |
| `opponent_human_win.ogg` | Normal player win |
| `opponent_human_loss.ogg` | Player loss |
| `opponent_draw.ogg` | Draw |
| `opponent_first_clear.ogg` | First win against an opponent |
| `opponent_pack_complete.ogg` | Pack completion |

## Reproduction

Generate WAV masters only:

```bash
python tools/generate_opponent_audio.py
```

Generate WAV masters and the Android OGG files when `ffmpeg` with `libvorbis` is available:

```bash
python tools/generate_opponent_audio.py \
  --wav-dir build/opponent-audio-wav \
  --ogg-dir app/src/main/res/raw
```

The synthesis is deterministic. OGG bytes may differ between encoder/library versions even when the audible source is the same.

## Future third-party audio

If third-party audio is introduced later, record at minimum the file name, creator, original source URL, acquisition date, license, and any attribution requirements here before bundling it in a release.
