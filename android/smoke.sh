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
adb shell input tap 90 2160
sleep 6
adb exec-out screencap -p > smoke/typed.png
adb shell input tap 90 2160
sleep 4
adb shell input tap 810 2160
sleep 15
adb exec-out screencap -p > smoke/term.png
NL=$(adb shell pm path dev.rscode | head -1 | sed 's/package://;s#/base.apk##' | tr -d '\r')/lib/$(adb shell getprop ro.product.cpu.abi | tr -d '\r')
echo "== proot"; adb shell "run-as dev.rscode sh -c 'cd files && PROOT_NO_SECCOMP=1 PROOT_LOADER=$NL/libproot_loader.so LD_LIBRARY_PATH=/data/data/dev.rscode/files/nodelibs $NL/libproot.so -0 -r rootfs /bin/sh -c \"echo PROOT_OK; uname -m; head -2 /etc/os-release\"'" 2>&1 | tail -8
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
