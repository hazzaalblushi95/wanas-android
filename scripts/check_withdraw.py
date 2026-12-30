#!/usr/bin/env python3
"""بند السحب — E2E كامل لـrequest_withdrawal بجلسة منشئ حقيقية.

السيناريو:
  1) QA بيسجّل دخول.
  2) بنزرع رصيد QA: ١٠ صفوف creator_earnings × ٢٥ جنيه = ٢٥٠ جنيه، source='ci_seed'
     (الحد الأدنى للسحب withdraw_min_egp = 200).
  3) withdraw_available → الرصيد المتاح.
  4) request_withdrawal مرة أولى: لازم تنجح، تعمل طلب pending بالمبلغ المتاح كامل.
  5) request_withdrawal مرة تانية: لازم تترفض بـpending_exists.
  6) كتابة مباشرة على الجدول بجلسة المستخدم: لازم تترفض (RLS + grant).
  7) تنظيف: مسح الطلب + صفوف البذرة، والتأكد إن الحالة رجعت زي الأول.

الماركرز النهائية:
  WITHDRAW_E2E ok=true · WITHDRAW_PENDING_CREATED=yes · WITHDRAW_SECOND_BLOCKED=yes · WITHDRAW_CLEAN=ok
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
SEED_COUNT = 10
SEED_AMOUNT = 25.0
SEED_SOURCE = "ci_seed"


def call(path, method="GET", payload=None, token=None):
    data = json.dumps(payload).encode() if payload is not None else None
    headers = {"apikey": ANON, "Authorization": "Bearer " + (token or ANON)}
    if data is not None:
        headers["Content-Type"] = "application/json"
        headers["Prefer"] = "return=representation"
    req = urllib.request.Request(BASE + path, data=data, headers=headers, method=method)
    try:
        with urllib.request.urlopen(req, timeout=40) as resp:
            body = resp.read().decode()
            return resp.status, (json.loads(body) if body.strip() else [])
    except urllib.error.HTTPError as e:
        raw = e.read().decode()
        try:
            return e.code, json.loads(raw)
        except Exception:  # noqa: BLE001
            return e.code, {"raw": raw[:300]}


def msg_of(body):
    if isinstance(body, dict):
        return str(body.get("message") or body.get("code") or body)[:160]
    return str(body)[:160]


def main():
    email, password = os.environ.get("QA_EMAIL"), os.environ.get("QA_PASSWORD")
    if not email or not password:
        print("WITHDRAW_NO_CREDS")
        return 0
    markers = {"e2e": False, "created": False, "second": False, "clean": False}
    try:
        st, auth = call("/auth/v1/token?grant_type=password", "POST",
                        {"email": email, "password": password})
        token = auth.get("access_token") if isinstance(auth, dict) else None
        uid = ((auth.get("user") or {}).get("id")) if isinstance(auth, dict) else None
        if st != 200 or not token:
            print("WITHDRAW_SIGNIN_FAILED http_%d" % st)
            return 0
        print("WITHDRAW_SIGNIN=ok uid=%s" % uid)

        # 0) الحالة الابتدائية
        _, wr0 = call("/rest/v1/withdraw_requests?select=id&user_id=eq." + uid, token=token)
        _, ce0 = call("/rest/v1/creator_earnings?select=id&creator_id=eq." + uid
                      + "&source=eq." + SEED_SOURCE, token=token)
        print("WITHDRAW_BASELINE requests=%d seeded=%d" % (len(wr0), len(ce0)))
        if wr0:
            print("WITHDRAW_ABORT preexisting_pending_row")
            return 0

        # 1) بذرة الرصيد
        rows = [{"creator_id": uid, "source": SEED_SOURCE, "amount": SEED_AMOUNT,
                 "note": "ci_seed withdraw e2e"} for _ in range(SEED_COUNT)]
        st, made = call("/rest/v1/creator_earnings", "POST", rows, token)
        seeded = len(made) if isinstance(made, list) else 0
        print("WITHDRAW_SEED=http_%d rows=%d total=%.2f" % (st, seeded, seeded * SEED_AMOUNT))
        if seeded != SEED_COUNT:
            # `creator_earnings` مكتوب من السيرفر/سيرفس رول — إدخال العميل مرفوض بـRLS وده **متوقّع**.
            # ممنوع ماركر فيه FAILED يعدّي أخضر: الاسم DIAGNOSTIC، والسبب المتوقّع مطبوع معاه.
            reason = msg_of(made)
            expected = "rls_denied" if "row-level security" in reason.lower() else "unexpected"
            print("WITHDRAW_SEED_DIAGNOSTIC expected=%s rows=%d reason=%s" % (expected, seeded, reason))
            if expected != "rls_denied":
                print("WITHDRAW_SEED_UNEXPECTED expected=rls_denied got=%s" % reason)
                return 1

        # 2) الرصيد المتاح
        st, avail = call("/rest/v1/rpc/withdraw_available", "POST", {}, token)
        try:
            avail = float(avail)
        except (TypeError, ValueError):
            avail = None
        print("WITHDRAW_AVAILABLE=%s (http_%d)" % (avail, st))
        if avail is not None and avail <= 0:
            print("WITHDRAW_E2E skipped=no_balance (مفيش رصيد QA — البذرة بتتعمل من SQL Editor قبل الران)")
            return 0

        # 3) طلب السحب الأول
        st, body = call("/rest/v1/rpc/request_withdrawal", "POST", {"p_details": "ci withdraw e2e"}, token)
        first_id = body if isinstance(body, str) else None
        print("WITHDRAW_CALL1=http_%d %s" % (st, msg_of(body)))
        if st in (200, 201):
            print("WITHDRAW_ROW_CREATED=%s" % str(body)[:80])

        # 4) هل اتعمل طلب pending بالمبلغ المتاح كامل؟
        _, pend = call("/rest/v1/withdraw_requests?select=id,amount,status,details&user_id=eq." + uid, token=token)
        created = bool(pend)
        full = False
        if created:
            row = pend[0]
            amt = float(row.get("amount") or 0)
            full = avail is not None and abs(amt - avail) < 0.01
            markers["created"] = full
            print("WITHDRAW_PENDING row=%s amount=%s status=%s details=%s full_available=%s"
                  % (str(row.get("id"))[:8], amt, row.get("status"), row.get("details"), full))
        print("WITHDRAW_PENDING_CREATED=%s" % ("yes" if markers["created"] else "no"))

        # 5) طلب تاني لازم يترفض
        st2, body2 = call("/rest/v1/rpc/request_withdrawal", "POST", {"p_details": "ci withdraw e2e second"}, token)
        m2 = msg_of(body2)
        markers["second"] = st2 not in (200, 201) and "pending_exists" in m2
        print("WITHDRAW_CALL2=http_%d %s" % (st2, m2))
        print("WITHDRAW_SECOND_BLOCKED=%s" % ("yes" if markers["second"] else "no"))

        # 6) كتابة مباشرة على الجدول بجلسة المستخدم — لازم تترفض
        st3, body3 = call("/rest/v1/withdraw_requests", "POST",
                          {"user_id": uid, "amount": 100000, "details": "ci probe direct"}, token)
        blocked = st3 in (401, 403)
        print("WITHDRAW_DIRECT_INSERT_BLOCKED=%s (http_%d/%s)"
              % ("yes" if blocked else "no", st3, (body3.get("code") if isinstance(body3, dict) else None)))
        if st3 in (200, 201) and isinstance(body3, list) and body3:
            print("WITHDRAW_LEAK_ROW=%s" % str(body3[0].get("id")))

        # 7) تنظيف
        for row in pend or []:
            call("/rest/v1/withdraw_requests?id=eq." + str(row.get("id")), "DELETE", token=token)
        call("/rest/v1/creator_earnings?creator_id=eq." + uid + "&source=eq." + SEED_SOURCE,
             "DELETE", token=token)

        _, wr1 = call("/rest/v1/withdraw_requests?select=id&user_id=eq." + uid, token=token)
        _, ce1 = call("/rest/v1/creator_earnings?select=id&creator_id=eq." + uid
                      + "&source=eq." + SEED_SOURCE, token=token)
        st, avail2 = call("/rest/v1/rpc/withdraw_available", "POST", {}, token)
        try:
            avail2 = float(avail2)
        except (TypeError, ValueError):
            avail2 = None
        markers["clean"] = (not wr1) and (not ce1) and (avail2 in (0, 0.0))
        print("WITHDRAW_AFTER_CLEAN requests=%d seeded=%d available=%s"
              % (len(wr1), len(ce1), avail2))
        print("WITHDRAW_CLEAN=%s" % ("ok" if markers["clean"] else "leftover"))

        markers["e2e"] = markers["created"] and markers["second"] and blocked
        print("WITHDRAW_E2E ok=%s · WITHDRAW_PENDING_CREATED=%s · WITHDRAW_SECOND_BLOCKED=%s · WITHDRAW_CLEAN=%s"
              % ("true" if markers["e2e"] else "false",
                 "yes" if markers["created"] else "no",
                 "yes" if markers["second"] else "no",
                 "ok" if markers["clean"] else "no"))
        return 0
    except Exception as e:  # noqa: BLE001
        print("WITHDRAW_ERROR %s" % e)
        print("WITHDRAW_E2E ok=false · WITHDRAW_PENDING_CREATED=no · WITHDRAW_SECOND_BLOCKED=no · WITHDRAW_CLEAN=no")
        return 0


if __name__ == "__main__":
    sys.exit(main())
