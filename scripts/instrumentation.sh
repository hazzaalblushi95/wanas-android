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
  "-Pandroid.testInstrumentationRunnerArguments.QA2_EMAIL=$QA2_EMAIL"
  "-Pandroid.testInstrumentationRunnerArguments.QA2_PASSWORD=$QA2_PASSWORD"
  "-Pandroid.testInstrumentationRunnerArguments.QA3_EMAIL=$QA3_EMAIL"
  "-Pandroid.testInstrumentationRunnerArguments.QA3_PASSWORD=$QA3_PASSWORD"
  "-Pandroid.testInstrumentationRunnerArguments.REQ_PHASE=$REQ_PHASE"
)

# جلسة QA جاهزة للاختبارات: التوكن المشترك بيتحقن في تخزين التطبيق قبل ما النشاط يفتح،
# فاختبار الدخان (بند ٧) يقيس مساحات اللمس بدل ما يستنى دخول جديد تحت حمل Supabase.
SESSION_ARGS=()
while IFS= read -r line; do
  [ -n "$line" ] && SESSION_ARGS+=("$line")
done < <(python3 scripts/ci_session_args.py 2>>/tmp/ci_session_args.log || true)
cat /tmp/ci_session_args.log 2>/dev/null || true
QA_ARGS+=("${SESSION_ARGS[@]}")
echo "SESSION_ARGS count=${#SESSION_ARGS[@]}"

# نطاق الران (scripts/item_scope.sh): كلاسات البند + دخان ثابت، أو السويت كله.
# shellcheck source=scripts/item_scope.sh
source scripts/item_scope.sh
RUN_CLASSES="$(run_classes)"
echo "ITEM_SCOPE scope=$(scope_label) item=$ITEM classes=$RUN_CLASSES"

# بافر لوجكات أكبر: السويت الكامل بيكتب كتير والماركرز كانت بتتدوّر بره البافر (٢٥٦KB)
adb logcat -G 16M > /dev/null 2>&1
adb logcat -c > /dev/null 2>&1

ATTEMPT=1
while : ; do
  gradle :app:connectedDebugAndroidTest --no-daemon -Dorg.gradle.jvmargs="-Xmx3g" \
    -Pandroid.testInstrumentationRunnerArguments.class="$RUN_CLASSES" \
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
for s in "item-$ITEM-compose.png" "item-$ITEM-compose-dark.png" item-132-compose.png item-132-compose-dark.png; do
  [ -e "shots/$s" ] && continue
  adb pull "/sdcard/Pictures/wanas/$s" "shots/$s" 2>/dev/null
  if [ -s "shots/$s" ]; then echo "ITEM_SHOT_PULLED name=$s bytes=$(wc -c < "shots/$s")"; else echo "ITEM_SHOT_PULL_DIAGNOSTIC name=$s"; rm -f "shots/$s"; fi
done
# لقطات فحص نزاهة الشاشات (SCREEN_BATCH): كل شاشة ليها لقطة باسمها، ولازم تكون موجودة ومش فاضية
SCREEN_SLUGS="${SCREEN_SLUGS:-public-stories starred memories earnings subscription verification remix thank-card creator moderation}"
screen_ok=0
screen_bad=0
for slug in $SCREEN_SLUGS; do
  f="shots/screen-$slug.png"
  adb pull "/sdcard/Pictures/wanas/screen-$slug.png" "$f" 2>/dev/null
  if [ -s "$f" ] && [ "$(wc -c < "$f")" -gt 5000 ]; then
    echo "SCREEN_SHOT ok=true name=screen-$slug.png bytes=$(wc -c < "$f")"
    screen_ok=$((screen_ok+1))
  else
    echo "SCREEN_SHOT ok=false name=screen-$slug.png"
    rm -f "$f"
    screen_bad=$((screen_bad+1))
  fi
done
# كلاس الشاشات مش بيشتغل في كل ران (الران المركّز بيشغّل كلاس واحد)، فمفيش لقطات تتسحب.
# في الحالة دي بنقول «اتخطّى» بسبب مكتوب — مش فشل ومش نجاح. لو الكلاس اشتغل وفشل → الران أحمر.
if grep -aq "SCREEN_BATCH" logcat-suite.txt; then
  echo "SCREEN_SHOTS ok=$([ "$screen_bad" -eq 0 ] && echo true || echo false) pulled=$screen_ok missing=$screen_bad" | tee -a logcat-suite.txt
  if [ "$screen_bad" -ne 0 ]; then RC=1; fi
else
  echo "SCREEN_SHOTS skipped=1 reason=no_screen_class_in_this_run pulled=$screen_ok" | tee -a logcat-suite.txt
fi
# لقطات قبل/بعد لأيقونات بند ٥٩٤: القديم Material جنب الجديد Ionicons في نفس الصورة
if grep -aq "ICON_SWAP" logcat-suite.txt; then
  icon_ok=0
  icon_bad=0
  for slug in tab-home tab-video tab-councils tab-chat tab-profile header-assistant header-bell header-search header-menu; do
    f="shots/iconswap-$slug.png"
    adb pull "/sdcard/Pictures/wanas/iconswap-$slug.png" "$f" 2>/dev/null
    # صورة أيقونة رقيقة (زي المنيو) بتتضغط لصغير جدًا، فالعتبة ٣٠٠ بايت مش ٢٠٠٠
    if [ -s "$f" ] && [ "$(wc -c < "$f")" -gt 300 ]; then
      echo "ICON_SHOT ok=true name=iconswap-$slug.png bytes=$(wc -c < "$f")"
      icon_ok=$((icon_ok+1))
    else
      echo "ICON_SHOT ok=false name=iconswap-$slug.png"
      rm -f "$f"
      icon_bad=$((icon_bad+1))
    fi
  done
  echo "ICON_SHOTS ok=$([ "$icon_bad" -eq 0 ] && echo true || echo false) pulled=$icon_ok missing=$icon_bad" | tee -a logcat-suite.txt
  if [ "$icon_bad" -ne 0 ]; then
    RC=1
  fi
fi
adb pull /sdcard/Pictures/wanas/feed-media.png shots/07media-feed.png 2>/dev/null
if [ -s shots/07media-feed.png ]; then echo "MEDIA_SHOT_PULLED bytes=$(wc -c < shots/07media-feed.png)"; else echo "MEDIA_SHOT_PULL_DIAGNOSTIC"; rm -f shots/07media-feed.png; fi
adb logcat -d -v time > logcat-instr.txt
adb shell settings get global http_proxy >> logcat-instr.txt

# جارد أخير (قرار main، ٣٠/١٢): أي ماركر `ok=false` في الران = الران أحمر.
# ماركر بيقول فشل والران بيقول تمام بصيغة تانية = ثقة مكسورة.
# بصمة الأدلة: كل ماركر ok=true اللي الران ده طلّعه، عشان الصف في الشيت يتكتب من الران مش من الذاكرة
echo "MARKERS_BEGIN"
grep -ahoE '[A-Z][A-Z0-9_]* ok=true[^"]{0,120}' logcat-suite.txt logcat-instr.txt 2>/dev/null | sed 's/[[:space:]]*$//' | sort -u | head -120
echo "MARKERS_END"
false_markers="$(grep -hoE '[A-Z][A-Z0-9_]* ok=false' logcat-suite.txt logcat-instr.txt 2>/dev/null | sort -u | tr '\n' ' ' || true)"
if [ -n "${false_markers// /}" ]; then
  echo "GREEN_GUARD ok=false markers=${false_markers}"
  RC=1
else
  echo "GREEN_GUARD ok=true markers=none"
fi
exit $RC
