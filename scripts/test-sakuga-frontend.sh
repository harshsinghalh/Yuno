#!/usr/bin/env bash
set -euo pipefail
mkdir -p smoke-results/sakuga
pkg=com.yuno.sakuga.newtube
runner="$pkg.test/androidx.test.runner.AndroidJUnitRunner"
# Do not rewrite system animation settings or use fake media data.
# Each suite must explicitly report the expected number of passing tests.
run_suite() {
  local cls="$1" count="$2" file="$3"
  timeout 720s adb shell am instrument -w -r -e class "$cls" "$runner" | tee "smoke-results/sakuga/$file.txt"
  grep -Eq "OK \\($count tests?\\)" "smoke-results/sakuga/$file.txt"
  ! grep -Eq 'FAILURES!!!|INSTRUMENTATION_FAILED|INSTRUMENTATION_STATUS_CODE: -[1234]' "smoke-results/sakuga/$file.txt"
}
capture() {
  adb logcat -d -v threadtime > smoke-results/sakuga/logcat.txt || true
  adb shell run-as "$pkg" ls files 2>/dev/null | tr -d '\r' | grep -E '^sakuga-[a-z0-9-]+\.(png|xml) | while read -r file; do
    adb exec-out run-as "$pkg" cat "files/$file" > "smoke-results/sakuga/$file" || true
  done
}
trap capture EXIT
adb logcat -c
run_suite com.yuno.SakugaComponentStressTest 2 components
run_suite com.yuno.SakugaFrameStressTest 2 frame-stress
run_suite com.yuno.SakugaAppFlowStressTest 1 app-flow
capture
echo "PASS: 480 rapid selection interactions, 24 search edits, frame-by-frame impact/selection captures, queue handle drag, and 12 actual app navigation/search cycles across all four appearance combinations." | tee smoke-results/sakuga/result.txt
 | while read -r file; do
    adb exec-out run-as "$pkg" cat "files/$file" > "smoke-results/sakuga/$file" || true
  done
}
trap capture EXIT
adb logcat -c
run_suite com.yuno.SakugaComponentStressTest 2 components
run_suite com.yuno.SakugaAppFlowStressTest 1 app-flow
capture
echo "PASS: 480 rapid selection interactions, 24 search edits, and 12 actual app navigation/search cycles across all four appearance combinations." | tee smoke-results/sakuga/result.txt
