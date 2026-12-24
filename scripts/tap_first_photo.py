#!/usr/bin/env python3
"""بيضغط أول صورة في منتقي الصور بتاع أندرويد (Photo Picker) بحدودها الحقيقية.

الطريقة القديمة كانت ضغطة بإحداثيات تخمينية، فمكنتش بتثبت إن الصورة اتاختارت.
هنا بنقرا شجرة الـUI والمنتقي مفتوح، وبنختار أول خانة (خلية) قابلة للضغط
بمساحة معقولة تحت الشريط العلوي وفوق الشريط السفلي، وبنسجّل حدودها في اللوج.
"""
import re, subprocess, sys, time
import xml.etree.ElementTree as ET


def dump():
    subprocess.run(["adb", "shell", "uiautomator", "dump", "/sdcard/pick.xml"], capture_output=True)
    xml = subprocess.run(["adb", "shell", "cat", "/sdcard/pick.xml"], capture_output=True).stdout.decode("utf8", "ignore")
    return xml[xml.index("<?xml"):] if "<?xml" in xml else xml


def screen():
    out = subprocess.run(["adb", "shell", "wm", "size"], capture_output=True).stdout.decode("utf8", "ignore")
    nums = list(map(int, re.findall(r"(\d+)x(\d+)", out)[0]))
    return nums[0], nums[1]


needle = sys.argv[1] if len(sys.argv) > 1 else None
SW, SH = screen()
for attempt in range(3):
    xml = dump()
    try:
        root = ET.fromstring(xml)
    except Exception:
        time.sleep(2)
        continue
    cells = []
    for node in root.iter("node"):
        if node.get("clickable") != "true":
            continue
        nums = list(map(int, re.findall(r"\d+", node.get("bounds") or "")))
        if len(nums) < 4:
            continue
        x1, y1, x2, y2 = nums
        w, h = x2 - x1, y2 - y1
        if w < SW // 6 or h < SW // 6:      # مش خلية صورة
            continue
        if y1 < SH // 8 or y2 > SH - SH // 10:  # الشريط العلوي/السفلي
            continue
        cells.append((y1, x1, x2, y2, node.get("class") or "", node.get("content-desc") or node.get("resource-id") or ""))
    if cells:
        # لو في اسم مطلوب، ندوّر عليه الأول (منتقي الصور بيرتّب الأحدث الأول)
        if needle:
            named = [c for c in cells if needle in c[5]]
            if named:
                cells = named
        cells.sort()
        y1, x1, x2, y2, cls, desc = cells[0]
        cx, cy = (x1 + x2) // 2, (y1 + y2) // 2
        print(f"PICK_CELL {cls} {desc[:40]} bounds=({x1},{y1})-({x2},{y2}) tap=({cx},{cy}) cells={len(cells)}")
        subprocess.run(["adb", "shell", "input", "tap", str(cx), str(cy)])
        sys.exit(0)
    time.sleep(2)

print("PICK_CELL_NONE: مفيش خلية صورة قابلة للضغط في المنتقي")
sys.exit(1)
