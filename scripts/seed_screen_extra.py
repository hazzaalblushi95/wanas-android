#!/usr/bin/env python3
"""بذرة بيانات إضافية لفحص نزاهة الشاشات (بأمر main ٢٩/١٢): remix · earnings · subscription.

قواعد main الصارمة:
 ١) حساب QA بس — مفيش أي صف على أي حساب تاني.
 ٢) مبالغ صغيرة وواضحة إنها تجريبية (١٠٫٠٠) والسبب مكتوب في الصف.
 ٣) التنضيف في نفس الران بـ`if: always()`، والران يفشل لو التنضيف ماحصلش.
 ٤) لو التنضيف فشل، السكربت بيطبع معرّفات الصفوف عشان تتشال بالإيد.
 ٥) صفوف بيانات بس — مفيش أي دفع أو payout.

الاستخدام:
  python3 scripts/seed_screen_extra.py            # بينشئ (وبيكتب ids في /tmp/seed_extra_ids.json)
  python3 scripts/seed_screen_extra.py --cleanup  # بيشيل نفس الصفوف اللي اتعملت

الماركرز: SEED_EXTRA ok=true ids=… · SEED_EXTRA <table> write=denied_by_rls expected=true http=…
          (والعكس: <table> write=allowed_UNEXPECTED = خطر → الران أحمر)
          SEED_CLEAN ok=true removed=… · SEED_CLEAN ok=false remaining=…
"""
import json
import os
import sys
import urllib.error
import urllib.request

BASE = "https://jsahypfghttityckdkpu.supabase.co"
ANON = ("eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.eyJpc3MiOiJzdXBhYmFzZSIsInJlZiI6ImpzYWh5cGZn"
        "aHR0aXR5Y2tka3B1Iiwicm9sZSI6ImFub24iLCJpYXQiOjE3OTMwOTkxNjcsImV4cCI6MjEwODY3NTE2N30."
        "gtEkiOxG38KM0SKfzgvXEHRub77LoxkSGbFGsZCDHAU")
IDS_FILE = os.environ.get("SEED_IDS_FILE", "/tmp/seed_extra_ids.json")
NOTE = "صف تجريبي لفحص الشاشات — يتشال في نفس الران"
AMOUNT = 10.00


def call(path, method="GET", payload=None, token=None):
    data = json.dumps(payload).encode() if payload is not None else None
    req = urllib.request.Request(
        BASE + path,
        data=data,
        headers={
            "apikey": ANON,
            "Authorization": "Bearer " + (token or ANON),
            "Content-Type": "application/json",
            "Prefer": "return=representation",
        },
        method=method,
    )
    try:
        with urllib.request.urlopen(req, timeout=30) as r:
            body = r.read().decode()
            return r.status, (json.loads(body) if body.strip().startswith(("{", "[")) else body)
    except urllib.error.HTTPError as e:
        return e.code, e.read().decode("utf8", "ignore")


def login():
    email = os.environ.get("QA_EMAIL", "")
    password = os.environ.get("QA_PASSWORD", "")
    if not email or not password:
        print("SKIP: QA_EMAIL/QA_PASSWORD مش موجودين")
        sys.exit(0)
    s, tok = call("/auth/v1/token?grant_type=password", "POST", {"email": email, "password": password})
    if s != 200 or not isinstance(tok, dict):
        print("SEED_EXTRA ok=false reason=login_failed http=" + str(s))
        sys.exit(1)
    return tok["access_token"], tok.get("user", {}).get("id")


def cleanup():
    if not os.path.exists(IDS_FILE):
        print("SEED_CLEAN ok=true removed=0 reason=no_seed")
        return 0
    ids = json.loads(open(IDS_FILE, encoding="utf8").read())
    token, _ = login()
    removed, remaining, failed_ids = 0, [], []
    for table, rows in ids.items():
        for row_id in rows:
            s, _ = call(f"/rest/v1/{table}?id=eq.{row_id}", "DELETE", token=token)
            s2, left = call(f"/rest/v1/{table}?select=id&id=eq.{row_id}", "GET", token=token)
            still = isinstance(left, list) and len(left) > 0
            if still:
                remaining.append(f"{table}:{row_id}")
                failed_ids.append((table, row_id))
                print(f"SEED_CLEAN_ROW ok=false table={table} id={row_id} delete_http={s}")
            else:
                removed += 1
                print(f"SEED_CLEAN_ROW ok=true table={table} id={row_id}")
    if remaining:
        print("SEED_CLEAN ok=false remaining=" + ",".join(remaining))
        print("::error title=Seed rows still present::" + json.dumps(failed_ids))
        return 1
    print(f"SEED_CLEAN ok=true removed={removed}")
    return 0


