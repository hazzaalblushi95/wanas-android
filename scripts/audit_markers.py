#!/usr/bin/env python3
"""مسح ماركرز الفشل في لوجات الرانات اللي صفوف «تم» بتستشهد بيها."""
import json
import re
import subprocess
import sys

REPO = "hazzaalblushi95/wanas-android"
SUSPECT = re.compile(r"(=0\b|=no\b|=false\b|http_4\d\d|denied|no_policy|REJECTED=no|FAILED|MISMATCH|leftover|LEAK)")
STEP = re.compile(r"^\d{4}-\d\d-\d\dT[\d:.]+Z\s+([^\t]+)\t")


def gh(args):
    return subprocess.run(["gh"] + args, capture_output=True, text=True).stdout


def job_log(run_id):
    jobs = json.loads(gh(["api", f"/repos/{REPO}/actions/runs/{run_id}/jobs"]) or "{}").get("jobs", [])
    for j in jobs:
        if j.get("name") == "instrumentation":
            return gh(["api", "--allow-escape-sequences", f"/repos/{REPO}/actions/jobs/{j['id']}/logs"])
    return ""


def main():
    runs = sys.argv[1:]
    out = {}
    for run in runs:
        log = job_log(run)
        cur = "?"
        hits = []
        for line in log.splitlines():
            m = STEP.match(line)
            if m:
                cur = m.group(1).strip()
            body = re.sub(r"^\S+Z\s+", "", line)
            if SUSPECT.search(body) and ("=" in body or "http_" in body):
                hits.append((cur, body.strip()[:150]))
        out[run] = hits
        print("== run %s : %d suspicious lines" % (run, len(hits)))
        for step, body in hits:
            print("   [%s] %s" % (step[:45], body))
    json.dump(out, open("/tmp/audit.json", "w"), ensure_ascii=False, indent=1)


if __name__ == "__main__":
    main()
