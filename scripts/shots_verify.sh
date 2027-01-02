#!/usr/bin/env bash
# قاعدة إلزامية (قرار main، ٢٩/١٢): **مفيش echo فشل من غير exit غير صفر.**
# أي ماركر شكله فشل (_FAILED / _MISSING / _NOT_) لازم يا إما يرجّع كود فشل للران،
# يا إما اسمه يبقى *_DIAGNOSTIC عشان محدش يقراه كفحص عدّى.
# السبب: الران ٥٢٤٤٩٠٧٧٤٢ طلع أخضر وفيه LOGIN_FAILED وDEEPLINK_PROFILE_FAILED — ماركر أخضر
# على بيانات مش حقيقية = ثقة مكسورة.
# لقطات التحقق السريعة (بنود ٢٨٨/٢٨٩/٢٩٠): بروفايل من رابط · بوابة التحديث · شاشة الصيانة.
# سكربت منفصل وقصير عشان يخلص في دقايق بدل ما يتقطع مع السويت الطويلة.
PKG=app.wanas
mkdir -p shots
adb install -r apk/app-debug.apk
adb shell settings put global window_animation_scale 0 || true
adb shell cmd uimode night yes || true

# ===== تسجيل دخول حقيقي بحساب QA — بمحاولات، والفشل بيفشّل الران =====
# الران الكامل ٥٢٤٤٩٠٧٧٢٤ رجّع LOGIN_FAILED وDEEPLINK_PROFILE_FAILED والران طلع أخضر،
# فالثقة اتكسرت: ماركر أخضر على بيانات مش حقيقية. من دلوقتي الاتنين حرجين.
FAIL=0

screen_kind() {
  # الكومبوز بيطلّع النصوص في content-desc مش في text في حالات كتير،
  # فبنقرا الاتنين. (الران ٥٢٤٥٥٣٦٢٧٩٠ طبع text="" لكل العُقد.)
  adb shell uiautomator dump /sdcard/v0.xml >/dev/null 2>&1
  adb shell cat /sdcard/v0.xml > shots/verify-home.xml 2>/dev/null || true
  if grep -qE 'الموجز|الرئيسية|الرئيسيّة' shots/verify-home.xml; then echo "home"
  elif grep -qE 'كلمة المرور|البريد الإلكتروني' shots/verify-home.xml; then echo "login"
  elif grep -qE 'أوافق على القواعد|قواعد المجتمع' shots/verify-home.xml; then echo "rules"
  else echo "other"; fi
}

login_once() {
  local n="$1"
  adb shell am force-stop $PKG
  bash scripts/clear_dialog.sh >/dev/null 2>&1 || true
  # am start مش monkey: monkey بيفشل لما اللانشر نفسه بيعلّق، فالتطبيق ماكانش بيفتح
  adb shell am start -n $PKG/app.wanas.MainActivity >/dev/null 2>&1
  sleep 10
  bash scripts/clear_dialog.sh || true
  python3 scripts/find_and_tap.py "البريد الإلكتروني" && adb shell input text "$QA_EMAIL"
  bash scripts/clear_dialog.sh >/dev/null 2>&1 || true
  python3 scripts/find_and_tap.py "كلمة المرور" && adb shell input text "${QA_PASSWORD//!/\\!}"
  adb shell input keyevent 4
  sleep 2
  bash scripts/clear_dialog.sh >/dev/null 2>&1 || true
  python3 scripts/find_and_tap.py "دخول"
  # بنستنى لحد ٦٠ ثانية بدل ١٦ — المحاكي بيبطأ وبيمرّ بـANR، والدخول محتاج وقته
  # ١٢٠ ثانية مش ٦٠ (٢/١): تسجيل الدخول تحت حمل Supabase بياخد وقت، والاختبار ده بيقيس
  # إن الدخول الجديد بيوصل للموجز — مش سرعة الرد.
  for i in $(seq 1 24); do
    sleep 5
    bash scripts/clear_dialog.sh >/dev/null 2>&1 || true
    kind=$(screen_kind)
    BYTES=$(wc -c < shots/verify-home.xml 2>/dev/null || echo 0)
    HEADS=$(grep -o 'content-desc="[^"]*"' shots/verify-home.xml 2>/dev/null | head -6 | tr '\n' ' ')
    if [ -z "$HEADS" ]; then HEADS=$(grep -o 'text="[^"]*"' shots/verify-home.xml 2>/dev/null | head -6 | tr '\n' ' '); fi
    echo "LOGIN_WAIT attempt=$n step=$i screen=$kind bytes=$BYTES texts=$HEADS"
    if [ "$kind" = "home" ]; then return 0; fi
  done
  return 1
}

