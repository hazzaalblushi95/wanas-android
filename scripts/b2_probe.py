#!/usr/bin/env python3
"""اختبار حقيقي لتخزين B2 من غير ما نلمس أي مفتاح:

بنسأل الدالة media-sign (اللي شايلة مفاتيح B2 في أسرار المشروع) تدينا رابط رفع موقّع،
بنرفع ملف صغير، بنقراه من نفس المسار، بنقارن الـhash، وبعدين بنمسحه ونتأكد إنه راح.

المخرجات: أسطر B2_* عشان تتقرا من لوج الـCI.
"""
import hashlib
import json
import os
import sys
import urllib.error
import urllib.request

BASE = os.environ.get("SUPABASE_URL") or "https://jsahypfghttityckdkpu.supabase.co"
ANON = os.environ.get("SUPABASE_ANON") or open(
    "app/src/main/java/app/wanas/data/Supabase.kt", encoding="utf8"
).read().split('SUPABASE_ANON = "')[1].split('"')[0]
EMAIL = os.environ.get("QA_EMAIL", "")
PASSWORD = os.environ.get("QA_PASSWORD", "")


def call(url, data=None, headers=None, method=None, raw=None, redirect=True):
    hdrs = {"apikey": ANON, "Content-Type": "application/json"}
    hdrs.update(headers or {})
    body = raw if raw is not None else (json.dumps(data).encode() if data is not None else None)
    req = urllib.request.Request(url, data=body, headers=hdrs, method=method or ("POST" if body else "GET"))
    opener = urllib.request.build_opener() if redirect else urllib.request.build_opener(NoRedirect)
    try:
        with opener.open(req, timeout=90) as r:
            data_out = r.read()
            return r.status, data_out, dict(r.headers)
    except urllib.error.HTTPError as e:
        return e.code, e.read(), dict(e.headers or {})


class NoRedirect(urllib.request.HTTPRedirectHandler):
    def redirect_request(self, req, fp, code, msg, headers, newurl):
        return None


if not EMAIL or not PASSWORD:
    print("SKIP: QA_EMAIL/QA_PASSWORD مش موجودين")
    sys.exit(0)

status, out, _ = call(f"{BASE}/auth/v1/token?grant_type=password", {"email": EMAIL, "password": PASSWORD})
if status != 200:
    print("LOGIN_FAILED", status, out[:200])
    sys.exit(1)
token = json.loads(out)["access_token"]
uid = json.loads(out)["user"]["id"]
auth = {"Authorization": "Bearer " + token}
fn = f"{BASE}/functions/v1/media-sign"

status, out, _ = call(fn, {"action": "status"}, headers=auth)
print("B2_STATUS_HTTP", status, out[:160].decode("utf8", "ignore"))
if status != 200:
    sys.exit(1)
st = json.loads(out)
if not st.get("big"):
    print("B2_NOT_CONFIGURED")
    sys.exit(1)
print("B2_STATUS_OK full=" + str(st.get("full")))

payload = ("wanas b2 probe " + uid + " " + os.urandom(8).hex()).encode()
digest = hashlib.sha256(payload).hexdigest()
status, out, _ = call(fn, {"action": "put", "size": len(payload), "mime": "text/plain", "name": "probe.txt"}, headers=auth)
print("B2_PUT_HTTP", status, out[:200].decode("utf8", "ignore"))
if status != 200:
    sys.exit(1)
prov = json.loads(out)["providers"][0]
ref = prov["ref"]
print("B2_REF", ref)
status, out, _ = call(prov["url"], raw=payload, headers=prov.get("headers") or {}, method="PUT")
print("B2_UPLOAD_HTTP", status, out[:120].decode("utf8", "ignore"))
if status not in (200, 201):
    sys.exit(1)
print("B2_PUT_OK bytes=" + str(len(payload)))

status, out, headers = call(f"{fn}?r={ref}", headers={"Authorization": "Bearer " + token}, redirect=False)
print("B2_REDIRECT_HTTP", status, headers.get("Location", "")[:80])
if status not in (301, 302, 303, 307, 308):
    print("B2_READ_FAILED no redirect")
    sys.exit(1)
loc = headers.get("Location")
status, out, _ = call(loc)
got = hashlib.sha256(out).hexdigest()
print("B2_READ_HTTP", status, "bytes=" + str(len(out)))
print("B2_READ_HASH", got)
if got != digest:
    print("B2_HASH_MISMATCH expected=" + digest)
    sys.exit(1)
print("B2_READ_OK hash_match=true")

status, out, _ = call(fn, {"action": "delete", "refs": [ref]}, headers=auth)
print("B2_DELETE_HTTP", status, out[:120].decode("utf8", "ignore"))
print("B2_DELETE_OK" if status == 200 and json.loads(out).get("deleted") == 1 else "B2_DELETE_FAILED")

status, out, headers = call(f"{fn}?r={ref}", headers={"Authorization": "Bearer " + token}, redirect=False)
loc = headers.get("Location")
gone = True
if loc:
    s2, _, _ = call(loc)
    gone = s2 not in (200, 206)
print("B2_GONE_OK" if gone else "B2_STILL_THERE", "check_http=" + str(status))
sys.exit(0 if gone else 1)
