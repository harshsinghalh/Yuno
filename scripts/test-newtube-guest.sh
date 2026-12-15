#!/usr/bin/env bash
set -euo pipefail
mkdir -p smoke-results
test -s dist/app-debug-androidTest.apk
adb install -r dist/app-debug-androidTest.apk | tee smoke-results/instrument-install.txt
# Capture command output, enforce a hard test deadline, and fail if the
# instrumentation result is anything other than an explicit test pass.
timeout 300s adb shell am instrument -w -r \
  -e class com.yuno.NewTubeGuestIntegrationTest \
  com.yuno.sakuga.newtube.test/androidx.test.runner.AndroidJUnitRunner \
  | tee smoke-results/newtube-live.txt
grep -Eq 'OK \(1 test\)' smoke-results/newtube-live.txt
! grep -Eq 'FAILURES!!!|INSTRUMENTATION_FAILED|INSTRUMENTATION_STATUS_CODE: -[1234]' smoke-results/newtube-live.txt
echo "PASS: NewTube guest feed, search, continuation and suggestions" | tee smoke-results/newtube-result.txt
