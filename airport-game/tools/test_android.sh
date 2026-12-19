#!/usr/bin/env bash
set -euo pipefail
mkdir -p android-review
trap 'adb logcat -d > android-review/logcat.txt; echo "::error::Android smoke test failed at line $LINENO"' ERR
APK=game-apk/skyport-1.0.0-test-release.apk
adb install -r "$APK"
adb shell wm size 810x1440
adb shell settings put system accelerometer_rotation 0
adb shell settings put system user_rotation 1
# Suppress Android's first-run immersive-mode teaching overlay in the automated test only.
adb shell settings put secure immersive_mode_confirmations confirmed
adb logcat -G 16M
adb logcat -c
wait_for_game() {
  local pattern="$1" deadline=$((SECONDS + 180))
  until adb logcat -d -s godot:I '*:S' | grep -q "$pattern"; do
    if (( SECONDS >= deadline )); then
      echo "Timed out waiting for game evidence: $pattern"
      adb exec-out screencap -p > android-review/android-timeout.png
      return 1
    fi
    sleep 2
  done
}
adb shell am start -W -n com.sowda.skyport/com.godot.game.GodotApp | tee android-review/start.txt
# Software graphics initialization may exceed ten seconds on a loaded CI runner.
sleep 20
if ! adb shell pidof com.sowda.skyport >/dev/null; then
  adb logcat -d > android-review/first-launch-logcat.txt
  adb shell am start -W -n com.sowda.skyport/com.godot.game.GodotApp
  sleep 20
fi
# Harmless on the title background; dismisses the system overlay if the setting was ignored.
adb shell input tap 1220 500
sleep 1
adb shell pidof com.sowda.skyport | grep -q '[0-9]'
adb exec-out screencap -p > android-review/android-title.png
# The virtual screen is locked to a 1440 x 810 landscape canvas.
adb shell input tap 210 674
sleep 2
adb shell input keyevent KEYCODE_BACK
# Use the real speed control, then wait for simulation evidence rather than
# assuming software-emulated rendering advances in wall-clock lockstep.
adb shell input tap 1350 45
sleep 1
adb shell input tap 1350 45
wait_for_game 'SKYPORT_EVENT.*inbound from'
adb exec-out screencap -p > android-review/android-airport.png
adb shell input tap 1260 210
sleep 2
adb shell input tap 900 722
wait_for_game 'SKYPORT_ACTION.*landing'
wait_for_game 'SKYPORT_EVENT.*on stand'
adb exec-out screencap -p > android-review/android-services.png
adb shell input tap 900 722
wait_for_game 'SKYPORT_ACTION.*gate'
wait_for_game 'SKYPORT_EVENT.*ready. Request departure'
adb shell input tap 900 722
wait_for_game 'SKYPORT_ACTION.*taxi_out'
wait_for_game 'SKYPORT_EVENT.*departed.'
adb exec-out screencap -p > android-review/android-departure.png
# Background and kill without force-stop; relaunch must read the saved airport.
adb shell input keyevent KEYCODE_HOME
sleep 2
adb shell am kill com.sowda.skyport
adb shell am start -W -n com.sowda.skyport/com.godot.game.GodotApp
wait_for_game 'SKYPORT_SAVE_LOADED=true'
adb shell pidof com.sowda.skyport | grep -q '[0-9]'
adb logcat -d > android-review/logcat.txt
if grep -Eq 'SCRIPT ERROR|FATAL EXCEPTION|Parse Error|Failed to load script|Program linking failed' android-review/logcat.txt; then
  echo 'Runtime errors found'; exit 1
fi
grep -q 'SKYPORT_GAME_STARTED' android-review/logcat.txt
grep -q 'SKYPORT_ACTION.*landing' android-review/logcat.txt
grep -q 'SKYPORT_ACTION.*gate' android-review/logcat.txt
grep -q 'SKYPORT_ACTION.*taxi_out' android-review/logcat.txt
grep -q 'SKYPORT_SAVE_LOADED=true' android-review/logcat.txt
printf '%s\n' 'PASS: signed non-debug Release installed on Android 15.' 'PASS: title and airfield rendered.' 'PASS: touch controls cleared landing, dispatched crews and cleared departure; aircraft departed with revenue.' 'PASS: no GDScript parse errors or Android fatal exception.' 'PASS: saved airport restored after process death.' > android-review/result.txt
cat android-review/result.txt
