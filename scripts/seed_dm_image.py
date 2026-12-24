#!/usr/bin/env python3
"""ينشر رسالة صورة في محادثة الحساب مع نفسه — عشان مرفقات الونسة تتأكد بصريًا.

بيرفع الصورة على dm-media بمسار <user_id>/... (شرط RLS)، وبيتحقق من المرجع
بنداء media-sign قبل الـinsert، وبعدين بيكتب صف في direct_messages بـmedia_type=image.
مش بيلمس أي بيانات مستخدم حقيقي: كل حاجة على حساب الاختبار.
"""
import json, os, sys, time, urllib.request, urllib.error

BASE = "https://jsahypfghttityckdkpu.supabase.co"
ANON = os.environ.get("SUPABASE_ANON") or open("app/src/main/java/app/wanas/data/Supabase.kt", encoding="utf8").read().split('SUPABASE_ANON = "')[1].split('"')[0]
EMAIL = os.environ.get("QA_EMAIL", "")
PASSWORD = os.environ.get("QA_PASSWORD", "")
BODY = "صورة اختبار من CI"
LOCAL = "app/src/main/res/drawable-nodpi/wanas_icon.png"


def call(path, data=None, headers=None, method=None, raw=None, timeout=60):
    hdrs = {"apikey": ANON, "Content-Type": "application/json"}
    hdrs.update(headers or {})
    body = raw if raw is not None else (json.dumps(data).encode() if data is not None else None)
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

status, tok = call("/auth/v1/token?grant_type=password", {"email": EMAIL, "password": PASSWORD})
if status != 200:
    print("LOGIN_FAILED", status, str(tok)[:200])
    sys.exit(1)
token = tok["access_token"]
uid = tok["user"]["id"]
auth = {"Authorization": "Bearer " + token}

with open(LOCAL, "rb") as fh:
    blob = fh.read()
path = f"{uid}/dm-seed-{int(time.time())}.png"
up = urllib.request.Request(
    f"{BASE}/storage/v1/object/dm-media/{path}",
    data=blob,
    headers={"apikey": ANON, "Authorization": "Bearer " + token, "Content-Type": "image/png", "x-upsert": "true"},
    method="POST",
)
try:
    with urllib.request.urlopen(up, timeout=90) as r:
        print("UPLOADED", path, len(blob), "bytes", r.status)
except urllib.error.HTTPError as e:
    print("UPLOAD_FAILED", e.code, e.read().decode("utf8", "ignore")[:200])
    sys.exit(1)

ref = "dm-media/" + path
# dm-media بيتوقّع من storage مباشرةً — دالة media-sign مش بتعرف البكت ده
s, signed = call(f"/storage/v1/object/sign/dm-media/{path}", {"expiresIn": 600}, headers=auth)
ok = s == 200 and isinstance(signed, dict) and bool(signed.get("signedURL"))
print("SIGN", s, "ok" if ok else str(signed)[:160])
if not ok:
    print("SKIP_INSERT: المرجع مش متحقق")
    sys.exit(0)

row = {"sender_id": uid, "recipient_id": uid, "body": BODY, "media_type": "image", "media_url": ref}
s2, out = call("/rest/v1/direct_messages", row, headers={**auth, "Prefer": "return=representation"})
print("INSERT", s2, str(out)[:160])
if s2 not in (200, 201):
    sys.exit(1)
print("DM_IMAGE_SEEDED", (out[0]["id"] if isinstance(out, list) and out else "?"))
