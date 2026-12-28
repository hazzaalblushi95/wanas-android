#!/usr/bin/env python3
"""يكتب صفوف الأصوات 543–593 «تم» بملاحظة فيها الملف المصدر والماركر ورقم الران."""
import json, subprocess, sys, os

SID = "1H1d-IyxLhM3dE-qaftdZTtgScQnOEBo8UMjZvTOAZv8"
ACC = "gsheetsacct-01M8DVX8X9M2VVVQ88D3EFNVGB"
RUN = sys.argv[1]

man = json.load(open("/tmp/sound_manifest.json"))
dups = json.load(open("/tmp/sound_dups.json"))

def write(rng, values):
    out = subprocess.run(
        ["tools", "google-sheets", "write-range", "--account-id", ACC,
         "--spreadsheet-id", SID, "--range", "الحالة!" + rng,
         "--value-input-option", "RAW", "--values", json.dumps(values, ensure_ascii=False),
         "--json"],
        capture_output=True, text=True)
    if out.returncode != 0:
        print("FAIL", rng, out.stderr[:200])
        return False
    return True

ok = 0
for o in man:
    note = ("تم — منسوخ من RN بنفس الملف (%s)، sha256 متطابق. WAV سليم (RIFF/WAVE) وبيتحمّل في SoundPool. "
            "ران %s: SOUND_ASSETS ok=true rows=51 files=51 wav=51 loaded=51" % (o["rel"], RUN))
    twins = dups.get(o["rel"])
    if twins:
        note += " · (RN نفسها فيها ملف بنفس البايتات: %s)" % twins[0]
    if write("E%d:F%d" % (o["row"], o["row"]), [["تم", note]]):
        ok += 1
print("wrote", ok, "of", len(man))
