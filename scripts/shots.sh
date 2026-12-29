#!/usr/bin/env bash
# ملاحظة: السكربت ده مش مستخدم من الووركفلو دلوقتي (اللي بيتشغّل: shots_routes_only.sh
# وshots_verify.sh). الماركرات _FAILED/_MISSING اللي جواه تشخيصية — مش بتوقف ران.
PKG=app.wanas
mkdir -p shots
adb install -r apk/app-debug.apk
adb shell settings put global window_animation_scale 0 || true
adb shell cmd uimode night yes || true

echo "=== 1) login screen (dark) ==="
adb shell am force-stop $PKG
adb shell monkey -p $PKG -c android.intent.category.LAUNCHER 1
bash scripts/wait_home.sh
sleep 14
bash scripts/clear_dialog.sh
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
SW=$(adb shell wm size | sed -E 's/.* ([0-9]+)x([0-9]+).*/\1/')
SH=$(adb shell wm size | sed -E 's/.* ([0-9]+)x([0-9]+).*/\2/')
echo "=== 4c7) share post shows the original inside ==="
sleep 5
adb shell uiautomator dump /sdcard/sh.xml >/dev/null 2>&1; adb shell cat /sdcard/sh.xml > shots/share-check.xml
adb exec-out screencap -p > shots/03h-share.png
if grep -q "البوست الأصلي" shots/share-check.xml; then echo "SHARE_EMBED_VISIBLE"; else echo "SHARE_EMBED_MISSING"; fi
# البوست العام بييجي بعد بوستات المتابعة — بننزل لحد ما نلاقيه (بحد أقصى ١٤ نزلة)
PUBLIC_FOUND=0
for i in $(seq 1 14); do
  adb shell input swipe $(( SW / 2 )) $(( SH * 7 / 10 )) $(( SW / 2 )) $(( SH * 2 / 10 )) 300
  sleep 2
  adb shell uiautomator dump /sdcard/pf.xml >/dev/null 2>&1; adb shell cat /sdcard/pf.xml > shots/feed-scrolled.xml
  if grep -q "بوست عام من الحساب التاني" shots/feed-scrolled.xml; then PUBLIC_FOUND=1; echo "PUBLIC_POST_AT_SCROLL_$i"; break; fi
done
adb exec-out screencap -p > shots/03i-public-post.png
adb logcat -d -s WanasFeed > shots/feed-log.txt 2>/dev/null || true
grep -o "FEED_COUNT=[0-9]* RANKED=[0-9]* HAS_PUBLIC=[a-z]*" shots/feed-log.txt | tail -2
if [ "$PUBLIC_FOUND" = "1" ]; then echo "PUBLIC_POST_VISIBLE"; else echo "PUBLIC_POST_MISSING"; fi

echo "=== 4d) two accounts: delivered / read ticks (نفس المحادثة مفتوحة) ==="
python3 scripts/find_and_tap.py "خانة الرسالة" && adb shell input text "two%saccounts%stest" && sleep 1
adb shell input keyevent 111
python3 scripts/find_and_tap.py "إرسال" && sleep 7 && adb exec-out screencap -p > shots/07m-2acc-sent.png && echo "QA2_MSG_SENT"
python3 scripts/qa2_pair.py deliver && sleep 14 && adb exec-out screencap -p > shots/07n-2acc-delivered.png && echo "QA2_DELIVERED_SHOT"
python3 scripts/qa2_pair.py read && sleep 14 && adb exec-out screencap -p > shots/07o-2acc-read.png && echo "QA2_READ_SHOT"

echo "=== realtime evidence ==="
adb logcat -d -s WanasRealtime > shots/realtime-log.txt 2>/dev/null || true
grep -q "REALTIME_OPEN" shots/realtime-log.txt && echo "REALTIME_OPENED" || echo "REALTIME_NOT_OPEN"
grep -q "REALTIME_EVENT" shots/realtime-log.txt && echo "REALTIME_EVENT_SEEN" || echo "REALTIME_NO_EVENT"
grep -c "RELOAD_FROM_REALTIME" shots/realtime-log.txt | sed 's/^/REALTIME_RELOADS=/'
grep -c "RELOAD_FROM_POLL" shots/realtime-log.txt | sed 's/^/POLL_RELOADS=/' 

adb shell uiautomator dump /sdcard/ui3.xml >/dev/null 2>&1; adb shell cat /sdcard/ui3.xml > shots/ui-home.xml

echo "=== 3c) video playback ==="
adb shell uiautomator dump /sdcard/v0.xml >/dev/null 2>&1; adb shell cat /sdcard/v0.xml > shots/video-0.xml
FOUND=0
if grep -q "تشغيل الفيديو" shots/video-0.xml; then FOUND=1; echo "FOUND_ON_FIRST_SCREEN"; fi
for i in 1 2 3 4 5; do
  [ "$FOUND" = "1" ] && break
  adb shell uiautomator dump /sdcard/sc$i.xml >/dev/null 2>&1
  adb shell cat /sdcard/sc$i.xml > shots/scroll-$i.xml
  adb exec-out screencap -p > shots/scroll-$i.png
  if grep -q "تشغيل الفيديو" shots/scroll-$i.xml; then FOUND=1; echo "FOUND_AT_STEP_$i"; break; fi
  adb shell input swipe 540 1600 540 600 400
  sleep 3
done
if [ "$FOUND" = "1" ]; then
  # البطاقة بتفضل نص الشاشة، فبنزحلق لحد ما الفيديو يبقى فوق وبعدين نضغط زر التشغيل من مكانه الجديد
  adb shell input swipe 540 1400 540 700 400; sleep 3
  adb shell uiautomator dump /sdcard/v1.xml >/dev/null 2>&1; adb shell cat /sdcard/v1.xml > shots/video-1.xml
  python3 scripts/find_and_tap.py "تشغيل الفيديو" && sleep 1 && adb exec-out screencap -p > shots/03c-video-playing.png && echo "VIDEO_TAPPED"
  adb shell uiautomator dump /sdcard/vp.xml >/dev/null 2>&1; adb shell cat /sdcard/vp.xml > shots/video-playing.xml
  adb shell uiautomator dump /sdcard/v2.xml >/dev/null 2>&1; adb shell cat /sdcard/v2.xml > shots/video-2.xml
  if grep -q "بيتشغل" shots/video-playing.xml; then echo "VIDEO_PLAYING_CONFIRMED"; elif grep -q "ENDED" shots/video-playing.xml; then echo "VIDEO_PLAYED_TO_END"; else echo "VIDEO_NOT_PLAYING"; fi
else
  echo "VIDEO_BUTTON_NOT_FOUND"
fi

echo "=== 3d) reaction toggle ==="
python3 scripts/find_and_tap.py "زر التفاعل" && sleep 6 && adb exec-out screencap -p > shots/03d-reaction.png && echo "REACTION_TAPPED"
adb shell uiautomator dump /sdcard/rx.xml >/dev/null 2>&1; adb shell cat /sdcard/rx.xml > shots/ui-reaction.xml

echo "=== 3e) reaction picker (long press) ==="
python3 scripts/find_and_tap.py "زر التفاعل" --long && sleep 3 && adb exec-out screencap -p > shots/03e-picker.png && echo "PICKER_OPEN"
adb shell uiautomator dump /sdcard/pk.xml >/dev/null 2>&1; adb shell cat /sdcard/pk.xml > shots/ui-picker.xml
python3 scripts/find_and_tap.py "تفاعل أبكاني" && sleep 7 && adb exec-out screencap -p > shots/03f-reaction-abkani.png && echo "REACTION_ABKANI"
adb shell uiautomator dump /sdcard/pk2.xml >/dev/null 2>&1; adb shell cat /sdcard/pk2.xml > shots/ui-picker-after.xml

echo "=== 3f) reaction sound log ==="
adb logcat -c
# من المنتقي دايمًا، عشان الحالة مش معتمدة على تفاعل قديم محفوظ على السيرفر
python3 scripts/find_and_tap.py "زر التفاعل" --long && sleep 2
python3 scripts/find_and_tap.py "تفاعل ورود" && sleep 3
adb logcat -d | grep -a WanasReactionSound > shots/reaction_sound_check.txt || true
cat shots/reaction_sound_check.txt
adb shell "cmd audio set-ringer-mode 0" >/dev/null 2>&1 || true
sleep 2
adb logcat -c
# تفاعل مختلف (مش نفس الزر) عشان الكتابة تحصل فعلًا والصوت يتحاول يتشغّل
python3 scripts/find_and_tap.py "زر التفاعل" --long && sleep 2
python3 scripts/find_and_tap.py "تفاعل أبكاني" && sleep 3
adb logcat -d | grep -a WanasReactionSound > shots/reaction_sound_silent.txt || true
cat shots/reaction_sound_silent.txt
adb shell "cmd audio set-ringer-mode 2" >/dev/null 2>&1 || true

