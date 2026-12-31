#!/usr/bin/env python3
"""فيكستشر المكوّنات الصغيرة من ملفات RN نفسها: haptic-tab · search-field · skeleton."""
import json
import pathlib
import re

RN = pathlib.Path("/workspace/rn/components")
OUT = pathlib.Path("app/src/androidTest/assets/rn_small_components.json")

hap = (RN / "haptic-tab.tsx").read_text(encoding="utf-8")
sea = (RN / "search-field.tsx").read_text(encoding="utf-8")
ske = (RN / "skeleton.tsx").read_text(encoding="utf-8")

def one(pattern, text, cast=str, default=None):
    m = re.search(pattern, text)
    return cast(m.group(1)) if m else default

data = {
    "source": "rn/components/haptic-tab.tsx · search-field.tsx · skeleton.tsx",
    "haptic_tab": {
        "sound": one(r'playUiSound\("([a-z-]+)"\)', hap),
        "haptic": one(r"Haptics\.ImpactFeedbackStyle\.(\w+)", hap),
        "haptic_platform": one(r'EXPO_OS === "(\w+)"', hap),
    },
    "search_field": {
        "min_height": one(r"minHeight:\s*(\d+)", sea, int),
        "radius": one(r"borderRadius:\s*(\d+)", sea, int),
        "icon_size": one(r'name="search"\s+size=\{(\d+)\}', sea, int),
        "font_size": one(r"fontSize:\s*(\d+)", sea, int),
        "border_width": one(r"borderWidth:\s*(\d+)", sea, int),
        "clear_label": one(r'accessibilityLabel="([^"]+)"', sea),
    },
    "skeleton": {
        "alpha_min": one(r"Animated\.Value\(([\d.]+)\)", ske, float),
        "alpha_max": one(r"toValue:\s*([\d.]+)", ske, float),
        "pulse_ms": one(r"duration:\s*(\d+)", ske, int),
        "card_radius": one(r"card:\s*\{[^}]*borderRadius:\s*(\d+)", ske, int),
        "card_padding": one(r"card:\s*\{[^}]*padding:\s*(\d+)", ske, int),
        "avatar": one(r'width=\{(\d+)\}\s+height=\{\d+\}\s+radius=\{', ske, int),
        "media_height": one(r"height=\{(\d+)\}\s+radius=\{14\}", ske, int),
        "feed_count": one(r"count = (\d+)", ske, int),
    },
}
OUT.parent.mkdir(parents=True, exist_ok=True)
OUT.write_text(json.dumps(data, ensure_ascii=False, indent=2) + "\n", encoding="utf-8")
print(json.dumps(data, ensure_ascii=False, indent=2))
