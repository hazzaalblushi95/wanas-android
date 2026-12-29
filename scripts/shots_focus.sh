#!/usr/bin/env bash
# ملاحظة: السكربت ده مش مستخدم من الووركفلو دلوقتي (اللي بيتشغّل: shots_routes_only.sh
# وshots_verify.sh). الماركرات _FAILED/_MISSING اللي جواه تشخيصية — مش بتوقف ران.
# سويت مركزة: الشاشات اللي محتاجة دليل بس — أسرع بكتير من السويت الكاملة وبتبلّغ صح.
PKG=app.wanas
mkdir -p shots
adb install -r apk/app-debug.apk
adb shell settings put global window_animation_scale 0 || true
adb shell cmd uimode night yes || true

bash scripts/ensure_app.sh
echo "=== 0) cold start + logcat (ليه التطبيق مش بيطلع في المقدمة) ==="
adb shell am force-stop $PKG
adb shell monkey -p $PKG -c android.intent.category.LAUNCHER 1 >/dev/null 2>&1
sleep 25
adb shell dumpsys activity activities | grep -E "ResumedActivity" > shots/start-activity.txt 2>/dev/null || true
cat shots/start-activity.txt
adb logcat -d > shots/logcat-start.txt 2>/dev/null || true
adb exec-out screencap -p > shots/00-cold-start.png
grep -aE "FATAL EXCEPTION|AndroidRuntime|app.wanas" shots/logcat-start.txt | head -60 || true
echo "##### login"
echo "=== 3) real login with test account ==="
adb shell am force-stop $PKG
adb shell monkey -p $PKG -c android.intent.category.LAUNCHER 1
bash scripts/wait_home.sh
sleep 12
bash scripts/clear_dialog.sh
python3 scripts/find_and_tap.py "البريد الإلكتروني" && adb shell input text "$QA_EMAIL"
python3 scripts/find_and_tap.py "كلمة المرور" && adb shell input text "${QA_PASSWORD//!/\\!}"
adb shell input keyevent 4
sleep 2
adb shell uiautomator dump /sdcard/em.xml >/dev/null 2>&1; adb shell cat /sdcard/em.xml > shots/ui-email-typed.xml
if grep -q "$QA_EMAIL" shots/ui-email-typed.xml; then echo "EMAIL_CHECK_OK"; else echo "EMAIL_CHECK_BAD"; fi
python3 scripts/find_and_tap.py "دخول"
sleep 16
adb shell uiautomator dump /sdcard/chk.xml >/dev/null 2>&1; if adb shell cat /sdcard/chk.xml | grep -q "الموجز"; then echo "LOGIN_OK"; else echo "LOGIN_FAILED"; fi
adb exec-out screencap -p > shots/03-home-dark.png
# بند ٢٨٢: الموجز وفيه بوست الكاروسيل بالصور الحقيقية (اتزرع قبل المحاكي)
echo "##### media carousel"
# البوست المزروع مش بالضرورة أول واحد — بنمرّر لحد ما يبان
# ⚠️ ممنوع نطابق كلمة «كاروسيل» لوحدها: فيها semantics على أي بوست ميديا (اتلقطت مرة على بوست تاني).
# المطابقة على نص البوست المزروع نفسه + مؤشر الصفحتين 1/2 (البوست المزروع فيه صورتين بالظبط).
# بنمرّر لحد ما البوست **والمؤشر 1/2** يبانوا مع بعض — مش البوست لوحده
MEDIA_OK=0
for k in 1 2 3 4 5 6 7 8 9 10; do
  adb shell uiautomator dump /sdcard/mc.xml >/dev/null 2>&1
  adb shell cat /sdcard/mc.xml > shots/media-carousel.xml 2>/dev/null || true
  if grep -q "بوست كاروسيل بصورتين" shots/media-carousel.xml; then
    if grep -q "1/2" shots/media-carousel.xml; then MEDIA_OK=1; break; fi
    MEDIA_OK=2
  fi
  adb shell input swipe 540 1400 540 750 300
  sleep 3
done
# البوست بيتلقط وهو نص الشاشة: من غير كده بيتقص تحت والصفحة 1/2 مش بتبان
sleep 3
adb exec-out screencap -p > shots/07media-carousel.png
if [ "$MEDIA_OK" = "1" ]; then echo "MEDIA_CAROUSEL_ON_SCREEN"; else echo "MEDIA_CAROUSEL_MISSING ok=$MEDIA_OK"; fi
# الصورة التانية في الكاروسيل: سحب أفقي على الپيدجر وتأكيد 2/2
if [ "$MEDIA_OK" = "1" ]; then
  adb shell input swipe 640 850 150 850 300
  sleep 3
  adb shell uiautomator dump /sdcard/mc3.xml >/dev/null 2>&1
  adb shell cat /sdcard/mc3.xml > shots/media-carousel-2.xml 2>/dev/null || true
  adb exec-out screencap -p > shots/07media-carousel-2.png
  if grep -q "2/2" shots/media-carousel-2.xml; then echo "MEDIA_CAROUSEL_SECOND_ON_SCREEN"; else echo "MEDIA_CAROUSEL_SECOND_MISSING"; fi
