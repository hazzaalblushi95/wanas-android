package app.wanas.ui.pkg_c

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import app.wanas.data.SupabaseClient
import app.wanas.ui.LocalWanasColors
import app.wanas.ui.pkg_a.arNum
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * /forgot-password — استعادة كلمة المرور.
 * بيبعت لينك استعادة حقيقي من GoTrue (`/auth/v1/recover`).
 */
@Composable
fun ForgotPasswordContent(client: SupabaseClient, onBack: () -> Unit, arg: String? = null) {
    val ctx = LocalContext.current
    val api = remember { AuthApi(ctx.applicationContext) }
    val scope = rememberCoroutineScope()
    val c = LocalWanasColors.current

    var email by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var done by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    Column(Modifier.fillMaxSize().background(c.background).semantics { contentDescription = "شاشة استعادة كلمة المرور" }) {
        CBackHeader(StringsC.t("auth.titleForgot"), StringsC.t("auth.forgotHint"), onBack)
        Column(
            modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            CField(
                value = email,
                onValueChange = { email = it; error = null },
                label = StringsC.t("auth.email"),
                keyboardType = KeyboardType.Email,
            )
            CButton(
                label = if (busy) StringsC.t("auth.sending") else StringsC.t("auth.sendLink"),
                enabled = email.trim().isNotEmpty() && !busy,
                desc = "ابعت لينك الاستعادة",
            ) {
                if (busy) return@CButton
                busy = true
                error = null
                scope.launch {
                    val r = withContext(Dispatchers.IO) { api.recover(email.trim().lowercase()) }
                    busy = false
                    if (r.ok) {
                        done = true
                    } else {
                        error = r.message
                    }
                }
            }
            if (done) {
                CCard {
                    Text(StringsC.t("auth.sentLink"), style = MaterialTheme.typography.bodyMedium, color = c.text)
                    Text(StringsC.t("auth.sentLinkHint"), style = MaterialTheme.typography.bodySmall, color = c.muted)
                }
            }
            error?.let { CNote(it, error = true) }
        }
    }
}

/**
 * /login-code — الدخول بكود على الإيميل (بدون كلمة مرور).
 * `/auth/v1/otp` يبعت، و`/auth/v1/verify` يأكد ويحفظ الجلسة.
 */
@Composable
fun LoginCodeContent(client: SupabaseClient, onBack: () -> Unit, arg: String? = null) {
    val ctx = LocalContext.current
    val api = remember { AuthApi(ctx.applicationContext) }
    val scope = rememberCoroutineScope()
    val c = LocalWanasColors.current

    var email by remember { mutableStateOf("") }
    var code by remember { mutableStateOf("") }
    var step by remember { mutableStateOf(1) }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var signedIn by remember { mutableStateOf(false) }
    var wait by remember { mutableStateOf(0) }

    LaunchedEffect(wait) {
        if (wait > 0) {
            delay(1000L)
            wait = wait - 1
        }
    }

    fun send() {
        if (busy) return
        val target = email.trim().lowercase()
        if (target.isEmpty()) {
            error = StringsC.t("auth.needEmail")
            return
        }
        busy = true
        error = null
        scope.launch {
            val r = withContext(Dispatchers.IO) { api.sendLoginCode(target) }
            busy = false
            if (r.ok) {
                step = 2
                wait = 45
            } else {
                error = r.message
            }
        }
    }

    fun verify() {
        if (busy) return
        val target = email.trim().lowercase()
        val otp = code.trim()
        if (otp.length < 4) {
            error = StringsC.t("auth.needCode")
            return
        }
        busy = true
        error = null
        scope.launch {
            val r = withContext(Dispatchers.IO) { api.verifyEmailCode(target, otp, "email") }
            busy = false
            if (r.ok) signedIn = true else error = r.message
        }
    }

    Column(Modifier.fillMaxSize().background(c.background).semantics { contentDescription = "شاشة الدخول بكود" }) {
        CBackHeader(StringsC.t("auth.titleCode"), StringsC.t("auth.codeHint"), onBack)
        Column(
            modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (signedIn) {
                CCard {
                    Text(StringsC.t("auth.done"), style = MaterialTheme.typography.titleSmall, color = c.goldText)
                    Text(StringsC.t("auth.doneRestart"), style = MaterialTheme.typography.bodySmall, color = c.muted)
                }
                LaunchedEffect(Unit) {
                    delay(900L)
                    onBack()
                }
                return@Column
            }
            CField(
                value = email,
                onValueChange = { email = it; error = null },
                label = StringsC.t("auth.email"),
                keyboardType = KeyboardType.Email,
                enabled = step == 1,
            )
            if (step == 1) {
                CButton(
                    label = if (busy) StringsC.t("auth.sending") else StringsC.t("auth.sendCode"),
                    enabled = email.trim().isNotEmpty() && !busy,
                    desc = "ابعت كود الدخول",
                ) { send() }
            } else {
                CField(
                    value = code,
                    onValueChange = { code = it; error = null },
                    label = StringsC.t("auth.code"),
                    keyboardType = KeyboardType.Number,
                )
                CButton(
                    label = if (busy) StringsC.t("auth.verifying") else StringsC.t("auth.verify"),
                    enabled = code.trim().length >= 4 && !busy,
                    desc = "أكد كود الدخول",
                ) { verify() }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    CInlineButton(
                        label = if (wait > 0) StringsC.t("auth.resendIn") + " " + arNum(wait) else StringsC.t("auth.resend"),
                        enabled = wait == 0 && !busy,
                        desc = "ابعت الكود تاني",
                    ) { send() }
                    CInlineButton(label = StringsC.t("auth.changeEmail"), desc = "غيّر الإيميل") {
                        step = 1
                        code = ""
                        error = null
                    }
                }
            }
            error?.let { CNote(it, error = true) }
        }
    }
}

