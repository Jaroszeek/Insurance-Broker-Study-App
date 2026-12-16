#!/bin/bash
# Helpers for driving the emulator: ui.sh dump | ui.sh tap "<text>" | ui.sh shot <name>
export MSYS_NO_PATHCONV=1
case "$1" in
  dump) adb shell uiautomator dump /sdcard/ui.xml >/dev/null && adb shell cat /sdcard/ui.xml | grep -o '<node [^>]*>' | grep -o 'text="[^"]*"\|content-desc="[^"]*"\|bounds="[^"]*"' | paste - - - | grep -v 'text="" *content-desc=""' ;;
  tap) adb shell uiautomator dump /sdcard/ui.xml >/dev/null
       b=$(adb shell cat /sdcard/ui.xml | grep -o "<node [^>]*\(text\|content-desc\)=\"$2\"[^>]*>" | head -1 | grep -o 'bounds="[^"]*"' | grep -o '[0-9]\+' | tr '\n' ' ')
       set -- $b; [ -z "$1" ] && { echo "not found"; exit 1; }
       adb shell input tap $(( ($1+$3)/2 )) $(( ($2+$4)/2 )) ;;
  tapre) adb shell uiautomator dump /sdcard/ui.xml >/dev/null
       b=$(adb shell cat /sdcard/ui.xml | grep -o '<node [^>]*>' | grep -E "text=\"$2" | head -1 | grep -o 'bounds="[^"]*"' | grep -o '[0-9]\+' | tr '\n' ' ')
       set -- $b; [ -z "$1" ] && { echo "not found"; exit 1; }
       adb shell input tap $(( ($1+$3)/2 )) $(( ($2+$4)/2 )) ;;
  shot) adb exec-out screencap -p > "$2" ;;
esac
