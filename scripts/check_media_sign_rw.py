#!/usr/bin/env python3
"""بند ٢٩٥ — media-sign: توقيع مسار ميديا وقراءته فعلًا.

السيناريو: QA بيرفع صورة صغيرة → بينادي Edge Function `media-sign` (action=sign) → بياخد رابط
→ بيقرا البايتات ويتأكد إنها نفس الملف → يمسح الملف.
الماركرز: MEDIA_SIGN_HTTP / MEDIA_SIGN_URL / MEDIA_SIGN_READ / MEDIA_SIGN_CLEAN / MEDIA_SIGN_OK=1
"""
import base64
import json
import os
import sys
import urllib.error
import urllib.request

BASE = "https://jsahypfghttityckdkpu.supabase.co"
ANON = ("eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.eyJpc3MiOiJzdXBhYmFzZSIsInJlZiI6ImpzYWh5cGZnaHR0aXR5"
        "Y2tka3B1Iiwicm9sZSI6ImFub24iLCJpYXQiOjE3OTMwOTkxNjcsImV4cCI6MjEwODY3NTE2N30."
        "gtEkiOxG38KM0SKfzgvXEHRub77LoxkSGbFGsZCDHAU")

PNG = base64.b64decode(
    "iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAYAAAAfFcSJAAAADUlEQVR42mP8z8BQDwAEhQGAhKmMIQAAAABJRU5ErkJggg=="
)


def call(path, method="GET", data=None, token=None, ctype="application/json"):
    headers = {"apikey": ANON, "Authorization": "Bearer " + (token or ANON)}
    if ctype and data is not None:
        headers["Content-Type"] = ctype
    r = urllib.request.Request(BASE + path, data=data, headers=headers, method=method)
    with urllib.request.urlopen(r, timeout=40) as resp:
        return resp.status, resp.read()


def main():
    email, password = os.environ.get("QA_EMAIL"), os.environ.get("QA_PASSWORD")
    if not email or not password:
        print("MEDIA_SIGN_NO_CREDS")
        return 0
    try:
        _, body = call("/auth/v1/token?grant_type=password", "POST",
                       json.dumps({"email": email, "password": password}).encode())
        auth = json.loads(body)
        token = auth.get("access_token")
        uid = (auth.get("user") or {}).get("id")
        if not token:
            print("MEDIA_SIGN_SIGNIN_FAILED")
            return 0

        path = "%s/media-sign-probe-%d.png" % (uid, os.getpid())
        st, _ = call("/storage/v1/object/chat-media/" + path, "POST", PNG, token, "image/png")
        if st not in (200, 201):
            print("MEDIA_SIGN_UPLOAD=http_%d" % st)
            return 0

        payload = json.dumps({"action": "sign", "paths": [path], "ttl": 300}).encode()
        st, body = call("/functions/v1/media-sign", "POST", payload, token)
        print("MEDIA_SIGN_HTTP=%d" % st)
        url = ""
        if st in (200, 201):
            try:
                data = json.loads(body)
                url = (data.get("urls") or {}).get(path) or (data.get("signed") or {}).get(path) or ""
            except Exception:  # noqa: BLE001
                url = ""
        print("MEDIA_SIGN_URL=%s" % ("ok" if url else "missing"))

        if url:
            with urllib.request.urlopen(url, timeout=40) as r:
                got = r.read()
            print("MEDIA_SIGN_READ=%s" % ("ok" if got == PNG else "mismatch:%d" % len(got)))

        st, _ = call("/storage/v1/object/chat-media/" + path, "DELETE", None, token)
        print("MEDIA_SIGN_CLEAN=%s" % ("ok" if st in (200, 204) else "http_%d" % st))
        if url and st in (200, 204):
            print("MEDIA_SIGN_OK=1")
        return 0
    except urllib.error.HTTPError as e:
        print("MEDIA_SIGN_ERR_%d %s" % (e.code, e.read().decode()[:200].replace("\n", " ")))
        return 0
    except Exception as e:  # noqa: BLE001
        print("MEDIA_SIGN_ERROR %s" % e)
        return 0


if __name__ == "__main__":
    sys.exit(main())
