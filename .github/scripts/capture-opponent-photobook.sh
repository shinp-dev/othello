#!/usr/bin/env bash
set -euo pipefail

mkdir -p screenshots
for width in 320 360 390; do
  adb shell wm size "${width}x800"
  adb shell wm density 160
  adb shell am force-stop com.shinpstudio.chanriva || true
  ./gradlew :app:connectedDebugAndroidTest \
    -Pandroid.testInstrumentationRunnerArguments.class=com.example.othello.OpponentPhotobookScreenshotTest \
    -Pandroid.testInstrumentationRunnerArguments.captureWidth="$width"
  adb pull \
    "/sdcard/Download/ChanrivaPreviews/opponent-photobook-${width}dp.png" \
    "screenshots/opponent-photobook-${width}dp.png"
  test -s "screenshots/opponent-photobook-${width}dp.png"
  echo "Captured OpponentPhotobook screenshot at ${width}dp: screenshots/opponent-photobook-${width}dp.png"
done

echo "Verified all OpponentPhotobook screenshot widths: 320dp, 360dp, 390dp"

# Check direct player selection and the missing-player fallback.
./gradlew :app:connectedDebugAndroidTest \
  -Pandroid.testInstrumentationRunnerArguments.class=com.example.othello.OpponentPhotobookEntryUiTest

# Keep CI independent of the changing public catalog.
./gradlew :app:connectedDebugAndroidTest \
  -Pandroid.testInstrumentationRunnerArguments.class=com.example.othello.OpponentPackHomeUiTest