fi
grep -o "بوست كاروسيل بصورتين[^\"]*" shots/media-carousel.xml | head -2 || true
SW=$(adb shell wm size | sed -E 's/.* ([0-9]+)x([0-9]+).*/\1/')
SH=$(adb shell wm size | sed -E 's/.* ([0-9]+)x([0-9]+).*/\2/')
bash scripts/ensure_app.sh
echo "##### squads"
echo "=== 4c19) squads: create, open, members, invite code (row 264) ==="
bash scripts/ensure_app.sh
SQ="Shalla-$RANDOM"
adb shell am force-stop $PKG
adb shell monkey -p $PKG -c android.intent.category.LAUNCHER 1
bash scripts/wait_home.sh
sleep 12
bash scripts/clear_dialog.sh
python3 scripts/find_and_tap.py "الملف الشخصي" && sleep 3
python3 scripts/find_and_tap_deep.py "الشّلة" 6 && sleep 4 && echo "SQUADS_OPENED"
adb exec-out screencap -p > shots/07at-squads.png
adb logcat -d | grep -a "WanasSquad" | tail -5 > shots/squads-log.txt || true
cat shots/squads-log.txt
python3 scripts/find_and_tap.py "أنشئ شلّة" && sleep 2 && echo "SQUAD_FORM_OPENED"
python3 scripts/type_into.py "اسم الشلّة" "$SQ" || echo "SQUAD_TYPE_FAILED"
adb shell input keyevent 111; sleep 2
adb shell uiautomator dump /sdcard/sqname.xml >/dev/null 2>&1; adb shell cat /sdcard/sqname.xml > shots/squad-name.xml
grep -q "$SQ" shots/squad-name.xml && echo "SQUAD_NAME_TYPED" || echo "SQUAD_NAME_MISSING"
adb exec-out screencap -p > shots/07au-squad-form.png
python3 scripts/find_and_tap.py "اعمل الشلّة" && sleep 8 && echo "SQUAD_CREATE_TAPPED"
adb logcat -d | grep -a "WanasSquad" | tail -8 > shots/squads-create-log.txt || true
cat shots/squads-create-log.txt
grep -q "create ok=true" shots/squads-create-log.txt && echo "SQUAD_CREATED" || echo "SQUAD_CREATE_FAILED"
adb shell am force-stop $PKG; adb shell monkey -p $PKG -c android.intent.category.LAUNCHER 1; sleep 10
bash scripts/wait_home.sh
bash scripts/clear_dialog.sh
python3 scripts/find_and_tap.py "الملف الشخصي" && sleep 3
python3 scripts/find_and_tap_deep.py "الشّلة" 8 && sleep 4
python3 scripts/find_and_tap_deep.py "صف الشلّة $SQ" 8 || python3 scripts/find_and_tap_deep.py "صف الشلّة" 6
sleep 5 && echo "SQUAD_ROW_OPENED"
adb logcat -d | grep -a "WanasSquad" | tail -8 > shots/squads-detail-log.txt || true
cat shots/squads-detail-log.txt
grep -q "WanasSquad: detail id=" shots/squads-detail-log.txt && echo "SQUAD_MEMBERS_OK" || echo "SQUAD_MEMBERS_FAILED"
adb exec-out screencap -p > shots/07av-squad-detail.png
python3 scripts/find_and_tap.py "انسخ كود الشلّة" && sleep 2 && echo "SQUAD_CODE_COPIED"
adb exec-out screencap -p > shots/07aw-squad-code.png
python3 scripts/find_and_tap.py "رجوع من تفاصيل الشلّة" >/dev/null 2>&1; sleep 2
adb exec-out screencap -p > shots/07ax-squads-list.png

bash scripts/ensure_app.sh
echo "##### pages"
echo "=== 4c20) pages: create + open (row 264) ==="
bash scripts/ensure_app.sh
PG="Wanas-Page-$RANDOM"
HND="wanaspage$RANDOM"
python3 scripts/find_and_tap.py "رجوع من الشلّة" >/dev/null 2>&1; sleep 3
python3 scripts/find_and_tap_deep.py "الصفحات" 6 && sleep 4
# لو الضغطة وقعت على شريط التنقّل، بنسحب ونعيد مرة كمان قبل ما نحكم بالفشل
for attempt in 1 2 3; do
  adb shell uiautomator dump /sdcard/pgcheck.xml >/dev/null 2>&1
  adb shell cat /sdcard/pgcheck.xml > shots/pages-check.xml 2>/dev/null || true
  if grep -q "شاشة الصفحات" shots/pages-check.xml; then echo "PAGES_OPENED"; break; fi
  adb shell input swipe 540 1900 540 1200 300; sleep 2
  python3 scripts/find_and_tap_deep.py "الصفحات" 4 >/dev/null 2>&1; sleep 3
