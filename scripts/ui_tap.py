#!/usr/bin/env python3
"""Tap the centre of a UI node, located by its text or content description.

    ui_tap.py --by desc --value "البريد الإلكتروني"      # tap it
    ui_tap.py --by text --value "دخول" --wait 60         # wait until it appears, then tap
    ui_tap.py --by text --value "دخول" --check           # only report presence

Prints TAP_OK x,y / TAP_MISS / FOUND / MISSING and exits 0/1 so a shell caller can branch.
"""
import argparse
import re
import subprocess
import sys
import time
import xml.etree.ElementTree as ET

DUMP = "/sdcard/ui.xml"


def dump():
    subprocess.run(["adb", "shell", "uiautomator", "dump", DUMP],
                   stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL, check=False)
    out = subprocess.run(["adb", "shell", "cat", DUMP],
                         capture_output=True, text=True, check=False).stdout
    return out if out.strip().startswith("<") else ""


def find(xml, by, value, prefer="top"):
    if not xml:
        return None
    try:
        root = ET.fromstring(xml)
    except ET.ParseError:
        return None
    hits = []
    for node in root.iter("node"):
        hay = node.get("content-desc" if by == "desc" else "text", "")
        if hay and value in hay:
            m = re.match(r"\[(\d+),(\d+)\]\[(\d+),(\d+)\]", node.get("bounds", ""))
            if not m:
                continue
            x1, y1, x2, y2 = (int(v) for v in m.groups())
            hits.append(((x1 + x2) // 2, (y1 + y2) // 2))
    if not hits:
        return None
    if prefer == "bottom":
        return max(hits, key=lambda h: h[1])
    return hits[0]


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--by", choices=["text", "desc"], default="text")
    ap.add_argument("--value", required=True)
    ap.add_argument("--wait", type=int, default=0)
    ap.add_argument("--check", action="store_true")
    ap.add_argument("--prefer", choices=["top", "bottom"], default="top")
    args = ap.parse_args()

    deadline = time.time() + args.wait
    while True:
        hit = find(dump(), args.by, args.value, args.prefer)
        if hit or time.time() >= deadline:
            break
        time.sleep(3)

    if not hit:
        print("MISSING" if args.check else "TAP_MISS")
        return 1
    if args.check:
        print("FOUND %d,%d" % hit)
        return 0
    subprocess.run(["adb", "shell", "input", "tap", str(hit[0]), str(hit[1])], check=False)
    print("TAP_OK %d,%d" % hit)
    return 0


if __name__ == "__main__":
    sys.exit(main())
