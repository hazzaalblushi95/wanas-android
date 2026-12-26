#!/usr/bin/env python3
"""بند ٢٨٩ — هل المستخدم المسجّل (مش anon) بيقرا app_releases فعلًا؟
بيدخل بحساب QA ويقرا الجدول بنفس التوكن. المخرج ماركر واحد بيتقرا في اللوج."""
import json
import os
import sys
import urllib.error
import urllib.request

BASE = "https://jsahypfghttityckdkpu.supabase.co"
ANON = ("eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.eyJpc3MiOiJzdXBhYmFzZSIsInJlZiI6ImpzYWh5cGZnaHR0aXR5"
        "Y2tka3B1Iiwicm9sZSI6ImFub24iLCJpYXQiOjE3OTMwOTkxNjcsImV4cCI6MjEwODY3NTE2N30."
        "gtEkiOxG38KM0SKfzgvXEHRub77LoxkSGbFGsZCDHAU")


def post(path, payload, token=None):
    req = urllib.request.Request(
        BASE + path,
        data=json.dumps(payload).encode(),
        headers={
            "apikey": ANON,
            "Authorization": "Bearer " + (token or ANON),
            "Content-Type": "application/json",
        },
        method="POST",
    )
    with urllib.request.urlopen(req, timeout=30) as r:
        return json.loads(r.read().decode())


def get(path, token):
    req = urllib.request.Request(
        BASE + path,
        headers={"apikey": ANON, "Authorization": "Bearer " + token},
    )
    with urllib.request.urlopen(req, timeout=30) as r:
        return json.loads(r.read().decode())


def main():
    email = os.environ.get("QA_EMAIL")
    password = os.environ.get("QA_PASSWORD")
    if not email or not password:
        print("APP_RELEASES_NO_CREDS")
        return 0
    try:
        auth = post("/auth/v1/token?grant_type=password", {"email": email, "password": password})
        token = auth.get("access_token")
        if not token:
            print("APP_RELEASES_SIGNIN_FAILED")
            return 0
        rows = get("/rest/v1/app_releases?select=version,platform,mandatory,apk_url&order=created_at.desc&limit=20", token)
        native = [r for r in rows if str(r.get("platform") or "rn").lower() == "native"]
        print("APP_RELEASES_SIGNED_IN count=%d native=%d versions=%s"
              % (len(rows), len(native), ",".join(str(r.get("version")) for r in rows[:5]) or "-"))
        if not native:
            print("APP_RELEASES_NO_NATIVE_ROW")
        return 0
    except urllib.error.HTTPError as e:
        body = e.read().decode()[:200]
        print("APP_RELEASES_HTTP_%d %s" % (e.code, body.replace("\n", " ")))
        return 0
    except Exception as e:  # noqa: BLE001
        print("APP_RELEASES_ERROR %s" % e)
        return 0


if __name__ == "__main__":
    sys.exit(main())
