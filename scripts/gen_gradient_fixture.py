#!/usr/bin/env python3
"""بند ٤٢: فيكستشر زوايا التدرّج من `rn/components/gradient-box.tsx`.

بنجيب المعادلتين من نص RN نفسه (مش بنعيد كتابتهم)، ونقيّمهم لزوايا مختلفة:
  x2 = 0.5 + Math.sin(r)/2 · y2 = 0.5 - Math.cos(r)/2 · x1 = 1-x2 · y1 = 1-y2
"""
import json
import math
import pathlib
import re
import sys

SRC = pathlib.Path("/workspace/rn/components/gradient-box.tsx")
rn = SRC.read_text(encoding="utf-8")

m = re.search(r"const r = \(angle \* Math\.PI\) / 180;\s*\n\s*const x2 = ([^,]+), y2 = ([^;]+);", rn)
if not m:
    sys.exit("missing the angle formula in RN")
expr_x2, expr_y2 = m.group(1), m.group(2)

flip = re.search(r"x1=\{1 - x2\} y1=\{1 - y2\}", rn)
if not flip:
    sys.exit("missing the x1/y1 flip in RN")

stop = re.search(r"offset=\{`\$\{\(i / Math\.max\(1, colors\.length - 1\)\) \* 100\}%`\}", rn)
if not stop:
    sys.exit("missing the stop formula in RN")

default_angle = re.search(r"angle = (\d+)", rn)
if not default_angle:
    sys.exit("missing the default angle")

ANGLES = [0, 45, 90, 120, 135, 150, 180, 270]
out = {"defaultAngle": int(default_angle.group(1)), "angles": {}}
for a in ANGLES:
    env = {"r": a * math.pi / 180, "Math": math}
    x2 = eval(expr_x2.strip(), {"__builtins__": {}}, env)  # noqa: S307 — تعبير من ملف RN نفسه
    y2 = eval(expr_y2.strip(), {"__builtins__": {}}, env)  # noqa: S307
    out["angles"][str(a)] = {"x1": 1 - x2, "y1": 1 - y2, "x2": x2, "y2": y2}

dest = pathlib.Path("app/src/androidTest/assets/gradient_box_rn.json")
dest.write_text(json.dumps(out, ensure_ascii=False, indent=1) + "\n", encoding="utf-8")
print("wrote", dest, "default", out["defaultAngle"], "angles", len(out["angles"]))
print("expr x2:", expr_x2.strip(), "| y2:", expr_y2.strip())
