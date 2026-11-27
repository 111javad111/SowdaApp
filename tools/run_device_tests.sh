#!/usr/bin/env bash
# Test the exact two APKs built in the build job; avoid a second Gradle build
# consuming CPU/RAM while the emulator is running.
set -euo pipefail
adb install -r device-apks/app-debug.apk
adb install -r -t device-apks/app-debug-androidTest.apk
adb shell am instrument -w -r \
  com.example.arioonefactor.preview2.test/androidx.test.runner.AndroidJUnitRunner \
  | tee instrumented-log.txt
mkdir -p design-review
adb pull /sdcard/Android/data/com.example.arioonefactor.preview2/files/Pictures/design-review/. design-review/ || true
# am instrument can exit zero despite test failures or a crashed runner.
# Require the full suite's success marker, not merely a successful adb command.
grep -Eq 'OK \([1-9][0-9]* tests?\)' instrumented-log.txt
! grep -Eq 'FAILURES!!!|INSTRUMENTATION_FAILED|Process crashed' instrumented-log.txt