done
adb exec-out screencap -p > shots/07ay-pages.png
python3 scripts/find_and_tap.py "اعمل صفحة" && sleep 2 && echo "PAGE_FORM_OPENED"
python3 scripts/type_into.py "اسم الصفحة" "$PG" || echo "PAGE_TYPE_FAILED"
python3 scripts/type_into.py "هاندل الصفحة" "$HND" || echo "PAGE_HANDLE_TYPE_FAILED"
adb shell input keyevent 111; sleep 2
adb shell uiautomator dump /sdcard/pgname.xml >/dev/null 2>&1; adb shell cat /sdcard/pgname.xml > shots/page-name.xml
grep -q "$HND" shots/page-name.xml && echo "PAGE_NAME_TYPED" || echo "PAGE_NAME_MISSING"
adb exec-out screencap -p > shots/07az-page-form.png
python3 scripts/find_and_tap.py "أنشئ الصفحة" && sleep 8 && echo "PAGE_CREATE_TAPPED"
adb logcat -d | grep -a "WanasPage" | tail -8 > shots/pages-log.txt || true
cat shots/pages-log.txt
grep -q "create ok=true" shots/pages-log.txt && echo "PAGE_CREATED" || echo "PAGE_CREATE_FAILED"
adb shell am force-stop $PKG; adb shell monkey -p $PKG -c android.intent.category.LAUNCHER 1; sleep 10
bash scripts/wait_home.sh
bash scripts/clear_dialog.sh
python3 scripts/find_and_tap.py "الملف الشخصي" && sleep 3
python3 scripts/find_and_tap_deep.py "الصفحات" 8 && sleep 4
for attempt in 1 2 3; do
  adb shell uiautomator dump /sdcard/pgcheck.xml >/dev/null 2>&1
  adb shell cat /sdcard/pgcheck.xml > shots/pages-check.xml 2>/dev/null || true
  if grep -q "شاشة الصفحات" shots/pages-check.xml; then echo "PAGES_REOPENED"; break; fi
  adb shell input swipe 540 1900 540 1200 300; sleep 2
  python3 scripts/find_and_tap_deep.py "الصفحات" 4 >/dev/null 2>&1; sleep 3
done
python3 scripts/find_and_tap_deep.py "صف الصفحة $PG" 8 || python3 scripts/find_and_tap_deep.py "صف الصفحة" 6
sleep 5 && echo "PAGE_ROW_OPENED"
adb logcat -d | grep -a "WanasPage" | tail -6 > shots/pages-detail-log.txt || true
cat shots/pages-detail-log.txt
grep -q "WanasPage: detail id=" shots/pages-detail-log.txt && echo "PAGE_DETAIL_OK" || echo "PAGE_DETAIL_FAILED"
adb exec-out screencap -p > shots/07ba-page-detail.png
python3 scripts/find_and_tap.py "رجوع من تفاصيل الصفحة" >/dev/null 2>&1; sleep 2

bash scripts/ensure_app.sh
echo "##### thanks"
echo "=== 4c28) thank cards (row 269) ==="
bash scripts/ensure_app.sh
adb shell am force-stop $PKG
adb shell monkey -p $PKG -c android.intent.category.LAUNCHER 1
bash scripts/wait_home.sh
sleep 12
bash scripts/clear_dialog.sh
python3 scripts/find_and_tap.py "الملف الشخصي" && sleep 4
for attempt in 1 2 3; do
  python3 scripts/find_and_tap_deep.py "بطاقات شكر" 14 >/dev/null 2>&1; sleep 4
  adb shell uiautomator dump /sdcard/thcheck.xml >/dev/null 2>&1
  adb shell cat /sdcard/thcheck.xml > shots/thanks-check.xml 2>/dev/null || true
  if grep -q "شاشة بطاقات الشكر" shots/thanks-check.xml; then echo "THANKS_OPENED"; break; fi
  adb shell input swipe 540 1900 540 1300 300; sleep 2
done
adb logcat -d | grep -a "WanasThanks: count=" | tail -1 > shots/thanks-log.txt || true
cat shots/thanks-log.txt
grep -q "WanasThanks: count=" shots/thanks-log.txt && echo "THANKS_OK" || echo "THANKS_FAILED"
python3 scripts/find_and_tap.py "بحث عن شخص" >/dev/null 2>&1; sleep 1
adb shell input text "a" 2>/dev/null || true
sleep 4
adb exec-out screencap -p > shots/07bs-thanks.png

