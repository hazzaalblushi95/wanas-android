#!/usr/bin/env python3
"""بيلاقي عنصر بالاسم/الوصف في شجرة الـUI ويضغطه — للاختبار على المحاكي."""
import subprocess, re, sys, time
import xml.etree.ElementTree as ET

needle = sys.argv[1]
long_press = "--long" in sys.argv
tries = int(sys.argv[2]) if len(sys.argv) > 2 and sys.argv[2] != "--long" else 3
def dismiss_anr(xml: str) -> bool:
    """دايلوج «التطبيق مش مستجيب» بيقفل الشاشة كلها — بنقفله قبل أي ضغطة."""
    if "isn't responding" not in xml and "مش مستجيب" not in xml:
        return False
    for label in ("Wait", "انتظار"):
        for node in ET.fromstring(xml[xml.index("<?xml"):]).iter("node"):
            if (node.get("text") or "") == label:
                nums = list(map(int, re.findall(r"\d+", node.get("bounds") or "")))
                if len(nums) >= 4:
                    cx, cy = (nums[0] + nums[2]) // 2, (nums[1] + nums[3]) // 2
                    subprocess.run(["adb", "shell", "input", "tap", str(cx), str(cy)])
                    print("dismissed ANR dialog:", label)
                    time.sleep(2)
                    return True
    return False


for attempt in range(tries):
    subprocess.run(["adb", "shell", "uiautomator", "dump", "/sdcard/u.xml"], capture_output=True)
    xml = subprocess.run(["adb", "shell", "cat", "/sdcard/u.xml"], capture_output=True).stdout.decode("utf8", "ignore")
    try:
        if dismiss_anr(xml):
            continue
        root = ET.fromstring(xml[xml.index("<?xml"):])
    except Exception:
        time.sleep(2)
        continue
    candidates = []
    for node in root.iter("node"):
        label = (node.get("text") or "") + " " + (node.get("content-desc") or "")
        if needle in label:
            nums = list(map(int, re.findall(r"\d+", node.get("bounds") or "")))
            if len(nums) < 4:
                continue
            # عقدة من غير مساحة (0,0)-(0,0) مش بتتضغط فعلًا — الضغطة بتروح للركن
            if nums[2] <= nums[0] or nums[3] <= nums[1]:
                continue
            candidates.append(nums)
    # الأفضل اللي ظاهر بالكامل على الشاشة — العقدة اللي برّه الشاشة الضغطة عليها بتروح غلط
    onscreen = [n for n in candidates if n[0] >= 0 and n[1] >= 0 and n[2] <= 1080 and n[3] <= 2400]
    # وعقدة نصها جوّه شريط التنقّل السفلي مش بتتضغط — الضغطة بتروح للتبويب
    safe = [n for n in onscreen if 120 <= (n[1] + n[3]) // 2 <= 2100]
    for nums in (safe or onscreen or candidates):
        cx, cy = (nums[0] + nums[2]) // 2, (nums[1] + nums[3]) // 2
        if long_press:
            subprocess.run(["adb", "shell", "input", "swipe", str(cx), str(cy), str(cx), str(cy), "900"])
        else:
            subprocess.run(["adb", "shell", "input", "tap", str(cx), str(cy)])
        print(("long-pressed: " if long_press else "tapped: "), needle, cx, cy)
        sys.exit(0)
    time.sleep(2)
print("not found:", needle)
sys.exit(1)
