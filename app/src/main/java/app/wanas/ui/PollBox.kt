package app.wanas.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.wanas.data.PollBoxRules
import app.wanas.data.PostPoll
import kotlinx.coroutines.launch

/**
 * بند ٧٢ — استطلاع رأي تحت المنشور، نفس `components/poll-box.tsx`:
 * كل خيار سطر بحدود، والخيار اللي اختاره المستخدم بحدود ذهبية وشريط نسبة جوه السطر،
 * والنسبة بتظهر بعد التصويت بس، وتحتها «N صوت».
 */
@Composable
fun PollBox(
    poll: PostPoll?,
    onVote: (Int) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    if (!PollBoxRules.visible(poll)) return
    val p = poll ?: return
    val c = LocalWanasColors.current
    var current by remember(p) { mutableStateOf(p) }
    val total = PollBoxRules.total(current.counts)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 8.dp)
            .testTag("poll-box"),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        current.options.forEachIndexed { i, option ->
            val count = PollBoxRules.countAt(current.counts, i)
            val pct = PollBoxRules.pct(count, total)
            val mine = PollBoxRules.isMine(current.mine, i)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(c.surface)
                    .border(1.dp, if (mine) c.gold else c.border, RoundedCornerShape(12.dp))
                    .clickable {
                        current = PollBoxRules.afterVote(current, i)
                        onVote(i)
                    }
                    .testTag("poll-option-" + i)
                    .semantics { contentDescription = "خيار " + (i + 1) + ": " + option },
            ) {
                if (PollBoxRules.showPct(current.mine)) {
                    Box(
                        Modifier
                            .fillMaxHeight()
                            .fillMaxWidth(pct / 100f)
                            .background(c.gold.copy(alpha = 0.25f))
                            .testTag("poll-fill-" + i),
                    )
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        option,
                        color = c.text,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Right,
                        modifier = Modifier.testTag("poll-option-text-" + i),
                    )
                    if (PollBoxRules.showPct(current.mine)) {
                        Text(
                            PollBoxRules.pctLabel(pct),
                            color = c.muted,
                            fontSize = 12.sp,
                            modifier = Modifier.testTag("poll-pct-" + i),
                        )
                    }
                }
            }
        }
        Text(
            PollBoxRules.votesLine(total),
            color = c.muted,
            fontSize = 11.5.sp,
            textAlign = TextAlign.Right,
            modifier = Modifier.fillMaxWidth().testTag("poll-total"),
        )
    }
}

/**
 * المضيف: بيجيب الاستطلاع من السيرفر (RPC get_poll) وبيرسم [PollBox]، والتصويت
 * بيروح للسيرفر (RPC vote_poll) وبعدها بيعيد القراءة.
 */
@Composable
fun PollBoxHost(
    postId: String,
    client: app.wanas.data.SupabaseClient?,
    modifier: Modifier = Modifier,
) {
    var poll by remember(postId) { mutableStateOf<PostPoll?>(null) }
    var reloadKey by remember(postId) { mutableStateOf(0) }
    androidx.compose.runtime.LaunchedEffect(postId, reloadKey) {
        poll = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            client?.getPoll(postId)
        }
    }
    if (poll == null) return
    PollBox(
        poll = poll,
        modifier = modifier,
        onVote = { index ->
            val before = poll
            poll = before?.let { app.wanas.data.PollBoxRules.afterVote(it, index) }
            kotlinx.coroutines.MainScope().launch {
                kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                    client?.votePoll(postId, index)
                }
                reloadKey++
            }
        },
    )
}
