-- بند ٢٨٩ — تمييز منصة الإصدار في app_releases (native / rn)
-- السبب: صف RN 1.0.21 مينفعش يعمل «تحديث» أو قفل لتطبيق نيتيف 2.0.0.
-- الصفوف القديمة بتتحسب rn (default) فمفيش أثر على المنشور الحالي.
alter table public.app_releases
  add column if not exists platform text not null default 'rn';

-- قراءة سريعة للتأكيد
select version, platform, mandatory, created_at
from public.app_releases
order by created_at desc
limit 10;
