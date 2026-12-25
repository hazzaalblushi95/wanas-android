#!/usr/bin/env python3
"""يعمل صفحة لحساب QA2 (لو مش موجودة) — عشان QA1 يقدر يفتحها ويتابعها في السويت.

مفيش بيانات مستخدم حقيقي: الصفحة باسم CI وبتتمسح مع باقي صفوف الاختبار.
"""
import json, os, sys, urllib.request, urllib.error

BASE = "https://jsahypfghttityckdkpu.supabase.co"
ANON = os.environ.get("SUPABASE_ANON") or open("app/src/main/java/app/wanas/data/Supabase.kt", encoding="utf8").read().split('SUPABASE_ANON = "')[1].split('"')[0]
EMAIL = os.environ.get("QA2_EMAIL", "")
PASSWORD = os.environ.get("QA2_PASSWORD", "")
NAME = "Wanas QA2 Page"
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
    print("SKIP: QA2_EMAIL/QA2_PASSWORD مش موجودين")
    sys.exit(0)

s, tok = call("/auth/v1/token?grant_type=password", {"email": EMAIL, "password": PASSWORD})
if s != 200:
    print("QA2_LOGIN_FAILED", s, str(tok)[:160])
    sys.exit(1)
uid = tok["user"]["id"]
auth = {"Authorization": "Bearer " + tok["access_token"]}

s, rows = call(f"/rest/v1/pages?select=id,name,handle&owner_id=eq.{uid}&limit=1", headers=auth)
if s == 200 and isinstance(rows, list) and rows:
    print("QA2_PAGE_EXISTS", rows[0]["id"], rows[0]["handle"])
    sys.exit(0)

s, out = call("/rest/v1/pages", {"owner_id": uid, "name": NAME, "handle": HANDLE, "category": "عام",
                                 "about": "صفحة اختبار من CI"}, headers={**auth, "Prefer": "return=representation"})
print("QA2_PAGE_CREATE", s, str(out)[:160])
