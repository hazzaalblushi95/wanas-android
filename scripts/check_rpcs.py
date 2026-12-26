#!/usr/bin/env python3
"""بنود الـRPC (٣٠٩ · ٣١٠ · ٣١٤ · ٣١٥ · ٣١٦ · ٣١٨ · ٣٢٠) — نداء حقيقي بجلسة مستخدم.

كل نداء بيتحقق من النتيجة الصح، وكمان من رفض الحالة الغلط (ملكية/قيمة/كود).
الماركرز: REMIX_GET_OK · REMIX_SET_OK · POST_MUSIC_OK · POST_MUSIC_FOREIGN_DENIED ·
          POST_VIEW_OK · MSG_SETTINGS_OK · MSG_SETTINGS_BAD_REJECTED ·
          SQUAD_CREATE_OK · SQUAD_JOIN_OK · SQUAD_BADCODE_REJECTED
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


def rpc(name, payload=None, token=None):
    return call("/rest/v1/rpc/" + name, "POST", payload or {}, token)


def msg(body):
    if isinstance(body, dict):
        return str(body.get("message") or body.get("code") or body)[:140]
    return str(body)[:140]


def main():
    global TOKEN
    email, password = os.environ.get("QA_EMAIL"), os.environ.get("QA_PASSWORD")
    if not email or not password:
        print("RPC_NO_CREDS")
        return 0
    st, auth = call("/auth/v1/token?grant_type=password", "POST", {"email": email, "password": password})
    TOKEN = auth.get("access_token") if isinstance(auth, dict) else None
    uid = (auth.get("user") or {}).get("id") if isinstance(auth, dict) else None
    if not TOKEN or not uid:
        print("RPC_SIGNIN_FAILED http_%d" % st)
        return 0
    print("RPC_UID_OK=1")

    # ٣٠٩/٣١٠ — remix_settings_get / set
    st, got = rpc("remix_settings_get")
    print("REMIX_GET=%s" % ("ok" if st == 200 and isinstance(got, dict) and "allow" in got else "http_%d %s" % (st, msg(got))))
    st, setres = rpc("remix_settings_set", {"p_allow": False, "p_auto": True})
    st2, after = rpc("remix_settings_get")
    persisted = st == 200 and st2 == 200 and isinstance(after, dict) \
        and after.get("allow") is False and after.get("auto_approve") is True
    print("REMIX_SET_OK=%s" % ("1" if persisted else "0"))
    rpc("remix_settings_set", {"p_allow": True, "p_auto": False})

    # ٣١٤ — patch_post_music: على بوست بتاعي ok، وعلى بوست حد تاني مرفوض
    st, made = call("/rest/v1/posts", "POST", {"author_id": uid, "body": "ci-probe-314"}, TOKEN)
    mine = made[0]["id"] if st in (200, 201) and isinstance(made, list) and made else None
    if mine:
        CLEANUP.append("posts:" + mine)
        st, res = rpc("patch_post_music", {"p_post": mine, "p_patch": {"track": "ci-probe"}})
        print("POST_MUSIC_OK=%s" % ("1" if st == 200 and isinstance(res, dict) and res.get("track") == "ci-probe" else "0 http_%d %s" % (st, msg(res))))
    else:
        print("POST_MUSIC_OK=0 (تعذر إنشاء بوست للاختبار)")

    st, others = call("/rest/v1/posts?select=id,author_id&author_id=neq." + uid + "&limit=1")
    foreign = others[0]["id"] if st == 200 and isinstance(others, list) and others else None
    if foreign:
        st, res = rpc("patch_post_music", {"p_post": foreign, "p_patch": {"track": "ci-probe"}})
        denied = st not in (200, 201) and "not allowed" in msg(res)
        print("POST_MUSIC_FOREIGN_DENIED=%s (http_%d)" % ("yes" if denied else "no", st))

        # ٣١٥ — record_post_view
        st, res = rpc("record_post_view", {"p_post": foreign})
        st2, views = call("/rest/v1/post_views?select=post_id,views&post_id=eq." + foreign, token=TOKEN)
        seen = st2 == 200 and isinstance(views, list) and len(views) >= 1
        print("POST_VIEW_OK=%s (rpc_http_%d rows=%s)" % ("1" if (st in (200, 204) and seen) else "0", st, len(views) if isinstance(views, list) else "-"))
    else:
        print("POST_MUSIC_FOREIGN_DENIED=skip_no_foreign_post")
        print("POST_VIEW_OK=0")

    # ٣١٦ — set_message_settings
    st, _ = rpc("set_message_settings", {"p_who": "friends"})
    st2, row = call("/rest/v1/message_settings?select=who_can_message&user_id=eq." + uid, token=TOKEN)
    saved = st2 == 200 and isinstance(row, list) and row and row[0].get("who_can_message") == "friends"
    print("MSG_SETTINGS_OK=%s" % ("1" if (st == 204 or st == 200) and saved else "0"))
    st, bad = rpc("set_message_settings", {"p_who": "everyone_i_know"})
    print("MSG_SETTINGS_BAD_REJECTED=%s (http_%d %s)" % ("yes" if st not in (200, 204) and "bad value" in msg(bad) else "no", st, msg(bad)))
    rpc("set_message_settings", {"p_who": "everyone"})

    # ٣١٨/٣٢٠ — create_squad / join_squad_by_code
    st, made = rpc("create_squad", {"p_name": "ci probe squad", "p_emoji": "🌙", "p_theme": "masri", "p_max": 5})
    squad = made if st == 200 and isinstance(made, str) else None
    print("SQUAD_CREATE_OK=%s" % ("1" if squad else "0 http_%d %s" % (st, msg(made))))
    if squad:
        CLEANUP.append("squads:" + squad)
        st, rows = call("/rest/v1/squads?select=id,invite_code&id=eq." + squad, token=TOKEN)
        code = rows[0].get("invite_code") if st == 200 and isinstance(rows, list) and rows else None
        if code:
            st, joined = rpc("join_squad_by_code", {"p_code": code})
            print("SQUAD_JOIN_OK=%s" % ("1" if st == 200 and joined == squad else "0 http_%d %s" % (st, msg(joined))))
        st, bad = rpc("join_squad_by_code", {"p_code": "ZZZZZZZZ"})
        print("SQUAD_BADCODE_REJECTED=%s (http_%d %s)" % ("yes" if st not in (200, 201) and "SQUAD_NOT_FOUND" in msg(bad) else "no", st, msg(bad)))

    for item in list(CLEANUP):
        table, rid = item.split(":", 1)
        st, _ = call("/rest/v1/%s?id=eq.%s" % (table, rid), "DELETE")
        st2, left = call("/rest/v1/%s?select=id&id=eq.%s" % (table, rid))
        gone = st in (200, 204) and st2 == 200 and isinstance(left, list) and not left
        print("RPC_CLEAN_%s=%s" % (table, "ok" if gone else "left"))

    print("RPC_CLEANUP=%s" % (",".join(CLEANUP) if CLEANUP else "none"))
    return 0


if __name__ == "__main__":
    sys.exit(main())
