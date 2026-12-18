#!/usr/bin/env bash
set -u
mkdir -p smoke
adb install -g android/app/build/outputs/apk/debug/app-debug.apk
adb shell appops set dev.rscode MANAGE_EXTERNAL_STORAGE allow
adb logcat -c
adb shell am start -W -n dev.rscode/.MainActivity
sleep 150
adb exec-out screencap -p > smoke/screen.png
adb shell run-as dev.rscode cat files/stderr.log > smoke/stderr.log
adb logcat -d > smoke/logcat.log
pid=$(adb shell pidof dev.rscode)
true
echo "== stderr"; tail -40 smoke/stderr.log | cut -c1-300
echo "== logcat"; grep -E 'FATAL|AndroidRuntime|HoloolGPUI|rscode|DEBUG|panicked' smoke/logcat.log | tail -30 | cut -c1-300
echo "== pid"; adb shell pidof dev.rscode
echo "== screen"; python3 -c "
import zlib
d=open('smoke/screen.png','rb').read();print(len(d),'bytes png, distinct 4k-chunks',len({d[i:i+4096] for i in range(0,len(d),4096)}))"
base64 -w 180 smoke/screen.png | sed 's/^/IMG /'
echo "IMGEND"
