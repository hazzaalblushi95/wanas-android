#!/usr/bin/env python3
"""Print the text visible in the top band of the screen (above the tab bar).

Used to prove a tab actually navigated: two different tabs must not show the same
header, and a playing video must not be mistaken for a successful tap.
"""
import re
import subprocess
import sys
import xml.etree.ElementTree as ET

TOP_LIMIT = 520


def dump():
    subprocess.run(["adb", "shell", "uiautomator", "dump", "/sdcard/ui.xml"],
                   stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL, check=False)
    return subprocess.run(["adb", "shell", "cat", "/sdcard/ui.xml"],
                          capture_output=True, text=True, check=False).stdout


def main():
    xml = dump()
    if not xml.strip().startswith("<"):
        print("ERR no-dump")
        return 2
    try:
        root = ET.fromstring(xml)
    except ET.ParseError as exc:
        print("ERR %s" % exc)
        return 2
    parts = []
    for node in root.iter("node"):
        text = (node.get("text") or node.get("content-desc") or "").strip()
        if not text:
            continue
        m = re.match(r"\[(\d+),(\d+)\]\[(\d+),(\d+)\]", node.get("bounds", ""))
        if not m:
            continue
        if int(m.group(4)) > TOP_LIMIT:
            continue
        if text not in parts:
            parts.append(text)
    print(" | ".join(parts) if parts else "EMPTY")
    return 0


if __name__ == "__main__":
    sys.exit(main())
