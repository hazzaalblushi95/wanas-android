#!/usr/bin/env python3
"""بند ٢٩: بيولّد فيكستشر مشغّل فيديو المحادثة من ملف RN بالحرف — مفيش أرقام مكتوبة بإيد."""
import json, re, sys, pathlib

rn = pathlib.Path("/workspace/rn/components/chat-video.tsx").read_text(encoding="utf-8")

width = re.search(r"width = (\d+)", rn)
ratio = re.search(r"width \* (\d+) / (\d+)", rn)
extra = re.search(r"Math\.round\(width \* 9 / 16\) \+ (\d+)", rn)
radius = re.search(r"borderRadius: (\d+)", rn)
bg = re.search(r'backgroundColor: "(#[0-9A-Fa-f]{3,8})"', rn)
fit = re.search(r'contentFit="(\w+)"', rn)

missing = [n for n, m in [
    ("width", width), ("ratio", ratio), ("extra", extra), ("radius", radius), ("bg", bg), ("fit", fit)
] if m is None]
if missing:
    sys.exit("missing in RN: " + ",".join(missing))

out = {
    "numbers": {
        "width": int(width.group(1)),
        "ratioNum": int(ratio.group(1)),
        "ratioDen": int(ratio.group(2)),
        "extraHeight": int(extra.group(1)),
        "radius": int(radius.group(1)),
    },
    "colors": {"box": bg.group(1)},
    "fit": fit.group(1),
    "nativeControls": "nativeControls" in rn,
    "pictureInPictureAllowed": "allowsPictureInPicture={false}" not in rn,
}
dest = pathlib.Path("/workspace/w15/app/src/androidTest/assets/chat_video_rn.json")
dest.write_text(json.dumps(out, ensure_ascii=False, indent=2), encoding="utf-8")
print("wrote", dest, "numbers=", len(out["numbers"]))
