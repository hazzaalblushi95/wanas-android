# مخطط الدفعة الرابعة (بنود ٣٣٤–٣٤٥) — من `information_schema` + `pg_policies` + `pg_proc`، ٢٧ ديسمبر ٢٠٢٦

مأخوذ من مشروع `jsahypfghttityckdkpu` (public). `!` = NOT NULL.

## الأعمدة

- **user_state**: `id!`, `key`, `updated_at`, `user_id`, `value`
- **muted_users**: `blocked_id`, `blocker_id`, `id!`, `muted_until`, `muted_user_id`, `muter_id`, `profile_id`, `visitor_id`
- **shares**: `id!`, `post_id`, `share_type`, `user_id`
- **story_views**: `followed_id`, `id!`, `story_id`, `viewer_id`
- **hidden_posts**: `id!`, `post_id`, `reason`, `reported_user_id`, `reporter_id`, `user_id`
- **prayer_settings**: `asr_madhab`, `city`, `country`, `enabled`, `id!`, `latitude`, `longitude`, `method`, `prayers`, `quiet_minutes`, `show_hijri`, `timezone`, `updated_at`, `user_id`
- **story_comments**: `body!`, `created_at!`, `deleted_at`, `id!`, `owner_id!`, `story_id!`, `story_kind!`, `user_id!`
- **story_reactions**: `created_at!`, `emoji!`, `id!`, `story_id!`, `story_kind!`, `user_id!`
- **push_tokens**: `app_version`, `created_at`, `device_id`, `id!`, `last_seen_at`, `platform`, `quiet_from`, `quiet_mode`, `quiet_to`, `recipient_id`, `token`, `updated_at`, `user_id`

## السياسات (authenticated)

- **user_state**: ALL/INSERT/SELECT/UPDATE/DELETE `user_id = auth.uid()`
- **muted_users**: SELECT `true` · INSERT/UPDATE/DELETE `muter_id = auth.uid()`
- **shares**: INSERT `user_id = auth.uid()` · SELECT `user_id = auth.uid()` · **مفيش DELETE/UPDATE**
- **story_views**: INSERT `viewer_id = auth.uid()` · SELECT `viewer_id = auth.uid() OR story_owner(...) = auth.uid()` · **مفيش DELETE**
- **hidden_posts**: SELECT/INSERT/UPDATE/DELETE `user_id = auth.uid()`
- **prayer_settings**: SELECT/INSERT/UPDATE/DELETE `user_id = auth.uid()`
- **story_comments**: INSERT `user_id = auth.uid() AND can_view_story(story_kind, story_id) AND (story_kind='home' OR public_stories.allow_comments)` · SELECT `user_id = uid OR owner_id = uid OR (deleted_at IS NULL AND can_view_story(...))` · UPDATE `user_id = uid OR owner_id = uid` · **مفيش DELETE**
- **story_reactions**: INSERT `user_id = uid AND can_view_story(...)` · UPDATE/DELETE `user_id = uid` · SELECT `user_id = uid OR can_view_story(...)`
- **push_tokens**: SELECT/INSERT/UPDATE/DELETE `user_id = auth.uid()`

## دوال

- **follow_user(p_target uuid) → text** — ترفض: `not_authenticated` · `bad_target` (null أو نفسك) · `blocked` (حجب في أي اتجاه) · وبعدها تتابع/تلغي المتابعة.
- **rank_people(p_limit int, p_seed int) → TABLE(person_id, score, reason)** — قراءة، سقف 1..50.
- **rank_posts(p_surface text, p_limit int, p_offset int, p_category text, p_seed int) → TABLE(post_id, score, reason)** — قراءة، surface ∈ feed/clips/explore، سقف 1..100.

## خطة الاختبار

- جداول `user_id`/`muter_id`/`viewer_id` own: نفس نمط `check_tables_rw3.py`.
- `shares` / `story_views` / `story_comments` / `story_reactions`: كتابة مسموحة وحذف ممنوع لبعضها → سجّل `_DELETE=no_policy` واطبع الـid للتنظيف الإداري، أو استخدم صفوف موجودة أصلًا للقراءة بس.
- `story_*`: محتاج ستوري موجود ومقروء (`story_kind` = 'home' غالبًا) — اقرا ستوري من `stories` واستخدم الـid، و`owner_id` = صاحب الستوري.
- `follow_user`: متابعة مستخدم حقيقي → ثم إلغاء → ثم `bad_target` (نفسك) → ثم `blocked` بعد حجب مؤقت (blocks) وشيل الحجب.
- `rank_people` / `rank_posts`: نداء بقيم حدودية (p_limit=0 و p_limit=500) للتأكد من السقف.
