#!/usr/bin/env bash
# بيقفل أي دايلوج ANR من النظام (زي "Pixel Launcher isn't responding") قبل ما نلمس التطبيق.
python3 scripts/find_and_tap.py "Wait" 1 >/dev/null 2>&1 && sleep 1
python3 scripts/find_and_tap.py "انتظار" 1 >/dev/null 2>&1 && sleep 1
adb shell input keyevent 4 >/dev/null 2>&1 || true
sleep 1
