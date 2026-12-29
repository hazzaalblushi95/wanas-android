#!/usr/bin/env python3
"""بند ٣١: فيكستشر مكوّن ميديا التعليقات من ملف RN بالحرف."""
import json, re, sys, pathlib

rn = pathlib.Path("/workspace/rn/components/comment-media.tsx").read_text(encoding="utf-8")

def one(pat, name):
    m = re.search(pat, rn)
    if not m:
        sys.exit("missing in RN: " + name)
    return m

# «تم التحميل» مكتوبة في RN كأكواد حروف — بنفكّها زي ما هي
codes = one(r"String\.fromCharCode\(([^)]*)\)", "DONE codes").group(1)
done = "".join(chr(int(x.strip(), 0)) for x in codes.split(",") if x.strip())
fail = one(r'showSnack\("([^"]+)"\);', "fail text").group(1)
backdrop = one(r"backgroundColor: \"rgba\(0,0,0,([0-9.]+)\)\"", "backdrop")
prefix = one(r"wanas-c-\$\{Date\.now\(\)\}", "file prefix")
status = one(r"r\.status !== (\d+)", "status")
disc = one(r"playDisc: \{ width: (\d+), height: (\d+)", "playDisc")
disc_alpha = one(r"playDisc: \{[^}]*backgroundColor: \"rgba\(255,255,255,([0-9.]+)\)\"", "disc alpha")
bar = one(r"bar: \{[^}]*paddingHorizontal: (\d+), paddingTop: (\d+), paddingBottom: (\d+)", "bar paddings")
close_icon = one(r'name="close" size=\{(\d+)\}', "close icon")
dl_icon = one(r'name="download-outline" size=\{(\d+)\}', "download icon")
exts = sorted(set(re.findall(r'ext="(\w+)"', rn)))

out = {
    "strings": {"done": done, "fail": fail},
    "numbers": {
        "backdropAlpha": float(backdrop.group(1)),
        "barPaddingX": int(bar.group(1)),
        "barPaddingTop": int(bar.group(2)),
        "barPaddingBottom": int(bar.group(3)),
        "closeIcon": int(close_icon.group(1)),
        "downloadIcon": int(dl_icon.group(1)),
        "discSize": int(disc.group(1)),
        "discRadius": int(disc.group(2)) // 2,
        "discAlpha": float(disc_alpha.group(1)),
    },
    "filePrefix": prefix.group(0).replace("${Date.now()}", ""),
    "okStatus": int(status.group(1)),
    "exts": exts,
}
dest = pathlib.Path("/workspace/w15/app/src/androidTest/assets/comment_media_rn.json")
dest.write_text(json.dumps(out, ensure_ascii=False, indent=2), encoding="utf-8")
print("wrote", dest, "strings=2 numbers=9 exts=", exts)
