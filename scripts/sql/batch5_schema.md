# مخطط الدفعة الخامسة (بنود ٣٤٦–٣٦١) — ٢٧ ديسمبر ٢٠٢٦

مأخوذ من `information_schema` + `pg_policies` + `pg_proc` على مشروع `jsahypfghttityckdkpu`. `!` = NOT NULL.

## جداول

- **app_releases**: `id!`, `platform!`, `version`, `apk_url`, `notes`, `mandatory`, `size_mb`, `created_at`
- **live_sessions**: `id!`, `host_id!`, `title!`, `status!`, `visibility!`, `started_at!`, `heartbeat_at!`, `ended_at`, `likes_count!`, `peak_viewers!`, `guests_on!`, `comments_on!`, `reactions_on!`
- **stickers**: `id!`, `owner_id`, `label`, `image_path`, `created_at`

## دوال (التوقيع + أهم شروط الرفض من المصدر)

- **delete_my_story(p_id uuid) → jsonb** — `not_authenticated` · `not_owner` (لو الستوري مش بتاعك) · بيمسح الستوري (والميديا لو مش مشتركة).
- **send_test_push(...)** — (اتأكد من التوقيع في `pg_proc` قبل الاختبار؛ مش في المخرَج هنا).
- **ask_question(p_room uuid, p_body text) → jsonb** — `auth` (42501) · `not allowed` لو مش عضو/محجوب/الغرفة مش live.
- **finish_question(p_question uuid, p_hide boolean) → jsonb** — `not found` (P0002) · `staff only` لو مش host/moderator.
- **invite_to_room(p_room uuid, p_target uuid) → jsonb** — `staff only` (42501) · `room ended` (42501).
- **join_room(p_room uuid) → jsonb** — `auth` · بيحسب `invited`/`already`/`need_approve` حسب إعدادات الغرفة.
- **leave_room(p_room uuid) → jsonb** — بيحدّث `left_at` ويشيل `majlis_requests`.
- **majlis_join_decide(p_room uuid, p_user uuid, p_approve boolean) → jsonb** — host/mod فقط.
- **majlis_join_requests_list(p_room uuid) → jsonb** — host/mod فقط.
- **majlis_poll_create(p_room uuid, p_question text, p_options jsonb, p_multi boolean) → jsonb** — host/mod + غرفة live.
- **majlis_poll_vote(p_poll uuid, p_idx integer) → jsonb**
- **majlis_poll_close(p_poll uuid) → jsonb** — `poll not found` (P0002) · host فقط.
- **majlis_polls_list(p_room uuid) → jsonb**

## خطة الاختبار

1. **app_releases**: الجدول فاضي دلوقتي (٠ صفوف) — الفحص: قراءة + كتابة صف تجريبي `platform='ci_probe'` ثم حذف (لو فيه سياسة حذف). **مهم**: الصف الحقيقي `platform='native'` لازم يتحط قبل الإطلاق — ده قرار عبدالله مش فحص.
2. **live_sessions / stickers**: نفس نمط RW.
3. **delete_my_story**: أنشئ ستوري (user_id = QA) → `delete_my_story` → يتأكد إنه اتشال · ونداء على ستوري حد تاني → `not_owner`.
4. **مجلس**: أنشئ غرفة (`majlis_rooms` insert مالك) → `join_room` (QA host) → `ask_question` → `finish_question` (staff) → `majlis_poll_create` → `majlis_poll_vote` → `majlis_polls_list` → `majlis_poll_close` → `majlis_join_requests_list` → `majlis_join_decide` (على مستخدم تاني قدّم طلب) → `invite_to_room` → `leave_room` → نظّف الغرفة.
   - لازم الغرفة تبقى `live` (`private.m_live`) — افحص `majlis_rooms` للأعمدة المطلوبة (`visibility`, `status`...) قبل الإنشاء.
5. **send_test_push**: يحتاج توكن جهاز حقيقي — لو مش متاح، سجّل `SKIP` صريح وبلّغ الوالد بدل ما تدّعي نجاح.