echo "=== 3g) who-reacted sheet ==="
python3 scripts/find_and_tap.py "مين تفاعل" && sleep 4 && adb exec-out screencap -p > shots/03g-who-reacted.png && echo "SHEET_OPEN"
adb shell uiautomator dump /sdcard/wr.xml >/dev/null 2>&1; adb shell cat /sdcard/wr.xml > shots/ui-who-reacted.xml
if grep -q "اللي تفاعلوا" shots/ui-who-reacted.xml; then echo "SHEET_HAS_TITLE"; fi
adb shell input keyevent 4

echo "=== 3b) session restore after full restart ==="
adb shell am force-stop $PKG
adb shell monkey -p $PKG -c android.intent.category.LAUNCHER 1
bash scripts/wait_home.sh
sleep 12
adb shell uiautomator dump /sdcard/rst.xml >/dev/null 2>&1
if adb shell cat /sdcard/rst.xml | grep -q "الموجز"; then echo "SESSION_RESTORED"; else echo "SESSION_LOST"; fi
adb exec-out screencap -p > shots/03b-after-restart.png

echo "=== 4) switch tab ==="
python3 scripts/find_and_tap.py "الونسة" && sleep 5 && adb exec-out screencap -p > shots/04-tab-messages-dark.png
python3 scripts/find_and_tap.py "الرئيسية" && sleep 3

echo "=== 4b) video tab ==="
bash scripts/clear_dialog.sh
# الضغط على التاب مش مضمون من أول مرة — بنضغط مكان التاب نفسه (تحت الشاشة) ونتأكد إن الموجز اختفى
SW=$(adb shell wm size | sed -E 's/.* ([0-9]+)x([0-9]+).*/\1/')
SH=$(adb shell wm size | sed -E 's/.* ([0-9]+)x([0-9]+).*/\2/')
TABX=$(( SW * 7 / 10 ))
TABY=$(( SH - 150 ))
for i in 1 2 3 4; do
  adb shell input tap $TABX $TABY
  sleep 6
  adb shell uiautomator dump /sdcard/vt0.xml >/dev/null 2>&1; adb shell cat /sdcard/vt0.xml > shots/video-tab-check.xml
  if ! grep -q "الموجز" shots/video-tab-check.xml; then echo "VIDEO_TAB_OPEN"; break; fi
  echo "VIDEO_TAB_RETRY_$i"
done
sleep 2; adb exec-out screencap -p > shots/06-video-tab.png
adb shell uiautomator dump /sdcard/vt.xml >/dev/null 2>&1; adb shell cat /sdcard/vt.xml > shots/ui-video-tab.xml
python3 scripts/find_and_tap.py "تفاعل الفيديو" && sleep 4 && adb exec-out screencap -p > shots/06b-video-tab-reacted.png && echo "VIDEO_TAB_REACTED"
python3 scripts/find_and_tap.py "الرئيسية" && sleep 3

echo "=== 4c) chats tab ==="
SW=$(adb shell wm size | sed -E 's/.* ([0-9]+)x([0-9]+).*/\1/')
SH=$(adb shell wm size | sed -E 's/.* ([0-9]+)x([0-9]+).*/\2/')
for i in 1 2 3; do
  adb shell input tap $(( SW * 3 / 10 )) $(( SH - 150 ))
  sleep 5
  adb shell uiautomator dump /sdcard/ct.xml >/dev/null 2>&1; adb shell cat /sdcard/ct.xml > shots/chats-tab-check.xml
  if grep -qE "قائمة المحادثات|مفيش محادثات" shots/chats-tab-check.xml; then echo "CHATS_TAB_OPEN"; break; fi
  echo "CHATS_TAB_RETRY_$i"
done
adb exec-out screencap -p > shots/07-chats-tab.png

echo "=== 4c2) open a chat and send ==="
python3 scripts/find_and_tap.py "ونس تجريبي" && sleep 6 && adb exec-out screencap -p > shots/07b-chat-screen.png && echo "CHAT_SCREEN_OPEN"
adb shell uiautomator dump /sdcard/cs.xml >/dev/null 2>&1; adb shell cat /sdcard/cs.xml > shots/chat-screen-check.xml
# adb input text مش بيكتب عربي — بنكتب لاتيني للاختبار بس
python3 scripts/find_and_tap.py "خانة الرسالة" && adb shell input text "skeleton%stest%s123" && sleep 2
adb shell input keyevent 111
python3 scripts/find_and_tap.py "إرسال" && sleep 6 && adb exec-out screencap -p > shots/07c-chat-sent.png && echo "MESSAGE_SENT"
adb shell uiautomator dump /sdcard/cs2.xml >/dev/null 2>&1; adb shell cat /sdcard/cs2.xml > shots/chat-sent-check.xml

echo "=== 4c3) chat themes: open picker, switch to paper, switch to emerald ==="
python3 scripts/find_and_tap.py "ثيم المحادثة" && sleep 3 && adb exec-out screencap -p > shots/07d-theme-picker.png && echo "THEME_PICKER_OPEN"
adb shell uiautomator dump /sdcard/tp.xml >/dev/null 2>&1; adb shell cat /sdcard/tp.xml > shots/theme-picker-check.xml
python3 scripts/find_and_tap.py "ثيم ورقي فاتح" && sleep 4 && adb exec-out screencap -p > shots/07e-theme-paper.png && echo "THEME_PAPER_APPLIED"
python3 scripts/find_and_tap.py "ثيم المحادثة" && sleep 3
python3 scripts/find_and_tap.py "ثيم زخرفة زمردية" && sleep 4 && adb exec-out screencap -p > shots/07f-theme-emerald.png && echo "THEME_EMERALD_APPLIED"
python3 scripts/find_and_tap.py "ثيم المحادثة" && sleep 3
python3 scripts/find_and_tap.py "ثيم ونس الذهبي" && sleep 4 && adb exec-out screencap -p > shots/07g-theme-gold-back.png && echo "THEME_GOLD_RESTORED"

echo "=== 4c4) reply to a message: long press a bubble, then send the reply ==="
SW=$(adb shell wm size | sed -E 's/.* ([0-9]+)x([0-9]+).*/\1/')
SH=$(adb shell wm size | sed -E 's/.* ([0-9]+)x([0-9]+).*/\2/')
python3 scripts/find_and_tap.py "skeleton test 123" 3 --long || python3 scripts/find_and_tap.py "skeleton" 3 --long
sleep 3
adb shell uiautomator dump /sdcard/rp.xml >/dev/null 2>&1; adb shell cat /sdcard/rp.xml > shots/reply-preview-check.xml
if grep -q "الرد على" shots/reply-preview-check.xml; then echo "REPLY_PREVIEW_OPEN"; fi
adb exec-out screencap -p > shots/07h-reply-preview.png
python3 scripts/find_and_tap.py "خانة الرسالة" && adb shell input text "reply%stest%sfrom%sCI" && sleep 1
adb shell input keyevent 111
python3 scripts/find_and_tap.py "إرسال" && sleep 6 && adb exec-out screencap -p > shots/07i-reply-sent.png && echo "REPLY_SENT"
adb shell uiautomator dump /sdcard/rp2.xml >/dev/null 2>&1; adb shell cat /sdcard/rp2.xml > shots/reply-sent-check.xml
if grep -q "رسالتك\|رسالته" shots/reply-sent-check.xml; then echo "REPLY_QUOTE_VISIBLE"; fi

echo "=== 4c5) chat image attachment (seeded from CI) ==="
sleep 2
adb exec-out screencap -p > shots/07j-dm-image.png
adb shell uiautomator dump /sdcard/dmi.xml >/dev/null 2>&1; adb shell cat /sdcard/dmi.xml > shots/dm-image-check.xml
if grep -q "صورة في المحادثة" shots/dm-image-check.xml; then echo "DM_IMAGE_VISIBLE"; fi

echo "=== 4c6) attachment picker: push a photo, open picker, pick it ==="
adb push app/src/main/res/drawable-nodpi/wanas_icon.png /sdcard/Pictures/qa-photo.png >/dev/null 2>&1
adb shell am broadcast -a android.intent.action.MEDIA_SCANNER_SCAN_FILE -d file:///sdcard/Pictures/qa-photo.png >/dev/null 2>&1
adb shell cmd media scan /sdcard/Pictures/qa-photo.png >/dev/null 2>&1
sleep 2
python3 scripts/dm_last.py > shots/pick-before.txt || true
cat shots/pick-before.txt
python3 scripts/find_and_tap.py "إرفاق صورة" && sleep 6 && adb exec-out screencap -p > shots/07k-picker-open.png && echo "PICKER_OPENED"
adb shell uiautomator dump /sdcard/pick0.xml >/dev/null 2>&1; adb shell cat /sdcard/pick0.xml > shots/picker-tree.xml
python3 scripts/tap_first_photo.py || echo "PICK_TAP_FAILED"
sleep 10
for i in 1 2 3; do adb shell input swipe $(( SW / 2 )) $(( SH * 65 / 100 )) $(( SW / 2 )) $(( SH * 25 / 100 )) 250; sleep 1; done
sleep 2
adb exec-out screencap -p > shots/07l-picked.png
python3 scripts/dm_last.py > shots/pick-after.txt || true
cat shots/pick-after.txt
if ! diff -q shots/pick-before.txt shots/pick-after.txt >/dev/null 2>&1; then echo "PICK_UPLOADED"; else echo "PICK_NO_NEW_ROW"; fi

