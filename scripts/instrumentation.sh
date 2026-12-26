#!/usr/bin/env bash
# ران الـinstrumentation: مرحلتين، كل واحدة gradle لوحدها.
#
# السبب: اختبار «النت واقف» محتاج بيلد عنوان الـAPI بتاعه ميت (من جوه التطبيق)،
# وباقي الاختبارات محتاجة البيلد الحقيقي. المرحلة الأولى بتسجّل الدخول كمان،
# والتانية بتتثبّت فوقها فالجلسة بتفضل.
#
# مفيش `set -e`: بنكمل كل مرحلة وبنرجّع كود فشل في الآخر، عشان اللوجات
# والأرتيفاكتس تترفع في كل الحالات.
set +e

QA_ARGS=(
  "-Pandroid.testInstrumentationRunnerArguments.QA_EMAIL=$QA_EMAIL"
  "-Pandroid.testInstrumentationRunnerArguments.QA_PASSWORD=$QA_PASSWORD"
)

echo "===== ONLINE_SUITE_START ====="
gradle :app:connectedDebugAndroidTest --no-daemon -Dorg.gradle.jvmargs="-Xmx3g" \
  -Pandroid.testInstrumentationRunnerArguments.class=app.wanas.TypingTest,app.wanas.ComposerTest,app.wanas.UploadQueueTest,app.wanas.ThanksCardTest \
  "${QA_ARGS[@]}" > online-suite.log 2>&1
R1=$?
cat online-suite.log
echo "===== ONLINE_SUITE_EXIT=$R1 ====="

echo "===== OFFLINE_SUITE_START ====="
gradle :app:connectedDebugAndroidTest --no-daemon -Dorg.gradle.jvmargs="-Xmx3g" \
  -PapiBaseUrl=https://127.0.0.1:1/ \
  -Pandroid.testInstrumentationRunnerArguments.class=app.wanas.OfflineQueueUiTest \
  "${QA_ARGS[@]}" > offline-suite.log 2>&1
R2=$?
cat offline-suite.log
echo "===== OFFLINE_SUITE_EXIT=$R2 ====="

adb logcat -d -v time > logcat-instr.txt
adb shell settings get global http_proxy >> logcat-instr.txt
exit $((R1 + R2))
