#!/usr/bin/env python3
"""بند ٢٨٢: بوست كاروسيل بصورتين حقيقيتين — عشان لقطة الموجز تبان فيها صور فعلية."""
import json, os, sys, time, urllib.request, urllib.error

BASE = "https://jsahypfghttityckdkpu.supabase.co"
ANON = os.environ.get("SUPABASE_ANON") or open("app/src/main/java/app/wanas/data/Supabase.kt", encoding="utf8").read().split('SUPABASE_ANON = "')[1].split('"')[0]
EMAIL = os.environ.get("QA_EMAIL", "")
PASSWORD = os.environ.get("QA_PASSWORD", "")
IMAGES = ["scripts/assets/carousel-1.png", "scripts/assets/carousel-2.png"]

if not EMAIL or not PASSWORD:
    print("SKIP: محتاج QA_EMAIL/QA_PASSWORD")
    sys.exit(0)


def req(path, data=None, headers=None, method=None, raw=False):
    h = {"apikey": ANON}
    if not raw:
        h["Content-Type"] = "application/json"
    h.update(headers or {})
    body = data if raw else (json.dumps(data).encode() if data is not None else None)
    r = urllib.request.Request(BASE + path, data=body, headers=h, method=method or ("POST" if body else "GET"))
    try:
        with urllib.request.urlopen(r, timeout=90) as resp:
            return resp.status, resp.read().decode("utf8", "ignore")
    except urllib.error.HTTPError as e:
        return e.code, e.read().decode("utf8", "ignore")


s, d = req("/auth/v1/token?grant_type=password", {"email": EMAIL, "password": PASSWORD})
if s != 200:
    print("SEED_MEDIA_LOGIN_FAILED", s, str(d)[:160])
    sys.exit(1)
tok = json.loads(d)["access_token"]
uid = json.loads(d)["user"]["id"]
auth = {"Authorization": "Bearer " + tok}

paths = []
for img in IMAGES:
    with open(img, "rb") as f:
        blob = f.read()
    name = os.path.basename(img)
    path = uid + "/" + str(int(time.time() * 1000)) + "-" + name
    s, out = req(
        "/storage/v1/object/chat-media/" + path,
        blob,
        {**auth, "Content-Type": "image/png", "x-upsert": "false"},
        raw=True,
    )
    print("SEED_MEDIA_UPLOAD", name, s, str(out)[:120])
    if s not in (200, 201):
        sys.exit(1)
    paths.append(path)
    time.sleep(0.3)

media = [{"url": p, "type": "image", "w": 1200, "h": 900} for p in paths]
row = {
    "author_id": uid,
    "body": "بوست كاروسيل بصورتين — " + str(int(time.time())),
    "media_url": paths[0],
    "media_type": "image",
    "media": media,
}
s, out = req("/rest/v1/posts", row, {**auth, "Prefer": "return=representation"})
print("SEED_MEDIA_POST", s, str(out)[:200])
if s not in (200, 201):
    sys.exit(1)
print("SEED_MEDIA_POST_ID", json.loads(out)[0]["id"])

# بوست أحدث بعد الكاروسيل: من غيره الكاروسيل بيبقى آخر عنصر في الموجز،
# فمستحيل يتمرّر لنص الشاشة ومؤشر 1/2 بيفضل مقصوص تحت.
time.sleep(0.4)
s, out = req(
    "/rest/v1/posts",
    {"author_id": uid, "body": "بعد الكاروسيل — " + str(int(time.time()))},
    {**auth, "Prefer": "return=representation"},
)
print("SEED_AFTER_POST", s, str(out)[:120])
