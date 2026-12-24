#!/usr/bin/env python3
"""يبعت إشارة «بيكتب…» من حساب QA2 لحساب QA1 — عشان مؤشر الكتابة يتأكد على الجهاز.

التطبيق بيسمع على قناة بث اسمها typing-to-<uid> وحدثه typing بحمولة {from, typing}
(نفس lib/typing-signal.ts). السكربت بيعمل WebSocket بسيط بالـsocket العادي
عشان مفيش مكتبة websockets على الـrunner.

الاستخدام: typing_sender.py <QA1_uid> [ثواني]
"""
import base64, json, os, socket, ssl, struct, sys, time, urllib.request, urllib.error

BASE = "https://jsahypfghttityckdkpu.supabase.co"
ANON = os.environ.get("SUPABASE_ANON") or open(
    "app/src/main/java/app/wanas/data/Supabase.kt", encoding="utf8"
).read().split('SUPABASE_ANON = "')[1].split('"')[0]
EMAIL = os.environ.get("QA2_EMAIL", "")
PASSWORD = os.environ.get("QA2_PASSWORD", "")
TARGET = sys.argv[1] if len(sys.argv) > 1 else ""
HOLD = int(sys.argv[2]) if len(sys.argv) > 2 else 6


def login():
    req = urllib.request.Request(
        BASE + "/auth/v1/token?grant_type=password",
        data=json.dumps({"email": EMAIL, "password": PASSWORD}).encode(),
        headers={"apikey": ANON, "Content-Type": "application/json"},
        method="POST",
    )
    with urllib.request.urlopen(req, timeout=60) as r:
        tok = json.loads(r.read().decode())
    return tok["access_token"], tok["user"]["id"]


def frame(payload: str) -> bytes:
    data = payload.encode()
    header = bytearray([0x81])
    n = len(data)
    mask = os.urandom(4)
    if n < 126:
        header.append(0x80 | n)
    elif n < 65536:
        header.append(0x80 | 126)
        header += struct.pack(">H", n)
    else:
        header.append(0x80 | 127)
        header += struct.pack(">Q", n)
    header += mask
    masked = bytes(b ^ mask[i % 4] for i, b in enumerate(data))
    return bytes(header) + masked


def main():
    if not EMAIL or not PASSWORD or not TARGET:
        print("SKIP: محتاج QA2_EMAIL/QA2_PASSWORD وuid الهدف")
        return
    token, me = login()
    host = BASE.replace("https://", "")
    path = f"/realtime/v1/websocket?apikey={ANON}&vsn=1.0.0"
    raw = socket.create_connection((host, 443), timeout=15)
    sock = ssl.create_default_context().wrap_socket(raw, server_hostname=host)
    key = base64.b64encode(os.urandom(16)).decode()
    sock.sendall(
        (
            f"GET {path} HTTP/1.1\r\nHost: {host}\r\nUpgrade: websocket\r\n"
            f"Connection: Upgrade\r\nSec-WebSocket-Key: {key}\r\n"
            "Sec-WebSocket-Version: 13\r\n\r\n"
        ).encode()
    )
    sock.settimeout(15)
    try:
        handshake = sock.recv(4096).decode("utf8", "ignore")
    except Exception as e:
        print("HANDSHAKE_TIMEOUT", e)
        return
    if "101" not in handshake.split("\r\n")[0]:
        print("HANDSHAKE_FAILED", handshake.split("\r\n")[0])
        return
    print("WS_OPEN")

    topic = f"realtime:typing-to-{TARGET}"
    join = {
        "topic": topic,
        "event": "phx_join",
        "payload": {
            "config": {"broadcast": {"self": False, "ack": False}},
            "access_token": token,
        },
        "ref": "1",
    }
    sock.sendall(frame(json.dumps(join)))
    # التوكن كحدث منفصل كمان، زي ما التطبيق بيعمل
    sock.sendall(frame(json.dumps({
        "topic": topic, "event": "access_token",
        "payload": {"access_token": token}, "ref": "9",
    })))
    time.sleep(1.5)
    try:
        reply = sock.recv(8192).decode("utf8", "ignore")
        print("JOIN_REPLY", "ok" if '"status":"ok"' in reply else reply[:160])
    except Exception as e:
        print("JOIN_REPLY_TIMEOUT", e)
    send = {
        "topic": topic,
        "event": "broadcast",
        "payload": {"type": "broadcast", "event": "typing", "payload": {"from": me, "typing": True}},
        "ref": "2",
    }
    sock.sendall(frame(json.dumps(send)))
    print("TYPING_SENT", "from=" + me, "to=" + TARGET)
    time.sleep(HOLD)
    stop = json.loads(json.dumps(send))
    stop["payload"]["payload"]["typing"] = False
    stop["ref"] = "3"
    sock.sendall(frame(json.dumps(stop)))
    print("TYPING_STOPPED")
    time.sleep(0.5)
    try:
        sock.close()
    except Exception:
        pass


if __name__ == "__main__":
    main()
