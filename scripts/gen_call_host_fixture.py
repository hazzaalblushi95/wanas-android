#!/usr/bin/env python3
"""يولّد fixture اختبار بند ٢٤ (call-host) من ملف RN بالحرف — مفيش نص مكتوب بإيد.

بيقرا `components/call-host.tsx` وبيطلّع:
  - كل النصوص الظاهرة والـaccessibilityLabel
  - أرقام الصندوق العائم من `const box = ...`
  - أرقام شريط التسجيل من `styles.recBanner`
وبيكتبهم في `app/src/androidTest/assets/call_host_rn.json`.
لو أي نمط مش موجود، السكربت بيفشل — عشان الفيكستشر ميبقاش فاضي ويمشي الاختبار بالغلط.
"""
import json
import re
import sys

SRC = "/workspace/rn/components/call-host.tsx"
OUT = "/workspace/w15/app/src/androidTest/assets/call_host_rn.json"


def need(pattern: str, text: str, label: str) -> str:
    m = re.search(pattern, text)
    if not m:
        sys.exit("FIXTURE_FAIL missing " + label)
    return m.group(1)


def main() -> None:
    src = open(SRC, encoding="utf-8").read()

    strings = {
        "minimize": need(r'<Text style=\{styles\.minText\}>([^{<]+)</Text>', src, "minimize label"),
        "recOn": need(r'name=\{recording \? "radio-button-on" : "radio-button-off"\} size=\{18\} color="#fff" />\s*<Text style=\{styles\.minText\}>\{recording \? "([^"]+)"', src, "rec on"),
        "recOff": need(r'\{recording \? "[^"]+" : "([^"]+)"\}</Text>\s*</Pressable>\s*\)\}\s*\{call\.minimized', src, "rec off"),
        "bannerMine": need(r'\{recording \? "([^"]+)" : "الطرف التاني بيسجّل"\}', src, "banner mine"),
        "bannerPeer": need(r'\{recording \? "[^"]+" : "([^"]+)"\}', src, "banner peer"),
        "a11yMinimize": need(r'accessibilityLabel="([^"]+)">\s*<Ionicons name="contract-outline"', src, "a11y minimize"),
        "a11yExpand": need(r'accessibilityLabel="([^"]+)">\s*<Text style=\{styles\.miniName\}', src, "a11y expand"),
        "a11yEnd": need(r'accessibilityLabel="([^"]+)">\s*<Ionicons name="call"', src, "a11y end"),
        "a11yRecOn": need(r'accessibilityLabel=\{recording \? "([^"]+)" : "اعلن إنك بتسجّل المكالمة"\}', src, "a11y rec on"),
        "a11yRecOff": need(r'accessibilityLabel=\{recording \? "[^"]+" : "([^"]+)"\}', src, "a11y rec off"),
    }

    box_src = need(r"const box = call\.minimized\s*\?\s*(\{[^;]+?\})\s*:\s*\{", src, "box expression")
    numbers = {
        "miniTopOffset": int(need(r"top: insets\.top \+ (\d+)", box_src, "mini top")),
        "miniLeftGap": int(need(r"left: width - (\d+)", box_src, "mini left gap")),
        "miniWidth": int(need(r"width: (\d+)", box_src, "mini width")),
        "miniVideoHeight": int(need(r"height: call\.video \? (\d+) : \d+", box_src, "mini video height")),
        "miniVoiceHeight": int(need(r"height: call\.video \? \d+ : (\d+)", box_src, "mini voice height")),
        "miniRadius": int(need(r"borderRadius: (\d+)", box_src, "mini radius")),
    }
    banner_src = need(r"(recBanner: \{[^}]*\})", src, "recBanner style")
    banner_m = re.search(r"recBanner, \{ top: insets\.top \+ \(call\.minimized \? (\d+) : (\d+)\)", src)
    if not banner_m:
        sys.exit("FIXTURE_FAIL missing banner offsets")
    numbers["bannerMiniOffset"] = int(banner_m.group(1))
    numbers["bannerFullOffset"] = int(banner_m.group(2))
    numbers["hangRotation"] = int(need(r'rotate: "(\d+)deg"', src, "hang rotation"))
    _ = banner_src

    payload = {"strings": strings, "numbers": numbers}
    with open(OUT, "w", encoding="utf-8") as f:
        json.dump(payload, f, ensure_ascii=False, indent=1)
    print("FIXTURE_OK " + OUT + " strings=" + str(len(strings)) + " numbers=" + str(len(numbers)))


if __name__ == "__main__":
    main()
