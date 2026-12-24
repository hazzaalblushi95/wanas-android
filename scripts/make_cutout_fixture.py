#!/usr/bin/env python3
"""بيعمل صورة اختبار للتفريغ: خلفية زرقا سادة وفي نصها دايرة حمرا.

الخلفية السادة بتخلي الخوارزمية تشيلها كلها، فالنتيجة المفروضة معروفة:
الدواير بس اللي تفضل، والباقي شفاف. من غير مكتبات — PNG بإيدينا.
"""
import struct, sys, zlib

W = H = 600
BG = (30, 90, 200)
FG = (220, 40, 40)
CX = CY = 300
R = 170

rows = []
for y in range(H):
    row = bytearray()
    row.append(0)  # filter type 0
    for x in range(W):
        inside = (x - CX) ** 2 + (y - CY) ** 2 <= R * R
        r, g, b = FG if inside else BG
        row += bytes((r, g, b))
    rows.append(bytes(row))

raw = b"".join(rows)


def chunk(tag, data):
    return struct.pack(">I", len(data)) + tag + data + struct.pack(">I", zlib.crc32(tag + data) & 0xFFFFFFFF)


png = b"\x89PNG\r\n\x1a\n"
png += chunk(b"IHDR", struct.pack(">IIBBBBB", W, H, 8, 2, 0, 0, 0))
png += chunk(b"IDAT", zlib.compress(raw, 9))
png += chunk(b"IEND", b"")

out = sys.argv[1] if len(sys.argv) > 1 else "cutout-fixture.png"
open(out, "wb").write(png)
area = sum(1 for y in range(H) for x in range(W) if (x - CX) ** 2 + (y - CY) ** 2 > R * R)
print(f"FIXTURE {out} {W}x{H} expected_removed={area / (W * H):.2f}")
