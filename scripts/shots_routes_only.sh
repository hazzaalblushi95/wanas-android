#!/usr/bin/env bash
# لقطات الراوتس الجديدة بس — دخول سريع + ٧ راوتس، من غير سويت الـ٣٠ شاشة.
# الهدف: لقطة غرفة المجلس تطلع في ~٤ دقايق مهما حصل في السويت الطويلة.
PKG=app.wanas
mkdir -p shots
adb install -r apk/app-debug.apk
adb shell settings put global window_animation_scale 0 || true
adb shell cmd uimode night yes || true
bash scripts/ensure_app.sh || true

mkdir -p shots
# دايلوجات النظام (ANR) مش جزء من التطبيق وبتغطي الشاشة في اللقطات وفي الفحص
adb shell settings put global hide_error_dialogs 1 >/dev/null 2>&1 || true
: > shots/markers.txt
mark () { echo "$1" | tee -a shots/markers.txt; }

# دايلوج النظام ("Pixel Launcher isn't responding") بيقعد فوق التطبيق ويخلي كل فحص
# يقرا الدايلوج بدل الشاشة. بنقفله ونعيد القراءة قبل أي حكم.
dump_ui () {
  local out="$1"
  local t
  for t in 1 2 3; do
    bash scripts/clear_dialog.sh >/dev/null 2>&1 || true
    adb shell uiautomator dump /sdcard/ui.xml >/dev/null 2>&1 || true
    adb shell cat /sdcard/ui.xml > "$out" 2>/dev/null || true
    if ! grep -q "isn't responding" "$out" 2>/dev/null; then return 0; fi
    sleep 3
  done
  return 0
}

# بند ٢٢٩: بوابة قواعد المجتمع أول دخول — بنمر منها زي المستخدم (بنضغط أوافق)
pass_rules_gate () {
  dump_ui /tmp/gate-check.xml
  if grep -q "أوافق على القواعد" /tmp/gate-check.xml 2>/dev/null; then
    mark "RULES_GATE_FIRST_OPEN ok=true"
    python3 scripts/find_and_tap.py "أوافق على القواعد" >/dev/null 2>&1 || true
    sleep 5
    dump_ui /tmp/gate-after.xml
    if grep -q "أوافق على القواعد" /tmp/gate-after.xml 2>/dev/null; then
      mark "RULES_GATE_PASSED ok=false"
    else
      mark "RULES_GATE_PASSED ok=true"
    fi
  else
    mark "RULES_GATE_FIRST_OPEN ok=false"
  fi
}

echo "##### routes-only: login بالتوكن (مش بالكتابة) — الكتابة كانت بتتلخبط لما النظام يطلع دايلوج ANR"
TOK=$(python3 scripts/get_token.py 2>/dev/null | head -1)
adb shell am force-stop $PKG
adb shell monkey -p $PKG -c android.intent.category.LAUNCHER 1 >/dev/null 2>&1
bash scripts/wait_home.sh >/dev/null 2>&1 || true
bash scripts/clear_dialog.sh || true

login_with_typing () {
  python3 scripts/find_and_tap.py "البريد الإلكتروني" && adb shell input text "$QA_EMAIL"
  python3 scripts/find_and_tap.py "كلمة المرور" && adb shell input text "${QA_PASSWORD//!/\\!}"
  adb shell input keyevent 4
  sleep 2
  python3 scripts/find_and_tap.py "دخول"
  sleep 14
}

if [ -n "$TOK" ]; then
  adb logcat -c >/dev/null 2>&1 || true
  adb shell "am start -a android.intent.action.VIEW -d 'wanas://auth-callback#access_token=$TOK&refresh_token=ci-probe' -p $PKG" > shots/auth-start.txt 2>&1 || true
  sleep 12
  adb logcat -d > shots/auth.txt 2>/dev/null || true
  if grep -aq "AUTH_CALLBACK_SAVED ok=true" shots/auth.txt; then mark "AUTH_CALLBACK ok=true"; else mark "AUTH_CALLBACK ok=false"; fi
  bash scripts/clear_dialog.sh || true
  # مفيش إعادة تشغيل هنا: التطبيق لازم يوجّه للرئيسية لوحده أول ما يحفظ الجلسة.
  # لو احتاج restart يبقى ده عطل في التطبيق، والماركر تحت هو اللي بيثبته.
  bash scripts/wait_home.sh >/dev/null 2>&1 || true
  # البوابة ممكن تكون ظاهرة بعد الرابط (أول دخول) — بنمر منها قبل ما نحكم
  pass_rules_gate
  dump_ui shots/after-link.xml
  if grep -q "الموجز" shots/after-link.xml 2>/dev/null; then
    mark "HOME_AFTER_LINK ok=true"
  else
    mark "HOME_AFTER_LINK ok=false"
  fi
