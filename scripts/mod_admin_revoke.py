#!/usr/bin/env python3
"""يتأكد إن صف الإشراف المؤقت لحساب QA اتشال. بيشتغل دايماً (حتى لو السويت وقع).

مهم: RLS على جدول admins بيمنع DELETE من العميل — الطلب بيرجع 204 من غير ما يمسح حاجة.
فالسكربت بيمسح ويقرا النتيجة، ولو الصف لسه موجود بيطبع تحذير واضح (::warning::) بإن
الإزالة لازم تتعمل من SQL Editor بصلاحية owner (scripts/sql/qa_temp_admin.sql).
مش بيخرج بفشل عشان مايلوّنش الران، بس العلامة بتفضل ظاهرة في اللوج.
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
    for attempt in range(1, 4):
        st, out = call("/auth/v1/token?grant_type=password", {"email": EMAIL, "password": PASSWORD})
        if st == 200 and isinstance(out, dict):
            return st, out
        print("REVOKE_SIGNIN_ATTEMPT attempt=" + str(attempt) + " http=" + str(st))
        if st in (400, 401):
            return st, out
        if attempt < 3:
            import time
            time.sleep(15)
    return st, out


s, tok = sign_in()
if s != 200 or not isinstance(tok, dict):
    print("REVOKE_LOGIN_FAILED", s)
    # لو مفيش صف اتكتب في الران ده (خطوة المنح رجعت 403 أو وقعت قبل الإدخال)
    # مفيش حاجة نسحبها، والفشل هنا مش فشل نظافة.
    if not os.path.exists("/tmp/qa_admin_granted"):
        print("MOD_ADMIN_CLEANUP skipped=1 reason=no_grant_this_run")
        sys.exit(0)
    sys.exit(1)
auth = {"Authorization": "Bearer " + tok["access_token"]}
uid = tok.get("user", {}).get("id")

s, out = call("/rest/v1/admins?user_id=eq." + str(uid), headers=auth, method="DELETE")
print("MOD_ADMIN_REVOKE http=" + str(s))
s, rows = call("/rest/v1/admins?select=user_id&user_id=eq." + str(uid), headers=auth)
remaining = len(rows) if isinstance(rows, list) else -1
print("MOD_ADMIN_CLEANUP ok=" + ("true" if remaining == 0 else "false") + " remaining=" + str(remaining))
if remaining != 0:
    print("MOD_ADMIN_CLEANUP_FAILED — صف الإشراف لسه موجود، لازم يتشال")
    print("::warning title=QA admin row still present::RLS on admins blocks client DELETE; remove it in the SQL editor (scripts/sql/qa_temp_admin.sql)")
