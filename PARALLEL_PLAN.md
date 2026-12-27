# خطة التوازي — ٨٥ شاشة على ٣ عمال

الهدف: كل عامل ياخد حزمة شاشات ويكمّلها لوحده من غير أي تصادم في الملفات.

## القاعدة الأساسية

1. **كل عامل على فرعه الخاص:** `pkg-a` · `pkg-b` · `pkg-c`، كلهم متفرعين من `base/parallel`.

2. **العامل ممنوع يلمس أي ملف بره `ui/<pkg>/`.** الملفات المشتركة تحت ملكيتي:

| ملف | ليه مشترك |
|---|---|
| `ui/HomeShell.kt` | كل التنقل والراوتس بقت فيه (٧٦٠ سطر، فيه كل الأعلام `showX`) |
| `ui/Routes.kt` (جديد) | سجل واحد: راوت ← شاشة. بيتكتب مرة واحدة عندي |
| `ui/Lang.kt` | مفاتيح الترجمة العامة |
| `ui/Theme.kt` · `ui/LtrText.kt` · `ui/PostCard.kt` | الثيم والمكوّنات المشتركة |
| `data/Supabase.kt` · `WanasConfig` | عميل الـAPI |
| `MainActivity.kt` | نقطة الدخول |

3. **قبل التوزيع بعمل كوميت واحد على `base/parallel` فيه:**
   - `ui/Routes.kt` وفيه **٨٥ راوت مسجلين** كلهم بيشاوروا على دوال موجودة.
   - `ui/pkg-a/Screens.kt` · `ui/pkg-b/Screens.kt` · `ui/pkg-c/Screens.kt` — كل شاشة فيها دالة `@Composable` باسمها بترجّع `PlaceholderScreen("route")`.
   - `ui/pkg-x/StringsX.kt` لكل حزمة — مفاتيح ترجمة الحزمة عندها، مش في `Lang.kt`.
   - سطر واحد في `HomeShell.kt` بينده `Routes.resolve(route)`.

   يعني العامل بيلاقي كل حاجة موصولة، ومش محتاج يفتح ملف مشترك ولا مرة.

4. **قاعدة الدمج:** كل عامل يبعت فرعه + `git diff --stat` يوري إنه لمس ملفات `ui/<pkg>/` بس. أي فرع لمس ملف مشترك بيترفض.

5. **تعريف «خلصت» لكل شاشة:** بتبني · بتفتح من راوتها · بتقرا داتا حقيقية من Supabase · فيها حالة تحميل/فاضي/خطأ · كل نص لاتيني (اسم/رابط/تاريخ/id) ملفوف في `LtrText` · وفيه لقطة شاشة من ران واحد.

### الحزمة أ — الملف الشخصي والعلاقات

**25 شاشة**

| # | الشاشة | ملف متوقع |
|---|---|---|
| — | `/creator` | `ui/pkg-a/creator.kt` |
| — | `/earnings` | `ui/pkg-a/earnings.kt` |
| — | `/friends` | `ui/pkg-a/friends.kt` |
| — | `/medals` | `ui/pkg-a/medals.kt` |
| — | `/my-card` | `ui/pkg-a/my_card.kt` |
| — | `/page/[id]` | `ui/pkg-a/page_id.kt` |
| — | `/page/new` | `ui/pkg-a/page_new.kt` |
| — | `/people-list` | `ui/pkg-a/people_list.kt` |
| — | `/profile-extras` | `ui/pkg-a/profile_extras.kt` |
| — | `/profile-settings` | `ui/pkg-a/profile_settings.kt` |
| — | `/public-stories` | `ui/pkg-a/public_stories.kt` |
| — | `/public-story/new` | `ui/pkg-a/public_story_new.kt` |
| — | `/saved` | `ui/pkg-a/saved.kt` |
| — | `/squad` | `ui/pkg-a/squad.kt` |
| — | `/squad/[id]` | `ui/pkg-a/squad_id.kt` |
| — | `/starred` | `ui/pkg-a/starred.kt` |
| — | `/stories` | `ui/pkg-a/stories.kt` |
| — | `/story/new` | `ui/pkg-a/story_new.kt` |
| — | `/subscription` | `ui/pkg-a/subscription.kt` |
| — | `/tagged-posts` | `ui/pkg-a/tagged_posts.kt` |
| — | `/thank-card` | `ui/pkg-a/thank_card.kt` |
| — | `/u/[username]` | `ui/pkg-a/u_username.kt` |
| — | `/user/[id]` | `ui/pkg-a/user_id.kt` |
| — | `/verification` | `ui/pkg-a/verification.kt` |
| — | `/visitors` | `ui/pkg-a/visitors.kt` |

**ملفات مشتركة بتتلمس:** `ui/pkg-a/*` بس + `ui/pkg-a/StringsA.kt`

أثقل حزمة من ناحية الشاشات المترابطة (بروفايل/متابعة/صفحات/أرباح) — نفس الداتا بتتكرر في أكتر من شاشة، فالأفضل تتعمل مرة في `ui/pkg-a/ProfileData.kt` جوه الحزمة.

### الحزمة ب — المحتوى والتفاعل والإعدادات

**32 شاشة**

