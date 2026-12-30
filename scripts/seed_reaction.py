#!/usr/bin/env python3
"""بيخلّي حساب الاختبار يتفاعل مع أحدث بوستاته — عشان شيت «مين تفاعل» يتفتح على تفاعلات حقيقية.

السبب: خطوة لقطة الشيت في `shots_routes_only.sh` بتدوس على عدّاد التفاعلات،
والعدّاد مش بيظهر إلا على بوست فيه تفاعلات فعلية (زي RN). من غير البذرة دي
الخطوة بترجع REACTORS_NO_POST والران بيبقى أحمر — وده صح، بس سببه إن مفيش
تفاعل في البيانات مش عطل في التطبيق.

بنتفاعل مع أكتر من بوست (مش واحد) لأن الموجز مرتّب بـrank_posts_v2 ومش مضمون
إن بوست واحد بعينه يظهر في أول شاشة.

كل حاجة على حساب الاختبار: مفيش لمس لأي بيانات مستخدم حقيقي، ومفيش أي حذف.
"""
import json, os, sys, urllib.request, urllib.error

BASE = "https://jsahypfghttityckdkpu.supabase.co"
ANON = os.environ.get("SUPABASE_ANON") or open(
    "app/src/main/java/app/wanas/data/Supabase.kt", encoding="utf8"
).read().split('SUPABASE_ANON = "')[1].split('"')[0]
EMAIL = os.environ.get("QA_EMAIL", "")
PASSWORD = os.environ.get("QA_PASSWORD", "")
REACTION = "ونسّتني"
HOW_MANY = 5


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

status, rows = call(
    "/rest/v1/posts?select=id,media_type,created_at&author_id=eq.%s&deleted_at=is.null"
    "&order=created_at.desc&limit=%d" % (uid, HOW_MANY),
    headers=auth,
)
if status != 200 or not rows:
    print("REACTION_SEED ok=false reason=no_post http=%s" % status)
    sys.exit(1)

created, existed, failed = [], [], []
for row in rows:
    pid = row["id"]
    status, resp = call(
        "/rest/v1/post_reactions",
        [{"post_id": pid, "user_id": uid, "reaction": REACTION}],
        headers={**auth, "Prefer": "resolution=merge-duplicates,return=representation"},
        method="POST",
    )
    if status in (200, 201, 204):
        rid = None
        if isinstance(resp, list) and resp:
            rid = resp[0].get("id") if isinstance(resp[0], dict) else None
        created.append((pid, rid))
    elif status == 409:
        # الصف موجود بالفعل — ده نجاح مش فشل
        existed.append(pid)
    else:
        failed.append((pid, status, str(resp)[:120]))

# نتأكد إن فيه صفوف مقروءة فعلًا قبل ما نعتبر البذرة ناجحة
status, check = call(
    "/rest/v1/post_reactions?select=post_id,reaction&user_id=eq.%s&post_id=in.(%s)"
    % (uid, ",".join(r["id"] for r in rows)),
    headers=auth,
)
readable = len(check) if status == 200 and isinstance(check, list) else 0
if readable == 0:
    print("REACTION_SEED ok=false reason=not_readable failed=%s" % failed[:2])
    sys.exit(1)

ids = [r[1] for r in created if r[1]]
os.makedirs("shots", exist_ok=True)
with open("shots/reaction-seed.json", "w", encoding="utf8") as fh:
    json.dump({"ids": ids, "posts": [r[0] for r in created], "user": uid}, fh)
print(
    "REACTION_SEED ok=true posts=%d created=%d existed=%d readable=%d ids=%d reaction=%s"
    % (len(rows), len(created), len(existed), readable, len(ids), REACTION)
)
if not ids:
    print("REACTION_SEED note=no_new_rows ids=0")
