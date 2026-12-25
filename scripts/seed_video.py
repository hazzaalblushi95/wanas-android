#!/usr/bin/env python3
"""ينشر بوست فيديو رأسي من حساب الاختبار نفسه — عشان مقاس الفيديو يتأكد بصريًا.

بيرفع الملف على chat-media بمسار <user_id>/... (شرط RLS)، وبيتحقق من المرجع
بنداء media-sign قبل الـinsert (قاعدة: الكتابة متقبلش مرجع مش متحقق).
مش بيلمس أي بيانات مستخدم حقيقي: كل حاجة على حساب الاختبار.
"""
import json, os, sys, urllib.request, urllib.error, urllib.parse

BASE = "https://jsahypfghttityckdkpu.supabase.co"
ANON = os.environ.get("SUPABASE_ANON") or open("app/src/main/java/app/wanas/data/Supabase.kt", encoding="utf8").read().split('SUPABASE_ANON = "')[1].split('"')[0]
EMAIL = os.environ.get("QA_EMAIL", "")
PASSWORD = os.environ.get("QA_PASSWORD", "")
BODY = "بوست اختبار — فيديو رأسي ٩:١٦ (سكلتون)"
LOCAL = "assets/qa/aspect-9x16.mp4"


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

path = f"{uid}/qa/aspect-9x16.mp4"
blob = open(LOCAL, "rb").read()
status, resp = call(
    f"/storage/v1/object/chat-media/{path}",
    headers={**auth, "Content-Type": "video/mp4", "x-upsert": "true", "Cache-Control": "3600"},
    method="POST", raw=blob,
)
if status not in (200, 201):
    print("UPLOAD_FAILED", status, str(resp)[:300]); sys.exit(1)
print("UPLOADED", path, len(blob), "bytes")

# التحقق من المرجع قبل الكتابة — نفس قاعدة التطبيق الحقيقي
status, signed = call("/functions/v1/media-sign", {"action": "sign", "paths": [path], "ttl": 600}, headers=auth)
ok = status == 200 and path in json.dumps(signed)
if not ok:
    print("REFERENCE_NOT_VERIFIED", status, str(signed)[:300]); sys.exit(1)

# محادثة تجريبية على حساب الاختبار نفسه — عشان شاشة الونسة تتأكد بصف حقيقي.
# كل الرسايل بين الحساب ونفسه: مفيش أي مستخدم حقيقي بيتبعتله حاجة.
def seed_majlis():
    status, rows = call(
        f"/rest/v1/majlis_rooms?select=id&host_id=eq.{uid}&limit=1",
        headers=auth,
    )
    if status == 200 and rows:
        print("MAJLIS_ALREADY_SEEDED")
        return
    status, resp = call(
        "/rest/v1/majlis_rooms",
        {"host_id": uid, "title": "مجلس تجريبي (سكلتون)", "topic": "اختبار السكلتون", "status": "open"},
        headers={**auth, "Prefer": "return=representation"},
    )
    print("MAJLIS_INSERT", status, str(resp)[:200])
    if status in (200, 201) and isinstance(resp, list) and resp:
        room_id = resp[0].get("id")
        st2, r2 = call(
            "/rest/v1/majlis_members",
            {"room_id": room_id, "user_id": uid, "role": "host"},
            headers={**auth, "Prefer": "return=representation"},
        )
        print("MAJLIS_MEMBER", st2, str(r2)[:120])


def seed_self_dm():
    status, rows = call(
        f"/rest/v1/direct_messages?select=id&sender_id=eq.{uid}&recipient_id=eq.{uid}&limit=1",
        headers=auth,
    )
    if status == 200 and rows:
        print("DM_ALREADY_SEEDED")
        return
    for text in ["رسالة تجريبية ١ (سكلتون)", "رسالة تجريبية ٢ (سكلتون)"]:
        status, resp = call(
            "/rest/v1/direct_messages",
            {"sender_id": uid, "recipient_id": uid, "body": text},
            headers={**auth, "Prefer": "return=representation"},
        )
        print("DM_INSERT", status, str(resp)[:120])


seed_self_dm()
seed_majlis()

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
    print("ALREADY_SEEDED", existing, "(clip re-uploaded)")
    sys.exit(0)

status, post = call(
    "/rest/v1/posts",
    {"author_id": uid, "body": BODY, "media_type": "video", "media_url": path},
    headers={**auth, "Prefer": "return=representation"},
)
if status not in (200, 201):
    print("INSERT_FAILED", status, str(post)[:300]); sys.exit(1)
print("POST_CREATED", post[0]["id"] if isinstance(post, list) else post)
