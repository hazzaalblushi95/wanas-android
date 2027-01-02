#!/usr/bin/env python3
"""تسجيل دخول واحد مشترك لسكربتات الفحص — بدل ما كل سكربت يسجّل دخول من جديد.

السبب (٢/١): ران واحد كان بيعمل ٢٠+ تسجيل دخول لـSupabase، والبوابة بترد 504 على
تسجيل الدخول تحت الحمل/حد المعدل، فالرانات تطلع حمرا والبند نفسه سليم.
هنا التوكن بيتخزّن في /tmp/ci/token-<hash>.json ويتشارك بين كل السكربتات في نفس
الران لحد ما يقرب ينتهي (افتراضي ٤٥ دقيقة، والعمر الحقيقي للسوبابيز ساعة).

الاستخدام:
    import ci_auth
    status, payload = ci_auth.sign_in(email, password)   # نفس شكل رد /auth/v1/token

ملاحظة: ده تسريع لأداة القياس بس — مفيش أي تغيير في التطبيق ولا في الصلاحيات.
"""
import hashlib
import json
import os
import time
import urllib.error
import urllib.request

BASE = "https://jsahypfghttityckdkpu.supabase.co"
CACHE_DIR = os.environ.get("CI_TOKEN_DIR", "/tmp/ci")
TTL = int(os.environ.get("CI_TOKEN_TTL", "2700"))
_ANON_FILE = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..",
                          "app/src/main/java/app/wanas/data/Supabase.kt")


def anon_key():
    key = os.environ.get("SUPABASE_ANON")
    if key:
        return key
    src = open(_ANON_FILE, encoding="utf8").read()
    return src.split('SUPABASE_ANON = "')[1].split('"')[0]


def _cache_path(email):
    tag = hashlib.sha256(email.strip().lower().encode()).hexdigest()[:16]
    return os.path.join(CACHE_DIR, "token-" + tag + ".json")


def _read_cache(email):
    path = _cache_path(email)
    try:
        with open(path, encoding="utf8") as f:
            row = json.load(f)
        if row.get("expires_at", 0) > time.time():
            return row.get("payload")
    except Exception:  # noqa: BLE001 — كاش مكسور = نداء جديد، مش فشل
        return None
    return None


def _write_cache(email, payload):
    try:
        os.makedirs(CACHE_DIR, exist_ok=True)
        path = _cache_path(email)
        tmp = path + ".tmp"
        with open(tmp, "w", encoding="utf8") as f:
            json.dump({"expires_at": time.time() + TTL, "payload": payload}, f)
        os.replace(tmp, path)
    except Exception:  # noqa: BLE001
        pass


def _post(email, password, timeout):
    body = json.dumps({"email": email, "password": password}).encode()
    req = urllib.request.Request(
        BASE + "/auth/v1/token?grant_type=password",
        data=body,
        headers={
            "apikey": anon_key(),
            "Content-Type": "application/json",
        },
        method="POST",
    )
    try:
        with urllib.request.urlopen(req, timeout=timeout) as r:
            text = r.read().decode("utf8", "ignore")
            try:
                return r.status, json.loads(text)
            except Exception:  # noqa: BLE001
                return r.status, text
    except urllib.error.HTTPError as e:
        return e.code, e.read().decode("utf8", "ignore")
    except Exception as e:  # noqa: BLE001 — شبكة/تايم أوت
        return 0, str(e)


def sign_in(email, password, timeout=60, attempts=2, backoff=8):
    """يرجّع (status, payload) زي /auth/v1/token. من الكاش لو لسه صالح.

    على 5xx/تايم أوت بيعيد `attempts` مرات بفاصل `backoff` — الخدمة ساعات بترد 504.
    """
    if not email or not password:
        return 0, "no credentials"
    cached = _read_cache(email)
    if cached is not None:
        return 200, cached
    status, payload = 0, "not called"
    for attempt in range(1, max(1, attempts) + 1):
        status, payload = _post(email, password, timeout)
        if status == 200 and isinstance(payload, dict) and payload.get("access_token"):
            _write_cache(email, payload)
            return status, payload
        if status in (400, 401):
            return status, payload
        if attempt < attempts:
            time.sleep(backoff)
    return status, payload
