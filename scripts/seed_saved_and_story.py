#!/usr/bin/env python3
"""يزرع منشور محفوظ وقصة للحساب الاختباري — عشان /saved و /stories يبقوا دليل حقيقي مش حالة فاضية."""
import json, os, sys, time, urllib.parse, urllib.request, urllib.error

BASE = "https://jsahypfghttityckdkpu.supabase.co"
ANON = os.environ.get("SUPABASE_ANON") or open(
    "app/src/main/java/app/wanas/data/Supabase.kt", encoding="utf8"
).read().split('SUPABASE_ANON = "')[1].split('"')[0]
EMAIL = os.environ.get("QA_EMAIL", "")
PASSWORD = os.environ.get("QA_PASSWORD", "")

if not EMAIL or not PASSWORD:
    print("SKIP: محتاج QA_EMAIL/QA_PASSWORD")
    sys.exit(0)


def req(path, data=None, headers=None, method=None):
    h = {"apikey": ANON, "Content-Type": "application/json"}
    h.update(headers or {})
    body = json.dumps(data).encode() if data is not None else None
    r = urllib.request.Request(BASE + path, data=body, headers=h, method=method or ("POST" if body else "GET"))
    try:
        with urllib.request.urlopen(r, timeout=60) as resp:
            return resp.status, resp.read().decode("utf8", "ignore")
    except urllib.error.HTTPError as e:
        return e.code, e.read().decode("utf8", "ignore")


s, d = req("/auth/v1/token?grant_type=password", {"email": EMAIL, "password": PASSWORD})
if s != 200:
    print("SEED_SAVED_LOGIN_FAILED", s, str(d)[:160])
    sys.exit(1)
j = json.loads(d)
tok, uid = j["access_token"], j["user"]["id"]
auth = {"Authorization": "Bearer " + tok, "Prefer": "return=representation"}

# ١) منشور محفوظ: نجيب أي منشور للمستخدم ونحفظه
s, d = req("/rest/v1/posts?select=id&deleted_at=is.null&order=created_at.desc&limit=1", headers=auth)
post_id = ""
if s == 200:
    rows = json.loads(d)
    if rows:
        post_id = rows[0]["id"]
print("POST_ID", post_id)
if post_id:
    s, d = req("/rest/v1/saves", {"user_id": uid, "post_id": post_id}, headers={**auth, "Prefer": "resolution=merge-duplicates"})
    print("SAVE", s, str(d)[:120])

# ٢) قصة: نمسح أي قصة سييد قديمة الأول عشان ما تتكررش في اللقطات
CAPTION = urllib.parse.quote("قصة تجريبية للاختبار")
s, d = req("/rest/v1/stories?caption=eq." + CAPTION + "&select=id", headers=auth)
if s == 200:
    old_rows = json.loads(d)
    for row in old_rows:
        c, _ = req("/rest/v1/stories?id=eq." + row["id"], headers={**auth, "Prefer": "return=minimal"}, method="DELETE")
        print("STORY_CLEANED", row["id"], c)

img = "scripts/assets/carousel-1.png"
if os.path.exists(img):
    blob = open(img, "rb").read()
    path = uid + "/story-" + str(int(time.time() * 1000)) + ".png"
    r = urllib.request.Request(
        BASE + "/storage/v1/object/chat-media/" + path,
        data=blob,
        headers={"apikey": ANON, "Authorization": "Bearer " + tok, "Content-Type": "image/png", "x-upsert": "true"},
        method="POST",
    )
    try:
        with urllib.request.urlopen(r, timeout=90) as resp:
            print("UPLOAD", resp.status)
        url = BASE + "/storage/v1/object/public/chat-media/" + path
        s, d = req("/rest/v1/stories?select=id", {
            "user_id": uid,
            "media_url": url,
            "media_type": "image",
            "caption": "قصة تجريبية للاختبار",
            "audience": "public",
            "expires_at": time.strftime("%Y-%m-%dT%H:%M:%SZ", time.gmtime(time.time() + 24 * 3600)),
        }, headers=auth)
        print("STORY", s, str(d)[:160])
    except urllib.error.HTTPError as e:
        print("UPLOAD_FAILED", e.code, e.read().decode("utf8", "ignore")[:160])
else:
    print("NO_FIXTURE_IMAGE", img)

print("SEED_SAVED_STORY_DONE")
