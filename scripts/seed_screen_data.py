#!/usr/bin/env python3
"""بذرة بيانات لفحص نزاهة الشاشات: منشور بيشير لـQA (شاشة الإشارات) وصداقة QA2↔QA (شاشة الناس).

الاستخدام:
  python3 scripts/seed_screen_data.py          # بينشئ
  python3 scripts/seed_screen_data.py --cleanup # بيشيل

الماركرز: SCREEN_SEED_TAG=ok|exists|failed · SCREEN_SEED_FRIEND=ok|exists|failed · SCREEN_SEED_CLEAN=ok
"""
import json
import os
import sys
import urllib.error
import urllib.parse
import urllib.request

BASE = "https://jsahypfghttityckdkpu.supabase.co"
ANON = ("eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.eyJpc3MiOiJzdXBhYmFzZSIsInJlZiI6ImpzYWh5cGZnaHR0aXR5"
        "Y2tka3B1Iiwicm9sZSI6ImFub24iLCJpYXQiOjE3OTMwOTkxNjcsImV4cCI6MjEwODY3NTE2N30."
        "gtEkiOxG38KM0SKfzgvXEHRub77LoxkSGbFGsZCDHAU")
TAG_BODY = "تجربة الإشارات لفحص الشاشات — سطر تجريبي"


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


def signin(email, password):
    auth = call("/auth/v1/token?grant_type=password", "POST", {"email": email, "password": password})
    return auth.get("access_token"), (auth.get("user") or {}).get("id")


def main():
    cleanup = "--cleanup" in sys.argv
    e1, p1 = os.environ.get("QA_EMAIL"), os.environ.get("QA_PASSWORD")
    e2, p2 = os.environ.get("QA2_EMAIL"), os.environ.get("QA2_PASSWORD")
    if not all([e1, p1, e2, p2]):
        print("SCREEN_SEED_NO_CREDS")
        return 0
    try:
        tok1, uid1 = signin(e1, p1)
        tok2, uid2 = signin(e2, p2)
        if not tok1 or not tok2:
            print("SCREEN_SEED_SIGNIN_FAILED")
            return 0
        prof = call("/rest/v1/profiles?id=eq.%s&select=username" % uid1, token=tok1)
        handle = (prof[0].get("username") or "") if prof else ""
        if not handle:
            print("SCREEN_SEED_NO_HANDLE")
            return 0
        body = "@" + handle + " " + TAG_BODY

        if cleanup:
            call("/rest/v1/posts?author_id=eq.%s&body=eq.%s" % (uid2, urllib.parse.quote(body)), "DELETE", token=tok2)
            try:
                call("/rest/v1/friends?or=(and(user_a.eq.%s,user_b.eq.%s),and(user_a.eq.%s,user_b.eq.%s))"
                     % (uid1, uid2, uid2, uid1), "DELETE", token=tok1)
            except Exception:  # noqa: BLE001
                pass
            print("SCREEN_SEED_CLEAN=ok")
            return 0

        # ١) منشور من QA2 بيشير لـQA
        existing = call("/rest/v1/posts?author_id=eq.%s&body=eq.%s&select=id&limit=1"
                        % (uid2, urllib.parse.quote(body)), token=tok2)
        if existing:
            print("SCREEN_SEED_TAG=exists")
        else:
            call("/rest/v1/posts", "POST", {"author_id": uid2, "body": body}, token=tok2)
            print("SCREEN_SEED_TAG=ok")

        # ٢) صداقة QA2 ↔ QA (شاشة «الناس» بتقرا friendIds)
        fr = call("/rest/v1/friends?select=user_a,user_b&or=(user_a.eq.%s,user_b.eq.%s)&limit=1000" % (uid1, uid1), token=tok1)
        ids = [r["user_b"] if r["user_a"] == uid1 else r["user_a"] for r in fr]
        if uid2 in ids:
            print("SCREEN_SEED_FRIEND=exists")
            return 0
        old = call("/rest/v1/friend_requests?select=id&from_user=eq.%s&to_user=eq.%s&status=eq.pending" % (uid2, uid1), token=tok2)
        if not old:
            call("/rest/v1/rpc/send_friend_request", "POST", {"p_to_user": uid1}, tok2)
            old = call("/rest/v1/friend_requests?select=id&from_user=eq.%s&to_user=eq.%s&status=eq.pending" % (uid2, uid1), token=tok2)
        for r in old:
            call("/rest/v1/rpc/respond_friend_request", "POST", {"p_request_id": r["id"], "p_status": "accepted"}, tok1)
        fr2 = call("/rest/v1/friends?select=user_a,user_b&or=(user_a.eq.%s,user_b.eq.%s)&limit=1000" % (uid1, uid1), token=tok1)
        ids2 = [r["user_b"] if r["user_a"] == uid1 else r["user_a"] for r in fr2]
        print("SCREEN_SEED_FRIEND=%s" % ("ok" if uid2 in ids2 else "failed"))
        return 0
    except urllib.error.HTTPError as e:
        print("SCREEN_SEED_HTTP_%d %s" % (e.code, e.read().decode()[:160].replace("\n", " ")))
        return 0
    except Exception as e:  # noqa: BLE001
        print("SCREEN_SEED_ERROR %s" % e)
        return 0


if __name__ == "__main__":
    sys.exit(main())