/**
 * /verify-email — تأكيد الإيميل.
 * بيقرا الحساب الحالي من `/auth/v1/user`، ويبعت/يأكد كود التأكيد.
 */
@Composable
fun VerifyEmailContent(client: SupabaseClient, onBack: () -> Unit, arg: String? = null) {
    val ctx = LocalContext.current
    val api = remember { AuthApi(ctx.applicationContext) }
    val scope = rememberCoroutineScope()
    val c = LocalWanasColors.current

    var email by remember { mutableStateOf("") }
    var confirmed by remember { mutableStateOf(false) }
    var loaded by remember { mutableStateOf(false) }
    var code by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var sent by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var signedIn by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        val user = withContext(Dispatchers.IO) { api.currentUser() }
        if (user != null) {
            email = user.first
            confirmed = user.second
        }
        loaded = true
    }

    Column(Modifier.fillMaxSize().background(c.background).semantics { contentDescription = "شاشة تأكيد الإيميل" }) {
        CBackHeader(StringsC.t("auth.titleVerify"), null, onBack)
        Column(
            modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (!loaded) {
                Text(StringsC.t("auth.loading"), style = MaterialTheme.typography.bodySmall, color = c.muted)
                return@Column
            }
            if (confirmed) {
                CCard {
                    Text(StringsC.t("auth.confirmed"), style = MaterialTheme.typography.titleSmall, color = c.green)
                    if (email.isNotEmpty()) {
                        Text(email, style = MaterialTheme.typography.bodySmall, color = c.muted)
                    }
                }
                return@Column
            }
            if (signedIn) {
                CCard {
                    Text(StringsC.t("auth.done"), style = MaterialTheme.typography.titleSmall, color = c.goldText)
                    Text(StringsC.t("auth.doneRestart"), style = MaterialTheme.typography.bodySmall, color = c.muted)
                }
                LaunchedEffect(Unit) {
                    delay(900L)
                    onBack()
                }
                return@Column
            }
            CField(
                value = email,
                onValueChange = { email = it; error = null },
                label = StringsC.t("auth.email"),
                keyboardType = KeyboardType.Email,
            )
            CButton(
                label = if (busy) StringsC.t("auth.sending") else StringsC.t("auth.sendCode"),
                enabled = email.trim().isNotEmpty() && !busy,
                desc = "ابعت كود تأكيد الإيميل",
            ) {
                if (busy) return@CButton
                busy = true
                error = null
                scope.launch {
                    val r = withContext(Dispatchers.IO) { api.resendSignup(email.trim().lowercase()) }
                    busy = false
                    if (r.ok) sent = true else error = r.message
                }
            }
            if (sent) {
                CNote(StringsC.t("auth.sentCode"))
            }
            CField(
                value = code,
                onValueChange = { code = it; error = null },
                label = StringsC.t("auth.code"),
                keyboardType = KeyboardType.Number,
            )
            CButton(
                label = if (busy) StringsC.t("auth.verifying") else StringsC.t("auth.verify"),
                enabled = email.trim().isNotEmpty() && code.trim().length >= 4 && !busy,
                desc = "أكد كود الإيميل",
            ) {
                if (busy) return@CButton
                busy = true
                error = null
                scope.launch {
                    val r = withContext(Dispatchers.IO) {
                        api.verifyEmailCode(email.trim().lowercase(), code, "signup")
                    }
                    busy = false
                    if (r.ok) {
                        confirmed = true
                        signedIn = r.session
                    } else {
                        error = r.message
                    }
                }
            }
            error?.let { CNote(it, error = true) }
        }
    }
}