echo "=== 4c8) voice message: record, stop, upload, bubble ==="
adb shell pm grant app.wanas android.permission.RECORD_AUDIO >/dev/null 2>&1
python3 scripts/dm_last.py > shots/voice-before.txt || true
cat shots/voice-before.txt
python3 scripts/find_and_tap.py "رسالة صوتية" && sleep 1 && echo "RECORD_STARTED"
sleep 4
adb shell uiautomator dump /sdcard/vr.xml >/dev/null 2>&1; adb shell cat /sdcard/vr.xml > shots/voice-recording.xml
if grep -q "إيقاف التسجيل" shots/voice-recording.xml; then echo "RECORDING_ON_SCREEN"; else echo "RECORD_BUTTON_NOT_TOGGLED"; fi
adb exec-out screencap -p > shots/07m-recording.png
python3 scripts/find_and_tap.py "إيقاف التسجيل" && sleep 8 && echo "RECORD_STOPPED"
adb shell input swipe $(( SW / 2 )) $(( SH * 65 / 100 )) $(( SW / 2 )) $(( SH * 25 / 100 )) 250
sleep 2
adb exec-out screencap -p > shots/07n-voice-sent.png
python3 scripts/dm_last.py > shots/voice-after.txt || true
cat shots/voice-after.txt
if ! diff -q shots/voice-before.txt shots/voice-after.txt >/dev/null 2>&1; then echo "VOICE_UPLOADED"; else echo "VOICE_NO_NEW_ROW"; fi
python3 scripts/find_and_tap.py "تشغيل الرسالة الصوتية" && sleep 4 && echo "VOICE_PLAY_TAPPED"
adb exec-out screencap -p > shots/07o-voice-playing.png
python3 scripts/find_and_tap.py "تفريغ الرسالة الصوتية" && sleep 10 && echo "VOICE_TRANSCRIBE_TAPPED"
adb exec-out screencap -p > shots/07p-voice-transcript.png
adb logcat -d | grep -a "WanasVoice" | tail -12 > shots/voice-log.txt || true
cat shots/voice-log.txt
grep -q "player started" shots/voice-log.txt && echo "VOICE_PLAYER_STARTED" || echo "VOICE_PLAYER_NOT_STARTED"
grep -q "transcript=" shots/voice-log.txt && echo "VOICE_TRANSCRIPT_RETURNED" || echo "VOICE_TRANSCRIPT_NONE"

echo "=== 4c9) long-press actions: pin a message, then search in the chat ==="
python3 scripts/find_and_tap.py "skeleton test 123" --long || python3 scripts/find_and_tap.py "أهلًا من الحساب التاني" --long
sleep 2
adb shell uiautomator dump /sdcard/act.xml >/dev/null 2>&1; adb shell cat /sdcard/act.xml > shots/chat-actions.xml
adb exec-out screencap -p > shots/07q-chat-actions.png
python3 scripts/find_and_tap.py "تثبيت" && sleep 5 && echo "PIN_TAPPED"
adb shell uiautomator dump /sdcard/pin.xml >/dev/null 2>&1; adb shell cat /sdcard/pin.xml > shots/pinned-check.xml
if grep -q "رسالة مثبتة" shots/pinned-check.xml; then echo "PIN_STRIP_VISIBLE"; else echo "PIN_STRIP_MISSING"; fi
adb exec-out screencap -p > shots/07r-pinned.png
python3 scripts/find_and_tap.py "بحث جوه المحادثة" && sleep 2 && echo "SEARCH_OPENED"
adb shell input text "skeleton" && sleep 3
adb exec-out screencap -p > shots/07s-search.png
adb shell uiautomator dump /sdcard/se.xml >/dev/null 2>&1; adb shell cat /sdcard/se.xml > shots/search-check.xml
grep -q "reply test from CI" shots/search-check.xml && echo "SEARCH_NOT_FILTERING" || echo "SEARCH_FILTERED"
python3 scripts/find_and_tap.py "اقفل البحث" >/dev/null 2>&1 || adb shell input keyevent 111
sleep 2
# تمييز الرسالة: ضغطة طويلة ← «رسالة مميزة»
for i in 1 2 3; do
  python3 scripts/find_and_tap.py "skeleton test 123" --long >/dev/null 2>&1 || python3 scripts/find_and_tap.py "أهلًا من الحساب التاني" --long >/dev/null 2>&1
  sleep 3
  python3 scripts/find_and_tap.py "رسالة مميزة" 1 && break
  adb shell input keyevent 111; sleep 1
done
sleep 4; echo "STAR_TAPPED"
adb exec-out screencap -p > shots/07t-starred.png
# تحويل: ضغطة طويلة ← «تحويل» ← أول محادثة في القائمة
for i in 1 2 3; do
  python3 scripts/find_and_tap.py "skeleton test 123" --long >/dev/null 2>&1 || python3 scripts/find_and_tap.py "أهلًا من الحساب التاني" --long >/dev/null 2>&1
  sleep 3
  python3 scripts/find_and_tap.py "تحويل" 1 && break
  adb shell input keyevent 111; sleep 1
done
sleep 3; echo "FORWARD_SHEET_OPENED"
adb shell uiautomator dump /sdcard/fw.xml >/dev/null 2>&1; adb shell cat /sdcard/fw.xml > shots/forward-sheet.xml
adb exec-out screencap -p > shots/07u-forward.png
python3 scripts/find_and_tap.py "تحويل إلى" && sleep 6 && echo "FORWARD_TAPPED"
python3 scripts/dm_last.py > shots/forward-after.txt || true
cat shots/forward-after.txt
adb logcat -d | grep -a "WanasChatActions" | tail -8 > shots/chat-actions-log2.txt || true
cat shots/chat-actions-log2.txt
grep -q "star=true ok=true" shots/chat-actions-log2.txt && echo "STAR_OK" || echo "STAR_FAILED"
grep -q "forward ok=true" shots/chat-actions-log2.txt && echo "FORWARD_OK" || echo "FORWARD_FAILED"
adb logcat -d | grep -a "WanasChatActions" | tail -6 > shots/chat-actions-log.txt || true
cat shots/chat-actions-log.txt

echo "=== 4c10) typing indicator: QA2 broadcasts typing to QA1 ==="
timeout 40 python3 scripts/typing_sender.py e6489338-db73-4651-a717-da6781814cc8 8 > shots/typing-sender.txt 2>&1 &
TYPING_PID=$!
sleep 4
adb shell uiautomator dump /sdcard/ty.xml >/dev/null 2>&1; adb shell cat /sdcard/ty.xml > shots/typing-check.xml
adb exec-out screencap -p > shots/07v-typing.png
wait $TYPING_PID || echo "TYPING_SENDER_TIMEOUT"
cat shots/typing-sender.txt
if grep -q "بيكتب" shots/typing-check.xml; then echo "TYPING_INDICATOR_VISIBLE"; else echo "TYPING_INDICATOR_MISSING"; fi
adb logcat -d | grep -a "WanasTyping" | tail -8 > shots/typing-log.txt || true
cat shots/typing-log.txt

echo "=== 4d) profile tab ==="
SW=$(adb shell wm size | sed -E 's/.* ([0-9]+)x([0-9]+).*/\1/')
SH=$(adb shell wm size | sed -E 's/.* ([0-9]+)x([0-9]+).*/\2/')
for i in 1 2 3; do
  adb shell input tap $(( SW / 10 )) $(( SH - 150 ))
  sleep 5
  adb shell uiautomator dump /sdcard/pt.xml >/dev/null 2>&1; adb shell cat /sdcard/pt.xml > shots/profile-tab-check.xml
  if grep -q "منشوراتي" shots/profile-tab-check.xml; then echo "PROFILE_TAB_OPEN"; break; fi
  echo "PROFILE_TAB_RETRY_$i"
done
adb exec-out screencap -p > shots/08-profile-tab.png

echo "=== 4c12) scheduled message: queue for a minute, wait, confirm it sent ==="
python3 scripts/dm_last.py > shots/sched-before.txt || true
cat shots/sched-before.txt
python3 scripts/find_and_tap.py "خانة الرسالة" && adb shell input text "scheduled%sfrom%sCI"
adb shell input keyevent 111; sleep 1
python3 scripts/find_and_tap.py "جدولة الرسالة" && sleep 2 && echo "SCHEDULE_SHEET_OPENED"
adb exec-out screencap -p > shots/07y-schedule.png
python3 scripts/find_and_tap.py "بعد دقيقة" && sleep 3 && echo "SCHEDULED_FOR_MINUTE"
adb logcat -d | grep -a "WanasScheduled" | tail -4 > shots/sched-log.txt || true
cat shots/sched-log.txt
sleep 85
python3 scripts/dm_last.py > shots/sched-after.txt || true
cat shots/sched-after.txt
adb logcat -d | grep -a "WanasScheduled" | tail -6 > shots/sched-log2.txt || true
cat shots/sched-log2.txt
if grep -q "WanasScheduled: send" shots/sched-log2.txt; then echo "SCHEDULED_SENT"; else echo "SCHEDULED_NOT_SENT"; fi
adb exec-out screencap -p > shots/07z-scheduled-sent.png

