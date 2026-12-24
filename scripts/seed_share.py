#!/usr/bin/env python3
"""ينشر بوست مشاركة (shared_post_id) من حساب الاختبار — عشان عرض المشاركة يتأكد بصريًا.

بياخد آخر بوست لحساب الاختبار نفسه ويشاركه بتعليق. مفيش أي بيانات مستخدم حقيقي.
"""
import json, os, sys, urllib.request, urllib.error

BASE = "https://jsahypfghttityckdkpu.supabase.co"
ANON = os.environ.get("SUPABASE_ANON") or open("app/src/main/java/app/wanas/data/Supabase.kt", encoding="utf8").read().split('SUPABASE_ANON = "')[1].split('"')[0]
EMAIL = os.environ.get("QA_EMAIL", "")
PASSWORD = os.environ.get("QA_PASSWORD", "")
COMMENT = "بوست مشاركة من CI"


def call(path, data=None, headers=None, method=None, timeout=60):
    hdrs = {"apikey": ANON, "Content-Type": "application/json"}
    hdrs.update(headers or {})
    body = json.dumps(data).encode() if data is not None else None
    req = urllib.request.Request(BASE + path, data=body, headers=hdrs, method=method or ("POST" if body else "GET"))
    try:
        with urllib.request.urlopen(req, timeout=timeout) as r:
            text = r.read().decode("utf8", "ignore")
            return r.status, (json.loads(text) if text.strip().startswith(("{", "[")) else text)
    except urllib.error.HTTPError as e:
        return e.code, e.read().decode("utf8", "ignore")


if not EMAIL or not PASSWORD:
    print("SKIP: QA_EMAIL/QA_PASSWORD مش موجودين")
    sys.exit(0)

s, tok = call("/auth/v1/token?grant_type=password", {"email": EMAIL, "password": PASSWORD})
if s != 200:
    print("LOGIN_FAILED", s, str(tok)[:160])
    sys.exit(1)
uid = tok["user"]["id"]
auth = {"Authorization": "Bearer " + tok["access_token"]}

# آخر بوست للحساب نفسه (نص أو صورة) يكون هو الأصلي
s, rows = call(f"/rest/v1/posts?select=id,body&author_id=eq.{uid}&deleted_at=is.null&order=created_at.desc&limit=1", headers=auth)
if s != 200 or not isinstance(rows, list) or not rows:
    print("NO_ORIGINAL_POST", s, str(rows)[:160])
    sys.exit(0)
original = rows[0]["id"]
print("ORIGINAL_POST", original)

row = {"author_id": uid, "body": COMMENT, "shared_post_id": original}
s, out = call("/rest/v1/posts", row, headers={**auth, "Prefer": "return=representation"})
print("INSERT_SHARE", s, str(out)[:160])
if s not in (200, 201):
    sys.exit(1)
print("SHARE_SEEDED", out[0]["id"] if isinstance(out, list) and out else "?")
