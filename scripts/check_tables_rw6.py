#!/usr/bin/env python3
"""الدفعة السادسة (بنود ٣٦٢–٣٧٤) — جداول + دوال المجلس/الإشراف.

الماركرز: RW_<TABLE>_* · MAJLIS_QUESTIONS_* · MARK_HIGHLIGHT_OK · PICK_QUESTION_OK ·
          VOTE_QUESTION_OK · MOD_MY_STATUS_OK · MOD_APPEAL=skip_no_case|ok|...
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
        print("RW6_NO_CREDS")
        return 0
    st, auth = call("/auth/v1/token?grant_type=password", "POST", {"email": email, "password": password})
    TOKEN = auth.get("access_token") if isinstance(auth, dict) else None
    UID = (auth.get("user") or {}).get("id") if isinstance(auth, dict) else None
    if not TOKEN or not UID:
        print("RW6_SIGNIN_FAILED http_%d" % st)
        return 0
    print("RW6_UID_OK=1")
    uid = UID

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

    # جداول own
    rw("WANAS_HIGHLIGHTS", "wanas_highlights",
       {"owner_id": uid, "title": "ci-probe-368", "sort": 1},
       "/rest/v1/wanas_highlights?select=id&owner_id=eq." + uid, "/rest/v1/wanas_highlights?select=id")
    rw("VERIFICATION_REQUESTS", "verification_requests",
       {"user_id": uid, "status": "pending", "reason": "ci-probe-371", "link_url": "https://example.invalid/ci"},
       "/rest/v1/verification_requests?select=id&user_id=eq." + uid, "/rest/v1/verification_requests?select=id")
    if peer:
        rw("FRIEND_REQUESTS", "friend_requests",
           {"from_user": uid, "to_user": peer, "status": "pending"},
           "/rest/v1/friend_requests?select=id&from_user=eq." + uid, "/rest/v1/friend_requests?select=id")
        rw("CLOSE_CIRCLE", "close_circle",
           {"user_id": uid, "friend_id": peer},
           "/rest/v1/close_circle?select=id&user_id=eq." + uid, "/rest/v1/close_circle?select=id")

        # profile_visits: الزيارة بتتقرا لصاحب البروفايل بس
        st, made = call("/rest/v1/profile_visits", "POST", {"visitor_id": uid, "profile_id": peer},
                        prefer="return=minimal")
        ok = st in (200, 201)
        print("RW_PROFILE_VISITS_CREATE=%s" % ("ok" if ok else "http_%d %s" % (st, msg(made))))
        if ok:
            st2, back = call("/rest/v1/profile_visits?select=id&visitor_id=eq." + uid)
            hidden = st2 == 200 and isinstance(back, list) and not back
            print("RW_PROFILE_VISITS_READBACK=%s" % ("hidden_by_policy" if hidden else "visible"))
            print("RW_PROFILE_VISITS_DELETE=no_policy")
            print("RW_PROFILE_VISITS_CLEANUP=visitor=%s profile=%s" % (uid, peer))
            # إثبات إن صاحب البروفايل بيشوف الزيارة: QA2 يزور QA، وQA يقرا
            q2e, q2p = os.environ.get("QA2_EMAIL"), os.environ.get("QA2_PASSWORD")
            if q2e and q2p:
                stq, auth2 = call("/auth/v1/token?grant_type=password", "POST", {"email": q2e, "password": q2p})
                tok2 = auth2.get("access_token") if isinstance(auth2, dict) else None
                if tok2:
                    call("/rest/v1/profile_visits", "POST", {"visitor_id": (auth2.get("user") or {}).get("id"),
                                                            "profile_id": uid}, token=tok2,
                         prefer="return=minimal")
                    st3, seen = call("/rest/v1/profile_visits?select=id,visitor_id&profile_id=eq." + uid)
                    got = st3 == 200 and isinstance(seen, list) and any(
                        r.get("visitor_id") == (auth2.get("user") or {}).get("id") for r in seen)
                    print("RW_PROFILE_VISITS_OWNER_READ=%s" % ("ok" if got else "missing"))
                    print("RW_PROFILE_VISITS_OK=%d" % (1 if got else 0))
                else:
                    print("RW_PROFILE_VISITS_OWNER_READ=no_qa2_session")
            else:
                print("RW_PROFILE_VISITS_OWNER_READ=no_qa2_creds")

    # public_stories: مفيش DELETE — التنظيف بـUPDATE deleted_at
    st, made = call("/rest/v1/public_stories", "POST",
                    {"user_id": uid, "media_type": "video", "media_url": "https://example.invalid/ci-probe-372.mp4",
                     "allow_comments": True, "expires_at": "2099-01-01T00:00:00Z"}, TOKEN)
    ps_id = made[0]["id"] if st in (200, 201) and isinstance(made, list) and made else None
    print("RW_PUBLIC_STORIES_CREATE=%s" % ("ok" if ps_id else "http_%d %s" % (st, msg(made))))
    if ps_id:
        st, back = call("/rest/v1/public_stories?select=id&id=eq." + ps_id)
        print("RW_PUBLIC_STORIES_READBACK=%s" % ("ok" if st == 200 and isinstance(back, list) and back else "missing"))
        st, _ = call("/rest/v1/public_stories?id=eq." + ps_id, "PATCH", {"deleted_at": "2020-01-01T00:00:00Z"})
        st2, gone = call("/rest/v1/public_stories?select=id,deleted_at&id=eq." + ps_id)
        soft = st in (200, 204) and st2 == 200 and isinstance(gone, list) and gone and gone[0].get("deleted_at")
        print("RW_PUBLIC_STORIES_DELETE=%s" % ("soft_ok" if soft else "failed"))
        print("RW_PUBLIC_STORIES_OK=%d" % (1 if soft else 0))

    # majlis: غرفة live + qa
    st, room = call("/rest/v1/majlis_rooms", "POST",
                    {"host_id": uid, "title": "ci probe room 6", "visibility": "private",
                     "is_live": True, "status": "live", "kind": "voice", "settings": {"qa": True}}, TOKEN)
    room_id = room[0]["id"] if st in (200, 201) and isinstance(room, list) and room else None
    print("RW6_ROOM=%s" % ("ok" if room_id else "http_%d %s" % (st, msg(room))))
    if room_id:
        CLEANUP.append("majlis_rooms:" + room_id)
        rpc("join_room", {"p_room": room_id})

        # majlis_questions: الكتابة عن طريق ask_question بس
        st, q = rpc("ask_question", {"p_room": room_id, "p_body": "ci probe q6"})
        qid = q.get("id") if st == 200 and isinstance(q, dict) else None
        st2, rows = call("/rest/v1/majlis_questions?select=id&room_id=eq." + room_id)
        print("RW_MAJLIS_QUESTIONS_READ=%s" % (len(rows) if st2 == 200 and isinstance(rows, list) else "http_%d" % st2))
        st3, direct = call("/rest/v1/majlis_questions", "POST", {"room_id": room_id, "author_id": uid, "body": "x"})
        print("RW_MAJLIS_QUESTIONS_CREATE=%s" % ("denied" if st3 in (401, 403) else "http_%d" % st3))
        print("RW_MAJLIS_QUESTIONS_OK=%s" % ("1" if (qid and st2 == 200 and isinstance(rows, list) and rows) else "0"))

        if qid:
            st, res = rpc("pick_question", {"p_question": qid, "p_on": True})
            print("PICK_QUESTION_OK=%s (http_%d %s)" % ("1" if st == 200 else "0", st, msg(res)))
            st, res = rpc("vote_question", {"p_question": qid})
            print("VOTE_QUESTION_OK=%s (http_%d %s)" % ("1" if st == 200 else "0", st, msg(res)))

        st, res = rpc("mark_highlight", {"p_room": room_id, "p_label": "ci-probe-364"})
        print("MARK_HIGHLIGHT_OK=%s (http_%d %s)" % ("1" if st == 200 else "0", st, msg(res)))

        # majlis_speaking_requests: صف بطلب التحدث
        rw("MAJLIS_SPEAKING_REQUESTS", "majlis_speaking_requests",
           {"room_id": room_id, "user_id": uid, "status": "pending"},
           "/rest/v1/majlis_speaking_requests?select=id&user_id=eq." + uid,
           "/rest/v1/majlis_speaking_requests?select=id")

    # mod_my_status / mod_appeal
    st, res = rpc("mod_my_status")
    ok = st == 200 and isinstance(res, dict) and "cases" in res
    print("MOD_MY_STATUS_OK=%s (http_%d %s)" % ("1" if ok else "0", st, msg(res)))
    # mod_appeal: نحصل على الحالات من mod_my_status (REST على mod_cases بيرجع فاضي)،
    # والنجاح = النداء الأول 200 + النداء التاني "already appealed" (يعني الحالة اتغيرت فعلًا).
    st, ms = rpc("mod_my_status")
    ids = []
    if st == 200 and isinstance(ms, dict):
        for c in (ms.get("cases") or []):
            if isinstance(c, dict) and c.get("id"):
                ids.append(c["id"])
    appealed = None
    for cid in ids:
        st2, res2 = rpc("mod_appeal", {"p_case": cid, "p_text": "ci probe appeal"})
        if st2 == 200:
            st3, res3 = rpc("mod_appeal", {"p_case": cid, "p_text": "ci probe appeal again"})
            confirmed = st3 not in (200, 201) and "already appealed" in msg(res3)
            print("MOD_APPEAL_OK=%s (first http_%d, second http_%d %s)" % ("1" if confirmed else "0", st2, st3, msg(res3)))
            print("MOD_APPEAL_CASE=%s" % cid)
            appealed = cid if confirmed else None
            break
    if appealed is None:
        print("MOD_APPEAL=skipped_no_case (مفيش حالة قابلة للاستئناف في mod_my_status)")

    for item in list(CLEANUP):
        table, rid = item.split(":", 1)
        st, _ = call("/rest/v1/%s?id=eq.%s" % (table, rid), "DELETE")
        st2, left = call("/rest/v1/%s?select=id&id=eq.%s" % (table, rid))
        gone = st in (200, 204) and st2 == 200 and isinstance(left, list) and not left
        print("RW6_CLEAN_%s=%s" % (table, "ok" if gone else "left"))
    print("RW6_CLEANUP=%s" % (",".join(CLEANUP) if CLEANUP else "none"))
    return 0


if __name__ == "__main__":
    sys.exit(main())
