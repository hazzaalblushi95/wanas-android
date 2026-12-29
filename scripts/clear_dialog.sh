#!/usr/bin/env bash
# بيقفل دايلوج ANR من النظام (زي "Pixel Launcher isn't responding") لو ظاهر.
# ممنوع نبعت BACK: على شاشة الدخول BACK بيقفل التطبيق نفسه.
#
# درس الران ٥٢٤٥٩٩٣٦٨٩٠: الدايلوج ده قعد فوق التطبيق والـuiautomator كان بيرجّع
# `package="android"` + `android:id/parentPanel` بكل النصوص فاضية، فكل فحوص الواجهة
# كانت بتفشل والتطبيق نفسه سليم. فبقينا بنضغط Wait، ولو الدايلوج لسه موجود
# بنقفل **التطبيق المعلّق نفسه** (اللانشر عادة) بدل ما نسيب الدايلوج يغطي كل حاجة.
PKG=app.wanas

dialog_state() {
  adb shell uiautomator dump /sdcard/dlg.xml >/dev/null 2>&1
  adb shell cat /sdcard/dlg.xml 2>/dev/null
}

for round in 1 2 3; do
  x=$(dialog_state)
  echo "$x" | grep -q "parentPanel" || break
  echo "$x" | grep -q "isn't responding" || break
  # اسم الحزمة المعلّقة من عنوان الدايلوج
  who=$(echo "$x" | grep -o 'text="[^"]*isn.t responding"' | head -1 | sed 's/text="//;s/"$//')
  echo "ANR_DIALOG round=$round who=$who"
  python3 scripts/find_and_tap.py "Wait" 1 >/dev/null 2>&1 && sleep 1
  python3 scripts/find_and_tap.py "انتظار" 1 >/dev/null 2>&1 && sleep 1
  sleep 1
  x2=$(dialog_state)
  if echo "$x2" | grep -q "isn't responding"; then
    # لسه ظاهر — نقفل التطبيق المعلّق (اللانشر) بدل ما نضيّع الران
    case "$who" in
      *Launcher*|*launcher*) adb shell am force-stop com.google.android.apps.nexuslauncher >/dev/null 2>&1 || true ;;
      *) : ;;
    esac
    echo "ANR_FORCE_STOP who=$who"
    sleep 2
  fi
done

# نضمن إن تطبيقنا هو اللي قدام بعد ما الدايلوج يتشال
fg=$(adb shell dumpsys activity activities 2>/dev/null | grep -m1 -E "mResumedActivity|topResumedActivity" || true)
if ! echo "$fg" | grep -q "$PKG"; then
  adb shell am start -n $PKG/app.wanas.MainActivity >/dev/null 2>&1 || true
  echo "APP_RELAUNCHED"
fi
exit 0
