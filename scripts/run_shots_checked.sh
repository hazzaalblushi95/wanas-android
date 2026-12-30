#!/usr/bin/env bash
# نفس قاعدة الغلاف، بس لسكربت تدقيق الشاشات الطويل `scripts/shots.sh`
# (بيتشغّل جوه خطوة المحاكي في الـworkflow الليلي، مش كخطوة run عادية).
# أي `<TOKEN>_FAILED` في مخرجاته = الران أحمر، مش أخضر وفيه فشل مدفون.
set -uo pipefail
mkdir -p /tmp/ci
log="/tmp/ci/shots.log"
bash scripts/shots.sh 2>&1 | tee "$log"
rc="${PIPESTATUS[0]}"
markers="$(grep -oE '[A-Z][A-Z0-9_]*_FAILED' "$log" | sort -u | tr '\n' ' ' || true)"
if [ -n "${markers// /}" ]; then
  echo "CHECK_MARKER_FAILED script=shots markers=${markers}"
  exit 1
fi
echo "CHECK_MARKER_OK script=shots rc=${rc}"
exit "$rc"
