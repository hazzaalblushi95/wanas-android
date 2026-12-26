# مخطط الدفعة التالتة (بنود ٣٢٢–٣٣٣) — من `information_schema` + `pg_policies`، ٢٧ ديسمبر ٢٠٢٦

مأخوذ من مشروع `jsahypfghttityckdkpu` (public). `!` = NOT NULL.

## الأعمدة

- **morning_cheers**: `id!`, `answer_id`, `user_id`
- **morning_questions**: `id!`, `active_on`, `created_at`, `question_id`, `question`, `theme`
- **squad_invites**: `created_at`, `id!`, `squad_id`, `status`, `invitee_id`, `inviter_id`, `role`, `user_id`
- **squad_members**: `role`, `squad_id`, `description`, `host_id`, `invitee_id`, `inviter_id`, `kind`, `majlis_room_id`, `speak_policy`, `status`, `title`, `user_id`, `id!`, `joined_at!`, `muted!`
- **squads**: `invitee_id`, `inviter_id`, `majlis_room_id`, `squad_id`, `status`, `id!`, `avatar_url`, `created_at`, `description`, `emoji`, `name`, `owner_id`, `theme`, `max_members!`, `invite_code`, `conversation_id`
- **thank_cards**: `id!`, `audio_seconds`, `audio_url`, `comment_id`, `message`, `post_id`, `recipient_id`, `sender_id`, `stamp_id`, `created_at`
- **wellbeing_sessions**: `id!`, `minutes`, `user_id`, `started_at`, `ended_at`
- **wellbeing_settings**: `id!`, `updated_at`, `user_id`, `started_at`, `enabled!`, `daily_limit_minutes!`, `break_after_minutes!`, `quiet_from`, `quiet_to`, `reminder_tone`
- **post_prefs**: `id!`, `post_id`, `user_id`, `followed_id`, `follower_id`, `kind`, `read_at`, `recipient_id`
- **group_messages**: `created_at`, `id!`, `media_type`, `media_url`, `sender_id`, `body`, `conversation_id`, `deleted_at`, `kind`, `edited_at`
- **post_reactions**: `post_id`, `reaction`, `user_id`, `id!`

## السياسات (authenticated)

- **morning_cheers**: SELECT `true` · INSERT/UPDATE/DELETE `user_id = auth.uid()`
- **morning_questions**: SELECT `true` فقط (جدول محتوى — الكتابة للسيرفر)
- **post_prefs**: ALL/SELECT/INSERT/UPDATE/DELETE `user_id = auth.uid()`
- **post_reactions**: SELECT `true` · INSERT `user_id = auth.uid()` · DELETE `user_id = auth.uid()` · UPDATE حسب `can_view_post`
- **group_messages**: SELECT/INSERT مشروطة بعضوية الشلّة (`squads.conversation_id` + `squad_members.user_id = auth.uid()`) · UPDATE/DELETE `sender_id = auth.uid()`
- **squad_invites / thank_cards / wellbeing_sessions / wellbeing_settings / squads / squad_members**: راجع `pg_policies` قبل الاختبار (squads/squad_members: `owner_id`/`user_id = auth.uid()` للكتابة، SELECT `true`).

## دالة `open_capsule(p_id uuid) returns void`

ترفض: الكبسولة مش موجودة (`الكبسولة مش موجودة`) · مش بتاعتك (`مش كبسولتك`) · الوقت لسه ما جاش (`لسه ما جاش وقت فتحها`). النجاح بيحدّث `opened_at` لو null.

## خطة الاختبار المقترحة

- جداول `user_id`-own: نفس نمط `check_tables_rw2.py` (READ/CREATE/READBACK/DELETE/OK).
- `morning_questions` قراءة بس → `READ=n` و`CREATE=denied` متوقع (سياسة واحدة للقراءة).
- `squads`/`squad_members`/`squad_invites`: أنشئ شلّة بـ`create_squad` RPC، أضف عضو/دعوة، اقرا، نظّف (owner delete).
- `group_messages`: محتاج عضوية شلّة + `conversation_id` من `squads.conversation_id`.
- `post_reactions`: على بوست مقروء، ثم حذف.
- `thank_cards`: sender_id = المستخدم، recipient = مستخدم حقيقي (مش بروفايل وهمي — الدرس من `direct_messages`).
- `open_capsule`: كبسولة بميعاد فات → نجاح · ميعاد مستقبلي → رفض · كبسولة حد تاني → رفض.
