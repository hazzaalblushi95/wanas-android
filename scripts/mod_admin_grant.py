#!/usr/bin/env python3
"""يدّي حساب QA صلاحية إشراف مؤقتًا (صف واحد بس في admins) — بأمر main، ومحدود بالـQA.

بيطبع MOD_ADMIN_GRANT http=… ok=…
"""
import json, os, sys, urllib.request, urllib.error

BASE = "https://jsahypfghttityckdkpu.supabase.co"
ANON = os.environ.get("SUPABASE_ANON") or open(
    "app/src/main/java/app/wanas/data/Supabase.kt", encoding="utf8"
).read().split('SUPABASE_ANON = "')[1].split('"')[0]
EMAIL = os.environ.get("QA_EMAIL", "")
PASSWORD = os.environ.get("QA_PASSWORD", "")


def call(path, data=None, headers=None, method=None):
    hdrs = {"apikey": ANON, "Content-Type": "application/json"}
    hdrs.update(headers or {})
    body = json.dumps(data).encode() if data is not None else None
    req = urllib.request.Request(BASE + path, data=body, headers=hdrs,
                                 method=method or ("POST" if body else "GET"))
    try:
        with urllib.request.urlopen(req, timeout=60) as r:
            t = r.read().decode("utf8", "ignore")
            return r.status, (json.loads(t) if t.strip().startswith(("{", "[")) else t)
    except urllib.error.HTTPError as e:
        return e.code, e.read().decode("utf8", "ignore")


if not EMAIL or not PASSWORD:
    print("SKIP: QA_EMAIL/QA_PASSWORD مش موجودين")
    sys.exit(0)

def sign_in():
    # 504 من بوابة Supabase = الخدمة مش متاحة دلوقتي مش بيانات غلط. بنعيد 3 مرات.
    for attempt in range(1, 4):
        st, out = call("/auth/v1/token?grant_type=password", {"email": EMAIL, "password": PASSWORD})
        if st == 200 and isinstance(out, dict):
            return st, out
        print("GRANT_SIGNIN_ATTEMPT attempt=" + str(attempt) + " http=" + str(st))
        if st in (400, 401):
            return st, out
        if attempt < 3:
            import time
            time.sleep(15)
    return st, out


s, tok = sign_in()
if s != 200 or not isinstance(tok, dict):
    print("LOGIN_FAILED", s)
    sys.exit(1)
auth = {"Authorization": "Bearer " + tok["access_token"]}
uid = tok.get("user", {}).get("id")

s, out = call("/rest/v1/admins", {"user_id": uid, "role": "moderator"}, headers=auth)
ok = s in (200, 201)
print("MOD_ADMIN_GRANT http=" + str(s) + " ok=" + str(ok).lower() + " out=" + str(out)[:160])
if ok:
    # علامة للخطوة اللي بعدها: الصف اتكتب فعلًا، فالسحب لازم يتأكد إنه راح
    open("/tmp/qa_admin_granted", "w").write("1")
if not ok:
    # مفيش صلاحية إدخال من العميل — بنكمّل من غير إشراف ونقولها بصراحة
    sys.exit(0)
