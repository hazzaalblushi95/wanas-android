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
# لوج السويت لازم يتسحب دلوقتي: الـbuffer بيتلف بعد مراحل الرفع الطويلة
adb logcat -d -v time > logcat-suite.txt

# العلامات اللي الاختبارات بتطبعها بتظهر في اللوجكات مش في مخرجات gradle
# لقطة الموجز من الاختبار: بتتكتب في مجلد التطبيق الخارجي وبتتسحب هنا
mkdir -p shots
# ===== الرفع في الخلفية (بند ٢٨٢) =====
# ملاحظة مهمة: force-stop مش «التطبيق مقفول» — أندرويد بيلغي الشغل المجدول بعده بالتصميم.
# الحالات الحقيقية: (١) المستخدم راح للهوم والتطبيق في الخلفية، (٢) النظام قتل العملية.
echo "===== BACKGROUND_UPLOAD_START ====="
gradle :app:installDebug :app:installDebugAndroidTest --no-daemon -Dorg.gradle.jvmargs="-Xmx3g" > install.log 2>&1
tail -3 install.log

run_bg_phase() {
  MODE="$1"
  echo "----- BG_PHASE $MODE -----"
  # التطبيق لازم يتفتح مرة واحدة بعد التثبيت: الحزمة اللي متثبتة ولسه ماتفتحتش
  # بتبقى في حالة stopped، وأندرويد بيمنع أي JobScheduler/WorkManager فيها.
  adb shell am start -n app.wanas/.MainActivity >/dev/null 2>&1
  sleep 8
  # bucket «active» = التطبيق اللي المستخدم بيستخدمه فعلًا. من غير كده أندرويد بيحط
  # تطبيق لسه متثبت ومش مستخدم في «rare» وبيأجّل شغله الخلفي ساعات — ده سلوك النظام،
  # مش عطل في التطبيق، ومش الحالة اللي بنختبرها.
  adb shell am set-standby-bucket app.wanas active
  adb shell am get-standby-bucket app.wanas
  adb shell input keyevent KEYCODE_HOME
  sleep 3
  adb logcat -c
  adb shell am instrument -w -e class app.wanas.BackgroundUploadTest#startUpload \
    -e QA_EMAIL "$QA_EMAIL" -e QA_PASSWORD "$QA_PASSWORD" \
    app.wanas.test/androidx.test.runner.AndroidJUnitRunner > "bg-start-$MODE.log" 2>&1
  tail -3 "bg-start-$MODE.log"
  BODY=$(grep -a 'BG_ENQUEUED' "bg-start-$MODE.log" | tail -1 | sed 's/.*body=//' | tr -d '\r')
  [ -z "$BODY" ] && BODY=$(adb logcat -d | grep -a 'BG_ENQUEUED' | tail -1 | sed 's/.*body=//' | tr -d '\r')
  echo "BG_BODY_$MODE=$BODY"
  sleep 6
  if [ "$MODE" = "home" ]; then
    adb shell input keyevent KEYCODE_HOME
    echo "BG_BACKGROUNDED"
  else
    adb shell am kill app.wanas
    echo "BG_KILLED"
  fi
  sleep 5
  if adb shell pidof app.wanas > /dev/null 2>&1; then echo "BG_PROCESS_ALIVE_$MODE"; else echo "BG_PROCESS_GONE_$MODE"; fi
  OK=0
  for i in $(seq 1 20); do
    sleep 30
    OUT=$(python3 scripts/check_post_once.py "$BODY" 2>&1)
    echo "BG_${MODE}_POLL_$i $(echo "$OUT" | grep -o 'POST_COUNT=[0-9]*' | head -1)"
    if echo "$OUT" | grep -q '^POST_COUNT=1'; then
      echo "BG_COMPLETED_IN_BACKGROUND_${MODE}=1 after $((i * 30))s"
      echo "$OUT"
      OK=1
      break
    fi
  done
  [ "$OK" = "1" ] || echo "BG_COMPLETED_IN_BACKGROUND_${MODE}=0"
  adb logcat -d | grep -aE "BG_|WanasUpload" | tail -40 > "bg-log-$MODE.txt"
  cat "bg-log-$MODE.txt"
}

run_bg_phase home
adb shell am start -n app.wanas/.MainActivity >/dev/null 2>&1
sleep 20
run_bg_phase kill

# اللقطة من المعرض (MediaStore) — gradle بيلغي تثبيت التطبيق بعد الاختبار فمجلده بيختفي
adb pull /sdcard/Pictures/wanas/feed-media.png shots/07media-feed.png 2>/dev/null
if [ -s shots/07media-feed.png ]; then echo "MEDIA_SHOT_PULLED bytes=$(wc -c < shots/07media-feed.png)"; else echo "MEDIA_SHOT_PULL_FAILED"; rm -f shots/07media-feed.png; fi
adb logcat -d -v time > logcat-instr.txt
adb shell settings get global http_proxy >> logcat-instr.txt
exit $RC
