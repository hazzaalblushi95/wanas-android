#!/usr/bin/env bash
# لقطات التحقق السريعة (بنود ٢٨٨/٢٨٩/٢٩٠): بروفايل من رابط · بوابة التحديث · شاشة الصيانة.
# سكربت منفصل وقصير عشان يخلص في دقايق بدل ما يتقطع مع السويت الطويلة.
PKG=app.wanas
mkdir -p shots
adb install -r apk/app-debug.apk
adb shell settings put global window_animation_scale 0 || true
adb shell cmd uimode night yes || true

# تسجيل دخول حقيقي بحساب QA — من غيره البروفايل من رابط مش هيلاقي بيانات
echo "=== V0) real login with the QA account ==="
adb shell am force-stop $PKG
adb shell monkey -p $PKG -c android.intent.category.LAUNCHER 1 >/dev/null 2>&1
bash scripts/wait_home.sh || true
sleep 12
bash scripts/clear_dialog.sh || true
python3 scripts/find_and_tap.py "البريد الإلكتروني" && adb shell input text "$QA_EMAIL"
python3 scripts/find_and_tap.py "كلمة المرور" && adb shell input text "${QA_PASSWORD//!/\\!}"
adb shell input keyevent 4
sleep 2
python3 scripts/find_and_tap.py "دخول"
sleep 16
adb shell uiautomator dump /sdcard/v0.xml >/dev/null 2>&1; adb shell cat /sdcard/v0.xml > shots/verify-home.xml 2>/dev/null || true
if grep -q "الموجز" shots/verify-home.xml; then echo "LOGIN_OK"; else echo "LOGIN_FAILED"; fi

echo "=== V1) profile from a link (row 289) ==="
bash scripts/ensure_app.sh
adb logcat -c >/dev/null 2>&1 || true
adb shell am force-stop $PKG
sleep 2
adb shell am start -a android.intent.action.VIEW -d "wanas://u/wanasskel062697" $PKG >/dev/null 2>&1 && echo "DEEPLINK_PROFILE_LAUNCHED"
sleep 14
adb logcat -d | grep -a "WanasDeepLink" | tail -8 > shots/deeplink-profile-log.txt || true
cat shots/deeplink-profile-log.txt
grep -q "DEEPLINK_PROFILE username=wanasskel062697 .*found=true" shots/deeplink-profile-log.txt && echo "DEEPLINK_PROFILE_OK" || echo "DEEPLINK_PROFILE_FAILED"
bash scripts/clear_dialog.sh >/dev/null 2>&1 || true
adb shell uiautomator dump /sdcard/dl.xml >/dev/null 2>&1
adb shell cat /sdcard/dl.xml > shots/deeplink-profile.xml 2>/dev/null || true
grep -q "شاشة بروفايل من رابط" shots/deeplink-profile.xml && echo "DEEPLINK_PROFILE_UI_ON_SCREEN" || echo "DEEPLINK_PROFILE_UI_MISSING"
adb exec-out screencap -p > shots/07cd-deeplink-profile.png

echo "=== V2) update check on a normal launch ==="
adb logcat -c >/dev/null 2>&1 || true
adb shell am force-stop $PKG
sleep 2
adb shell am start -n $PKG/app.wanas.MainActivity >/dev/null 2>&1
sleep 12
adb logcat -d | grep -a "WanasUpdate" | tail -6 > shots/update-check-log.txt || true
cat shots/update-check-log.txt
grep -q "UPDATE_CHECK .*block=false" shots/update-check-log.txt && echo "UPDATE_CHECK_NO_BLOCK" || echo "UPDATE_CHECK_BLOCK_UNEXPECTED"

echo "=== V3) update gate (real block path via debug min override) ==="
adb logcat -c >/dev/null 2>&1 || true
adb shell am force-stop $PKG
sleep 2
adb shell am start -n $PKG/app.wanas.MainActivity --es wanasDebugMinVersion 2.1.0 >/dev/null 2>&1 && echo "UPDATE_GATE_LAUNCHED"
sleep 12
adb logcat -d | grep -a "WanasUpdate" | tail -6 > shots/update-gate-log.txt || true
cat shots/update-gate-log.txt
grep -q "min=2.1.0 block=true minSource=debug" shots/update-gate-log.txt && echo "UPDATE_GATE_BLOCKED_BY_MIN" || echo "UPDATE_GATE_BLOCK_NOT_PROVEN"
bash scripts/clear_dialog.sh >/dev/null 2>&1 || true
adb shell uiautomator dump /sdcard/ug.xml >/dev/null 2>&1
adb shell cat /sdcard/ug.xml > shots/update-gate.xml 2>/dev/null || true
grep -q "شاشة تحديث التطبيق" shots/update-gate.xml && echo "UPDATE_GATE_UI_ON_SCREEN" || echo "UPDATE_GATE_UI_MISSING"
grep -q "تحديث الآن" shots/update-gate.xml && echo "UPDATE_BUTTON_ON_SCREEN" || echo "UPDATE_BUTTON_MISSING"
grep -q "حاول تاني" shots/update-gate.xml && echo "UPDATE_RETRY_ON_SCREEN" || echo "UPDATE_RETRY_MISSING"
adb exec-out screencap -p > shots/07ce-update-gate.png
adb shell am force-stop $PKG

echo "=== V4) maintenance screen ==="
adb logcat -c >/dev/null 2>&1 || true
adb shell am force-stop $PKG
sleep 2
adb shell am start -n $PKG/app.wanas.MainActivity --es wanasDebugGate maintenance --es wanasDebugMaintenanceMessage "'بنرجع بعد ساعة'" --es wanasDebugMaintenanceUntil "'2026-12-27 02:00'" >/dev/null 2>&1 && echo "MAINTENANCE_LAUNCHED"
sleep 16
bash scripts/clear_dialog.sh >/dev/null 2>&1 || true
adb logcat -d | grep -a "WanasMaintenance" | tail -5 > shots/maintenance-log.txt || true
cat shots/maintenance-log.txt
grep -q "MAINTENANCE_FORCED debug=true" shots/maintenance-log.txt && echo "MAINTENANCE_SHOWN" || echo "MAINTENANCE_NOT_SHOWN"
bash scripts/clear_dialog.sh >/dev/null 2>&1 || true
adb shell uiautomator dump /sdcard/mt.xml >/dev/null 2>&1
adb shell cat /sdcard/mt.xml > shots/maintenance.xml 2>/dev/null || true
grep -q "شاشة صيانة" shots/maintenance.xml && echo "MAINTENANCE_UI_ON_SCREEN" || echo "MAINTENANCE_UI_MISSING"
grep -q "حاول تاني" shots/maintenance.xml && echo "MAINTENANCE_RETRY_ON_SCREEN" || echo "MAINTENANCE_RETRY_MISSING"
adb exec-out screencap -p > shots/07cf-maintenance.png
adb shell am force-stop $PKG
echo "VERIFY_SHOTS_DONE"
