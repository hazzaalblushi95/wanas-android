#!/usr/bin/env bash
# بيقفل دايلوج ANR من النظام (زي "Pixel Launcher isn't responding") لو ظاهر.
# ممنوع نبعت BACK: على شاشة الدخول BACK بيقفل التطبيق نفسه.
for label in "Wait" "انتظار"; do
  python3 scripts/find_and_tap.py "$label" 1 >/dev/null 2>&1 && sleep 1
done
exit 0
