#!/usr/bin/env bash
# غلاف إلزامي لكل سكربت فحص (قرار main، ٣٠/١٢).
#
# القاعدة: **مفيش ماركر فيه FAILED يعدّي أخضر.**
# السبب: خطوات الفحص كانت `continue-on-error: true`، وأكتر من ٢٠ سكربت بيطبعوا
# `*_FAILED`، فالران يطلع أخضر وفيه فشل مدفون — وشهادات صفوف الشيت بقت على رانات زي دي.
#
# الاستخدام:
#   bash scripts/run_check.sh python3 scripts/check_posts_rw.py
#
# بيشغّل الأمر، بيـtee اللوج في /tmp/ci/<name>.log، وبعدين:
#   - لو اللوج فيه أي `<TOKEN>_FAILED` → بيطبع CHECK_MARKER_FAILED ويخرّج ١.
#   - غير كده بيخرّج بكود السكربت نفسه.
# أي ماركر متوقّع لازم يتسمّى *_DIAGNOSTIC، مش *_FAILED.
set -uo pipefail

if [ "$#" -lt 1 ]; then
  echo "RUN_CHECK_USAGE_MISSING"
  exit 2
fi

name="$(basename "$1" .py)"
name="${name%.sh}"
mkdir -p /tmp/ci
log="/tmp/ci/${name}.log"

# تسجيل الدخول لـSupabase بيرجع 504 ساعات (الخدمة تحت الحمل) والسكربت بيموت من الباب
# قبل ما يكتب أي صف. إعادة المحاولة هنا مش بتخفي فشل: نفس الماركر لو 504 فضل موجود،
# ومش بنعيد غير لما اللوج ميبقاش فيه أي علامة إن حاجة اتكتبت فعلًا.
attempt=1
while : ; do
  bash -c "$*" 2>&1 | tee "$log"
  rc="${PIPESTATUS[0]}"
  if [ "$attempt" -lt 3 ] &&
     grep -qE '[A-Z][A-Z0-9_]*_SIGNIN_FAILED http_5' "$log" &&
     ! grep -qE '_OK=1|_CREATED|_READBACK|_CLEAN|_DELETED' "$log"; then
    attempt=$((attempt+1))
    echo "RUN_CHECK_RETRY attempt=$attempt reason=signin_5xx"
    sleep 20
    continue
  fi
  break
done
echo "RUN_CHECK_ATTEMPTS script=${name} attempts=${attempt}"

markers="$(grep -oE '[A-Z][A-Z0-9_]*_FAILED' "$log" | sort -u | tr '\n' ' ' || true)"
if [ -n "${markers// /}" ]; then
  echo "CHECK_MARKER_FAILED script=${name} markers=${markers}"
  exit 1
fi

# قرار main ٣٠/١٢: أي ماركر `ok=false` كمان بيفشّل — ماركر بيقول فشل والران بيقول تمام ممنوع.
false_markers="$(grep -oE '[A-Z][A-Z0-9_]* ok=false' "$log" | sort -u | tr '\n' ' ' || true)"
if [ -n "${false_markers// /}" ]; then
  echo "CHECK_MARKER_FAILED script=${name} markers=${false_markers}"
  exit 1
fi

echo "CHECK_MARKER_OK script=${name} rc=${rc}"
exit "$rc"
