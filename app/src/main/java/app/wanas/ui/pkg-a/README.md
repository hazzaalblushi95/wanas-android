# الحزمة أ — الملف الشخصي والعلاقات (٢٥ شاشة)

العامل: فريق أ · الفرع: `worker-a` · الأساس: `base/parallel` (`b02b21f`).
القاعدة: كل التعديلات جوه `app/src/main/java/app/wanas/ui/pkg-a/` بس. مفيش ملف مشترك اتلمس.

## حالة البيلد

`gradle :app:compileDebugKotlin` **أخضر** (١m ٣١s) بالوصفة:

```
export JAVA_HOME=/tmp/sdk/jdk-17.0.21.1+2 ANDROID_HOME=/tmp/sdk/android GRADLE_USER_HOME=/tmp/gradlehome
gradle :app:compileDebugKotlin --offline --no-daemon --no-watch-fs \
  -Dorg.gradle.jvmargs="-Xmx1600m -XX:MaxMetaspaceSize=400m" \
  -Pkotlin.compiler.execution.strategy=in-process
```

الساندبوكس ٢ جيجا رام و١ CPU — أقل من `-Xmx1600m` بيرمي «Not enough memory»، وأكتر منه الـOOM بيقتل العملية.

## الملفات

| ملف | فيه إيه |
|---|---|
| `StringsA.kt` | كل نصوص الحزمة (مفيش نص عربي مكتوب جوه شاشة) |
| `Shared.kt` | `PkgHeader` · `PkgField` · `PkgButton` · `PkgOutlineButton` · `PkgChip` · `PkgCard` · `PkgStat` · `PkgAvatar` · `PkgToggleRow` · `PkgKeyValue` · `PkgSectionTitle` · `PkgLoading/Empty/Error` · `signPaths` · `mediaUrl` · `arDate` |
| `ProfileScreens.kt` | `/profile-settings` · `/people-list` · `/friends` |
| `ProfileViews.kt` | `/user/[id]` · `/u/[username]` · `/visitors` · `/starred` · `/profile-extras` · `/my-card` |
| `PageScreens.kt` | `/page/[id]` · `/page/new` |
| `SquadScreens.kt` | `/squad` · `/squad/[id]` |
| `MoneyScreens.kt` | `/creator` · `/earnings` |
| `MoreScreens.kt` | `/medals` · `/subscription` · `/thank-card` · `/verification` |
| `Screens.kt` | الشاشات المحجوبة (BLOCKED) — بتقول الحقيقة للمستخدم |

## الشاشات ← البيانات الحقيقية

| الشاشة | الدوال / الجداول |
|---|---|
| `/profile-settings` | `profile()` · `updateProfile()` · `uploadProfileImage()` (chat-media) · `privacy()` · `savePrivacy()` |
| `/friends` | `friendRequests()` · `friendIds()` · `profileById()` (بالتوازي) · `respondFriendRequest()` (RPC) · `sendFriendRequest()` (RPC) · `findPeople()` |
| `/people-list` | `follows("followers"/"following")` · `friendIds()` · `setFollow()` |
| `/visitors` | `visitors()` ← `profile_visits` |
| `/starred` | `starred()` ← `starred_messages` |
| `/user/[id]` · `/u/[username]` | `profileById()` / `profileByUsername()` · `postsByAuthor()` · `follows("following")` · `setFollow()` |
| `/profile-extras` | `profile()` · `profileStats()` + روابط سريعة بـ`onOpen` |
| `/my-card` | `profile()` + `Links.webLink()` + `shareWanasLink()` |
| `/creator` | `creatorStats()` · `withdrawAvailable()` · `onOpen("/earnings")` |
| `/earnings` | `withdrawAvailable()` (RPC) · `earningsRows()` · `withdrawals()` · `requestWithdrawal()` (RPC) |
| `/subscription` | `subscriptions()` · `requestSubscription()` · `decideSubscription()` · `isOwnerAdmin()` |
| `/medals` | `medalsOverview()` · `myMedalCounts()` ← `medals` |
| `/thank-card` | `thankCards()` · `sendThank()` · `findPeople()` |
| `/squad` | `mySquads()` · `squadInvites()` · `createSquad()` · `joinSquad()` · `respondInvite()` |
| `/squad/[id]` | `squad()` · `squadMembers()` · `leaveSquad()` + نسخ كود الدعوة |
| `/page/[id]` | `page()` · `pagePosts()` · `pageFollowersCount()` · `isFollowingPage()` · `followPage()/unfollowPage()` · `createPagePost()` |
| `/page/new` | `createPage()` |
| `/verification` | `profile()` (is_verified · verification_tone) · `verificationRequests()` + جدول الألوان `BADGE_TONES` |

## المعرّفات والتنقّل

- كل شاشة محتاجة معرّف بتاخده كباراميتر اختياري: `arg: String? = null` (`/page/[id]` · `/squad/[id]` · `/user/[id]` · `/u/[username]`).
  لحد ما `Routes.kt` يمرّره: الصفحة والأحزاب بيعرضوا قايمة اختيار، والبروفايل بيرجع لبروفايلك.
- الشاشات اللي فيها تنقّل ليها `onOpen: (String) -> Unit = {}`.

## BLOCKED (محتاجة دوال في `data/Supabase.kt`)

`/saved` · `/tagged-posts` · `/stories` · `/public-stories` · `/story/new` · `/public-story/new` · وإرسال طلب التوثيق من `/verification`.

المطلوب: `savedPosts` · `setSaved` · `taggedPosts` · `storiesOf` · `publicStories` · `createStory` · `requestVerification` (+`myVerificationRequest`).
