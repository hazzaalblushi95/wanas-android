#!/usr/bin/env python3
"""بند ٢٩٨ (gifts) — دورة الهدية كاملة بجلستين حقيقيتين.

QA بيبعت هدية لـQA2، والفحص بيتحقق من:
  ١) صف gifts بيتكتب.
  ٢) صف creator_earnings بيتكتب مربوط بـgift_id والمبلغ = amount × 0.05.
  ٣) مجموع أرباح QA2 زاد بنفس القيمة.
  ٤) مبلغ غلط (7 · 30) مرفوض من السيرفر بـ23514.
  ٥) هدية على بوست مش موجود مرفوضة بـ23503 ومن غير صف أرباح يتيم.

الماركرز: GIFT_E2E · GIFT_EARNING_CREATED · GIFT_BAD_AMOUNT_REJECTED ·
          GIFT_BAD_POST_REJECTED · GIFT_CLEANUP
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

VALID_AMOUNT = 25
BOGUS_POST = "11111111-1111-1111-1111-111111111111"
CLEANUP = []


def call(path, method="GET", payload=None, token=None):
    data = json.dumps(payload).encode() if payload is not None else None
    headers = {"apikey": ANON, "Authorization": "Bearer " + (token or ANON)}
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
            parsed = json.loads(raw)
        except Exception:  # noqa: BLE001
            parsed = {"raw": raw[:200]}
        return e.code, parsed


def login(email, password):
    st, auth = call("/auth/v1/token?grant_type=password", "POST", {"email": email, "password": password})
    if st != 200 or not isinstance(auth, dict):
        return None, None
    return auth.get("access_token"), (auth.get("user") or {}).get("id")


def earnings_total(token, uid):
    st, rows = call("/rest/v1/creator_earnings?select=amount&creator_id=eq." + uid, token=token)
    if st != 200 or not isinstance(rows, list):
        return None
    return round(sum(float(r.get("amount") or 0) for r in rows), 4)


def main():
    qa_email, qa_pass = os.environ.get("QA_EMAIL"), os.environ.get("QA_PASSWORD")
    q2_email, q2_pass = os.environ.get("QA2_EMAIL"), os.environ.get("QA2_PASSWORD")
    if not all([qa_email, qa_pass, q2_email, q2_pass]):
        print("GIFT_NO_CREDS")
        return 0

    qa_token, qa_uid = login(qa_email, qa_pass)
    q2_token, q2_uid = login(q2_email, q2_pass)
    if not qa_token or not q2_token:
        print("GIFT_SIGNIN_FAILED qa=%s qa2=%s" % (bool(qa_token), bool(q2_token)))
        return 0
    print("GIFT_USERS_OK=1")

    before = earnings_total(q2_token, q2_uid)
    print("GIFT_EARNINGS_BEFORE=%s" % before)

    # ١) هدية صحيحة
    st, made = call("/rest/v1/gifts", "POST",
                    {"sender_id": qa_uid, "recipient_id": q2_uid, "amount": VALID_AMOUNT,
                     "note": "gift-e2e-ci"}, qa_token)
    gift_id = made[0].get("id") if st in (200, 201) and isinstance(made, list) and made else None
    print("GIFT_ROW=%s" % ("ok" if gift_id else "http_%d %s" % (st, str(made)[:160])))
    if gift_id:
        CLEANUP.append("gifts:" + gift_id)

    # ٢) صف الأرباح مربوط بالهدية
    earning_ok = False
    expected = round(VALID_AMOUNT * 0.05, 4)
    if gift_id:
        st, rows = call("/rest/v1/creator_earnings?select=id,creator_id,amount,gift_id&gift_id=eq." + gift_id,
                        token=q2_token)
        if st == 200 and isinstance(rows, list) and rows:
            row = rows[0]
            got = round(float(row.get("amount") or 0), 4)
            earning_ok = row.get("creator_id") == q2_uid and abs(got - expected) < 0.001
            CLEANUP.append("creator_earnings:" + str(row.get("id")))
            print("GIFT_EARNING_AMOUNT=%s expected=%s" % (got, expected))
        else:
            print("GIFT_EARNING_LOOKUP=http_%d %s" % (st, str(rows)[:120]))
    print("GIFT_EARNING_CREATED ok=%s" % ("true" if earning_ok else "false"))

    # ٣) مجموع أرباح QA2
    after = earnings_total(q2_token, q2_uid)
    print("GIFT_EARNINGS_AFTER=%s" % after)
    delta_ok = before is not None and after is not None and abs((after - before) - expected) < 0.001
    print("GIFT_BALANCE_DELTA=%s" % ("ok" if delta_ok else "mismatch"))

    # ٤) مبالغ غلط
    bad = []
    for amount in (7, 30):
        st, body = call("/rest/v1/gifts", "POST",
                        {"sender_id": qa_uid, "recipient_id": q2_uid, "amount": amount,
                         "note": "gift-e2e-bad-%d" % amount}, qa_token)
        code = body.get("code") if isinstance(body, dict) else None
        if st in (200, 201):
            bad.append("accepted_%d" % amount)
            if isinstance(body, list) and body:
                CLEANUP.append("gifts:" + str(body[0].get("id")))
        else:
            bad.append("http_%d/%s" % (st, code))
    rejected = all(b.endswith("23514") for b in bad)
    print("GIFT_BAD_AMOUNT_REJECTED=%s (%s)" % ("yes" if rejected else "no", " · ".join(bad)))

    # ٥) بوست مش موجود
    st, body = call("/rest/v1/gifts", "POST",
                    {"sender_id": qa_uid, "recipient_id": q2_uid, "amount": 10,
                     "post_id": BOGUS_POST, "note": "gift-e2e-badpost"}, qa_token)
    code = body.get("code") if isinstance(body, dict) else None
    post_ok = st not in (200, 201) and code == "23503"
    if st in (200, 201) and isinstance(body, list) and body:
        CLEANUP.append("gifts:" + str(body[0].get("id")))
    print("GIFT_BAD_POST_REJECTED=%s (http_%d/%s)" % ("yes" if post_ok else "no", st, code))

    # ٦) صفوف أرباح يتيمة من محاولة البوست الوهمي
    st, rows = call("/rest/v1/creator_earnings?select=id&note=eq.gift-e2e-badpost", token=q2_token)
    orphans = len(rows) if st == 200 and isinstance(rows, list) else -1
    print("GIFT_ORPHAN_EARNINGS=%d" % orphans)

    ok = bool(gift_id) and earning_ok and delta_ok and rejected and post_ok and orphans == 0
    print("GIFT_E2E ok=%s" % ("true" if ok else "false"))
    print("GIFT_CLEANUP=%s" % (",".join(CLEANUP) if CLEANUP else "none"))
    return 0


if __name__ == "__main__":
    sys.exit(main())
