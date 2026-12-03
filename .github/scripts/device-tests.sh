#!/bin/bash
# Runs the device tests on the emulator that is up — with adb alone (no Gradle while it runs: the runner has 7 GB and two
# cores, and the emulator must keep them). Collected even if a test fails or the emulator dies: the logcat (streamed from
# the start), a screenshot every 8 s taken from outside (timeline/), the test's own screenshots (shots/), its output.
set -u
OUT=device-out
mkdir -p "$OUT/timeline" "$OUT/shots"
APK=app/build/outputs/apk/debug/app-debug.apk
TEST_APK=app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk
timeout 120 adb install -r -t "$APK" || { echo "status install-failed" > "$OUT/status.txt"; exit 1; }
timeout 120 adb install -r -t "$TEST_APK" || { echo "status install-failed" > "$OUT/status.txt"; exit 1; }
timeout 20 adb shell rm -rf /data/local/tmp/kadavra-shots || true
timeout 20 adb shell settings put global hide_error_dialogs 1 || true
# the A55's layout (about 411 dp wide) with fewer pixels: drawn in software, every pixel costs
timeout 20 adb shell wm size 720x1600 || true
timeout 20 adb shell wm density 280 || true
# let the system settle after boot (services start, dex optimisation) before the app is timed
sleep 45
timeout 20 adb logcat -c || true
adb logcat -v time > "$OUT/logcat.txt" 2>&1 &
LOGPID=$!
( i=0; while true; do i=$((i+1)); timeout 15 adb exec-out screencap -p > "$OUT/timeline/$(printf %03d $i).png" 2>/dev/null || true; sleep 8; done ) &
SHOTPID=$!
# 0.66.0: 35 minutes — the runners vary (the same walk took 9 and 21 minutes)
timeout 35m adb shell am instrument -w -r com.kadrava.audio.test/androidx.test.runner.AndroidJUnitRunner > "$OUT/instrument.txt" 2>&1
kill $SHOTPID $LOGPID 2>/dev/null || true
timeout 60 adb pull /data/local/tmp/kadavra-shots "$OUT/shots" || true
timeout 20 adb shell dumpsys meminfo com.kadrava.audio > "$OUT/meminfo.txt" 2>&1 || true
find "$OUT" -name "*.png" -size 0 -delete
# the run passed when the runner says so
if grep -q "INSTRUMENTATION_CODE: -1" "$OUT/instrument.txt" && ! grep -qE "INSTRUMENTATION_STATUS_CODE: -2|INSTRUMENTATION_FAILED|FAILURES" "$OUT/instrument.txt"; then status=0; else status=1; fi
grep -E "INSTRUMENTATION_STATUS: (test|stack)=|Tests run|OK \(" "$OUT/instrument.txt" | head -40
echo "status $status" > "$OUT/status.txt"
exit $status
