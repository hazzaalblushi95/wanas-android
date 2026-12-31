#!/usr/bin/env python3
"""بند ٢٥٦: فيكستشر «رسالة مجدولة» من ملفات RN بالحرف.

بيقرا من /workspace/rn:
  components/attachment-bag.tsx  →  الأنواع · النصوص · الأيقونات والألوان · مدد العرض ·
                                    خيارات الموعد (1 · 10 · 60 · 1440) ونصوصها · سطر التوضيح
  lib/media.ts                   →  BagKind union
  app/chat/[id].tsx              →  نص تأكيد الحفظ على الجهاز + لغة تنسيق التاريخ/الوقت
"""
import json
import pathlib
import re
import sys

RN = pathlib.Path("/workspace/rn")
bag = (RN / "components/attachment-bag.tsx").read_text(encoding="utf-8")
media = (RN / "lib/media.ts").read_text(encoding="utf-8")
chat = (RN / "app/chat/[id].tsx").read_text(encoding="utf-8")


def need(pat, src, name, flags=0):
    m = re.search(pat, src, flags)
    if not m:
        sys.exit("missing in RN: " + name)
    return m


# ── الأنواع ────────────────────────────────────────────────────────────────
union = need(r"export type BagKind =([\s\S]*?);", media, "BagKind union").group(1)
kinds = re.findall(r'"([a-z]+)"', union)

# ── الحقيبة: النصوص والإيموجي ──────────────────────────────────────────────
options = [
    {"kind": k, "label": label, "emoji": emoji}
    for k, label, emoji in re.findall(
        r'\{ kind: "([a-z]+)", label: "([^"]+)", emoji: "([^"]+)" \}', bag
    )
]

# ── الأيقونات والألوان ─────────────────────────────────────────────────────
accent = {
    k: {"icon": icon, "color": color}
    for k, icon, color in re.findall(
        r'([a-z]+): \{ icon: "([a-z0-9-]+)", color: "(#[0-9A-Fa-f]{6})" \}', bag
    )
}

# ── مدد العرض ──────────────────────────────────────────────────────────────
once = [int(x) for x in need(r"\(\[(\d+(?:, \d+)+)\] as const\)", bag, "onceSeconds").group(1).split(",")]

# ── خيارات الاختفاء ────────────────────────────────────────────────────────
temporary = [
    {"value": v, "label": label}
    for v, label in re.findall(r'\{ value: "([\d:]+)", label: "([^"]+)" \}', bag)
]

# ── خيارات الموعد: الأرقام والنصوص من نفس السطر في RN ─────────────────────
sched_block = need(
    r'kind === "scheduled" && \(([\s\S]*?)\n              \)\}', bag, "scheduled block"
).group(1)
minutes = [
    int(x) for x in need(r"\[(\d+(?:, \d+)+)\]\.map\(\(minutes\)", sched_block, "minutes list").group(1).split(",")
]
tomorrow = need(r'minutes === (\d+) \? "([^"]+)"', sched_block, "tomorrow branch")
hour = need(r'minutes < (\d+) \? `بعد \$\{minutes\} (\S+)`', sched_block, "under-an-hour branch")
else_label = need(r'\s:\s*"([^"]+)"\}\s*</Text>', sched_block, "else branch").group(1)

TOMO_MIN, TOMO_LABEL = int(tomorrow.group(1)), tomorrow.group(2)
HOUR_UNDER, UNIT = int(hour.group(1)), hour.group(2)


def label_for(m):
    """نفس قرار RN بالحرف: بكرة · بعد N د · بعد ساعة."""
    if m == TOMO_MIN:
        return TOMO_LABEL
    if m < HOUR_UNDER:
        return f"بعد {m} {UNIT}"
    return else_label


scheduled_labels = {str(m): label_for(m) for m in minutes}
scheduled_hint = need(r"styles\.hint\}>([^<]*موعد الإرسال[^<]*)</Text>", sched_block, "hint").group(1)

# ── تأكيد الحفظ على الجهاز (toast) ─────────────────────────────────────────
toast = need(
    r"setToast\(`([^`]*)\$\{fmtDate\(payload\.scheduledAt\)\} ([^`]*)\$\{fmtTime\(payload\.scheduledAt\)\}`\)",
    chat,
    "queued toast",
).group(1)
locale = need(r'function fmtTime[\s\S]{0,200}?toLocaleTimeString\("([^"]+)"', chat, "fmtTime locale").group(1)
date_locale = need(r'function fmtDate[\s\S]{0,200}?toLocaleDateString\("([^"]+)"', chat, "fmtDate locale").group(1)
if locale != date_locale:
    sys.exit("locale mismatch in RN: %s vs %s" % (locale, date_locale))

out = {
    "kinds": kinds,
    "options": options,
    "accent": accent,
    "onceSeconds": once,
    "scheduledMinutes": minutes,
    "scheduledLabels": scheduled_labels,
    "scheduledHint": scheduled_hint,
    "scheduledQueuedToast": toast,
    "scheduledLocale": locale,
    "temporary": temporary,
}

dest = pathlib.Path("app/src/androidTest/assets/attachment_bag_rn.json")
dest.write_text(json.dumps(out, ensure_ascii=False, indent=1) + "\n", encoding="utf-8")
print("wrote", dest, "kinds", len(kinds), "options", len(options), "minutes", minutes)
print("labels", scheduled_labels)
print("hint", scheduled_hint)
print("toast", toast, "locale", locale)
