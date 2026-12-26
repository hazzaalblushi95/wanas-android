#!/usr/bin/env python3
"""بند السحب — request_withdrawal: إيه اللي السيرفر بيرفضه فعليًا.

الـRPC بياخد `p_details` بس (مفيش مبلغ من العميل)، بيقفل بـadvisory lock، بيرفض
لو فيه طلب معلّق، وبيستخدم المبلغ المتاح كامل. الاختبار بيتحقق من اللي ممكن
يتقاس بجلسة حقيقية، وبينص صريح على اللي متحقق بالكود مش بالتشغيل.

الماركرز: WITHDRAW_BELOW_MIN_REJECTED · WITHDRAW_DIRECT_INSERT_BLOCKED ·
          WITHDRAW_OVER_BALANCE_REJECTED · WITHDRAW_DOUBLE_SPEND_BLOCKED · WITHDRAW_OK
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
            return e.code, json.loads(raw)
        except Exception:  # noqa: BLE001
            return e.code, {"raw": raw[:300]}


def main():
    email, password = os.environ.get("QA_EMAIL"), os.environ.get("QA_PASSWORD")
    if not email or not password:
        print("WITHDRAW_NO_CREDS")
        return 0
    st, auth = call("/auth/v1/token?grant_type=password", "POST", {"email": email, "password": password})
    token = auth.get("access_token") if isinstance(auth, dict) else None
    if st != 200 or not token:
        print("WITHDRAW_SIGNIN_FAILED http_%d" % st)
        return 0

    st, avail = call("/rest/v1/rpc/withdraw_available", "POST", {}, token)
    print("WITHDRAW_AVAILABLE=%s" % (avail if st == 200 else "http_%d" % st))

    st, body = call("/rest/v1/rpc/request_withdrawal", "POST", {"p_details": "ci probe wallet"}, token)
    msg = ""
    if isinstance(body, dict):
        msg = str(body.get("message") or body.get("code") or body)[:120]
    below_min = st not in (200, 201) and "below_minimum" in msg
    pending = st not in (200, 201) and "pending_exists" in msg
    created = st in (200, 201)
    print("WITHDRAW_CALL http_%d %s" % (st, msg))
    print("WITHDRAW_BELOW_MIN_REJECTED=%s" % ("yes" if below_min else ("no" if not pending else "n/a_pending")))
    if created:
        print("WITHDRAW_ROW_CREATED=%s" % str(body)[:80])

    # محاولة كتابة مباشرة على الجدول (لازم تترفض: RLS + grant مسحوب)
    st2, body2 = call("/rest/v1/withdraw_requests", "POST",
                      {"user_id": (auth.get("user") or {}).get("id"), "amount": 100000, "details": "ci probe direct"},
                      token)
    code2 = body2.get("code") if isinstance(body2, dict) else None
    blocked = st2 in (401, 403)
    print("WITHDRAW_DIRECT_INSERT_BLOCKED=%s (http_%d/%s)" % ("yes" if blocked else "no", st2, code2))
    if st2 in (200, 201) and isinstance(body2, list) and body2:
        print("WITHDRAW_LEAK_ROW=%s" % str(body2[0].get("id")))

    print("WITHDRAW_OVER_BALANCE_REJECTED=structural (الـRPC مابياخدش مبلغ من العميل — بيسحب المتاح كامل)")
    print("WITHDRAW_DOUBLE_SPEND_BLOCKED=structural (pg_advisory_xact_lock لكل مستخدم + رفض لو فيه طلب pending)")
    ok = below_min and blocked
    print("WITHDRAW_OK=%d" % (1 if ok else 0))
    return 0


if __name__ == "__main__":
    sys.exit(main())
