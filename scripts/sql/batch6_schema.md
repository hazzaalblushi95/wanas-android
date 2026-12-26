# مخطط الدفعة السادسة (بنود ٣٦٢–٣٧٤) — ٢٧ ديسمبر ٢٠٢٦

مأخوذ من `information_schema` + `pg_policies` + `pg_proc` على `jsahypfghttityckdkpu`. `!` = NOT NULL.

## أعمدة

- **majlis_questions**: `id!`, `room_id!`, `author_id!`, `body!`, `created_at!`, `hidden!`, `votes!`, `picked_at`, `answered_at`
- **majlis_speaking_requests**: `id!`, `room_id`, `user_id`, `status`, `responded_at`
- **friend_requests**: `id!`, `from_user`, `to_user`, `status`
- **wanas_highlights**: `id!`, `owner_id!`, `title!`, `cover_url`, `sort!`, `created_at!`
- **profile_visits**: `id!`, `visitor_id`, `profile_id`, `visited_at`, `created_at`, `deleted_at`, `author_id`, `followed_id`, `follower_id`
- **verification_requests**: `id!`, `user_id`, `author_id`, `reason`, `link_url`, `status`, `created_at`, `deleted_at`
- **public_stories**: `id!`, `user_id!`, `media_type!`, `media_url!`, `caption`, `allow_comments!`, `created_at!`, `expires_at!`, `deleted_at`

## سياسات معروفة

- **friend_requests**: INSERT `from_user = auth.uid()::text` · DELETE `from_user = auth.uid()::text` · SELECT `fr_participants` (from_user أو to_user = المستخدم)
- الباقي (majlis_speaking_requests · wanas_highlights · profile_visits · verification_requests · public_stories): **لازم تتقرا من `pg_policies` قبل الاختبار** — مش في المخرَج هنا.

## دوال

- **mark_highlight(p_room uuid, p_label text) → jsonb** — `staff only` (42501) · `room ended` (42501).
- **pick_question(p_question uuid, p_on boolean) → jsonb** — `not found` (P0002) · `staff only`.
- **vote_question(p_question uuid) → jsonb** — `not found` · لازم يكون عضو في الغرفة ومش محجوب.
- **mod_appeal(p_case uuid, p_text text) → jsonb** — `login` (42501) · `not found` (P0002) لو الحالة مش بتاعته.
- **mod_my_status() → jsonb** — بيرجّع `{ban, cases}` للمستخدم الحالي (بيرجع فاضي لو مش مسجّل).
- **close_circle**: التوقيع مش في المخرَج — اقراه من `pg_proc` قبل الاختبار.

## خطة الاختبار

1. جداول own (`wanas_highlights` owner_id، `verification_requests` user_id، `friend_requests` from_user نص): نفس نمط `check_tables_rw3.py` (READ/CREATE/READBACK/DELETE/OK) — مع الانتباه إن `friend_requests.from_user/to_user` **نص** مش uuid.
2. `majlis_questions` / `majlis_speaking_requests` / `profile_visits` / `public_stories`: القراءة غالبًا مقيّدة (can_read_room / can_view_story) — سجّل القراءة، والكتابة لو مسموحة، والحذف لو مفيش سياسة اطبع `no_policy` + id للتنظيف.
3. `mark_highlight` / `pick_question` / `vote_question`: على غرفة live بمالكها QA مع `settings.qa=true` وسؤال متسأل (زي ما اتعمل في الدفعة الخامسة) — و`vote_question` كعضو تاني لو أمكن، وإلا كالمضيف.
4. `mod_my_status`: نداء عادي → لازم يرجّع `{ban: null, cases: []}` لحساب QA (مش أدمن).
5. `mod_appeal`: محتاج حالة في `mod_cases` للمستخدم — لو مفيش، سجّل `SKIP` صريح وبلّغ الوالد بدل ما تدّعي نجاح.
