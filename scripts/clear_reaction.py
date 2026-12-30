#!/usr/bin/env python3
"""بيمسح التفاعل اللي البذرة عملته — بالـid اللي اتحفظ وقت الإنشاء، مش بالبحث.

بند main ٣٠/١٢: أي بذرة تتشال في نفس الران، والحذف بالمعرّف، وبعدها قراءة تأكيد.
"""
import json, os, sys, urllib.request, urllib.error

BASE = "https://jsahypfghttityckdkpu.supabase.co"
ANON = os.environ.get("SUPABASE_ANON") or open(
    "app/src/main/java/app/wanas/data/Supabase.kt", encoding="utf8"
).read().split('SUPABASE_ANON = "')[1].split('"')[0]
EMAIL = os.environ.get("QA_EMAIL", "")
PASSWORD = os.environ.get("QA_PASSWORD", "")
PATH = os.environ.get("SEED_FILE", "shots/reaction-seed.json")


def call(path, data=None, headers=None, method=None):
    hdrs = {"apikey": ANON, "Content-Type": "application/json"}
    hdrs.update(headers or {})
    body = json.dumps(data).encode() if data is not None else None
    req = urllib.request.Request(
        BASE + path, data=body, headers=hdrs, method=method or ("POST" if body else "GET")
    )
    try:
        with urllib.request.urlopen(req, timeout=60) as r:
            text = r.read().decode("utf8", "ignore")
            return r.status, (json.loads(text) if text.strip().startswith(("{", "[")) else text)
    except urllib.error.HTTPError as e:
        return e.code, e.read().decode("utf8", "ignore")


if not os.path.exists(PATH):
    print("REACTION_CLEAN skip=no_seed_file")
    sys.exit(0)
try:
    seed = json.load(open(PATH, encoding="utf8"))
except Exception as e:
    print("REACTION_CLEAN ok=false reason=bad_seed_file err=%s" % str(e)[:80])
    sys.exit(1)
ids = [i for i in (seed.get("ids") or []) if i]
if not ids:
    print("REACTION_CLEAN skip=no_ids")
    sys.exit(0)

status, tok = call("/auth/v1/token?grant_type=password", {"email": EMAIL, "password": PASSWORD})
if status != 200:
    print("REACTION_CLEAN ok=false reason=login_failed http=%s" % status)
    sys.exit(1)
auth = {"Authorization": "Bearer " + tok["access_token"]}

status, before = call(
    "/rest/v1/post_reactions?select=id,post_id,reaction&id=in.(%s)" % ",".join(ids), headers=auth
)
for row in (before if isinstance(before, list) else []):
    print("REACTION_CLEAN_ROW id=%s post=%s reaction=%s" % (row.get("id"), row.get("post_id"), row.get("reaction")))

failed = []
for rid in ids:
    st, resp = call("/rest/v1/post_reactions?id=eq." + rid, headers={**auth, "Prefer": "return=minimal"}, method="DELETE")
    if st not in (200, 204):
        failed.append((rid, st, str(resp)[:80]))

status, after = call("/rest/v1/post_reactions?select=id&id=in.(%s)" % ",".join(ids), headers=auth)
still = len(after) if status == 200 and isinstance(after, list) else -1
ok = not failed and still == 0
print("REACTION_CLEAN ok=%s deleted=%d failed=%d still=%d" % (str(ok).lower(), len(ids) - len(failed), len(failed), still))
if not ok:
    print("REACTION_CLEAN_FAILED reason=%s" % (failed[:2] or "rows_still_there"))
sys.exit(0 if ok else 1)
