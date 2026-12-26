#!/usr/bin/env python3
"""بند ٢٨٢: البوست اللي اترفع في الخلفية لازم يكون محفوظ **مرة واحدة** بالنص بتاعه."""
import os, sys, json, urllib.request, urllib.parse, urllib.error

BASE = "https://jsahypfghttityckdkpu.supabase.co"
ANON = os.environ.get("SUPABASE_ANON") or open("app/src/main/java/app/wanas/data/Supabase.kt", encoding="utf8").read().split('SUPABASE_ANON = "')[1].split('"')[0]
EMAIL = os.environ.get("QA_EMAIL", "")
PASSWORD = os.environ.get("QA_PASSWORD", "")
BODY = sys.argv[1] if len(sys.argv) > 1 else ""

if not BODY:
    print("POST_ONCE_SKIP no body")
    sys.exit(0)


def call(path, data=None, headers=None):
    h = {"apikey": ANON, "Content-Type": "application/json"}
    h.update(headers or {})
    body = json.dumps(data).encode() if data is not None else None
    req = urllib.request.Request(BASE + path, data=body, headers=h, method="POST" if body else "GET")
    try:
        with urllib.request.urlopen(req, timeout=60) as r:
            return r.status, json.loads(r.read().decode("utf8", "ignore") or "{}")
    except urllib.error.HTTPError as e:
        return e.code, e.read().decode("utf8", "ignore")


s, d = call("/auth/v1/token?grant_type=password", {"email": EMAIL, "password": PASSWORD})
if s != 200:
    print("POST_ONCE_LOGIN_FAILED", s, str(d)[:160])
    sys.exit(1)
token = d["access_token"]
uid = d["user"]["id"]
q = urllib.parse.quote(BODY, safe="")
s, rows = call(
    "/rest/v1/posts?select=id,created_at,media,media_url&author_id=eq." + uid + "&body=eq." + q,
    headers={"Authorization": "Bearer " + token},
)
if s != 200 or not isinstance(rows, list):
    print("POST_ONCE_READ_FAILED", s, str(rows)[:160])
    sys.exit(1)
print("POST_COUNT=" + str(len(rows)) + " body=" + repr(BODY)[:60])
for r in rows:
    print("POST_ROW", r.get("id"), r.get("created_at"), "media_url=" + str(r.get("media_url"))[:60])
sys.exit(0 if len(rows) == 1 else 1)
