#!/usr/bin/env python3
"""جرد أيقونات آلي (بند ٥٩٤).

بيفشل لو:
 ١) فيه أي استخدام لأيقونات Material (`Icons.`) في كود التطبيق — RN بتستخدم Ionicons
    والرسومات المرسومة، مش Material.
 ٢) أي اسم أيقونة مستخدم في RN مش موجود في WanasIcons (يعني هيرسم فاضي).
 ٣) عدد أيقونات Ionicons أو الرسومات في الخريطة أقل من الجرد.
"""
import json
import re
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
SRC = ROOT / "app/src/main/java"
MAP = ROOT / "app/src/main/java/app/wanas/ui/icons/WanasIcons.kt"
FIXTURE = ROOT / "app/src/androidTest/assets/rn_icon_names.json"

MATERIAL = re.compile(r"(?<!Wanas)\bIcons\s*\.")


def main():
    problems = []

    hits = []
    for f in SRC.rglob("*.kt"):
        for i, line in enumerate(f.read_text(encoding="utf-8").splitlines(), 1):
            if line.lstrip().startswith("import"):
                continue
            if MATERIAL.search(line):
                hits.append(f"{f.relative_to(SRC)}:{i}: {line.strip()[:100]}")
    if hits:
        problems.append(f"Material icons لسه موجودة ({len(hits)}):")
        problems.extend("  " + h for h in hits[:20])

    kt = MAP.read_text(encoding="utf-8")
    ion_map = dict(re.findall(r'"([^"]+)" to R\.drawable\.(ic_ion_[a-z0-9_]+)', kt))
    art_map = dict(re.findall(r'"([^"]+)" to R\.drawable\.(ic_art_[a-z0-9_]+)', kt))

    fixture = json.loads(FIXTURE.read_text(encoding="utf-8"))
    missing_ion = [n for n in fixture["ionicons"] if n not in ion_map]
    missing_art = [n for n in fixture["art"] if n not in art_map]
    if missing_ion:
        problems.append(f"أسماء Ionicons من غير أصل ({len(missing_ion)}): {missing_ion[:10]}")
    if missing_art:
        problems.append(f"رسومات من غير أصل ({len(missing_art)}): {missing_art[:10]}")

    # كل أصل في الخريطة لازم يكون موجود على القرص فعلاً
    for name, res in list(ion_map.items()) + list(art_map.items()):
        is_art = res.startswith("ic_art_")
        if is_art:
            ok = any((ROOT / f"app/src/main/res/drawable-{b}" / f"{res}.png").exists()
                     for b in ("mdpi", "hdpi", "xhdpi", "xxhdpi", "xxxhdpi"))
        else:
            ok = (ROOT / "app/src/main/res/drawable" / f"{res}.xml").exists()
        if not ok:
            problems.append(f"الأصل مش موجود على القرص: {name} → {res}")

    print(f"ICON_AUDIT ion={len(ion_map)} art={len(art_map)} material={len(hits)} "
          f"missing={len(missing_ion) + len(missing_art)}")
    if problems:
        for p in problems[:40]:
            print("  FAIL:", p)
        return 1
    return 0


if __name__ == "__main__":
    sys.exit(main())
