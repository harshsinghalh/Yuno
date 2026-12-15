#!/usr/bin/env bash
set -euo pipefail
mkdir -p smoke-results
pkg="com.yuno.sakuga"
apk="app/build/outputs/apk/debug/app-debug.apk"
test -s "$apk"
adb wait-for-device
adb install -r "$apk" | tee smoke-results/install.txt
adb shell am force-stop "$pkg" || true
adb logcat -c
adb shell am start -W -n "$pkg/com.yuno.MainActivity" | tee smoke-results/launch.txt
sleep 15
pid="$(adb shell pidof "$pkg" | tr -d '\r' || true)"
adb logcat -d -v threadtime > smoke-results/logcat.txt
adb exec-out screencap -p > smoke-results/home.png || true
if [[ -z "$pid" ]]; then
  echo "FAIL: Yuno closed after cold launch"
  tail -n 200 smoke-results/logcat.txt
  exit 1
fi
if grep -E "FATAL EXCEPTION|Process: com.yuno.sakuga," smoke-results/logcat.txt > smoke-results/fatal.txt; then
  cat smoke-results/fatal.txt
  exit 1
fi
printf 'PASS pid=%s\n' "$pid" > smoke-results/result.txt
echo "PASS: Unified Yuno started successfully on Android 13"
