#!/usr/bin/env python3
"""بيلاقي عنصر ويضغطه مع سحب لتحت ولفوق — للقوايم الطويلة أو اللي موضع السكرول فيها مش معروف.

الاستخدام: find_and_tap_deep.py "نص العنصر" [عدد السحبات في كل اتجاه]
"""
import subprocess, sys, time

needle = sys.argv[1]
tries = int(sys.argv[2]) if len(sys.argv) > 2 else 6


def tap_once() -> bool:
    return subprocess.run(["python3", "scripts/find_and_tap.py", needle, "1"]).returncode == 0


def swipe(up: bool) -> None:
    if up:
        subprocess.run(["adb", "shell", "input", "swipe", "540", "1100", "540", "1900", "300"])
    else:
        subprocess.run(["adb", "shell", "input", "swipe", "540", "1900", "540", "1100", "300"])
    time.sleep(2)


# لفوق الأول (الشاشات بتبدأ من فوق غالبًا)، وبعدها لتحت
for i in range(tries + 1):
    if tap_once():
        sys.exit(0)
    if i < tries:
        swipe(True)
for i in range(tries + 1):
    if tap_once():
        sys.exit(0)
    if i < tries:
        swipe(False)
print("not found even after scrolling both ways:", needle)
sys.exit(1)