echo "=== 4c13) notifications screen + unread badge ==="
python3 scripts/find_and_tap.py "الرئيسية" >/dev/null 2>&1; sleep 3
python3 scripts/find_and_tap.py "الإشعارات" && sleep 5 && echo "NOTIFS_OPENED"
adb shell uiautomator dump /sdcard/nt.xml >/dev/null 2>&1; adb shell cat /sdcard/nt.xml > shots/notifs-check.xml
adb exec-out screencap -p > shots/07aa-notifications.png
if grep -qE "مفيش إشعارات|بنجيب الإشعارات" shots/notifs-check.xml; then echo "NOTIFS_SCREEN_EMPTY_OR_LOADING"; else echo "NOTIFS_SCREEN_HAS_ROWS"; fi
adb logcat -d | grep -a "WanasNotifs" | tail -4 > shots/notifs-log.txt || true
cat shots/notifs-log.txt
python3 scripts/find_and_tap.py "رجوع" >/dev/null 2>&1 || adb shell input keyevent 111
sleep 2

echo "=== 4c14) assistant: ask one question and get a reply ==="
python3 scripts/find_and_tap.py "الرئيسية" >/dev/null 2>&1; sleep 3
python3 scripts/find_and_tap.py "مساعد ونس" && sleep 4 && echo "ASSISTANT_OPENED"
python3 scripts/find_and_tap.py "سؤال للمساعد" && adb shell input text "hello%sassistant"
adb shell input keyevent 111; sleep 1
python3 scripts/find_and_tap.py "ابعت للمساعد" && sleep 12 && echo "ASSISTANT_SENT"
adb exec-out screencap -p > shots/07ab-assistant.png
adb shell uiautomator dump /sdcard/ai.xml >/dev/null 2>&1; adb shell cat /sdcard/ai.xml > shots/assistant-check.xml
grep -a "WanasAi" shots/logcat.txt 2>/dev/null | tail -2
# توليد صورة من نفس الشاشة
python3 scripts/find_and_tap.py "وضع الصور" && sleep 2 && echo "IMAGE_MODE_ON"
python3 scripts/find_and_tap.py "سؤال للمساعد" && adb shell input text "a%swhite%scat"
adb shell input keyevent 111; sleep 1
python3 scripts/find_and_tap.py "ابعت للمساعد" && sleep 30 && echo "IMAGE_REQUESTED"
adb exec-out screencap -p > shots/07ac-assistant-image.png
adb logcat -d | grep -a "WanasAi" | tail -4 > shots/ai-image-log.txt || true
cat shots/ai-image-log.txt
grep -q "image decoded" shots/ai-image-log.txt && echo "AI_IMAGE_OK" || echo "AI_IMAGE_FAILED"

echo "=== 4c16) profile: avatar upload + edit link (row 262) ==="
# إعادة تشغيل نضيفة: خطوة المساعد بتسيب الشاشة على المساعد ومفيش شريط تبويبات
adb shell am force-stop $PKG
adb shell monkey -p $PKG -c android.intent.category.LAUNCHER 1
bash scripts/wait_home.sh
sleep 12
adb push scripts/fixtures/portrait.jpg /sdcard/Pictures/qa-avatar.jpg >/dev/null 2>&1
adb shell am broadcast -a android.intent.action.MEDIA_SCANNER_SCAN_FILE -d file:///sdcard/Pictures/qa-avatar.jpg >/dev/null 2>&1
adb shell cmd media scan /sdcard/Pictures/qa-avatar.jpg >/dev/null 2>&1
sleep 2
python3 scripts/find_and_tap.py "الملف الشخصي" && sleep 3
adb exec-out screencap -p > shots/07ag-profile.png
python3 scripts/find_and_tap.py "غيّر صورة الملف الشخصي" && sleep 6 && echo "AVATAR_PICKER"
python3 scripts/tap_first_photo.py qa-avatar || python3 scripts/tap_first_photo.py || echo "AVATAR_PICK_FAILED"
sleep 25
adb logcat -d | grep -a "WanasProfile" | tail -6 > shots/profile-log.txt || true
cat shots/profile-log.txt
grep -q "image kind=avatar saved=true" shots/profile-log.txt && echo "AVATAR_SAVED" || echo "AVATAR_SAVE_FAILED"
adb exec-out screencap -p > shots/07ah-avatar.png
python3 scripts/find_and_tap_scroll.py "عدّل ركنك" 3 && sleep 4 && echo "EDIT_OPENED"
python3 scripts/find_and_tap.py "حقل الرابط الخارجي" && sleep 2
adb shell input text "wanas.app"; sleep 2
adb shell input keyevent 111; sleep 2
adb exec-out screencap -p > shots/07ai-edit-sheet.png
python3 scripts/find_and_tap.py "حفظ تعديل الركن" && sleep 6 && echo "EDIT_SAVED_TAPPED"
adb logcat -d | grep -a "WanasProfile" | tail -6 > shots/profile-log2.txt || true
cat shots/profile-log2.txt
grep -q "edit saved=true" shots/profile-log2.txt && echo "EDIT_SAVED" || echo "EDIT_SAVE_FAILED"
grep -q "link=wanas.app" shots/profile-log2.txt && echo "EDIT_LINK_OK" || echo "EDIT_LINK_MISSING"
adb exec-out screencap -p > shots/07aj-profile-after.png
python3 scripts/find_and_tap_scroll.py "افتح المتابعين" 3 && sleep 5 && echo "PEOPLE_OPENED"
adb shell uiautomator dump /sdcard/pl.xml >/dev/null 2>&1; adb shell cat /sdcard/pl.xml > shots/people-list.xml
adb logcat -d | grep -a "follows kind=" | tail -2 > shots/follows-log.txt || true
cat shots/follows-log.txt
grep -q "follows kind=followers" shots/follows-log.txt && echo "PEOPLE_OK" || echo "PEOPLE_FAILED"
adb exec-out screencap -p > shots/07ak-people.png
python3 scripts/find_and_tap.py "رجوع من القايمة" >/dev/null 2>&1; sleep 2

echo "=== 4c16b) profile: cover upload + post filters (row 262) ==="
python3 scripts/find_and_tap_deep.py "غيّر الغلاف" 6 && sleep 6 && echo "COVER_PICKER_OPENED"
python3 scripts/tap_first_photo.py qa-avatar || python3 scripts/tap_first_photo.py || echo "COVER_PICK_FAILED"
sleep 25
adb logcat -d | grep -a "WanasProfile" | tail -8 > shots/cover-log.txt || true
cat shots/cover-log.txt
grep -q "image kind=cover saved=true" shots/cover-log.txt && echo "COVER_SAVED" || echo "COVER_SAVE_FAILED"
adb exec-out screencap -p > shots/07ap-cover.png
python3 scripts/find_and_tap_deep.py "فلتر منشوراتي صور" 6 && sleep 3 && echo "FILTER_IMAGES_TAPPED"
adb shell uiautomator dump /sdcard/fimg.xml >/dev/null 2>&1; adb shell cat /sdcard/fimg.xml > shots/filter-images.xml
adb exec-out screencap -p > shots/07aq-filter-images.png
python3 scripts/find_and_tap.py "فلتر منشوراتي فيديو" && sleep 3 && echo "FILTER_VIDEO_TAPPED"
adb exec-out screencap -p > shots/07ar-filter-video.png
python3 scripts/find_and_tap.py "فلتر منشوراتي كتابة" && sleep 2 && echo "FILTER_TEXT_TAPPED"
python3 scripts/find_and_tap.py "فلتر منشوراتي الكل" && sleep 2 && echo "FILTER_ALL_BACK"
adb exec-out screencap -p > shots/07as-filter-all.png
adb shell am force-stop $PKG
adb shell monkey -p $PKG -c android.intent.category.LAUNCHER 1
bash scripts/wait_home.sh
sleep 12
bash scripts/clear_dialog.sh

echo "=== 4d1) who can message me: set to friends, then back to everyone ==="
# إعادة تشغيل نضيفة بدل سلسلة ضغطات رجوع هشّة (الرجوع سايب الشاشة على المساعد قبل كده)
adb shell am force-stop $PKG
adb shell monkey -p $PKG -c android.intent.category.LAUNCHER 1
bash scripts/wait_home.sh
sleep 12
python3 scripts/find_and_tap.py "الملف الشخصي" && sleep 4
python3 scripts/find_and_tap_deep.py "مين يقدر يبعتلك الأصدقاء بس" 6 && sleep 3 && echo "WHO_FRIENDS_TAPPED"
adb exec-out screencap -p > shots/08e-who-friends.png
adb logcat -d | grep -a "WanasDmSettings" | tail -3 > shots/dm-settings-log.txt || true
cat shots/dm-settings-log.txt
python3 scripts/find_and_tap.py "مين يقدر يبعتلك الكل" && sleep 3 && echo "WHO_EVERYONE_TAPPED"
adb logcat -d | grep -a "WanasDmSettings" | tail -4 > shots/dm-settings-log2.txt || true
cat shots/dm-settings-log2.txt
grep -q "set who=friends ok=true" shots/dm-settings-log.txt && echo "WHO_SET_FRIENDS_OK" || echo "WHO_SET_FRIENDS_FAILED"
grep -q "set who=everyone ok=true" shots/dm-settings-log2.txt && echo "WHO_SET_EVERYONE_OK" || echo "WHO_SET_EVERYONE_FAILED"

