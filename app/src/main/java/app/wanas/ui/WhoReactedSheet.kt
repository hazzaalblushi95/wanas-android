package app.wanas.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.wanas.data.Reactor
import coil.compose.AsyncImage

/**
 * شيت «مين تفاعل» — نسخة Kotlin من rn/components/who-reacted-sheet.tsx.
 *
 * الفرق عن النسخة القديمة اللي كانت جوه HomeShell: تبويب «الكل» + تبويب لكل نوع
 * تفاعل بعدّاده مرتب بالعدد، وفعل التفاعل تحت الاسم، وزر متابعة حقيقي، والصف
 * بيفتح البروفايل. الترتيب والفعل منقولين حرفيًا من RN (constants/wanas.ts + VERB).
 */
internal val REACTION_ORDER = listOf(
    "ونسّتني", "ورود", "أثر فيّ", "مبهر", "أحببته", "أدعمه", "أبكاني", "سخسخني", "لا أوافقك الرأي",
)

/** الفعل اللي بيتكتب تحت الاسم — RN بتقول «مش موافق» مش «لا أوافقك الرأي». */
internal fun reactionVerb(type: String): String = if (type == "لا أوافقك الرأي") "مش موافق" else type

@Composable
fun WhoReactedSheet(
    reactors: List<Reactor>,
    meId: String?,
    following: Set<String>,
    initialTab: String? = null,
    loading: Boolean = false,
    onToggleFollow: (String) -> Unit = {},
    onOpenProfile: (String) -> Unit = {},
    onDismiss: () -> Unit = {},
) {
    val c = LocalWanasColors.current
    val counts = remember(reactors) { reactors.groupingBy { it.reaction }.eachCount() }
    val tabs = remember(counts) {
        REACTION_ORDER.filter { (counts[it] ?: 0) > 0 }.sortedByDescending { counts[it] ?: 0 }
    }
    var tab by remember(reactors) {
        mutableStateOf(if (!initialTab.isNullOrEmpty() && initialTab != "all") initialTab else "all")
    }
    val shown = if (tab == "all") reactors else reactors.filter { it.reaction == tab }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 8.dp)
            .semantics { contentDescription = "شيت مين تفاعل" }
            .testTag("who-reacted-sheet"),
    ) {
        Text(Lang.t("home.whoReacted"), style = MaterialTheme.typography.titleMedium, color = c.text)
        Spacer(Modifier.height(10.dp))

        if (reactors.isEmpty()) {
            Text(
                if (loading) Lang.t("common.loading") else Lang.t("home.noReactions"),
                style = MaterialTheme.typography.bodySmall,
                color = c.muted,
                modifier = Modifier.testTag("who-reacted-empty"),
            )
            Spacer(Modifier.height(20.dp))
            return@Column
        }

        // التبويبات: «الكل» + كل نوع بعدّاده، مرتب بالعدد زي RN
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("who-reacted-tabs"),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            ReactionTab(
                label = "الكل ${reactors.size}",
                on = tab == "all",
                tag = "who-reacted-tab-all",
                onClick = { tab = "all" },
            )
            tabs.forEach { type ->
                ReactionTab(
                    label = "${reactionEmoji(type)} ${counts[type] ?: 0}",
                    on = tab == type,
                    tag = "who-reacted-tab-$type",
                    onClick = { tab = type },
                )
            }
        }
        Spacer(Modifier.height(6.dp))

        LazyColumn(modifier = Modifier.heightIn(max = 420.dp)) {
            items(shown, key = { it.userId.ifEmpty { it.name + it.reaction } }) { r ->
                val isMe = meId != null && r.userId == meId
                val follows = following.contains(r.userId)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(enabled = r.userId.isNotEmpty()) { onOpenProfile(r.userId) }
                        .padding(vertical = 8.dp)
                        .testTag("who-reacted-row-${r.userId.ifEmpty { r.name }}"),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(contentAlignment = Alignment.BottomEnd) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .border(2.dp, c.gold, CircleShape),
                            contentAlignment = Alignment.Center,
                        ) {
                            if (!r.avatarUrl.isNullOrEmpty()) {
                                AsyncImage(
                                    model = r.avatarUrl,
                                    contentDescription = null,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.size(42.dp).clip(CircleShape),
                                )
                            } else {
                                Box(
                                    modifier = Modifier.size(42.dp).clip(CircleShape).background(c.surface2),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        r.name.take(1),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = c.text,
                                    )
                                }
                            }
                        }
                        Box(
                            modifier = Modifier
                                .size(20.dp)
                                .clip(CircleShape)
                                .background(c.background),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(reactionEmoji(r.reaction), fontSize = 12.sp)
                        }
                    }
                    Spacer(Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(r.name, style = MaterialTheme.typography.bodyMedium, color = c.text)
                        Text(
                            reactionVerb(r.reaction),
                            style = MaterialTheme.typography.bodySmall,
                            color = c.muted,
                            modifier = Modifier.testTag("who-reacted-verb-${r.userId.ifEmpty { r.name }}"),
                        )
                    }
                    if (!isMe && r.userId.isNotEmpty()) {
                        Box(
                            modifier = Modifier
                                .height(36.dp)
                                .clip(RoundedCornerShape(18.dp))
                                .border(1.dp, if (follows) c.gold else c.border, RoundedCornerShape(18.dp))
                                .background(if (follows) c.goldSoft else Color.Transparent)
                                .clickable { onToggleFollow(r.userId) }
                                .padding(horizontal = 18.dp)
                                .testTag("who-reacted-follow-${r.userId}"),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                if (follows) "بتتابعه" else "متابعة",
                                style = MaterialTheme.typography.bodySmall,
                                color = c.text,
                            )
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(20.dp))
    }
}

