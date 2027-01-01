package app.wanas.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties

/** نفس قائمة `EMOJI` في RN بالحرف ونفس الترتيب (٦٤ إيموجي). */
val EMOJI_LIST = listOf(
    "\uD83D\uDE00", "\uD83D\uDE03", "\uD83D\uDE04", "\uD83D\uDE01", "\uD83D\uDE06", "\uD83D\uDE05", "\uD83D\uDE02", "\uD83E\uDD23",
    "\uD83E\uDD79", "\uD83D\uDE0A", "\uD83D\uDE0D", "\uD83E\uDD70", "\uD83D\uDE18", "\uD83D\uDE0E", "\uD83E\uDD29", "\uD83E\uDD73",
    "\uD83D\uDE42", "\uD83D\uDE43", "\uD83D\uDE09", "\uD83D\uDE0C", "\uD83E\uDD17", "\uD83E\uDD14", "\uD83E\uDD2D", "\uD83D\uDE34",
    "\uD83D\uDE2D", "\uD83D\uDE22", "\uD83D\uDE21", "\uD83D\uDE31", "\uD83E\uDD2F", "\uD83E\uDD7A", "\uD83D\uDE07", "\uD83E\uDD1D",
    "\u2764\uFE0F", "\uD83E\uDDE1", "\uD83D\uDC9B", "\uD83D\uDC9A", "\uD83D\uDC99", "\uD83D\uDC9C", "\uD83D\uDDA4", "\uD83E\uDD0D",
    "\uD83D\uDC94", "\uD83D\uDC95", "\uD83D\uDC9E", "\uD83D\uDC96", "\uD83D\uDC98", "\uD83D\uDC9D", "\uD83D\uDCAF", "\u2728",
    "\uD83D\uDC4D", "\uD83D\uDC4E", "\uD83D\uDC4F", "\uD83D\uDE4C", "\uD83D\uDE4F", "\uD83E\uDEF6", "\uD83E\uDD32", "\uD83D\uDCAA",
    "\uD83D\uDC4B", "\uD83E\uDD0C", "\u270C\uFE0F", "\uD83D\uDC4C", "\uD83E\uDEE1", "\uD83E\uDD0D", "\uD83C\uDF37", "\uD83C\uDF89",
)

/**
 * منتقي الإيموجي — المكافئ لـ`components/emoji-picker.tsx`:
 * سِت سفلي فيه مقبض، «الإيموجي» + «إغلاق»، بحث، وشبكة ٦٤ إيموجي، والضغط بياخد الإيموجي ويقفل.
 */
@Composable
fun EmojiPicker(visible: Boolean, onClose: () -> Unit, onPick: (String) -> Unit) {
    if (!visible) return
    val c = LocalWanasColors.current
    var query by remember { mutableStateOf("") }
    val results = remember(query) {
        if (query.isEmpty()) EMOJI_LIST else EMOJI_LIST.filter { it.contains(query) }
    }
    Dialog(onDismissRequest = onClose, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(androidx.compose.ui.graphics.Color(0x8C000000))
                .clickable { onClose() }
                .testTag("emoji-picker"),
            contentAlignment = Alignment.BottomCenter,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
                    .background(c.surface2)
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Box(
                    modifier = Modifier
                        .width(42.dp)
                        .height(4.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(c.muted)
                        .align(Alignment.CenterHorizontally),
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("الإيموجي", color = c.text, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                    Box(
                        modifier = Modifier
                            .clickable { onClose() }
                            .padding(6.dp)
                            .testTag("emoji-close"),
                    ) {
                        Text("إغلاق", color = c.goldText, fontSize = 13.sp)
                    }
                }
                BasicTextField(
                    value = query,
                    onValueChange = { query = it },
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyMedium.copy(color = c.text),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(c.surface)
                        .padding(horizontal = 12.dp, vertical = 11.dp)
                        .testTag("emoji-search"),
                    decorationBox = { inner ->
                        if (query.isEmpty()) {
                            Text("ابحث عن إيموجي…", color = c.muted, fontSize = 13.sp)
                        }
                        inner()
                    },
                )
                LazyVerticalGrid(
                    columns = GridCells.Fixed(8),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(280.dp)
                        .testTag("emoji-grid"),
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    verticalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    items(results) { emoji ->
                        Box(
                            modifier = Modifier
                                .aspectRatio(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable {
                                    android.util.Log.i("WanasEmoji", "EMOJI_PICK value_len=" + emoji.length)
                                    onPick(emoji)
                                    onClose()
                                }
                                .testTag("emoji-cell"),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(emoji, fontSize = 27.sp, textAlign = TextAlign.Center)
                        }
                    }
                }
            }
        }
    }
}
