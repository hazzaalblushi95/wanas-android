package app.wanas.ui.pkg_b

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import app.wanas.ui.AlertKind
import app.wanas.ui.AlertSeal
import app.wanas.ui.AlertSeals
import app.wanas.data.AppUpdate
import app.wanas.data.SupabaseClient
import app.wanas.ui.LocalWanasColors
import app.wanas.ui.Nav

/**
 * الشاشات الاستاتيكية السبعة — نصوصها هي محتواها، مفيش أي داتا وهمية فيها.
 *
 * كل اللي بتقوله حقيقي عن التطبيق: الجداول اللي بتتخزن فيها البيانات، وإن المحادثات
 * الخاصة مش بتتراجع إلا ببلاغ، وإن التنزيل عليه علامة ونس. أي بند قانوني محتاج
 * مراجعة قانونية قبل الإطلاق مكتوب صريح إنه لسه تحت المراجعة.
 */
@Composable
fun LegalScreen(client: SupabaseClient, onBack: () -> Unit) {
    StaticBody(
        title = "الشروط والخصوصية",
        backDesc = "رجوع من الشروط والخصوصية",
        onBack = onBack,
        intro = "باختصار: حسابك وبياناتك على سيرفرات ونس، ومحادثاتك الخاصة مش بتتراجع.",
        sections = listOf(
            "اللي بنخزنه" to listOf(
                "بيانات حسابك: الاسم الظاهر، اسم المستخدم، الصورة، النبذة، وروابط التواصل اللي تكتبها.",
                "منشوراتك وقصصك وتعليقاتك وتفاعلاتك، وملفات الميديا اللي ترفعها.",
                "رسايل الونسة الخاصة بينك وبين اللي بتكلمهم.",
            ),
            "الخصوصية" to listOf(
                "الرسايل الخاصة مش بتتراجع آليًا. لو وصل بلاغ عن محتوى، بيتفتح البلاغ ده بس.",
                "المنشورات العامة بتعدي على فحص المحتوى المخالف زي أي تطبيق تواصل.",
                "تقدر تقفل حسابك أو تخفي متابعينك من الإعدادات، والاختيار بيتحفظ على السيرفر.",
            ),
            "حقك في بياناتك" to listOf(
                "تقدر تنزّل نسخة من بياناتك من صفحة الحساب.",
                "لو حذفت منشور، بيتشال من السيرفر ومش بيرجع في أي نسخة.",
            ),
            "لسه تحت المراجعة" to listOf(
                "الصياغة القانونية الكاملة (الاختصاص، التعويض، سياسة الاحتفاظ) بتتراجع قانونيًا قبل الإطلاق الرسمي.",
            ),
        ),
    )
}

@Composable
fun CommunityRulesScreen(client: SupabaseClient, onBack: () -> Unit) {
    StaticBody(
        title = "قواعد المجتمع",
        backDesc = "رجوع من قواعد المجتمع",
        onBack = onBack,
        intro = "ونس مكان للناس تتكلم فيه بأريحية. القواعد دي هي اللي بتحافظ على ده.",
        sections = listOf(
            "ممنوع" to listOf(
                "الإساءة والتحرش والتنمّر، والتهديد بأي شكل.",
                "خطاب الكراهية ضد أي دين أو جنس أو لون أو جنسية.",
                "المحتوى الجنسي أو العنيف أو اللي بيضر القُصّر.",
                "انتحال شخصية حد تاني أو حساب وهمي بهدف الإضرار.",
                "نشر بيانات حد تاني من غير إذنه.",
            ),
            "اللي بيحصل عند المخالفة" to listOf(
                "المحتوى المخالف بيتشال تلقائيًا من المنشورات والقصص والريلز.",
                "التكرار بيوقف النشر مؤقتًا، وبعدها الحساب بيتقفل.",
                "الرسايل الخاصة مش بتتفتح إلا ببلاغ من طرف فيها.",
            ),
            "الإبلاغ" to listOf(
                "زر الإبلاغ موجود في المنشور وفي معلومات المحادثة.",
                "البلاغ بيروح لفريق الإشراف بحالة «مفتوح» وبيتابع لحد ما يتقفل.",
            ),
        ),
    )
}

