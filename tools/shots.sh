#!/usr/bin/env bash
# Corre dentro del emulador: instala el APK debug y saca una captura de cada widget.
set +e
mkdir -p shots
adb wait-for-device
adb root >/dev/null 2>&1
sleep 2
adb shell settings put system time_12_24 24
adb shell setprop persist.sys.timezone America/Argentina/Cordoba
adb shell settings put global window_animation_scale 0
adb shell settings put global transition_animation_scale 0
adb shell settings put global animator_duration_scale 0
adb install -r app/build/outputs/apk/debug/app-debug.apk
adb shell cmd locale set-app-locales com.gonzalowebdev.reloj --locales es-AR >/dev/null 2>&1
adb shell input keyevent 82
for n in $(cat tools/shots.txt); do
  adb shell am start -S -n com.gonzalowebdev.reloj/.MainActivity --es shot "$n" >/dev/null 2>&1
  sleep 2
  adb exec-out screencap -p > "shots/$n.png"
done
adb shell am start -S -n com.gonzalowebdev.reloj/.MainActivity >/dev/null 2>&1
sleep 2
adb exec-out screencap -p > "shots/_gallery.png"
adb logcat -d -s AndroidRuntime:E > shots/_errors.txt 2>&1
ls shots | wc -l
