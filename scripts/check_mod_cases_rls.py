#!/usr/bin/env python3
"""فحص أمني لجدول mod_cases + محاولة إشراف مؤقتة لحساب QA (بأمر main).

بيطبع:
  MOD_CASES_RLS qa_total=… qa_own=… qa2_total=… qa2_own=… owner_only=true/false
  MOD_ADMIN_CLAIM result=…
  MOD_ADMIN_INSERT http=… created=…
  MOD_ADMIN_CLEANUP ok=… remaining=…

التنظيف بيشتغل في finally — يعني حتى لو حاجة وقعت في النص، صف الأدمن بيتشال ويتأكد إنه رجع صفر.
"""
import json, os, sys, urllib.request, urllib.error

BASE = "https://jsahypfghttityckdkpu.supabase.co"
ANON = os.environ.get("SUPABASE_ANON") or open(
    "app/src/main/java/app/wanas/data/Supabase.kt", encoding="utf8"
).read().split('SUPABASE_ANON = "')[1].split('"')[0]
QA_EMAIL = os.environ.get("QA_EMAIL", "")
QA_PASSWORD = os.environ.get("QA_PASSWORD", "")
QA2_EMAIL = os.environ.get("QA2_EMAIL", "")
QA2_PASSWORD = os.environ.get("QA2_PASSWORD", "")


def call(path, data=None, headers=None, method=None, timeout=60):
    hdrs = {"apikey": ANON, "Content-Type": "application/json"}
    hdrs.update(headers or {})
    body = json.dumps(data).encode() if data is not None else None
    req = urllib.request.Request(BASE + path, data=body, headers=hdrs,
                                 method=method or ("POST" if body else "GET"))
    try:
        with urllib.request.urlopen(req, timeout=timeout) as r:
            text = r.read().decode("utf8", "ignore")
            return r.status, (json.loads(text) if text.strip().startswith(("{", "[")) else text)
    except urllib.error.HTTPError as e:
        return e.code, e.read().decode("utf8", "ignore")


def login(email, password):
    if not email or not password:
        return None, None
    s, tok = call("/auth/v1/token?grant_type=password", {"email": email, "password": password})
    if s != 200 or not isinstance(tok, dict):
        return None, None
    return {"Authorization": "Bearer " + tok["access_token"]}, tok.get("user", {}).get("id")


if not QA_EMAIL or not QA_PASSWORD:
    print("SKIP: QA_EMAIL/QA_PASSWORD مش موجودين")
    sys.exit(0)

qa_auth, qa_uid = login(QA_EMAIL, QA_PASSWORD)
if not qa_auth:
    print("LOGIN_FAILED qa")
    sys.exit(1)
qa2_auth, qa2_uid = login(QA2_EMAIL, QA2_PASSWORD)

try:
    # ---------- ١) فحص RLS على mod_cases ----------
    s, cases = call("/rest/v1/mod_cases?select=id,author_id", headers=qa_auth)
    qa_total = len(cases) if isinstance(cases, list) else -1
    qa_own = sum(1 for c in cases if isinstance(c, dict) and c.get("author_id") == qa_uid) if isinstance(cases, list) else -1
    qa_authors = len({c.get("author_id") for c in cases if isinstance(c, dict)}) if isinstance(cases, list) else -1

    qa2_total = qa2_own = -1
    if qa2_auth:
        s2, cases2 = call("/rest/v1/mod_cases?select=id,author_id", headers=qa2_auth)
        if isinstance(cases2, list):
            qa2_total = len(cases2)
            qa2_own = sum(1 for c in cases2 if isinstance(c, dict) and c.get("author_id") == qa2_uid)
    owner_only = (qa_total == qa_own) and (qa2_total in (-1, qa2_own))
    print(
        "MOD_CASES_RLS qa_total=" + str(qa_total) + " qa_own=" + str(qa_own) +
        " qa_distinct_authors=" + str(qa_authors) +
        " qa2_total=" + str(qa2_total) + " qa2_own=" + str(qa2_own) +
        " owner_only=" + ("true" if owner_only else "false"),
    )

    # ---------- ٢) إشراف مؤقت لحساب QA ----------
    created = False
    s, out = call("/rest/v1/rpc/claim_moderation_owner", {}, headers=qa_auth)
    print("MOD_ADMIN_CLAIM http=" + str(s) + " result=" + str(out)[:120])

    s, out = call(
        "/rest/v1/admins", {"user_id": qa_uid, "role": "moderator"}, headers=qa_auth
    )
    if s in (200, 201):
        created = True
    print("MOD_ADMIN_INSERT http=" + str(s) + " created=" + str(created).lower() + " out=" + str(out)[:120])

    s, rows = call("/rest/v1/admins?select=user_id&user_id=eq." + str(qa_uid), headers=qa_auth)
    is_admin = isinstance(rows, list) and len(rows) > 0
    print("MOD_ADMIN_VISIBLE is_admin=" + str(is_admin).lower())
finally:
    # ---------- ٣) التنظيف (بيشتغل مهما حصل) ----------
    try:
        call("/rest/v1/admins?user_id=eq." + str(qa_uid), headers=qa_auth, method="DELETE")
    except Exception as e:  # noqa: BLE001
        print("MOD_ADMIN_DELETE_ERR " + str(e)[:120])
    s, rows = call("/rest/v1/admins?select=user_id&user_id=eq." + str(qa_uid), headers=qa_auth)
    remaining = len(rows) if isinstance(rows, list) else -1
    print("MOD_ADMIN_CLEANUP ok=" + ("true" if remaining == 0 else "false") + " remaining=" + str(remaining))
