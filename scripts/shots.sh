#!/usr/bin/env bash
PKG=app.wanas
mkdir -p shots
adb install -r apk/app-debug.apk
adb shell settings put global window_animation_scale 0 || true
adb shell cmd uimode night yes || true

echo "=== ١) شاشة الدخول (داكن) ==="
adb shell am force-stop $PKG
adb shell monkey -p $PKG -c android.intent.category.LAUNCHER 1
sleep 14
adb exec-out screencap -p > shots/01-login-dark.png
adb shell uiautomator dump /sdcard/ui1.xml >/dev/null 2>&1; adb shell cat /sdcard/ui1.xml > shots/ui-login.xml

echo "=== ٢) إثبات إن التطبيق بيكلم Supabase فعلاً (خطأ من السيرفر) ==="
python3 scripts/find_and_tap.py "البريد الإلكتروني" && adb shell input text "skeleton.check@example.com"
python3 scripts/find_and_tap.py "كلمة المرور" && adb shell input text "not-the-password"
adb shell input keyevent 4
sleep 2
python3 scripts/find_and_tap.py "دخول"
sleep 8
adb exec-out screencap -p > shots/02-login-server-error.png
adb shell uiautomator dump /sdcard/ui2.xml >/dev/null 2>&1; adb shell cat /sdcard/ui2.xml > shots/ui-error.xml

echo "=== ٣) الشاشة الداخلية بالتاب السفلي (معاينة ديبج) ==="
adb shell am force-stop $PKG
adb shell am start -n $PKG/.MainActivity --es preview home
sleep 12
adb exec-out screencap -p > shots/03-home-dark.png
adb shell uiautomator dump /sdcard/ui3.xml >/dev/null 2>&1; adb shell cat /sdcard/ui3.xml > shots/ui-home.xml

echo "=== ٤) تبديل تاب ==="
python3 scripts/find_and_tap.py "الونسة" && sleep 5 && adb exec-out screencap -p > shots/04-tab-messages-dark.png
python3 scripts/find_and_tap.py "الرئيسية" && sleep 3

echo "=== ٥) نفس الشاشة فاتح ==="
adb shell cmd uimode night no || true
sleep 6
adb exec-out screencap -p > shots/05-home-light.png
adb shell cmd uimode night yes || true
adb logcat -d > shots/logcat.txt
ls -l shots
