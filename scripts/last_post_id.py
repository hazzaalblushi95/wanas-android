#!/usr/bin/env python3
"""بيطبع آخر بوست للحساب الأول (اللي عليه الاختبار) — عشان اختبار الروابط العميقة."""
import json
import os
import sys
import urllib.error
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
    req = urllib.request.Request(BASE + path, data=body, headers=hdrs, method=method or ("POST" if body else "GET"))
    try:
        with urllib.request.urlopen(req, timeout=60) as r:
            text = r.read().decode("utf8", "ignore")
            return r.status, (json.loads(text) if text.strip().startswith(("{", "[")) else text)
    except urllib.error.HTTPError as e:
        return e.code, e.read().decode("utf8", "ignore")


if not EMAIL or not PASSWORD:
    print("")
    sys.exit(0)

s, tok = call("/auth/v1/token?grant_type=password", {"email": EMAIL, "password": PASSWORD})
if s != 200:
    print("LOGIN_FAILED", s, file=sys.stderr)
    sys.exit(1)
uid = tok["user"]["id"]
auth = {"Authorization": "Bearer " + tok["access_token"]}
s, rows = call(
    f"/rest/v1/posts?select=id&author_id=eq.{uid}&deleted_at=is.null&order=created_at.desc&limit=1",
    headers=auth,
)
if s != 200 or not isinstance(rows, list) or not rows:
    print("NO_POST", s, str(rows)[:120], file=sys.stderr)
    sys.exit(1)
print(rows[0]["id"])
