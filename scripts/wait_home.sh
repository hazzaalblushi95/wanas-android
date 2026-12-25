#!/usr/bin/env bash
# بيستنى لحد ما واجهة ونس تبان فعلًا بدل ثانية ثابتة — المحاكي بيبطأ بعد ساعة،
# والخطوات اللي بعدها كانت بتضيع وهي بتضغط على شاشة فاضية أو شاشة النظام.
PKG=app.wanas
for i in $(seq 1 25); do
  adb shell uiautomator dump /sdcard/wh.xml >/dev/null 2>&1
  x=$(adb shell cat /sdcard/wh.xml 2>/dev/null)
  if echo "$x" | grep -qE 'الموجز|الرئيسية|الرئيسيّة'; then
    echo "HOME_READY attempt=$i"
    exit 0
  fi
  fg=$(adb shell dumpsys activity activities 2>/dev/null | grep -m1 -E "mResumedActivity|topResumedActivity" || true)
  if ! echo "$fg" | grep -q "$PKG"; then
    adb shell monkey -p $PKG -c android.intent.category.LAUNCHER 1 >/dev/null 2>&1
  fi
  sleep 3
done
echo "HOME_NOT_READY"
exit 0
