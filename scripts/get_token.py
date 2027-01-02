#!/usr/bin/env python3
"""بيطبع access_token لحساب QA على سطر واحد — لاختبار رجوع الدخول (`wanas://auth-callback`)."""
import json, os, sys, urllib.error, urllib.request
import ci_auth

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

_st, j = ci_auth.sign_in(EMAIL, PASSWORD, timeout=45)
tok = (j.get("access_token") or "") if isinstance(j, dict) else ""
if tok:
    print(tok)
elif _st != 200:
    print("", end="")
    sys.stderr.write("token http %s\n" % _st)
