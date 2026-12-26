#!/usr/bin/env bash
# ران الـinstrumentation: سويت واحد على البيلد الحقيقي.
#
# اختبار «النشر فشل» مش محتاج بيلد تاني: بيسجّل دخول حقيقي، وبعدين بيوجّه
# WanasConfig.SUPABASE_URL لعنوان ميت من جوه الاختبار نفسه — فكل طلب OkHttp
# بيفشل فعلًا (مش mock)، والجلسة بتفضل. الإعداد بيرجع في @After.
#
# مفيش `set -e`: بنكمل لحد الآخر عشان اللوجات والأرتيفاكتس تترفع في كل الحالات.
set +e

QA_ARGS=(
  "-Pandroid.testInstrumentationRunnerArguments.QA_EMAIL=$QA_EMAIL"
  "-Pandroid.testInstrumentationRunnerArguments.QA_PASSWORD=$QA_PASSWORD"
)

gradle :app:connectedDebugAndroidTest --no-daemon -Dorg.gradle.jvmargs="-Xmx3g" \
  -Pandroid.testInstrumentationRunnerArguments.class=app.wanas.TypingTest,app.wanas.ComposerTest,app.wanas.UploadQueueTest,app.wanas.OfflineQueueUiTest,app.wanas.ThanksCardTest,app.wanas.MediaQueueTest \
  "${QA_ARGS[@]}" > instrumentation-suite.log 2>&1
RC=$?
cat instrumentation-suite.log
echo "===== INSTRUMENTATION_EXIT=$RC ====="

# العلامات اللي الاختبارات بتطبعها بتظهر في اللوجكات مش في مخرجات gradle
# لقطة الموجز من الاختبار: بتتكتب في مجلد التطبيق الخارجي وبتتسحب هنا
mkdir -p shots
# ===== الرفع في الخلفية (بند ٢٨٢): التطبيق بيتقفل في نص الرفع =====
echo "===== BACKGROUND_UPLOAD_START ====="
gradle :app:installDebug :app:installDebugAndroidTest --no-daemon -Dorg.gradle.jvmargs="-Xmx3g" > install.log 2>&1
tail -3 install.log
adb logcat -c
adb shell am instrument -w -e class app.wanas.BackgroundUploadTest#startUpload \
  -e QA_EMAIL "$QA_EMAIL" -e QA_PASSWORD "$QA_PASSWORD" \
  app.wanas.test/androidx.test.runner.AndroidJUnitRunner > bg-start.log 2>&1
tail -5 bg-start.log
# النص فيه مسافات — بناخد اللي بعد العلامة لحد آخر السطر
BG_BODY=$(grep -a 'BG_ENQUEUED' bg-start.log | tail -1 | sed 's/.*body=//' | tr -d '\r')
if [ -z "$BG_BODY" ]; then
  BG_BODY=$(adb logcat -d | grep -a 'BG_ENQUEUED' | tail -1 | sed 's/.*body=//' | tr -d '\r')
fi
echo "BG_BODY=$BG_BODY"
# نستنى شوية عشان الرفع يبدأ فعلًا ويترفع جزء منه قبل القفل (دليل الاستكمال)
sleep 6
# نقفل التطبيق خالص في نص الرفع
adb shell am force-stop app.wanas
echo "BG_FORCE_STOPPED"
sleep 10
adb shell am start -n app.wanas/.MainActivity >/dev/null 2>&1
echo "BG_REOPENED"
# بنسأل الداتا كل ١٠ ثواني بدل ما نحكم بميعاد ثابت — الرفع بياخد وقت على المحاكي
BG_OK=0
# ١٢ دقيقة مراقبة: لو النظام قتل الشغل هيتوقف هنا وهبان
for i in $(seq 1 24); do
  sleep 30
  OUT=$(python3 scripts/check_post_once.py "$BG_BODY" 2>&1)
  echo "BG_POLL_$i $(echo "$OUT" | grep -o 'POST_COUNT=[0-9]*' | head -1)"
  if echo "$OUT" | grep -q '^POST_COUNT=1'; then
    echo "BG_POST_READY_AFTER=$((i * 30))s"
    echo "$OUT"
    BG_OK=1
    break
  fi
done
adb logcat -d | grep -aE "BG_|WanasUpload" | tail -60 > bg-log.txt
cat bg-log.txt
echo "===== BACKGROUND_UPLOAD_CHECK ====="
[ "$BG_OK" = "1" ] || python3 scripts/check_post_once.py "$BG_BODY"

# اللقطة من المعرض (MediaStore) — gradle بيلغي تثبيت التطبيق بعد الاختبار فمجلده بيختفي
adb pull /sdcard/Pictures/wanas/feed-media.png shots/07media-feed.png 2>/dev/null
if [ -s shots/07media-feed.png ]; then echo "MEDIA_SHOT_PULLED bytes=$(wc -c < shots/07media-feed.png)"; else echo "MEDIA_SHOT_PULL_FAILED"; rm -f shots/07media-feed.png; fi
adb logcat -d -v time > logcat-instr.txt
adb shell settings get global http_proxy >> logcat-instr.txt
exit $RC
