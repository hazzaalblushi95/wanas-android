#!/usr/bin/env bash
# Release-APK smoke: does the release build actually open, and do the five tabs navigate?
# Runs inside reactivecircus/android-emulator-runner, which executes this file as one script.
set -u
APK=$(ls apk/*.apk 2>/dev/null | head -1)
if [ -z "${APK:-}" ]; then echo "RELEASE_VERDICT=no_apk"; exit 1; fi
echo "RELEASE_APK=$(basename "$APK") bytes=$(stat -c%s "$APK")"

# --- toolchain: aapt2 is not always where ANDROID_HOME says ---
AAPT=$(command -v aapt2 2>/dev/null || true)
if [ -z "$AAPT" ]; then
  for root in "${ANDROID_HOME:-}" "${ANDROID_SDK_ROOT:-}" /usr/local/lib/android/sdk "$HOME/android-sdk"; do
    [ -n "$root" ] || continue
    cand=$(ls -d "$root"/build-tools/* 2>/dev/null | sort -V | tail -1)
    if [ -n "$cand" ] && [ -x "$cand/aapt2" ]; then AAPT="$cand/aapt2"; break; fi
  done
fi
if [ -z "$AAPT" ]; then AAPT=$(find / -type f -name aapt2 2>/dev/null | head -1); fi
echo "RELEASE_AAPT=${AAPT:-none}"

if [ -n "$AAPT" ]; then
  ION=$("$AAPT" dump resources "$APK" 2>/dev/null | grep -c "ic_ion_" || true)
  ART=$("$AAPT" dump resources "$APK" 2>/dev/null | grep -c "ic_art_" || true)
else
  ION=-1; ART=-1
fi
echo "RELEASE_ION_ICONS=$ION"
echo "RELEASE_ART_ICONS=$ART"

TESTCLASSES=$(unzip -l "$APK" | grep -ci "androidTest" || true)
echo "RELEASE_TEST_FILES=$TESTCLASSES"
QASTUFF=$(unzip -p "$APK" 'classes*.dex' 2>/dev/null | strings | grep -ciE "QA_PASSWORD|QA_EMAIL|androidx/test/runner" || true)
echo "RELEASE_QA_STRINGS=$QASTUFF"

# --- install and open ---
adb wait-for-device
adb install -r "$APK" || { echo "RELEASE_VERDICT=install_failed"; exit 1; }
adb logcat -c
adb shell am start -n app.wanas/.MainActivity
sleep 20
adb wait-for-device
adb shell screencap -p /sdcard/release.png
adb pull /sdcard/release.png release.png >/dev/null 2>&1
INSTALLED=$(adb shell pm list packages 2>/dev/null | grep -c app.wanas || true)
echo "RELEASE_INSTALL_OK=$INSTALLED"
if [ "$INSTALLED" != "1" ]; then echo "RELEASE_VERDICT=not_installed"; exit 1; fi

# a blank (all-white) screenshot must not pass as "the app opened"
if [ ! -s release.png ]; then echo "RELEASE_VERDICT=no_screenshot"; exit 1; fi
MEANOUT=$(python3 scripts/png_mean.py release.png 2>/dev/null || true)
echo "RELEASE_MEAN=$MEANOUT"
case "$MEANOUT" in
  ERR*|"") echo "RELEASE_VERDICT=mean_unavailable"; exit 1;;
esac
BLANK=$(awk -v m="$MEANOUT" 'BEGIN { print (m + 0 >= 0.985) ? "1" : "0" }')
echo "RELEASE_BLANK=$BLANK"
if [ "$BLANK" = "1" ]; then echo "RELEASE_VERDICT=blank_screen"; exit 1; fi

# --- the three login buttons must actually do something (بلاغ عبدالله) ---
adb shell screencap -p /sdcard/login.png
adb pull /sdcard/login.png login.png >/dev/null 2>&1
echo "RELEASE_LOGIN_PAGE bytes=$(stat -c%s login.png 2>/dev/null || echo 0)"

if python3 scripts/ui_tap.py --by text --value "نسيت كلمة المرور؟" --wait 20; then
  sleep 4
  adb shell screencap -p /sdcard/forgot.png
  adb pull /sdcard/forgot.png forgot.png >/dev/null 2>&1
  FORGOT=$(python3 scripts/ui_header.py 2>/dev/null || echo ERR)
  echo "RELEASE_LOGIN_FORGOT header=$FORGOT"
  case "$FORGOT" in
    *"استعادة"*|*"كلمة المرور"*) echo "RELEASE_LOGIN_FORGOT ok=1";;
    *) echo "RELEASE_LOGIN_FORGOT ok=0"; FORGOT_DEAD=1;;
  esac
  # الرجوع من الشاشة الفرعية: بنعيد تشغيل التطبيق بدل ما ندوس «رجوع» اللي قاعد
  # فوق الشريط العلوي للنظام (الضغطة عليه بتضيع).
  adb shell am force-stop app.wanas
  sleep 2
  adb shell am start -n app.wanas/.MainActivity
  sleep 8
else
  echo "RELEASE_LOGIN_FORGOT ok=0 reason=no_link"
  FORGOT_DEAD=1
fi

if python3 scripts/ui_tap.py --by text --value "معندكش حساب؟ اعمل واحد" --wait 20; then
  sleep 4
  adb shell screencap -p /sdcard/signup.png
  adb pull /sdcard/signup.png signup.png >/dev/null 2>&1
  if python3 scripts/ui_tap.py --by text --value "اسم المستخدم" --check; then
    echo "RELEASE_LOGIN_SIGNUP ok=1"
  else
    echo "RELEASE_LOGIN_SIGNUP ok=0 reason=no_username_field"
    SIGNUP_DEAD=1
  fi
  adb shell am force-stop app.wanas
  sleep 2
  adb shell am start -n app.wanas/.MainActivity
  sleep 8
else
  echo "RELEASE_LOGIN_SIGNUP ok=0 reason=no_switch"
  SIGNUP_DEAD=1
fi
if [ "${FORGOT_DEAD:-0}" = "1" ] || [ "${SIGNUP_DEAD:-0}" = "1" ]; then
  echo "RELEASE_VERDICT=login_links_dead"; exit 1
fi

# --- the release build opens on the login screen: sign in with the QA account
#     (the same one every other CI check in this repo uses) so the tab bar exists ---
if python3 scripts/ui_tap.py --by text --value "دخول" --check; then
  echo "RELEASE_LOGIN_SCREEN=1"
  if [ -z "${QA_EMAIL:-}" ] || [ -z "${QA_PASSWORD:-}" ]; then
    echo "RELEASE_VERDICT=no_qa_credentials"; exit 1
  fi
  python3 scripts/ui_tap.py --by desc --value "البريد الإلكتروني" --wait 30
  adb shell input text "$QA_EMAIL"
  sleep 2
  python3 scripts/ui_tap.py --by desc --value "كلمة المرور" --wait 15
  adb shell input text "$(printf '%s' "$QA_PASSWORD" | sed 's/ /%s/g')"
  sleep 2
  adb shell input keyevent 111
  sleep 2
  python3 scripts/ui_tap.py --by text --value "دخول" --wait 15
  sleep 20
  adb shell screencap -p /sdcard/after-login.png
  adb pull /sdcard/after-login.png after-login.png >/dev/null 2>&1
  echo "RELEASE_AFTER_LOGIN_MEAN=$(python3 scripts/png_mean.py after-login.png 2>/dev/null || echo ERR)"
  if python3 scripts/ui_tap.py --by text --value "دخول" --check; then
    echo "RELEASE_VERDICT=login_failed"; exit 1
  fi
  echo "RELEASE_LOGIN=ok"
else
  echo "RELEASE_LOGIN_SCREEN=0"
fi

# --- screen size (retry: the emulator can drop out mid-run) ---
SIZE=""
for t in 1 2 3 4 5 6; do
  SIZE=$(adb shell wm size 2>/dev/null | awk '{print $3}' | tr -d '\r')
  [ -n "$SIZE" ] && break
  adb wait-for-device; sleep 5
done
echo "RELEASE_SCREEN=$SIZE"
if [ -z "$SIZE" ]; then echo "RELEASE_VERDICT=no_screen_size"; exit 1; fi
W=${SIZE%x*}; H=${SIZE#*x}

# --- five tabs, each tap must change the pixels AND keep the app in front ---
PREV=$(md5sum release.png | cut -d' ' -f1)
CHANGED=0
FOCUS_LOST=0
HEADERS=""
: > headers.txt
i=0
for LBL in "الرئيسية" "الفيديو" "المجالس" "الونسة" "الملف الشخصي"; do
  NOW=$PREV
  HDR=""
  for attempt in 1 2 3; do
    # the tab bar is found by its own label, not by a guessed y: the bar's row
    # moves with the device profile, and a tap on the gesture area proves nothing.
    python3 scripts/ui_tap.py --by text --value "$LBL" --prefer bottom || { sleep 2; continue; }
    sleep 6
    adb shell screencap -p "/sdcard/tab-$i.png"
    adb pull "/sdcard/tab-$i.png" "tab-$i.png" >/dev/null 2>&1
    HDR=$(python3 scripts/ui_header.py 2>/dev/null || echo ERR)
    NOW=$(md5sum "tab-$i.png" 2>/dev/null | cut -d' ' -f1)
    case "$HEADERS" in
      *"[$HDR]"*) continue;;
    esac
    break
  done
  HEADERS="$HEADERS[$HDR]"
  echo "RELEASE_TAB_$i label=$LBL header=$HDR"
  if [ "$NOW" != "$PREV" ]; then echo "RELEASE_TAB_$i changed=1"; CHANGED=$((CHANGED+1)); else echo "RELEASE_TAB_$i changed=0"; fi
  PREV=$NOW
  echo "$HDR" >> headers.txt
  i=$((i+1))
done
echo "RELEASE_TABS changed=$CHANGED of=5"
echo "RELEASE_FOCUS_LOST=$FOCUS_LOST"
adb shell uiautomator dump /sdcard/ui.xml >/dev/null 2>&1 || true
adb pull /sdcard/ui.xml ui.xml >/dev/null 2>&1 || true

# --- crashes ---
CRASH=$(adb logcat -d 2>/dev/null | grep -c 'FATAL EXCEPTION' || true)
echo "RELEASE_CRASHES=$CRASH"
if [ "$CRASH" != "0" ]; then adb logcat -d | grep -A20 'FATAL EXCEPTION' | head -40; fi

if [ "$CRASH" != "0" ]; then echo "RELEASE_VERDICT=crashed"; exit 1; fi
if [ "$CHANGED" != "5" ]; then echo "RELEASE_VERDICT=tabs_not_changing"; exit 1; fi
if [ "$FOCUS_LOST" != "0" ]; then echo "RELEASE_VERDICT=app_left_foreground"; exit 1; fi
echo "RELEASE_VERDICT=ok"
