-- بند ٢٨٩ — حالة جداول التحديث (قراءة فقط، آمنة تتشغّل في SQL Editor)
-- اللي اتأكد من الـREST في ٢٦/١٢:
--   app_config  → anon بيقرا (min_app_version=1.0.0 · update_url="" · withdraw_min_egp=200)
--   app_releases→ anon ممنوع: 42501 permission denied for table app_releases (الجدول موجود، الصلاحية على authenticated)
select 'app_config' as t, key, value from public.app_config order by key;
select 'app_releases' as t, version, size_mb, apk_url, mandatory, created_at
from public.app_releases order by created_at desc limit 5;
select relname, relrowsecurity
from pg_class where relname in ('app_config','app_releases');
