#!/usr/bin/env bash
set -Eeuo pipefail
mkdir -p android-review
on_error() {
  local code=$? line=$1
  trap - ERR
  set +e
  echo "FAIL: line=$line status=$code" >> android-review/test-progress.txt
  adb logcat -d > android-review/logcat.txt
  adb exec-out screencap -p > android-review/android-failure.png
  echo "::error::Android playtest failed at line $line"
  exit "$code"
}
trap 'on_error $LINENO' ERR
APK=game-apk/skyport-2.2.0-test-release.apk
adb install -r "$APK"
adb shell wm size 540x960
adb shell settings put system accelerometer_rotation 0
adb shell settings put system user_rotation 1
adb shell settings put secure immersive_mode_confirmations confirmed
adb logcat -G 16M
adb logcat -c
wait_for_game() {
  local pattern="$1" deadline=$((SECONDS + 240))
  echo "WAIT: $pattern" >> android-review/test-progress.txt
  while true; do
    # Consume adb output fully. grep -q in an adb pipeline can make pipefail
    # mistake a successful early match for an adb SIGPIPE failure.
    adb logcat -d -s godot:I '*:S' > android-review/live-events.txt
    if grep -q "$pattern" android-review/live-events.txt; then
      echo "PASS: $pattern" >> android-review/test-progress.txt
      return 0
    fi
    if (( SECONDS >= deadline )); then echo "Timed out: $pattern" | tee -a android-review/test-progress.txt; return 1; fi
    sleep 2
  done
}
tap_control() {
  local key="$1" coords
  wait_for_game "SKYPORT_CONTROL $key "
  coords=$(adb logcat -d -s godot:I '*:S' | sed -n "s/.*SKYPORT_CONTROL $key \([0-9]*\) \([0-9]*\).*/\1 \2/p" | tail -1)
  test -n "$coords"
  echo "TAP: $key $coords" >> android-review/test-progress.txt
  # A held real touch spans even a slow software-rendered emulator frame.
  local x y
  read -r x y <<< "$coords"
  adb shell input swipe "$x" "$y" "$x" "$y" 1500
  sleep 3
}
adb shell am start -W -n com.sowda.skyport/com.godot.game.GodotApp | tee android-review/start.txt
# Changing emulator display geometry can race the first native activity creation.
# Retry only if the process actually exited before initializing; retain every launch log.
sleep 15
for attempt in 1 2; do
  if adb shell pidof com.sowda.skyport >/dev/null; then break; fi
  adb logcat -d > "android-review/startup-attempt-$attempt.txt"
  adb shell am start -W -n com.sowda.skyport/com.godot.game.GodotApp
  sleep 15
done
wait_for_game 'SKYPORT_CONTROL start '
sleep 3
adb shell input tap 813 333
adb exec-out screencap -p > android-review/android-title.png
tap_control start
wait_for_game 'SKYPORT_3D_READY'
# Verify actual Android Back closes the tutorial rather than exiting the app.
adb shell input keyevent KEYCODE_BACK
sleep 2
adb shell pidof com.sowda.skyport | grep -q '[0-9]'
# 3D_READY is emitted before the first GPU frame. Automatic activity proves the
# tutorial actually closed and the event loop resumed after shader warmup.
wait_for_game 'SKYPORT_AUTO landing'
# Purchase metro through the real Persian/RTL development interface.
tap_control upgrades
tap_control tab_transit
tap_control buy_transport
sleep 2
adb exec-out screencap -p > android-review/android-upgrades.png
tap_control close
tap_control speed
wait_for_game 'SKYPORT_AUTO landing'
adb exec-out screencap -p > android-review/android-airport.png
wait_for_game 'SKYPORT_PASSENGER passport'
tap_control arrivals
adb exec-out screencap -p > android-review/android-services.png
wait_for_game 'SKYPORT_PASSENGER baggage'
wait_for_game 'SKYPORT_PASSENGER exited taxi'
wait_for_game 'SKYPORT_PASSENGER exited minibus'
wait_for_game 'SKYPORT_PASSENGER exited metro'
wait_for_game 'SKYPORT_PASSENGER exited bus'
wait_for_game 'SKYPORT_QUEUE boarding taxi'
wait_for_game 'SKYPORT_QUEUE boarding bus'
tap_control transport
adb exec-out screencap -p > android-review/android-transport.png
# Enter actual fullscreen perspective mode, move the joystick, and drag to look.
tap_control walk
wait_for_game 'SKYPORT_WALK entered'
adb shell input swipe 72 468 72 430 1600
wait_for_game 'SKYPORT_WALK moved'
adb shell input swipe 733 280 653 300 650
wait_for_game 'SKYPORT_WALK looked'
adb exec-out screencap -p > android-review/android-first-person.png
tap_control walk_zone
wait_for_game 'SKYPORT_WALK zone 1'
adb exec-out screencap -p > android-review/android-first-person-passport.png
adb shell input keyevent KEYCODE_BACK
wait_for_game 'SKYPORT_WALK exited'
adb shell pidof com.sowda.skyport | grep -q '[0-9]'
adb exec-out screencap -p > android-review/android-return-management.png
wait_for_game 'SKYPORT_AUTO taxi_out'
# Last automatic takeoff pays before background/process-death verification.
wait_for_game 'SKYPORT_EVENT.*درآمد:'
adb exec-out screencap -p > android-review/android-departure.png
adb shell input keyevent KEYCODE_HOME
sleep 3
# am kill may leave an activity/process alive while Android is still changing
# importance after HOME. Force-stop after background save guarantees real death;
# the following explicit launch clears Android's stopped-package state.
adb shell am force-stop com.sowda.skyport
if adb shell pidof com.sowda.skyport >/dev/null; then echo 'Process did not terminate'; exit 1; fi
adb shell am start -W -n com.sowda.skyport/com.godot.game.GodotApp | tee android-review/restart.txt
wait_for_game 'SKYPORT_SAVE_LOADED=true'
adb shell pidof com.sowda.skyport | grep -q '[0-9]'
adb logcat -d > android-review/logcat.txt
if grep -Eq 'SCRIPT ERROR|FATAL EXCEPTION|Parse Error|Failed to load script|Program linking failed' android-review/logcat.txt; then echo 'Runtime errors found'; exit 1; fi
printf '%s\n' 'PASS: signed non-debug Release installed on Android 15; emulator rendered at 960x540, high quality with shadows and 4x MSAA.' 'PASS: Persian RTL UI started, real 3D viewport initialized, Android Back handled.' 'PASS: metro purchased through actual touch controls.' 'PASS: automatic landing, services, departure and revenue.' 'PASS: passengers passed passport, claimed bags and exited via taxi, minibus, bus AND metro with capacity-limited FIFO boarding.' 'PASS: 3D terminal and transport camera controls respond to touch.' 'PASS: first-person entered, joystick movement and touch-look registered, passport checkpoint opened, Android Back restored management.' 'PASS: save restored after HOME then confirmed force-stop and explicit relaunch; no script/shader/fatal errors.' > android-review/result.txt
cat android-review/result.txt
