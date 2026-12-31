#!/usr/bin/env python3
"""بند ٢٧٧: فهرس الإعدادات — مولّد من `rn/app/guide.tsx` بالحرف.

بيقرا من ملف RN بالترتيب:
  * عناوين الأقسام   `<Text style={styles.sectionLabel}>…</Text>`
  * تعليقات الأقسام  `{/* … */}` (RN بيستخدمها لعنوان القسم اللي بعده)
  * أزرار المفاتيح    `<KeyItem label="…" icon="…" onPress={() => router.push("…")} />`
  * صفوف القائمة      `<MenuItem icon="…" label="…" onPress={…} />` (بما فيها متعدّد الأسطر)
  * صفوف المميزات     `{ icon: "…", label: "…", sub: "…", route: "…" }`
وبيكتب:
  * فيكستشر للاختبار  app/src/androidTest/assets/settings_index_rn.json
  * مصدر كوتلن        app/src/main/java/app/wanas/data/SettingsIndex.kt

الأرقام المتغيّرة في النصوص (`${counts.friends}` …) بتتشال من العنوان وبيتسجّل `dynamic=true`.
"""
import json
import pathlib
import re
import sys

SRC = pathlib.Path("/workspace/rn/app/guide.tsx")
rn = SRC.read_text(encoding="utf-8")

EVENT = re.compile(
    r'<Text style=\{styles\.sectionLabel\}>(?P<sec>[^<]+)</Text>'
    r'|\{/\*\s*(?P<comment>[^*]+?)\s*\*/\}'
    r'|<(?P<comp>KeyItem|MenuItem)\b(?P<attrs>[\s\S]*?)/>'
    r'|\{\s*icon:\s*"(?P<eicon>[^"]*)",\s*label:\s*"(?P<elabel>[^"]*)",\s*sub:\s*"(?P<esub>[^"]*)",\s*route:\s*"(?P<eroute>[^"]*)"\s*\}'
)


def strip_dynamic(label):
    dyn = "${" in label
    plain = re.sub(r"\s*\(\$\{[^}]*\}\)", "", label)
    plain = re.sub(r"\$\{[^}]*\}", "", plain).strip()
    return plain, dyn


def attr(attrs, name):
    m = re.search(name + r'="([^"]*)"', attrs)
    if m:
        return m.group(1)
    m = re.search(name + r"=\{`([^`]*)`\}", attrs)
    if m:
        return m.group(1)
    m = re.search(name + r'=\{"([^"]*)"\}', attrs)
    if m:
        return m.group(1)
    return None


sections = []
current = None
pending = None
for m in EVENT.finditer(rn):
    if m.group("sec"):
        current = [m.group("sec").strip(), []]
        sections.append(current)
        pending = None
        continue
    if m.group("comment"):
        pending = m.group("comment").strip()
        continue
    if m.group("comp"):
        comp, attrs = m.group("comp"), m.group("attrs")
        label = attr(attrs, "label")
        if label is None:
            continue
        label, dyn = strip_dynamic(label)
        press = attrs
        route_m = re.search(r'router\.push\("([^"]*)"\)', press)
        entry = {
            "label": label,
            "icon": attr(attrs, "icon") or "",
            "route": route_m.group(1) if route_m else None,
            "sub": None,
            "kind": "key" if comp == "KeyItem" else "menu",
            "dynamic": dyn,
        }
    elif m.group("elabel") is not None:
        entry = {
            "label": m.group("elabel"),
            "icon": m.group("eicon"),
            "route": m.group("eroute"),
            "sub": m.group("esub"),
            "kind": "extra",
            "dynamic": False,
        }
    else:
        continue

    if pending is not None:
        current = [pending, []]
        sections.append(current)
        pending = None
    if current is None:
        sys.exit("entry before any section: " + entry["label"])
    current[1].append(entry)

if not sections:
    sys.exit("no sections parsed")

total = sum(len(s[1]) for s in sections)
out = {
    "sections": [{"title": t, "entries": e} for t, e in sections],
    "sectionCount": len(sections),
    "entryCount": total,
}

dest = pathlib.Path("app/src/androidTest/assets/settings_index_rn.json")
dest.write_text(json.dumps(out, ensure_ascii=False, indent=1) + "\n", encoding="utf-8")


def kq(s):
    return '"' + s.replace("\\", "\\\\").replace('"', '\\"').replace("$", "\\$") + '"'


lines = [
    "package app.wanas.data",
    "",
    "/**",
    " * فهرس الإعدادات — **ملف مولّد** من `rn/app/guide.tsx` بـ`scripts/gen_settings_index.py`.",
    " * متعدّلش بالإيد: عدّل المولّد وشغّله تاني، والاختبار بيقارن الناتج بالفيكستشر.",
    " */",
    "data class SettingsEntry(",
    "    val label: String,",
    "    val icon: String,",
    "    val route: String?,",
    "    val sub: String?,",
    "    /** key · menu · extra */",
    "    val kind: String,",
    "    /** النص في RN فيه رقم متغيّر (عدد الأصدقاء/المحفوظات…) */",
    "    val dynamic: Boolean,",
    ")",
    "",
    "data class SettingsSection(val title: String, val entries: List<SettingsEntry>)",
    "",
    "object SettingsIndex {",
    "    val sections: List<SettingsSection> = listOf(",
]
for title, entries in sections:
    lines.append("        SettingsSection(")
    lines.append("            title = " + kq(title) + ",")
    lines.append("            entries = listOf(")
    for e in entries:
        lines.append(
            "                SettingsEntry("
            + "label = " + kq(e["label"]) + ", "
            + "icon = " + kq(e["icon"]) + ", "
            + "route = " + (kq(e["route"]) if e["route"] else "null") + ", "
            + "sub = " + (kq(e["sub"]) if e["sub"] else "null") + ", "
            + "kind = " + kq(e["kind"]) + ", "
            + "dynamic = " + ("true" if e["dynamic"] else "false")
            + "),"
        )
    lines.append("            ),")
    lines.append("        ),")
lines += ["    )", "}", ""]

kot = pathlib.Path("app/src/main/java/app/wanas/data/SettingsIndex.kt")
kot.write_text("\n".join(lines), encoding="utf-8")

print("sections", len(sections), "entries", total, "→", kot)
for t, e in sections:
    print(" ", t, len(e), "|", ", ".join(x["label"] for x in e[:5]))
