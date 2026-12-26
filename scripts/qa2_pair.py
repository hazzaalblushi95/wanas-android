#!/usr/bin/env python3
"""اختبار علامات التسليم/القراءة بحسابين حقيقيين.

الأوضاع:
  seed     — الحساب التاني يظبط اسمه ويبعت رسالة للحساب الأول (عشان المحادثة تظهر في قائمته)
  deliver  — الحساب التاني يعلّم آخر رسالة من الحساب الأول "اتسلمت"
  read     — الحساب التاني يعلّمها "اتقرأت"
كل حاجة على حسابَي الاختبار بس.
"""
import json, os, sys, time, urllib.request, urllib.error

BASE = "https://jsahypfghttityckdkpu.supabase.co"
ANON = os.environ.get("SUPABASE_ANON") or open("app/src/main/java/app/wanas/data/Supabase.kt", encoding="utf8").read().split('SUPABASE_ANON = "')[1].split('"')[0]
E1 = os.environ.get("QA_EMAIL", "")
P1 = os.environ.get("QA_PASSWORD", "")
E2 = os.environ.get("QA2_EMAIL", "")
P2 = os.environ.get("QA2_PASSWORD", "")
NAME2 = "ونس تجريبي ٢"
USER2 = "wanasqa2"
MODE = sys.argv[1] if len(sys.argv) > 1 else "seed"


def call(path, data=None, headers=None, method=None, timeout=60):
    hdrs = {"apikey": ANON, "Content-Type": "application/json"}
    hdrs.update(headers or {})
    body = json.dumps(data).encode() if data is not None else None
    req = urllib.request.Request(BASE + path, data=body, headers=hdrs, method=method or ("POST" if body else "GET"))
    try:
        with urllib.request.urlopen(req, timeout=timeout) as r:
            text = r.read().decode("utf8", "ignore")
            return r.status, (json.loads(text) if text.strip().startswith(("{", "[")) else text)
    except urllib.error.HTTPError as e:
        return e.code, e.read().decode("utf8", "ignore")


def login(email, password):
    s, d = call("/auth/v1/token?grant_type=password", {"email": email, "password": password})
    if s != 200:
        print("LOGIN_FAILED", email, s, str(d)[:160])
        sys.exit(1)
    return d["access_token"], d["user"]["id"]


if not all([E1, P1, E2, P2]):
    print("SKIP: محتاج QA_EMAIL/QA_PASSWORD/QA2_EMAIL/QA2_PASSWORD")
    sys.exit(0)

t1, uid1 = login(E1, P1)
t2, uid2 = login(E2, P2)
print("QA1", uid1)
print("QA2_LOGIN_OK", uid2)
a2 = {"Authorization": "Bearer " + t2}

if MODE == "publicpost":
    # بوست عام من الحساب التاني (حساب ١ مش متابعه) — عشان نتأكد إن الموجز بيعرض العام كمان
    row = {"author_id": uid2, "body": "بوست عام من الحساب التاني", "audience": "public"}
    s, out = call("/rest/v1/posts", row, headers={**a2, "Prefer": "return=representation"})
    print("PUBLIC_POST", s, str(out)[:160])
    if s not in (200, 201):
        sys.exit(1)
    print("PUBLIC_POST_SEEDED", out[0]["id"] if isinstance(out, list) and out else "?")
    sys.exit(0)

if MODE == "seed":
    s, d = call(f"/rest/v1/profiles?id=eq.{uid2}", {"display_name": NAME2, "username": USER2}, headers={**a2, "Prefer": "return=minimal"}, method="PATCH")
    print("PROFILE_NAME", s, "username=" + USER2)
    if s not in (200, 204):
        print("USERNAME_PATCH_FAILED", str(d)[:160])
    s, d = call("/rest/v1/direct_messages", {"sender_id": uid2, "recipient_id": uid1, "body": "أهلًا من الحساب التاني"}, headers={**a2, "Prefer": "return=minimal"})
    print("SEED_DM", s)
    if s not in (200, 201):
        sys.exit(1)
    print("QA2_SEEDED")
    sys.exit(0)

if MODE == "thanks-seed":
    # بطاقة شكر من الحساب التاني للحساب الأول — عشان صندوق «بطاقات شكر» يبان فيه حاجة
    row = {"sender_id": uid2, "recipient_id": uid1, "message": "شكرًا من الحساب التاني"}
    s, d = call("/rest/v1/thank_cards", row, headers={**a2, "Prefer": "return=minimal"})
    print("THANKS_SEED", s, str(d)[:120])
    sys.exit(0 if s in (200, 201) else 1)

if MODE == "thanks":
    # التحقق بعد الران: الحساب التاني بيقرا البطاقات اللي وصلته
    s, rows = call(
        f"/rest/v1/thank_cards?select=id,sender_id,recipient_id,message,created_at&recipient_id=eq.{uid2}&order=created_at.desc&limit=5",
        headers=a2,
    )
    if s != 200 or not isinstance(rows, list):
        print("THANKS_READ_FAILED", s, str(rows)[:160])
        sys.exit(1)
    from_qa1 = [r for r in rows if r.get("sender_id") == uid1]
    print("THANKS_RECEIVED total=" + str(len(rows)) + " from_qa1=" + str(len(from_qa1)))
    if from_qa1:
        print("THANKS_NEWEST", repr(from_qa1[0].get("message"))[:60], from_qa1[0].get("created_at"))
    sys.exit(0 if from_qa1 else 1)

if MODE == "thanks-ui":
    # تحقق من بطاقة بعتها **الواجهة** في الاختبار: بندوّر على نفس النص الفريد
    # اللي الاختبار طبعه في اللوج، والمفروض يبقى مرسل من حساب ١ لحساب ٢.
    want = sys.argv[2] if len(sys.argv) > 2 else ""
    if not want:
        print("THANKS_UI_SKIP no text in the log")
        sys.exit(0)
    s, rows = call(
        f"/rest/v1/thank_cards?select=id,sender_id,recipient_id,message,created_at&recipient_id=eq.{uid2}&order=created_at.desc&limit=30",
        headers=a2,
    )
    if s != 200 or not isinstance(rows, list):
        print("THANKS_UI_READ_FAILED", s, str(rows)[:160])
        sys.exit(1)
    hit = [r for r in rows if r.get("message") == want and r.get("sender_id") == uid1]
    print("THANKS_UI_DB=" + ("1" if hit else "0") + " rows=" + str(len(rows)) + " text=" + repr(want)[:60])
    if hit:
        print("THANKS_UI_ROW", hit[0].get("id"), hit[0].get("created_at"))
    sys.exit(0 if hit else 1)

# آخر رسالة من الحساب الأول للحساب التاني
s, rows = call(
    f"/rest/v1/direct_messages?select=id,delivered_at,read_at&sender_id=eq.{uid1}&recipient_id=eq.{uid2}&order=created_at.desc&limit=1",
    headers=a2,
)
if s != 200 or not isinstance(rows, list) or not rows:
    print("NO_MESSAGE", s, str(rows)[:160])
    sys.exit(1)
mid = rows[0]["id"]
now = time.strftime("%Y-%m-%dT%H:%M:%SZ", time.gmtime())
field = "delivered_at" if MODE == "deliver" else "read_at"
s, d = call(f"/rest/v1/direct_messages?id=eq.{mid}", {field: now}, headers={**a2, "Prefer": "return=minimal"}, method="PATCH")
print(f"{MODE.upper()}_PATCH", s, "message", mid)
if s not in (200, 204):
    print(str(d)[:160])
    sys.exit(1)
print(f"QA2_{MODE.upper()}_DONE")
