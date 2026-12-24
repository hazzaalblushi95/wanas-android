#!/usr/bin/env python3
"""يطبع آخر رسالة في محادثة الحساب مع نفسه — عشان نتأكد إن صورة المرفق اترفعت فعلًا.

مخرجه سطر واحد ثابت الشكل بيتقارن قبل وبعد اختيار الصورة من الـpicker:
LAST <id> <media_type> <created_at>
"""
import json, os, sys, urllib.request, urllib.error

BASE = "https://jsahypfghttityckdkpu.supabase.co"
ANON = os.environ.get("SUPABASE_ANON") or open(
    "app/src/main/java/app/wanas/data/Supabase.kt", encoding="utf8"
).read().split('SUPABASE_ANON = "')[1].split('"')[0]
EMAIL = os.environ.get("QA_EMAIL", "")
PASSWORD = os.environ.get("QA_PASSWORD", "")


def call(path, data=None, headers=None, timeout=60):
    hdrs = {"apikey": ANON, "Content-Type": "application/json"}
    hdrs.update(headers or {})
    body = json.dumps(data).encode() if data is not None else None
    req = urllib.request.Request(BASE + path, data=body, headers=hdrs, method="POST" if body else "GET")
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
    print("LOGIN_FAILED", s, str(tok)[:200])
    sys.exit(1)
auth = {"Authorization": "Bearer " + tok["access_token"]}

s, rows = call(
    "/rest/v1/direct_messages?select=id,media_type,media_url,body,created_at"
    "&order=created_at.desc&limit=1",
    headers=auth,
)
if s != 200 or not isinstance(rows, list) or not rows:
    print("READ_FAILED", s, str(rows)[:200])
    sys.exit(1)

r = rows[0]
print("LAST", r.get("id"), r.get("media_type") or "-", r.get("created_at"), r.get("media_url") or "-", (r.get("body") or "-")[:20])
