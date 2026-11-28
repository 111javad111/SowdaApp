#!/usr/bin/env bash
set -euo pipefail
trap 'echo "::error::Closed-app test failed at line ${LINENO}: ${BASH_COMMAND}"' ERR
mkdir -p alarm-review
PACKAGE=com.example.arioonefactor.preview3
adb install -r device-apks/app-debug.apk
adb install -r -t device-apks/app-debug-androidTest.apk
adb shell pm grant "$PACKAGE" android.permission.POST_NOTIFICATIONS
adb shell appops set "$PACKAGE" SCHEDULE_EXACT_ALARM allow
adb shell am instrument -w -r -e class com.example.arioonefactor.ClosedAppAlarmTest "$PACKAGE.test/androidx.test.runner.AndroidJUnitRunner" | tee alarm-review/setup.txt
grep -Eq 'OK \(1 test\)' alarm-review/setup.txt
adb shell dumpsys alarm > alarm-review/armed.txt
grep -Eq 'com.example.arioonefactor.SHOPPING_ALARM|sowda://shopping-alarm/closed-app-alarm-proof' alarm-review/armed.txt
adb shell input keyevent KEYCODE_HOME
adb shell am kill "$PACKAGE"
sleep 2
if adb shell pidof "$PACKAGE" | grep -q '[0-9]'; then
  echo 'Target process is still running, cannot prove closed-process delivery' >&2
  exit 1
fi
adb shell dumpsys deviceidle force-idle | tee alarm-review/doze.txt
sleep 45
adb shell dumpsys notification --noredact > alarm-review/notification.txt
grep -q 'آزمون یادآور با برنامه بسته' alarm-review/notification.txt
adb shell dumpsys deviceidle unforce
adb shell cmd statusbar expand-notifications
sleep 2
adb shell screencap -p /sdcard/alarm-proof.png
adb pull /sdcard/alarm-proof.png alarm-review/alarm-proof.png
# Verify the actual minified Release can install and start, not just a debug sibling.
adb install -r release-apks/app-release.apk
adb logcat -c
adb shell am start -W -n com.example.arioonefactor.stitch/com.example.arioonefactor.MainActivity | tee alarm-review/release-start.txt
sleep 10
adb logcat -d > alarm-review/release-logcat.txt
adb shell pidof com.example.arioonefactor.stitch | grep -q '[0-9]'
if grep -A 3 'FATAL EXCEPTION' alarm-review/release-logcat.txt | grep -q 'com.example.arioonefactor.stitch'; then
  echo 'Release crashed' >&2; exit 1
fi
adb shell screencap -p /sdcard/release-smoke.png
adb pull /sdcard/release-smoke.png alarm-review/release-smoke.png