fi

pass_rules_gate
dump_ui shots/login-check.xml
if grep -q "الموجز" shots/login-check.xml 2>/dev/null; then
  mark "LOGIN_OK"
else
  echo "LOGIN_FALLBACK — محاولة دخول بالكتابة"
  bash scripts/clear_dialog.sh || true
  login_with_typing
  bash scripts/wait_home.sh >/dev/null 2>&1 || true
  dump_ui shots/login-check2.xml
  if grep -q "الموجز" shots/login-check2.xml 2>/dev/null; then
    mark "LOGIN_RETRY ok=true"
  else
    mark "LOGIN_RETRY ok=false"
    echo "اللقطات دي مش دليل — التطبيق مش على الرئيسية"
  fi
fi

# الرئيسية مش بتتصور غير لما تكون الرئيسية فعلًا (مش شاشة دخول ولا دايلوج نظام)
pass_rules_gate
if grep -q "LOGIN_OK\|LOGIN_RETRY ok=true" shots/markers.txt; then
  adb exec-out screencap -p > shots/route-00-home.png
  mark "HOME_REAL ok=true"
else
  adb exec-out screencap -p > shots/route-00-home.png
  mark "HOME_REAL ok=false"
fi

# آخر القايمة: الفاب (زر النشر) مش لازم يغطي أي زرار في آخر منشور.
# بنلف لحد ما الصورة تبقى ثابتة (يعني مفيش سكرول تاني) — الحركات متقفلة فالفرق معناه إننا وصلنا لآخر حاجة.
PREV=""
END_OK=false
for i in $(seq 1 45); do
  adb shell input swipe 540 1800 540 400 150
  sleep 1
  adb exec-out screencap -p > /tmp/feed-cur.png
  CUR=$(md5sum /tmp/feed-cur.png | cut -d' ' -f1)
  if [ -n "$PREV" ] && [ "$CUR" = "$PREV" ]; then
    END_OK=true
    mark "FEED_END_REACHED ok=true swipes=$i"
    break
  fi
  PREV="$CUR"
done
if [ "$END_OK" != "true" ]; then mark "FEED_END_REACHED ok=false swipes=45"; fi
cp /tmp/feed-cur.png shots/route-00-home-end.png
echo "ROUTE_SHOT / (end of feed) -> shots/route-00-home-end.png"

# النص العربي من شجرة الواجهة نفسها، مش من صورة: اللقطات المصغّرة بتخلّي الحروف تلتحم
adb shell am force-stop $PKG || true
adb shell am start -n $PKG/.MainActivity >/dev/null 2>&1 || true
sleep 12
DL_OK=false
for try in 1 2 3; do
  bash scripts/wait_home.sh >/dev/null 2>&1 || true
  # منشور نصي ملوش زر تنزيل — بننزل خطوة لحد ما يظهر منشور فيه ميديا
  if [ "$try" -gt 1 ]; then adb shell input swipe 540 1700 540 700 200; sleep 3; fi
  dump_ui shots/home-ui.xml
  if grep -q "تنزيل" shots/home-ui.xml; then DL_OK=true; break; fi
  sleep 5
done
if [ "$DL_OK" = "true" ]; then mark "HOME_LABEL_DL ok=true"; else mark "HOME_LABEL_DL ok=false"; fi

# شيت «مين تفاعل» من ضغطة حقيقية: المستخدم بيدوس على عدّاد التفاعلات في الموجز.
# البوست اللي عنده تفاعلات بس هو اللي بيظهر فيه العدّاد (content-desc="مين تفاعل").
# لو مفيش ولا بوست بتفاعلات، الران يبقى أحمر — مفيش تعدية بالصمت.
adb shell am force-stop $PKG || true
adb shell am start -n $PKG/.MainActivity >/dev/null 2>&1 || true
sleep 12
bash scripts/wait_home.sh >/dev/null 2>&1 || true
pass_rules_gate
# تنظيف بذرة التفاعل في نفس الران مهما حصل (نجاح أو فشل) — بالـid المحفوظ
trap 'python3 scripts/clear_reaction.py || true' EXIT
REACTORS_OK=false
for try in 1 2 3 4 5 6 7 8 9 10 11 12; do
  dump_ui shots/reactors-home.xml
  if grep -q 'content-desc="مين تفاعل"' shots/reactors-home.xml; then
    python3 scripts/find_and_tap.py "مين تفاعل" >/dev/null 2>&1 || true
    sleep 4
    dump_ui shots/reactors-sheet.xml
    if grep -q "اللي تفاعلوا" shots/reactors-sheet.xml; then
      REACTORS_OK=true
      break
    fi
  fi
  # مفيش عدّاد على الشاشة — ننزل لحد ما يظهر بوست عليه تفاعلات
  adb shell input swipe 540 1700 540 800 200
  sleep 3
