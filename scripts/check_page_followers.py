#!/usr/bin/env python3
"""يتأكد من قاعدة البيانات إن متابعة الصفحة اتسجلت فعلًا (مش من الذاكرة).

بيطبع PAGE_FOLLOWERS_DB=<عدد> للصفحة @wanasqa2page بحساب QA1.
"""
import json, os, sys, urllib.request, urllib.error

BASE = "https://jsahypfghttityckdkpu.supabase.co"
ANON = os.environ.get("SUPABASE_ANON") or open("app/src/main/java/app/wanas/data/Supabase.kt", encoding="utf8").read().split('SUPABASE_ANON = "')[1].split('"')[0]
EMAIL = os.environ.get("QA_EMAIL", "")
PASSWORD = os.environ.get("QA_PASSWORD", "")
HANDLE = "wanasqa2page"


def call(path, data=None, headers=None, method=None, timeout=60):
    hdrs = {"apikey": ANON, "Content-Type": "application/json"}
    hdrs.update(headers or {})
    body = json.dumps(data).encode() if data is not None else None
    req = urllib.request.Request(BASE + path, data=body, headers=hdrs,
                                method=method or ("POST" if body else "GET"))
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
auth = {"Authorization": "Bearer " + tok["access_token"]}

s, rows = call(f"/rest/v1/pages?select=id&handle=eq.{HANDLE}", headers=auth)
if s != 200 or not isinstance(rows, list) or not rows:
    print("PAGE_NOT_FOUND", s, str(rows)[:120])
    sys.exit(0)
page_id = rows[0]["id"]
s, follows = call(f"/rest/v1/page_followers?select=user_id&page_id=eq.{page_id}", headers=auth)
n = len(follows) if isinstance(follows, list) else -1
print(f"PAGE_FOLLOWERS_DB={n} page={page_id}")
