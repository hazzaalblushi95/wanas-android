# شريحة «نواقص المكوّنات» — ملاحظات من RN (للمرجع السريع)

مصدر الحقيقة: /workspace/rn (نسخة RN الأصلية). الشيت: صفوف ٧٢ · ٦٩ · ١٢٣ · ٩١.

## ١) صف ٧٢ — قفل التطبيق: cooldown
`lib/app-pin.ts`:
- تخزين: `wanas.pin.hash` + `wanas.pin.salt` + `wanas.pin.fail` (مملّح، مش الرمز).
- `hashPin(pin, salt, rounds = 3000)` — SHA-256 متكرر ٣٠٠٠ مرة.
- `validPin`: `/^\d{4,8}$/`.
- **التأخير بعد الغلط (تعليق RN بالحرف): «3 محاولات حرة، وبعدها 30 ثانية ثم دقيقة ثم 5 دقايق»** — التفاصيل الدقيقة في باقي الدالة (سطر بعد التعليق) لازم تتقرا قبل التنفيذ.
- رسائل RN في `components/pin-lock.tsx`: «الرمز غلط» · «استنى X ثانية وجرّب تاني» · «افتح بالرمز» · «الرمز من 4 لـ 8 أرقام» · «الرمزين مش متطابقين» · «الرمز القديم غلط».
- المكافئ النيتيف: `ui/AppLock.kt` (`AppLockScreen` + `PinSettingsCard`) + `data/PinStore.kt`. الاختبار: `app/src/androidTest/java/app/wanas/PinLockTest.kt` (جاهز: غلط مايفتحش + الرسالة + الصح يفتح).

## ٢) صف ٦٩ — نغمة الإشعار
`components/notification-sound.tsx` (headless listener):
- بيسمع `INSERT` على `public.notifications` لـ`recipient_id = myId` عن طريق Supabase Realtime.
- لو `Date.now() - lastUiSoundAt() < 900` → مفيش صوت (منع التكرار).
- غير كده `playUiSound("notify")`.
- الملف: `assets/sounds/ui/notify.wav` (من `lib/ui-sounds.ts` — عنده ١٨ صوت، التطبيق النيتيف فيه ٤ بس: tab/publish/share/done).
- وضع الهدوء بيسكّت (نفس المحرك).
- النيتيف حاليًا: `sound/UiSounds.kt` (Name enum: Tab/Publish/Share/Done + `shouldPlay(ringerMode)`), `data/RealtimeWatcher.kt` بيسمع `direct_messages` بس (تسليم/قراءة) — مش الإشعارات.

## ٣) صف ١٢٣ — خيارات الفيديو (الناقص)
RN `components/video-options.tsx` — صفوف التشغيل (grid):
| key | label | state |
|---|---|---|
| speed | سرعة التشغيل | `${ctl.speed}×` |
| quality | جودة العرض | qLabel |
| sleep | ارتح شوية | `${m} دقيقة` / بدون |
| loop | تكرار | شغّال / مقفول |
| autonext | **تشغيل التالي** | شغّال / مقفول |
| autoplay | **تشغيل تلقائي** | شغّال / مقفول |
| cellular | **التشغيل التلقائي على داتا الموبايل** | شغّال / مقفول (عكس wifiOnly) |
| pure | **عرض نضيف** | شغّال / مقفول (ctl.purity) |
| lang | **الترجمة والصوت** | → `/settings-media` |
قسم إجراءات: **شارك** (ShareSheet) · نزّله (download) · ريميكس · ارتاح منه (كتم الحساب) · حظر.
عناوين فرعية: «سرعة التشغيل» · «جودة العرض» · «ارتاح شوية» + تلميح الجودة.
النيتيف: `ui/VideoOptionsSheet.kt` فيه ٨ عناصر (كتم · سرعة · تكرار · موفّر بيانات · مؤقّت نوم · جودة · تنزيل · ريميكس) — الناقص: autonext · autoplay · cellular · pure · lang · share.
«عرض نضيف» و«الداتا» لازم يتنفّذوا فعلًا (مش يتخزنوا بس) — أمر main ٤:٠٩م.

## ٤) صف ٩١ — شيت الريميكس
RN `components/remix-sheet.tsx` — ٤ خطوات:
1. طلب الموافقة (`requestRemix(postId)` → status).
2. الشكل: `SHAPES` = stack («فوق وتحت» — الأصل فوق وتصويرك تحت) · embed («تضمين» — كليبك جنب الأصل مع كريدت).
3. التصوير بنفس الجودة بدون ضغط.
4. النشر مع كريدت (`/post/new?remixOf=…&remixShape=…`).
- `STATUS_HINT`: self «ده فيديوك» · none «صاحب الفيديو لازم يوافق (أو موافقة تلقائية لو مفعّلها)» · pending «طلبك مستني موافقة صاحب الفيديو» · approved «اتوافق عليه، تقدر تكمّل» · declined «صاحب الفيديو رفض الطلب» · disabled «صاحب الفيديو قافل الريميكس» · blocked «مش متاح بينكم» · missing «الفيديو مش موجود» · anon «سجّل دخولك الأول».
- النيتيف: `ui/ThankRemix.kt` فيه `RemixScreen` (إعدادات/طلبات) + `data/VideoActions.kt` فيه `remixLabel` — **مفيش شيت**. لازم أتأكد إيه المتاح من السيرفر (`remix_status` · `request_remix` · `respond_remix` موجودين كدوال RPC — صفوف ٤٧٠/٤٧٢/٤٧٧).

## قواعد الران
- ماركر لكل بند + بوابة في `.github/workflows/focus.yml` (تحقق من مفاتيح YAML المكررة ومن `name:` فيه «: ») + صف في نفس الران.
- «تم» بس على ران أخضر من نفس الشريحة، والملاحظة فيها الماركر ورقم الران.
- سكربت البند: `scripts/current_item.txt` (ITEM + CLASSES)، و`scripts/item_scope.sh` FULL_CLASSES لازم يتحدّث.
- ران واحد في المرة: تأكد `gh run list` = completed قبل أي push.
- الـ`GH_TOKEN` موجود في بيئة الشغل بس — **ممنوع يتكتب في أي ملف جوه الريبو** (GitHub push protection بيمنع الدفع لو حصل).