@Composable
fun HelpScreen(client: SupabaseClient, onBack: () -> Unit) {
    StaticBody(
        title = "المساعدة",
        backDesc = "رجوع من المساعدة",
        onBack = onBack,
        intro = "أكتر الحاجات اللي بتتسأل، وإجابتها من جوه التطبيق نفسه.",
        sections = listOf(
            "مش لاقي إشعاراتي" to listOf(
                "الإشعارات في الجرس فوق. لو الأرقام مش مطابقة، افتح الشاشة وحدّثها.",
            ),
            "مين يقدر يبعتلي؟" to listOf(
                "من معلومات أي محادثة تقدر تحدد: الكل، الأصدقاء، أو محدش. الإعداد لكل حسابك.",
            ),
            "المنشور مش بيترفع" to listOf(
                "لو النت قطع أثناء النشر، البوست وميديته بيفضلوا في الطابور وبينشروا لوحدهم لما النت يرجع.",
            ),
            "ميديا بجودتها الأصلية" to listOf(
                "مفيش أي ضغط أو تصغير: الصور والفيديوهات بتترفع زي ما هي.",
            ),
            "عايز أبلّغ عن مشكلة" to listOf(
                "من شاشة الدعم تحت — بلّغ عن عطل بيبعت تفاصيل الجهاز والخطأ للفريق.",
            ),
        ),
        links = listOf(
            "الدعم والإبلاغ عن عطل" to "/support",
            "قواعد المجتمع" to "/community-rules",
            "الشروط والخصوصية" to "/legal",
        ),
    )
}

@Composable
fun SupportScreen(client: SupabaseClient, onBack: () -> Unit) {
    StaticBody(
        title = "الدعم",
        backDesc = "رجوع من الدعم",
        onBack = onBack,
        intro = "إحنا بنقرا كل بلاغ. كل ما كانت التفاصيل أوضح، الإصلاح كان أسرع.",
        sections = listOf(
            "بلّغ عن عطل" to listOf(
                "زر «بلّغ عن عطل» في التطبيق بيبعت نوع الجهاز، نسخة أندرويد، وآخر رسالة خطأ — من غير أي محتوى من رسايلك.",
            ),
            "بلّغ عن محتوى" to listOf(
                "من المنشور: زر الإبلاغ. من المحادثة: معلومات المحادثة ← إبلاغ عن الشخص.",
            ),
            "حسابك" to listOf(
                "لو حسابك اتقفل أو محتاج مراجعة، البلاغات بتتراجع بالترتيب وبيرجع لك رد في التطبيق.",
            ),
        ),
        links = listOf(
            "المساعدة" to "/help",
            "قواعد المجتمع" to "/community-rules",
        ),
    )
}

@Composable
fun GuideScreen(client: SupabaseClient, onBack: () -> Unit) {
    StaticBody(
        title = "دليل ونس",
        backDesc = "رجوع من الدليل",
        onBack = onBack,
        intro = "خمس تبويبات تحت: الرئيسية · الفيديو · المجالس · الونسة · ملفك.",
        sections = listOf(
            "الرئيسية" to listOf(
                "الموجز: منشورات اللي بتتابعهم والناس المقترحة. اسحب لتحت للتحديث.",
                "اضغط مطوّل على زر التفاعل عشان تختار تفاعل غير القلب.",
            ),
            "الفيديو" to listOf(
                "ريلز ومقاطع. اسحب لفوق للمقطع اللي بعده.",
            ),
            "المجالس" to listOf(
                "غرف صوتية حقيقية. اللي بيفتح المجلس بيدير المايك، والمستمعين بيستأذنوا.",
            ),
            "الونسة" to listOf(
                "محادثاتك. ضغطة طويلة على أي رسالة = رد · تثبيت · تمييز · تحويل.",
                "ثيم المحادثة بيتغير من جوه المحادثة أو من إعداداته.",
            ),
            "ملفك" to listOf(
                "منشوراتك، متابعينك، والأدوات: الكبسولة، الذكريات، الأذكار، والطوابع.",
            ),
        ),
        links = listOf(
            "قواعد المجتمع" to "/community-rules",
            "المساعدة" to "/help",
        ),
    )
}

