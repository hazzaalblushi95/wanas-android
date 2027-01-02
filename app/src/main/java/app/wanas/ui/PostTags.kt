package app.wanas.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.wanas.data.PostTagsRules
import app.wanas.data.TagStats
import app.wanas.data.TaggedPerson

private val CHIP_BG = Color(0xDB12121A)
private val CARD_BG = Color(0xFF1C1C24)
private val CARD_SOFT = Color(0xFF2F2F3A)
private val CARD_MUTED = Color(0xFF9A9AA8)

/**
 * بند ٧٧ — شيب الوسم فوق الميديا: أول حرف + الاسم + «+N» لما فيه ناس زيادة.
 */
@Composable
fun TagChip(
    person: TaggedPerson,
    extra: Int? = null,
    onPress: () -> Unit = {},
) {
    Row(
        modifier = Modifier
            .heightIn(min = 44.dp)
            .widthIn(max = 200.dp)
            .clip(RoundedCornerShape(21.dp))
            .background(CHIP_BG)
            .clickable { onPress() }
            .padding(horizontal = 10.dp, vertical = 5.dp)
            .testTag("tagchip")
            .semantics { contentDescription = "وسم " + PostTagsRules.chipLabel(person) },
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(22.dp)
                .clip(CircleShape)
                .background(CARD_SOFT),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                PostTagsRules.initial(person),
                color = Color.White,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.testTag("tagchip-initial"),
            )
        }
        Text(
            PostTagsRules.chipLabel(person),
            color = Color.White,
            fontSize = 12.5.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            modifier = Modifier.testTag("tagchip-name"),
        )
        PostTagsRules.moreLabel(extra)?.let {
            Text(
                it,
                color = LocalWanasColors.current.gold,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.testTag("tagchip-more"),
            )
        }
    }
}

/**
 * كارت الحساب اللي بيطلع لما تدوس على الشيب: صورة/حرف، اسم، يوزرنيم،
 * متابعة/رسالة، عدادات، وسطر «عرض البروفايل كامل».
 */
@Composable
fun AccountCard(
    person: TaggedPerson?,
    stats: TagStats? = null,
    following: Boolean = false,
    isMe: Boolean = false,
    busy: Boolean = false,
    onClose: () -> Unit = {},
    onToggleFollow: () -> Unit = {},
    onOpenProfile: (String) -> Unit = {},
) {
    if (person == null) return
    val c = LocalWanasColors.current
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0x9E06060A))
            .clickable { onClose() }
            .testTag("accountcard-backdrop"),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 22.dp)
                .clip(RoundedCornerShape(26.dp))
                .background(CARD_BG)
                .clickable { onOpenProfile(person.id) }
                .padding(18.dp)
                .testTag("accountcard"),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(CircleShape)
                        .background(CARD_SOFT),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        PostTagsRules.initial(person),
                        color = Color.White,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.End,
                ) {
                    Text(
                        PostTagsRules.chipLabel(person),
                        color = Color.White,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        modifier = Modifier.testTag("accountcard-name"),
                    )
                    LtrText(
                        text = PostTagsRules.userLine(person.username),
                        style = androidx.compose.ui.text.TextStyle.Default,
                        color = CARD_MUTED,
                        fontSize = 12.5.sp,
                        modifier = Modifier.testTag("accountcard-user"),
                    )
                }
            }
            if (PostTagsRules.showActions(if (isMe) person.id else null, person.id)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        PostTagsRules.followLabel(following),
                        color = if (following) Color.White else c.background,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 44.dp)
                            .clip(RoundedCornerShape(20.dp))
                            .background(if (following) CARD_SOFT else c.gold)
                            .clickable(enabled = !busy) { onToggleFollow() }
                            .padding(vertical = 13.dp)
                            .testTag("accountcard-follow"),
                    )
                    Text(
                        PostTagsRules.MESSAGE,
                        color = Color(0xFFF2F2F6),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 44.dp)
                            .clip(RoundedCornerShape(20.dp))
                            .background(CARD_SOFT)
                            .clickable { onOpenProfile(person.id) }
                            .padding(vertical = 13.dp)
                            .testTag("accountcard-message"),
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth().testTag("accountcard-stats"),
                horizontalArrangement = Arrangement.SpaceAround,
            ) {
                StatCell(PostTagsRules.STAT_POST, stats?.posts, "accountcard-stat-posts")
                StatCell(PostTagsRules.STAT_FOLLOWERS, stats?.followers, "accountcard-stat-followers")
                StatCell(PostTagsRules.STAT_FOLLOWING, stats?.following, "accountcard-stat-following")
            }
            Spacer(Modifier.height(1.dp).fillMaxWidth().background(Color(0xFF33333E)))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 44.dp)
                    .clickable { onOpenProfile(person.id) }
                    .testTag("accountcard-profile-row")
                    .semantics { contentDescription = PostTagsRules.PROFILE_TITLE },
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.End) {
                    Text(
                        PostTagsRules.PROFILE_TITLE,
                        color = c.goldText,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        PostTagsRules.PROFILE_SUB,
                        color = Color(0xFF8F8F9D),
                        fontSize = 11.sp,
                    )
                }
            }
        }
    }
}

