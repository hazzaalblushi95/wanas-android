#!/usr/bin/env bash
# بند ٢٨٢ — محاولة واحدة بلا instrumentation: مستخدم حقيقي يفتح التطبيق، يرفق فيديو
# ٤٠ ميجا من المنتقي، يدوس انشر، وبعدها يروح للهوم. بنستعلم على الداتا ١٠ دقايق.
PKG=app.wanas
BG_OK=0
mkdir -p shots

echo "===== BG_UI_PHASE ====="
if command -v ffmpeg >/dev/null 2>&1; then
  ffmpeg -y -f lavfi -i testsrc=size=1280x720:rate=30 -t 45 -b:v 7M /tmp/big.mp4 -loglevel error
fi
if [ -f /tmp/big.mp4 ]; then
  adb push /tmp/big.mp4 /sdcard/Download/big.mp4 >/dev/null 2>&1
  adb shell am broadcast -a android.intent.action.MEDIA_SCANNER_SCAN_FILE -d file:///sdcard/Download/big.mp4 >/dev/null 2>&1
  echo "BG_UI_VIDEO_PUSHED bytes=$(wc -c < /tmp/big.mp4)"
fi

adb shell am force-stop $PKG
adb shell am start -n $PKG/.MainActivity >/dev/null 2>&1
bash scripts/wait_home.sh || true
sleep 12
bash scripts/clear_dialog.sh || true
python3 scripts/find_and_tap.py "البريد الإلكتروني" && adb shell input text "$QA_EMAIL"
python3 scripts/find_and_tap.py "كلمة المرور" && adb shell input text "$QA_PASSWORD"
adb shell input keyevent 4
sleep 2
python3 scripts/find_and_tap.py "دخول"
sleep 16
adb shell uiautomator dump /sdcard/chk.xml >/dev/null 2>&1
if adb shell cat /sdcard/chk.xml | grep -q "الموجز"; then echo "BG_UI_LOGIN_OK"; else echo "BG_UI_LOGIN_DIAGNOSTIC ok=false"; fi

python3 scripts/find_and_tap.py "اكتب بوست" && echo "BG_UI_COMPOSER_OPEN"
sleep 3
python3 scripts/find_and_tap.py "ميديا" && echo "BG_UI_PICKER_OPEN"
sleep 7
adb shell uiautomator dump /sdcard/pick.xml >/dev/null 2>&1
adb shell cat /sdcard/pick.xml > shots/picker.xml 2>/dev/null || true
python3 scripts/tap_first_media.py
sleep 6
adb exec-out screencap -p > shots/07bg-composer-media.png
adb shell uiautomator dump /sdcard/cmp.xml >/dev/null 2>&1
adb shell cat /sdcard/cmp.xml > shots/composer-media.xml 2>/dev/null || true
grep -q "ميديا مرفقة" shots/composer-media.xml && echo "BG_UI_MEDIA_ATTACHED" || echo "BG_UI_MEDIA_DIAGNOSTIC ok=false"

python3 scripts/find_and_tap.py "نشر البوست" && echo "BG_UI_PUBLISH_TAPPED"
sleep 2
adb shell input keyevent KEYCODE_HOME
echo "BG_UI_HOME"
sleep 5
if adb shell pidof $PKG > /dev/null 2>&1; then echo "BG_UI_PROCESS_ALIVE"; else echo "BG_UI_PROCESS_GONE"; fi

# وقت بداية المحاولة بالظبط — الاستعلام بيتصفّى بيه بدل «آخر ١٥ دقيقة»
PHASE_SINCE=$(date -u +%Y-%m-%dT%H:%M:%SZ)
echo "BG_UI_PHASE_SINCE=$PHASE_SINCE"
for i in $(seq 1 20); do
  sleep 30
  OUT=$(python3 scripts/check_bg_ui_post.py "$PHASE_SINCE" 2>&1)
  echo "BG_UI_POLL_$i $(echo "$OUT" | grep -o 'BG_UI_POST_COUNT=[0-9]*' | head -1)"
  if echo "$OUT" | grep -q 'BG_UI_POST_COUNT=1'; then
    echo "BG_COMPLETED_IN_BACKGROUND_ui=1 after $((i * 30))s"
    echo "$OUT"
    BG_OK=1
    break
  fi
done
[ "$BG_OK" = "1" ] || echo "BG_COMPLETED_IN_BACKGROUND_ui=0"
adb logcat -d | grep -aE "WanasUpload|WanasPick" | tail -40 > bg-log-ui.txt
cat bg-log-ui.txt
adb exec-out screencap -p > shots/07bg-after.png
