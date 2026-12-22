#!/bin/bash
# Opens the installed app, taps into the arena and reports crashes.
PKG=com.aistudio.emberforge.qxvktr
mkdir -p shots
adb install -r app/build/outputs/apk/debug/app-debug.apk
adb logcat -c
adb shell am start -W -n $PKG/com.example.MainActivity
sleep 12
adb exec-out screencap -p > shots/1_start.png
tap() { # taps the first element whose text or description matches $1
  adb shell uiautomator dump /sdcard/ui.xml >/dev/null 2>&1; adb pull -q /sdcard/ui.xml shots/ui_$2.xml >/dev/null 2>&1
  xy=$(python3 - "$1" shots/ui_$2.xml <<'P'
import re,sys
s=open(sys.argv[2]).read()
for n in re.findall(r'<node[^>]*>',s):
    t=re.search(r' text="([^"]*)"',n).group(1)+'|'+re.search(r'content-desc="([^"]*)"',n).group(1)
    if re.search(sys.argv[1],t,re.I):
        a=list(map(int,re.findall(r'\d+',re.search(r'bounds="([^"]*)"',n).group(1)))); print((a[0]+a[2])//2,(a[1]+a[3])//2); break
P
)
  echo "tap $1 -> $xy"; [ -n "$xy" ] && adb shell input tap $xy
}
tap 'play|enter.*arena|launch' start; sleep 6
adb exec-out screencap -p > shots/2_arena.png
tap '^cleave' arena; sleep 1; adb exec-out screencap -p > shots/3_fight.png
sleep 4; tap '^gems' fight; sleep 3; adb exec-out screencap -p > shots/4_gems.png
adb logcat -d > shots/logcat.txt
echo "--- running:"; adb shell pidof $PKG
echo "--- crashes:"; grep -nE -A40 "FATAL EXCEPTION|ANR in|Fatal signal" shots/logcat.txt | head -120
adb shell pidof $PKG >/dev/null || exit 1
! grep -q "FATAL EXCEPTION" shots/logcat.txt