@Composable
private fun ReactionTab(label: String, on: Boolean, tag: String, onClick: () -> Unit) {
    val c = LocalWanasColors.current
    Box(
        modifier = Modifier
            .height(34.dp)
            .clip(RoundedCornerShape(17.dp))
            .background(if (on) c.gold else c.surface2)
            .clickable { onClick() }
            .padding(horizontal = 13.dp)
            .testTag(tag),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            label,
            style = MaterialTheme.typography.bodySmall,
            color = if (on) c.background else c.text,
            textAlign = TextAlign.Center,
        )
    }
}

/**
 * نفس الـhost اللي التطبيق بيفتح بيه الشيت (ModalBottomSheet + السكرِيم بتاعه).
 * موجود هنا مش جوه HomeShell عشان الاختبار يرسم **نفس الـhost** فوق شاشة حقيقية،
 * فاللقطة تبيّن اللي المستخدم بيشوفه فعلًا — ولو الشيت نفسه مالوش خلفية يبان.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReactorsSheetHost(
    visible: Boolean,
    reactors: List<Reactor>,
    meId: String?,
    following: Set<String>,
    loading: Boolean = false,
    initialTab: String? = null,
    onToggleFollow: (String) -> Unit = {},
    onOpenProfile: (String) -> Unit = {},
    onDismiss: () -> Unit = {},
) {
    if (!visible) return
    // سطح الشيت = نفس توكن RN بالحرف: `backgroundColor: colors.background`
    // (داكن #000000 · فاتح #FFFFFF). من غير السطر ده بياخد لون Material الافتراضي
    // (surfaceContainerLow) اللي مش نفس خلفية التطبيق.
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = LocalWanasColors.current.background,
    ) {
        WhoReactedSheet(
            reactors = reactors,
            meId = meId,
            following = following,
            initialTab = initialTab,
            loading = loading,
            onToggleFollow = onToggleFollow,
            onOpenProfile = onOpenProfile,
            onDismiss = onDismiss,
        )
    }
}
