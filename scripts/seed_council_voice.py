#!/usr/bin/env python3
"""يجهّز غرفة المجلس اللي اللقطات بتفتحها: لازم تبقى live والحساب الاختباري عضو فيها،
وإلا شاشة المجلس مش بتطلب صوت أصلًا ومفيش أي ماركر WanasVoice.

بيطبع:
  COUNCIL_ROOM id=... live=... status=...
  COUNCIL_MEMBER ok=... http=...
  COUNCIL_SET_LIVE ok=... http=...
  COUNCIL_READY ok=true|false room=...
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


def req(path, data=None, headers=None, method=None):
    h = {"apikey": ANON, "Content-Type": "application/json"}
    h.update(headers or {})
    body = json.dumps(data).encode() if data is not None else None
    r = urllib.request.Request(BASE + path, data=body, headers=h, method=method or ("POST" if body else "GET"))
    try:
        with urllib.request.urlopen(r, timeout=45) as resp:
            return resp.status, resp.read().decode("utf8", "ignore")
    except urllib.error.HTTPError as e:
        return e.code, e.read().decode("utf8", "ignore")


s, d = req("/auth/v1/token?grant_type=password", {"email": EMAIL, "password": PASSWORD})
if s != 200:
    print("COUNCIL_LOGIN_FAILED", s, str(d)[:160])
    sys.exit(0)
j = json.loads(d)
tok, uid = j["access_token"], j["user"]["id"]
auth = {"Authorization": "Bearer " + tok, "Prefer": "return=representation"}

# نفس اختيار pick_route_ids.py عشان نشتغل على نفس الغرفة اللي اللقطة هتفتحها
s, d = req("/rest/v1/majlis_rooms?select=id,title,is_live,status&status=neq.ended&limit=1", headers=auth)
if s != 200 or not json.loads(d or "[]"):
    print("COUNCIL_NO_ROOM http=" + str(s) + " " + str(d)[:160])
    sys.exit(0)
room = json.loads(d)[0]
rid = room["id"]
print("COUNCIL_ROOM id=%s live=%s status=%s" % (rid, room.get("is_live"), room.get("status")))

# ١) العضوية
s, d = req("/rest/v1/majlis_members?select=user_id&room_id=eq." + rid + "&user_id=eq." + uid, headers=auth)
member = s == 200 and bool(json.loads(d or "[]"))
print("COUNCIL_MEMBER ok=%s http=%s" % (str(member).lower(), s))
if not member:
    s2, d2 = req("/rest/v1/majlis_members", {"room_id": rid, "user_id": uid}, headers=auth)
    ok2 = s2 in (200, 201)
    print("COUNCIL_MEMBER_ADD ok=%s http=%s %s" % (str(ok2).lower(), s2, str(d2)[:120]))
    member = ok2

# ٢) حالة اللايف
if not room.get("is_live") or room.get("status") == "ended":
    s3, d3 = req("/rest/v1/majlis_rooms?id=eq." + rid, {"is_live": True, "status": "live"}, headers=auth)
    print("COUNCIL_SET_LIVE ok=%s http=%s %s" % (str(s3 in (200, 204)).lower(), s3, str(d3)[:120]))

# ٣) تحقق نهائي بقراءة تانية
s, d = req("/rest/v1/majlis_rooms?select=is_live,status&id=eq." + rid, headers=auth)
live = s == 200 and json.loads(d or "[]") and json.loads(d)[0].get("is_live") is True
print("COUNCIL_READY ok=%s room=%s live=%s member=%s"
      % (str(bool(live and member)).lower(), rid, str(bool(live)).lower(), str(bool(member)).lower()))