# إرسال فعلي للحساب التاني — البحث بيوزر لاتيني، والبطاقة بتتحقق بعد الران
sleep 4
adb exec-out screencap -p > shots/07bs2-thanks-search.png
python3 scripts/find_and_tap_deep.py "شخص " 4 && sleep 2 && echo "THANKS_PICKED"
adb shell input keyevent 111; sleep 1
adb exec-out screencap -p > shots/07bs3-thanks-filled.png
python3 scripts/find_and_tap.py "ابعت البطاقة" && sleep 6 && echo "THANKS_SEND_TAPPED"
adb logcat -d | grep -a "WanasThanks: send" | tail -3 > shots/thanks-send-log.txt || true
cat shots/thanks-send-log.txt
grep -q "WanasThanks: send http=201" shots/thanks-send-log.txt && echo "THANKS_SENT" || echo "THANKS_SEND_FAILED"
adb exec-out screencap -p > shots/07bs4-thanks-sent.png
python3 scripts/find_and_tap.py "رجوع من الشكر" >/dev/null 2>&1; sleep 2

bash scripts/ensure_app.sh
echo "##### creator (بند ٢٨٤)"
echo "=== 4c29) لوحة المنشئ والأرباح ==="
bash scripts/ensure_app.sh
adb shell am force-stop $PKG
adb shell monkey -p $PKG -c android.intent.category.LAUNCHER 1
bash scripts/wait_home.sh
sleep 12
bash scripts/clear_dialog.sh
python3 scripts/find_and_tap.py "الملف الشخصي" && sleep 4
CREATOR_OK=0
for attempt in 1 2 3 4; do
  python3 scripts/find_and_tap_deep.py "لوحة المنشئ" 14 >/dev/null 2>&1; sleep 5
  adb shell uiautomator dump /sdcard/cr.xml >/dev/null 2>&1
  adb shell cat /sdcard/cr.xml > shots/creator.xml 2>/dev/null || true
  if grep -q "بطاقة منشورات" shots/creator.xml; then CREATOR_OK=1; break; fi
  adb shell input swipe 540 1900 540 1300 300; sleep 2
done
adb exec-out screencap -p > shots/07creator.png
adb logcat -d | grep -a "WanasCreator: CREATOR_STATS" | tail -1 > shots/creator-log.txt || true
cat shots/creator-log.txt
if [ "$CREATOR_OK" = "1" ]; then echo "CREATOR_UI_ON_SCREEN"; else echo "CREATOR_UI_MISSING"; fi

echo "##### muted words (بند ٢٨٧)"
echo "=== 4c32) كلمات مكتومة ==="
bash scripts/ensure_app.sh
adb shell am force-stop $PKG
adb shell monkey -p $PKG -c android.intent.category.LAUNCHER 1
bash scripts/wait_home.sh
sleep 12
bash scripts/clear_dialog.sh
python3 scripts/find_and_tap.py "الملف الشخصي" && sleep 4
MW_OK=0
for attempt in 1 2 3 4; do
  python3 scripts/find_and_tap_deep.py "كلمات مكتومة" 14 >/dev/null 2>&1; sleep 4
  adb shell uiautomator dump /sdcard/mw.xml >/dev/null 2>&1
  adb shell cat /sdcard/mw.xml > shots/muted.xml 2>/dev/null || true
  if grep -q "كلمة مكتومة" shots/muted.xml; then MW_OK=1; break; fi
  adb shell input swipe 540 1900 540 1300 300; sleep 2
done
adb exec-out screencap -p > shots/07muted.png
if [ "$MW_OK" = "1" ]; then echo "MUTED_UI_ON_SCREEN"; else echo "MUTED_UI_MISSING"; fi

echo "##### medals (بند ٢٨٥)"
echo "=== 4c30) أوسمة ونس ==="
bash scripts/ensure_app.sh
adb shell am force-stop $PKG
adb shell monkey -p $PKG -c android.intent.category.LAUNCHER 1
bash scripts/wait_home.sh
sleep 12
bash scripts/clear_dialog.sh
python3 scripts/find_and_tap.py "الملف الشخصي" && sleep 4
MEDALS_OK=0
for attempt in 1 2 3 4; do
  python3 scripts/find_and_tap_deep.py "أوسمة ونس" 14 >/dev/null 2>&1; sleep 5
  adb shell uiautomator dump /sdcard/md.xml >/dev/null 2>&1
  adb shell cat /sdcard/md.xml > shots/medals.xml 2>/dev/null || true
  if grep -q "وسام نجم الأسبوع" shots/medals.xml; then MEDALS_OK=1; break; fi
  adb shell input swipe 540 1900 540 1300 300; sleep 2