@Composable
fun GlossaryScreen(client: SupabaseClient, onBack: () -> Unit) {
    StaticBody(
        title = "قاموس ونس",
        backDesc = "رجوع من قاموس ونس",
        onBack = onBack,
        intro = "المصطلحات اللي بنستخدمها جوه التطبيق — كلها بأسمائها الحقيقية.",
        sections = listOf(
            "المصطلحات" to listOf(
                "ونسة: المحادثة الخاصة بينك وبين حد — الاسم اللي بنقوله بدل «رسالة».",
                "مجلس: غرفة صوتية بتفتحها وتديرها، والناس بتستأذن على المايك.",
                "شلّة: دايرتك الصغيرة — مجموعة مقفولة بكود دعوة.",
                "صفحة: حساب باسم علامة أو شغل، ليه متابعين ومنشورات.",
                "كبسولة الزمن: رسالة بتتقفل وتتفتح بعد شهور.",
                "ذكريات: منشوراتك القديمة اللي بترجعلك في نفس اليوم من سنين فاتت.",
                "طابع: صورة صغيرة بصوت، بتتبعت في الونسة.",
                "ملصق: صورة ثابتة بتتبعت في المحادثة.",
                "تفاعل: رد فعل على منشور (قلب أو غيره).",
                "ريمكس: إنك تعيد نشر محتوى حد بعد موافقته.",
            ),
        ),
    )
}

/**
 * رأس «الجديد في ونس» زي RN (`app/whatsnew.tsx`): ختم الإصدار ٤٤ + رقم الإصدار اللي على الجهاز.
 * الرقم من `BuildConfig` مش من السيرفر، فمفيش ادعاء إن ده آخر إصدار.
 */
@Composable
private fun WhatsnewHero() {
    val c = LocalWanasColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(c.surface)
            .padding(14.dp),
        verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        AlertSeal(AlertKind.new_version, AlertSeals.HERO_SIZE.dp)
        Column(Modifier.weight(1f)) {
            Text(
                text = "الإصدار " + AppUpdate.installedVersion(),
                style = MaterialTheme.typography.titleMedium,
                color = c.text,
            )
            Text(
                text = "آخر التحديثات اللي وصلت للتطبيق",
                style = MaterialTheme.typography.bodySmall,
                color = c.muted,
            )
        }
    }
}

@Composable
fun WhatsnewScreen(client: SupabaseClient, onBack: () -> Unit) {
    StaticBody(
        hero = { WhatsnewHero() },
        title = "الجديد في ونس",
        backDesc = "رجوع من الجديد",
        onBack = onBack,
        intro = "التطبيق بقى نيتيف بالكامل (Kotlin + Jetpack Compose) — مفيش أي صفحة ويب جواه.",
        sections = listOf(
            "السرعة" to listOf(
                "الصفحات بتفتح من غير انتظار تحميل صفحة ويب.",
                "التبويبات بتحتفظ بمحتواها، والرجوع مش بيعيد التحميل من الأول.",
            ),
            "المكالمات والمجالس" to listOf(
                "المكالمة الصوتية والمجلس والبث شغالين جوه التطبيق نفسه، مش في صفحة خارجية.",
            ),
            "المحتوى" to listOf(
                "منشور بأكتر من ميديا، تعديل بعد النشر، وتفاعلات بتظهر فورًا.",
                "ميديا بجودتها الأصلية من غير أي ضغط.",
            ),
            "الونسة" to listOf(
                "خمس ثيمات، تثبيت وتمييز وتحويل، رسايل صوتية بتفريغ عند الطلب، وقفل محادثة ببصمة أو PIN.",
            ),
        ),
        links = listOf(
            "دليل ونس" to "/guide",
            "المساعدة" to "/help",
        ),
    )
}


