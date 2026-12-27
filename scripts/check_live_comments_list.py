#!/usr/bin/env python3
"""يثبت `live_comments_list` الحقيقية: بث شغال بيرجّع تعليقاته، وبعد الإقفال بيرجّع صفر.

الماركرز:
  LCL_CREATE=ok|http_…        فتح بث
  LCL_COMMENT=ok|http_…       كتب تعليق عبر live_comment
  LCL_LIVE_ROWS=N             عدد الصفوف والبث شغال (لازم > 0)
  LCL_LIVE_HAS_BODY=ok|no     نص التعليق رجع فعلًا
  LCL_ENDED_ROWS=N            عدد الصفوف بعد end_live (لازم 0)
  LCL_COLS=…                  الأعمدة اللي رجعت
  LIVE_COMMENTS_LIST_OK=1|0
"""
import json, os, sys, urllib.error, urllib.parse, urllib.request

BASE = "https://jsahypfghttityckdkpu.supabase.co"
ANON = os.environ.get("SUPABASE_ANON") or open(
    "app/src/main/java/app/wanas/data/Supabase.kt", encoding="utf8"
).read().split('SUPABASE_ANON = "')[1].split('"')[0]
EMAIL = os.environ.get("QA_EMAIL", "")
PASSWORD = os.environ.get("QA_PASSWORD", "")
BODY = "ci probe live comment list"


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


def verdict(code):
    return "ok" if code in (200, 201, 204) else "http_" + str(code)


if not EMAIL or not PASSWORD:
    print("SKIP: محتاج QA_EMAIL/QA_PASSWORD")
    sys.exit(0)

s, d = req("/auth/v1/token?grant_type=password", {"email": EMAIL, "password": PASSWORD})
if s != 200:
    print("LCL_LOGIN_FAILED", s, str(d)[:140])
    print("LIVE_COMMENTS_LIST_OK=0")
    sys.exit(0)
auth = {"Authorization": "Bearer " + json.loads(d)["access_token"]}

# ١) بث جديد
s, d = req("/rest/v1/rpc/start_live", {"p_title": "لايف تعليقات CI", "p_visibility": "public"}, headers=auth)
sid = ""
if s in (200, 201):
    try:
        v = json.loads(d) if d.strip() else None
        if isinstance(v, dict):
            sid = v.get("id") or v.get("session_id") or ""
        elif isinstance(v, str):
            sid = v.strip('"')
        elif isinstance(v, list) and v and isinstance(v[0], dict):
            sid = v[0].get("id", "")
    except Exception:
        sid = ""
print("LCL_CREATE=%s id=%s" % (verdict(s), sid))

if not sid:
    print("LIVE_COMMENTS_LIST_OK=0 no_session")
    sys.exit(0)

# ٢) تعليق حقيقي
s, d = req("/rest/v1/rpc/live_comment", {"p_id": sid, "p_body": BODY}, headers=auth)
print("LCL_COMMENT=%s (%s)" % (verdict(s), str(d)[:80]))

# ٣) القراءة والبث شغال
s, d = req("/rest/v1/rpc/live_comments_list", {"p_session": sid}, headers=auth)
rows = []
if s in (200, 201):
    try:
        rows = json.loads(d) or []
    except Exception:
        rows = []
print("LCL_LIVE_ROWS=%d http=%s" % (len(rows), s))
if rows:
    print("LCL_COLS=" + ",".join(sorted(rows[0].keys())))
has = any((r.get("body") or "") == BODY for r in rows)
print("LCL_LIVE_HAS_BODY=" + ("ok" if has else "no"))

# ٤) بعد الإقفال
s, d = req("/rest/v1/rpc/end_live", {"p_id": sid}, headers=auth)
print("LCL_END=%s" % verdict(s))
s, d = req("/rest/v1/rpc/live_comments_list", {"p_session": sid}, headers=auth)
ended = 0
if s in (200, 201):
    try:
        ended = len(json.loads(d) or [])
    except Exception:
        ended = -1
print("LCL_ENDED_ROWS=%d http=%s" % (ended, s))

ok = has and len(rows) > 0 and ended == 0
print("LIVE_COMMENTS_LIST_OK=%d" % (1 if ok else 0))
