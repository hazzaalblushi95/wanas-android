#!/usr/bin/env python3
"""يطبع باراميترات gradle لحقن جلسة QA في اختبارات الدخان (بند ٧).

الفكرة (قرار main ٢/١): اختبار الدخان بيقيس مساحات اللمس، مش سرعة تسجيل الدخول.
بنجيب التوكن من الكاش المشترك (scripts/ci_auth.py) وبنمرّره للاختبار، والاختبار
بيحقنه في تخزين التطبيق قبل ما النشاط يفتح. الدخول الجديد بيتقاس لوحده في verify-shots.

المخرجات: سطر لكل بارام من باراميترات gradle، وماركر SESSION_ARG على stderr.
"""
import json
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import ci_auth  # noqa: E402

PREFIX = "-Pandroid.testInstrumentationRunnerArguments."


def main():
    email = os.environ.get("QA_EMAIL", "")
    password = os.environ.get("QA_PASSWORD", "")
    if not email or not password:
        sys.stderr.write("SESSION_ARG ok=false reason=no_credentials\n")
        return 0
    status, payload = ci_auth.sign_in(email, password, timeout=60, attempts=2)
    if status != 200 or not isinstance(payload, dict) or not payload.get("access_token"):
        sys.stderr.write("SESSION_ARG ok=false reason=signin_http_%s\n" % status)
        return 0
    uid = (payload.get("user") or {}).get("id") or ""
    if not uid:
        sys.stderr.write("SESSION_ARG ok=false reason=no_uid\n")
        return 0
    print(PREFIX + "QA_ACCESS_TOKEN=" + payload["access_token"])
    print(PREFIX + "QA_REFRESH_TOKEN=" + (payload.get("refresh_token") or ""))
    print(PREFIX + "QA_USER_ID=" + uid)
    sys.stderr.write("SESSION_ARG ok=true uid_present=true\n")
    return 0


if __name__ == "__main__":
    sys.exit(main())
