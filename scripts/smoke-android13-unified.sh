#!/usr/bin/env bash
set -euo pipefail
mkdir -p smoke-results
pkg="com.yuno.sakuga"
apk="app/build/outputs/apk/debug/app-debug.apk"
test -s "$apk"
adb wait-for-device
# A live process is not enough: wait for Android to finish booting.
for i in $(seq 1 60); do
  [[ "$(adb shell getprop sys.boot_completed | tr -d '\r')" == 1 ]] && break
  sleep 5
done
[[ "$(adb shell getprop sys.boot_completed | tr -d '\r')" == 1 ]]
adb shell input keyevent KEYCODE_WAKEUP || true
adb shell wm dismiss-keyguard || true
adb install -r "$apk" | tee smoke-results/install.txt
adb shell am force-stop "$pkg" || true
adb logcat -c
adb shell am start -W -n "$pkg/com.yuno.MainActivity" | tee smoke-results/launch.txt
# Reject a launch that times out, even if the process remains alive.
if ! grep -Eq '^Status: ok' smoke-results/launch.txt; then
  adb logcat -d -v threadtime > smoke-results/logcat.txt || true
  adb exec-out screencap -p > smoke-results/home.png || true
  echo "FAIL: launch did not return Status: ok" | tee smoke-results/result.txt
  exit 1
fi
# Wait for a usable foreground window and accessible app navigation.
ready=0
for i in $(seq 1 15); do
  sleep 4
  adb shell dumpsys window windows > smoke-results/windows.txt || true
  adb shell dumpsys activity activities > smoke-results/activities.txt || true
  adb shell uiautomator dump /sdcard/yuno-ui.xml >/dev/null 2>&1 || continue
  adb pull /sdcard/yuno-ui.xml smoke-results/ui.xml >/dev/null 2>&1 || continue
  if grep -E 'mCurrentFocus.*com\.yuno\.sakuga/com\.yuno\.MainActivity' smoke-results/windows.txt >/dev/null &&
     grep -q 'package="com.yuno.sakuga"' smoke-results/ui.xml &&
     grep -Eq '(text|content-desc)="(Home|Library|Shorts|Subscriptions)"' smoke-results/ui.xml &&
     ! grep -Eiq "isn.t responding|Application Not Responding|has stopped|keeps stopping" smoke-results/ui.xml; then
    ready=1
    break
  fi
done
adb logcat -d -v threadtime > smoke-results/logcat.txt || true
adb exec-out screencap -p > smoke-results/home.png || true
pid="$(adb shell pidof "$pkg" | tr -d '\r' || true)"
if [[ "$ready" != 1 || -z "$pid" ]]; then
  echo "FAIL: Yuno foreground navigation was not verified" | tee smoke-results/result.txt
  exit 1
fi
if grep -E 'FATAL EXCEPTION|ANR in com\.yuno\.sakuga|ANR in com\.android\.systemui|Process: com\.yuno\.sakuga,' smoke-results/logcat.txt > smoke-results/fatal.txt; then
  cat smoke-results/fatal.txt
  echo "FAIL: fatal/ANR log detected" | tee smoke-results/result.txt
  exit 1
fi
printf 'PASS foreground navigation verified; pid=%s\n' "$pid" | tee smoke-results/result.txt
