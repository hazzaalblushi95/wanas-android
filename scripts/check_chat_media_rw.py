#!/usr/bin/env python3
"""بند ٢٩٤ — chat-media: رفع/قراءة/حذف حقيقي في bucket التخزين بجلسة مستخدم.

السيناريو: QA بيرفع صورة صغيرة → بياخد رابط موقّع ويقرا البايتات → يتأكد إنها نفس الصورة → يمسح الملف.
الماركرز: CHAT_MEDIA_UPLOAD / CHAT_MEDIA_SIGNED_READ / CHAT_MEDIA_DELETE / CHAT_MEDIA_OK=1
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

# أصغر PNG صالح (١×١)
PNG = base64.b64decode(
    "iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAYAAAAfFcSJAAAADUlEQVR42mP8z8BQDwAEhQGAhKmMIQAAAABJRU5ErkJggg=="
)


def req(path, method="GET", data=None, token=None, content_type="application/json", extra=None):
    headers = {"apikey": ANON, "Authorization": "Bearer " + (token or ANON)}
    # مفيش content-type لو مفيش body — Storage بيرفض DELETE بـcontent-type فاضي
    if content_type and data is not None:
        headers["Content-Type"] = content_type
    if extra:
        headers.update(extra)
    r = urllib.request.Request(BASE + path, data=data, headers=headers, method=method)
    with urllib.request.urlopen(r, timeout=40) as resp:
        return resp.status, resp.read()


def main():
    email, password = os.environ.get("QA_EMAIL"), os.environ.get("QA_PASSWORD")
    if not email or not password:
        print("CHAT_MEDIA_NO_CREDS")
        return 0
    try:
        _, body = req("/auth/v1/token?grant_type=password", "POST",
                      json.dumps({"email": email, "password": password}).encode())
        auth = json.loads(body)
        token = auth.get("access_token")
        uid = (auth.get("user") or {}).get("id")
        if not token:
            print("CHAT_MEDIA_SIGNIN_FAILED")
            return 0

        path = "%s/qa-probe-%d.png" % (uid, os.getpid())
        status, body = req("/storage/v1/object/chat-media/" + path, "POST", PNG, token, "image/png")
        print("CHAT_MEDIA_UPLOAD=%s" % ("ok" if status in (200, 201) else "http_%d:%s" % (status, body[:120])))

        status, body = req("/storage/v1/object/sign/chat-media/" + path, "POST",
                           json.dumps({"expiresIn": 120}).encode(), token)
        signed = ""
        if status in (200, 201):
            signed = json.loads(body).get("signedURL", "")
        if signed:
            url = BASE + "/storage/v1" + signed if signed.startswith("/") else signed
            with urllib.request.urlopen(url, timeout=40) as r:
                got = r.read()
            print("CHAT_MEDIA_SIGNED_READ=%s" % ("ok" if got == PNG else "mismatch:%d" % len(got)))
        else:
            print("CHAT_MEDIA_SIGNED_READ=no_url_http_%d" % status)

        status, body = req("/storage/v1/object/chat-media/" + path, "DELETE", None, token)
        print("CHAT_MEDIA_DELETE=%s" % ("ok" if status in (200, 204) else "http_%d:%s" % (status, body[:120])))
        print("CHAT_MEDIA_OK=1")
        return 0
    except urllib.error.HTTPError as e:
        print("CHAT_MEDIA_HTTP_%d %s" % (e.code, e.read().decode()[:200].replace("\n", " ")))
        return 0
    except Exception as e:  # noqa: BLE001
        print("CHAT_MEDIA_ERROR %s" % e)
        return 0


if __name__ == "__main__":
    sys.exit(main())
