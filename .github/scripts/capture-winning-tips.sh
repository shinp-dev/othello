#!/usr/bin/env bash
set -euo pipefail

mkdir -p screenshots
for width in 320 360 390; do
  adb shell wm size "${width}x800"
  adb shell wm density 160
  adb shell am force-stop com.shinpstudio.chanriva || true
  ./gradlew :app:connectedDebugAndroidTest \
    -Pandroid.testInstrumentationRunnerArguments.class=com.example.othello.WinningTipsScreenshotTest \
    -Pandroid.testInstrumentationRunnerArguments.captureWidth="${width}"
  adb pull \
    "/sdcard/Download/ChanrivaPreviews/winning-tips-${width}dp.png" \
    "screenshots/winning-tips-${width}dp.png"
  for variant in detail mobility corner; do
    adb pull \
      "/sdcard/Download/ChanrivaPreviews/winning-tip-${variant}-${width}dp.png" \
      "screenshots/winning-tip-${variant}-${width}dp.png"
    test -s "screenshots/winning-tip-${variant}-${width}dp.png"
    size_bytes=$(stat -c %s "screenshots/winning-tip-${variant}-${width}dp.png")
    test "${size_bytes}" -gt 20000 || {
      echo "Detail screenshot (${variant}, ${width}dp) is too small to contain the rendered screen: ${size_bytes} bytes"
      exit 1
    }
  done
  test -s "screenshots/winning-tips-${width}dp.png"
  echo "Captured WinningTipsRoute at ${width}dp: screenshots/winning-tips-${width}dp.png"
done

echo "Verified winning tips screens at 320dp, 360dp, and 390dp"
