#!/usr/bin/env bash
# لقطات الراوتس الجديدة بس — دخول سريع + ٧ راوتس، من غير سويت الـ٣٠ شاشة.
# الهدف: لقطة غرفة المجلس تطلع في ~٤ دقايق مهما حصل في السويت الطويلة.
PKG=app.wanas
mkdir -p shots
adb install -r apk/app-debug.apk
adb shell settings put global window_animation_scale 0 || true
adb shell cmd uimode night yes || true
bash scripts/ensure_app.sh || true

echo "##### routes-only: login"
adb shell am force-stop $PKG
adb shell monkey -p $PKG -c android.intent.category.LAUNCHER 1 >/dev/null 2>&1
bash scripts/wait_home.sh || true
sleep 10
bash scripts/clear_dialog.sh || true
python3 scripts/find_and_tap.py "البريد الإلكتروني" && adb shell input text "$QA_EMAIL"
python3 scripts/find_and_tap.py "كلمة المرور" && adb shell input text "${QA_PASSWORD//!/\\!}"
adb shell input keyevent 4
sleep 2
python3 scripts/find_and_tap.py "دخول"
sleep 14
adb shell uiautomator dump /sdcard/chk.xml >/dev/null 2>&1
if adb shell cat /sdcard/chk.xml | grep -q "الموجز"; then
  echo "LOGIN_OK"
else
  echo "LOGIN_FAILED — محاولة تانية"
  adb shell am force-stop $PKG
  sleep 3
  adb shell monkey -p $PKG -c android.intent.category.LAUNCHER 1 >/dev/null 2>&1
  bash scripts/wait_home.sh || true
  sleep 20
  bash scripts/clear_dialog.sh || true
  python3 scripts/find_and_tap.py "البريد الإلكتروني" && adb shell input text "$QA_EMAIL"
  python3 scripts/find_and_tap.py "كلمة المرور" && adb shell input text "${QA_PASSWORD//!/\\!}"
  adb shell input keyevent 4
  sleep 2
  python3 scripts/find_and_tap.py "دخول"
  sleep 18
  adb shell uiautomator dump /sdcard/chk.xml >/dev/null 2>&1
  if adb shell cat /sdcard/chk.xml | grep -q "الموجز"; then
    echo "LOGIN_RETRY ok=true"
  else
    echo "LOGIN_RETRY ok=false — اللقطات دي مش دليل، مش هتتبعت"
  fi
fi
adb exec-out screencap -p > shots/route-00-home.png

# آخر القايمة: الفاب (زر النشر) مش لازم يغطي أي زرار في آخر منشور.
# بنلف لحد ما الصورة تبقى ثابتة (يعني مفيش سكرول تاني) — الحركات متقفلة فالفرق معناه إننا وصلنا لآخر حاجة.
PREV=""
END_OK=false
for i in $(seq 1 25); do
  adb shell input swipe 540 1700 540 600 200
  sleep 1
  adb exec-out screencap -p > /tmp/feed-cur.png
  CUR=$(md5sum /tmp/feed-cur.png | cut -d' ' -f1)
  if [ -n "$PREV" ] && [ "$CUR" = "$PREV" ]; then
    END_OK=true
    echo "FEED_END_REACHED ok=true swipes=$i"
    break
  fi
  PREV="$CUR"
done
if [ "$END_OK" != "true" ]; then echo "FEED_END_REACHED ok=false swipes=25"; fi
cp /tmp/feed-cur.png shots/route-00-home-end.png
echo "ROUTE_SHOT / (end of feed) -> shots/route-00-home-end.png"

# النص العربي من شجرة الواجهة نفسها، مش من صورة: اللقطات المصغّرة بتخلّي الحروف تلتحم
adb shell am force-stop $PKG || true
adb shell am start -n $PKG/.MainActivity >/dev/null 2>&1 || true
sleep 12
adb shell uiautomator dump /sdcard/home.xml >/dev/null 2>&1 || true
adb shell cat /sdcard/home.xml > shots/home-ui.xml 2>/dev/null || true
if grep -q "تنزيل" shots/home-ui.xml; then echo "HOME_LABEL_DL ok=true"; else echo "HOME_LABEL_DL ok=false"; fi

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
  adb shell pm grant $PKG $PERM >/dev/null 2>&1 && echo "PERM_GRANTED $PERM" || echo "PERM_GRANT_FAILED $PERM"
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
