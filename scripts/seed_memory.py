#!/usr/bin/env python3
"""يزرع منشور من سنة فاتت بنفس اليوم والشهر — عشان شاشة «ذكريات ونس» تتعرض بصفوف حقيقية.

كله على حساب الاختبار نفسه (نفس طريق seed_image_post.py)، مش بيلمس أي مستخدم تاني.
"""
import json, os, sys, urllib.request, urllib.error, urllib.parse, datetime

BASE = "https://jsahypfghttityckdkpu.supabase.co"
ANON = os.environ.get("SUPABASE_ANON") or open("app/src/main/java/app/wanas/data/Supabase.kt", encoding="utf8").read().split('SUPABASE_ANON = "')[1].split('"')[0]
EMAIL = os.environ.get("QA_EMAIL", "")
PASSWORD = os.environ.get("QA_PASSWORD", "")
BODY = "ذكرى من سنة — بوست اختبار الذكريات"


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
    print("SKIP: QA_EMAIL/QA_PASSWORD مش موجودين")
    sys.exit(0)

status, tok = call("/auth/v1/token?grant_type=password", {"email": EMAIL, "password": PASSWORD})
if status != 200:
    print("LOGIN_FAILED", status, str(tok)[:200]); sys.exit(1)
token = tok["access_token"]
uid = tok["user"]["id"]
auth = {"Authorization": "Bearer " + token}

status, rows = call(f"/rest/v1/posts?select=id&author_id=eq.{uid}&body=eq.{urllib.parse.quote(BODY)}", headers=auth)
if status == 200 and rows:
    print("ALREADY_SEEDED", rows[0]["id"])
    sys.exit(0)

now = datetime.datetime.now(datetime.timezone.utc)
past = now.replace(year=now.year - 1)
status, post = call(
    "/rest/v1/posts",
    {"author_id": uid, "body": BODY, "media_type": "text", "created_at": past.isoformat()},
    headers={**auth, "Prefer": "return=representation"},
)
if status not in (200, 201):
    print("INSERT_FAILED", status, str(post)[:300]); sys.exit(1)
print("MEMORY_POST_CREATED", past.isoformat(), post[0]["id"] if isinstance(post, list) else post)
