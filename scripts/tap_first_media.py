#!/usr/bin/env python3
"""بيدوس على أول عنصر ميديا في منتقي الصور — بدون instrumentation."""
import re, subprocess, sys

xml = subprocess.run(["bash", "-lc", "adb shell cat /sdcard/pick.xml"], capture_output=True, text=True).stdout
if not xml.strip():
    print("PICKER_DUMP_EMPTY")
    sys.exit(1)

best = None
for m in re.finditer(r"<node[^>]*>", xml):
    tag = m.group(0)
    b = re.search(r'bounds="\[(\d+),(\d+)\]\[(\d+),(\d+)\]"', tag)
    if not b:
        continue
    x1, y1, x2, y2 = map(int, b.groups())
    if x2 - x1 < 120 or y2 - y1 < 120:
        continue
    clickable = 'clickable="true"' in tag
    cls = re.search(r'class="([^"]+)"', tag)
    cls = cls.group(1) if cls else ""
    if not clickable and "ImageView" not in cls:
        continue
    if best is None or y1 < best[1]:
        best = (x1, y1, x2, y2)

if not best:
    print("PICKER_NO_ITEM")
    sys.exit(1)
cx, cy = (best[0] + best[2]) // 2, (best[1] + best[3]) // 2
print("PICKER_TAP", cx, cy)
subprocess.run(["adb", "shell", "input", "tap", str(cx), str(cy)])
