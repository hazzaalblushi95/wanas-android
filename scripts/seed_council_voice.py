#!/usr/bin/env python3
"""يجهّز غرفة مجلس تقدر فعلاً تشغّل الصوت: الحساب الاختباري لازم يبقى **مضيف** الغرفة
(تعديل is_live محمي بـRLS للمضيف بس — 42501 لأي حد تاني)، والغرفة live، والعضوية موجودة.

بيطبع:
  COUNCIL_ROOM id=... host=... live=...
  COUNCIL_ROOM_CREATED ok=... http=...
  COUNCIL_MEMBER ok=... http=...
  COUNCIL_SET_LIVE ok=... http=...
  COUNCIL_READY ok=true|false room=...

ولو $GITHUB_ENV موجود، بيكتب ROOM=<id> فيه عشان pick_route_ids.py يفتح نفس الغرفة.
"""
import json, os, sys, urllib.request, urllib.error

BASE = "https://jsahypfghttityckdkpu.supabase.co"
ANON = os.environ.get("SUPABASE_ANON") or open(
    "app/src/main/java/app/wanas/data/Supabase.kt", encoding="utf8"
).read().split('SUPABASE_ANON = "')[1].split('"')[0]
EMAIL = os.environ.get("QA_EMAIL", "")
PASSWORD = os.environ.get("QA_PASSWORD", "")
TITLE = "مجلس اختبار الصوت"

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

# ١) غرفة اختبار موجودة ومضيفها الحساب ده؟
rid, room = "", None
s, d = req("/rest/v1/majlis_rooms?select=id,is_live,status,host_id&host_id=eq." + uid
           + "&status=neq.ended&order=created_at.desc&limit=1", headers=auth)
if s == 200 and json.loads(d or "[]"):
    room = json.loads(d)[0]
    rid = room["id"]
    print("COUNCIL_ROOM id=%s host=qa live=%s status=%s" % (rid, room.get("is_live"), room.get("status")))

# ٢) مفيش → نعمل واحدة (كمضيف)
if not rid:
    s2, d2 = req("/rest/v1/majlis_rooms", {
        "title": TITLE, "topic": "اختبار الصوت", "host_id": uid,
        "is_live": True, "status": "live", "visibility": "public", "kind": "voice",
    }, headers=auth)
    print("COUNCIL_ROOM_CREATED ok=%s http=%s %s" % (str(s2 in (200, 201)).lower(), s2, str(d2)[:160]))
    if s2 in (200, 201):
        row = json.loads(d2)
        rid = (row[0] if isinstance(row, list) else row).get("id", "")
        room = {"is_live": True, "status": "live"}

if not rid:
    print("COUNCIL_READY ok=false room= (مفيش غرفة)")
    sys.exit(0)

# ٣) العضوية
s, d = req("/rest/v1/majlis_members?select=user_id&room_id=eq." + rid + "&user_id=eq." + uid, headers=auth)
member = s == 200 and bool(json.loads(d or "[]"))
if not member:
    s3, d3 = req("/rest/v1/majlis_members", {"room_id": rid, "user_id": uid}, headers=auth)
    member = s3 in (200, 201)
    print("COUNCIL_MEMBER_ADD ok=%s http=%s %s" % (str(member).lower(), s3, str(d3)[:120]))
print("COUNCIL_MEMBER ok=%s http=%s" % (str(member).lower(), s))

# ٤) الحالة live (مسموح لأن الحساب مضيف)
if not (room or {}).get("is_live") or (room or {}).get("status") == "ended":
    # PATCH صريح — req() بيختار POST لو فيه body، وده كان بيعمل INSERT ناقص host_id → 42501
    s4, d4 = req("/rest/v1/majlis_rooms?id=eq." + rid, {"is_live": True, "status": "live"},
                 headers=auth, method="PATCH")
    print("COUNCIL_SET_LIVE ok=%s http=%s %s" % (str(s4 in (200, 204)).lower(), s4, str(d4)[:120]))

# ٥) تحقق بقراءة تانية
s, d = req("/rest/v1/majlis_rooms?select=is_live,status&id=eq." + rid, headers=auth)
rows = json.loads(d or "[]") if s == 200 else []
live = bool(rows) and rows[0].get("is_live") is True and rows[0].get("status") != "ended"
print("COUNCIL_READY ok=%s room=%s live=%s member=%s"
      % (str(bool(live and member)).lower(), rid, str(live).lower(), str(member).lower()))

# ٦) نفس الغرفة تتفتح في اللقطة
genv = os.environ.get("GITHUB_ENV")
if genv and rid:
    with open(genv, "a", encoding="utf8") as f:
        f.write("ROOM=" + rid + "\n")
    print("COUNCIL_ROOM_EXPORTED room=" + rid)