done
adb exec-out screencap -p > shots/07medals.png
adb logcat -d | grep -a "WanasMedals: MEDALS_READ" | tail -1 > shots/medals-log.txt || true
cat shots/medals-log.txt
if [ "$MEDALS_OK" = "1" ]; then echo "MEDALS_UI_ON_SCREEN"; else echo "MEDALS_UI_MISSING"; fi

bash scripts/ensure_app.sh
echo "##### language"
echo "=== 4c31) settings: privacy switches saved to profiles (row 278) ==="
bash scripts/ensure_app.sh
adb shell am force-stop $PKG
adb shell monkey -p $PKG -c android.intent.category.LAUNCHER 1
bash scripts/wait_home.sh
sleep 12
bash scripts/clear_dialog.sh
python3 scripts/find_and_tap.py "الملف الشخصي" && sleep 4
python3 scripts/find_and_tap_deep.py "الإعدادات" 18 && sleep 4 && echo "SETTINGS_OPENED"
adb logcat -d | grep -a "WanasSettings: loaded" | tail -1 > shots/settings-log.txt || true
cat shots/settings-log.txt
grep -q "WanasSettings: loaded" shots/settings-log.txt && echo "SETTINGS_LOADED" || echo "SETTINGS_LOAD_FAILED"
adb exec-out screencap -p > shots/07bw-settings.png
python3 scripts/find_and_tap.py "سويتش اخفاء المتابعين" >/dev/null 2>&1; sleep 3
python3 scripts/find_and_tap.py "منشن الأصدقاء" >/dev/null 2>&1; sleep 3
adb logcat -d | grep -a "WanasPrivacy: save" | tail -2 > shots/settings-save.txt || true
cat shots/settings-save.txt
grep -q "WanasPrivacy: save http=204" shots/settings-save.txt && echo "SETTINGS_SAVED" || echo "SETTINGS_SAVE_FAILED"
grep -q "tags=friends" shots/settings-save.txt && echo "SETTINGS_TAG_POLICY" || echo "SETTINGS_TAG_FAILED"
adb exec-out screencap -p > shots/07bx-settings-saved.png
python3 scripts/find_and_tap.py "سويتش اخفاء المتابعين" >/dev/null 2>&1; sleep 2
python3 scripts/find_and_tap.py "منشن الكل" >/dev/null 2>&1; sleep 2
python3 scripts/find_and_tap.py "ثيم فاتح" >/dev/null 2>&1; sleep 3
adb logcat -d | grep -a "WanasTheme: chosen=" | tail -1 > shots/theme-choose.txt || true
cat shots/theme-choose.txt
grep -q "chosen=light" shots/theme-choose.txt && echo "THEME_CHOSEN" || echo "THEME_CHOOSE_FAILED"
adb logcat -d | grep -a "WanasTheme: mode=light" | tail -1 && echo "THEME_APPLIED" || echo "THEME_NOT_APPLIED"
adb exec-out screencap -p > shots/07by-theme-light.png
python3 scripts/find_and_tap.py "ثيم داكن" >/dev/null 2>&1; sleep 3
python3 scripts/find_and_tap.py "ثيم حسب النظام" >/dev/null 2>&1; sleep 2
echo "=== 4c31b) language: English (LTR) then back to Arabic (row 279) ==="
bash scripts/ensure_app.sh
python3 scripts/find_and_tap_deep.py "لغة English" 6 && sleep 3 && echo "LANG_TAPPED_EN"
adb logcat -d | grep -a "WanasLang" | tail -5 > shots/lang-log.txt || true
cat shots/lang-log.txt
grep -q "LANG_SET code=en rtl=false" shots/lang-log.txt && echo "LANG_EN_OK" || echo "LANG_EN_FAILED"
grep -q "dir=ltr" shots/lang-log.txt && echo "LANG_DIR_LTR" || echo "LANG_DIR_LTR_FAILED"
adb exec-out screencap -p > shots/07bz-lang-english.png
python3 scripts/find_and_tap.py "رجوع من الإعدادات" >/dev/null 2>&1; sleep 3
adb exec-out screencap -p > shots/07bz2-tabs-english.png
for attempt in 1 2 3; do
  python3 scripts/find_and_tap_deep.py "الإعدادات" 16 >/dev/null 2>&1; sleep 4
  adb shell uiautomator dump /sdcard/lgcheck.xml >/dev/null 2>&1
  adb shell cat /sdcard/lgcheck.xml > shots/lang-check.xml 2>/dev/null || true
  if grep -q "شاشة الإعدادات" shots/lang-check.xml; then echo "LANG_SETTINGS_REOPENED"; break; fi
  adb shell input swipe 540 1900 540 1300 300; sleep 2