echo "=== 4c15) background removal on device: real photo + save + share ==="
adb push scripts/fixtures/portrait.jpg /sdcard/Pictures/qa-portrait.jpg >/dev/null 2>&1
adb shell am broadcast -a android.intent.action.MEDIA_SCANNER_SCAN_FILE -d file:///sdcard/Pictures/qa-portrait.jpg >/dev/null 2>&1
adb shell cmd media scan /sdcard/Pictures/qa-portrait.jpg >/dev/null 2>&1
sleep 2
adb shell am force-stop $PKG
adb shell monkey -p $PKG -c android.intent.category.LAUNCHER 1
bash scripts/wait_home.sh
sleep 12
python3 scripts/find_and_tap.py "الملف الشخصي" && sleep 4
python3 scripts/find_and_tap_scroll.py "تفريغ صورة" 4 && sleep 3 && echo "CUTOUT_OPENED"
python3 scripts/find_and_tap.py "اختار صورة للتفريغ" && sleep 6 && echo "CUTOUT_PICKER"
python3 scripts/tap_first_photo.py qa-portrait || python3 scripts/tap_first_photo.py || echo "CUTOUT_PICK_FAILED"
sleep 25
adb exec-out screencap -p > shots/07ad-cutout.png
adb shell uiautomator dump /sdcard/co.xml >/dev/null 2>&1; adb shell cat /sdcard/co.xml > shots/cutout-tree.xml
adb logcat -d | grep -a "WanasSegment\|WanasCutout" | tail -6 > shots/cutout-log.txt || true
cat shots/cutout-log.txt
grep -q "path=model" shots/cutout-log.txt && echo "CUTOUT_MODEL_OK" || echo "CUTOUT_MODEL_FAILED"
grep -o "اتشال [0-9]*٪" shots/cutout-tree.xml | head -1 > shots/cutout-ratio.txt || true
cat shots/cutout-ratio.txt
adb logcat -d | grep -a "WanasCutout: stamp switch initial" | tail -1 > shots/cutout-switch.txt || true
cat shots/cutout-switch.txt
grep -q "stamp switch initial on=false" shots/cutout-switch.txt && echo "CUTOUT_STAMP_DEFAULT_OFF" || echo "CUTOUT_STAMP_DEFAULT_BAD"
python3 scripts/find_and_tap.py "سويتش الختم" >/dev/null 2>&1; sleep 2
adb logcat -d | grep -a "WanasCutout: stamp switch on=" | tail -1 >> shots/cutout-switch.txt || true
cat shots/cutout-switch.txt
grep -q "stamp switch on=true" shots/cutout-switch.txt && echo "CUTOUT_STAMP_ON" || echo "CUTOUT_STAMP_TOGGLE_FAILED"
python3 scripts/find_and_tap.py "سويتش الختم" >/dev/null 2>&1; sleep 2
python3 scripts/find_and_tap.py "حفظ النتيجة" && sleep 4 && echo "SAVE_TAPPED"
adb shell content query --uri content://media/external/images/media --projection _display_name > shots/media-names.txt 2>&1 || true
grep -o "wanas-cutout[^,]*" shots/media-names.txt | tail -2
grep -q "wanas-cutout" shots/media-names.txt && echo "SAVE_OK" || echo "SAVE_FAILED"
adb exec-out screencap -p > shots/07ae-cutout-saved.png
python3 scripts/find_and_tap.py "مشاركة النتيجة" && sleep 4 && echo "SHARE_TAPPED"
adb shell uiautomator dump /sdcard/sh2.xml >/dev/null 2>&1; adb shell cat /sdcard/sh2.xml > shots/share-sheet.xml
grep -qi "مشاركة\|Share\|Nearby" shots/share-sheet.xml && echo "SHARE_SHEET_OK" || echo "SHARE_SHEET_FAILED"
adb exec-out screencap -p > shots/07af-cutout-share.png
adb shell input keyevent 4; sleep 2
adb shell input keyevent 4; sleep 2
adb logcat -d | grep -a "WanasCutout" | tail -4 > shots/cutout-save-log.txt || true
cat shots/cutout-save-log.txt
python3 scripts/find_and_tap.py "رجوع من التفريغ" >/dev/null 2>&1; sleep 2

echo "=== 4c17) verification badges (15 tones) ==="
adb shell am force-stop $PKG
adb shell monkey -p $PKG -c android.intent.category.LAUNCHER 1
bash scripts/wait_home.sh
sleep 12
bash scripts/clear_dialog.sh
python3 scripts/find_and_tap.py "الملف الشخصي" && sleep 4
python3 scripts/find_and_tap_deep.py "شارات التوثيق" 6 && sleep 3 && echo "BADGES_OPENED"
adb shell uiautomator dump /sdcard/bd.xml >/dev/null 2>&1; adb shell cat /sdcard/bd.xml > shots/badges-tree.xml
grep -c "شارة" shots/badges-tree.xml | sed 's/^/BADGE_ROWS=/'
adb exec-out screencap -p > shots/07al-badges.png
python3 scripts/find_and_tap.py "رجوع من الشارات" >/dev/null 2>&1; sleep 2

echo "=== 4d2) app PIN: set, restart, unlock, remove ==="
python3 scripts/find_and_tap_deep.py "قفل التطبيق" 6 && sleep 2 && echo "PIN_CARD_OPENED"
python3 scripts/find_and_tap.py "رمز جديد" && adb shell input text "1234"
python3 scripts/find_and_tap.py "تأكيد الرمز" && adb shell input text "1234"
adb shell input keyevent 111
sleep 1
python3 scripts/find_and_tap.py "حفظ الرمز" && sleep 3 && echo "PIN_SAVED_TAPPED"
adb shell uiautomator dump /sdcard/pinsave.xml >/dev/null 2>&1; adb shell cat /sdcard/pinsave.xml > shots/pin-saved.xml
adb exec-out screencap -p > shots/08b-pin-set.png
adb shell am force-stop $PKG
adb shell monkey -p $PKG -c android.intent.category.LAUNCHER 1
bash scripts/wait_home.sh
sleep 12
bash scripts/clear_dialog.sh
adb shell uiautomator dump /sdcard/gate.xml >/dev/null 2>&1; adb shell cat /sdcard/gate.xml > shots/pin-gate.xml
adb exec-out screencap -p > shots/08c-pin-gate.png
if grep -q "ونس مقفول" shots/pin-gate.xml; then echo "PIN_GATE_VISIBLE"; else echo "PIN_GATE_MISSING"; fi
python3 scripts/find_and_tap.py "رمز PIN" && adb shell input text "1234"
adb shell input keyevent 111
sleep 1
python3 scripts/find_and_tap.py "فتح القفل" && sleep 6 && echo "PIN_UNLOCK_TAPPED"
adb shell uiautomator dump /sdcard/home2.xml >/dev/null 2>&1; adb shell cat /sdcard/home2.xml > shots/pin-home.xml
adb exec-out screencap -p > shots/08d-pin-unlocked.png
if grep -q "الرئيسية" shots/pin-home.xml; then echo "PIN_UNLOCKED_HOME"; else echo "PIN_UNLOCK_FAILED"; fi
echo "=== 4c11) chat lock: lock a conversation with the PIN, reopen it, unlock ==="
python3 scripts/find_and_tap.py "الونسة" >/dev/null 2>&1; sleep 4
python3 scripts/find_and_tap.py "ونس تجريبي" --long && sleep 3 && echo "CHAT_LONG_PRESSED"
python3 scripts/find_and_tap.py "قفل المحادثة" && sleep 3 && echo "CHAT_LOCK_TAPPED"
adb exec-out screencap -p > shots/07w-chat-lock-menu.png
python3 scripts/find_and_tap.py "ونس تجريبي" >/dev/null 2>&1; sleep 4
adb shell uiautomator dump /sdcard/cl.xml >/dev/null 2>&1; adb shell cat /sdcard/cl.xml > shots/chat-locked-check.xml
adb exec-out screencap -p > shots/07x-chat-locked.png
if grep -q "المحادثة مقفولة" shots/chat-locked-check.xml; then echo "CHAT_LOCK_GATE_VISIBLE"; else echo "CHAT_LOCK_GATE_MISSING"; fi
python3 scripts/find_and_tap.py "رمز فتح المحادثة" && adb shell input text "1234"
adb shell input keyevent 111; sleep 1
for i in 1 2 3; do
  python3 scripts/find_and_tap.py "تأكيد فتح المحادثة" && sleep 4
  adb shell uiautomator dump /sdcard/cl2.xml >/dev/null 2>&1; adb shell cat /sdcard/cl2.xml > shots/chat-unlocked-check.xml
  grep -q "اكتب رسالة" shots/chat-unlocked-check.xml && break
  python3 scripts/find_and_tap.py "رمز فتح المحادثة" >/dev/null 2>&1 && adb shell input text "1234"; adb shell input keyevent 111; sleep 1
