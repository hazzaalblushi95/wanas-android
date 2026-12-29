package app.wanas.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.wanas.data.ActiveCall
import app.wanas.data.CallHost

/** حالة المضيف كـCompose state — بتتحدّث مع كل تغيير في [CallHost]. */
@Composable
fun rememberCallHost(): ActiveCall? {
    val state = remember { mutableStateOf(CallHost.get()) }
    DisposableEffect(Unit) {
        val off = CallHost.subscribe { state.value = CallHost.get() }
        onDispose { off() }
    }
    return state.value
}

/**
 * بند ٢٤: مضيف المكالمة العالمي — `rn/components/call-host.tsx`.
 *
 * الغرفة بتفضل متركّبة طول المكالمة (الشاشة اللي تحت بتفضل موجودة)، ولما تصغّرها بتتحول
 * لنافذة عائمة صغيرة فوق التطبيق والصوت مكمّل. شريط «بيتم التسجيل» إعلان حقيقي في الغرفة
 * — الطرفين بيشوفوه، مفيش تسجيل خفي.
 *
 * الشكل: المضيف نفسه بيتقاس هنا؛ محتوى الغرفة (LiveKit) بييجي من برّه في [room].
 */
@Composable
fun CallHostOverlay(
    call: ActiveCall?,
    recording: Boolean = false,
    peerRecording: Boolean = false,
    insetsTop: Float = 0f,
    screenWidth: Float = 0f,
    screenHeight: Float = 0f,
    now: Long = System.currentTimeMillis(),
    onMinimize: () -> Unit = {},
    onExpand: () -> Unit = {},
    onEnd: () -> Unit = {},
    onToggleRecording: () -> Unit = {},
    room: @Composable () -> Unit = {},
) {
    if (call == null) return
    val c = LocalWanasColors.current
    val mini = call.minimized
    val box = CallHost.box(mini, call.video, insetsTop, screenWidth, screenHeight)

    Box(Modifier.fillMaxSize().testTag("call-host-layer")) {
        // ===== صندوق المضيف: ملء الشاشة أو النافذة العائمة =====
        val hostModifier = if (mini) {
            Modifier
                .padding(end = (CallHost.MINI_LEFT_GAP - CallHost.MINI_WIDTH).dp)
                .padding(top = (insetsTop + CallHost.MINI_TOP_OFFSET).dp)
                .width(box.width.dp)
                .height(box.height.dp)
        } else {
            Modifier.fillMaxSize()
        }
        Box(
            modifier = Modifier
                .then(if (mini) Modifier.align(Alignment.TopEnd) else Modifier)
                .then(hostModifier)
                .clip(RoundedCornerShape(box.radius.dp))
                .background(Color.Black)
                .border(1.dp, c.border, RoundedCornerShape(box.radius.dp))
                .testTag("call-host")
                .semantics { contentDescription = "مضيف المكالمة" },
        ) {
            // الغرفة (LiveKit) — في المكالمة الصوتية المصغّرة بتختفي بصريًا والصوت شغال
            Box(Modifier.fillMaxSize().alpha(CallHost.roomOpacity(call.video, mini))) {
                room()
            }

            if (!mini) {
                // زر «سجّل» (إعلان التسجيل) — يمين فوق
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(top = (insetsTop + 8f).dp, end = 12.dp)
                        .height(44.dp)
                        .clip(RoundedCornerShape(22.dp))
                        .background(if (recording) Color(0xFFB3261E) else Color(0x99000000))
                        .clickable { onToggleRecording() }
                        .padding(horizontal = 14.dp)
                        .testTag("call-rec")
                        .semantics { contentDescription = CallHost.recordButtonA11y(recording) },
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(if (recording) "◉" else "○", color = Color.White, fontSize = 12.sp)
                    Text(CallHost.recordButtonText(recording), color = Color.White, fontSize = 12.sp)
                }

                // زر «تصغير» — شمال فوق
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(top = (insetsTop + 8f).dp, start = 12.dp)
                        .height(44.dp)
                        .clip(RoundedCornerShape(22.dp))
                        .background(Color(0x99000000))
                        .clickable { onMinimize() }
                        .padding(horizontal = 14.dp)
                        .testTag("call-minimize")
                        .semantics { contentDescription = CallHost.A11Y_MINIMIZE },
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text("⤡", color = Color.White, fontSize = 14.sp)
                    Text(CallHost.MINIMIZE, color = Color.White, fontSize = 12.sp)
                }
            } else {
                // النافذة العائمة: الاسم، الوقت، تكبير، وإنهاء
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color(0x8C000000))
                        .clickable { onExpand() }
                        .padding(8.dp)
                        .testTag("call-mini"),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Text(
                        text = call.name,
                        color = Color.White,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = CallHost.elapsedLabel(call.startedAt, now),
                        color = Color(0xFFF2C85B),
                        fontSize = 13.sp,
                        modifier = Modifier.testTag("call-time"),
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        Text(
                            text = "⤢",
                            color = Color.White,
                            fontSize = 16.sp,
                            modifier = Modifier
                                .clickable { onExpand() }
                                .testTag("call-expand")
                                .semantics { contentDescription = CallHost.A11Y_EXPAND },
                        )
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(Color(0xFFED5565))
                                .clickable { onEnd() }
                                .testTag("call-hang")
                                .semantics { contentDescription = CallHost.A11Y_END },
                            contentAlignment = Alignment.Center,
                        ) {
                            Text("✆", color = Color.White, fontSize = 15.sp, modifier = Modifier.rotate(CallHost.HANG_ROTATION))
                        }
                    }
                }
            }
        }

        // ===== شريط «بيتم التسجيل» — إعلان للطرفين =====
        if (CallHost.bannerVisible(recording, peerRecording)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = CallHost.bannerTop(insetsTop, mini).dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(Color(0xEBB3261E))
                    .padding(horizontal = 14.dp, vertical = 8.dp)
                    .testTag("call-rec-banner")
                    .semantics { contentDescription = CallHost.bannerText(recording) },
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Box(Modifier.size(9.dp).clip(CircleShape).background(Color.White))
                Text(
                    text = CallHost.bannerText(recording),
                    color = Color.White,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.labelLarge,
                )
            }
        }
    }
}
