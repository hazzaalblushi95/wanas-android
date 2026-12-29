#!/usr/bin/env python3
"""يولّد fixture اختبار بند ٢٧ (chat-backdrop) من ملف RN بالحرف.

بيقرا `/workspace/rn/components/chat-backdrop.tsx` وبيطلّع شفافيات الأنماط
وأرقام الشبكات وسماكات الخطوط، وبيكتبهم في
`/workspace/w15/app/src/androidTest/assets/chat_backdrop_rn.json`.
لو أي نمط مش موجود، السكربت بيفشل — عشان الفيكستشر ميبقاش فاضي ويمشي الاختبار بالغلط.
"""
import json
import re
import sys

SRC = "/workspace/rn/components/chat-backdrop.tsx"
OUT = "/workspace/w15/app/src/androidTest/assets/chat_backdrop_rn.json"


def need(pattern: str, text: str, label: str) -> str:
    m = re.search(pattern, text)
    if not m:
        sys.exit("FIXTURE_FAIL missing " + label)
    return m.group(1)


def main() -> None:
    src = open(SRC, encoding="utf-8").read()

    numbers = {
        "opacityArabesque": float(need(r'pattern === "arabesque" \? ([\d.]+) : [\d.]+', src, "arabesque opacity")),
        "opacityOther": float(need(r'pattern === "arabesque" \? [\d.]+ : ([\d.]+)', src, "other opacity")),
        "dotsTile": float(need(r'id="wanas-dots" width="(\d+)"', src, "dots tile")),
        "dotsRadius": float(need(r'<Circle cx="2" cy="2" r="([\d.]+)"', src, "dots radius")),
        "arabTile": float(need(r'id="wanas-arab" width="(\d+)"', src, "arab tile")),
        "arabDotRadius": float(need(r'<Circle cx="28" cy="28" r="([\d.]+)"', src, "arab dot radius")),
        "waveStroke": float(need(r'strokeWidth="(1\.6)"', src, "wave stroke")),
        "waveStrokeThin": float(need(r'strokeWidth="(1\.2)"', src, "wave stroke thin")),
        "viewW": float(need(r'viewBox="0 0 (\d+) 640"', src, "view width")),
        "viewH": float(need(r'viewBox="0 0 360 (\d+)"', src, "view height")),
    }
    patterns = sorted(set(re.findall(r'theme\.pattern === "([a-z]+)"', src)))
    if "none" not in patterns:
        patterns.append("none")

    with open(OUT, "w", encoding="utf-8") as f:
        json.dump({"numbers": numbers, "patterns": patterns}, f, ensure_ascii=False, indent=1)
    print("FIXTURE_OK " + OUT + " numbers=" + str(len(numbers)) + " patterns=" + ",".join(patterns))


if __name__ == "__main__":
    main()