@Composable
private fun StatCell(label: String, value: Int?, tag: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            PostTagsRules.statValue(value),
            color = Color.White,
            fontSize = 15.5.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.testTag(tag),
        )
        Text(label, color = CARD_MUTED, fontSize = 11.sp)
    }
}

/**
 * ورقة اختيار الناس للوسم: بحث + اختيار متعدد + «وسم N».
 */
@Composable
fun TagPeopleSheet(
    visible: Boolean,
    rows: List<TaggedPerson>,
    loading: Boolean = false,
    onQuery: (String) -> Unit = {},
    onClose: () -> Unit = {},
    onDone: (List<TaggedPerson>) -> Unit = {},
) {
    if (!visible) return
    val c = LocalWanasColors.current
    var picked by remember { mutableStateOf<List<TaggedPerson>>(emptyList()) }
    var q by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0x99000000))
            .testTag("tagpeople-sheet"),
        verticalArrangement = Arrangement.Bottom,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp))
                .background(c.background)
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                PostTagsRules.SHEET_TITLE,
                color = c.text,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Right,
                modifier = Modifier.fillMaxWidth().testTag("tagpeople-title"),
            )
            BasicTextField(
                value = q,
                onValueChange = { q = it; onQuery(it) },
                singleLine = true,
                textStyle = androidx.compose.ui.text.TextStyle(color = c.text, fontSize = 14.sp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 44.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .border(1.dp, c.border, RoundedCornerShape(14.dp))
                    .background(c.surface)
                    .padding(horizontal = 12.dp, vertical = 12.dp)
                    .testTag("tagpeople-search")
                    .semantics { contentDescription = PostTagsRules.SEARCH_HINT },
            )
            if (loading) {
                Text("بندوّر…", color = c.muted, fontSize = 13.sp, modifier = Modifier.testTag("tagpeople-loading"))
            } else if (rows.isEmpty()) {
                Text(
                    PostTagsRules.EMPTY,
                    color = c.muted,
                    fontSize = 13.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().padding(vertical = 18.dp).testTag("tagpeople-empty"),
                )
            } else {
                rows.forEach { person ->
                    val on = picked.any { it.id == person.id }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 44.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (on) c.surface else Color.Transparent)
                            .clickable { picked = PostTagsRules.toggle(picked, person) }
                            .padding(vertical = 9.dp, horizontal = 8.dp)
                            .testTag("tagpeople-row-" + person.id)
                            .semantics { contentDescription = PostTagsRules.chipLabel(person) },
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.End) {
                            Text(
                                PostTagsRules.chipLabel(person),
                                color = c.text,
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                            )
                            LtrText(
                                text = PostTagsRules.userLine(person.username),
                                style = androidx.compose.ui.text.TextStyle.Default,
                                color = c.muted,
                                fontSize = 11.5.sp,
                            )
                        }
                    }
                }
            }
            Text(
                PostTagsRules.doneLabel(picked.size),
                color = c.background,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(22.dp))
                    .background(if (picked.isEmpty()) c.muted else c.gold)
                    .clickable(enabled = picked.isNotEmpty()) { onDone(picked) }
                    .padding(vertical = 14.dp)
                    .testTag("tagpeople-done"),
            )
        }
    }
}