echo "=== V0) real login with the QA account ==="
LOGIN_OK=0
for a in 1 2 3; do
  echo "LOGIN_ATTEMPT n=$a"
  if login_once "$a"; then
    LOGIN_OK=1
    echo "LOGIN_OK"
    echo "LOGIN_RETRY ok=true attempts=$a"
    break
  fi
  echo "LOGIN_RETRY ok=false attempts=$a"
done
if [ "$LOGIN_OK" != "1" ]; then
  echo "LOGIN_FAILED attempts=3"
  FAIL=1
fi

echo "=== V1) profile from a link (row 289) ==="
DEEPLINK_OK=0
if [ "$LOGIN_OK" = "1" ]; then
  for d in 1 2; do
    bash scripts/ensure_app.sh
    adb logcat -c >/dev/null 2>&1 || true
    adb shell am force-stop $PKG
    sleep 2
    adb shell am start -a android.intent.action.VIEW -d "wanas://u/wanasskel062697" $PKG >/dev/null 2>&1 && echo "DEEPLINK_PROFILE_LAUNCHED attempt=$d"
    # نافذة الانتظار ١٠٠ ثانية مش ٣٢: الشاشة بتعمل ٣ نداءات ورا بعض (البروفايل · منشوراته · المتابَعين)
    # وكل نداء ليه ٣٠ ثانية قراءة، فتحت الحمل ٣٢ ثانية مش كفاية واللقطة تطلع حمرا وهي شغالة.
    for w in $(seq 1 25); do
      sleep 4
      adb logcat -d | grep -a "WanasDeepLink" | tail -8 > shots/deeplink-profile-log.txt || true
      if grep -q "DEEPLINK_PROFILE username=wanasskel062697 .*found=true" shots/deeplink-profile-log.txt; then
        DEEPLINK_OK=1
        break
      fi
    done
    cat shots/deeplink-profile-log.txt
    if [ "$DEEPLINK_OK" = "1" ]; then
      echo "DEEPLINK_PROFILE_OK attempts=$d"
      break
    fi
    echo "DEEPLINK_PROFILE_RETRY ok=false attempt=$d"
  done
else
  echo "DEEPLINK_PROFILE_SKIPPED reason=no_login"
fi
if [ "$DEEPLINK_OK" != "1" ]; then
  echo "DEEPLINK_PROFILE_FAILED"
  FAIL=1
fi
bash scripts/clear_dialog.sh >/dev/null 2>&1 || true
adb shell uiautomator dump /sdcard/dl.xml >/dev/null 2>&1
adb shell cat /sdcard/dl.xml > shots/deeplink-profile.xml 2>/dev/null || true
grep -q "شاشة بروفايل من رابط" shots/deeplink-profile.xml && echo "DEEPLINK_PROFILE_UI_ON_SCREEN" || echo "DEEPLINK_PROFILE_UI_DIAGNOSTIC ok=false"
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
# الدليل الحاسم = ماركر التطبيق نفسه (UPDATE_GATE_BLOCKED) + إن الشاشة اتغيّرت.
# لقطة uiautomator بتفشل وهي بتدي "could not get idle state" وقت ما التطبيق مشغول،
# فبنستخدمها لو نجحت، وإلا الماركر + تغيّر الشاشة هما الدليل.
UPDATE_GATE_OK=0
for a in 1 2 3; do
  adb logcat -c >/dev/null 2>&1 || true
  adb shell am force-stop $PKG
  sleep 2
  adb exec-out screencap -p > "shots/gate-before-$a.png" 2>/dev/null || true
  adb shell am start -n $PKG/app.wanas.MainActivity --es wanasDebugMinVersion 2.1.0 >/dev/null 2>&1 && echo "UPDATE_GATE_LAUNCHED attempt=$a"
  UI_TEXT=0
  for w in $(seq 1 10); do
    sleep 4
    bash scripts/clear_dialog.sh >/dev/null 2>&1 || true
    adb shell uiautomator dump /sdcard/ug.xml >/dev/null 2>&1
    adb shell cat /sdcard/ug.xml > shots/update-gate.xml 2>/dev/null || true
    if grep -q "شاشة تحديث التطبيق" shots/update-gate.xml; then UI_TEXT=1; break; fi
    if grep -q "UPDATE_GATE_BLOCKED" shots/update-gate-log.txt 2>/dev/null; then break; fi
  done
  adb logcat -d | grep -a "WanasUpdate" | tail -6 > shots/update-gate-log.txt || true
  adb exec-out screencap -p > "shots/gate-after-$a.png" 2>/dev/null || true
  CHANGED=0
  if [ -s "shots/gate-before-$a.png" ] && [ -s "shots/gate-after-$a.png" ]; then
    cmp -s "shots/gate-before-$a.png" "shots/gate-after-$a.png" || CHANGED=1
  fi
  BLOCKED=0
  grep -q "UPDATE_GATE_BLOCKED" shots/update-gate-log.txt && BLOCKED=1
  echo "UPDATE_GATE_ATTEMPT attempt=$a blocked=$BLOCKED screen_changed=$CHANGED ui_text=$UI_TEXT"
  if [ "$BLOCKED" = "1" ] && { [ "$UI_TEXT" = "1" ] || [ "$CHANGED" = "1" ]; }; then
    UPDATE_GATE_OK=1
    echo "UPDATE_GATE_UI ok=true attempts=$a blocked=1 screen_changed=$CHANGED ui_text=$UI_TEXT"
    break
  fi
  echo "UPDATE_GATE_UI ok=false attempts=$a blocked=$BLOCKED screen_changed=$CHANGED ui_text=$UI_TEXT"
