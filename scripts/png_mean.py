#!/usr/bin/env python3
"""Mean brightness (0..1) of an 8-bit RGB/RGBA PNG, without any image library.

Prints the mean on stdout. Prints "ERR <reason>" and exits 2 when the file is not a
PNG we can decode, so a caller can tell "could not measure" from "measured blank".
"""
import struct
import sys
import zlib


def decode(path):
    with open(path, "rb") as fh:
        data = fh.read()
    if data[:8] != b"\x89PNG\r\n\x1a\n":
        raise ValueError("not a png")
    pos = 8
    width = height = depth = color = None
    idat = []
    while pos < len(data):
        (length,) = struct.unpack(">I", data[pos:pos + 4])
        ctype = data[pos + 4:pos + 8]
        body = data[pos + 8:pos + 8 + length]
        pos += 12 + length
        if ctype == b"IHDR":
            width, height, depth, color = struct.unpack(">IIBB", body[:10])
        elif ctype == b"IDAT":
            idat.append(body)
        elif ctype == b"IEND":
            break
    if depth != 8 or color not in (2, 6):
        raise ValueError("unsupported png depth=%s color=%s" % (depth, color))
    channels = 3 if color == 2 else 4
    raw = zlib.decompress(b"".join(idat))
    stride = width * channels
    out = bytearray(height * stride)
    prev = bytearray(stride)
    p = 0
    for y in range(height):
        f = raw[p]
        p += 1
        line = bytearray(raw[p:p + stride])
        p += stride
        if f == 1:
            for i in range(channels, stride):
                line[i] = (line[i] + line[i - channels]) & 0xFF
        elif f == 2:
            for i in range(stride):
                line[i] = (line[i] + prev[i]) & 0xFF
        elif f == 3:
            for i in range(stride):
                left = line[i - channels] if i >= channels else 0
                line[i] = (line[i] + ((left + prev[i]) >> 1)) & 0xFF
        elif f == 4:
            for i in range(stride):
                a = line[i - channels] if i >= channels else 0
                b = prev[i]
                c = prev[i - channels] if i >= channels else 0
                pa, pb, pc = abs(b - c), abs(a - c), abs(a + b - 2 * c)
                pr = a if (pa <= pb and pa <= pc) else (b if pb <= pc else c)
                line[i] = (line[i] + pr) & 0xFF
        elif f != 0:
            raise ValueError("bad filter %s" % f)
        out[y * stride:(y + 1) * stride] = line
        prev = line
    return width, height, channels, out


def main():
    try:
        width, height, channels, out = decode(sys.argv[1])
    except Exception as exc:  # noqa: BLE001 - reported to the caller, not raised
        print("ERR %s" % exc)
        return 2
    total = 0
    count = 0
    for i in range(0, len(out), channels):
        total += out[i] + out[i + 1] + out[i + 2]
        count += 3
    print("%.4f" % (total / count / 255.0))
    return 0


if __name__ == "__main__":
    sys.exit(main())
