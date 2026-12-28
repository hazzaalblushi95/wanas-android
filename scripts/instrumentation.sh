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

ATTEMPT=1
while : ; do
  gradle :app:connectedDebugAndroidTest --no-daemon -Dorg.gradle.jvmargs="-Xmx3g" \
    -Pandroid.testInstrumentationRunnerArguments.class=app.wanas.TypingTest,app.wanas.ComposerTest,app.wanas.UploadQueueTest,app.wanas.OfflineQueueUiTest,app.wanas.ThanksCardTest,app.wanas.MediaQueueTest,app.wanas.VideoQualityTest,app.wanas.VideoPrepTest,app.wanas.CreatorTest,app.wanas.MedalsTest,app.wanas.ModerationTest,app.wanas.LinksTest,app.wanas.AppUpdateTest,app.wanas.MaintenanceTest,app.wanas.CrashReportTest,app.wanas.FriendsTest,app.wanas.MutedWordsTest,app.wanas.MotionTest,app.wanas.TouchTargetTest,app.wanas.SoundGuardTest \
    "${QA_ARGS[@]}" > instrumentation-suite.log 2>&1
  RC=$?
  # فشل تنزيل مكتبة من المستودع = مشكلة شبكة مش كود. بنعيد المحاولة قبل ما نعلّم أحمر.
  if [ $RC -ne 0 ] && grep -qE "Could not resolve|Could not GET|Read timed out" instrumentation-suite.log && [ $ATTEMPT -lt 3 ]; then
    echo "INSTR_RETRY attempt=$ATTEMPT reason=dependency_download"
    ATTEMPT=$((ATTEMPT+1))
    sleep 20
    continue
  fi
  if [ $RC -eq 0 ] && [ $ATTEMPT -gt 1 ]; then
    echo "INSTR_NETWORK_FLAKE ok=true attempts=$ATTEMPT"
  fi
  break
done
cat instrumentation-suite.log
echo "===== INSTRUMENTATION_EXIT=$RC ====="
# لوج السويت لازم يتسحب دلوقتي: الـbuffer بيتلف بعد مراحل الرفع الطويلة
adb logcat -d -v time > logcat-suite.txt

# العلامات اللي الاختبارات بتطبعها بتظهر في اللوجكات مش في مخرجات gradle
# لقطة الموجز من الاختبار: بتتكتب في مجلد التطبيق الخارجي وبتتسحب هنا
mkdir -p shots
# ===== الرفع في الخلفية (بند ٢٨٢): محاولة واحدة بلا instrumentation =====
# الـinstrumentation مش بتحاكي مستخدم حقيقي (العملية بتتقفل مع نهايتها والحزمة بتفضل
# في حالة مش طبيعية). بنعملها هنا زي المستخدم: تثبيت، فتح، دخول، إرفاق فيديو ٤٠ ميجا
# من المنتقي، انشر، وبعدها HOME — وبنسأل الداتا ١٠ دقايق.
# مرحلة الرفع في الخلفية بتاخد ~٢٠ دقيقة. بند ٢٨٢ اتقفل، فبقت اختيارية:
# RUN_BG_PHASE=1 يشغّلها تاني لو احتجنا نعيد القياس.
if [ "${RUN_BG_PHASE:-0}" = "1" ]; then
echo "===== BACKGROUND_UPLOAD_START ====="
gradle :app:installDebug :app:installDebugAndroidTest --no-daemon -Dorg.gradle.jvmargs="-Xmx3g" > install.log 2>&1
tail -3 install.log
bash scripts/bg_ui_phase.sh
else
echo "BG_PHASE_SKIPPED (RUN_BG_PHASE!=1)"
fi

# اللقطة من المعرض (MediaStore) — gradle بيلغي تثبيت التطبيق بعد الاختبار فمجلده بيختفي
adb pull /sdcard/Pictures/wanas/feed-media.png shots/07media-feed.png 2>/dev/null
if [ -s shots/07media-feed.png ]; then echo "MEDIA_SHOT_PULLED bytes=$(wc -c < shots/07media-feed.png)"; else echo "MEDIA_SHOT_PULL_FAILED"; rm -f shots/07media-feed.png; fi
adb logcat -d -v time > logcat-instr.txt
adb shell settings get global http_proxy >> logcat-instr.txt
exit $RC
