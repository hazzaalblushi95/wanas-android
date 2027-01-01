#!/usr/bin/env python3
"""أنواع الميديا اللي `rn/components/post-media.tsx` بيعالجها — مصدر أرقام اختبار الميديا."""
import json
import pathlib
import re

src = pathlib.Path("/workspace/rn/components/post-media.tsx").read_text(encoding="utf-8")
m = re.search(r"نوع المرفق المخزّن في posts\.media_type: ([^\n]+)", src)
types = [mm.group(0) for mm in re.finditer(r"[a-z]+", m.group(1))]
data = {"source": "rn/components/post-media.tsx", "types": types, "count": len(types)}
out = pathlib.Path("app/src/androidTest/assets/rn_post_media.json")
out.parent.mkdir(parents=True, exist_ok=True)
out.write_text(json.dumps(data, ensure_ascii=False, indent=2) + "\n", encoding="utf-8")
print(json.dumps(data, ensure_ascii=False))
