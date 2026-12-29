#!/usr/bin/env python3
"""يولّد fixture اختبار بند ٢٦ (call-room) من ملف RN بالحرف — مفيش نص مكتوب بإيد.

بيقرا `/workspace/rn/components/call-room.tsx` وبيطلّع النصوص الظاهرة وأوصاف الأزرار
وعدّاد إعادة المحاولة وافتراضي السماعة، وبيكتبهم في
`/workspace/w15/app/src/androidTest/assets/call_room_rn.json`.
لو أي نمط مش موجود، السكربت بيفشل — عشان الفيكستشر ميبقاش فاضي ويمشي الاختبار بالغلط.
"""
import json
import re
import sys

SRC = "/workspace/rn/components/call-room.tsx"
OUT = "/workspace/w15/app/src/androidTest/assets/call_room_rn.json"


def need(pattern: str, text: str, label: str) -> str:
    m = re.search(pattern, text)
    if not m:
        sys.exit("FIXTURE_FAIL missing " + label)
    return m.group(1)


def main() -> None:
    src = open(SRC, encoding="utf-8").read()

    strings = {
        "titleVideo": need(r'\{video \? "([^"]+)" : "غرفة الصوت"\} · داخل ونس', src, "title video"),
        "titleVoice": need(r'\{video \? "مكالمة فيديو" : "([^"]+)"\} · داخل ونس', src, "title voice"),
        "titleSuffix": need(r'\{video \? "مكالمة فيديو" : "غرفة الصوت"\}( · داخل ونس)', src, "title suffix"),
        "loading": need(r'<Text style=\{styles\.loadingText\}>([^<]+)</Text>', src, "loading"),
        "retry": need(r'style=\{styles\.close\}>\s*<Text style=\{\{ color: colors\.goldText, fontSize: 13 \}\}>([^<]+)</Text>', src, "retry"),
        "errMic": need(r'setError\("([^"]*الميكروفون[^"]*)"\)', src, "mic error"),
        "errCamera": need(r'setWarn\("([^"]*الكاميرا[^"]*)"\)', src, "camera warning"),
        "errToken": need(r'setError\("([^"]*بعد شوية[^"]*)"\)', src, "token error"),
        "errRoom": need(r'setError\("([^"]*اتأكد من النت[^"]*)"\)', src, "room error"),
        "a11ySpeaker": need(r'accessibilityLabel="([^"]+)">\s*<Ionicons name=\{speakerOn', src, "a11y speaker"),
        "a11yClose": need(r'accessibilityLabel="([^"]+)">\s*<Ionicons name="close"', src, "a11y close"),
    }

    numbers = {
        "maxAutoRetries": int(need(r"autoRetries\.current < (\d+)", src, "auto retries")),
        "speakerDefault": 1 if need(r"useState\((video)\)", src, "speaker default") == "video" else 0,
    }

    with open(OUT, "w", encoding="utf-8") as f:
        json.dump({"strings": strings, "numbers": numbers}, f, ensure_ascii=False, indent=1)
    print("FIXTURE_OK " + OUT + " strings=" + str(len(strings)) + " numbers=" + str(len(numbers)))


if __name__ == "__main__":
    main()