@Composable
fun SafetyScreen(client: SupabaseClient, onBack: () -> Unit) {
    StaticBody(
        title = "الأمان",
        backDesc = "رجوع من الأمان",
        onBack = onBack,
        intro = "أدوات الأمان كلها جوه التطبيق، وكل واحدة بتعمل حاجة حقيقية على السيرفر.",
        sections = listOf(
            "قفل الحساب" to listOf(
                "من الإعدادات تقدر تقفل حسابك: غير المتابعين بيشوفوا كارت حسابك بس.",
            ),
            "قفل المحادثة" to listOf(
                "أي محادثة تقدر تقفلها ببصمة أو رمز PIN — ومحتواها مايظهرش غير بعد الفتح.",
            ),
            "الحظر" to listOf(
                "من معلومات المحادثة تقدر تحظر الشخص: مابيقدرش يبعتلك، ومنشوراته بتختفي منك.",
                "تقدر تلغي الحظر في أي وقت من نفس المكان.",
            ),
            "الإبلاغ" to listOf(
                "بلاغ المنشور من المنشور نفسه، وبلاغ الشخص من معلومات المحادثة — الاتنين بيروحوا لفريق الإشراف.",
            ),
            "مين يقدر يبعتلك" to listOf(
                "الكل · الأصدقاء · محدش — الإعداد لكل حسابك وبيتحفظ على السيرفر.",
            ),
        ),
        links = listOf(
            "قواعد المجتمع" to "/community-rules",
            "الدعم" to "/support",
        ),
    )
}

@Composable
fun WellbeingScreen(client: SupabaseClient, onBack: () -> Unit) {
    StaticBody(
        title = "راحتك",
        backDesc = "رجوع من راحتك",
        onBack = onBack,
        intro = "ونس عايزك تستمتع بيها من غير ما تسرق وقتك — دي أدوات بتستخدمها إنت.",
        sections = listOf(
            "أصوات بتتحكم فيها" to listOf(
                "أصوات التفاعلات مابتشتغلش خالص لو الموبايل على صامت أو اهتزاز — ده سلوك مقصود.",
            ),
            "محتوى مش عايزه" to listOf(
                "من الكلمات المكتومة: أي منشور فيه كلمة كتمتها بيختفي من الرئيسية عندك لوحدك.",
                "الحظر بيشيل الشخص من حياتك على ونس بالكامل.",
            ),
            "وقتك" to listOf(
                "الذكريات والكبسولة بيخلوك تشوف اللي كتبته زمان بدل ما تتفرج على الجديد طول الوقت.",
                "مفيش إشعارات تسويقية — الجرس للإشعارات الحقيقية بس.",
            ),
            "لو حسّيت إن الاستخدام بقى كتير" to listOf(
                "اقفل الإشعارات من إعدادات النظام، وافتح التطبيق لما تحتاجه — مفيش سحب إجباري للداخل.",
            ),
        ),
        links = listOf(
            "الكلمات المكتومة" to "/muted-words",
            "الأمان" to "/safety",
        ),
    )
}

/** الهيكل المشترك للشاشات الاستاتيكية: عنوان + مقدمة + أقسام + روابط جوه التطبيق. */
@Composable
private fun StaticBody(
    title: String,
    backDesc: String,
    onBack: () -> Unit,
    intro: String,
    sections: List<Pair<String, List<String>>>,
    links: List<Pair<String, String>> = emptyList(),
    hero: (@Composable () -> Unit)? = null,
) {
    val c = LocalWanasColors.current
    BScreen(title = title, backDesc = backDesc, onBack = onBack) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(16.dp)
                .semantics { contentDescription = "شاشة " + title },
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            hero?.invoke()
            Text(text = intro, style = MaterialTheme.typography.bodyMedium, color = c.text)
            sections.forEach { (head, lines) ->
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(c.surface)
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(text = head, style = MaterialTheme.typography.labelLarge, color = c.goldText)
                    lines.forEach { line ->
                        Row(verticalAlignment = androidx.compose.ui.Alignment.Top) {
                            Text(text = "•", style = MaterialTheme.typography.bodySmall, color = c.gold)
                            Spacer(Modifier.padding(horizontal = 4.dp))
                            Text(
                                text = line,
                                style = MaterialTheme.typography.bodySmall,
                                color = c.text,
                            )
                        }
                    }
                }
            }
            if (links.isNotEmpty()) {
                Text(
                    text = "شوف كمان",
                    style = MaterialTheme.typography.labelLarge,
                    color = c.muted,
                )
                links.forEach { (label, route) ->
                    Text(
                        text = label,
                        style = MaterialTheme.typography.bodyMedium,
                        color = c.goldText,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(c.surface)
                            .clickable { Nav.to(route) }
                            .padding(horizontal = 14.dp, vertical = 12.dp)
                            .semantics { contentDescription = "افتح " + label },
                    )
                }
            }
            Spacer(Modifier.height(20.dp))
        }
    }
}
