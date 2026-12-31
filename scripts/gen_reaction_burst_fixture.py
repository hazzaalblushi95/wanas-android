#!/usr/bin/env python3
"""بند ٨٧: فيكستشر «انفجار التفاعل» من ملف RN اللي التطبيق بيستخدمه فعلًا.

المصدر الوحيد: /workspace/rn/components/reaction-burst-reanimated.tsx
  BURSTS            → ٩ وصفات: شكل · حركة · ٣ ألوان · عدد · مسافة · حجم · مدة · تأخير
  total             →  max(i*stagger + duration) + 60
  Halo / CalmBurst  →  مدد ٢٦٠ و ٢٤٠، ومجموع نسخة «تقليل الحركة» ٢٦٠
  Particle          →  laneMul (3.2 · 2.0 · 1.75) و spin (90 + (i%3)*70) و launch (0.14 + 0.72)
"""
import json
import pathlib
import re
import sys

SRC = pathlib.Path("/workspace/rn/components/reaction-burst-reanimated.tsx")
rn = SRC.read_text(encoding="utf-8")


def need(pat, name, flags=0):
    m = re.search(pat, rn, flags)
    if not m:
        sys.exit("missing in RN: " + name)
    return m


block = need(r"const BURSTS: Record<ReactionType, BurstConfig> = \{([\s\S]*?)\n\};", "BURSTS").group(1)

row = re.compile(
    r'"([^"]+)":\s*\{\s*shape:\s*"(\w+)",\s*motion:\s*"(\w+)",\s*'
    r'colors:\s*\[([^\]]+)\],\s*count:\s*(\d+),\s*distance:\s*(\d+),\s*'
    r'size:\s*(\d+),\s*duration:\s*(\d+),\s*stagger:\s*(\d+)\s*\}'
)
recipes = {}
for m in row.finditer(block):
    name, shape, motion, colors, count, distance, size, duration, stagger = m.groups()
    recipes[name] = {
        "shape": shape,
        "motion": motion,
        "colors": [c.strip().strip('"') for c in colors.split(",")],
        "count": int(count),
        "distance": int(distance),
        "size": int(size),
        "duration": int(duration),
        "stagger": int(stagger),
    }
if len(recipes) != 9:
    sys.exit("expected 9 recipes in RN, got %d" % len(recipes))

total_offset = int(need(r"config\.duration\)\) \+ (\d+);", "total +offset").group(1))
reduced_total = int(need(r"const total = reduce\s*\n?\s*\?\s*(\d+)", "reduced total").group(1))
halo_ms = int(need(r"const Halo[\s\S]{0,400}?duration: (\d+)", "halo ms").group(1))
calm_ms = int(need(r"function CalmBurst[\s\S]{0,400}?duration: (\d+)", "calm ms").group(1))
lane = need(r'const laneMul = motion === "bounce" \? ([\d.]+) : motion === "drift" \? ([\d.]+) : ([\d.]+);', "laneMul")
spin = need(r"const spin = \(index % 2 \? 1 : -1\) \* \((\d+) \+ \(index % 3\) \* (\d+)\);", "spin")
launch = need(r"const launch = Math\.PI \* \(([\d.]+) \+ ([\d.]+) \*", "launch")
calm_size = need(r'kind="dot" size=\{size\}', "calm dot shape")

out = {
    "recipes": recipes,
    "totalOffset": total_offset,
    "reducedTotalMs": reduced_total,
    "haloMs": halo_ms,
    "calmMs": calm_ms,
    "calmShape": "dot",
    "laneMul": {"bounce": float(lane.group(1)), "drift": float(lane.group(2)), "default": float(lane.group(3))},
    "spin": {"base": int(spin.group(1)), "step": int(spin.group(2))},
    "launch": {"min": float(launch.group(1)), "span": float(launch.group(2))},
}

dest = pathlib.Path("app/src/androidTest/assets/reaction_burst_rn.json")
dest.write_text(json.dumps(out, ensure_ascii=False, indent=1) + "\n", encoding="utf-8")
print("wrote", dest, "recipes", len(recipes), "| total+", total_offset, "halo", halo_ms, "calm", calm_ms)
for k, v in recipes.items():
    print(" ", k, v["shape"], v["motion"], v["count"], v["distance"], v["size"], v["duration"], v["stagger"])
