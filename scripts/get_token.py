#!/usr/bin/env python3
"""بيطبع access_token لحساب QA على سطر واحد — لاختبار رجوع الدخول (`wanas://auth-callback`)."""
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
    sys.exit(0)

body = json.dumps({"email": EMAIL, "password": PASSWORD}).encode()
r = urllib.request.Request(
    BASE + "/auth/v1/token?grant_type=password", data=body,
    headers={"apikey": ANON, "Content-Type": "application/json"},
)
try:
    with urllib.request.urlopen(r, timeout=45) as resp:
        j = json.loads(resp.read().decode())
    tok = j.get("access_token") or ""
    if tok:
        print(tok)
except urllib.error.HTTPError as e:
    print("", end="")
    sys.stderr.write("token http %s\n" % e.code)
