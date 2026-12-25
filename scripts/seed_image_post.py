#!/usr/bin/env python3
"""ينشر بوست صورة من حساب الاختبار نفسه — عشان الختم على الصور يتأكد بصريًا.

نفس طريق seed_video.py: رفع على chat-media بمسار <user_id>/... والتحقق من المرجع
عن طريق media-sign قبل الـinsert. كله على حساب الاختبار، مش بيلمس أي مستخدم حقيقي.
"""
import json, os, sys, urllib.request, urllib.error, urllib.parse

BASE = "https://jsahypfghttityckdkpu.supabase.co"
ANON = os.environ.get("SUPABASE_ANON") or open("app/src/main/java/app/wanas/data/Supabase.kt", encoding="utf8").read().split('SUPABASE_ANON = "')[1].split('"')[0]
EMAIL = os.environ.get("QA_EMAIL", "")
PASSWORD = os.environ.get("QA_PASSWORD", "")
BODY = os.environ.get("BODY") or "بوست اختبار — صورة (سكلتون)"
LOCAL = os.environ.get("FIXTURE") or "scripts/fixtures/portrait.jpg"
SUFFIX = os.environ.get("SUFFIX") or "watermark-image"


def call(path, data=None, headers=None, method=None, raw=None):
    hdrs = {"apikey": ANON, "Content-Type": "application/json"}
    hdrs.update(headers or {})
    body = raw if raw is not None else (json.dumps(data).encode() if data is not None else None)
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
existing = rows[0]["id"] if status == 200 and rows else None

path = f"{uid}/qa/{SUFFIX}.jpg"
blob = open(LOCAL, "rb").read()
status, resp = call(
    f"/storage/v1/object/chat-media/{path}",
    headers={**auth, "Content-Type": "image/jpeg", "x-upsert": "true", "Cache-Control": "3600"},
    method="POST", raw=blob,
)
if status not in (200, 201):
    print("UPLOAD_FAILED", status, str(resp)[:300]); sys.exit(1)
print("UPLOADED", path, len(blob), "bytes")

status, signed = call("/functions/v1/media-sign", {"action": "sign", "paths": [path], "ttl": 600}, headers=auth)
if not (status == 200 and path in json.dumps(signed)):
    print("REFERENCE_NOT_VERIFIED", status, str(signed)[:300]); sys.exit(1)

if existing:
    # خلّي البوست المصوّر أحدث منشورات الحساب — القوايم بتيجي بالأحدث أولًا وبسقف عدد
    now_iso = __import__("datetime").datetime.now(__import__("datetime").timezone.utc).isoformat()
    call(
        f"/rest/v1/posts?id=eq.{existing}",
        {"created_at": now_iso},
        headers={**auth, "Prefer": "return=minimal"},
        method="PATCH",
    )
    print("BUMPED_CREATED_AT", existing, now_iso, "(bump created_at)")
if existing:
    print("ALREADY_SEEDED", existing, "(image re-uploaded)")
    sys.exit(0)

status, post = call(
    "/rest/v1/posts",
    {"author_id": uid, "body": BODY, "media_type": "image", "media_url": path},
    headers={**auth, "Prefer": "return=representation"},
)
if status not in (200, 201):
    print("INSERT_FAILED", status, str(post)[:300]); sys.exit(1)
print("POST_CREATED", post[0]["id"] if isinstance(post, list) else post)
