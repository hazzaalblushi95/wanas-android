#!/usr/bin/env python3
"""بند ٢٩٢ — جدول/عرض profiles: قراءة/كتابة حقيقية بجلسة مستخدم.

بيتأكد إن:
- كل الأعمدة اللي شاشات التطبيق النيتيف بتقراها موجودة فعلًا في الجدول.
- القراءة شغالة، والكتابة (PATCH) شغالة، والقيمة بترجع زي ما اتكتبت، وبعدها بترجع لأصلها.

الماركرز: PROFILE_COLUMNS / PROFILE_MISSING / PROFILE_READ / PROFILE_WRITE / PROFILE_RESTORED / PROFILES_OK=1
"""
import json
import os
import sys
import urllib.error
import urllib.request

BASE = "https://jsahypfghttityckdkpu.supabase.co"
ANON = ("eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.eyJpc3MiOiJzdXBhYmFzZSIsInJlZiI6ImpzYWh5cGZnaHR0aXR5"
        "Y2tka3B1Iiwicm9sZSI6ImFub24iLCJpYXQiOjE3OTMwOTkxNjcsImV4cCI6MjEwODY3NTE2N30."
        "gtEkiOxG38KM0SKfzgvXEHRub77LoxkSGbFGsZCDHAU")

# الأعمدة اللي التطبيق النيتيف بيقراها/بيكتبها فعلًا
USED = [
    "id", "display_name", "username", "avatar_url", "cover_url", "bio", "link_url",
    "city", "work", "education", "social_status", "is_verified", "verification_tone",
    "updated_at",
]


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
        print("PROFILES_NO_CREDS")
        return 0
    try:
        auth = call("/auth/v1/token?grant_type=password", "POST", {"email": email, "password": password})
        token = auth.get("access_token")
        uid = (auth.get("user") or {}).get("id")
        if not token or not uid:
            print("PROFILES_SIGNIN_FAILED")
            return 0

        rows = call("/rest/v1/profiles?select=*&id=eq." + uid, token=token)
        if not rows:
            print("PROFILE_READ=missing_row")
            return 0
        row = rows[0]
        cols = sorted(row.keys())
        print("PROFILE_COLUMNS=%d" % len(cols))
        missing = [c for c in USED if c not in row]
        print("PROFILE_MISSING=%s" % (",".join(missing) if missing else "none"))
        print("PROFILE_READ=ok")

        original = row.get("bio")
        probe = "probe 292 " + str(abs(hash(uid)) % 10000)
        call("/rest/v1/profiles?id=eq." + uid, "PATCH", {"bio": probe}, token)
        back = call("/rest/v1/profiles?select=bio&id=eq." + uid, token=token)
        written = (back[0].get("bio") if back else None)
        print("PROFILE_WRITE=%s" % ("ok" if written == probe else "mismatch:%r" % written))

        call("/rest/v1/profiles?id=eq." + uid, "PATCH", {"bio": original}, token)
        restored = call("/rest/v1/profiles?select=bio&id=eq." + uid, token=token)
        got = (restored[0].get("bio") if restored else None)
        print("PROFILE_RESTORED=%s" % ("ok" if got == original else "mismatch:%r" % got))
        if written == probe and got == original and not missing:
            print("PROFILES_OK=1")
        return 0
    except urllib.error.HTTPError as e:
        print("PROFILES_HTTP_%d %s" % (e.code, e.read().decode()[:200].replace("\n", " ")))
        return 0
    except Exception as e:  # noqa: BLE001
        print("PROFILES_ERROR %s" % e)
        return 0


if __name__ == "__main__":
    sys.exit(main())
