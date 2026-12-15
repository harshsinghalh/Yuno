#!/usr/bin/env bash
set -euo pipefail
mkdir -p smoke-results
pkg="com.yuno.sakuga"
apk="dist/Yuno-Sakuga-Clean.apk"
test -s "$apk"
adb wait-for-device
for i in $(seq 1 60); do
  [[ "$(adb shell getprop sys.boot_completed | tr -d '\r')" == 1 ]] && break
  sleep 3
done
[[ "$(adb shell getprop sys.boot_completed | tr -d '\r')" == 1 ]]
adb shell input keyevent KEYCODE_WAKEUP || true
adb shell wm dismiss-keyguard || true
adb install -r "$apk" | tee smoke-results/install.txt
adb logcat -c
adb shell am start -W -n "$pkg/com.yuno.MainActivity" | tee smoke-results/launch.txt
adb exec-out screencap -p > smoke-results/first.png || true
grep -Eq '^Status: ok' smoke-results/launch.txt
ready=0
for i in $(seq 1 15); do
  sleep 3
  adb shell dumpsys window windows > smoke-results/windows.txt || true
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
[[ "$ready" = 1 && -n "$pid" ]]
if grep -E 'FATAL EXCEPTION|ANR in com\.yuno\.sakuga|ANR in com\.android\.systemui|Process: com\.yuno\.sakuga,' smoke-results/logcat.txt > smoke-results/fatal.txt; then
  cat smoke-results/fatal.txt
  exit 1
fi
printf 'PASS: Yuno foreground navigation verified; pid=%s\n' "$pid" | tee smoke-results/result.txt
