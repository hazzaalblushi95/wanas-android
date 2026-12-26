-- تقييد قراءة mod_cases: صاحب المحتوى يشوف حالاته هو، والأدمن بس يشوف الكل.
--
-- السياق: فحص scripts/check_mod_cases_rls.py طبع MOD_CASES_RLS owner_only=false،
-- يعني حساب مسجّل عادي كان بيقرا حالات إشراف على محتوى ناس تانية.
--
-- تطبيق RN مش بيعتمد على القراءة المباشرة للجدول: شاشة «مراجعة المحتوى» بتقرا من
-- RPCs (mod_my_status · mod_appeal)، والقراءة المباشرة موجودة في moderation.tsx بس
-- وجوهها بوّابة أدمن. فالتقييد مش بيكسر حاجة شغالة.
--
-- بيتنفّذ مرة واحدة بصلاحية owner/service_role (مش من العميل).

begin;

-- ١) اقفل أي سياسة قراءة مفتوحة على الجدول
drop policy if exists "mod_cases read all" on public.mod_cases;
drop policy if exists "mod_cases_select_all" on public.mod_cases;
drop policy if exists "enable read access for all users" on public.mod_cases;

-- ٢) صاحب المحتوى أو الأدمن بس
drop policy if exists "mod_cases read own or admin" on public.mod_cases;
create policy "mod_cases read own or admin"
  on public.mod_cases
  for select
  to authenticated
  using (
    author_id = auth.uid()
    or exists (select 1 from public.admins a where a.user_id = auth.uid())
  );

commit;

-- بعد التنفيذ: شغّل scripts/check_mod_cases_rls.py ولازم يطبع MOD_CASES_RLS owner_only=true
-- وأن حساب QA2 يرجع صفر صف مش بتاعه.

-- ===== نتيجة الفحص الفعلي (٢٦ ديسمبر ٢٠٢٦) =====
-- الاستعلام: select c.relrowsecurity, p.polname, p.polcmd, p.polroles::text, pg_get_expr(p.polqual,p.polrelid)
--            from pg_class c join pg_policy p on p.polrelid=c.oid where c.oid='public.mod_cases'::regclass;
-- النتيجة: relrowsecurity=true · سياسة واحدة mod_cases_read (SELECT) على الدور authenticated
--          USING ((author_id = auth.uid()) OR private.is_admin(auth.uid()))
-- يعني: صاحب المحتوى يشوف حالاته هو، والأدمن بس يشوف الكل. **مفيش ثقب** — الـ٣٤ صف
-- اللي شافها حساب QA كانت حالات محتواه هو. السكربت تحت مش محتاج يتنفّذ؛ محفوظ لو احتجناه.
