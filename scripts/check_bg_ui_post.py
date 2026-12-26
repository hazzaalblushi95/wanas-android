#!/usr/bin/env python3
"""هل وصل بوست فيديو من الواجهة في آخر ١٥ دقيقة؟"""
import json, os, sys, time, urllib.request, urllib.error

BASE = "https://jsahypfghttityckdkpu.supabase.co"
ANON = os.environ.get("SUPABASE_ANON") or open("app/src/main/java/app/wanas/data/Supabase.kt", encoding="utf8").read().split('SUPABASE_ANON = "')[1].split('"')[0]
EMAIL = os.environ.get("QA_EMAIL", "")
PASSWORD = os.environ.get("QA_PASSWORD", "")
# لازم وقت بداية المحاولة: «آخر ١٥ دقيقة» كان بيلقط بوستات قديمة من رانات فاتت
SINCE = sys.argv[1] if len(sys.argv) > 1 else ""


def req(path, data=None, headers=None):
    h = {"apikey": ANON, "Content-Type": "application/json"}
    h.update(headers or {})
    body = json.dumps(data).encode() if data is not None else None
    r = urllib.request.Request(BASE + path, data=body, headers=h, method="POST" if body else "GET")
    try:
        with urllib.request.urlopen(r, timeout=60) as resp:
            return resp.status, json.loads(resp.read().decode("utf8", "ignore") or "{}")
    except urllib.error.HTTPError as e:
        return e.code, e.read().decode("utf8", "ignore")


s, d = req("/auth/v1/token?grant_type=password", {"email": EMAIL, "password": PASSWORD})
if s != 200:
    print("BG_UI_LOGIN_FAILED", s, str(d)[:120])
    sys.exit(1)
tok, uid = d["access_token"], d["user"]["id"]
since = SINCE or time.strftime("%Y-%m-%dT%H:%M:%SZ", time.gmtime(time.time() - 15 * 60))
s, rows = req(
    "/rest/v1/posts?select=id,created_at,media_type&author_id=eq." + uid
    + "&media_type=eq.video&created_at=gte." + since + "&order=created_at.desc&limit=5",
    headers={"Authorization": "Bearer " + tok},
)
if s != 200 or not isinstance(rows, list):
    print("BG_UI_READ_FAILED", s, str(rows)[:120])
    sys.exit(1)
print("BG_UI_POST_COUNT=" + str(len(rows)))
for r in rows:
    print("BG_UI_POST", r.get("id"), r.get("created_at"))
sys.exit(0)
