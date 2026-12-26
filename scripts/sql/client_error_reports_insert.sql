-- بند ٢٩١ — بلاغات الأعطال: الجدول write-only من برّه، القراءة للأدمن بس، وحدود حجم.
-- الشكل ده اتوافق عليه صراحة من main: INSERT بس للـanon، ممنوع SELECT/UPDATE/DELETE لغير الأدمن،
-- created_at من السيرفر، وحد أقصى ٢٠٠٠ حرف للرسالة و٨٠٠٠ للـstack.

-- ١) وقت السيرفر مش التطبيق
alter table public.client_error_reports
  alter column created_at set default now();

-- ٢) حدود الحجم
alter table public.client_error_reports
  drop constraint if exists client_error_reports_size_ck;
alter table public.client_error_reports
  add constraint client_error_reports_size_ck
  check (
    length(coalesce(message, '')) <= 2000
    and length(coalesce(stack, '')) <= 8000
  ) not valid;

-- ٣) RLS
alter table public.client_error_reports enable row level security;

-- إدخال فقط للزائر والمستخدم المسجّل
drop policy if exists client_error_reports_insert on public.client_error_reports;
create policy client_error_reports_insert on public.client_error_reports
  for insert to anon, authenticated
  with check (true);

-- قراءة للأدمن بس (نفس نمط الإشراف)
drop policy if exists client_error_reports_admin_read on public.client_error_reports;
create policy client_error_reports_admin_read on public.client_error_reports
  for select to authenticated
  using (private.is_admin(auth.uid()));

-- مفيش سياسة update/delete = ممنوعة تمامًا
drop policy if exists client_error_reports_update on public.client_error_reports;
drop policy if exists client_error_reports_delete on public.client_error_reports;

-- ٤) صلاحيات الجدول: anon إدخال بس، authenticated إدخال + قراءة (مفلترة بالسياسة)
revoke all on public.client_error_reports from anon, authenticated;
grant insert on public.client_error_reports to anon, authenticated;
grant select on public.client_error_reports to authenticated;
-- PostgREST محتاج SELECT على الجدول عشان يقدر يعمل INSERT؛ RLS بترجّع صفر صفوف للـanon
-- (مفيش سياسة SELECT للـanon) فمفيش حد بيقرا بلاغات حد تاني.
grant select on public.client_error_reports to anon;

-- ٥) تأكيد الحالة
select relrowsecurity from pg_class where relname = 'client_error_reports';
select policyname, cmd, roles::text from pg_policies where tablename = 'client_error_reports';
