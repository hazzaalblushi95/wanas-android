#!/usr/bin/env python3
"""يولّد فيكستشر مكوّنات النص من ملفات RN نفسها (link-text + see-more-text).

المصدر الوحيد للحقيقة هو `rn/components/link-text.tsx` و`rn/components/see-more-text.tsx`،
فأي رقم في الاختبار (الريجيكس · عدد السطور · حد «عرض المزيد») لازم يطلع من هنا.
"""
import json
import pathlib
import re

RN = pathlib.Path("/workspace/rn/components")
OUT = pathlib.Path("app/src/androidTest/assets/rn_link_text.json")

link_src = (RN / "link-text.tsx").read_text(encoding="utf-8")
more_src = (RN / "see-more-text.tsx").read_text(encoding="utf-8")

m = re.search(r"export const URL_RE = /(.+)/([a-z]*);", link_src)
if not m:
    raise SystemExit("URL_RE مش موجود في link-text.tsx")
regex_src, flags = m.group(1), m.group(2)

lines_default = int(re.search(r"lines = (\d+)", more_src).group(1))
guess = int(re.search(r"text\.length > (\d+)", more_src).group(1))
label = re.search(r">([^<>{}]+)</Text>", more_src).group(1).strip()

py = re.compile(regex_src, re.IGNORECASE if "i" in flags else 0)
samples = [
    "شوف اللينك ده https://wanas.surge.sh/post/abc ورأيك؟",
    "افتح wanas://post/abc",
    "زور www.wanas.app/x. وكمان http://example.com/a?b=1",
    "كلام عادي مفيش لينكات خالص",
]
data = {
    "source": "rn/components/link-text.tsx + rn/components/see-more-text.tsx",
    "url_regex": regex_src,
    # نفس الريجيكس بصيغة Kotlin: JS بيكتب `\/` والقاعدة واحدة
    "url_regex_kotlin": regex_src.replace("\\/", "/"),
    "flags": flags,
    "samples": [{"text": t, "links": [mm.group(0) for mm in py.finditer(t)]} for t in samples],
    "see_more": {"lines": lines_default, "guess_chars": guess, "label": label},
}
OUT.parent.mkdir(parents=True, exist_ok=True)
OUT.write_text(json.dumps(data, ensure_ascii=False, indent=2) + "\n", encoding="utf-8")
print("wrote", OUT, "regex_len", len(regex_src), "lines", lines_default, "guess", guess, "label", label)
for s in data["samples"]:
    print("  ", s["links"])
