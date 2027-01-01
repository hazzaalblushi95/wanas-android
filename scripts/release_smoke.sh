#!/usr/bin/env bash
# فحص الـrelease APK على إيميوليتر حقيقي — بند ٢٢٤/التسليم.
#
# ليه ملف مش سكربت جوّه الـYAML: النسخة اللي كانت جوه focus.yml كانت بتفشل وقت
# التشغيل بـ"Syntax error: end of file unexpected (expecting done)" من غير ما
# تطبع ولا ماركر واحد بعد التثبيت. الملف ده بيتشغّل بـbash، وكل خطوة بتطبع ماركر،
# وأي فشل بيطبع اللوج قبل ما يخرج.
set -uo pipefail

FAIL=0
say() { echo "$*"; }
fail() { echo "RELEASE_FAILED step=$1 reason=$2"; FAIL=1; }

diag() {
  echo "----- DIAG $1 -----"
  adb devices || true
  adb shell getprop sys.boot_completed || true
  adb shell dumpsys window 2>/dev/null | grep -E 'mCurrentFocus|mFocusedApp' || true
}

# ١) الأصول جوّه الـAPK
SDK="${ANDROID_HOME:-${ANDROID_SDK_ROOT:-}}"
AAPT="$(ls -d "$SDK"/build-tools/* 2>/dev/null | sort -V | tail -1)/aapt2"
say "RELEASE_AAPT=$AAPT"
APK=$(ls apk/*.apk 2>/dev/null | head -1)
say "RELEASE_APK=$APK"
if [ -z "$APK" ]; then fail assets no_apk; exit 1; fi
ION=$("$AAPT" dump resources "$APK" 2>/dev/null | grep -c "ic_ion_")
ART=$("$AAPT" dump resources "$APK" 2>/dev/null | grep -c "ic_art_")
TESTCLASSES=$(unzip -l "$APK" 2>/dev/null | grep -ci "androidTest")
QASTUFF=$(unzip -p "$APK" 'classes*.dex' 2>/dev/null | strings | grep -ciE "QA_PASSWORD|QA_EMAIL|androidx/test/runner")
say "RELEASE_ION_ICONS=$ION"
say "RELEASE_ART_ICONS=$ART"
say "RELEASE_TEST_FILES=$TESTCLASSES"
say "RELEASE_QA_STRINGS=$QASTUFF"

# ٢) تثبيت وفتح
adb wait-for-device
if ! adb install -r "$APK"; then fail install adb_install; diag install; exit 1; fi
say "RELEASE_INSTALL_OK=$(adb shell pm list packages | grep -c app.wanas)"
adb logcat -c
adb shell am start -n app.wanas/.MainActivity
sleep 15
diag after_launch
if ! adb shell screencap -p /sdcard/release.png; then fail screenshot screencap; fi
adb pull /sdcard/release.png release.png >/dev/null 2>&1 || fail screenshot pull
say "RELEASE_HOME_BYTES=$(wc -c < release.png 2>/dev/null || echo 0)"

# ٣) التابات: كل تاب لازم يغيّر الصورة
SIZE=""
for _ in 1 2 3 4 5 6; do
  SIZE=$(adb shell wm size 2>/dev/null | awk '{print $3}' | tr -d '\r')
  if [ -n "$SIZE" ]; then break; fi
  adb wait-for-device
  sleep 5
done
say "RELEASE_SCREEN=$SIZE"
if [ -z "$SIZE" ]; then
  fail tabs no_screen_size
else
  W=${SIZE%x*}
  H=${SIZE#*x}
  PREV=$(md5sum release.png | cut -d' ' -f1)
  CHANGED=0
  # التاب ٠ هو الشاشة اللي التطبيق فاتح عليها أصلًا، فمستحيل «يتغيّر» لما تدوس عليه.
  # بنقيس التابات التانية (١-٤) وكلهم لازم يتغيّروا.
  for i in 1 2 3 4; do
    X=$(( W * (2 * i + 1) / 10 ))
    adb wait-for-device
    # قياس زمن أول محتوى للتاب (طلب main): من لحظة الضغط لحد أول تغيير على الشاشة
    ATTEMPT=0
    while : ; do
    ATTEMPT=$((ATTEMPT + 1))
    T0=$(date +%s%3N)
    adb shell input tap "$X" $(( H - 70 ))
    # زمن أول محتوى: من لحظة الضغط لحد أول إطار مختلف فعليًا.
    # خطوة القياس = سكرين كاب واحد (`exec-out` = رحلة واحدة، ~٣٠٠ مللي) مش شبكة ٣ ثواني،
    # ومفيش إعادة ضغط في النص — إعادة الضغط كانت بتخلّي «التغيير» ممكن يجي من الضغط نفسه.
    DEADLINE_MS=12000
    if [ "$i" = "4" ]; then DEADLINE_MS=20000; fi
    NOW=""
    ELAPSED=0
    while [ "$ELAPSED" -lt "$DEADLINE_MS" ]; do
      adb exec-out screencap -p > "tab-$i.png" 2>/dev/null || adb wait-for-device
      NOW=$(md5sum "tab-$i.png" 2>/dev/null | cut -d' ' -f1)
      ELAPSED=$(( $(date +%s%3N) - T0 ))
      if [ -n "$NOW" ] && [ "$NOW" != "$PREV" ]; then break; fi
    done
    # الضغطة بتضيع أحيانًا على إيموليتور مشغول (٤٠ سكرين‑كاب ورا بعض) — بنتأكد من الـUI ونعيد مرة واحدة
    if [ -z "$NOW" ] || [ "$NOW" = "$PREV" ]; then
      adb shell uiautomator dump /sdcard/tabcheck.xml >/dev/null 2>&1 || true
      adb shell cat /sdcard/tabcheck.xml > tabcheck.xml 2>/dev/null || true
      CHECK=$(grep -o 'text="[^"]*"' tabcheck.xml 2>/dev/null | grep -v 'text=""' | wc -l | tr -d ' ')
      say "RELEASE_TAB_$i no_change attempt=$ATTEMPT ui_texts=$CHECK"
      if [ "$ATTEMPT" -lt 2 ]; then
        say "RELEASE_TAB_$i retry reason=tap_dropped"
        continue
      fi
    fi
    done
    if [ -n "$NOW" ] && [ "$NOW" != "$PREV" ]; then
      say "RELEASE_TAB_$i changed=1 after_ms=$ELAPSED attempt=$ATTEMPT"
      say "TAB_${i}_TTF ms=$ELAPSED"
      if [ "$i" = "4" ]; then
        # إيه اللي ظهر فعلًا على الشاشة في اللحظة دي (مش بدل الـTTF — بعده بلحظة).
        # لو أول تغيير كان مجرد تحديد التاب من غير محتوى، بنكمّل لحد أول إطار فيه نص
        # وبنقول الرقمين: TTF (أول تغيير) وCONTENT (أول نص).
        TEXTS=0
        for _d in 1 2 3; do
          adb shell uiautomator dump /sdcard/tab4.xml >/dev/null 2>&1 || true
          adb shell cat /sdcard/tab4.xml > tab4.xml 2>/dev/null || true
          TEXTS=$(grep -o 'text="[^"]*"' tab4.xml 2>/dev/null | grep -v 'text=""' | wc -l | tr -d ' ')
          if [ "$TEXTS" != "0" ]; then break; fi
          adb exec-out screencap -p > "tab-4.png" 2>/dev/null || true
        done
        say "TAB_4_FRAME at_ms=$(( $(date +%s%3N) - T0 )) text_nodes=$TEXTS"
        say "TAB_4_CONTENT ms=$(( $(date +%s%3N) - T0 )) text_nodes=$TEXTS"
        if [ "$TEXTS" = "0" ]; then
          say "TAB_4_CONTENT_FAILED reason=no_text_on_screen ms=$(( $(date +%s%3N) - T0 ))"
        fi
      fi
      CHANGED=$((CHANGED + 1))
    else
      say "RELEASE_TAB_$i changed=0 after_ms=$ELAPSED"
      if [ "$i" = "4" ]; then
        say "TAB_4_TTF_FAILED ms=$ELAPSED reason=no_frame_change"
      fi
    fi
    PREV=$NOW
  done
  say "RELEASE_TABS changed=$CHANGED of=4"
  if [ "$CHANGED" -lt 4 ]; then fail tabs "changed_$CHANGED"; fi
fi

# ٣ب) مراحل الفتح من جوه التطبيق (WanasPerf): كل ثانية جايه من فين
say "PERF_STAGES_BEGIN"
# ١) ملف المراحل اللي التطبيق بيكتبه (release مش بيسجّل في logcat هنا)
adb pull /sdcard/Android/data/app.wanas/files/perf.log perf.log >/dev/null 2>&1 || true
if [ -s perf.log ]; then
  while IFS= read -r l; do say "PERF $l"; done < perf.log
  say "PERF_FILE_LINES=$(wc -l < perf.log | tr -d ' ')"
else
  say "PERF_FILE_LINES=0"
fi
# ٢) ولو فيه لوجكات، بنطبع عدد سطور WanasPerf عشان نعرف الفرق
adb logcat -d -b all 2>/dev/null > logcat-release.txt || true
say "PERF_LOGCAT_WANASPERF=$(grep -ac 'WanasPerf' logcat-release.txt 2>/dev/null || echo 0)"
grep -a "WanasPerf" logcat-release.txt 2>/dev/null | tail -20 | sed -E 's/^.*WanasPerf *:? *//' | while IFS= read -r l; do say "PERF_LOG $l"; done
say "PERF_STAGES_END"

# ٤) كراش
CRASH=$(adb logcat -d | grep -c 'FATAL EXCEPTION')
say "RELEASE_CRASHES=$CRASH"
if [ "$CRASH" != "0" ]; then
  adb logcat -d | grep -A20 'FATAL EXCEPTION' | head -60
  fail crash "crashes_$CRASH"
fi

if [ "$FAIL" = "0" ]; then
  say "RELEASE_VERDICT=ok"
else
  say "RELEASE_VERDICT=failed"
fi
exit "$FAIL"