done
adb exec-out screencap -p > shots/route-reactors.png || true
# لوج التطبيق: بيثبت هل الموجز شاف تفاعلات أصلًا ولا لأ (HOME_REACTIONS)
adb logcat -d > shots/routes-logcat.txt 2>/dev/null || true
grep -a "HOME_REACTIONS" shots/routes-logcat.txt | tail -3 || true
if [ "$REACTORS_OK" = "true" ]; then
  mark "REACTORS_SHEET ok=true"
else
  mark "REACTORS_NO_POST swipes=12"
  mark "REACTORS_SHEET ok=false"
  if grep -q "REACTION_SEED ok=true" shots/seed.log 2>/dev/null && grep -q "ids=0" shots/seed.log 2>/dev/null; then
    mark "REACTORS_NO_SEED reason=seed_created_nothing"
  elif [ -s shots/reaction-seed.json ]; then
    mark "REACTORS_NO_SEED reason=seed_present_but_counter_missing"
  else
    mark "REACTORS_NO_SEED reason=seed_refused"
  fi
fi

# رجوع الدخول: التطبيق يتفتح برابط فيه توكن حقيقي، ولازم يحفظ الجلسة ويفتح /auth-callback
TOK=$(python3 scripts/get_token.py 2>/dev/null | head -1)
if [ -n "$TOK" ]; then
  adb logcat -c >/dev/null 2>&1 || true
  adb shell am force-stop $PKG
  # الاقتباس جوّه أمر الجهاز ضروري: من غيره الـ& بتقسم الأمر على شل الأندرويد
  adb shell "am start -a android.intent.action.VIEW -d 'wanas://auth-callback#access_token=$TOK&refresh_token=ci-probe' -p $PKG" > shots/auth-start.txt 2>&1 || true
  cat shots/auth-start.txt | head -3
  sleep 12
  adb logcat -d > shots/auth.txt 2>/dev/null || true
  echo "AUTH_LOGCAT lines=$(grep -ac '' shots/auth.txt || true)"
  grep -a "WanasAuth\|AUTH_CALLBACK\|WanasRoutes" shots/auth.txt | tail -8 | cut -c1-170 || true
  grep -a "AndroidRuntime\|FATAL" shots/auth.txt | tail -3 | cut -c1-170 || true
  if grep -aq "AUTH_CALLBACK_SAVED ok=true" shots/auth.txt; then echo "AUTH_CALLBACK ok=true"; else echo "AUTH_CALLBACK ok=false"; fi
else
  echo "AUTH_CALLBACK ok=skip (no token)"
fi


eval "$(python3 scripts/pick_route_ids.py)"
echo "ROUTE_IDS ROOM=$ROOM POST=$POST"

shot_route () {
  local route="$1"; local label="$2"; local wait="${3:-9}"
  timeout 60 adb shell am force-stop $PKG || true
  timeout 60 adb shell am start -n $PKG/.MainActivity --es wanasDebugRoute "$route" >/dev/null 2>&1 || true
  sleep "$wait"
  bash scripts/clear_dialog.sh >/dev/null 2>&1 || true
  timeout 60 adb exec-out screencap -p > "shots/route-${label}.png" || true
  echo "ROUTE_SHOT $route -> shots/route-${label}.png"
}

# صلاحيات المايك/الكاميرا — من غيرها شاشة المجلس بتفتح دايالوج إذن ومش بتتصل
for PERM in android.permission.RECORD_AUDIO android.permission.CAMERA android.permission.POST_NOTIFICATIONS; do
  adb shell pm grant $PKG $PERM >/dev/null 2>&1 && echo "PERM_GRANTED $PERM" || echo "PERM_GRANT_DIAGNOSTIC ok=false perm=$PERM"
done

if [ -n "$LIVE" ]; then
  # المضيف = الحساب الاختباري → شاشة اللايف بتتصل بـLiveKit لوحدها. ده إثبات الصوت من التطبيق.
  adb logcat -c >/dev/null 2>&1 || true
  shot_route "/live/$LIVE" live
  sleep 6
  adb logcat -d > shots/voice-live.txt 2>/dev/null || true
  LVLINES=$(grep -ac "WanasVoice" shots/voice-live.txt || true)
  echo "VOICE_LIVE_CLIENT lines=$LVLINES"
  grep -a "WanasVoice" shots/voice-live.txt | tail -10 | cut -c1-190 || true
  if grep -aq "WanasVoice: connected" shots/voice-live.txt; then echo "VOICE_LIVE_CONNECTED ok=true"; else echo "VOICE_LIVE_CONNECTED ok=false"; fi
else
  echo "ROUTE_SKIP live (no live id)"
