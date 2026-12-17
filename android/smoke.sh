#!/usr/bin/env bash
set -u
mkdir -p smoke
adb install -g android/app/build/outputs/apk/debug/app-debug.apk
adb shell appops set dev.rscode MANAGE_EXTERNAL_STORAGE allow
adb logcat -c
adb shell am start -W -n dev.rscode/.MainActivity
sleep 60
adb exec-out screencap -p > smoke/screen.png
adb shell run-as dev.rscode cat files/stderr.log > smoke/stderr.log
adb logcat -d > smoke/logcat.log
pid=$(adb shell pidof dev.rscode)
[ -n "$pid" ]