done
echo "CHAT_UNLOCK_TAPPED"
adb shell uiautomator dump /sdcard/cl2.xml >/dev/null 2>&1; adb shell cat /sdcard/cl2.xml > shots/chat-unlocked-check.xml
if grep -q "اكتب رسالة" shots/chat-unlocked-check.xml; then echo "CHAT_UNLOCKED"; else echo "CHAT_UNLOCK_FAILED"; fi
adb logcat -d | grep -a "WanasChatLock" | tail -6 > shots/chat-lock-log.txt || true
cat shots/chat-lock-log.txt
python3 scripts/find_and_tap.py "رجوع" >/dev/null 2>&1 || adb shell input keyevent 111
sleep 2

# نشيل القفل بعد الاختبار عشان الخطوات اللي بعده متتقفلش
python3 scripts/find_and_tap.py "الملف الشخصي" >/dev/null 2>&1; sleep 3
python3 scripts/find_and_tap.py "قفل التطبيق" >/dev/null 2>&1; sleep 2
python3 scripts/find_and_tap.py "شيل القفل" && sleep 2 && echo "PIN_REMOVED"
adb shell am force-stop $PKG
adb shell monkey -p $PKG -c android.intent.category.LAUNCHER 1
bash scripts/wait_home.sh
sleep 10
bash scripts/clear_dialog.sh
python3 scripts/find_and_tap.py "الرئيسية" >/dev/null 2>&1 || true
sleep 2

echo "=== 4e) majlis tab ==="
SW=$(adb shell wm size | sed -E 's/.* ([0-9]+)x([0-9]+).*/\1/')
SH=$(adb shell wm size | sed -E 's/.* ([0-9]+)x([0-9]+).*/\2/')
for i in 1 2 3; do
  adb shell input tap $(( SW / 2 )) $(( SH - 150 ))
  sleep 5
  adb shell uiautomator dump /sdcard/mt.xml >/dev/null 2>&1; adb shell cat /sdcard/mt.xml > shots/majlis-tab-check.xml
  if grep -qE "قائمة المجالس|مفيش مجالس" shots/majlis-tab-check.xml; then echo "MAJLIS_TAB_OPEN"; break; fi
  echo "MAJLIS_TAB_RETRY_$i"
done
adb exec-out screencap -p > shots/09-majlis-tab.png

echo "=== 4f) composer ==="
SW=$(adb shell wm size | sed -E 's/.* ([0-9]+)x([0-9]+).*/\1/')
SH=$(adb shell wm size | sed -E 's/.* ([0-9]+)x([0-9]+).*/\2/')
adb shell input tap $(( SW * 9 / 10 )) $(( SH - 150 ))
sleep 4
python3 scripts/find_and_tap.py "اكتب بوست" && sleep 4 && adb exec-out screencap -p > shots/10-composer.png && echo "COMPOSER_OPEN"
python3 scripts/find_and_tap.py "نص البوست" && adb shell input text "skeleton%spost%sfrom%sCI" && sleep 2
python3 scripts/find_and_tap.py "نشر البوست" && sleep 8 && adb exec-out screencap -p > shots/10b-after-post.png && echo "POST_SENT"
adb shell uiautomator dump /sdcard/cp.xml >/dev/null 2>&1; adb shell cat /sdcard/cp.xml > shots/after-post-check.xml

echo "=== 4c17) watermark download: image + video (row 300) ==="

# باس واحد للختم على صورة: يزرع بوست بالمقاس المطلوب (بيبقى الأحدث)، ينزّل بختم، ويسحب الصورة
wm_image_pass() {
  LABEL="$1"; FIX="$2"; OUT="$3"; MARK="$4"
  echo "--- watermark image pass: $LABEL"
  FIXTURE="$FIX" BODY="بوست اختبار — ختم $LABEL" SUFFIX="wm-$LABEL" \
    python3 scripts/seed_image_post.py || echo "WM_SEED_FAILED_$LABEL"
  adb shell am force-stop $PKG
  adb shell monkey -p $PKG -c android.intent.category.LAUNCHER 1
bash scripts/wait_home.sh
  sleep 12
  bash scripts/clear_dialog.sh
  python3 scripts/find_and_tap.py "الملف الشخصي" && sleep 5
  python3 scripts/find_and_tap_deep.py "فلتر منشوراتي صور" 12 && sleep 3 && echo "WM_IMAGES_FILTER_$LABEL"
  adb logcat -d | grep -a "WanasPosts: mine" | tail -1 > shots/posts-mine-$LABEL.txt || true
  cat shots/posts-mine-$LABEL.txt
  python3 scripts/find_and_tap_deep.py "تنزيل صورة" 8 && sleep 3 && echo "WM_SHEET_OPENED_$LABEL"
  adb exec-out screencap -p > shots/07al-watermark-sheet.png
  python3 scripts/type_into.py "نص الختم" "WANAS-QA" || echo "WM_TYPE_FAILED_$LABEL"
  adb shell input keyevent 111; sleep 1
  adb exec-out screencap -p > shots/07am-watermark-sheet-filled.png
  python3 scripts/find_and_tap.py "تنزيل بختم" && sleep 30 && echo "WM_IMG_TAPPED_$LABEL"
  adb logcat -d | grep -a "WanasWatermark" | tail -12 > shots/watermark-img-log-$LABEL.txt || true
  cat shots/watermark-img-log-$LABEL.txt
  grep -q "img ok=true" shots/watermark-img-log-$LABEL.txt && echo "$MARK" || echo "WM_IMG_FAILED_$LABEL"
  IMG=$(adb shell ls -1t /sdcard/Pictures/WANAS/wanas-post-*.png 2>/dev/null | tr -d '\r' | head -1)
  if [ -n "$IMG" ]; then adb pull "$IMG" "shots/$OUT" >/dev/null 2>&1 && echo "WM_IMG_PULLED_$LABEL $IMG"; fi
  python3 scripts/find_and_tap.py "إلغاء التنزيل" >/dev/null 2>&1; sleep 2
}

# أصغر حالة (٣٠٠×٣٠٠) والحالة العادية (١٠٨٠×١٩٢٠)
wm_image_pass "300" "scripts/fixtures/sq300.jpg" "07an-watermarked.png" "WM_IMG_OK"
wm_image_pass "1080" "scripts/fixtures/tall1080.jpg" "07an2-watermarked.png" "WM_IMG2_OK"
adb shell ls -1 /sdcard/Pictures/WANAS/ > shots/wm-img-files.txt 2>&1 || true
cat shots/wm-img-files.txt