done
python3 scripts/find_and_tap_deep.py "لغة العربية" 10 && sleep 3 && echo "LANG_TAPPED_AR"
adb logcat -d | grep -a "WanasLang" | tail -5 > shots/lang-log2.txt || true
cat shots/lang-log2.txt
grep -q "LANG_SET code=ar rtl=true" shots/lang-log2.txt && echo "LANG_AR_OK" || echo "LANG_AR_FAILED"
adb exec-out screencap -p > shots/07bz3-lang-arabic.png
python3 scripts/find_and_tap.py "رجوع من الإعدادات" >/dev/null 2>&1; sleep 2

bash scripts/ensure_app.sh
echo "##### follow another user's page"
echo "=== 4c35) follow someone else's page: button shows, count 1, stays 1 ==="
# الشيت بتاع الكومپوزر بيفضل مفتوح من الخطوة اللي قبلها وبيغطّي شريط التبويبات — بنقفله الأول
adb shell input keyevent 4; sleep 2; adb shell input keyevent 4; sleep 2
bash scripts/ensure_app.sh
SW=$(adb shell wm size | sed -E 's/.* ([0-9]+)x([0-9]+).*/\1/')
SH=$(adb shell wm size | sed -E 's/.* ([0-9]+)x([0-9]+).*/\2/')
for i in 1 2 3; do
  adb shell input tap $(( SW / 10 )) $(( SH - 150 ))
  sleep 4
  adb shell uiautomator dump /sdcard/pfp.xml >/dev/null 2>&1; adb shell cat /sdcard/pfp.xml > shots/profile-for-follow.xml 2>/dev/null || true
  if grep -q "منشوراتي" shots/profile-for-follow.xml; then echo "PROFILE_OPEN_FOR_FOLLOW"; break; fi
  echo "PROFILE_TAB_RETRY_$i"
done
for attempt in 1 2 3; do
  python3 scripts/find_and_tap_deep.py "الصفحات" 6 >/dev/null 2>&1
  sleep 3
  adb shell uiautomator dump /sdcard/pgf.xml >/dev/null 2>&1
  adb shell cat /sdcard/pgf.xml > shots/pages-follow-check.xml 2>/dev/null || true
  if grep -q "شاشة الصفحات" shots/pages-follow-check.xml; then echo "PAGES_OPENED_FOR_FOLLOW"; break; fi
  adb shell input swipe 540 1900 540 1200 300; sleep 2
done
python3 scripts/find_and_tap_deep.py "صفحة تانية Wanas QA2 Page" 8 && echo "OTHER_PAGE_ROW_OPENED"
sleep 4
# الخطوة بتتكرر على نفس البيانات، فلو إحنا متابعين من ران قديم بنلغي المتابعة الأول
# عشان الاختبار يبدأ من حالة معروفة (مش متابع) — وإلا الضغطة بتبقى إلغاء متابعة.
adb shell uiautomator dump /sdcard/pg0.xml >/dev/null 2>&1
adb shell cat /sdcard/pg0.xml > shots/follow-state-initial.xml 2>/dev/null || true
if grep -q "بتتابع" shots/follow-state-initial.xml; then
  python3 scripts/find_and_tap.py "إلغاء متابعة الصفحة" >/dev/null 2>&1
  sleep 5
  echo "FOLLOW_RESET_TO_UNFOLLOWED"
fi
adb shell uiautomator dump /sdcard/pg1.xml >/dev/null 2>&1
adb shell cat /sdcard/pg1.xml > shots/follow-before.xml 2>/dev/null || true
if grep -q "متابعة" shots/follow-before.xml; then echo "FOLLOW_BUTTON_VISIBLE"; else echo "FOLLOW_BUTTON_MISSING"; fi
python3 scripts/find_and_tap.py "متابعة الصفحة" >/dev/null 2>&1 && echo "FOLLOW_TAPPED"
sleep 5
adb shell uiautomator dump /sdcard/pg2.xml >/dev/null 2>&1
adb shell cat /sdcard/pg2.xml > shots/follow-after.xml 2>/dev/null || true
adb exec-out screencap -p > shots/07cd-follow-after.png
if grep -q "1 متابع" shots/follow-after.xml; then echo "FOLLOW_COUNT_ONE"; else echo "FOLLOW_COUNT_WRONG"; fi
# الدليل القوي: نقفل التطبيق خالص ونفتحه من جديد ونرجع لنفس الصفحة
adb shell am force-stop $PKG
sleep 2
adb shell monkey -p $PKG -c android.intent.category.LAUNCHER 1 >/dev/null 2>&1
bash scripts/wait_home.sh
sleep 8
for i in 1 2 3; do
  adb shell input tap $(( SW / 10 )) $(( SH - 150 ))
  sleep 4
  adb shell uiautomator dump /sdcard/pfr.xml >/dev/null 2>&1; adb shell cat /sdcard/pfr.xml > shots/profile-after-restart.xml 2>/dev/null || true
  if grep -q "منشوراتي" shots/profile-after-restart.xml; then echo "PROFILE_OPEN_AFTER_RESTART"; break; fi
