#!/usr/bin/env python3
"""يولّد fixture اختبار بند ٢٨ (chat-unlock) من ملف RN بالحرف.

بيقرا `/workspace/rn/components/chat-unlock.tsx` وبيطلّع النصوص وأرقام الكارت،
وبيكتبهم في `/workspace/w15/app/src/androidTest/assets/chat_unlock_rn.json`.
لو أي نمط مش موجود، السكربت بيفشل.
"""
import json
import re
import sys

SRC = "/workspace/rn/components/chat-unlock.tsx"
OUT = "/workspace/w15/app/src/androidTest/assets/chat_unlock_rn.json"


def need(pattern: str, text: str, label: str) -> str:
    m = re.search(pattern, text)
    if not m:
        sys.exit("FIXTURE_FAIL missing " + label)
    return m.group(1)


def main() -> None:
    src = open(SRC, encoding="utf-8").read()

    strings = {
        "sub": need(r'<Text style=\{s\.sub\}>([^<]+)</Text>', src, "sub"),
        "cancel": need(r'<Text style=\{s\.cancelTx\}>([^<]+)</Text>', src, "cancel"),
        "alertTitle": need(r'designedAlert\("([^"]+)"', src, "alert title"),
        "alertBody": need(r'designedAlert\("[^"]+",\s*"([^"]+)"\)', src, "alert body"),
        "bioCancel": need(r'cancelLabel: "([^"]+)"', src, "bio cancel"),
        "bioFallback": need(r'fallbackLabel: "([^"]+)"', src, "bio fallback"),
    }
    numbers = {
        "cardRadius": float(need(r"borderRadius: (\d+)", src, "card radius")),
        "cardPadding": float(need(r"padding: (\d+), alignItems", src, "card padding")),
        "cardMaxWidth": float(need(r"maxWidth: (\d+)", src, "card max width")),
        "titleSize": float(need(r"fontSize: (\d+), fontWeight", src, "title size")),
        "subSize": float(need(r"sub: \{[^}]*fontSize: (\d+)", src, "sub size")),
        "cancelSize": float(need(r"cancelTx: \{[^}]*fontSize: (\d+)", src, "cancel size")),
        "backdropAlpha": float(need(r"backgroundColor: \"rgba\(0,0,0,([\d.]+)\)\"", src, "backdrop alpha")),
    }
    with open(OUT, "w", encoding="utf-8") as f:
        json.dump({"strings": strings, "numbers": numbers}, f, ensure_ascii=False, indent=1)
    print("FIXTURE_OK " + OUT + " strings=" + str(len(strings)) + " numbers=" + str(len(numbers)))


if __name__ == "__main__":
    main()
