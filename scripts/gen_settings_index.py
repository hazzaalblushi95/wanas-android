#!/usr/bin/env python3
"""بند ٢٧٧: فهرس شاشات الإعدادات — مولّد من `rn/lib/settings-index.ts` بالحرف.

RN عنده `SETTINGS_INDEX` (٢١ مدخل: عنوان · شرح · أيقونة · مسار) + `settings-keys.json`
(كلمات بحث لكل مسار). الملف ده بيقراهم ويكتب:
  * فيكستشر للاختبار  app/src/androidTest/assets/settings_index_rn.json
  * مصدر كوتلن        app/src/main/java/app/wanas/data/SettingsIndex.kt
"""
import json
import pathlib
import re
import sys

RN = pathlib.Path("/workspace/rn")
src = (RN / "lib/settings-index.ts").read_text(encoding="utf-8")
keys = json.loads((RN / "lib/settings-keys.json").read_text(encoding="utf-8"))

body = re.search(r"SETTINGS_INDEX: SettingsEntry\[\] = \[([\s\S]*?)\n\];", src)
if not body:
    sys.exit("missing SETTINGS_INDEX in RN")
block = body.group(1)

ENTRY = re.compile(r'\{\s*title:\s*"((?:[^"\\]|\\.)*)",\s*sub:\s*"((?:[^"\\]|\\.)*)",\s*icon:\s*"([^"]*)",\s*to:\s*"([^"]*)"')


def unescape(s):
    return json.loads('"' + s + '"')


entries = []
for m in ENTRY.finditer(block):
    title, sub, icon, to = m.group(1), m.group(2), m.group(3), m.group(4)
    entries.append({
        "title": unescape(title),
        "sub": unescape(sub),
        "icon": icon,
        "route": to,
        "keys": keys.get(to, ""),
    })

if len(entries) != len(keys) and len(entries) < 20:
    sys.exit("expected ~21 entries, got %d" % len(entries))

out = {"entries": entries, "entryCount": len(entries), "keyCount": len(keys)}
dest = pathlib.Path("app/src/androidTest/assets/settings_index_rn.json")
dest.write_text(json.dumps(out, ensure_ascii=False, indent=1) + "\n", encoding="utf-8")


def kq(s):
    return '"' + s.replace("\\", "\\\\").replace('"', '\\"').replace("$", "\\$") + '"'


lines = [
    "package app.wanas.data",
    "",
    "/**",
    " * فهرس شاشات الإعدادات — **ملف مولّد** من `rn/lib/settings-index.ts` و`rn/lib/settings-keys.json`",
    " * بـ`scripts/gen_settings_index.py`. متعدّلش بالإيد.",
    " */",
    "data class SettingsEntry(",
    "    val title: String,",
    "    val sub: String,",
    "    val icon: String,",
    "    val route: String,",
    "    /** كلمات البحث العربية/الإنجليزية من `settings-keys.json` */",
    "    val keys: String,",
    ")",
    "",
    "object SettingsIndex {",
    "    val entries: List<SettingsEntry> = listOf(",
]
for e in entries:
    lines.append(
        "        SettingsEntry("
        + "title = " + kq(e["title"]) + ", "
        + "sub = " + kq(e["sub"]) + ", "
        + "icon = " + kq(e["icon"]) + ", "
        + "route = " + kq(e["route"]) + ", "
        + "keys = " + kq(e["keys"])
        + "),"
    )
lines += [
    "    )",
    "",
    "    /** يشيل التشكيل ويوحّد الألف والياء والتاء المربوطة — نفس `normSearch` في RN. */",
    "    fun normSearch(input: String): String {",
    "        val noTashkeel = Regex(\"[\\\\u064B-\\\\u065F\\\\u0670\\\\u0640]\").replace(input.lowercase(), \"\")",
    "        return noTashkeel",
    "            .replace(Regex(\"[\\\\u0623\\\\u0625\\\\u0622]\"), \"\\\\u0627\")",
    "            .replace(Regex(\"\\\\u0649\"), \"\\\\u064A\")",
    "            .replace(Regex(\"\\\\u0629\"), \"\\\\u0647\")",
    "            .replace(Regex(\"\\\\s+\"), \" \")",
    "            .trim()",
    "    }",
    "",
    "    /**",
    "     * نتيجة البحث: كل كلمة في الاستعلام لازم تكون موجودة في (العنوان · الشرح · الكلمات المفتاحية)،",
    "     * وبترجع ٨ نتائج بالكتير — نفس `searchSettings` في RN.",
    "     */",
    "    fun search(query: String, extra: List<SettingsEntry> = emptyList(), limit: Int = 8): List<SettingsEntry> {",
    "        val n = normSearch(query)",
    "        if (n.isEmpty()) return emptyList()",
    "        val words = n.split(\" \").filter { it.isNotEmpty() }",
    "        return (extra + entries).filter { e ->",
    "            val hay = normSearch(e.title + \" \" + e.sub + \" \" + e.keys)",
    "            words.all { hay.contains(it) }",
    "        }.take(limit)",
    "    }",
    "}",
    "",
]
kot = pathlib.Path("app/src/main/java/app/wanas/data/SettingsIndex.kt")
kot.write_text("\n".join(lines), encoding="utf-8")

print("entries", len(entries), "keys", len(keys), "→", kot)
for e in entries:
    print("  ", e["route"], "|", e["title"])
