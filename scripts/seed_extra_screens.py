#!/usr/bin/env python3
"""يزرع داتا حقيقية للشاشات اللي كانت فاضية: طابع · ملصق · منشور من سنة فاتت.

كل حاجة بتتكرر بأمان (بيمسح صفوفه القديمة الأول)، والميديا بترفع على نفس bucket الشات.
الماركرز: SEED_STAMP · SEED_STICKER · SEED_MEMORY_POST · SEED_EXTRA_DONE
"""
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
    print("SEED_EXTRA_LOGIN_FAILED", s, str(d)[:160])
    sys.exit(0)
j = json.loads(d)
tok, uid = j["access_token"], j["user"]["id"]
auth = {"Authorization": "Bearer " + tok, "Prefer": "return=representation"}
auth_min = {"Authorization": "Bearer " + tok, "Prefer": "return=minimal"}

# ---------- رفع صورة واحدة نستخدمها للطابع والملصق ----------
url = ""
img = "scripts/assets/carousel-1.png"
if os.path.exists(img):
    blob = open(img, "rb").read()
    path = uid + "/seed-extra-" + str(int(time.time() * 1000)) + ".png"
    r = urllib.request.Request(
        BASE + "/storage/v1/object/chat-media/" + path, data=blob,
        headers={"apikey": ANON, "Authorization": "Bearer " + tok,
                 "Content-Type": "image/png", "x-upsert": "true"}, method="POST")
    try:
        with urllib.request.urlopen(r, timeout=90) as resp:
            print("SEED_EXTRA_UPLOAD", resp.status)
        url = BASE + "/storage/v1/object/public/chat-media/" + path
    except urllib.error.HTTPError as e:
        print("SEED_EXTRA_UPLOAD_FAILED", e.code, e.read().decode("utf8", "ignore")[:160])
else:
    print("SEED_EXTRA_NO_FIXTURE", img)

# ---------- طابع ----------
req("/rest/v1/stamps?owner_id=eq." + uid + "&name=eq." + urllib.parse.quote("طابع تجريبي"), headers=auth_min, method="DELETE")
s, d = req("/rest/v1/stamps", {
    "owner_id": uid, "name": "طابع تجريبي", "image_url": url or "seed://stamp",
    "pack": "mine", "is_public": True,
}, headers=auth)
print("SEED_STAMP ok=%s http=%s %s" % (str(s in (200, 201)).lower(), s, str(d)[:120]))

# ---------- ملصق ----------
req("/rest/v1/stickers?owner_id=eq." + uid + "&label=eq." + urllib.parse.quote("ملصق تجريبي"), headers=auth_min, method="DELETE")
# الملصق بيتخزن بمسار تخزين (الشاشة بتوقّعه) — الـURL العام مش متاح للـbucket ده
s, d = req("/rest/v1/stickers", {
    "owner_id": uid, "label": "ملصق تجريبي", "image_path": (path if url else "seed://sticker"),
}, headers=auth)
print("SEED_STICKER ok=%s http=%s %s" % (str(s in (200, 201)).lower(), s, str(d)[:120]))

# ---------- منشور من سنة فاتت (لـ/on-this-day) ----------
last_year = time.strftime("%Y-%m-%dT%H:%M:%SZ", time.gmtime(time.time() - 365 * 24 * 3600))
req("/rest/v1/posts?author_id=eq." + uid + "&body=eq." + urllib.parse.quote("منشور من سنة فاتت"),
    headers=auth_min, method="DELETE")
s, d = req("/rest/v1/posts", {"author_id": uid, "body": "منشور من سنة فاتت"}, headers=auth)
pid = ""
if s in (200, 201):
    try:
        rows = json.loads(d)
        pid = (rows[0] if isinstance(rows, list) else rows).get("id", "")
    except Exception:
        pid = ""
if pid:
    s2, d2 = req("/rest/v1/posts?id=eq." + pid, {"created_at": last_year}, headers=auth, method="PATCH")
    print("SEED_MEMORY_POST ok=%s http=%s id=%s created_at=%s" % (str(s2 in (200, 204)).lower(), s2, pid, last_year))
else:
    print("SEED_MEMORY_POST ok=false http=%s %s" % (s, str(d)[:140]))

# ---------- تحقق: قراءة الراوتي اللي الشاشات بتقراها ----------
s, d = req("/rest/v1/stamps?select=id,name&owner_id=eq." + uid, headers=auth)
print("SEED_STAMP_READ n=%s" % (len(json.loads(d)) if s == 200 else "http_" + str(s)))
s, d = req("/rest/v1/stickers?select=id,label&owner_id=eq." + uid, headers=auth)
print("SEED_STICKER_READ n=%s" % (len(json.loads(d)) if s == 200 else "http_" + str(s)))
s, d = req("/rest/v1/rpc/wanas_memories", {"p_limit": 50}, headers=auth)
print("SEED_MEMORIES_READ n=%s" % (len(json.loads(d)) if s == 200 else "http_" + str(s)))

print("SEED_EXTRA_DONE")
