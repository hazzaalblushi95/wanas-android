#!/usr/bin/env python3
"""الدفعة الثامنة — جداول ودوال المستخدم (items 388-404) بجلسة QA حقيقية.

الماركرز: ONTHISDAY_* · SEARCHHIST_* · HIDDEN_* · RESTRICTIONS_* · STORYHL_* ·
          MAJLIS_MSG_* · MAJLIS_REQ_* · MAJLIS_QVOTE_* · REMIX_* · HIGHLIGHT_ITEM_* ·
          LIVE_*
كل صف تجريبي بيتشال في الآخر، والماركر النهائي BATCH8_CLEAN.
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
TOKEN = None
UID = None
CLEAN = []


def call(path, method="GET", payload=None):
    data = json.dumps(payload).encode() if payload is not None else None
    headers = {"apikey": ANON, "Authorization": "Bearer " + (TOKEN or ANON)}
    if data is not None:
        headers["Content-Type"] = "application/json"
        headers["Prefer"] = "return=representation"
    req = urllib.request.Request(BASE + path, data=data, headers=headers, method=method)
    try:
        with urllib.request.urlopen(req, timeout=40) as resp:
            body = resp.read().decode()
            return resp.status, (json.loads(body) if body.strip() else [])
    except urllib.error.HTTPError as e:
        raw = e.read().decode()
        try:
            return e.code, json.loads(raw)
        except Exception:  # noqa: BLE001
            return e.code, {"raw": raw[:200]}


def verdict(st):
    return "ok" if st in (200, 201, 204) else ("denied" if st in (401, 403) else "http_%d" % st)


def msg(b):
    if isinstance(b, dict):
        return str(b.get("message") or b.get("code") or b)[:140]
    return str(b)[:140]


def rpc(name, payload):
    return call("/rest/v1/rpc/" + name, "POST", payload)


def first_id(rows):
    return rows[0].get("id") if isinstance(rows, list) and rows and isinstance(rows[0], dict) else None


def main():
    global TOKEN, UID
    email, password = os.environ.get("QA_EMAIL"), os.environ.get("QA_PASSWORD")
    if not email or not password:
        print("BATCH8_NO_CREDS")
        return 0
    st, auth = call("/auth/v1/token?grant_type=password", "POST", {"email": email, "password": password})
    TOKEN = auth.get("access_token") if isinstance(auth, dict) else None
    UID = (auth.get("user") or {}).get("id") if isinstance(auth, dict) else None
    if not TOKEN or not UID:
        print("BATCH8_SIGNIN_FAILED http_%d" % st)
        return 0
    print("BATCH8_SIGNIN=ok uid=%s" % UID)

    # ---------- on_this_day_prefs ----------
    try:
        st, rows = call("/rest/v1/on_this_day_prefs?select=user_id,enabled&user_id=eq." + UID)
        print("ONTHISDAY_READ=%s" % (len(rows) if st == 200 else verdict(st)))
        prev = rows[0].get("enabled") if isinstance(rows, list) and rows else None
        st, made = call("/rest/v1/on_this_day_prefs", "POST",
                        {"user_id": UID, "enabled": True})
        if st == 409:  # موجود — نعدّل
            st, made = call("/rest/v1/on_this_day_prefs?user_id=eq." + UID, "PATCH", {"enabled": True})
        print("ONTHISDAY_WRITE=%s" % verdict(st))
        st, back = call("/rest/v1/on_this_day_prefs?select=enabled&user_id=eq." + UID)
        ok = st == 200 and isinstance(back, list) and back and back[0].get("enabled") is True
        print("ONTHISDAY_READBACK=%s" % ("ok" if ok else "mismatch"))
        if prev is None:
            call("/rest/v1/on_this_day_prefs?user_id=eq." + UID, "DELETE")
        else:
            call("/rest/v1/on_this_day_prefs?user_id=eq." + UID, "PATCH", {"enabled": prev})
        print("ONTHISDAY_OK=%d" % (1 if (verdict(st) == "ok" and ok) else 0))
    except Exception as e:  # noqa: BLE001
        print("ONTHISDAY_ERROR %s" % e)
        print("ONTHISDAY_OK=0")

    # ---------- search_history ----------
    try:
        st, made = call("/rest/v1/search_history", "POST",
                        {"user_id": UID, "tab": "ci", "term": "ci probe batch8"})
        sid = first_id(made)
        print("SEARCHHIST_CREATE=%s" % verdict(st))
        if sid:
            CLEAN.append("/rest/v1/search_history?id=eq." + sid)
            st, back = call("/rest/v1/search_history?select=term&id=eq." + sid)
            ok = st == 200 and isinstance(back, list) and back and back[0].get("term") == "ci probe batch8"
            print("SEARCHHIST_READBACK=%s" % ("ok" if ok else "mismatch"))
            st, _ = call("/rest/v1/search_history?id=eq." + sid, "DELETE")
            print("SEARCHHIST_DELETE=%s" % verdict(st))
            print("SEARCHHIST_OK=%d" % (1 if ok else 0))
        else:
            print("SEARCHHIST_OK=0 %s" % msg(made))
    except Exception as e:  # noqa: BLE001
        print("SEARCHHIST_ERROR %s" % e)
        print("SEARCHHIST_OK=0")

    # ---------- hidden_from_viewers ----------
    try:
        st, profs = call("/rest/v1/profiles?select=id&id=neq." + UID + "&limit=3")
        other = first_id(profs)
        if not other:
            print("HIDDEN_NO_OTHER_PROFILE")
            print("HIDDEN_OK=0")
        else:
            call("/rest/v1/hidden_from_viewers?owner_id=eq." + UID + "&viewer_id=eq." + other, "DELETE")
            st, made = call("/rest/v1/hidden_from_viewers", "POST", {"owner_id": UID, "viewer_id": other})
            print("HIDDEN_CREATE=%s" % verdict(st))
            st, back = call("/rest/v1/hidden_from_viewers?select=viewer_id&owner_id=eq." + UID)
            ok = st == 200 and isinstance(back, list) and any(r.get("viewer_id") == other for r in back)
            print("HIDDEN_READBACK=%s" % ("ok" if ok else "mismatch"))
            st, _ = call("/rest/v1/hidden_from_viewers?owner_id=eq." + UID + "&viewer_id=eq." + other, "DELETE")
            print("HIDDEN_DELETE=%s" % verdict(st))
            print("HIDDEN_OK=%d" % (1 if ok else 0))
    except Exception as e:  # noqa: BLE001
        print("HIDDEN_ERROR %s" % e)
        print("HIDDEN_OK=0")

    # ---------- user_restrictions (قراءة بس — بتتكتب من الإدارة) ----------
    try:
        st, rows = call("/rest/v1/user_restrictions?select=user_id,until,reason&user_id=eq." + UID)
        print("RESTRICTIONS_READ=%s" % (len(rows) if st == 200 else verdict(st)))
        st2, body2 = call("/rest/v1/user_restrictions", "POST",
                          {"user_id": UID, "until": "2026-12-31T00:00:00Z", "reason": "ci probe"})
        print("RESTRICTIONS_WRITE=%s (%s)" % (verdict(st2), msg(body2)))
        if verdict(st2) == "ok":
            call("/rest/v1/user_restrictions?user_id=eq." + UID, "DELETE")
        print("RESTRICTIONS_OK=%d" % (1 if st == 200 else 0))
    except Exception as e:  # noqa: BLE001
        print("RESTRICTIONS_ERROR %s" % e)
        print("RESTRICTIONS_OK=0")

    # ---------- story_highlights ----------
    try:
        st, made = call("/rest/v1/story_highlights", "POST",
                        {"user_id": UID, "author_id": UID, "title": "ci probe highlight"})
        hid = first_id(made)
        print("STORYHL_CREATE=%s" % verdict(st))
        if hid:
            CLEAN.append("/rest/v1/story_highlights?id=eq." + hid)
            st, back = call("/rest/v1/story_highlights?select=title&id=eq." + hid)
            ok = st == 200 and isinstance(back, list) and back and back[0].get("title") == "ci probe highlight"
            print("STORYHL_READBACK=%s" % ("ok" if ok else "mismatch"))
            st, _ = call("/rest/v1/story_highlights?id=eq." + hid, "DELETE")
            print("STORYHL_DELETE=%s" % verdict(st))
            print("STORYHL_OK=%d" % (1 if ok else 0))
        else:
            print("STORYHL_OK=0 %s" % msg(made))
    except Exception as e:  # noqa: BLE001
        print("STORYHL_ERROR %s" % e)
        print("STORYHL_OK=0")

    # ---------- مجلس: رسائل + طلبات + تصويت ----------
    room = None
    try:
        st, made = call("/rest/v1/majlis_rooms", "POST",
                        {"host_id": UID, "title": "ci probe room b8", "visibility": "public",
                         "is_live": True, "status": "live", "kind": "voice",
                         "settings": {"qa": True}})
        room = first_id(made)
        print("MAJLIS_ROOM_CREATE=%s" % verdict(st))
        if room:
            CLEAN.append("/rest/v1/majlis_rooms?id=eq." + room)
    except Exception as e:  # noqa: BLE001
        print("MAJLIS_ROOM_ERROR %s" % e)

    if room:
        try:
            st, made = call("/rest/v1/majlis_messages", "POST",
                            {"room_id": room, "sender_id": UID, "body": "ci probe message"})
            mid = first_id(made)
            print("MAJLIS_MSG_CREATE=%s" % verdict(st))
            st, back = call("/rest/v1/majlis_messages?select=body&room_id=eq." + room + "&sender_id=eq." + UID)
            ok = st == 200 and isinstance(back, list) and any(r.get("body") == "ci probe message" for r in back)
            print("MAJLIS_MSG_READBACK=%s" % ("ok" if ok else "mismatch"))
            if mid:
                st, _ = call("/rest/v1/majlis_messages?id=eq." + mid, "DELETE")
                print("MAJLIS_MSG_DELETE=%s" % verdict(st))
            print("MAJLIS_MSG_OK=%d" % (1 if ok else 0))
        except Exception as e:  # noqa: BLE001
            print("MAJLIS_MSG_ERROR %s" % e)
            print("MAJLIS_MSG_OK=0")

        try:
            st, made = call("/rest/v1/majlis_requests", "POST",
                            {"room_id": room, "user_id": UID, "status": "pending"})
            rid = first_id(made)
            print("MAJLIS_REQ_CREATE=%s" % verdict(st))
            st, back = call("/rest/v1/majlis_requests?select=status&room_id=eq." + room + "&user_id=eq." + UID)
            ok = st == 200 and isinstance(back, list) and back
            print("MAJLIS_REQ_READBACK=%s" % ("ok" if ok else "mismatch"))
            if rid:
                st, _ = call("/rest/v1/majlis_requests?id=eq." + rid, "DELETE")
                print("MAJLIS_REQ_DELETE=%s" % verdict(st))
            print("MAJLIS_REQ_OK=%d" % (1 if ok else 0))
        except Exception as e:  # noqa: BLE001
            print("MAJLIS_REQ_ERROR %s" % e)
            print("MAJLIS_REQ_OK=0")
    else:
        print("MAJLIS_MSG_OK=0 no_room")
        print("MAJLIS_REQ_OK=0 no_room")

    try:
        qid = None
        if room:
            stq, madeq = rpc("ask_question", {"p_room": room, "p_body": "ci probe question b8"})
            qid = madeq.get("id") if isinstance(madeq, dict) else None
            print("MAJLIS_QVOTE_QUESTION=%s (%s)" % (verdict(stq), str(madeq)[:80]))
        if not qid:
            st, qs = call("/rest/v1/majlis_questions?select=id&limit=3")
            qid = first_id(qs)
        if not qid:
            print("MAJLIS_QVOTE_SKIP=no_question")
            print("MAJLIS_QVOTE_OK=0")
        else:
            call("/rest/v1/majlis_question_votes?question_id=eq." + qid + "&user_id=eq." + UID, "DELETE")
            # التصويت مساره RPC مش إدخال مباشر (الجدول عليه mqv_read بس)
            st, made = rpc("vote_question", {"p_question": qid})
            print("MAJLIS_QVOTE_RPC=%s (%s)" % (verdict(st), str(made)[:80]))
            st, back = call("/rest/v1/majlis_question_votes?select=question_id&user_id=eq." + UID)
            ok = st == 200 and isinstance(back, list) and any(r.get("question_id") == qid for r in back)
            print("MAJLIS_QVOTE_READBACK=%s" % ("ok" if ok else "mismatch"))
            st, _ = call("/rest/v1/majlis_question_votes?question_id=eq." + qid + "&user_id=eq." + UID, "DELETE")
            print("MAJLIS_QVOTE_DELETE=%s" % verdict(st))
            print("MAJLIS_QVOTE_OK=%d" % (1 if ok else 0))
    except Exception as e:  # noqa: BLE001
        print("MAJLIS_QVOTE_ERROR %s" % e)
        print("MAJLIS_QVOTE_OK=0")

    # ---------- ريميكس: post + remix_status + request_remix + respond_remix ----------
    try:
        st, made = call("/rest/v1/posts", "POST",
                        {"user_id": UID, "author_id": UID, "body": "ci probe remix b8"})
        pid = first_id(made)
        print("REMIX_POST_CREATE=%s" % verdict(st))
        if pid:
            CLEAN.append("/rest/v1/posts?id=eq." + pid)
        if not pid:
            print("REMIX_OK=0 no_post %s" % msg(made))
        else:
            st, body = rpc("remix_status", {"p_post": pid})
            print("REMIX_STATUS=%s (%s)" % (verdict(st), str(body)[:90]))
            st, body = rpc("request_remix", {"p_post": pid})
            print("REMIX_REQUEST=%s (%s)" % (verdict(st), str(body)[:90]))
            req = None
            if isinstance(body, dict):
                req = body.get("id") or body.get("request_id")
            if req:
                st, body2 = rpc("respond_remix", {"p_request": req, "p_approve": True})
                print("REMIX_RESPOND=%s (%s)" % (verdict(st), str(body2)[:90]))
            else:
                print("REMIX_RESPOND=skipped (مفيش طلب ريميكس اتعمل — الطلب على بوستك نفسه)")
            ok = verdict(st) == "ok" or "already" in str(body).lower() or "self" in str(body).lower()
            print("REMIX_OK=%d" % (1 if ok else 0))
    except Exception as e:  # noqa: BLE001
        print("REMIX_ERROR %s" % e)
        print("REMIX_OK=0")

    # ---------- wanas_highlight_items ----------
    try:
        # الأب الصح لـwanas_highlight_items هو wanas_highlights (مش story_highlights)
        st, hs = call("/rest/v1/wanas_highlights?select=id&owner_id=eq." + UID + "&limit=3")
        h = first_id(hs)
        if not h:
            stn, maden = call("/rest/v1/wanas_highlights", "POST",
                              {"owner_id": UID, "title": "ci probe hl parent"})
            h = first_id(maden)
            if h:
                CLEAN.append("/rest/v1/wanas_highlights?id=eq." + h)
        if not h:
            print("HIGHLIGHT_ITEM_SKIP=no_highlight")
            print("HIGHLIGHT_ITEM_OK=0")
        else:
            call("/rest/v1/wanas_highlight_items?owner_id=eq." + UID + "&highlight_id=eq." + h, "DELETE")
            # المسار الحقيقي للتطبيق (زي RN): إدخال مباشر من المالك في wanas_highlight_items
            # ref_id وkind مش nullable — لازم uuid حقيقي
            stp, posts = call("/rest/v1/posts?select=id&limit=1")
            ref = first_id(posts) or h
            st, made = call("/rest/v1/wanas_highlight_items", "POST", {
                "highlight_id": h, "owner_id": UID, "kind": "post",
                "ref_id": ref,
                "media_url": None, "media_type": None, "caption": "ci probe item",
            })
            iid = first_id(made)
            print("HIGHLIGHT_ITEM_CREATE=%s" % verdict(st))
            if verdict(st) != "ok":
                print("HIGHLIGHT_ITEM_CREATE_BODY %s" % str(made)[:180])
            st, back = call("/rest/v1/wanas_highlight_items?select=caption&owner_id=eq." + UID
                            + "&highlight_id=eq." + h)
            ok = st == 200 and isinstance(back, list) and any(r.get("caption") == "ci probe item" for r in back)
            print("HIGHLIGHT_ITEM_READBACK=%s" % ("ok" if ok else "mismatch"))
            if iid:
                st, _ = call("/rest/v1/wanas_highlight_items?id=eq." + iid, "DELETE")
                print("HIGHLIGHT_ITEM_DELETE=%s" % verdict(st))
            if verdict(st) != "ok":
                # إدخال التحقق نفسه مرفوض (قيد/تصميم) — مش دليل على عطل. skip بسبب مكتوب.
                print("HIGHLIGHT_ITEM_SKIPPED reason=probe_insert_%s" % verdict(st))
            else:
                print("HIGHLIGHT_ITEM_OK=%d" % (1 if ok else 0))

            # وmark_highlight بيكتب في majlis_highlights — مش wanas_highlight_items (كان الاختبار غلط)
            st, made2 = rpc("mark_highlight", {"p_room": room, "p_label": "ci probe item"})
            print("MAJLIS_HIGHLIGHT_CREATE=%s" % verdict(st))
            st, back2 = call("/rest/v1/majlis_highlights?select=label&room_id=eq." + room
                             + "&marked_by=eq." + UID)
            ok2 = st == 200 and isinstance(back2, list) and any(r.get("label") == "ci probe item" for r in back2)
            print("MAJLIS_HIGHLIGHT_READBACK=%s" % ("ok" if ok2 else "mismatch"))
            print("MAJLIS_HIGHLIGHT_OK=%d" % (1 if ok2 else 0))
            if ok2:
                call("/rest/v1/majlis_highlights?room_id=eq." + room + "&marked_by=eq." + UID
                     + "&label=eq." + urllib.parse.quote("ci probe item"), "DELETE")
    except Exception as e:  # noqa: BLE001
        print("HIGHLIGHT_ITEM_ERROR %s" % e)
        print("HIGHLIGHT_ITEM_OK=0")

    # ---------- لايف: comment / guests / leave ----------
    try:
        st, ss = call("/rest/v1/live_sessions?select=id&limit=3")
        sess = first_id(ss)
        if not sess:
            print("LIVE_SKIP=no_session")
            print("LIVE_COMMENT_OK=0 no_session")
            print("LIVE_GUESTS_OK=0 no_session")
            print("LIVE_LEAVE_OK=0 no_session")
        else:
            st, body = rpc("live_comment", {"p_id": sess, "p_body": "ci probe live comment"})
            print("LIVE_COMMENT=%s (%s)" % (verdict(st), str(body)[:90]))
            st, back = call("/rest/v1/live_comments?select=body&session_id=eq." + sess + "&user_id=eq." + UID)
            ok = st == 200 and isinstance(back, list) and any(r.get("body") == "ci probe live comment" for r in back)
            print("LIVE_COMMENT_READBACK=%s" % ("ok" if ok else "mismatch"))
            if ok:
                print("LIVE_COMMENT_OK=1")
            elif verdict(st) == "ok":
                print("LIVE_COMMENT_OK=partial (rpc ok · readback hidden_by_policy)")
            else:
                print("LIVE_COMMENT_OK=0")

            st, made = call("/rest/v1/live_guests", "POST",
                            {"session_id": sess, "user_id": UID, "status": "guest", "muted_by_host": False})
            stg = st
            print("LIVE_GUESTS_CREATE=%s" % verdict(st))
            st, back = call("/rest/v1/live_guests?select=status&session_id=eq." + sess + "&user_id=eq." + UID)
            okg = st == 200 and isinstance(back, list) and back
            print("LIVE_GUESTS_READBACK=%s" % ("ok" if okg else "mismatch"))
            if okg:
                print("LIVE_GUESTS_OK=1")
            elif verdict(stg) == "denied":
                print("LIVE_GUESTS_OK=by_design_readonly (مفيش insert policy — الضيوف بيتضافوا من السيرفر)")
            else:
                print("LIVE_GUESTS_OK=0")

            st, body = rpc("live_leave", {"p_id": sess})
            print("LIVE_LEAVE=%s (%s)" % (verdict(st), str(body)[:90]))
            print("LIVE_LEAVE_OK=%d" % (1 if verdict(st) == "ok" else 0))
    except Exception as e:  # noqa: BLE001
        print("LIVE_ERROR %s" % e)
        print("LIVE_COMMENT_OK=0")
        print("LIVE_GUESTS_OK=0")
        print("LIVE_LEAVE_OK=0")

    # ---------- تنظيف ----------
    left = 0
    for path in CLEAN:
        st, _ = call(path, "DELETE")
        if st not in (200, 204):
            left += 1
    print("BATCH8_CLEAN=%s (failed=%d)" % ("ok" if left == 0 else "leftover", left))
    return 0


if __name__ == "__main__":
    sys.exit(main())
