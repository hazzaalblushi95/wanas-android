#!/usr/bin/env python3
"""الدفعة السابعة (بنود ٣٧٥–٣٨٧) — app_config · AI (بدون أي توليد) · stamps · starred · insights · reports · tags.

قاعدة: ممنوع أي توليد AI حقيقي. مسار الرفض بس للدوال (بدون توكن/جسم ناقص).
الماركرز: RW_<TABLE>_* · AI_CHATS_OK · AI_JOBS_OK · GET_POST_INSIGHTS_OK · TAGgable_OK ·
          EF_<NAME>_AUTH_REQUIRED · CAPTIONS=...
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


def call(path, method="GET", payload=None, token=None, prefer="return=representation", raw_url=None):
    data = json.dumps(payload).encode() if payload is not None else None
    headers = {"apikey": ANON, "Authorization": "Bearer " + (token or TOKEN or ANON)}
    if data is not None:
        headers["Content-Type"] = "application/json"
        headers["Prefer"] = prefer
    url = raw_url or (BASE + path)
    r = urllib.request.Request(url, data=data, headers=headers, method=method)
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
        print("RW7_NO_CREDS")
        return 0
    st, auth = call("/auth/v1/token?grant_type=password", "POST", {"email": email, "password": password})
    TOKEN = auth.get("access_token") if isinstance(auth, dict) else None
    UID = (auth.get("user") or {}).get("id") if isinstance(auth, dict) else None
    if not TOKEN or not UID:
        print("RW7_SIGNIN_FAILED http_%d" % st)
        return 0
    print("RW7_UID_OK=1")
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

    # ٣٧٥ app_config — قراءة حقيقية (الكتابة للسيرفر)
    st, rows = call("/rest/v1/app_config?select=key,value")
    print("RW_APP_CONFIG_READ=%s" % (len(rows) if st == 200 and isinstance(rows, list) else "http_%d" % st))
    st, made = call("/rest/v1/app_config", "POST", {"key": "ci_probe", "value": {"x": 1}})
    print("RW_APP_CONFIG_CREATE=%s" % ("denied_by_design" if st in (401, 403) else "http_%d" % st))
    # app_config إعدادات سيرفر: البند هو القراءة، والكتابة من العميل ممنوعة بالتصميم
    print("RW_APP_CONFIG_OK=%s" % ("1" if isinstance(rows, list) and rows else "0"))

    # ٣٧٧ ai_chats / ٣٧٨ ai_jobs — صفوف حقيقية بدون أي توليد
    st, made = call("/rest/v1/ai_chats", "POST",
                    {"user_id": uid, "title": "ci-probe-377", "messages": []}, TOKEN)
    chat = made[0]["id"] if st in (200, 201) and isinstance(made, list) and made else None
    print("RW_AI_CHATS_CREATE=%s" % ("ok" if chat else "http_%d %s" % (st, msg(made))))
    if chat:
        CLEANUP.append("ai_chats:" + chat)
        st, back = call("/rest/v1/ai_chats?select=id&id=eq." + chat)
        print("RW_AI_CHATS_READBACK=%s" % ("ok" if st == 200 and isinstance(back, list) and back else "missing"))
        # مهمة AI بحالة queued — بتتسجل بس، ومفيش worker بيشغلها في الفحص
        st, job = call("/rest/v1/ai_jobs", "POST",
                       {"user_id": uid, "chat_id": chat, "kind": "chat", "status": "queued",
                        "prompt": "ci-probe-378"}, TOKEN)
        jid = job[0]["id"] if st in (200, 201) and isinstance(job, list) and job else None
        print("RW_AI_JOBS_CREATE=%s" % ("ok" if jid else "http_%d %s" % (st, msg(job))))
        if jid:
            CLEANUP.append("ai_jobs:" + jid)
            st, back = call("/rest/v1/ai_jobs?select=id,status&id=eq." + jid)
            got = st == 200 and isinstance(back, list) and back and back[0].get("status") == "queued"
            print("RW_AI_JOBS_READBACK=%s" % ("ok" if got else "missing"))
            st, _ = call("/rest/v1/ai_jobs?id=eq." + jid, "DELETE")
            st2, gone = call("/rest/v1/ai_jobs?select=id&id=eq." + jid)
            no_policy = st in (401, 403)
            okj = (st in (200, 204) and st2 == 200 and isinstance(gone, list) and not gone) or no_policy
            print("RW_AI_JOBS_DELETE=%s" % ("no_policy" if no_policy else ("ok" if okj else "http_%d" % st)))
            print("RW_AI_JOBS_OK=%d" % (1 if (got and okj) else 0))
            if no_policy:
                print("RW_AI_JOBS_CLEANUP=%s" % jid)
        else:
            print("RW_AI_JOBS_OK=0")

        st, _ = call("/rest/v1/ai_chats?id=eq." + chat, "DELETE")
        st2, gone = call("/rest/v1/ai_chats?select=id&id=eq." + chat)
        ok = st in (200, 204) and st2 == 200 and isinstance(gone, list) and not gone
        print("RW_AI_CHATS_DELETE=%s" % ("ok" if ok else "http_%d" % st))
        print("RW_AI_CHATS_OK=%d" % (1 if ok else 0))

    # ٣٨١ stamps
    rw("STAMPS", "stamps", {"owner_id": uid, "name": "ci-probe-381", "image_url": "https://example.invalid/s.png"},
       "/rest/v1/stamps?select=id&owner_id=eq." + uid, "/rest/v1/stamps?select=id")

    # ٣٨٢ starred_messages — لازم رسالة DM موجودة
    if peer:
        st, dm = call("/rest/v1/direct_messages", "POST",
                      {"sender_id": uid, "recipient_id": peer, "body": "ci-probe-382"}, TOKEN)
        dm_id = dm[0]["id"] if st in (200, 201) and isinstance(dm, list) and dm else None
        if dm_id:
            CLEANUP.append("direct_messages:" + dm_id)
            st, made = call("/rest/v1/starred_messages", "POST", {"user_id": uid, "message_id": dm_id})
            ok = st in (200, 201)
            print("RW_STARRED_MESSAGES_CREATE=%s" % ("ok" if ok else "http_%d %s" % (st, msg(made))))
            st2, back = call("/rest/v1/starred_messages?select=message_id&user_id=eq." + uid +
                             "&message_id=eq." + dm_id)
            got = st2 == 200 and isinstance(back, list) and back
            print("RW_STARRED_MESSAGES_READBACK=%s" % ("ok" if got else "http_%d" % st2))
            st3, _ = call("/rest/v1/starred_messages?user_id=eq." + uid + "&message_id=eq." + dm_id, "DELETE")
            st4, gone = call("/rest/v1/starred_messages?select=message_id&user_id=eq." + uid +
                             "&message_id=eq." + dm_id)
            okd = st3 in (200, 204) and st4 == 200 and isinstance(gone, list) and not gone
            print("RW_STARRED_MESSAGES_DELETE=%s" % ("ok" if okd else "http_%d" % st3))
            print("RW_STARRED_MESSAGES_OK=%d" % (1 if (got and okd) else 0))

    # ٣٨٤ get_post_insights — على بوست بتاعي، ولازم يرفض بوست حد تاني
    st, mine = call("/rest/v1/posts", "POST", {"author_id": uid, "body": "ci-probe-384"}, TOKEN)
    my_post = mine[0]["id"] if st in (200, 201) and isinstance(mine, list) and mine else None
    if my_post:
        CLEANUP.append("posts:" + my_post)
        st, ins = rpc("get_post_insights", {"p_post": my_post})
        print("GET_POST_INSIGHTS_OK=%s (http_%d %s)" % ("1" if st == 200 and isinstance(ins, dict) else "0", st, msg(ins)))
        if peer:
            st, other = call("/rest/v1/posts?select=id&author_id=eq." + peer + "&limit=1")
            if st == 200 and isinstance(other, list) and other:
                st2, res2 = rpc("get_post_insights", {"p_post": other[0]["id"]})
                print("GET_POST_INSIGHTS_FOREIGN_DENIED=%s (http_%d)" % ("yes" if st2 not in (200, 201) else "no", st2))

    # ٣٨٥ majlis_reports
    if peer:
        rw("MAJLIS_REPORTS", "majlis_reports", {"reporter_id": uid, "reason": "ci-probe-385"},
           "/rest/v1/majlis_reports?select=id&reporter_id=eq." + uid, "/rest/v1/majlis_reports?select=id")

    # ٣٨٦ taggable_ids — دالة
    if peer:
        st, ids = rpc("taggable_ids", {"p_ids": [peer]})
        print("TAGGABLE_IDS_OK=%s (http_%d %s)" % ("1" if st == 200 and isinstance(ids, list) else "0", st, msg(ids)))

    # ٣٨٧ comment_reactions
    if my_post:
        st, cm = call("/rest/v1/comments", "POST",
                      {"author_id": uid, "post_id": my_post, "body": "ci-probe-387"}, TOKEN)
        cid = cm[0]["id"] if st in (200, 201) and isinstance(cm, list) and cm else None
        if cid:
            CLEANUP.append("comments:" + cid)
            rw("COMMENT_REACTIONS", "comment_reactions", {"user_id": uid, "comment_id": cid, "type": "like"},
               "/rest/v1/comment_reactions?select=id&user_id=eq." + uid, "/rest/v1/comment_reactions?select=id")

    # ٣٧٦ voice-token: توكن غرفة بجلسة QA (مفيش توليد ولا استهلاك)
    # العقد من RN: body = {kind:'live'|'council', id:<roomId>, exclude?, action?, target?}
    st, room = call("/rest/v1/majlis_rooms", "POST",
                    {"host_id": uid, "title": "ci probe room 7", "visibility": "private",
                     "is_live": True, "status": "live", "kind": "voice", "settings": {"qa": True}}, TOKEN)
    room7 = room[0]["id"] if st in (200, 201) and isinstance(room, list) and room else None
    if room7:
        CLEANUP.append("majlis_rooms:" + room7)
        st, vt = call(None, "POST", {"kind": "live", "id": room7}, raw_url=BASE + "/functions/v1/voice-token")
        has_token = st == 200 and isinstance(vt, dict) and any(k in vt for k in ("token", "access_token", "url"))
        print("EF_VOICE_TOKEN_WITH_SESSION=%s (http_%d keys=%s)" % (
            "ok" if has_token else "no_token", st, ",".join(sorted(vt.keys()))[:120] if isinstance(vt, dict) else msg(vt)))
    else:
        print("EF_VOICE_TOKEN_WITH_SESSION=no_room http_%d" % st)

    # ٣٧٩/٣٨٠ — Edge Functions: مسار الرفض بس، ممنوع أي توليد
    for ef in ("voice-token", "ai-job-worker", "ai-tts"):
        st, body = call(None, "POST", {"ci": "probe"}, token=ANON,
                        raw_url=BASE + "/functions/v1/" + ef)
        print("EF_%s_NO_AUTH=%s (http_%d)" % (ef.upper().replace("-", "_"),
                                              "rejected" if st in (401, 403) else "open_%d" % st, st))

    # ٣٨٣ captions — هل موجود أصلًا؟
    st, body = call("/rest/v1/captions?select=id&limit=1")
    print("CAPTIONS_TABLE=%s" % ("exists" if st in (200, 206) else "http_%d" % st))

    for item in list(CLEANUP):
        table, rid = item.split(":", 1)
        st, _ = call("/rest/v1/%s?id=eq.%s" % (table, rid), "DELETE")
        st2, left = call("/rest/v1/%s?select=id&id=eq.%s" % (table, rid))
        gone = st in (200, 204) and st2 == 200 and isinstance(left, list) and not left
        print("RW7_CLEAN_%s=%s" % (table, "ok" if gone else "left"))
    print("RW7_CLEANUP=%s" % (",".join(CLEANUP) if CLEANUP else "none"))
    return 0


if __name__ == "__main__":
    sys.exit(main())
