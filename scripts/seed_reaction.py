#!/usr/bin/env python3
"""بيخلّي حساب الاختبار يتفاعل مع أحدث بوست ليه — عشان شيت «مين تفاعل» يتفتح على تفاعلات حقيقية.

السبب: خطوة لقطة الشيت في `shots_routes_only.sh` بتدوس على عدّاد التفاعلات،
والعدّاد مش بيظهر إلا على بوست فيه تفاعلات فعلية (زي RN). من غير البذرة دي
الخطوة بترجع REACTORS_NO_POST والران بيبقى أحمر — وده كان صح، بس سببه إن
مفيش تفاعل في البيانات مش عطل في التطبيق.

كل حاجة على حساب الاختبار: مفيش لمس لأي بيانات مستخدم حقيقي.
"""
import json, os, sys, urllib.request, urllib.error, urllib.parse

BASE = "https://jsahypfghttityckdkpu.supabase.co"
ANON = os.environ.get("SUPABASE_ANON") or open(
    "app/src/main/java/app/wanas/data/Supabase.kt", encoding="utf8"
).read().split('SUPABASE_ANON = "')[1].split('"')[0]
EMAIL = os.environ.get("QA_EMAIL", "")
PASSWORD = os.environ.get("QA_PASSWORD", "")
REACTION = "ونسّتني"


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


if not EMAIL or not PASSWORD:
    print("REACTION_SEED skip=no_credentials")
    sys.exit(0)

status, tok = call("/auth/v1/token?grant_type=password", {"email": EMAIL, "password": PASSWORD})
if status != 200:
    print("REACTION_SEED ok=false reason=login_failed http=%s" % status)
    sys.exit(1)
token = tok["access_token"]
uid = tok["user"]["id"]
auth = {"Authorization": "Bearer " + token}

# أحدث بوست للحساب — الأحدث هو اللي بيظهر أول حاجة في الموجز
status, rows = call(
    "/rest/v1/posts?select=id,created_at&author_id=eq.%s&deleted_at=is.null&order=created_at.desc&limit=1" % uid,
    headers=auth,
)
if status != 200 or not rows:
    print("REACTION_SEED ok=false reason=no_post http=%s" % status)
    sys.exit(1)
post_id = rows[0]["id"]

status, resp = call(
    "/rest/v1/post_reactions",
    [{"post_id": post_id, "user_id": uid, "reaction": REACTION}],
    headers={**auth, "Prefer": "resolution=merge-duplicates,return=minimal"},
    method="POST",
)
if status not in (200, 201, 204):
    print("REACTION_SEED ok=false reason=insert http=%s body=%s" % (status, str(resp)[:200]))
    sys.exit(1)

# نتأكد إن الصف موجود فعلًا قبل ما نعتبره بذرة ناجحة
status, check = call(
    "/rest/v1/post_reactions?select=reaction&post_id=eq.%s&user_id=eq.%s" % (post_id, uid),
    headers=auth,
)
count = len(check) if status == 200 and isinstance(check, list) else 0
if count == 0:
    print("REACTION_SEED ok=false reason=not_readable post=%s" % post_id)
    sys.exit(1)

print("REACTION_SEED ok=true post=%s reaction=%s rows=%d" % (post_id, REACTION, count))
