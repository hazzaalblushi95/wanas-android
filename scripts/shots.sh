#!/usr/bin/env bash
PKG=app.wanas
mkdir -p shots
adb install -r apk/app-debug.apk
adb shell settings put global window_animation_scale 0 || true
adb shell cmd uimode night yes || true

echo "=== 1) login screen (dark) ==="
adb shell am force-stop $PKG
adb shell monkey -p $PKG -c android.intent.category.LAUNCHER 1
sleep 14
adb exec-out screencap -p > shots/01-login-dark.png
adb shell uiautomator dump /sdcard/ui1.xml >/dev/null 2>&1; adb shell cat /sdcard/ui1.xml > shots/ui-login.xml

echo "=== 2) wrong credentials -> server error ==="
python3 scripts/find_and_tap.py "البريد الإلكتروني" && adb shell input text "skeleton.check@example.com"
python3 scripts/find_and_tap.py "كلمة المرور" && adb shell input text "not-the-password"
adb shell input keyevent 4
sleep 2
python3 scripts/find_and_tap.py "دخول"
sleep 8
adb exec-out screencap -p > shots/02-login-server-error.png

echo "=== 3) real login with test account ==="
adb shell am force-stop $PKG
adb shell monkey -p $PKG -c android.intent.category.LAUNCHER 1
sleep 12
python3 scripts/find_and_tap.py "البريد الإلكتروني" && adb shell input text "$QA_EMAIL"
python3 scripts/find_and_tap.py "كلمة المرور" && adb shell input text "${QA_PASSWORD//!/\\!}"
adb shell input keyevent 4
sleep 2
python3 scripts/find_and_tap.py "دخول"
sleep 16
adb shell uiautomator dump /sdcard/chk.xml >/dev/null 2>&1; if adb shell cat /sdcard/chk.xml | grep -q "الموجز"; then echo "LOGIN_OK"; else echo "LOGIN_FAILED"; fi
adb exec-out screencap -p > shots/03-home-dark.png
adb shell uiautomator dump /sdcard/ui3.xml >/dev/null 2>&1; adb shell cat /sdcard/ui3.xml > shots/ui-home.xml

echo "=== 3c) video playback: scroll step by step until the play button is on screen ==="
FOUND=0
for i in 1 2 3 4 5 6; do
  if python3 scripts/find_and_tap.py "تشغيل الفيديو" 1 >/dev/null 2>&1; then FOUND=1; break; fi
  adb shell input swipe 540 1700 540 1100 250
  sleep 2
done
if [ "$FOUND" = "1" ]; then
  echo "VIDEO_TAPPED"
  sleep 9
  adb exec-out screencap -p > shots/03c-video-playing.png
  adb shell uiautomator dump /sdcard/vid.xml >/dev/null 2>&1; adb shell cat /sdcard/vid.xml > shots/ui-video.xml
else
  echo "VIDEO_BUTTON_NOT_FOUND"
  adb exec-out screencap -p > shots/03c-not-found.png
fi
adb shell input swipe 540 700 540 1900 250
sleep 1
adb shell input swipe 540 700 540 1900 250
sleep 2

echo "=== 3b) session restore after full restart ==="
adb shell am force-stop $PKG
adb shell monkey -p $PKG -c android.intent.category.LAUNCHER 1
sleep 12
adb shell uiautomator dump /sdcard/rst.xml >/dev/null 2>&1
if adb shell cat /sdcard/rst.xml | grep -q "الموجز"; then echo "SESSION_RESTORED"; else echo "SESSION_LOST"; fi
adb exec-out screencap -p > shots/03b-after-restart.png

echo "=== 4) switch tab ==="
python3 scripts/find_and_tap.py "الونسة" && sleep 5 && adb exec-out screencap -p > shots/04-tab-messages-dark.png
python3 scripts/find_and_tap.py "الرئيسية" && sleep 3

echo "=== 5) light mode ==="
adb shell cmd uimode night no || true
sleep 6
adb exec-out screencap -p > shots/05-home-light.png
adb shell cmd uimode night yes || true
adb logcat -d > shots/logcat.txt
ls -l shots
