#!/usr/bin/env python3
"""بيلاقي عنصر بالاسم في شجرة الـUI، ولو مش ظاهر بيسحب لتحت ويجرّب تاني.

الاستخدام: find_and_tap_scroll.py "نص العنصر" [عدد السحبات]
"""
import subprocess, sys, time

needle = sys.argv[1]
tries = int(sys.argv[2]) if len(sys.argv) > 2 else 3

up = "up" in sys.argv[1:]

for i in range(tries + 1):
    if subprocess.run(["python3", "scripts/find_and_tap.py", needle, "1"]).returncode == 0:
        sys.exit(0)
    if i < tries:
        if up:
            subprocess.run(["adb", "shell", "input", "swipe", "540", "1100", "540", "1900", "300"])
        else:
            subprocess.run(["adb", "shell", "input", "swipe", "540", "1900", "540", "1100", "300"])
        time.sleep(2)
print("not found even after scrolling:", needle)
sys.exit(1)
