#!/usr/bin/env python3
"""بيلاقي عنصر بالاسم/الوصف في شجرة الـUI ويضغطه — للاختبار على المحاكي."""
import subprocess, re, sys, time
import xml.etree.ElementTree as ET

needle = sys.argv[1]
tries = int(sys.argv[2]) if len(sys.argv) > 2 else 3
for attempt in range(tries):
    subprocess.run(["adb", "shell", "uiautomator", "dump", "/sdcard/u.xml"], capture_output=True)
    xml = subprocess.run(["adb", "shell", "cat", "/sdcard/u.xml"], capture_output=True).stdout.decode("utf8", "ignore")
    try:
        root = ET.fromstring(xml[xml.index("<?xml"):])
    except Exception:
        time.sleep(2)
        continue
    for node in root.iter("node"):
        label = (node.get("text") or "") + " " + (node.get("content-desc") or "")
        if needle in label:
            nums = list(map(int, re.findall(r"\d+", node.get("bounds") or "")))
            if len(nums) < 4:
                continue
            cx, cy = (nums[0] + nums[2]) // 2, (nums[1] + nums[3]) // 2
            subprocess.run(["adb", "shell", "input", "tap", str(cx), str(cy)])
            print("tapped:", needle, cx, cy)
            sys.exit(0)
    time.sleep(2)
print("not found:", needle)
sys.exit(1)
