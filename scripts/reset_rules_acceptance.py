#!/usr/bin/env python3
"""بيصفّر `rules_accepted_at` من user_metadata بتاع حساب QA.

بند ٢٢٩: بوابة قواعد المجتمع بتظهر مرة واحدة بس، فالدليل عليها كان بيحصل مرة
واحدة. تصفير الحالة قبل كل ران بيخلي البوابة تظهر في كل ران والدليل يتكرر.
"""
import json, os, sys, urllib.error, urllib.request

BASE = "https://jsahypfghttityckdkpu.supabase.co"
ANON = os.environ.get("SUPABASE_ANON") or open(
    "app/src/main/java/app/wanas/data/Supabase.kt", encoding="utf8"
).read().split('SUPABASE_ANON = "')[1].split('"')[0]
if "--account" in sys.argv and "qa2" in sys.argv:
    EMAIL = os.environ.get("QA2_EMAIL", "")
    PASSWORD = os.environ.get("QA2_PASSWORD", "")
else:
    EMAIL = os.environ.get("QA_EMAIL", "")
    PASSWORD = os.environ.get("QA_PASSWORD", "")

if not EMAIL or not PASSWORD:
    print("RULES_RESET ok=skip (no credentials)")
    sys.exit(0)

body = json.dumps({"email": EMAIL, "password": PASSWORD}).encode()
req = urllib.request.Request(
    BASE + "/auth/v1/token?grant_type=password", data=body,
    headers={"apikey": ANON, "Content-Type": "application/json"},
)
try:
    with urllib.request.urlopen(req, timeout=45) as resp:
        tok = json.loads(resp.read().decode()).get("access_token") or ""
except urllib.error.HTTPError as e:
    print("RULES_RESET ok=false reason=login_http_%s" % e.code)
    sys.exit(0)

if not tok:
    print("RULES_RESET ok=false reason=no_token")
    sys.exit(0)

payload = json.dumps({"data": {"rules_accepted_at": None}}).encode()
req2 = urllib.request.Request(
    BASE + "/auth/v1/user", data=payload, method="PUT",
    headers={"apikey": ANON, "Authorization": "Bearer " + tok, "Content-Type": "application/json"},
)
try:
    with urllib.request.urlopen(req2, timeout=45) as resp:
        meta = json.loads(resp.read().decode()).get("user_metadata") or {}
    print("RULES_RESET ok=true rules_accepted_at=%s" % (meta.get("rules_accepted_at"),))
except urllib.error.HTTPError as e:
    print("RULES_RESET ok=false reason=update_http_%s" % e.code)
