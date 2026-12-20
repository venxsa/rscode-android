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
adb shell input tap 380 464
sleep 3
adb shell input keyevent KEYCODE_ENTER
sleep 3
for c in h e l l o %s h e l p %s h e l; do adb shell input text $c; sleep 0.4; done
sleep 4
adb exec-out screencap -p > smoke/typed.png
adb shell input keycombination KEYCODE_CTRL_LEFT KEYCODE_GRAVE
sleep 12
for c in u n a m e %s -; do adb shell input text $c; sleep 0.3; done
adb shell input text m
adb shell input keyevent KEYCODE_ENTER
sleep 8
adb exec-out screencap -p > smoke/term.png
adb shell run-as dev.rscode ls files/nodelibs | head -30
L=$(adb shell run-as dev.rscode sh -c 'echo $PWD' | tr -d '\r')
NL=$(adb shell pm path dev.rscode | head -1 | sed 's/package://;s#/base.apk##')/lib/$(adb shell getprop ro.product.cpu.abi | tr -d '\r')
echo "== proot"; adb shell run-as dev.rscode sh -c "cd files && PROOT_NO_SECCOMP=1 PROOT_LOADER=$NL/libproot_loader.so LD_LIBRARY_PATH=/data/data/dev.rscode/files/nodelibs $NL/libproot.so -0 -r rootfs /bin/sh -c 'echo PROOT_OK; uname -m; cat /etc/os-release | head -2'" 2>&1 | tail -8
pid=$(adb shell pidof dev.rscode)
echo "== stderr"; tail -40 smoke/stderr.log | cut -c1-300
echo "== logcat"; grep -E 'FATAL|AndroidRuntime|HoloolGPUI|rscode|DEBUG|panicked' smoke/logcat.log | tail -30 | cut -c1-300
echo "== pid"; adb shell pidof dev.rscode
echo "== screen"; python3 -c "
import zlib
d=open('smoke/screen.png','rb').read();print(len(d),'bytes png, distinct 4k-chunks',len({d[i:i+4096] for i in range(0,len(d),4096)}))"
base64 -w 180 smoke/screen.png | sed 's/^/IMG /'
echo "IMGEND"
base64 -w 180 smoke/typed.png | sed 's/^/IM2 /'
echo "IM2END"
base64 -w 180 smoke/term.png | sed 's/^/IM3 /'
echo "IM3END"
