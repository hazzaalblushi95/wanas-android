#!/usr/bin/env python3
"""بيسجّل قبول قواعد المجتمع لحساب QA قبل سويت الاختبارات.

البوابة (بند ٢٢٩) بتمنع الموجز لحد ما الحساب يقبل، فالاختبارات اللي بتستنى الموجز
كانت بتقع. الاختبارات مش بتقيس البوابة — البوابة ليها دليلها في جوب اللقطات.
"""
import json, os, sys, urllib.error, urllib.request
from datetime import datetime, timezone

BASE = "https://jsahypfghttityckdkpu.supabase.co"
ANON = os.environ.get("SUPABASE_ANON") or open(
    "app/src/main/java/app/wanas/data/Supabase.kt", encoding="utf8"
).read().split('SUPABASE_ANON = "')[1].split('"')[0]
EMAIL = os.environ.get("QA_EMAIL", "")
PASSWORD = os.environ.get("QA_PASSWORD", "")

if not EMAIL or not PASSWORD:
    print("RULES_ACCEPT ok=skip (no credentials)")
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
    print("RULES_ACCEPT ok=false reason=login_http_%s" % e.code)
    sys.exit(0)

if not tok:
    print("RULES_ACCEPT ok=false reason=no_token")
    sys.exit(0)

at = datetime.now(timezone.utc).isoformat().replace("+00:00", "Z")
payload = json.dumps({"data": {"rules_accepted_at": at}}).encode()
req2 = urllib.request.Request(
    BASE + "/auth/v1/user", data=payload, method="PUT",
    headers={"apikey": ANON, "Authorization": "Bearer " + tok, "Content-Type": "application/json"},
)
try:
    with urllib.request.urlopen(req2, timeout=45) as resp:
        meta = json.loads(resp.read().decode()).get("user_metadata") or {}
    print("RULES_ACCEPT ok=true rules_accepted_at=%s" % (meta.get("rules_accepted_at"),))
except urllib.error.HTTPError as e:
    print("RULES_ACCEPT ok=false reason=update_http_%s" % e.code)