done
cat shots/update-gate-log.txt
grep -q "min=2.1.0 block=true minSource=debug" shots/update-gate-log.txt && echo "UPDATE_GATE_BLOCKED_BY_MIN" || echo "UPDATE_GATE_BLOCK_DIAGNOSTIC ok=false"
grep -q "تحديث الآن" shots/update-gate.xml && echo "UPDATE_BUTTON_ON_SCREEN" || echo "UPDATE_BUTTON_DIAGNOSTIC ok=false"
grep -q "حاول تاني" shots/update-gate.xml && echo "UPDATE_RETRY_ON_SCREEN" || echo "UPDATE_RETRY_DIAGNOSTIC ok=false"
adb shell am force-stop $PKG
[ "$UPDATE_GATE_OK" = "1" ] || FAIL=1

echo "=== V4) maintenance screen ==="
MAINTENANCE_OK=0
for a in 1 2 3; do
  adb logcat -c >/dev/null 2>&1 || true
  adb shell am force-stop $PKG
  sleep 2
  adb exec-out screencap -p > "shots/mt-before-$a.png" 2>/dev/null || true
  adb shell am start -n $PKG/app.wanas.MainActivity --es wanasDebugGate maintenance --es wanasDebugMaintenanceMessage "'بنرجع بعد ساعة'" --es wanasDebugMaintenanceUntil "'2026-12-27 02:00'" >/dev/null 2>&1 && echo "MAINTENANCE_LAUNCHED attempt=$a"
  UI_TEXT=0
  for w in $(seq 1 10); do
    sleep 4
    bash scripts/clear_dialog.sh >/dev/null 2>&1 || true
    adb shell uiautomator dump /sdcard/mt.xml >/dev/null 2>&1
    adb shell cat /sdcard/mt.xml > shots/maintenance.xml 2>/dev/null || true
    if grep -q "شاشة صيانة" shots/maintenance.xml; then UI_TEXT=1; break; fi
    if grep -q "MAINTENANCE_FORCED" shots/maintenance-log.txt 2>/dev/null; then break; fi
  done
  adb logcat -d | grep -a "WanasMaintenance" | tail -5 > shots/maintenance-log.txt || true
  adb exec-out screencap -p > "shots/mt-after-$a.png" 2>/dev/null || true
  CHANGED=0
  if [ -s "shots/mt-before-$a.png" ] && [ -s "shots/mt-after-$a.png" ]; then
    cmp -s "shots/mt-before-$a.png" "shots/mt-after-$a.png" || CHANGED=1
  fi
  FORCED=0
  grep -q "MAINTENANCE_FORCED debug=true" shots/maintenance-log.txt && FORCED=1
  echo "MAINTENANCE_ATTEMPT attempt=$a forced=$FORCED screen_changed=$CHANGED ui_text=$UI_TEXT"
  if [ "$FORCED" = "1" ] && { [ "$UI_TEXT" = "1" ] || [ "$CHANGED" = "1" ]; }; then
    MAINTENANCE_OK=1
    echo "MAINTENANCE_UI ok=true attempts=$a forced=1 screen_changed=$CHANGED ui_text=$UI_TEXT"
    break
  fi
  echo "MAINTENANCE_UI ok=false attempts=$a forced=$FORCED screen_changed=$CHANGED ui_text=$UI_TEXT"
done
cat shots/maintenance-log.txt
grep -q "MAINTENANCE_FORCED debug=true" shots/maintenance-log.txt && echo "MAINTENANCE_SHOWN" || echo "MAINTENANCE_NOT_SHOWN"
grep -q "حاول تاني" shots/maintenance.xml && echo "MAINTENANCE_RETRY_ON_SCREEN" || echo "MAINTENANCE_RETRY_DIAGNOSTIC ok=false"
adb shell am force-stop $PKG
[ "$MAINTENANCE_OK" = "1" ] || FAIL=1

echo "VERIFY_SHOTS_DONE"
if [ "$FAIL" != "0" ]; then
  echo "VERIFY_SHOTS_FAILED login_or_deeplink_or_gate=1"
  exit 1
fi
echo "VERIFY_SHOTS_OK login=1 deeplink=1 update_gate=1 maintenance=1"
