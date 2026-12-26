#!/usr/bin/env python3
"""دفعة الجداول التانية (بنود ٣١٣ · ٣١٧ · ٣١٩ · ٣٢١ · ٣٢٢) — قراءة/كتابة/حذف بجلسة مستخدم.

الماركرز: RW_<TABLE>_READ / _CREATE / _READBACK / _DELETE / _OK=1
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

TOKEN = None
CLEANUP = []


def call(path, method="GET", payload=None, token=None):
    data = json.dumps(payload).encode() if payload is not None else None
    headers = {"apikey": ANON, "Authorization": "Bearer " + (token or TOKEN or ANON)}
    if data is not None:
        headers["Content-Type"] = "application/json"
        headers["Prefer"] = "return=representation"
    r = urllib.request.Request(BASE + path, data=data, headers=headers, method=method)
    try:
        with urllib.request.urlopen(r, timeout=40) as resp:
            body = resp.read().decode()
            return resp.status, (json.loads(body) if body.strip() else [])
    except urllib.error.HTTPError as e:
        raw = e.read().decode()
        try:
            return e.code, json.loads(raw)
        except Exception:  # noqa: BLE001
            return e.code, {"raw": raw[:200]}


def rw(key, table, payload, read_path, delete_path):
    st, rows = call(read_path)
    print("RW_%s_READ=%s" % (key, len(rows) if st == 200 and isinstance(rows, list) else "http_%d" % st))
    st, made = call("/rest/v1/" + table, "POST", payload)
    ok = st in (200, 201) and isinstance(made, list) and made
    print("RW_%s_CREATE=%s" % (key, "ok" if ok else "http_%d %s" % (st, str(made)[:160])))
    if not ok:
        print("RW_%s_OK=0" % key)
        return
    new_id = made[0].get("id")
    st, back = call(read_path + "&id=eq." + str(new_id))
    back_ok = st == 200 and isinstance(back, list) and len(back) == 1
    print("RW_%s_READBACK=%s" % (key, "ok" if back_ok else "http_%d" % st))
    st, _ = call(delete_path + "&id=eq." + str(new_id), "DELETE")
    st2, gone = call(read_path + "&id=eq." + str(new_id))
    deleted = st in (200, 204) and st2 == 200 and isinstance(gone, list) and not gone
    print("RW_%s_DELETE=%s" % (key, "ok" if deleted else "http_%d" % st))
    if not deleted:
        CLEANUP.append("%s:%s" % (table, new_id))
    print("RW_%s_OK=%d" % (key, 1 if (back_ok and deleted) else 0))


def main():
    global TOKEN
    email, password = os.environ.get("QA_EMAIL"), os.environ.get("QA_PASSWORD")
    if not email or not password:
        print("RW2_NO_CREDS")
        return 0
    st, auth = call("/auth/v1/token?grant_type=password", "POST", {"email": email, "password": password})
    TOKEN = auth.get("access_token") if isinstance(auth, dict) else None
    uid = (auth.get("user") or {}).get("id") if isinstance(auth, dict) else None
    if not TOKEN or not uid:
        print("RW2_SIGNIN_FAILED http_%d" % st)
        return 0
    print("RW2_UID_OK=1")

    st, posts = call("/rest/v1/posts?select=id&limit=1")
    post = posts[0]["id"] if st == 200 and isinstance(posts, list) and posts else None
    # المستقبل لازم يكون مستخدم حقيقي (عنده صف في auth.users) — نختاره من كتّاب المنشورات
    peer = None
    st, authors = call("/rest/v1/posts?select=author_id&author_id=neq." + uid + "&limit=20")
    if st == 200 and isinstance(authors, list):
        for a in authors:
            cand = a.get("author_id")
            if not cand:
                continue
            st2, ok = call("/rest/v1/profiles?select=id&id=eq." + cand)
            if st2 == 200 and isinstance(ok, list) and ok:
                peer = cand
                break

    steps = [
        ("SAVES", "saves", {"user_id": uid, "post_id": post, "kind": "save"},
         "/rest/v1/saves?select=id,kind&user_id=eq." + uid, "/rest/v1/saves?select=id"),
        ("DIALECT_PREFS", "dialect_prefs",
         {"user_id": uid, "preferred_dialect": "masri", "auto_translate": "on"},
         "/rest/v1/dialect_prefs?select=id,preferred_dialect&user_id=eq." + uid, "/rest/v1/dialect_prefs?select=id"),
        ("MEMORY_CAPSULES", "memory_capsules",
         {"owner_id": uid, "title": "ci probe capsule", "body": "ci-probe-321", "audience": "private"},
         "/rest/v1/memory_capsules?select=id,title&owner_id=eq." + uid, "/rest/v1/memory_capsules?select=id"),
        ("MORNING_ANSWERS", "morning_answers",
         {"user_id": uid, "body": "ci-probe-322"},
         "/rest/v1/morning_answers?select=id,body&user_id=eq." + uid, "/rest/v1/morning_answers?select=id"),
    ]
    if peer:
        steps.insert(1, ("DIRECT_MESSAGES", "direct_messages",
                         {"sender_id": uid, "recipient_id": peer, "body": "ci-probe-317"},
                         "/rest/v1/direct_messages?select=id,body&sender_id=eq." + uid,
                         "/rest/v1/direct_messages?select=id"))
    else:
        print("RW_DIRECT_MESSAGES_READ=no_peer")

    for key, table, payload, read_path, delete_path in steps:
        try:
            rw(key, table, payload, read_path, delete_path)
        except Exception as e:  # noqa: BLE001
            print("RW_%s_ERROR %s" % (key, e))

    print("RW2_CLEANUP=%s" % (",".join(CLEANUP) if CLEANUP else "none"))
    return 0


if __name__ == "__main__":
    sys.exit(main())
