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
    T0=$(date +%s%3N)
    adb shell input tap "$X" $(( H - 70 ))
    if [ "$i" = "4" ]; then
      # إطار مبكر: هل الشاشة فيها نصوص أصلًا بعد ٧٠٠ مللي، ولا فاضية/سودة؟
      sleep 1
      adb shell uiautomator dump /sdcard/tab4-early.xml >/dev/null 2>&1 || true
      adb shell cat /sdcard/tab4-early.xml > tab4-early.xml 2>/dev/null || true
      EARLY_TEXTS=$(grep -o 'text="[^"]*"' tab4-early.xml 2>/dev/null | grep -v 'text=""' | wc -l | tr -d ' ')
      say "TAB_4_FRAME at_ms=$(( $(date +%s%3N) - T0 )) text_nodes=$EARLY_TEXTS"
    fi
    # التاب مش لحظي (تحميل من السيرفر) — بنستنى التغيير لحد ١٥ ثانية بدل قياس لحظة واحدة
    NOW=""
    # التاب الأخير (الركن) بيحمّل بروفايل من السيرفر وبيكون أبطأ — بنعيد الضغط ونستنى أطول
    LIMIT=8
    if [ "$i" = "4" ]; then LIMIT=12; fi
    for attempt in $(seq 1 $LIMIT); do
      if [ "$attempt" = "6" ]; then adb shell input tap "$X" $(( H - 70 )); fi
      sleep 3
      adb shell screencap -p "/sdcard/tab-$i.png" || adb wait-for-device
      adb pull "/sdcard/tab-$i.png" "tab-$i.png" >/dev/null 2>&1
      NOW=$(md5sum "tab-$i.png" 2>/dev/null | cut -d' ' -f1)
      if [ -n "$NOW" ] && [ "$NOW" != "$PREV" ]; then
        say "RELEASE_TAB_$i changed=1 attempt=$attempt"
        if [ "$i" = "4" ]; then
          say "TAB_4_TTF ms=$(( $(date +%s%3N) - T0 )) attempts=$attempt"
        fi
        break
      fi
    done
    if [ -n "$NOW" ] && [ "$NOW" != "$PREV" ]; then
      CHANGED=$((CHANGED + 1))
    else
      say "RELEASE_TAB_$i changed=0 attempts=$LIMIT"
    fi
    PREV=$NOW
  done
  say "RELEASE_TABS changed=$CHANGED of=4"
  if [ "$CHANGED" -lt 4 ]; then fail tabs "changed_$CHANGED"; fi
fi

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