fi
if [ -n "$ROOM" ]; then
  # نلتقط لوج الصوت حوالين فتح غرفة المجلس — إثبات هل التطبيق بيحاول يتصل بـLiveKit
  adb logcat -c >/dev/null 2>&1 || true
  shot_route "/council/$ROOM" council
  sleep 5
  adb logcat -d > shots/voice.txt 2>/dev/null || true
  VOICE_LINES=$(grep -ac "WanasVoice" shots/voice.txt || true)
  echo "VOICE_CLIENT lines=$VOICE_LINES"
  grep -a "WanasVoice" shots/voice.txt | tail -8 | cut -c1-180 || true
  if grep -aq "WanasVoice: connected" shots/voice.txt; then echo "VOICE_CONNECTED ok=true"; else echo "VOICE_CONNECTED ok=false"; fi
else
  echo "ROUTE_SKIP council (no room id)"
fi
shot_route "/discover" discover
shot_route "/saved" saved
shot_route "/notifications" notifications
shot_route "/profile-extras" profile-extras
shot_route "/stories" stories
if [ -n "$POST" ]; then shot_route "/post/$POST" post; else echo "ROUTE_SKIP post (no post id)"; fi

# الـ١٨ شاشة الإضافية — بتتصور بس لما SHOTS_ALL=1 (الافتراضي: الأساسية بس، عشان خطوة المحاكي تفضل قصيرة)
if [ "${SHOTS_ALL:-0}" = "1" ]; then
echo "SHOTS_ALL on — بصوّر كل الراوتس"
for pair in "/guide:guide" "/stamps:stamps" "/safety:safety" "/support:support" \
            "/community-rules:community-rules" "/on-this-day:on-this-day" "/ideas:ideas" \
            "/whatsnew:whatsnew" "/sounds:sounds" "/stickers:stickers" "/help:help" \
            "/legal:legal" "/edit-post:edit-post" "/wellbeing:wellbeing" "/glossary:glossary" \
            "/mod-notice:mod-notice" "/quiet-mode:quiet-mode" "/content-settings:content-settings"; do
  if [ "${pair##*:}" = "ideas" ]; then
    shot_route "${pair%%:*}" "${pair##*:}" 25
  else
    shot_route "${pair%%:*}" "${pair##*:}"
  fi
done
else
  echo "ROUTE_SKIP extra screens (SHOTS_ALL not set)"
fi

# بند ٢٢٩: بوابة قواعد المجتمع أول دخول — على حساب QA2 بس،
# عشان مايبقىش تصفير وقبول متوازيين على نفس الحساب مع جوب الاختبارات
python3 scripts/reset_rules_acceptance.py --account qa2 2>&1 | tail -1 | tee -a shots/markers.txt || true
TOK2=$(python3 scripts/get_token.py --account qa2 2>/dev/null | head -1)
if [ -n "$TOK2" ]; then
  adb shell am force-stop $PKG
  adb shell "am start -a android.intent.action.VIEW -d 'wanas://auth-callback#access_token=$TOK2&refresh_token=ci-probe' -p $PKG" >/dev/null 2>&1 || true
  sleep 14
  dump_ui shots/rules-gate.xml
  adb exec-out screencap -p > shots/route-rules-gate.png
  if grep -q "أوافق على القواعد" shots/rules-gate.xml 2>/dev/null; then mark "RULES_GATE ok=true"; else mark "RULES_GATE ok=false"; fi
  python3 scripts/find_and_tap.py "أوافق على القواعد" >/dev/null 2>&1 || true
  sleep 6
  dump_ui shots/rules-after.xml
  if grep -q "الموجز" shots/rules-after.xml 2>/dev/null; then mark "RULES_GATE_ACCEPT ok=true"; else mark "RULES_GATE_ACCEPT ok=false"; fi
else
  mark "RULES_GATE ok=skip (no qa2 token)"
  mark "RULES_GATE_ACCEPT ok=skip"
fi


# تحقق نصي من شجرة الواجهة: أسماء التفاعلات الصح (الصورة المضغوطة بتخلي الحروف تتلخبط)
adb shell am force-stop $PKG || true
adb shell am start -n $PKG/.MainActivity --es wanasDebugRoute "/sounds" >/dev/null 2>&1 || true
sleep 12
adb shell uiautomator dump /sdcard/snd.xml >/dev/null 2>&1 || true
adb shell cat /sdcard/snd.xml > shots/sounds-ui.xml 2>/dev/null || true
for NAME in "ونسّتني" "سخسخني"; do
  if grep -q "$NAME" shots/sounds-ui.xml; then echo "SOUND_NAME ok=true name=$NAME"; else echo "SOUND_NAME ok=false name=$NAME"; fi
done

ls -la shots/route-*.png 2>/dev/null || true
echo "ROUTES_DONE"
