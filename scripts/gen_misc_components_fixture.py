#!/usr/bin/env python3
"""فيكستشر مكوّنات صغيرة من RN: hidden-notice · h-strip."""
import json
import pathlib
import re

RN = pathlib.Path("/workspace/rn/components")
OUT = pathlib.Path("app/src/androidTest/assets/rn_misc_components.json")

hid = (RN / "hidden-notice.tsx").read_text(encoding="utf-8")
strip = (RN / "h-strip.tsx").read_text(encoding="utf-8")

data = {
    "source": "rn/components/hidden-notice.tsx · h-strip.tsx",
    "hidden_notice": {
        "text": re.search(r'HIDDEN_TEXT = "([^"]+)"', hid).group(1),
        "sub": re.search(r'<Text style=\{s\.sub\}>([^<]+)</Text>', hid).group(1),
        "icon": re.search(r'name="([a-z-]+)"', hid).group(1),
        "route": re.search(r'router\.push\("([^"]+)"\)', hid).group(1),
        "radius": int(re.search(r"borderRadius:\s*(\d+)", hid).group(1)),
    },
    "h_strip": {
        "gap": int(re.search(r"gap = (\d+)", strip).group(1)),
        "padding": int(re.search(r"paddingHorizontal:\s*(\d+)", strip).group(1)),
    },
}
OUT.parent.mkdir(parents=True, exist_ok=True)
OUT.write_text(json.dumps(data, ensure_ascii=False, indent=2) + "\n", encoding="utf-8")
print(json.dumps(data, ensure_ascii=False, indent=2))
