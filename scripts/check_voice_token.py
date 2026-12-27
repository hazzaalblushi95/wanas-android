#!/usr/bin/env python3
"""يفتح لايف حقيقي ويطلب توكن LiveKit من دالة السيرفر — يثبت إن الصوت بيتوصل من ناحية السيرفر.

الماركرات:
  VOICE_LIVE_CREATED ok=true id=…        — الصف اتكتب
  VOICE_TOKEN ok=true kind=live room=… url_host=… token_len=…   — الدالة رجّعت توكن سليم
  VOICE_TOKEN ok=false reason=…          — مفيش توكن (وده اللي بيخلي «الصوت لسه ما اتوصلش»)
"""
import json, os, sys, urllib.request, urllib.error

BASE = "https://jsahypfghttityckdkpu.supabase.co"
ANON = os.environ.get("SUPABASE_ANON") or open(
    "app/src/main/java/app/wanas/data/Supabase.kt", encoding="utf8"
).read().split('SUPABASE_ANON = "')[1].split('"')[0]
EMAIL = os.environ.get("QA_EMAIL", "")
PASSWORD = os.environ.get("QA_PASSWORD", "")

if not EMAIL or not PASSWORD:
    print("SKIP: محتاج QA_EMAIL/QA_PASSWORD")
    sys.exit(0)


def call(path, data=None, headers=None, method=None):
    h = {"apikey": ANON, "Content-Type": "application/json"}
    h.update(headers or {})
    body = json.dumps(data).encode() if data is not None else None
    r = urllib.request.Request(BASE + path, data=body, headers=h, method=method or ("POST" if body else "GET"))
    try:
        with urllib.request.urlopen(r, timeout=45) as resp:
            return resp.status, resp.read().decode("utf8", "ignore")
    except urllib.error.HTTPError as e:
        return e.code, e.read().decode("utf8", "ignore")


s, d = call("/auth/v1/token?grant_type=password", {"email": EMAIL, "password": PASSWORD})
if s != 200:
    print("VOICE_LOGIN_FAILED", s, str(d)[:160])
    sys.exit(1)
j = json.loads(d)
tok = j["access_token"]
auth = {"Authorization": "Bearer " + tok}

# ١) لايف جديد — نفس RPC اللي RN بينده
s, d = call("/rest/v1/rpc/start_live", {"p_title": "لايف اختبار الصوت", "p_visibility": "public"}, headers=auth)
live_id = ""
if s in (200, 201):
    try:
        v = json.loads(d) if d.strip() else None
        if isinstance(v, dict):
            live_id = v.get("id") or v.get("session_id") or ""
        elif isinstance(v, str):
            live_id = v.strip('"')
        elif isinstance(v, list) and v:
            live_id = (v[0] or {}).get("id", "") if isinstance(v[0], dict) else str(v[0])
    except Exception:
        live_id = ""
print("VOICE_LIVE_CREATED ok=" + ("true" if live_id else "false") + " id=" + str(live_id) + " http=" + str(s))
if not live_id:
    print("VOICE_START_LIVE_BODY", str(d)[:200])
    # جرّب نلاقي جلسة لايف مفتوحة أصلًا
    s2, d2 = call("/rest/v1/live_sessions?select=id&status=eq.live&limit=1", headers=auth)
    if s2 == 200:
        rows = json.loads(d2)
        if rows:
            live_id = rows[0]["id"]
            print("VOICE_LIVE_REUSED id=" + live_id)

# نفس جلسة اللايف دي هي اللي هتتفتح في لقطة الصوت (المضيف = الحساب الاختباري → بيتصل تلقائي)
genv = os.environ.get("GITHUB_ENV")
if genv and live_id:
    with open(genv, "a", encoding="utf8") as f:
        f.write("LIVE=" + live_id + "\n")
    print("VOICE_LIVE_EXPORTED id=" + live_id)

# ٢) توكن LiveKit
def token_for(kind, rid):
    s, d = call("/functions/v1/voice-token", {"kind": kind, "id": rid}, headers=auth)
    if s not in (200, 201):
        print("VOICE_TOKEN ok=false kind=" + kind + " http=" + str(s) + " body=" + str(d)[:160])
        return False
    try:
        o = json.loads(d)
    except Exception:
        print("VOICE_TOKEN ok=false kind=" + kind + " reason=bad_json")
        return False
    tk = o.get("token") or o.get("access_token") or ""
    url = o.get("url") or o.get("server_url") or ""
    if not tk or not url:
        print("VOICE_TOKEN ok=false kind=" + kind + " reason=missing_fields " + str(d)[:160])
        return False
    host = url.split("://")[-1].split("/")[0]
    print("VOICE_TOKEN ok=true kind=" + kind + " room=" + str(o.get("room")) +
          " url_host=" + host + " token_len=" + str(len(tk)))
    return True

ok_live = token_for("live", live_id) if live_id else False

# ٣) المجلس: غرفة موجودة
s, d = call("/rest/v1/majlis_rooms?select=id&status=neq.ended&limit=1", headers=auth)
room_id = ""
if s == 200:
    rows = json.loads(d)
    if rows:
        room_id = rows[0]["id"]
if room_id:
    token_for("council", room_id)
else:
    print("VOICE_TOKEN ok=false kind=council reason=no_room")

print("VOICE_CHECK_DONE live_ok=" + ("true" if ok_live else "false"))
