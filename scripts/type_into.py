"""يكتب نص جوّه خانة بالـcontent-desc — بيفضّي الخانة الأول وبيتأكد إن النص دخل فعلًا.

الاستخدام: python3 scripts/type_into.py "اسم الشلّة" "Shalla-12345"
"""
import re
import subprocess
import sys
import time
import xml.etree.ElementTree as ET


def dump() -> str:
    subprocess.run(["adb", "shell", "uiautomator", "dump", "/sdcard/ui_type.xml"],
                   capture_output=True)
    return subprocess.run(["adb", "shell", "cat", "/sdcard/ui_type.xml"],
                          capture_output=True, text=True).stdout


def find(desc: str):
    xml = dump()
    try:
        root = ET.fromstring(xml)
    except Exception:
        return None
    for node in root.iter():
        if desc in node.attrib.get("content-desc", ""):
            b = re.findall(r"\d+", node.attrib.get("bounds", ""))
            if len(b) == 4:
                x = (int(b[0]) + int(b[2])) // 2
                y = (int(b[1]) + int(b[3])) // 2
                return x, y, node.attrib.get("text", "")
    return None


def clear_field() -> None:
    """بيمسح اللي في الخانة: يروح لآخر النص ويدوس backspace مرات كفاية.

    من غير ده الكتابة بتتجمّع فوق القديم والاسم بيطلع ملزوق في بعضه.
    """
    subprocess.run(["adb", "shell", "input", "keyevent", "KEYCODE_MOVE_END"],
                   capture_output=True)
    subprocess.run(["adb", "shell",
                    "for i in $(seq 1 80); do input keyevent 67; done"],
                   capture_output=True)
    time.sleep(0.6)


def main() -> int:
    desc, text = sys.argv[1], sys.argv[2]
    for attempt in range(1, 5):
        hit = find(desc)
        if not hit:
            print(f"not found: {desc} (attempt {attempt})")
            time.sleep(1.5)
            continue
        x, y, current = hit
        subprocess.run(["adb", "shell", "input", "tap", str(x), str(y)], capture_output=True)
        time.sleep(1.2)
        # بنفضّي الخانة الأول (الكتابة بتتجمّع فوق القديم لو ما فضّيناهاش)،
        # وبنحكم على النجاح من ظهور النص نفسه — مش من فراغ الخانة،
        # لأن الـplaceholder بيظهر في شجرة الـUI وكأنه نص.
        clear_field()
        subprocess.run(["adb", "shell", "input", "text", text.replace(" ", "%s")],
                       capture_output=True)
        time.sleep(1.5)
        after = find(desc)
        if after and text in (after[2] or ""):
            print(f"typed: {desc} = {text}")
            return 0
        print(f"retry: {desc} (attempt {attempt}) got={after[2] if after else None!r}")
    print(f"TYPE_FAILED: {desc}")
    return 1


if __name__ == "__main__":
    sys.exit(main())
