#!/usr/bin/env python3
"""دليل بند ٤٥ (مكوّن hello-wave): هل فيه مكوّن في RN أصلًا؟

بيقرا `rn/components/hello-wave.tsx` ويعدّ: السطور · التصديرات (export) · الاستخدام في الشاشات.
لو الأرقام صفر، يبقى البند «مكافئ — مفيش مكوّن في RN»، والقرار مبني على مصدر مش على رأي.
"""
import pathlib
import re
import subprocess

RN = pathlib.Path("/workspace/rn")
f = RN / "components/hello-wave.tsx"
src = f.read_text(encoding="utf-8")
lines = len([l for l in src.splitlines() if l.strip()])
exports = len(re.findall(r"^\s*export\s", src, re.M))
uses = subprocess.run(
    ["grep", "-rIl", "--include=*.tsx", "--include=*.ts", "hello-wave\\|HelloWave", str(RN / "app"), str(RN / "components"), str(RN / "lib")],
    capture_output=True, text=True,
).stdout.strip().splitlines()
uses = [u for u in uses if not u.endswith("hello-wave.tsx")]
print(f"RN_HELLO_WAVE ok=true lines={lines} exports={exports} usages={len(uses)} file=components/hello-wave.tsx")
for u in uses:
    print("  used in", u)
