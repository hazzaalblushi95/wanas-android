-- إشراف مؤقت لحساب QA (بأمر main) — بيتنفّذ من SQL Editor بصلاحية owner،
-- لأن RLS على admins بيمنع الإدخال من العميل (http 403 / 42501).
-- القاعدة: صف واحد بس، لحساب QA، ويتشال بعد الاختبار (scripts/mod_admin_revoke.py بيعمل ده في CI).

-- إضافة (مرة واحدة، آمنة لو اتكررت)
insert into public.admins (user_id, role, note)
select 'e6489338-db73-4651-a717-da6781814cc8'::uuid, 'moderator', 'QA temp remove after test'
where not exists (
  select 1 from public.admins where user_id = 'e6489338-db73-4651-a717-da6781814cc8'::uuid
);

-- تحقّق
select count(*) as admins_now,
       count(*) filter (where user_id = 'e6489338-db73-4651-a717-da6781814cc8'::uuid) as qa_is_admin,
       string_agg(coalesce(role,'-'), ',') as roles
from public.admins;

-- إزالة (نفس اللي CI بيعمله)
-- delete from public.admins where user_id = 'e6489338-db73-4651-a717-da6781814cc8'::uuid;
