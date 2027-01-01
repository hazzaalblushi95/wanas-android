package app.wanas.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.wanas.data.MessageLockRules

/**
 * بند ٦١ — بوابة قفل الونسة، المكافئ لـ`components/message-lock-gate.tsx`:
 * شاشة كاملة فيها القفل والعنوان والنص التوضيحي والخطأ، وزرار «افتح بالبصمة»،
 * ولو البصمة مش متاحة (أو فشلت) بتظهر خانة رمز PIN.
 */
@Composable
fun MessageLockGate(
    pinSet: Boolean,
    bioReady: Boolean?,
    error: String?,
    busy: Boolean = false,
    onBio: () -> Unit = {},
    onPin: (String) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val c = LocalWanasColors.current
    var pin by remember { mutableStateOf("") }
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(c.background)
            .padding(26.dp)
            .testTag("message-lock")
            .semantics { contentDescription = MessageLockRules.TITLE },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(
            modifier = Modifier
                .size(76.dp)
                .clip(RoundedCornerShape(24.dp))
                .background(c.surface)
                .border(1.dp, c.gold, RoundedCornerShape(24.dp)),
            contentAlignment = Alignment.Center,
        ) {
            Text("\uD83D\uDD12", fontSize = 28.sp)
        }
        Spacer(Modifier.height(22.dp))
        Text(
            MessageLockRules.TITLE,
            color = c.text,
            fontSize = 22.sp,
            fontWeight = FontWeight.ExtraBold,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(8.dp))
        Text(
            MessageLockRules.subtitle(pinSet, bioReady),
            color = c.muted,
            fontSize = 14.sp,
            textAlign = TextAlign.Center,
            modifier = Modifier.testTag("message-lock-subtitle"),
        )
        val err = error
        if (err != null) {
            Spacer(Modifier.height(14.dp))
            Text(
                err,
                color = c.red,
                fontSize = 12.5.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.testTag("message-lock-error"),
            )
        }
        if (MessageLockRules.showPinEntry(pinSet, bioReady, error)) {
            Spacer(Modifier.height(16.dp))
            // زي RN: حقل الرمز بياخد التركيز لوحده أول ما يظهر
            val pinFocus = androidx.compose.runtime.remember { androidx.compose.ui.focus.FocusRequester() }
            androidx.compose.runtime.LaunchedEffect(pinSet, bioReady) {
                runCatching { pinFocus.requestFocus() }
            }
            Box(
                modifier = Modifier
                    .widthIn(min = 200.dp)
                    .heightIn(min = 44.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(c.surface)
                    .padding(horizontal = 14.dp, vertical = 12.dp)
                    .testTag("message-lock-pin-box"),
            ) {
                if (pin.isEmpty()) {
                    Text("رمز PIN", color = c.muted, fontSize = 13.sp)
                }
                BasicTextField(
                    value = pin,
                    onValueChange = { v ->
                        pin = v.filter { it.isDigit() }.take(8)
                    },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    textStyle = androidx.compose.ui.text.TextStyle(color = c.text, fontSize = 15.sp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(pinFocus)
                        .focusable()
                        .testTag("message-lock-pin")
                        .semantics { contentDescription = "رمز قفل الونسة" },
                )
            }
            Spacer(Modifier.height(10.dp))
            Text(
                "افتح",
                color = c.background,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .widthIn(min = 200.dp)
                    .heightIn(min = 44.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(c.gold)
                    .clickable(enabled = pin.isNotEmpty()) { onPin(pin) }
                    .padding(vertical = 14.dp)
                    .testTag("message-lock-pin-ok")
                    .semantics { contentDescription = "افتح برمز PIN" },
            )
        }
        if (MessageLockRules.showBioButton(bioReady)) {
            Spacer(Modifier.height(22.dp))
            Text(
                if (busy) "بنتحقق…" else MessageLockRules.OPEN_BIO,
                color = Color(0xFF101010),
                fontSize = 15.sp,
                fontWeight = FontWeight.ExtraBold,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .widthIn(min = 200.dp)
                    .heightIn(min = 50.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(c.gold)
                    .clickable(enabled = !busy) { onBio() }
                    .padding(vertical = 16.dp)
                    .testTag("message-lock-bio")
                    .semantics { contentDescription = MessageLockRules.OPEN_BIO },
            )
        }
        if (pinSet && bioReady != false && error == null) {
            Spacer(Modifier.height(14.dp))
            Text(MessageLockRules.HINT_PIN, color = c.muted, fontSize = 12.sp)
        }
    }
}
