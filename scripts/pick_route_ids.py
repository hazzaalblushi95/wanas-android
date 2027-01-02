#!/usr/bin/env python3
"""بيطلع معرّفات حقيقية (غرفة مجلس + بوست) عشان لقطات الراوتس الجديدة."""
import json, os, urllib.request, urllib.error
import ci_auth

BASE = "https://jsahypfghttityckdkpu.supabase.co"
ANON = ("eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.eyJpc3MiOiJzdXBhYmFzZSIsInJlZiI6ImpzYWh5cGZnaHR0aXR5"
        "Y2tka3B1Iiwicm9sZSI6ImFub24iLCJpYXQiOjE3OTMwOTkxNjcsImV4cCI6MjEwODY3NTE2N30."
        "gtEkiOxG38KM0SKfzgvXEHRub77LoxkSGbFGsZCDHAU")


def get(path, token):
    req = urllib.request.Request(BASE + path, headers={"apikey": ANON, "Authorization": "Bearer " + token})
    with urllib.request.urlopen(req, timeout=30) as r:
        return json.loads(r.read().decode() or "[]")


def main():
    email, pw = os.environ.get("QA_EMAIL"), os.environ.get("QA_PASSWORD")
    if not email or not pw:
        print("ROOM=")
        print("POST=")
        return
    _st, _auth = ci_auth.sign_in(email, pw, timeout=30)
    token = _auth["access_token"] if isinstance(_auth, dict) else ""
    fixed = os.environ.get("ROOM", "").strip()
    rooms = get("/rest/v1/majlis_rooms?select=id&status=neq.ended&limit=1", token) if not fixed else [{"id": fixed}]
    posts = get("/rest/v1/posts?select=id&deleted_at=is.null&limit=1", token)
    print("ROOM=" + (rooms[0]["id"] if rooms else ""))
    print("LIVE=" + os.environ.get("LIVE", "").strip())
    print("POST=" + (posts[0]["id"] if posts else ""))


if __name__ == "__main__":
    main()
