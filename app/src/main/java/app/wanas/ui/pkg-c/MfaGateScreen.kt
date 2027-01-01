package app.wanas.ui.pkg_c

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.wanas.data.MfaGate
import app.wanas.ui.LocalWanasColors

/**
 * بند ٦٢ — بوابة التحقق بخطوتين (TOTP)، نفس `components/mfa-gate.tsx`:
 * عنوان + سطر شرح + خانة ٦ أرقام + «تأكيد» (بيتفعّل عند ٦ أرقام) + «تسجيل الخروج».
 * الكود بيتأكد على Supabase (challenge ثم verify)، والخطأ بيظهر تحت الخانة.
 */
@Composable
fun MfaGateScreen(
    busy: Boolean = false,
    error: String? = null,
    onCode: (String) -> Unit = {},
    onSignOut: () -> Unit = {},
) {
    val c = LocalWanasColors.current
    var code by remember { mutableStateOf("") }
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { runCatching { focus.requestFocus() } }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(c.background)
            .padding(24.dp)
            .testTag("mfa-gate"),
        verticalArrangement = Arrangement.Center,
    ) {
        Text(
            MfaGate.TITLE,
            color = c.text,
            fontSize = 24.sp,
            fontWeight = FontWeight.Black,
            textAlign = TextAlign.Right,
            modifier = Modifier.fillMaxWidth().testTag("mfa-title"),
        )
        Spacer(Modifier.height(10.dp))
        Text(
            MfaGate.SUB,
            color = c.muted,
            fontSize = 14.sp,
            textAlign = TextAlign.Right,
            modifier = Modifier.fillMaxWidth().testTag("mfa-sub"),
        )
        Spacer(Modifier.height(16.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 56.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(c.surface)
                .border(1.dp, c.border, RoundedCornerShape(16.dp))
                .padding(horizontal = 16.dp, vertical = 14.dp),
            contentAlignment = Alignment.Center,
        ) {
            if (code.isEmpty()) {
                Text("000000", color = c.muted, fontSize = 22.sp, letterSpacing = 8.sp)
            }
            BasicTextField(
                value = code,
                onValueChange = { raw ->
                    code = MfaGate.codeDigits(raw)
                    onCode(code)
                },
                singleLine = true,
                textStyle = androidx.compose.ui.text.TextStyle(
                    color = c.text,
                    fontSize = 22.sp,
                    textAlign = TextAlign.Center,
                    letterSpacing = 8.sp,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .focusRequester(focus)
                    .focusable()
                    .testTag("mfa-code")
                    .semantics { contentDescription = "كود التحقق بخطوتين" },
            )
        }
        if (!error.isNullOrBlank()) {
            Spacer(Modifier.height(10.dp))
            Text(
                error,
                color = c.red,
                fontSize = 13.sp,
                textAlign = TextAlign.Right,
                modifier = Modifier.fillMaxWidth().testTag("mfa-error"),
            )
        }
        Spacer(Modifier.height(14.dp))
        val enabled = MfaGate.canSubmit(code, busy)
        Text(
            MfaGate.BTN,
            color = c.background,
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 54.dp)
                .clip(RoundedCornerShape(999.dp))
                .background(if (enabled) c.gold else c.muted)
                .clickable(enabled = enabled) { onCode(code) }
                .padding(vertical = 16.dp)
                .testTag("mfa-confirm")
                .semantics { contentDescription = MfaGate.BTN },
        )
        Spacer(Modifier.height(8.dp))
        Text(
            MfaGate.OUT,
            color = c.muted,
            fontSize = 13.sp,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 44.dp)
                .clickable { onSignOut() }
                .padding(vertical = 12.dp)
                .testTag("mfa-signout")
                .semantics { contentDescription = MfaGate.OUT },
        )
    }
}

/**
 * مضيف البوابة: بيسأل مرة عند الظهور «الجلسة محتاجة كود؟» — لو أيوه بيعرض [MfaGateScreen]
 * بدل المحتوى، والكود بيتأكد على Supabase. الـdecide بيتحقن عشان الاختبار مايلمسش الشبكة.
 */
@Composable
fun MfaGateHost(
    decide: () -> Boolean,
    verify: (code: String, done: (Boolean, String?) -> Unit) -> Unit,
    onSignOut: () -> Unit,
    content: @Composable () -> Unit,
) {
    var need by remember { mutableStateOf(decide()) }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    if (!need) {
        content()
        return
    }
    MfaGateScreen(
        busy = busy,
        error = error,
        onCode = { code ->
            if (!busy && code.length == 6) {
                busy = true
                error = null
                verify(code) { ok, msg ->
                    busy = false
                    if (ok) need = false else error = msg ?: MfaGate.ERR_BAD
                }
            }
        },
        onSignOut = onSignOut,
    )
}

/** المضيف الجاهز للتطبيق: بيقرأ الحقيقة من Supabase. */
@Composable
fun RealMfaGateHost(onSignOut: () -> Unit, content: @Composable () -> Unit) {
    val ctx = LocalContext.current.applicationContext
    val api = remember(ctx) { AuthApi(ctx) }
    MfaGateHost(
        decide = { api.needsSecondFactor() },
        verify = { code, done ->
            val id = api.verifiedTotpId()
            if (id == null) {
                done(false, MfaGate.ERR_BAD)
            } else {
                val challenge = api.challenge(id)
                if (challenge == null) {
                    done(false, MfaGate.ERR_BAD)
                } else {
                    val r = api.verifyFactor(id, challenge, code)
                    done(r.ok, if (r.ok) null else MfaGate.ERR_BAD)
                }
            }
        },
        onSignOut = onSignOut,
        content = content,
    )
}