done
for attempt in 1 2 3; do
  python3 scripts/find_and_tap_deep.py "الصفحات" 6 >/dev/null 2>&1
  sleep 3
  adb shell uiautomator dump /sdcard/pgr.xml >/dev/null 2>&1
  adb shell cat /sdcard/pgr.xml > shots/pages-after-restart.xml 2>/dev/null || true
  if grep -q "شاشة الصفحات" shots/pages-after-restart.xml; then echo "PAGES_OPENED_AFTER_RESTART"; break; fi
  adb shell input swipe 540 1900 540 1200 300; sleep 2
done
python3 scripts/find_and_tap_deep.py "صفحة تانية Wanas QA2 Page" 8 >/dev/null 2>&1 || true
sleep 4
adb shell uiautomator dump /sdcard/pg3.xml >/dev/null 2>&1
adb shell cat /sdcard/pg3.xml > shots/follow-reopen.xml 2>/dev/null || true
adb exec-out screencap -p > shots/07ce-follow-reopen.png
if grep -q "1 متابع" shots/follow-reopen.xml; then echo "FOLLOW_PERSISTED_AFTER_RESTART"; else echo "FOLLOW_NOT_PERSISTED"; fi
adb shell date > shots/follow-reopen-time.txt 2>/dev/null || true
echo "##### deep link"
echo "=== 4c33) deep link: open a post from a link (row 288) ==="
bash scripts/ensure_app.sh
PID=$(python3 scripts/last_post_id.py 2>/dev/null | tr -d '\r')
echo "DEEPLINK_TARGET $PID"
if [ -n "$PID" ]; then
  adb shell am force-stop $PKG
  sleep 2
  adb shell am start -a android.intent.action.VIEW -d "wanas://post/$PID" $PKG >/dev/null 2>&1 && echo "DEEPLINK_LAUNCHED"
  sleep 14
  adb logcat -d | grep -a "WanasDeepLink" | tail -8 > shots/deeplink-log.txt || true
  cat shots/deeplink-log.txt
  grep -q "DEEPLINK_POST id=$PID shown=true" shots/deeplink-log.txt && echo "DEEPLINK_POST_OK" || echo "DEEPLINK_POST_FAILED"
  adb exec-out screencap -p > shots/07cc-deeplink-post.png
  python3 scripts/find_and_tap.py "رجوع من رابط المنشور" >/dev/null 2>&1; sleep 2
else
  echo "DEEPLINK_NO_POST_ID"
fi

echo "=== 4c34) deep link: open a profile from a link (row 288) ==="
bash scripts/ensure_app.sh
adb logcat -c >/dev/null 2>&1 || true
adb shell am force-stop $PKG
sleep 2
adb shell am start -a android.intent.action.VIEW -d "wanas://u/wanasskel062697" $PKG >/dev/null 2>&1 && echo "DEEPLINK_PROFILE_LAUNCHED"
sleep 14
adb logcat -d | grep -a "WanasDeepLink" | tail -8 > shots/deeplink-profile-log.txt || true
cat shots/deeplink-profile-log.txt
if grep -q "DEEPLINK_PROFILE username=wanasskel062697 .*found=true" shots/deeplink-profile-log.txt; then echo "DEEPLINK_PROFILE_OK"; else echo "DEEPLINK_PROFILE_FAILED"; fi
adb shell uiautomator dump /sdcard/dl.xml >/dev/null 2>&1
adb shell cat /sdcard/dl.xml > shots/deeplink-profile.xml 2>/dev/null || true
grep -q "شاشة بروفايل من رابط" shots/deeplink-profile.xml && echo "DEEPLINK_PROFILE_UI_ON_SCREEN" || echo "DEEPLINK_PROFILE_UI_MISSING"
adb exec-out screencap -p > shots/07cd-deeplink-profile.png

echo "=== 4c34b) update check on a normal launch (row 290) ==="
bash scripts/ensure_app.sh
adb logcat -c >/dev/null 2>&1 || true
adb shell am force-stop $PKG
sleep 2
adb shell am start -n $PKG/app.wanas.MainActivity >/dev/null 2>&1
sleep 12
adb logcat -d | grep -a "WanasUpdate" | tail -6 > shots/update-check-log.txt || true
cat shots/update-check-log.txt
if grep -q "UPDATE_CHECK .*block=false" shots/update-check-log.txt; then echo "UPDATE_CHECK_NO_BLOCK"; else echo "UPDATE_CHECK_BLOCK_UNEXPECTED"; fi
grep -q "UPDATE_CHECK .*latest=" shots/update-check-log.txt && echo "UPDATE_LATEST_READ" || echo "UPDATE_LATEST_UNREAD"

