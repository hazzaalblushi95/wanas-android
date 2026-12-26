#!/usr/bin/env python3
"""الدفعة التالتة (بنود ٣٢٢–٣٣٣) — قراءة/كتابة/حذف بجلسة مستخدم + open_capsule.

الماركرز: RW_<TABLE>_READ / _CREATE / _READBACK / _DELETE / _OK=1
          MORNING_QUESTIONS_READONLY · OPEN_CAPSULE_OK / _FUTURE_REJECTED / _FOREIGN_REJECTED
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
    global TOKEN
    email, password = os.environ.get("QA_EMAIL"), os.environ.get("QA_PASSWORD")
    if not email or not password:
        print("RW3_NO_CREDS")
        return 0
    st, auth = call("/auth/v1/token?grant_type=password", "POST", {"email": email, "password": password})
    TOKEN = auth.get("access_token") if isinstance(auth, dict) else None
    uid = (auth.get("user") or {}).get("id") if isinstance(auth, dict) else None
    if not TOKEN or not uid:
        print("RW3_SIGNIN_FAILED http_%d" % st)
        return 0
    print("RW3_UID_OK=1")

    # مستخدم حقيقي (مش بروفايل وهمي) + بوست مقروء
    st, authors = call("/rest/v1/posts?select=author_id,id&author_id=neq." + uid + "&limit=20")
    peer, foreign_post = None, None
    if st == 200 and isinstance(authors, list):
        for a in authors:
            cand = a.get("author_id")
            if not cand:
                continue
            st2, ok = call("/rest/v1/profiles?select=id&id=eq." + cand)
            if st2 == 200 and isinstance(ok, list) and ok:
                peer = cand
                foreign_post = a.get("id")
                break
    st, mine = call("/rest/v1/posts", "POST", {"author_id": uid, "body": "ci-probe-333"}, TOKEN)
    my_post = mine[0]["id"] if st in (200, 201) and isinstance(mine, list) and mine else None
    if my_post:
        CLEANUP.append("posts:" + my_post)

    # شلّة للاختبار (create_squad بيدخل العضو نفسه كمان)
    st, squad = rpc("create_squad", {"p_name": "ci probe squad 3", "p_emoji": "🌙", "p_theme": "masri", "p_max": 5})
    squad_id = squad if st == 200 and isinstance(squad, str) else None
    print("RW3_SQUAD=%s" % ("ok" if squad_id else "http_%d %s" % (st, msg(squad))))
    conv_id = None
    if squad_id:
        st, rows = call("/rest/v1/squads?select=id,conversation_id&id=eq." + squad_id)
        if st == 200 and isinstance(rows, list) and rows:
            conv_id = rows[0].get("conversation_id")

    steps = [
        ("MORNING_CHEERS", "morning_cheers", {"user_id": uid},
         "/rest/v1/morning_cheers?select=id&user_id=eq." + uid, "/rest/v1/morning_cheers?select=id"),
        ("WELLBEING_SESSIONS", "wellbeing_sessions", {"user_id": uid, "minutes": 5},
         "/rest/v1/wellbeing_sessions?select=id&user_id=eq." + uid, "/rest/v1/wellbeing_sessions?select=id"),
        ("WELLBEING_SETTINGS", "wellbeing_settings",
         {"user_id": uid, "enabled": True, "daily_limit_minutes": 60, "break_after_minutes": 20},
         "/rest/v1/wellbeing_settings?select=id&user_id=eq." + uid, "/rest/v1/wellbeing_settings?select=id"),
        ("POST_PREFS", "post_prefs", {"user_id": uid, "post_id": my_post, "kind": "read"},
         "/rest/v1/post_prefs?select=id&user_id=eq." + uid, "/rest/v1/post_prefs?select=id"),
    ]
    if my_post:
        steps.append(("POST_REACTIONS", "post_reactions",
                      {"post_id": my_post, "user_id": uid, "reaction": "like"},
                      "/rest/v1/post_reactions?select=id&user_id=eq." + uid, "/rest/v1/post_reactions?select=id"))
    if squad_id:
        steps.append(("SQUADS", "squads",
                      {"name": "ci probe squad 3b", "owner_id": uid, "max_members": 5},
                      "/rest/v1/squads?select=id&owner_id=eq." + uid, "/rest/v1/squads?select=id"))
        pass
        steps.append(("SQUAD_INVITES", "squad_invites",
                      {"squad_id": squad_id, "invitee_id": uid, "inviter_id": uid, "status": "pending"},
                      "/rest/v1/squad_invites?select=id&invitee_id=eq." + uid, "/rest/v1/squad_invites?select=id"))
    if conv_id:
        steps.append(("GROUP_MESSAGES", "group_messages",
                      {"conversation_id": conv_id, "sender_id": uid, "body": "ci-probe-332"},
                      "/rest/v1/group_messages?select=id&sender_id=eq." + uid, "/rest/v1/group_messages?select=id"))
    else:
        print("RW_GROUP_MESSAGES_READ=no_conversation")
    # thank_cards: الجدول مافيهوش سياسة حذف للمستخدم، فالبند اتقفل بدليل ران 52021476626
    # (CREATE/READBACK/OK=1) وبنكتفي بالقراءة هنا عشان مايفضلش صف تجريبي كل ران.
    st, tc = call("/rest/v1/thank_cards?select=id&sender_id=eq." + uid)
    print("RW_THANK_CARDS_READ=%s" % (len(tc) if st == 200 and isinstance(tc, list) else "http_%d" % st))

    # squad_members: شلّة فاضية تانية (create_squad بيضيف المالك كعضو، فالانضمام التاني تكرار)
    st, squad2 = rpc("create_squad", {"p_name": "ci probe squad 3c", "p_emoji": "🌙", "p_theme": "masri", "p_max": 5})
    squad2_id = squad2 if st == 200 and isinstance(squad2, str) else None
    if squad2_id:
        st, _ = call("/rest/v1/squad_members?squad_id=eq." + squad2_id + "&user_id=eq." + uid, "DELETE")
        steps.append(("SQUAD_MEMBERS", "squad_members",
                      {"squad_id": squad2_id, "user_id": uid, "role": "member"},
                      "/rest/v1/squad_members?select=id&user_id=eq." + uid, "/rest/v1/squad_members?select=id"))
    else:
        print("RW_SQUAD_MEMBERS_READ=no_squad")

    for key, table, payload, read_path, delete_path in steps:
        try:
            rw(key, table, payload, read_path, delete_path)
        except Exception as e:  # noqa: BLE001
            print("RW_%s_ERROR %s" % (key, e))

    # morning_questions: قراءة بس بالتصميم
    st, rows = call("/rest/v1/morning_questions?select=id,question&limit=5")
    print("RW_MORNING_QUESTIONS_READ=%s" % (len(rows) if st == 200 and isinstance(rows, list) else "http_%d" % st))
    st, made = call("/rest/v1/morning_questions", "POST", {"question": "ci probe"})
    print("MORNING_QUESTIONS_READONLY=%s (http_%d)" % ("yes" if st in (401, 403) else "no", st))

    # open_capsule: نجاح لميعاد فات · رفض لميعاد مستقبلي · رفض لكبسولة حد تاني
    st, made = call("/rest/v1/memory_capsules", "POST",
                    {"owner_id": uid, "title": "ci open capsule", "body": "ci-probe-324",
                     "open_at": "2020-01-01T00:00:00Z"}, TOKEN)
    past_id = made[0]["id"] if st in (200, 201) and isinstance(made, list) and made else None
    if past_id:
        CLEANUP.append("memory_capsules:" + past_id)
        st, res = rpc("open_capsule", {"p_id": past_id})
        st2, row = call("/rest/v1/memory_capsules?select=opened_at&id=eq." + past_id, token=TOKEN)
        opened = st2 == 200 and isinstance(row, list) and row and row[0].get("opened_at")
        print("OPEN_CAPSULE_OK=%s" % ("1" if st in (200, 204) and opened else "0 http_%d %s" % (st, msg(res))))
    st, made = call("/rest/v1/memory_capsules", "POST",
                    {"owner_id": uid, "title": "ci future capsule", "body": "ci-probe-324f",
                     "open_at": "2099-01-01T00:00:00Z"}, TOKEN)
    fut_id = made[0]["id"] if st in (200, 201) and isinstance(made, list) and made else None
    if fut_id:
        CLEANUP.append("memory_capsules:" + fut_id)
        st, res = rpc("open_capsule", {"p_id": fut_id})
        print("OPEN_CAPSULE_FUTURE_REJECTED=%s (http_%d %s)" % ("yes" if st not in (200, 204) else "no", st, msg(res)))
    st, others = call("/rest/v1/memory_capsules?select=id&owner_id=neq." + uid + "&limit=1")
    if st == 200 and isinstance(others, list) and others:
        st, res = rpc("open_capsule", {"p_id": others[0]["id"]})
        print("OPEN_CAPSULE_FOREIGN_REJECTED=%s (http_%d %s)" % ("yes" if st not in (200, 204) else "no", st, msg(res)))
    else:
        print("OPEN_CAPSULE_FOREIGN_REJECTED=skip_no_foreign_capsule")

    # تنظيف: الشلّة (وحذفها بيشيل الأعضاء) + أي صف تجريبي
    if squad2_id:
        st, _ = call("/rest/v1/squad_members?squad_id=eq." + squad2_id, "DELETE")
        st, _ = call("/rest/v1/squads?id=eq." + squad2_id, "DELETE")
    if squad_id:
        st, _ = call("/rest/v1/squad_members?squad_id=eq." + squad_id, "DELETE")
        st, _ = call("/rest/v1/squads?id=eq." + squad_id, "DELETE")
        st2, left = call("/rest/v1/squads?select=id&id=eq." + squad_id)
        print("RW3_SQUAD_CLEAN=%s" % ("ok" if st in (200, 204) and isinstance(left, list) and not left else "left"))
    for item in list(CLEANUP):
        table, rid = item.split(":", 1)
        st, _ = call("/rest/v1/%s?id=eq.%s" % (table, rid), "DELETE")
        st2, left = call("/rest/v1/%s?select=id&id=eq.%s" % (table, rid))
        gone = st in (200, 204) and st2 == 200 and isinstance(left, list) and not left
        print("RW3_CLEAN_%s=%s" % (table, "ok" if gone else "left"))

    print("RW3_CLEANUP=%s" % (",".join(CLEANUP) if CLEANUP else "none"))
    return 0


if __name__ == "__main__":
    sys.exit(main())
