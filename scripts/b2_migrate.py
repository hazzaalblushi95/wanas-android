"""Copy WANAS media from Supabase Storage to B2 via the media-migrate edge function.

Idempotent: the function skips files already in media_map with a matching sha256,
so a re-run resumes where it stopped. Nothing is deleted from Supabase.

Env: QA_EMAIL, QA_PASSWORD (repo secrets). Prints one MIG line per batch.
"""
import json
import os
import sys
import time
import urllib.request

BASE = "https://jsahypfghttityckdkpu.supabase.co"
ANON = (
    "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.eyJpc3MiOiJzdXBhYmFzZSIsInJlZiI6ImpzYWh5cGZn"
    "aHR0aXR5Y2tka3B1Iiwicm9sZSI6ImFub24iLCJpYXQiOjE3OTMwOTkxNjcsImV4cCI6MjEwODY3NTE2N"
    "30.gtEkiOxG38KM0SKfzgvXEHRub77LoxkSGbFGsZCDHAU"
)


def post(url, body, token=None, timeout=300):
    data = json.dumps(body).encode()
    req = urllib.request.Request(url, data=data, method="POST")
    req.add_header("Content-Type", "application/json")
    req.add_header("apikey", ANON)
    req.add_header("Authorization", "Bearer " + (token or ANON))
    with urllib.request.urlopen(req, timeout=timeout) as r:
        return json.loads(r.read().decode())


def login():
    email = os.environ["QA_EMAIL"]
    password = os.environ["QA_PASSWORD"]
    out = post(BASE + "/auth/v1/token?grant_type=password", {"email": email, "password": password})
    return out["access_token"]


def main():
    token = login()
    print("MIG_LOGIN_OK", flush=True)
    buckets = sys.argv[1:] or ["chat-media", "dm-media"]
    grand = {"copied": 0, "skipped": 0, "failed": 0}
    for bucket in buckets:
        after = ""
        for _ in range(200):
            out = post(
                BASE + "/functions/v1/media-migrate",
                {"bucket": bucket, "after": after, "limit": 6},
                token=token,
            )
            if "error" in out:
                print("MIG_ERROR", bucket, out, flush=True)
                return 1
            grand["copied"] += out.get("copied", 0)
            grand["skipped"] += out.get("skipped", 0)
            grand["failed"] += len(out.get("failed", []))
            print(
                "MIG bucket=%s total=%s done=%s remaining=%s copied=%s skipped=%s failed=%s next=%s"
                % (
                    bucket,
                    out.get("total"),
                    out.get("done"),
                    out.get("remaining"),
                    out.get("copied"),
                    out.get("skipped"),
                    len(out.get("failed", [])),
                    out.get("next_after"),
                ),
                flush=True,
            )
            for f in out.get("failed", []):
                print("MIG_FAILED_ITEM", f, flush=True)
            if not out.get("done"):
                break
            after = out.get("next_after") or ""
            if out.get("remaining", 0) <= 0:
                break
            time.sleep(0.4)
    print("MIG_SUMMARY copied=%s skipped=%s failed=%s" % (grand["copied"], grand["skipped"], grand["failed"]), flush=True)
    return 0


if __name__ == "__main__":
    sys.exit(main())
