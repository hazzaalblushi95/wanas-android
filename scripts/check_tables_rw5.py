#!/usr/bin/env python3
"""الدفعة الخامسة (بنود ٣٤٦–٣٦١) — جداول + دوال المجلس + delete_my_story + send_test_push.

الماركرز: RW_<TABLE>_* · DELETE_MY_STORY_OK / _FOREIGN_REJECTED ·
          MAJLIS_JOIN_OK · MAJLIS_ASK_OK · MAJLIS_FINISH_OK · MAJLIS_POLL_CREATE_OK ·
          MAJLIS_POLL_VOTE_OK · MAJLIS_POLL_LIST_OK · MAJLIS_POLL_CLOSE_OK ·
          MAJLIS_REQUESTS_LIST_OK · MAJLIS_DECIDE_OK · MAJLIS_INVITE_OK · MAJLIS_LEAVE_OK ·
          SEND_TEST_PUSH_OK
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
        print("RW5_NO_CREDS")
        return 0
    st, auth = call("/auth/v1/token?grant_type=password", "POST", {"email": email, "password": password})
    TOKEN = auth.get("access_token") if isinstance(auth, dict) else None
    UID = (auth.get("user") or {}).get("id") if isinstance(auth, dict) else None
    if not TOKEN or not UID:
        print("RW5_SIGNIN_FAILED http_%d" % st)
        return 0
    print("RW5_UID_OK=1")
    uid = UID

    # مرشح حقيقي (عضو حقيقي في auth.users)
    st, authors = call("/rest/v1/posts?select=author_id&author_id=neq." + uid + "&limit=20")
    peer = None
    if st == 200 and isinstance(authors, list):
        for a in authors:
            cand = a.get("author_id")
            if not cand:
                continue
            st2, ok = call("/rest/v1/profiles?select=id&id=eq." + cand)
            if st2 == 200 and isinstance(ok, list) and ok:
                peer = cand
                break

    # ٣٤٧ app_releases — قراءة بس للعميل (النشر بأدمن/سيرفس)
    st, rows = call("/rest/v1/app_releases?select=id,platform,version")
    print("RW_APP_RELEASES_READ=%s" % (len(rows) if st == 200 and isinstance(rows, list) else "http_%d" % st))
    st, made = call("/rest/v1/app_releases", "POST", {"platform": "ci_probe", "version": "0.0.0"})
    print("RW_APP_RELEASES_CREATE=%s" % ("denied" if st in (401, 403) else "http_%d" % st))

    # ٣٤٩ live_sessions — قراءة (الكتابة من RPC/سيرفر)
    st, rows = call("/rest/v1/live_sessions?select=id,status&limit=5")
    print("RW_LIVE_SESSIONS_READ=%s" % (len(rows) if st == 200 and isinstance(rows, list) else "http_%d" % st))
    st, made = call("/rest/v1/live_sessions", "POST",
                    {"host_id": uid, "title": "ci-probe-349", "status": "live", "visibility": "private"})
    print("RW_LIVE_SESSIONS_CREATE=%s" % ("denied" if st in (401, 403) else ("ok" if st in (200, 201) else "http_%d %s" % (st, msg(made)))))
    if st in (200, 201) and isinstance(made, list) and made:
        CLEANUP.append("live_sessions:" + made[0]["id"])

    # ٣٥٠ stickers
    rw("STICKERS", "stickers", {"owner_id": uid, "label": "ci-probe-350", "image_path": "ci/probe.png"},
       "/rest/v1/stickers?select=id&owner_id=eq." + uid, "/rest/v1/stickers?select=id")

    # ٣٤٦ delete_my_story
    st, story = call("/rest/v1/stories", "POST",
                     {"user_id": uid, "media_type": "image", "kind": "story",
                      "media_url": "https://example.invalid/ci-probe-346.jpg"}, TOKEN)
    sid = story[0]["id"] if st in (200, 201) and isinstance(story, list) and story else None
    if sid:
        st, res = rpc("delete_my_story", {"p_id": sid})
        st2, left = call("/rest/v1/stories?select=id&id=eq." + sid)
        gone = st2 == 200 and isinstance(left, list) and not left
        print("DELETE_MY_STORY_OK=%s" % ("1" if st == 200 and gone else "0 http_%d %s" % (st, msg(res))))
    else:
        print("DELETE_MY_STORY_OK=0 (تعذر إنشاء ستوري)")
    st, foreign = call("/rest/v1/stories?select=id,user_id&user_id=neq." + uid + "&limit=1")
    if st == 200 and isinstance(foreign, list) and foreign:
        st, res = rpc("delete_my_story", {"p_id": foreign[0]["id"]})
        print("DELETE_MY_STORY_FOREIGN_REJECTED=%s (http_%d %s)" % ("yes" if st not in (200, 201) and "not_owner" in msg(res) else "no", st, msg(res)))
    else:
        print("DELETE_MY_STORY_FOREIGN_REJECTED=skip_no_foreign_story")

    # ٣٤٨ send_test_push
    st, tok = call("/rest/v1/push_tokens", "POST",
                   {"user_id": uid, "token": "ExponentPushToken[ci-probe-348]", "platform": "android"}, TOKEN)
    tok_id = tok[0]["id"] if st in (200, 201) and isinstance(tok, list) and tok else None
    st, n = rpc("send_test_push")
    queued = st == 200 and isinstance(n, int) and n >= 1
    print("SEND_TEST_PUSH_OK=%s (http_%d n=%s)" % ("1" if queued else "0", st, n if st == 200 else msg(n)))
    st, disp = call("/rest/v1/push_dispatch?select=id,status&user_id=eq." + uid + "&limit=3")
    if st == 200 and isinstance(disp, list):
        print("SEND_TEST_PUSH_DISPATCH_ROWS=%d" % len(disp))
    if tok_id:
        call("/rest/v1/push_tokens?id=eq." + tok_id, "DELETE")

    # مجلس: غرفة خاصة live بمالكها QA
    st, room = call("/rest/v1/majlis_rooms", "POST",
                    {"host_id": uid, "title": "ci probe room", "visibility": "private",
                     "is_live": True, "status": "live", "kind": "voice",
                     "settings": {"qa": True}}, TOKEN)
    room_id = room[0]["id"] if st in (200, 201) and isinstance(room, list) and room else None
    print("MAJLIS_ROOM=%s" % ("ok" if room_id else "http_%d %s" % (st, msg(room))))
    if room_id:
        CLEANUP.append("majlis_rooms:" + room_id)
        st, res = rpc("join_room", {"p_room": room_id})
        print("MAJLIS_JOIN_OK=%s (http_%d %s)" % ("1" if st == 200 else "0", st, msg(res)))

        st, res = rpc("ask_question", {"p_room": room_id, "p_body": "ci probe question"})
        qid = res.get("id") if st == 200 and isinstance(res, dict) else None
        print("MAJLIS_ASK_OK=%s (http_%d %s)" % ("1" if qid else "0", st, msg(res)))

        if qid:
            st, res = rpc("finish_question", {"p_question": qid, "p_hide": False})
            print("MAJLIS_FINISH_OK=%s (http_%d %s)" % ("1" if st == 200 else "0", st, msg(res)))

        st, res = rpc("majlis_poll_create", {"p_room": room_id, "p_question": "ci probe poll",
                                             "p_options": ["a", "b"], "p_multi": False})
        pid = res.get("id") if st == 200 and isinstance(res, dict) else None
        print("MAJLIS_POLL_CREATE_OK=%s (http_%d %s)" % ("1" if pid else "0", st, msg(res)))

        if pid:
            st, res = rpc("majlis_poll_vote", {"p_poll": pid, "p_idx": 0})
            print("MAJLIS_POLL_VOTE_OK=%s (http_%d %s)" % ("1" if st == 200 else "0", st, msg(res)))
            st, res = rpc("majlis_polls_list", {"p_room": room_id})
            print("MAJLIS_POLL_LIST_OK=%s (http_%d)" % ("1" if st == 200 and res else "0", st))
            st, res = rpc("majlis_poll_close", {"p_poll": pid})
            print("MAJLIS_POLL_CLOSE_OK=%s (http_%d %s)" % ("1" if st == 200 else "0", st, msg(res)))

        st, res = rpc("majlis_join_requests_list", {"p_room": room_id})
        print("MAJLIS_REQUESTS_LIST_OK=%s (http_%d %s)" % ("1" if st == 200 else "0", st, msg(res)))

        # طلب انضمام من QA نفسه كهدف، وبعدين قرار من المضيف
        st, req = call("/rest/v1/majlis_requests", "POST",
                       {"room_id": room_id, "user_id": uid, "status": "pending"}, TOKEN)
        if st in (200, 201) and isinstance(req, list) and req:
            CLEANUP.append("majlis_requests:" + req[0]["id"])
            st, res = rpc("majlis_join_decide", {"p_room": room_id, "p_user": uid, "p_approve": True})
            print("MAJLIS_DECIDE_OK=%s (http_%d %s)" % ("1" if st == 200 else "0", st, msg(res)))
        else:
            print("MAJLIS_DECIDE_OK=0 (تعذر إنشاء طلب انضمام http_%d %s)" % (st, msg(req)))

        if peer:
            st, res = rpc("invite_to_room", {"p_room": room_id, "p_target": peer})
            print("MAJLIS_INVITE_OK=%s (http_%d %s)" % ("1" if st == 200 else "0", st, msg(res)))

        st, res = rpc("leave_room", {"p_room": room_id})
        print("MAJLIS_LEAVE_OK=%s (http_%d %s)" % ("1" if st == 200 else "0", st, msg(res)))

    for item in list(CLEANUP):
        table, rid = item.split(":", 1)
        st, _ = call("/rest/v1/%s?id=eq.%s" % (table, rid), "DELETE")
        st2, left = call("/rest/v1/%s?select=id&id=eq.%s" % (table, rid))
        gone = st in (200, 204) and st2 == 200 and isinstance(left, list) and not left
        print("RW5_CLEAN_%s=%s" % (table, "ok" if gone else "left"))
    print("RW5_CLEANUP=%s" % (",".join(CLEANUP) if CLEANUP else "none"))
    return 0


if __name__ == "__main__":
    sys.exit(main())