/**
 * /two-factor — التحقق بخطوتين (TOTP).
 *
 * بيعرض العوامل المسجلة، ويسجّل عامل جديد، ويأكد الكود، ويشيل عامل.
 * ملاحظة: Supabase بيرجّع QR كـSVG — مفيش مكتبة SVG في البيلد، فبنعرض السر
 * والرابط (`otpauth://`) كنص قابل للتحديد لحد ما الـQR يتضاف.
 */
@Composable
fun TwoFactorContent(client: SupabaseClient, onBack: () -> Unit, arg: String? = null) {
    val ctx = LocalContext.current
    val api = remember { AuthApi(ctx.applicationContext) }
    val scope = rememberCoroutineScope()
    val c = LocalWanasColors.current

    var factors by remember { mutableStateOf<List<MfaFactor>>(emptyList()) }
    var loaded by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var note by remember { mutableStateOf<String?>(null) }
    var enrollName by remember { mutableStateOf("") }
    var pending by remember { mutableStateOf<MfaEnroll?>(null) }
    var challengeId by remember { mutableStateOf<String?>(null) }
    var code by remember { mutableStateOf("") }

    fun reload() {
        scope.launch {
            factors = withContext(Dispatchers.IO) { api.factors() }
            loaded = true
        }
    }

    LaunchedEffect(Unit) { reload() }

    Column(Modifier.fillMaxSize().background(c.background).semantics { contentDescription = "شاشة التحقق بخطوتين" }) {
        CBackHeader(StringsC.t("auth.title2fa"), StringsC.t("auth.verifyHint"), onBack)
        Column(
            modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (!api.hasSession()) {
                CNote(StringsC.t("auth.needLogin"), error = true)
                return@Column
            }
            if (!loaded) {
                Text(StringsC.t("auth.loading"), style = MaterialTheme.typography.bodySmall, color = c.muted)
                return@Column
            }

            Text(StringsC.t("auth.factors"), style = MaterialTheme.typography.titleSmall, color = c.text)
            if (factors.isEmpty()) {
                CNote(StringsC.t("auth.noFactors"))
            } else {
                factors.forEach { f ->
                    CCard {
                        Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(f.name, style = MaterialTheme.typography.bodyMedium, color = c.text)
                                Text(
                                    if (f.status == "verified") StringsC.t("auth.factorOn") else StringsC.t("auth.factorPending"),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (f.status == "verified") c.green else c.muted,
                                )
                            }
                            CInlineButton(label = StringsC.t("auth.remove"), enabled = !busy, desc = "شيل ${f.name}") {
                                if (busy) return@CInlineButton
                                busy = true
                                error = null
                                scope.launch {
                                    val r = withContext(Dispatchers.IO) { api.unenroll(f.id) }
                                    busy = false
                                    if (r.ok) reload() else error = r.message
                                }
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(4.dp))
            Text(StringsC.t("auth.addFactor"), style = MaterialTheme.typography.titleSmall, color = c.text)
            val current = pending
            if (current == null) {
                CField(
                    value = enrollName,
                    onValueChange = { enrollName = it },
                    label = StringsC.t("auth.factorName"),
                    ltr = false,
                )
                CButton(
                    label = if (busy) StringsC.t("auth.loading") else StringsC.t("auth.startEnroll"),
                    enabled = !busy,
                    desc = "ابدأ تسجيل تطبيق مصادقة",
                ) {
                    if (busy) return@CButton
                    busy = true
                    error = null
                    note = null
                    scope.launch {
                        val name = enrollName.trim().ifEmpty { "WANAS" }
                        val info = withContext(Dispatchers.IO) { api.enrollTotp(name) }
                        val ch = if (info != null) withContext(Dispatchers.IO) { api.challenge(info.id) } else null
                        busy = false
                        if (info != null && ch != null) {
                            pending = info
                            challengeId = ch
                        } else {
                            error = StringsC.t("auth.failed")
                        }
                    }
                }
            } else {
                CCard {
                    if (current.qr.isNotEmpty()) {
                        Box(Modifier.fillMaxWidth(), contentAlignment = androidx.compose.ui.Alignment.Center) {
                            coil.compose.AsyncImage(
                                model = current.qr,
                                contentDescription = "QR للتحقق بخطوتين",
                                modifier = Modifier.width(200.dp).height(200.dp),
                            )
                        }
                    }
                    Text(StringsC.t("auth.secret"), style = MaterialTheme.typography.bodySmall, color = c.muted)
                    SelectionContainer {
                        Text(current.secret, style = MaterialTheme.typography.bodyMedium, color = c.goldText)
                    }
                    if (current.uri.isNotEmpty()) {
                        Text(StringsC.t("auth.uri"), style = MaterialTheme.typography.bodySmall, color = c.muted)
                        SelectionContainer {
                            Text(current.uri, style = MaterialTheme.typography.bodySmall, color = c.muted)
                        }
                    }
                    Text(StringsC.t("auth.qrPending"), style = MaterialTheme.typography.bodySmall, color = c.muted)
                }
                CField(
                    value = code,
                    onValueChange = { code = it; error = null },
                    label = StringsC.t("auth.code"),
                    keyboardType = KeyboardType.Number,
                )
                CButton(
                    label = if (busy) StringsC.t("auth.verifying") else StringsC.t("auth.verify"),
                    enabled = code.trim().length >= 6 && !busy,
                    desc = "أكد كود تطبيق المصادقة",
                ) {
                    if (busy) return@CButton
                    val ch = challengeId
                    if (ch == null) {
                        error = StringsC.t("auth.failed")
                        return@CButton
                    }
                    busy = true
                    error = null
                    scope.launch {
                        val r = withContext(Dispatchers.IO) { api.verifyFactor(current.id, ch, code) }
                        busy = false
                        if (r.ok) {
                            note = StringsC.t("auth.enrolled")
                            pending = null
                            challengeId = null
                            code = ""
                            reload()
                        } else {
                            error = r.message
                        }
                    }
                }
                CInlineButton(label = StringsC.t("auth.cancel"), desc = "إلغاء التسجيل") {
                    pending = null
                    challengeId = null
                    code = ""
                }
            }
            note?.let { CNote(it) }
            error?.let { CNote(it, error = true) }
        }
    }
}

/**
 * /auth-callback و /oauth/callback — نقطة رجوع الدخول الاجتماعي.
 *
 * لو الجلسة موجودة (يعني MainActivity مرّر التوكن وحفظه) بنرجع على طول.
 * لو مفيش جلسة، بنقول للمستخدم الحقيقة بدل ما ندّعي إنه دخل.
 */
@Composable
fun CallbackContent(client: SupabaseClient, onBack: () -> Unit, arg: String? = null) {
    val c = LocalWanasColors.current
    var checked by remember { mutableStateOf(false) }
    var signedIn by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        signedIn = client.hasSession
        checked = true
        if (signedIn) {
            delay(400L)
            onBack()
        }
    }

    Column(Modifier.fillMaxSize().background(c.background).semantics { contentDescription = "شاشة رجوع الدخول" }) {
        CBackHeader(StringsC.t("auth.callbackTitle"), null, onBack)
        Column(
            modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (!checked) {
                Text(StringsC.t("auth.loading"), style = MaterialTheme.typography.bodySmall, color = c.muted)
                return@Column
            }
            if (signedIn) {
                CCard {
                    Text(StringsC.t("auth.done"), style = MaterialTheme.typography.titleSmall, color = c.goldText)
                }
            } else {
                CNote(StringsC.t("auth.callbackNoSession"))
                CButton(label = StringsC.t("auth.backToSignIn"), desc = "رجوع لتسجيل الدخول") { onBack() }
            }
        }
    }
}
