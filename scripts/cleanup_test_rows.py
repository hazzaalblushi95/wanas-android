#!/usr/bin/env python3
"""بينضّف مخلفات الاختبار على حساب الاختبار بس: شلّات وصفحات أسماؤها ملزوقة
من أداة الكتابة القديمة (نفس الاسم مكرر جوّه الاسم، زي Shalla-1234Shalla-1234).

مش بيلمس أي صف مش بتاع حساب الاختبار ده، ومش بيمسح أي اسم عادي.
"""
import json
import os
import sys
import urllib.error
import urllib.parse
import urllib.request

BASE = "https://jsahypfghttityckdkpu.supabase.co"
ANON = os.environ.get("SUPABASE_ANON") or open(
    "app/src/main/java/app/wanas/data/Supabase.kt", encoding="utf8"
).read().split('SUPABASE_ANON = "')[1].split('"')[0]
EMAIL = os.environ.get("QA_EMAIL", "")
PASSWORD = os.environ.get("QA_PASSWORD", "")


def call(path, data=None, headers=None, method=None):
    hdrs = {"apikey": ANON, "Content-Type": "application/json"}
    hdrs.update(headers or {})
    body = json.dumps(data).encode() if data is not None else None
    req = urllib.request.Request(
        BASE + path, data=body, headers=hdrs, method=method or ("POST" if body else "GET")
    )
    try:
        with urllib.request.urlopen(req, timeout=60) as r:
            text = r.read().decode("utf8", "ignore")
            return r.status, (json.loads(text) if text.strip().startswith(("{", "[")) else text)
    except urllib.error.HTTPError as e:
        return e.code, e.read().decode("utf8", "ignore")


def garbled(name: str, needle: str) -> bool:
    """الاسم ملزوق لو نفس البادئة اتكررت جوّاه أكتر من مرة."""
    return (name or "").count(needle) >= 2


if not EMAIL or not PASSWORD:
    print("SKIP: QA_EMAIL/QA_PASSWORD مش موجودين")
    sys.exit(0)

status, tok = call("/auth/v1/token?grant_type=password", {"email": EMAIL, "password": PASSWORD})
if status != 200:
    print("LOGIN_FAILED", status, str(tok)[:200])
    sys.exit(1)
token = tok["access_token"]
uid = tok["user"]["id"]
auth = {"Authorization": "Bearer " + token}
print("QA_USER", uid)

# ===== الشلّات =====
status, members = call(
    f"/rest/v1/squad_members?select=squad_id,role&user_id=eq.{uid}", headers=auth
)
squad_ids = [m["squad_id"] for m in members] if status == 200 and isinstance(members, list) else []
print("MY_SQUADS", len(squad_ids))
if squad_ids:
    ids = ",".join(squad_ids)
    status, squads = call(
        f"/rest/v1/squads?select=id,name&id=in.({ids})", headers=auth
    )
    if status == 200 and isinstance(squads, list):
        for sq in squads:
            print("SQUAD", sq["id"], repr(sq["name"])[:80])
        bad = [sq for sq in squads if garbled(sq["name"], "Shalla-")]
        print("GARBLED_SQUADS", len(bad))
        for sq in bad:
            # الخروج من الشلّة (الصف بتاع العضوية) — ده اللي التطبيق نفسه بيعمله
            c1, _ = call(
                f"/rest/v1/squad_members?squad_id=eq.{sq['id']}&user_id=eq.{uid}",
                headers={**auth, "Prefer": "return=minimal"},
                method="DELETE",
            )
            # وبعدها الشلّة نفسها لو الحساب هو صاحبها
            c2, b2 = call(
                f"/rest/v1/squads?id=eq.{sq['id']}",
                headers={**auth, "Prefer": "return=minimal"},
                method="DELETE",
            )
            print("DELETED_SQUAD", sq["id"], "member=", c1, "squad=", c2, str(b2)[:80])

# ===== الصفحات =====
status, pages = call(
    f"/rest/v1/pages?select=id,name,handle&owner_id=eq.{uid}", headers=auth
)
if status == 200 and isinstance(pages, list):
    for pg in pages:
        print("PAGE", pg["id"], repr(pg["name"])[:80], pg.get("handle"))
    bad = [
        pg for pg in pages
        if garbled(pg["name"], "Wanas-Page-") or garbled(pg.get("handle") or "", "wanaspage")
    ]
    print("GARBLED_PAGES", len(bad))
    for pg in bad:
        c, b = call(
            f"/rest/v1/pages?id=eq.{pg['id']}",
            headers={**auth, "Prefer": "return=minimal"},
            method="DELETE",
        )
        print("DELETED_PAGE", pg["id"], "code=", c, str(b)[:80])
else:
    print("PAGES_READ_FAILED", status, str(pages)[:200])

# ===== رابط البروفايل الملزوق =====
s, rows = call(f"/rest/v1/profiles?select=id,username,link_url&id=eq.{uid}", headers=auth)
if s == 200 and isinstance(rows, list) and rows:
    prof = rows[0]
    link = prof.get("link_url") or ""
    if link.count("wanas.ap") >= 2:
        fixed = "https://wanas.app/@" + (prof.get("username") or "")
        c, b = call(
            f"/rest/v1/profiles?id=eq.{uid}",
            {"link_url": fixed},
            headers={**auth, "Prefer": "return=minimal"},
            method="PATCH",
        )
        print("FIXED_PROFILE_LINK", c, fixed, "was_len=" + str(len(link)))
    else:
        print("PROFILE_LINK_OK len=" + str(len(link)))

print("CLEANUP_DONE")
