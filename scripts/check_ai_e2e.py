#!/usr/bin/env python3
"""اختبار AI حقيقي صغير جدًا — بإذن الوالد (٢٧ ديسمبر، ٣:٠٣ص).

١) ai-job-worker: مهمة نصية صغيرة جدًا على محادثة QA، ومراقبة الحالة من queued لحالة نهائية.
٢) ai-tts: جملة ٣ كلمات، والتأكد إن الصوت رجع فعليًا (بايتات أو رابط).

ممنوع أي تكرار لو رجع خطأ مزوّد (quota/rate) — بنسجّل وبنقف.
الماركرز: AI_JOB_QUEUED · AI_JOB_FINAL · AI_JOB_RESULT_CHARS · AI_JOB_WORKER_OK ·
          AI_TTS_OK · AI_TTS_BYTES
"""
import json
import os
import sys
import time
import urllib.error
import urllib.request

BASE = "https://jsahypfghttityckdkpu.supabase.co"
ANON = ("eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.eyJpc3MiOiJzdXBhYmFzZSIsInJlZiI6ImpzYWh5cGZnaHR0aXR5"
        "Y2tka3B1Iiwicm9sZSI6ImFub24iLCJpYXQiOjE3OTMwOTkxNjcsImV4cCI6MjEwODY3NTE2N30."
        "gtEkiOxG38KM0SKfzgvXEHRub77LoxkSGbFGsZCDHAU")

TOKEN = None
UID = None
CLEANUP = []


def call(path, method="GET", payload=None, token=None, prefer="return=representation", raw_url=None):
    data = json.dumps(payload).encode() if payload is not None else None
    headers = {"apikey": ANON, "Authorization": "Bearer " + (token or TOKEN or ANON)}
    if data is not None:
        headers["Content-Type"] = "application/json"
        headers["Prefer"] = prefer
    r = urllib.request.Request(raw_url or (BASE + path), data=data, headers=headers, method=method)
    try:
        with urllib.request.urlopen(r, timeout=60) as resp:
            body = resp.read().decode()
            return resp.status, (json.loads(body) if body.strip() else [])
    except urllib.error.HTTPError as e:
        raw = e.read().decode()
        try:
            return e.code, json.loads(raw)
        except Exception:  # noqa: BLE001
            return e.code, {"raw": raw[:300]}


def msg(body):
    if isinstance(body, dict):
        return str(body.get("message") or body.get("error") or body.get("code") or body)[:180]
    return str(body)[:180]


def main():
    global TOKEN, UID
    email, password = os.environ.get("QA_EMAIL"), os.environ.get("QA_PASSWORD")
    if not email or not password:
        print("AI_NO_CREDS")
        return 0
    st, auth = call("/auth/v1/token?grant_type=password", "POST", {"email": email, "password": password})
    TOKEN = auth.get("access_token") if isinstance(auth, dict) else None
    UID = (auth.get("user") or {}).get("id") if isinstance(auth, dict) else None
    if not TOKEN or not UID:
        print("AI_SIGNIN_FAILED http_%d" % st)
        return 0

    # ── ai-job-worker: أصغر مهمة ممكنة ───────────────────────────────
    st, made = call("/rest/v1/ai_chats", "POST", {"user_id": UID, "title": "ci-ai-e2e", "messages": []}, TOKEN)
    chat = made[0]["id"] if st in (200, 201) and isinstance(made, list) and made else None
    if chat:
        CLEANUP.append("ai_chats:" + chat)
        st, job = call("/rest/v1/ai_jobs", "POST",
                       {"user_id": UID, "chat_id": chat, "kind": "chat", "status": "queued",
                        "prompt": "قل: تم"}, TOKEN)
        jid = job[0]["id"] if st in (200, 201) and isinstance(job, list) and job else None
        print("AI_JOB_QUEUED=%s" % ("ok" if jid else "http_%d %s" % (st, msg(job))))
        if jid:
            CLEANUP.append("ai_jobs:" + jid)
            st2, res = call(None, "POST", {"job_id": jid}, raw_url=BASE + "/functions/v1/ai-job-worker")
            print("AI_JOB_WORKER_CALL=http_%d %s" % (st2, msg(res)))
            final, status, result = None, None, None
            for _ in range(20):
                st3, rows = call("/rest/v1/ai_jobs?select=id,status,result,error&id=eq." + jid)
                if st3 == 200 and isinstance(rows, list) and rows:
                    status = rows[0].get("status")
                    result = rows[0].get("result")
                    if status in ("done", "error", "failed", "completed"):
                        final = status
                        break
                time.sleep(3)
            print("AI_JOB_FINAL=%s" % (final or status or "unknown"))
            text = ""
            if isinstance(result, dict):
                text = str(result.get("text") or result.get("content") or result.get("message") or "")
            elif isinstance(result, str):
                text = result
            print("AI_JOB_RESULT_CHARS=%d" % len(text))
            print("AI_JOB_WORKER_OK=%s" % ("1" if final in ("done", "completed") and len(text) > 0 else "0"))
    else:
        print("AI_JOB_QUEUED=no_chat http_%d %s" % (st, msg(made)))

    # ── ai-tts: جملة ٣ كلمات ─────────────────────────────────────────
    st, tts = call(None, "POST", {"text": "أهلا بيك"}, raw_url=BASE + "/functions/v1/ai-tts")
    size = 0
    if st == 200:
        if isinstance(tts, dict):
            url = tts.get("url") or tts.get("audio_url")
            if url:
                try:
                    with urllib.request.urlopen(url, timeout=40) as r:
                        size = len(r.read())
                except Exception:  # noqa: BLE001
                    size = -1
            else:
                size = len(json.dumps(tts).encode())
    print("AI_TTS_HTTP=%d %s" % (st, msg(tts)))
    print("AI_TTS_BYTES=%d" % size)
    print("AI_TTS_OK=%s" % ("1" if st == 200 and size > 0 else "0"))

    for item in list(CLEANUP):
        table, rid = item.split(":", 1)
        st, _ = call("/rest/v1/%s?id=eq.%s" % (table, rid), "DELETE")
        st2, left = call("/rest/v1/%s?select=id&id=eq.%s" % (table, rid))
        gone = st in (200, 204) and st2 == 200 and isinstance(left, list) and not left
        print("AI_CLEAN_%s=%s" % (table, "ok" if gone else "left"))
    print("AI_CLEANUP=%s" % (",".join(CLEANUP) if CLEANUP else "none"))
    return 0


if __name__ == "__main__":
    sys.exit(main())