python3 scripts/find_and_tap_deep.py "فلتر منشوراتي فيديو" 12 && sleep 3 && echo "WM_VIDEO_FILTER"
python3 scripts/find_and_tap_deep.py "تنزيل فيديو" 8 && sleep 3 && echo "WM_VID_SHEET_OPENED"
python3 scripts/find_and_tap.py "تنزيل بختم" && sleep 90 && echo "WM_VID_TAPPED"
adb logcat -d | grep -a "WanasWatermark" | tail -14 > shots/watermark-vid-log.txt || true
cat shots/watermark-vid-log.txt
grep -q "vid ok=true" shots/watermark-vid-log.txt && echo "WM_VID_OK" || echo "WM_VID_FAILED"
adb shell ls -1 /sdcard/Movies/WANAS/ > shots/wm-vid-files.txt 2>&1 || true
cat shots/wm-vid-files.txt
VID=$(adb shell ls -1t /sdcard/Movies/WANAS/*.mp4 2>/dev/null | tr -d '\r' | head -1)
if [ -n "$VID" ]; then adb pull "$VID" shots/07ao-watermarked.mp4 >/dev/null 2>&1 && echo "WM_VID_PULLED $VID"; fi
adb exec-out screencap -p > shots/07ap-after-download.png
python3 scripts/find_and_tap.py "إلغاء التنزيل" >/dev/null 2>&1; sleep 2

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

echo "=== 4c21) adhkar: index, chapter, counter (row 270) ==="
bash scripts/ensure_app.sh
adb shell am force-stop $PKG
adb shell monkey -p $PKG -c android.intent.category.LAUNCHER 1
bash scripts/wait_home.sh
sleep 12
bash scripts/clear_dialog.sh
python3 scripts/find_and_tap.py "الملف الشخصي" && sleep 3
python3 scripts/find_and_tap_deep.py "الأذكار والرقية" 6 && sleep 4 && echo "ADHKAR_OPENED"
adb logcat -d | grep -a "WanasAdhkar" | tail -3 > shots/adhkar-log.txt || true
cat shots/adhkar-log.txt
grep -q "chapters=" shots/adhkar-log.txt && echo "ADHKAR_LOADED" || echo "ADHKAR_LOAD_FAILED"
adb exec-out screencap -p > shots/07bb-adhkar.png
python3 scripts/find_and_tap_deep.py "باب " 3 && sleep 3 && echo "ADHKAR_CHAPTER_OPENED"
adb exec-out screencap -p > shots/07bc-adhkar-chapter.png
python3 scripts/find_and_tap.py "ذكر 1" && sleep 1
python3 scripts/find_and_tap.py "ذكر 1" && sleep 1
adb logcat -d | grep -a "count chapter" | tail -2 > shots/adhkar-count.txt || true
cat shots/adhkar-count.txt
grep -q "value=" shots/adhkar-count.txt && echo "ADHKAR_COUNT_OK" || echo "ADHKAR_COUNT_FAILED"
adb exec-out screencap -p > shots/07bd-adhkar-count.png
python3 scripts/find_and_tap.py "رجوع من الباب" >/dev/null 2>&1; sleep 2

echo "=== 4c22) hadith + tasbih (rows 271, 273) ==="
bash scripts/ensure_app.sh
python3 scripts/find_and_tap.py "رجوع من الأذكار" >/dev/null 2>&1; sleep 2
python3 scripts/find_and_tap_deep.py "الحديث الشريف" 6 && sleep 4 && echo "HADITH_OPENED"
adb logcat -d | grep -a "WanasHadith" | tail -3 > shots/hadith-log.txt || true
cat shots/hadith-log.txt
grep -q "books=" shots/hadith-log.txt && echo "HADITH_LOADED" || echo "HADITH_LOAD_FAILED"
adb exec-out screencap -p > shots/07be-hadith.png
python3 scripts/find_and_tap_deep.py "باب حديث " 3 && sleep 3 && echo "HADITH_BOOK_OPENED"
adb exec-out screencap -p > shots/07bf-hadith-book.png
python3 scripts/find_and_tap.py "رجوع من باب الحديث" >/dev/null 2>&1; sleep 2
python3 scripts/find_and_tap.py "رجوع من الحديث" >/dev/null 2>&1; sleep 2
python3 scripts/find_and_tap_deep.py "السبحة" 6 && sleep 3 && echo "TASBIH_OPENED"
adb shell input tap 540 860; sleep 1
adb shell input tap 540 860; sleep 1
adb shell uiautomator dump /sdcard/tasbih.xml >/dev/null 2>&1; adb shell cat /sdcard/tasbih.xml > shots/tasbih-ui.xml
adb logcat -d | grep -a "WanasTasbih" | tail -4 > shots/tasbih-log.txt || true
cat shots/tasbih-log.txt
grep -q "tap count=" shots/tasbih-log.txt && echo "TASBIH_COUNT_OK" || echo "TASBIH_COUNT_FAILED"
adb logcat -d | grep -a "WanasHaptics" | tail -3 > shots/haptics-log.txt || true
cat shots/haptics-log.txt
grep -q "WanasHaptics: tap ok=" shots/haptics-log.txt && echo "HAPTICS_OK" || echo "HAPTICS_FAILED"
adb exec-out screencap -p > shots/07bg-tasbih.png
python3 scripts/find_and_tap.py "تصفير السبحة" && sleep 1 && echo "TASBIH_RESET"

echo "=== 4c23) prayer times on device (row 274) ==="
bash scripts/ensure_app.sh
adb shell am force-stop $PKG
adb shell monkey -p $PKG -c android.intent.category.LAUNCHER 1
bash scripts/wait_home.sh
sleep 12
bash scripts/clear_dialog.sh
python3 scripts/find_and_tap.py "الملف الشخصي" && sleep 4
python3 scripts/find_and_tap_deep.py "مواقيت الصلاة" 8 && sleep 4 && echo "PRAYER_OPENED"
adb logcat -d | grep -a "WanasPrayer" | tail -4 > shots/prayer-log.txt || true
cat shots/prayer-log.txt
grep -q "selftest ok=true" shots/prayer-log.txt && echo "PRAYER_SELFTEST_OK" || echo "PRAYER_SELFTEST_FAILED"
grep -q "city=" shots/prayer-log.txt && echo "PRAYER_TIMES_LOGGED" || echo "PRAYER_TIMES_MISSING"
adb exec-out screencap -p > shots/07bh-prayer.png
python3 scripts/find_and_tap.py "مدينة الجيزة" && sleep 3 && echo "PRAYER_CITY_SWITCH"
adb logcat -d | grep -a "WanasPrayer" | tail -2 > shots/prayer-log2.txt || true
cat shots/prayer-log2.txt
grep -q "city=الجيزة" shots/prayer-log2.txt && echo "PRAYER_CITY_OK" || echo "PRAYER_CITY_FAILED"
adb exec-out screencap -p > shots/07bi-prayer-giza.png
python3 scripts/find_and_tap.py "رجوع من الصلاة" >/dev/null 2>&1; sleep 2

echo "=== 4c24) ramadan screen (row 275) ==="
bash scripts/ensure_app.sh
adb shell am force-stop $PKG
adb shell monkey -p $PKG -c android.intent.category.LAUNCHER 1
bash scripts/wait_home.sh
sleep 12
bash scripts/clear_dialog.sh
python3 scripts/find_and_tap.py "الملف الشخصي" && sleep 4
python3 scripts/find_and_tap_deep.py "رمضان" 8 && sleep 4 && echo "RAMADAN_OPENED"
adb logcat -d | grep -a "WanasRamadan" | tail -3 > shots/ramadan-log.txt || true
cat shots/ramadan-log.txt
grep -q "hijri=" shots/ramadan-log.txt && echo "RAMADAN_HIJRI_OK" || echo "RAMADAN_HIJRI_FAILED"
adb exec-out screencap -p > shots/07bj-ramadan.png
python3 scripts/find_and_tap.py "سبحة رمضان" && sleep 1
python3 scripts/find_and_tap.py "سبحة رمضان" && sleep 1
adb logcat -d | grep -a "tasbih count=" | tail -2 > shots/ramadan-tasbih.txt || true
cat shots/ramadan-tasbih.txt
grep -q "tasbih count=" shots/ramadan-tasbih.txt && echo "RAMADAN_TASBIH_OK" || echo "RAMADAN_TASBIH_FAILED"
adb exec-out screencap -p > shots/07bk-ramadan-tasbih.png
python3 scripts/find_and_tap.py "أذكار رمضان" && sleep 3 && echo "RAMADAN_ADHKAR_LINK"
python3 scripts/find_and_tap.py "رجوع من الأذكار" >/dev/null 2>&1; sleep 2

echo "=== 4c25) starred, visitors, memories (rows 267, 266) ==="
bash scripts/ensure_app.sh
adb shell am force-stop $PKG
adb shell monkey -p $PKG -c android.intent.category.LAUNCHER 1
bash scripts/wait_home.sh
sleep 12
bash scripts/clear_dialog.sh
python3 scripts/find_and_tap.py "الملف الشخصي" && sleep 4
python3 scripts/find_and_tap_deep.py "رسائل مميزة" 8 && sleep 4 && echo "STARRED_OPENED"
adb logcat -d | grep -a "WanasStarred" | tail -2 > shots/starred-log.txt || true
cat shots/starred-log.txt
grep -q "WanasStarred: count=" shots/starred-log.txt && echo "STARRED_OK" || echo "STARRED_FAILED"
adb exec-out screencap -p > shots/07bl-starred.png
python3 scripts/find_and_tap.py "رجوع من المميزة" >/dev/null 2>&1; sleep 2
python3 scripts/find_and_tap_deep.py "زوار ركنك" 8 && sleep 4 && echo "VISITORS_OPENED"
adb logcat -d | grep -a "WanasVisitors" | tail -2 > shots/visitors-log.txt || true
cat shots/visitors-log.txt
grep -q "WanasVisitors: count=" shots/visitors-log.txt && echo "VISITORS_OK" || echo "VISITORS_FAILED"
adb exec-out screencap -p > shots/07bm-visitors.png
python3 scripts/find_and_tap.py "رجوع من الزوار" >/dev/null 2>&1; sleep 2
python3 scripts/find_and_tap_deep.py "ذكريات ونس" 8 && sleep 4 && echo "MEMORIES_OPENED"
adb logcat -d | grep -a "WanasMemories" | tail -2 > shots/memories-log.txt || true
cat shots/memories-log.txt
grep -q "WanasMemories: count=" shots/memories-log.txt && echo "MEMORIES_OK" || echo "MEMORIES_FAILED"
adb exec-out screencap -p > shots/07bn-memories.png
python3 scripts/find_and_tap.py "رجوع من الذكريات" >/dev/null 2>&1; sleep 2

echo "=== 4c26) asma allah + quran duas (row 273) ==="
bash scripts/ensure_app.sh
adb shell am force-stop $PKG
adb shell monkey -p $PKG -c android.intent.category.LAUNCHER 1
bash scripts/wait_home.sh
sleep 12
bash scripts/clear_dialog.sh
python3 scripts/find_and_tap.py "الملف الشخصي" && sleep 4
python3 scripts/find_and_tap_deep.py "أسماء الله الحسنى" 10 && sleep 4 && echo "ASMA_OPENED"
adb logcat -d | grep -a "WanasAsma" | tail -2 > shots/asma-log.txt || true
cat shots/asma-log.txt
grep -q "WanasAsma: count=" shots/asma-log.txt && echo "ASMA_OK" || echo "ASMA_FAILED"
python3 scripts/find_and_tap.py "اسم 1" >/dev/null 2>&1; sleep 2
adb exec-out screencap -p > shots/07bo-asma.png
python3 scripts/find_and_tap.py "رجوع من الأسماء" >/dev/null 2>&1; sleep 2
python3 scripts/find_and_tap_deep.py "أدعية القرآن" 10 && sleep 4 && echo "DUAS_OPENED"
adb logcat -d | grep -a "WanasQuranDuas" | tail -2 > shots/duas-log.txt || true
cat shots/duas-log.txt
grep -q "WanasQuranDuas: count=" shots/duas-log.txt && echo "DUAS_OK" || echo "DUAS_FAILED"
adb exec-out screencap -p > shots/07bp-quran-duas.png
python3 scripts/find_and_tap.py "رجوع من الأدعية" >/dev/null 2>&1; sleep 2

echo "=== 4c27) time capsule (row 265) ==="
bash scripts/ensure_app.sh
adb shell am force-stop $PKG
adb shell monkey -p $PKG -c android.intent.category.LAUNCHER 1
bash scripts/wait_home.sh
sleep 12
bash scripts/clear_dialog.sh
python3 scripts/find_and_tap.py "الملف الشخصي" && sleep 4
python3 scripts/find_and_tap_deep.py "كبسولة الزمن" 12 && sleep 4 && echo "CAPSULE_OPENED"
adb logcat -d | grep -a "WanasCapsules" | tail -3 > shots/capsule-log.txt || true
cat shots/capsule-log.txt
adb exec-out screencap -p > shots/07bq-capsule.png
python3 scripts/find_and_tap.py "عنوان الكبسولة" >/dev/null 2>&1; sleep 1
adb shell input text "QA%sCapsule" 2>/dev/null || true
adb shell input keyevent 111 2>/dev/null || true
sleep 1
python3 scripts/find_and_tap.py "اقفل الكبسولة" && sleep 5
adb logcat -d | grep -a "WanasCapsules: create" | tail -2 > shots/capsule-create.txt || true
cat shots/capsule-create.txt
grep -q "create http=201" shots/capsule-create.txt && echo "CAPSULE_CREATED" || echo "CAPSULE_CREATE_FAILED"
adb logcat -d | grep -a "WanasCapsules: count=" | tail -1
adb exec-out screencap -p > shots/07br-capsule-created.png
python3 scripts/find_and_tap.py "رجوع من الكبسولة" >/dev/null 2>&1; sleep 2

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
python3 scripts/type_into.py "بحث عن شخص" "wanasqa2" || echo "THANKS_SEARCH_TYPE_FAILED"
sleep 4
adb exec-out screencap -p > shots/07bs2-thanks-search.png
python3 scripts/find_and_tap_deep.py "شخص " 4 && sleep 2 && echo "THANKS_PICKED"
python3 scripts/type_into.py "نص الشكر" "thanks qa2" || echo "THANKS_MSG_TYPE_FAILED"
adb shell input keyevent 111; sleep 1
adb exec-out screencap -p > shots/07bs3-thanks-filled.png
python3 scripts/find_and_tap.py "ابعت البطاقة" && sleep 6 && echo "THANKS_SEND_TAPPED"
adb logcat -d | grep -a "WanasThanks: send" | tail -3 > shots/thanks-send-log.txt || true
cat shots/thanks-send-log.txt
grep -q "WanasThanks: send http=201" shots/thanks-send-log.txt && echo "THANKS_SENT" || echo "THANKS_SEND_FAILED"
adb exec-out screencap -p > shots/07bs4-thanks-sent.png
python3 scripts/find_and_tap.py "رجوع من الشكر" >/dev/null 2>&1; sleep 2

echo "=== 4c29) remix (row 270) ==="
bash scripts/ensure_app.sh
python3 scripts/find_and_tap_deep.py "الريمكس" 14 && sleep 5 && echo "REMIX_OPENED"
adb logcat -d | grep -a "WanasRemix: requests=" | tail -1 > shots/remix-log.txt || true
cat shots/remix-log.txt
python3 scripts/find_and_tap.py "سويتش الموافقة التلقائية" >/dev/null 2>&1; sleep 4
adb logcat -d | grep -a "WanasRemix: set" | tail -1 > shots/remix-set.txt || true
cat shots/remix-set.txt
grep -q "WanasRemix: set .* http=204" shots/remix-set.txt && echo "REMIX_SAVED" || echo "REMIX_SAVE_FAILED"
python3 scripts/find_and_tap.py "سويتش الموافقة التلقائية" >/dev/null 2>&1; sleep 3
adb exec-out screencap -p > shots/07bt-remix.png
python3 scripts/find_and_tap.py "رجوع من الريمكس" >/dev/null 2>&1; sleep 2

echo "=== 4c30) search: people, posts, rooms (row 277) ==="
bash scripts/ensure_app.sh
adb shell am force-stop $PKG
adb shell monkey -p $PKG -c android.intent.category.LAUNCHER 1
bash scripts/wait_home.sh
sleep 12
bash scripts/clear_dialog.sh
python3 scripts/find_and_tap.py "الملف الشخصي" && sleep 4
python3 scripts/find_and_tap_deep.py "البحث" 16 && sleep 4 && echo "SEARCH_OPENED"
python3 scripts/type_into.py "خانة البحث" "a" || echo "SEARCH_TYPE_FAILED"
python3 scripts/find_and_tap.py "زر البحث" && sleep 5
adb logcat -d | grep -a "WanasSearch" | tail -4 > shots/search-log.txt || true
cat shots/search-log.txt
grep -q "WanasSearch: term=" shots/search-log.txt && echo "SEARCH_OK" || echo "SEARCH_FAILED"
adb exec-out screencap -p > shots/07bu-search.png
python3 scripts/find_and_tap.py "تبويب منشورات" >/dev/null 2>&1; sleep 2
adb exec-out screencap -p > shots/07bv-search-posts.png
python3 scripts/find_and_tap.py "رجوع من البحث" >/dev/null 2>&1; sleep 2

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

echo "=== 4c32) offline upload queue (row 282) ==="
bash scripts/ensure_app.sh
adb shell am force-stop $PKG
adb shell monkey -p $PKG -c android.intent.category.LAUNCHER 1
bash scripts/wait_home.sh
sleep 12
bash scripts/clear_dialog.sh
adb shell cmd connectivity airplane-mode enable || true
sleep 6
adb shell settings get global airplane_mode_on
python3 scripts/find_and_tap.py "اكتب بوست" && sleep 3 && echo "UPLOAD_COMPOSER_OPENED"
python3 scripts/type_into.py "نص البوست" "بوست من غير نت $RANDOM" || echo "UPLOAD_TYPE_FAILED"
adb shell input keyevent 111; sleep 1
python3 scripts/find_and_tap.py "نشر البوست" && sleep 5 && echo "UPLOAD_PUBLISH_TAPPED"
adb logcat -d | grep -a "WanasUpload" | tail -6 > shots/upload-queue-log.txt || true
cat shots/upload-queue-log.txt
grep -q "WanasUpload: queued" shots/upload-queue-log.txt && echo "UPLOAD_QUEUED" || echo "UPLOAD_QUEUE_FAILED"
adb exec-out screencap -p > shots/07ca-upload-queued.png
python3 scripts/find_and_tap.py "إغلاق شيت الكتابة" >/dev/null 2>&1 || adb shell input keyevent 4
sleep 4
adb exec-out screencap -p > shots/07ca2-upload-queue-chip.png
adb shell cmd connectivity airplane-mode disable || true
sleep 30
adb logcat -d | grep -a "WanasUpload" | tail -10 > shots/upload-drain-log.txt || true
cat shots/upload-drain-log.txt
grep -q "drained id=.* ok=true" shots/upload-drain-log.txt && echo "UPLOAD_DRAINED" || echo "UPLOAD_DRAIN_FAILED"
adb exec-out screencap -p > shots/07cb-upload-drained.png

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

echo "=== 5) light mode ==="
adb shell cmd uimode night no || true
sleep 6
adb exec-out screencap -p > shots/05-home-light.png
adb shell cmd uimode night yes || true
adb logcat -d > shots/logcat.txt
adb logcat -d | grep -aE "WanasTyping|WanasScheduled|WanasDmSettings|WanasNotifs|WanasPin|WanasChatLock|WanasChatActions|WanasPick|WanasVoice|WanasNet" | tail -60 > shots/tags.txt || true
ls -l shots
