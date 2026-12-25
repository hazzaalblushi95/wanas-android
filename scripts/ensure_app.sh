#!/usr/bin/env bash
# بيتأكد إن تطبيق ونس في المقدمة. لو خطوة سابقة سابته (تنزيل/مشاركة/شاشة نظام)
# أو الشاشة رجعت للـlauncher، بيرجّعه قبل أي ضغطة — عشان الخطوات اللي بعده متضيعش.
PKG=app.wanas
fg() { adb shell dumpsys activity activities 2>/dev/null | grep -m1 -E "mResumedActivity|topResumedActivity" || true; }
cur=$(fg)
if echo "$cur" | grep -q "$PKG"; then
  echo "APP_FOREGROUND_OK"
  exit 0
fi
echo "APP_NOT_FOREGROUND: $cur"
adb shell am force-stop $PKG
adb shell monkey -p $PKG -c android.intent.category.LAUNCHER 1 >/dev/null 2>&1
sleep 12
bash scripts/clear_dialog.sh >/dev/null 2>&1 || true
cur2=$(fg)
if echo "$cur2" | grep -q "$PKG"; then
  echo "APP_RELAUNCHED_OK"
  exit 0
fi
echo "APP_RELAUNCH_FAILED: $cur2"
exit 1
