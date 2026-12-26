#!/usr/bin/env python3
"""بند ٢٩٧ — creator_earnings: قراءة/كتابة/حذف حقيقي بجلسة منشئ.

السيناريو: QA بيسجّل دخول → بيقرا صفوف أرباحه → بيكتب صف أرباح اختبار →
بيقراه بالـid ويطابق المبلغ → بيمسحه ويتأكد إنه رجع فاضي.
الماركرز: EARNINGS_READ / EARNING_CREATE / EARNING_READBACK / EARNING_DELETE / EARNINGS_OK=1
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
    with urllib.request.urlopen(r, timeout=40) as resp:
        body = resp.read().decode()
        return resp.status, (json.loads(body) if body.strip() else [])


def main():
    email, password = os.environ.get("QA_EMAIL"), os.environ.get("QA_PASSWORD")
    if not email or not password:
        print("EARNINGS_NO_CREDS")
        return 0
    try:
        _, auth = call("/auth/v1/token?grant_type=password", "POST",
                       {"email": email, "password": password})
        token = auth.get("access_token")
        uid = (auth.get("user") or {}).get("id")
        if not token:
            print("EARNINGS_SIGNIN_FAILED")
            return 0

        _, rows = call("/rest/v1/creator_earnings?select=id,amount&creator_id=eq." + uid, token=token)
        print("EARNINGS_READ=%d" % len(rows))

        amount = 12.34
        probe = "probe 297 ci"
        st, made = call("/rest/v1/creator_earnings", "POST",
                        {"creator_id": uid, "source": "ci_probe", "amount": amount, "note": probe},
                        token)
        new_id = (made[0].get("id") if isinstance(made, list) and made else None)
        print("EARNING_CREATE=%s" % ("ok" if st in (200, 201) and new_id else "http_%d" % st))
        if not new_id:
            return 0

        _, back = call("/rest/v1/creator_earnings?select=id,amount,note&id=eq." + new_id, token=token)
        ok_back = bool(back) and abs(float(back[0].get("amount") or 0) - amount) < 0.001 \
            and back[0].get("note") == probe
        print("EARNING_READBACK=%s" % ("ok" if ok_back else "mismatch"))

        st, _ = call("/rest/v1/creator_earnings?id=eq." + new_id, "DELETE", token=token)
        _, gone = call("/rest/v1/creator_earnings?select=id&id=eq." + new_id, token=token)
        clean = st in (200, 204) and not gone
        print("EARNING_DELETE=%s" % ("ok" if clean else "leftover"))
        if clean and ok_back:
            print("EARNINGS_OK=1")
        return 0
    except urllib.error.HTTPError as e:
        print("EARNINGS_HTTP_%d %s" % (e.code, e.read().decode()[:200].replace("\n", " ")))
        return 0
    except Exception as e:  # noqa: BLE001
        print("EARNINGS_ERROR %s" % e)
        return 0


if __name__ == "__main__":
    sys.exit(main())
