#!/usr/bin/env bash
# Android 13 API 33 smoke checks: ensure both standalone Yuno variants
# install, cold-start, remain alive, and provide a screenshot + log for QA.
set -euo pipefail

mkdir -p smoke-results
adb wait-for-device
adb shell settings put global window_animation_scale 0 || true
adb shell settings put global transition_animation_scale 0 || true
adb shell settings put global animator_duration_scale 0 || true

failures=0
for flavor in glassSakuga originalSakuga; do
  if [[ "$flavor" == "glassSakuga" ]]; then
    pkg="com.yuno.glass.sakuga"
  else
    pkg="com.yuno.original.sakuga"
  fi
  apk="app/build/outputs/apk/${flavor}/debug/app-${flavor}-debug.apk"
  out="smoke-results/${flavor}"
  mkdir -p "$out"

  echo "== Smoke test: $flavor ($pkg) =="
  test -s "$apk"
  adb install -r "$apk" | tee "$out/install.txt"
  adb shell am force-stop "$pkg" || true
  adb logcat -c

  adb shell am start -W -n "$pkg/com.yuno.MainActivity" | tee "$out/launch.txt"
  sleep 12

  pid="$(adb shell pidof "$pkg" | tr -d '\r' || true)"
  adb logcat -d -v threadtime > "$out/logcat.txt"
  adb exec-out screencap -p > "$out/home.png" || true

  if [[ -z "$pid" ]]; then
    echo "FAIL: $pkg closed after launch (possibly before showing a screen)."
    tail -n 250 "$out/logcat.txt"
    failures=$((failures+1))
  elif grep -E "FATAL EXCEPTION|Process: ${pkg}," "$out/logcat.txt" > "$out/fatal-hits.txt"; then
    echo "FAIL: runtime crash during $pkg launch."
    cat "$out/fatal-hits.txt"
    failures=$((failures+1))
  else
    echo "PASS: $pkg running, PID $pid"
    echo "PASS pid=$pid package=$pkg" > "$out/result.txt"
  fi
  adb shell am force-stop "$pkg" || true
done

if [[ "$failures" -gt 0 ]]; then
  echo "$failures variant(s) failed Android 13 startup smoke test."
  exit 1
fi
echo "PASS: Both Yuno variants cold-launched successfully on Android 13."
