#!/usr/bin/env bash
set -u
mkdir -p smoke
adb install -g android/app/build/outputs/apk/debug/app-debug.apk
adb shell appops set dev.rscode MANAGE_EXTERNAL_STORAGE allow
adb logcat -c
mkdir -p smoke/ws/src
printf 'def greet(name):\n    return f"hello {name}"\n\n\nprint(greet("rscode"))\n' > smoke/ws/main.py
printf '# demo\n' > smoke/ws/README.md
printf 'const a = 1;\nconsole.log(a);\n' > smoke/ws/src/app.js
adb push smoke/ws /data/local/tmp/ws >/dev/null
adb shell chmod -R a+rX /data/local/tmp/ws
adb shell run-as dev.rscode mkdir -p files
adb shell run-as dev.rscode cp -r /data/local/tmp/ws files/ws
adb shell "am start -W -n dev.rscode/.MainActivity --es args '/data/user/0/dev.rscode/files/ws /data/user/0/dev.rscode/files/ws/main.py'"
sleep 150
adb exec-out screencap -p > smoke/screen.png
adb shell run-as dev.rscode cat files/stderr.log > smoke/stderr.log
adb logcat -d > smoke/logcat.log
adb shell am broadcast -a android.intent.action.CLOSE_SYSTEM_DIALOGS >/dev/null 2>&1
sleep 2
adb shell input tap 90 2160
sleep 6
adb exec-out screencap -p > smoke/typed.png
adb shell input tap 990 2160
sleep 6
adb exec-out screencap -p > smoke/search.png
adb shell input tap 280 1050
sleep 6
adb exec-out screencap -p > smoke/dialog.png
adb shell input keyevent KEYCODE_ESCAPE
sleep 2
adb shell input tap 810 2160
sleep 15
adb exec-out screencap -p > smoke/term.png
adb shell input tap 540 1700
sleep 2
adb shell input text "echo%sRSCODE_OK"
sleep 1
adb shell input keyevent KEYCODE_ENTER
sleep 4
adb exec-out screencap -p > smoke/term2.png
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
base64 -w 180 smoke/search.png | sed 's/^/IM4 /'
echo "IM4END"
base64 -w 180 smoke/term2.png | sed 's/^/IM5 /'
echo "IM5END"
base64 -w 180 smoke/dialog.png | sed 's/^/IM6 /'
echo "IM6END"
