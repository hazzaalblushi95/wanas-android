#!/usr/bin/env python3
"""نصوص قائمة المنشور من `rn/components/post-actions.tsx` — عشان الاختبار يقارن بالحرف."""
import json
import pathlib
import re

src = pathlib.Path("/workspace/rn/components/post-actions.tsx").read_text(encoding="utf-8")
pairs = dict(re.findall(r'key: "([a-z]+)", label: "([^"]+)"', src))
sections = re.findall(r'title: "([^"]+)"', src)

# ريمكس نصه في ternary، والحذف في كارت الخطر — بنجيبهم من مواضعهم
pairs["remix"] = re.search(r'label: remix === "approved" \? "[^"]+" : "([^"]+)"', src).group(1)
pairs["delete"] = re.search(r'dangerTitle}>([^<]+)</Text>', src).group(1)

used = ["copy", "copytext", "share", "remix", "dl", "delete", "report", "unfollow"]
missing = [k for k in used if k not in pairs]
if missing:
    raise SystemExit("مفاتيح مش لاقية نصوصها في RN: %s" % missing)

data = {
    "source": "rn/components/post-actions.tsx",
    "labels": {k: pairs[k] for k in used},
    "sections": sections,
}
out = pathlib.Path("app/src/androidTest/assets/rn_post_actions.json")
out.parent.mkdir(parents=True, exist_ok=True)
out.write_text(json.dumps(data, ensure_ascii=False, indent=2) + "\n", encoding="utf-8")
print(json.dumps(data, ensure_ascii=False, indent=2))
