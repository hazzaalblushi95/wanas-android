#!/usr/bin/env python3
"""بند ٢٨٨ — يكمّل بروفايل حساب QA (بايو/مدينة/شغل) عشان لقطة البروفايل من رابط
تظهر حساب حقيقي مش صفحة فاضية. بيمس صف حساب QA نفسه بس (RLS بيسمح بتعديل صفك)."""
import json
import os
import sys
import urllib.error
import urllib.request

BASE = "https://jsahypfghttityckdkpu.supabase.co"
ANON = ("eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.eyJpc3MiOiJzdXBhYmFzZSIsInJlZiI6ImpzYWh5cGZnaHR0aXR5"
        "Y2tka3B1Iiwicm9sZSI6ImFub24iLCJpYXQiOjE3OTMwOTkxNjcsImV4cCI6MjEwODY3NTE2N30."
        "gtEkiOxG38KM0SKfzgvXEHRub77LoxkSGbFGsZCDHAU")


def call(path, method="GET", payload=None, token=None):
    data = json.dumps(payload).encode() if payload is not None else None
    req = urllib.request.Request(
        BASE + path,
        data=data,
        headers={
            "apikey": ANON,
            "Authorization": "Bearer " + (token or ANON),
            "Content-Type": "application/json",
            "Prefer": "return=representation",
        },
        method=method,
    )
    with urllib.request.urlopen(req, timeout=30) as r:
        body = r.read().decode()
        return json.loads(body) if body.strip() else []


def main():
    email = os.environ.get("QA_EMAIL")
    password = os.environ.get("QA_PASSWORD")
    if not email or not password:
        print("QA_PROFILE_NO_CREDS")
        return 0
    try:
        auth = call("/auth/v1/token?grant_type=password", "POST", {"email": email, "password": password})
        token = auth.get("access_token")
        uid = (auth.get("user") or {}).get("id")
        if not token or not uid:
            print("QA_PROFILE_SIGNIN_FAILED")
            return 0
        patch = {
            "bio": "حساب تجريبي لونس — بنجرّب عليه الميزات قبل ما تنزل.",
            "city": "الجيزة",
            "work": "ونس",
        }
        rows = call("/rest/v1/profiles?id=eq." + uid, "PATCH", patch, token)
        got = rows[0] if rows else {}
        print("QA_PROFILE_SEEDED bio=%s city=%s work=%s"
              % (bool(got.get("bio")), got.get("city"), got.get("work")))
        return 0
    except urllib.error.HTTPError as e:
        print("QA_PROFILE_HTTP_%d %s" % (e.code, e.read().decode()[:160].replace("\n", " ")))
        return 0
    except Exception as e:  # noqa: BLE001
        print("QA_PROFILE_ERROR %s" % e)
        return 0


if __name__ == "__main__":
    sys.exit(main())
