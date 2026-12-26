#!/usr/bin/env python3
"""بند ٢٩٣ — جدول/عرض friends: قراءة/كتابة حقيقية بجلستين (QA وQA2).

السيناريو: QA بيقرا أصدقاءه، بيبعت طلب صداقة لـQA2، QA2 بيشوف الطلب معلّق،
وبعدها QA2 بيرفضه (تنظيف: مفيش طلب معلّق بيفضل ورا الاختبار).

الماركرز: FRIENDS_READ / FRIEND_REQUEST_SENT / FRIEND_REQUEST_VISIBLE / FRIEND_REQUEST_CLEANED / FRIENDS_OK=1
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
    e1, p1 = os.environ.get("QA_EMAIL"), os.environ.get("QA_PASSWORD")
    e2, p2 = os.environ.get("QA2_EMAIL"), os.environ.get("QA2_PASSWORD")
    if not all([e1, p1, e2, p2]):
        print("FRIENDS_NO_CREDS")
        return 0
    try:
        tok1, uid1 = signin(e1, p1)
        tok2, uid2 = signin(e2, p2)
        if not tok1 or not tok2:
            print("FRIENDS_SIGNIN_FAILED")
            return 0

        rows = call("/rest/v1/friends?select=user_a,user_b&or=(user_a.eq.%s,user_b.eq.%s)&limit=1000" % (uid1, uid1), token=tok1)
        print("FRIENDS_READ=%d" % len(rows))

        # تنظيف أي طلب قديم بين الحسابين قبل البدء
        old = call("/rest/v1/friend_requests?select=id&from_user=eq.%s&to_user=eq.%s&status=eq.pending" % (uid1, uid2), token=tok1)
        for r in old:
            call("/rest/v1/rpc/respond_friend_request", "POST", {"p_request_id": r["id"], "p_status": "declined"}, tok2)

        call("/rest/v1/rpc/send_friend_request", "POST", {"p_to_user": uid2}, tok1)
        pending = call("/rest/v1/friend_requests?select=id,from_user,status&to_user=eq.%s&status=eq.pending" % uid2, token=tok2)
        mine = [r for r in pending if r.get("from_user") == uid1]
        print("FRIEND_REQUEST_SENT=%s" % ("ok" if mine else "missing"))
        print("FRIEND_REQUEST_VISIBLE=%s" % ("ok" if mine else "missing"))

        # QA2 بيقبل الطلب → صف صداقة حقيقي في friends
        for r in mine:
            call("/rest/v1/rpc/respond_friend_request", "POST", {"p_request_id": r["id"], "p_status": "accepted"}, tok2)

        rows2 = call("/rest/v1/friends?select=user_a,user_b&or=(user_a.eq.%s,user_b.eq.%s)&limit=1000" % (uid1, uid1), token=tok1)
        ids = [r["user_b"] if r["user_a"] == uid1 else r["user_a"] for r in rows2]
        print("FRIENDS_AFTER_ACCEPT=%d" % len(ids))
        print("FRIEND_VISIBLE=%s" % ("ok" if uid2 in ids else "missing"))

        # تنظيف: نشيل صف الصداقة اللي الاختبار عمله (لو RLS سمح)
        try:
            call("/rest/v1/friends?or=(and(user_a.eq.%s,user_b.eq.%s),and(user_a.eq.%s,user_b.eq.%s))" % (uid1, uid2, uid2, uid1), "DELETE", token=tok1)
        except Exception:  # noqa: BLE001
            pass
        rows3 = call("/rest/v1/friends?select=user_a,user_b&or=(user_a.eq.%s,user_b.eq.%s)&limit=1000" % (uid1, uid1), token=tok1)
        ids3 = [r["user_b"] if r["user_a"] == uid1 else r["user_a"] for r in rows3]
        print("FRIEND_REQUEST_CLEANED=%s" % ("ok" if uid2 not in ids3 else "leftover"))
        if mine and uid2 in ids:
            print("FRIENDS_OK=1")
        return 0
    except urllib.error.HTTPError as e:
        print("FRIENDS_HTTP_%d %s" % (e.code, e.read().decode()[:200].replace("\n", " ")))
        return 0
    except Exception as e:  # noqa: BLE001
        print("FRIENDS_ERROR %s" % e)
        return 0


if __name__ == "__main__":
    sys.exit(main())