echo "=== 4c35) update gate preview (row 290) ==="
bash scripts/ensure_app.sh
adb logcat -c >/dev/null 2>&1 || true
adb shell am force-stop $PKG
sleep 2
adb shell am start -n $PKG/app.wanas.MainActivity --es wanasDebugMinVersion 2.1.0 >/dev/null 2>&1 && echo "UPDATE_GATE_LAUNCHED"
sleep 12
adb logcat -d | grep -a "WanasUpdate" | tail -6 > shots/update-gate-log.txt || true
cat shots/update-gate-log.txt
grep -q "min=2.1.0 block=true minSource=debug" shots/update-gate-log.txt && echo "UPDATE_GATE_BLOCKED_BY_MIN" || echo "UPDATE_GATE_BLOCK_NOT_PROVEN"
adb shell uiautomator dump /sdcard/ug.xml >/dev/null 2>&1
adb shell cat /sdcard/ug.xml > shots/update-gate.xml 2>/dev/null || true
grep -q "شاشة تحديث التطبيق" shots/update-gate.xml && echo "UPDATE_GATE_UI_ON_SCREEN" || echo "UPDATE_GATE_UI_MISSING"
grep -q "تحديث الآن" shots/update-gate.xml && echo "UPDATE_BUTTON_ON_SCREEN" || echo "UPDATE_BUTTON_MISSING"
grep -q "حاول تاني" shots/update-gate.xml && echo "UPDATE_RETRY_ON_SCREEN" || echo "UPDATE_RETRY_MISSING"
adb exec-out screencap -p > shots/07ce-update-gate.png
adb shell am force-stop $PKG

echo "=== 4c36) maintenance screen preview (row 291) ==="
bash scripts/ensure_app.sh
adb logcat -c >/dev/null 2>&1 || true
adb shell am force-stop $PKG
sleep 2
adb shell am start -n $PKG/app.wanas.MainActivity --es wanasDebugGate maintenance --es wanasDebugMaintenanceMessage "'بنرجع بعد ساعة'" --es wanasDebugMaintenanceUntil "'2026-12-27 02:00'" >/dev/null 2>&1 && echo "MAINTENANCE_LAUNCHED"
sleep 12
adb logcat -d | grep -a "WanasMaintenance" | tail -5 > shots/maintenance-log.txt || true
cat shots/maintenance-log.txt
grep -q "MAINTENANCE_FORCED debug=true" shots/maintenance-log.txt && echo "MAINTENANCE_SHOWN" || echo "MAINTENANCE_NOT_SHOWN"
adb shell uiautomator dump /sdcard/mt.xml >/dev/null 2>&1
adb shell cat /sdcard/mt.xml > shots/maintenance.xml 2>/dev/null || true
grep -q "شاشة صيانة" shots/maintenance.xml && echo "MAINTENANCE_UI_ON_SCREEN" || echo "MAINTENANCE_UI_MISSING"
grep -q "حاول تاني" shots/maintenance.xml && echo "MAINTENANCE_RETRY_ON_SCREEN" || echo "MAINTENANCE_RETRY_MISSING"
adb exec-out screencap -p > shots/07cf-maintenance.png
adb shell am force-stop $PKG

bash scripts/ensure_app.sh
adb logcat -d > shots/logcat-end.txt 2>/dev/null || true
echo "FOCUS_DONE"

echo "##### new routes (parallel packages)"
eval "$(python3 scripts/pick_route_ids.py)"
echo "ROUTE_IDS ROOM=$ROOM POST=$POST"
shot_route () {
  local route="$1"; local label="$2"
  adb shell am force-stop $PKG
  adb shell am start -n $PKG/.MainActivity --es wanasDebugRoute "$route" >/dev/null 2>&1
  sleep 15
  bash scripts/clear_dialog.sh >/dev/null 2>&1 || true
  adb exec-out screencap -p > "shots/route-${label}.png"
  echo "ROUTE_SHOT $route -> shots/route-${label}.png"
}
if [ -n "$ROOM" ]; then shot_route "/council/$ROOM" council; else echo "ROUTE_SKIP council (no room)"; fi
shot_route "/discover" discover
shot_route "/notifications" notifications
shot_route "/saved" saved
shot_route "/account" account
shot_route "/settings" settings
if [ -n "$POST" ]; then shot_route "/post/$POST" post; else echo "ROUTE_SKIP post (no post)"; fi
ls -la shots/route-*.png 2>/dev/null || true
