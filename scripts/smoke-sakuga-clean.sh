#!/usr/bin/env bash
set -euo pipefail
mkdir -p smoke-results
pkg="com.yuno.sakuga.newtube"
apk="dist/Yuno-NewTube-Core.apk"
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
adb shell am force-stop "$pkg"
adb logcat -c
# Preserve evidence even if a launch or UI assertion fails.
capture() {
  adb logcat -d -v threadtime > smoke-results/logcat.txt || true
  adb exec-out screencap -p > smoke-results/home.png || true
  adb shell dumpsys window > smoke-results/windows.txt || true
  adb shell dumpsys activity activities > smoke-results/activities.txt || true
}
trap capture EXIT
adb shell am start -W -n "$pkg/com.yuno.MainActivity" | tee smoke-results/launch.txt
adb exec-out screencap -p > smoke-results/first.png || true
grep -Eq '^Status: ok' smoke-results/launch.txt
ready=0
for i in $(seq 1 24); do
  sleep 3
  adb shell uiautomator dump /sdcard/yuno-ui.xml >/dev/null 2>&1 || continue
  adb pull /sdcard/yuno-ui.xml smoke-results/ui.xml >/dev/null 2>&1 || continue
  # Exercise the real first-launch path. Deny the optional notification
  # request, then use Yuno's actual Skip action; never alter app preferences.
  action="$(python3 - <<'PY'
import re
import xml.etree.ElementTree as E
nodes = list(E.parse("smoke-results/ui.xml").iter("node"))
def point(a):
    v = [int(x) for x in re.findall(r'-?\d+', a.get("bounds", ""))]
    return "%d %d" % ((v[0]+v[2])//2, (v[1]+v[3])//2) if len(v)==4 and v[2]>v[0] and v[3]>v[1] else ""
for n in nodes:
    a=n.attrib
    if a.get("package")=="com.android.permissioncontroller" and a.get("resource-id","").endswith("/permission_deny_button"):
        print("deny", point(a)); break
else:
    for n in nodes:
        a=n.attrib
        if a.get("package")=="com.yuno.sakuga.newtube" and a.get("text")=="Skip":
            print("skip", point(a)); break
PY
)"
  if [[ -n "$action" ]]; then
    read -r label x y <<< "$action"
    if [[ "$x" =~ ^[0-9]+$ && "$y" =~ ^[0-9]+$ ]]; then
      echo "First-run action: $label" | tee -a smoke-results/first-run.txt
      adb shell input tap "$x" "$y"
      continue
    fi
  fi
  # The 'dumpsys window windows' subcommand does not include focus on
  # this Android image. Use the full dump and the resumed activity.
  adb shell dumpsys window > smoke-results/windows.txt || true
  adb shell dumpsys activity activities > smoke-results/activities.txt || true
  if { grep -Eq 'mCurrentFocus.*com\.yuno\.sakuga\.newtube/com\.yuno\.MainActivity' smoke-results/windows.txt ||
       grep -Eq '(topResumedActivity|mResumedActivity).*com\.yuno\.sakuga\.newtube/com\.yuno\.MainActivity' smoke-results/activities.txt; } &&
     grep -q 'package="com.yuno.sakuga.newtube"' smoke-results/ui.xml &&
     grep -Eq '(text|content-desc)="(Home|Library|Shorts|Subscriptions)"' smoke-results/ui.xml &&
     ! grep -Eiq "isn.t responding|Application Not Responding|has stopped|keeps stopping" smoke-results/ui.xml; then
    ready=1
    break
  fi
done
capture
pid="$(adb shell pidof "$pkg" | tr -d '\r' || true)"
if [[ "$ready" != 1 || -z "$pid" ]]; then
  echo "FAIL: first-run flow did not reach responsive Yuno navigation" | tee smoke-results/result.txt
  exit 1
fi
if grep -E 'FATAL EXCEPTION|ANR in com\.yuno\.sakuga\.newtube|ANR in com\.android\.systemui|Process: com\.yuno\.sakuga\.newtube,' smoke-results/logcat.txt > smoke-results/fatal.txt; then
  cat smoke-results/fatal.txt
  exit 1
fi
printf 'PASS: Yuno foreground navigation verified after first-run flow; pid=%s\n' "$pid" | tee smoke-results/result.txt
