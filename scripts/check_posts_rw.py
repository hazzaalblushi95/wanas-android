#!/usr/bin/env python3
"""بند ٢٩٦ — posts: قراءة/كتابة/حذف حقيقي بجلسة مستخدم.

السيناريو: QA بيقرا آخر المنشورات → بيكتب منشور اختبار → بيقراه بالـid → بيمسحه.
الماركرز: POSTS_READ / POST_CREATE / POST_READBACK / POST_DELETE / POSTS_OK=1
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


def call(path, method="GET", payload=None, token=None):
    data = json.dumps(payload).encode() if payload is not None else None
    headers = {"apikey": ANON, "Authorization": "Bearer " + (token or ANON)}
    if data is not None:
        headers["Content-Type"] = "application/json"
        headers["Prefer"] = "return=representation"
    r = urllib.request.Request(BASE + path, data=data, headers=headers, method=method)
    with urllib.request.urlopen(r, timeout=40) as resp:
        body = resp.read().decode()
        return resp.status, (json.loads(body) if body.strip() else [])


def main():
    email, password = os.environ.get("QA_EMAIL"), os.environ.get("QA_PASSWORD")
    if not email or not password:
        print("POSTS_NO_CREDS")
        return 0
    try:
        _, auth = call("/auth/v1/token?grant_type=password", "POST",
                       {"email": email, "password": password})
        token = auth.get("access_token")
        uid = (auth.get("user") or {}).get("id")
        if not token:
            print("POSTS_SIGNIN_FAILED")
            return 0

        _, rows = call("/rest/v1/posts?select=id&order=created_at.desc&limit=50", token=token)
        print("POSTS_READ=%d" % len(rows))

        probe = "probe 296 " + str(os.getpid())
        st, made = call("/rest/v1/posts", "POST", {"author_id": uid, "body": probe}, token)
        new_id = (made[0].get("id") if isinstance(made, list) and made else None)
        print("POST_CREATE=%s" % ("ok" if st in (200, 201) and new_id else "http_%d" % st))
        if not new_id:
            return 0

        _, back = call("/rest/v1/posts?select=id,body&id=eq." + new_id, token=token)
        print("POST_READBACK=%s" % ("ok" if back and back[0].get("body") == probe else "mismatch"))

        st, _ = call("/rest/v1/posts?id=eq." + new_id, "DELETE", token=token)
        _, gone = call("/rest/v1/posts?select=id&id=eq." + new_id, token=token)
        print("POST_DELETE=%s" % ("ok" if st in (200, 204) and not gone else "leftover"))
        if st in (200, 204) and not gone:
            print("POSTS_OK=1")
        return 0
    except urllib.error.HTTPError as e:
        print("POSTS_HTTP_%d %s" % (e.code, e.read().decode()[:200].replace("\n", " ")))
        return 0
    except Exception as e:  # noqa: BLE001
        print("POSTS_ERROR %s" % e)
        return 0


if __name__ == "__main__":
    sys.exit(main())
