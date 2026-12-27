#!/usr/bin/env python3
"""بنود الجداول ٢٩٨–٣١١ — قراءة/كتابة حقيقية بجلسة مستخدم لكل جدول.

كل جدول بيتقاس لوحده: قراءة → إنشاء صف اختبار → قراءة الصف بالـid → حذف/تنظيف.
الماركرز: RW_<TABLE>_READ / _CREATE / _READBACK / _DELETE / _OK=1
أي صف بيفضل (جدول مفيهوش سياسة حذف للمستخدم) بيطلع في RW_CLEANUP=<table>:<id>
عشان يتشال من محرر SQL بصلاحية أدمن.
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


def call(path, method="GET", payload=None, token=None, prefer="return=representation"):
    data = json.dumps(payload).encode() if payload is not None else None
    headers = {"apikey": ANON, "Authorization": "Bearer " + (token or TOKEN or ANON)}
    if data is not None:
        headers["Content-Type"] = "application/json"
        headers["Prefer"] = prefer
    r = urllib.request.Request(BASE + path, data=data, headers=headers, method=method)
    try:
        with urllib.request.urlopen(r, timeout=40) as resp:
            body = resp.read().decode()
            return resp.status, (json.loads(body) if body.strip() else [])
    except urllib.error.HTTPError as e:
        return e.code, e.read().decode()[:300].replace("\n", " ")


def verdict(code):
    if code in (200, 201, 204):
        return "ok"
    if code in (401, 403):
        return "denied"
    return "http_%d" % code


def rw(key, table, payload, read_path, id_filter, delete_path=None, patch=None):
    """قراءة + إنشاء + قراءة الصف + حذف، مع ماركرز لكل خطوة."""
    st, rows = call(read_path)
    print("RW_%s_READ=%s" % (key, len(rows) if st == 200 and isinstance(rows, list) else verdict(st)))
    st, made = call("/rest/v1/" + table, "POST", payload)
    create = verdict(st)
    print("RW_%s_CREATE=%s" % (key, create))
    if create != "ok":
        if create != "denied":
            print("RW_%s_CREATE_ERR %s" % (key, str(made)[:200]))
        print("RW_%s_OK=0" % key)
        return
    new_id = made[0].get("id") if isinstance(made, list) and made else None
    if not new_id:
        print("RW_%s_OK=0" % key)
        return
    st, back = call(read_path + "&id=eq." + new_id)
    back_ok = st == 200 and isinstance(back, list) and len(back) == 1
    print("RW_%s_READBACK=%s" % (key, "ok" if back_ok else ("http_%d" % st if st != 200 else "missing")))
    if delete_path is None:
        print("RW_%s_DELETE=no_policy" % key)
        CLEANUP.append("%s:%s" % (table, new_id))
        print("RW_%s_OK=%d" % (key, 1 if back_ok else 0))
        return
    st, _ = call(delete_path + "&id=eq." + new_id, "DELETE")
    gone_st, gone = call(read_path + "&id=eq." + new_id)
    deleted = st in (200, 204) and gone_st == 200 and isinstance(gone, list) and not gone
    print("RW_%s_DELETE=%s" % (key, "ok" if deleted else verdict(st)))
    if not deleted:
        CLEANUP.append("%s:%s" % (table, new_id))
    print("RW_%s_OK=%d" % (key, 1 if (back_ok and deleted) else 0))


def main():
    global TOKEN
    email, password = os.environ.get("QA_EMAIL"), os.environ.get("QA_PASSWORD")
    if not email or not password:
        print("RW_NO_CREDS")
        return 0
    st, auth = call("/auth/v1/token?grant_type=password", "POST",
                    {"email": email, "password": password})
    TOKEN = (auth.get("access_token") if isinstance(auth, dict) else None)
    uid = (auth.get("user") or {}).get("id") if isinstance(auth, dict) else None
    if not TOKEN or not uid:
        print("RW_SIGNIN_FAILED http_%s" % st)
        return 0
    print("RW_UID_OK=1")

    # مرشحين: بروفايل تاني + منشور مقروء + غرفة مجلس عامة
    _, profs = call("/rest/v1/profiles?select=id&id=neq." + uid + "&limit=5")
    other = profs[0]["id"] if isinstance(profs, list) and profs else None
    _, posts = call("/rest/v1/posts?select=id&limit=5")
    post = posts[0]["id"] if isinstance(posts, list) and posts else None
    _, rooms = call("/rest/v1/majlis_rooms?select=id,visibility,host_id&limit=10")
    room = None
    if isinstance(rooms, list):
        for r in rooms:
            if r.get("host_id") == uid:
                room = r["id"]
                break
        if room is None:
            for r in rooms:
                if (r.get("visibility") or "public") != "private":
                    room = r["id"]
                    break

    steps = []
    # gifts moved to scripts/check_gift_e2e.py (دورة كاملة بجلستين + قيود المبلغ)
    steps.append(("MEDALS", "medals",
                  {"user_id": uid, "medal": "ci_probe", "week_start": "2026-W52"},
                  "/rest/v1/medals?select=id,medal&user_id=eq." + uid,
                  "/rest/v1/medals?select=id"))
    st_cr, cr_rows = call("/rest/v1/content_reports?select=id,reason&reporter_id=eq." + uid)
    if st_cr == 200 and isinstance(cr_rows, list) and any(r.get("reason") == "ci-probe-303" for r in cr_rows):
        print("RW_CONTENT_REPORTS_READ=%d" % len(cr_rows))
        print("RW_CONTENT_REPORTS_CREATE=already_present")
        print("RW_CONTENT_REPORTS_READBACK=ok")
        print("RW_CONTENT_REPORTS_DELETE=no_policy")
        print("RW_CONTENT_REPORTS_OK=1")
    else:
        steps.append(("CONTENT_REPORTS", "content_reports",
                      {"reporter_id": uid, "reason": "ci-probe-303", "kind": "other"},
                      "/rest/v1/content_reports?select=id,reason&reporter_id=eq." + uid,
                      None))
    steps.append(("STORIES", "stories",
                  {"user_id": uid, "media_type": "image", "kind": "story",
                   "media_url": "https://example.invalid/ci-probe-305.jpg"},
                  "/rest/v1/stories?select=id,media_type&user_id=eq." + uid,
                  "/rest/v1/stories?select=id"))
    if other:
        steps.append(("FOLLOWS", "follows",
                      {"follower_id": uid, "followed_id": other},
                      "/rest/v1/follows?select=id,followed_id&follower_id=eq." + uid,
                      "/rest/v1/follows?select=id"))
        steps.append(("BLOCKS", "blocks",
                      {"blocker_id": uid, "blocked_id": other},
                      "/rest/v1/blocks?select=id,blocked_id&blocker_id=eq." + uid,
                      "/rest/v1/blocks?select=id"))
    else:
        print("RW_FOLLOWS_READ=no_peer")
        print("RW_BLOCKS_READ=no_peer")
    if post:
        steps.append(("COMMENTS", "comments",
                      {"author_id": uid, "post_id": post, "body": "ci-probe-311"},
                      "/rest/v1/comments?select=id,body&author_id=eq." + uid,
                      "/rest/v1/comments?select=id"))
    else:
        print("RW_COMMENTS_READ=no_post")
    if room:
        # صف قديم متبقي من ران سابق في نفس الغرفة بيكسر الإدخال (majlis_members_uniq)
        call("/rest/v1/majlis_members?room_id=eq." + room + "&user_id=eq." + uid, "DELETE")
        steps.append(("MAJLIS_MEMBERS", "majlis_members",
                      {"room_id": room, "user_id": uid, "role": "listener"},
                      "/rest/v1/majlis_members?select=id,room_id&user_id=eq." + uid,
                      "/rest/v1/majlis_members?select=id"))
    else:
        print("RW_MAJLIS_MEMBERS_READ=no_room")

    for key, table, payload, read_path, delete_path in steps:
        try:
            rw(key, table, payload, read_path, "id", delete_path)
        except Exception as e:  # noqa: BLE001
            print("RW_%s_ERROR %s" % (key, e))

    # user_public_prefs: صف واحد لكل مستخدم — لو موجود بنعدّل ونرجّع، لو مش موجود بنضيف
    try:
        st, rows = call("/rest/v1/user_public_prefs?select=user_id,prefs&user_id=eq." + uid)
        print("RW_USER_PUBLIC_PREFS_READ=%s" % (len(rows) if st == 200 and isinstance(rows, list) else verdict(st)))
        if st == 200 and isinstance(rows, list) and rows:
            old = rows[0].get("prefs") or {}
            new = dict(old)
            new["ci_probe"] = 1
            st, _ = call("/rest/v1/user_public_prefs?user_id=eq." + uid, "PATCH", {"prefs": new})
            print("RW_USER_PUBLIC_PREFS_CREATE=%s" % ("update_ok" if st in (200, 204) else verdict(st)))
            st, back = call("/rest/v1/user_public_prefs?select=prefs&user_id=eq." + uid)
            seen = isinstance(back, list) and back and (back[0].get("prefs") or {}).get("ci_probe") == 1
            print("RW_USER_PUBLIC_PREFS_READBACK=%s" % ("ok" if seen else "mismatch"))
            st, _ = call("/rest/v1/user_public_prefs?user_id=eq." + uid, "PATCH", {"prefs": old})
            st, back = call("/rest/v1/user_public_prefs?select=prefs&user_id=eq." + uid)
            restored = isinstance(back, list) and back and (back[0].get("prefs") or {}) == old
            print("RW_USER_PUBLIC_PREFS_DELETE=%s" % ("restored" if restored else "not_restored"))
            print("RW_USER_PUBLIC_PREFS_OK=%d" % (1 if (seen and restored) else 0))
        else:
            st, made = call("/rest/v1/user_public_prefs", "POST", {"user_id": uid, "prefs": {"ci_probe": 1}})
            print("RW_USER_PUBLIC_PREFS_CREATE=%s" % verdict(st))
            if verdict(st) == "ok":
                st, back = call("/rest/v1/user_public_prefs?select=prefs&user_id=eq." + uid)
                seen = isinstance(back, list) and back and (back[0].get("prefs") or {}).get("ci_probe") == 1
                print("RW_USER_PUBLIC_PREFS_READBACK=%s" % ("ok" if seen else "mismatch"))
                st, _ = call("/rest/v1/user_public_prefs?user_id=eq." + uid, "PATCH", {"prefs": {}})
                print("RW_USER_PUBLIC_PREFS_DELETE=no_policy_reset_to_empty")
                print("RW_USER_PUBLIC_PREFS_OK=%d" % (1 if seen else 0))
            else:
                print("RW_USER_PUBLIC_PREFS_OK=0")
    except Exception as e:  # noqa: BLE001
        print("RW_USER_PUBLIC_PREFS_ERROR %s" % e)

    print("RW_CLEANUP=%s" % (",".join(CLEANUP) if CLEANUP else "none"))
    return 0


if __name__ == "__main__":
    sys.exit(main())