| # | الشاشة | ملف متوقع |
|---|---|---|
| — | `/ai-chat` | `ui/pkg-b/ai_chat.kt` |
| — | `/capsule` | `ui/pkg-b/capsule.kt` |
| — | `/chat-theme` | `ui/pkg-b/chat_theme.kt` |
| — | `/chat/[id]` | `ui/pkg-b/chat_id.kt` |
| — | `/chat/info/[id]` | `ui/pkg-b/chat_info_id.kt` |
| — | `/community-rules` | `ui/pkg-b/community_rules.kt` |
| — | `/content-settings` | `ui/pkg-b/content_settings.kt` |
| — | `/discover` | `ui/pkg-b/discover.kt` |
| — | `/edit-post` | `ui/pkg-b/edit_post.kt` |
| — | `/glossary` | `ui/pkg-b/glossary.kt` |
| — | `/guide` | `ui/pkg-b/guide.kt` |
| — | `/help` | `ui/pkg-b/help.kt` |
| — | `/highlight/[id]` | `ui/pkg-b/highlight_id.kt` |
| — | `/ideas` | `ui/pkg-b/ideas.kt` |
| — | `/legal` | `ui/pkg-b/legal.kt` |
| — | `/memories` | `ui/pkg-b/memories.kt` |
| — | `/mod-notice` | `ui/pkg-b/mod_notice.kt` |
| — | `/moderation` | `ui/pkg-b/moderation.kt` |
| — | `/muted-words` | `ui/pkg-b/muted_words.kt` |
| — | `/names` | `ui/pkg-b/names.kt` |
| — | `/notifications` | `ui/pkg-b/notifications.kt` |
| — | `/on-this-day` | `ui/pkg-b/on_this_day.kt` |
| — | `/post/[id]` | `ui/pkg-b/post_id.kt` |
| — | `/post/new` | `ui/pkg-b/post_new.kt` |
| — | `/quiet-mode` | `ui/pkg-b/quiet_mode.kt` |
| — | `/safety` | `ui/pkg-b/safety.kt` |
| — | `/sounds` | `ui/pkg-b/sounds.kt` |
| — | `/stamps` | `ui/pkg-b/stamps.kt` |
| — | `/stickers` | `ui/pkg-b/stickers.kt` |
| — | `/support` | `ui/pkg-b/support.kt` |
| — | `/wellbeing` | `ui/pkg-b/wellbeing.kt` |
| — | `/whatsnew` | `ui/pkg-b/whatsnew.kt` |

**ملفات مشتركة بتتلمس:** `ui/pkg-b/*` بس + `ui/pkg-b/StringsB.kt`

أكبر حزمة عددًا وأخفها لكل شاشة (منشور/شات/قوائم/إعدادات).

### الحزمة ج — اللايف والصوت والدخول والدين

**28 شاشة**

| # | الشاشة | ملف متوقع |
|---|---|---|
| — | `/account` | `ui/pkg-c/account.kt` |
| — | `/adhkar` | `ui/pkg-c/adhkar.kt` |
| — | `/auth` | `ui/pkg-c/auth.kt` |
| — | `/auth-callback` | `ui/pkg-c/auth_callback.kt` |
| — | `/call-settings` | `ui/pkg-c/call_settings.kt` |
| — | `/call/[id]` | `ui/pkg-c/call_id.kt` |
| — | `/council/[id]` | `ui/pkg-c/council_id.kt` |
| — | `/dialect` | `ui/pkg-c/dialect.kt` |
| — | `/forgot-password` | `ui/pkg-c/forgot_password.kt` |
| — | `/ism` | `ui/pkg-c/ism.kt` |
| — | `/language` | `ui/pkg-c/language.kt` |
| — | `/live/[id]` | `ui/pkg-c/live_id.kt` |
| — | `/live/new` | `ui/pkg-c/live_new.kt` |
| — | `/login-code` | `ui/pkg-c/login_code.kt` |
| — | `/majlis-settings` | `ui/pkg-c/majlis_settings.kt` |
| — | `/morning` | `ui/pkg-c/morning.kt` |
| — | `/oauth/callback` | `ui/pkg-c/oauth_callback.kt` |
| — | `/prayer` | `ui/pkg-c/prayer.kt` |
| — | `/privacy` | `ui/pkg-c/privacy.kt` |
| — | `/ramadan` | `ui/pkg-c/ramadan.kt` |
| — | `/remix` | `ui/pkg-c/remix.kt` |
| — | `/ruqya` | `ui/pkg-c/ruqya.kt` |
| — | `/settings` | `ui/pkg-c/settings.kt` |
| — | `/settings-media` | `ui/pkg-c/settings_media.kt` |
| — | `/tasbeeh` | `ui/pkg-c/tasbeeh.kt` |
| — | `/two-factor` | `ui/pkg-c/two_factor.kt` |
| — | `/verify-email` | `ui/pkg-c/verify_email.kt` |
| — | `/voice-call` | `ui/pkg-c/voice_call.kt` |

**ملفات مشتركة بتتلمس:** `ui/pkg-c/*` بس + `ui/pkg-c/StringsC.kt`

أعقد حزمة تقنيًا: لايف/مكالمة صوت (LiveKit) والدخول والتحقق بخطوتين. تحتاج تركيز على الحالات الطرفية.

## اللي محتاجه منك قبل التوزيع

- **قرار:** أوافق على إنشاء `ui/Routes.kt` + ملفات `PlaceholderScreen` للحزم التلاتة (كوميت واحد)، وبعدها أوزّع. لو موافق أعمله في الران الجاي.
- **فرع الأساس:** `base/parallel` من `cc18` الحالي (`bea9f4f` + كوميتات الإصدار).
- **ممنوع في نفس الوقت:** أي عامل يلمس `HomeShell.kt` أو `Lang.kt` أو `data/Supabase.kt`. لو شاشة محتاجة مفتاح ترجمة جديد أو مسار جديد، بتطلبه مني وأنا بضيفه في كوميت على `base/parallel` وبيتعمل rebase للكل.
- **الصفوف في الشيت:** كل شاشة بتتقفل «تم» بماركر من ران CI بتاع الحزمة + لقطة، زي باقي البنود.