def seed():
    token, uid = login()
    if not uid:
        print("SEED_EXTRA ok=false reason=no_uid")
        return 1
    made = {"remix_requests": [], "creator_earnings": [], "subscriptions": []}
    ok_all = True
    # الجداول دي **قراءة بس** للعميل عن قصد (RLS). الرفض متوقّع = مش فشل.
    # الخطر الحقيقي هو العكس: جدول المفروض قراءة بس ويطلع قابل للكتابة → الران أحمر.
    unexpected_writes = []

    # ١) ريمكس: طلب على منشور للـQA نفسه
    s, rows = call("/rest/v1/posts?select=id&author_id=eq." + uid + "&deleted_at=is.null&limit=1",
                   "GET", token=token)
    post_id = rows[0]["id"] if isinstance(rows, list) and rows else None
    if post_id:
        s, out = call("/rest/v1/remix_requests",
                      "POST", {"post_id": post_id, "requester_id": uid, "owner_id": uid,
                               "status": "pending"}, token=token)
        if s in (200, 201) and isinstance(out, list) and out:
            made["remix_requests"].append(out[0]["id"])
            print(f"SEED_EXTRA remix_requests write=allowed_UNEXPECTED http={s} — الجدول المفروض قراءة بس للعميل")
            unexpected_writes.append("remix_requests")
        else:
            print(f"SEED_EXTRA remix_requests write=denied_by_rls expected=true http={s}")
    else:
        print("SEED_EXTRA remix_requests skipped=1 reason=no_qa_post")

    # ٢) أرباح: صف واحد بمبلغ صغير وواضح إنه تجريبي
    s, out = call("/rest/v1/creator_earnings",
                  "POST", {"creator_id": uid, "source": "test", "amount": AMOUNT, "note": NOTE},
                  token=token)
    if s in (200, 201) and isinstance(out, list) and out:
        made["creator_earnings"].append(out[0]["id"])
        print(f"SEED_EXTRA creator_earnings write=allowed_UNEXPECTED http={s} amount={AMOUNT} — الجدول المفروض قراءة بس للعميل")
        unexpected_writes.append("creator_earnings")
    else:
        print(f"SEED_EXTRA creator_earnings write=denied_by_rls expected=true http={s}")

    # ٣) اشتراك: صف تجريبي بخطة اسمها test
    s, out = call("/rest/v1/subscriptions",
                  "POST", {"user_id": uid, "plan": "test", "status": "active"}, token=token)
    if s in (200, 201) and isinstance(out, list) and out:
        made["subscriptions"].append(out[0]["id"])
        print(f"SEED_EXTRA subscriptions write=allowed_UNEXPECTED http={s} — الجدول المفروض قراءة بس للعميل")
        unexpected_writes.append("subscriptions")
    else:
        print(f"SEED_EXTRA subscriptions write=denied_by_rls expected=true http={s}")

    with open(IDS_FILE, "w", encoding="utf8") as f:
        json.dump(made, f)
    ids_flat = ",".join(f"{t}:{r}" for t, rows in made.items() for r in rows)
    print(f"SEED_EXTRA ok={str(ok_all).lower()} ids={ids_flat or 'none'} "
          f"unexpected_writes={','.join(unexpected_writes) or 'none'}")
    # أي جدول المفروض قراءة بس وطلع قابل للكتابة = خطر أمني → الران أحمر
    return 1 if unexpected_writes else 0


if __name__ == "__main__":
    sys.exit(cleanup() if "--cleanup" in sys.argv else seed())
