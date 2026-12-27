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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.wanas.data.SupabaseClient
import app.wanas.sound.ReactionSounds
import app.wanas.ui.LocalWanasColors
import app.wanas.ui.Nav

/**
 * `/sounds` — أصوات التفاعلات الحقيقية بتاعة التطبيق (نفس ملفات `assets/sfx`).
 *
 * الشاشة دي بتشغّل الصوت فعلًا من `ReactionSounds.play` — ولو الموبايل على صامت
 * أو اهتزاز الصوت مابيطلعش (سلوك مقصود عند عبدالله). مفاتيح تشغيل/إطفاء كل صوت
 * لوحده محتاجة قراءة الإعداد من `ReactionSounds` (ملف مشترك) — مش موجودة هنا،
 * والشاشة بتقول ده صريح بدل ما تحط سويتش مش شغال.
 */
@Composable
fun SoundsScreen(client: SupabaseClient, onBack: () -> Unit) {
    val c = LocalWanasColors.current
    val ctx = LocalContext.current.applicationContext
    val types = listOf(
        "أحببته", "ونسّتني", "ورود", "أثر فيّ", "مبهر",
        "أدعمه", "أبكاني", "سخسخني", "لا أوافقك الرأي",
    )

    BScreen(
        title = "أصوات ونس",
        backDesc = "رجوع من الأصوات",
        onBack = onBack,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(16.dp)
                .semantics { contentDescription = "شاشة الأصوات" },
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = "دوس على أي تفاعل تسمع صوته. الأصوات مابتشتغلش لو الموبايل على صامت.",
                style = MaterialTheme.typography.bodySmall,
                color = c.muted,
            )
            types.forEach { t ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(c.surface)
                        .clickable {
                            ReactionSounds.play(ctx, t)
                            android.util.Log.i("WanasSoundsB", "SOUND_PLAY type=" + t)
                        }
                        .padding(horizontal = 14.dp, vertical = 13.dp)
                        .semantics { contentDescription = "شغّل صوت " + t },
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(text = "\u25B6", fontSize = 12.sp, color = c.goldText)
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = t,
                        style = MaterialTheme.typography.bodyMedium,
                        color = c.text,
                        modifier = Modifier.weight(1f),
                    )
                    Text(
                        text = "اسمع",
                        style = MaterialTheme.typography.bodySmall,
                        color = c.muted,
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
            Text(
                text = "مفاتيح إطفاء صوت معيّن لسه مش في النسخة دي — الأصوات كلها بتشتغل مع التفاعل زي ما هي.",
                style = MaterialTheme.typography.bodySmall,
                color = c.muted,
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = "الكلمات المكتومة",
                style = MaterialTheme.typography.bodyMedium,
                color = c.goldText,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(c.surface)
                    .clickable { Nav.to("/muted-words") }
                    .padding(horizontal = 14.dp, vertical = 12.dp)
                    .semantics { contentDescription = "افتح الكلمات المكتومة" },
            )
            Spacer(Modifier.height(20.dp))
        }
    }
}

/**
 * شاشة بتقول الحقيقة بدل ما تبقى فاضية: الحاجة دي لسه بتتبني في النسخة النيتيف.
 * مفيش أي داتا وهمية ولا سويتش بلا سيرفر — بس سبب واضح وروابط للحاجات الشغالة.
 */
@Composable
fun NotReadyScreen(
    title: String,
    reason: String,
    onBack: () -> Unit,
    links: List<Pair<String, String>> = emptyList(),
) {
    val c = LocalWanasColors.current
    BScreen(title = title, backDesc = "رجوع من " + title, onBack = onBack) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(20.dp)
                .semantics { contentDescription = "شاشة " + title },
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(text = title, style = MaterialTheme.typography.titleMedium, color = c.text)
            Text(text = reason, style = MaterialTheme.typography.bodyMedium, color = c.muted)
            Text(
                text = "مش بنعرض حاجة ناقصة على إنها شغالة — الشاشة دي هتتفعّل لما الجزء اللي محتاجاه يخلص.",
                style = MaterialTheme.typography.bodySmall,
                color = c.muted,
            )
            if (links.isNotEmpty()) {
                Spacer(Modifier.height(6.dp))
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
