#!/usr/bin/env python3
"""ترتيب اللغات من `rn/lib/i18n-order.ts` — بيولّد كود كوتلن + فيكستشر للاختبار."""
import json
import pathlib
import re

src = pathlib.Path("/workspace/rn/lib/i18n-order.ts").read_text(encoding="utf-8")
order = re.findall(r'"([a-z-]+)"', src.split("];")[0])
assert order and order[0] == "ar", order[:3]

kt = pathlib.Path("app/src/main/java/app/wanas/data/LanguageOrder.kt")
kt.write_text(
    "package app.wanas.data\n\n"
    "/** ترتيب قائمة اللغات — **ملف مولّد** من `rn/lib/i18n-order.ts` بـ`scripts/gen_language_order.py`. */\n"
    "object LanguageOrder {\n"
    "    val ORDER: List<String> = listOf(\n"
    + "".join('        "%s",\n' % c for c in order)
    + "    )\n\n"
    "    /** العربي الأول وبعده لغات العالم بعدد المتحدثين؛ أي لغة مش في القايمة آخر القايمة. */\n"
    "    fun rank(code: String): Int = ORDER.indexOf(code).let { if (it < 0) 999 else it }\n"
    "}\n",
    encoding="utf-8",
)
fx = pathlib.Path("app/src/androidTest/assets/rn_language_order.json")
fx.write_text(json.dumps({"source": "rn/lib/i18n-order.ts", "order": order, "count": len(order)}, ensure_ascii=False, indent=2) + "\n", encoding="utf-8")
print("order", len(order), order[:6], "...")
