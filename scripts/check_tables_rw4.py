#!/usr/bin/env python3
"""الدفعة الرابعة (بنود ٣٣٤–٣٤٥) — جداول + دوال follow_user / rank_people / rank_posts.

الماركرز: RW_<TABLE>_READ / _CREATE / _READBACK / _DELETE / _OK=1
          FOLLOW_USER_OK / FOLLOW_SELF_REJECTED / FOLLOW_BLOCKED_REJECTED
          RANK_PEOPLE_OK / RANK_PEOPLE_CAP / RANK_POSTS_OK / RANK_POSTS_CAP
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
UID = None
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


def rpc(name, payload=None, token=None):
    return call("/rest/v1/rpc/" + name, "POST", payload or {}, token)


def msg(body):
    if isinstance(body, dict):
        return str(body.get("message") or body.get("code") or body)[:140]
    return str(body)[:140]


def rw(key, table, payload, read_path, delete_path, id_field="id"):
    st, rows = call(read_path)
    print("RW_%s_READ=%s" % (key, len(rows) if st == 200 and isinstance(rows, list) else "http_%d" % st))
    st, made = call("/rest/v1/" + table, "POST", payload)
    ok = st in (200, 201) and isinstance(made, list) and made
    print("RW_%s_CREATE=%s" % (key, "ok" if ok else "http_%d %s" % (st, msg(made))))
    if not ok:
        print("RW_%s_OK=0" % key)
        return None
    new_id = made[0].get(id_field)
    st, back = call(read_path + "&id=eq." + str(new_id))
    back_ok = st == 200 and isinstance(back, list) and len(back) == 1
    print("RW_%s_READBACK=%s" % (key, "ok" if back_ok else "http_%d" % st))
    if delete_path is None:
        print("RW_%s_DELETE=no_policy" % key)
        CLEANUP.append("%s:%s" % (table, new_id))
        print("RW_%s_OK=%d" % (key, 1 if back_ok else 0))
        return new_id
    st, _ = call(delete_path + "&id=eq." + str(new_id), "DELETE")
    st2, gone = call(read_path + "&id=eq." + str(new_id))
    deleted = st in (200, 204) and st2 == 200 and isinstance(gone, list) and not gone
    print("RW_%s_DELETE=%s" % (key, "ok" if deleted else "http_%d" % st))
    if not deleted:
        CLEANUP.append("%s:%s" % (table, new_id))
    print("RW_%s_OK=%d" % (key, 1 if (back_ok and deleted) else 0))
    return new_id


def main():
    global TOKEN, UID
    email, password = os.environ.get("QA_EMAIL"), os.environ.get("QA_PASSWORD")
    if not email or not password:
        print("RW4_NO_CREDS")
        return 0
    st, auth = call("/auth/v1/token?grant_type=password", "POST", {"email": email, "password": password})
    TOKEN = auth.get("access_token") if isinstance(auth, dict) else None
    UID = (auth.get("user") or {}).get("id") if isinstance(auth, dict) else None
    if not TOKEN or not UID:
        print("RW4_SIGNIN_FAILED http_%d" % st)
        return 0
    print("RW4_UID_OK=1")
    uid = UID

    st, authors = call("/rest/v1/posts?select=author_id,id&author_id=neq." + uid + "&limit=20")
    peer, foreign_post = None, None
    if st == 200 and isinstance(authors, list):
        for a in authors:
            cand = a.get("author_id")
            if not cand:
                continue
            st2, ok = call("/rest/v1/profiles?select=id&id=eq." + cand)
            if st2 == 200 and isinstance(ok, list) and ok:
                peer, foreign_post = cand, a.get("id")
                break
    st, mine = call("/rest/v1/posts", "POST", {"author_id": uid, "body": "ci-probe-343"}, TOKEN)
    my_post = mine[0]["id"] if st in (200, 201) and isinstance(mine, list) and mine else None
    if my_post:
        CLEANUP.append("posts:" + my_post)
    st, story = call("/rest/v1/stories", "POST",
                     {"user_id": uid, "media_type": "image", "kind": "story",
                      "media_url": "https://example.invalid/ci-probe-344.jpg"}, TOKEN)
    my_story = story[0]["id"] if st in (200, 201) and isinstance(story, list) and story else None
    if my_story:
        CLEANUP.append("stories:" + my_story)

    steps = [
        ("USER_STATE", "user_state", {"user_id": uid, "key": "ci_probe", "value": {"n": 1}},
         "/rest/v1/user_state?select=id&user_id=eq." + uid, "/rest/v1/user_state?select=id"),
        ("PRAYER_SETTINGS", "prayer_settings",
         {"user_id": uid, "enabled": True, "city": "Cairo", "method": "eg", "country": "EG"},
         "/rest/v1/prayer_settings?select=id&user_id=eq." + uid, "/rest/v1/prayer_settings?select=id"),
        ("PUSH_TOKENS", "push_tokens", {"user_id": uid, "token": "ci-probe-token", "platform": "android"},
         "/rest/v1/push_tokens?select=id&user_id=eq." + uid, "/rest/v1/push_tokens?select=id"),
    ]
    if peer:
        steps.append(("MUTED_USERS", "muted_users", {"muter_id": uid, "muted_user_id": peer},
                      "/rest/v1/muted_users?select=id&muter_id=eq." + uid, "/rest/v1/muted_users?select=id"))
    if foreign_post:
        steps.append(("HIDDEN_POSTS", "hidden_posts",
                      {"user_id": uid, "post_id": foreign_post, "reason": "ci-probe-341"},
                      "/rest/v1/hidden_posts?select=id&user_id=eq." + uid, "/rest/v1/hidden_posts?select=id"))
    # shares/story_views/story_comments: مفيش سياسة حذف للمستخدم، فالبند اتقفل بدليل ران 52023840010
    # وبقى قراءة-فقط عشان مايفضلش صف تجريبي كل ران.
    st, sh = call("/rest/v1/shares?select=id&user_id=eq." + uid)
    print("RW_SHARES_READ=%s" % (len(sh) if st == 200 and isinstance(sh, list) else "http_%d" % st))
    if my_story:
        st, sv = call("/rest/v1/story_views?select=id&viewer_id=eq." + uid)
        print("RW_STORY_VIEWS_READ=%s" % (len(sv) if st == 200 and isinstance(sv, list) else "http_%d" % st))
        steps.append(("STORY_REACTIONS", "story_reactions",
                      {"story_id": my_story, "story_kind": "home", "user_id": uid, "emoji": "❤️"},
                      "/rest/v1/story_reactions?select=id&user_id=eq." + uid,
                      "/rest/v1/story_reactions?select=id"))
        st, scm = call("/rest/v1/story_comments?select=id&user_id=eq." + uid)
        print("RW_STORY_COMMENTS_READ=%s" % (len(scm) if st == 200 and isinstance(scm, list) else "http_%d" % st))
    else:
        print("RW_STORY_VIEWS_READ=no_story")

    for key, table, payload, read_path, delete_path in steps:
        try:
            rw(key, table, payload, read_path, delete_path)
        except Exception as e:  # noqa: BLE001
            print("RW_%s_ERROR %s" % (key, e))

    # follow_user: متابعة → إلغاء → نفسك مرفوض → محجوب مرفوض
    if peer:
        st, res = rpc("follow_user", {"p_target": peer})
        st2, rel = call("/rest/v1/follows?select=id&follower_id=eq." + uid + "&followed_id=eq." + peer)
        followed = st == 200 and st2 == 200 and isinstance(rel, list) and len(rel) == 1
        print("FOLLOW_USER_OK=%s (%s)" % ("1" if followed else "0", msg(res)))
        if followed:
            rpc("follow_user", {"p_target": peer})
        st, res = rpc("follow_user", {"p_target": uid})
        print("FOLLOW_SELF_REJECTED=%s (http_%d %s)" % ("yes" if st not in (200, 201) and "bad_target" in msg(res) else "no", st, msg(res)))
        st, blk = call("/rest/v1/blocks", "POST", {"blocker_id": uid, "blocked_id": peer}, TOKEN)
        blk_id = blk[0]["id"] if st in (200, 201) and isinstance(blk, list) and blk else None
        st, res = rpc("follow_user", {"p_target": peer})
        print("FOLLOW_BLOCKED_REJECTED=%s (http_%d %s)" % ("yes" if st not in (200, 201) and "blocked" in msg(res) else "no", st, msg(res)))
        if blk_id:
            call("/rest/v1/blocks?id=eq." + blk_id, "DELETE")

    # rank_people / rank_posts: النتيجة + السقف
    st, rows = rpc("rank_people", {"p_limit": 5, "p_seed": 1})
    print("RANK_PEOPLE_OK=%s (rows=%s)" % ("1" if st == 200 and isinstance(rows, list) else "0 http_%d %s" % (st, msg(rows)), len(rows) if isinstance(rows, list) else "-"))
    st, rows = rpc("rank_people", {"p_limit": 500, "p_seed": 1})
    print("RANK_PEOPLE_CAP=%s (rows=%s max=50)" % ("ok" if st == 200 and isinstance(rows, list) and len(rows) <= 50 else "bad", len(rows) if isinstance(rows, list) else "-"))
    st, rows = rpc("rank_posts", {"p_surface": "feed", "p_limit": 5, "p_offset": 0, "p_seed": 1})
    print("RANK_POSTS_OK=%s (rows=%s)" % ("1" if st == 200 and isinstance(rows, list) else "0 http_%d %s" % (st, msg(rows)), len(rows) if isinstance(rows, list) else "-"))
    st, rows = rpc("rank_posts", {"p_surface": "feed", "p_limit": 500, "p_offset": 0, "p_seed": 1})
    print("RANK_POSTS_CAP=%s (rows=%s max=100)" % ("ok" if st == 200 and isinstance(rows, list) and len(rows) <= 100 else "bad", len(rows) if isinstance(rows, list) else "-"))

    for item in list(CLEANUP):
        table, rid = item.split(":", 1)
        st, _ = call("/rest/v1/%s?id=eq.%s" % (table, rid), "DELETE")
        st2, left = call("/rest/v1/%s?select=id&id=eq.%s" % (table, rid))
        gone = st in (200, 204) and st2 == 200 and isinstance(left, list) and not left
        print("RW4_CLEAN_%s=%s" % (table, "ok" if gone else "left"))
    print("RW4_CLEANUP=%s" % (",".join(CLEANUP) if CLEANUP else "none"))
    return 0


if __name__ == "__main__":
    sys.exit(main())
