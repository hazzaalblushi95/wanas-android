package app.wanas.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import app.wanas.R
import app.wanas.data.SupabaseClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun LoginScreen(client: SupabaseClient, onSignedIn: () -> Unit) {
    val c = LocalWanasColors.current
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var username by remember { mutableStateOf("") }
    var mode by remember { mutableStateOf("signin") }
    var overlay by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    val ctx = androidx.compose.ui.platform.LocalContext.current
    val api = remember { app.wanas.ui.pkg_c.AuthApi(ctx) }

    // «نسيت كلمة المرور؟» و«تأكيد البريد» شاشتين فوق الدخول — زي ما RN بيعمل push
    // للراوت، بس من غير ما نلمس مكدّس التنقّل بتاع التطبيق.
    when (overlay) {
        "forgot" -> {
            app.wanas.ui.pkg_c.ForgotPasswordContent(client = client, onBack = { overlay = null })
            return
        }
        "verify" -> {
            app.wanas.ui.pkg_c.VerifyEmailContent(
                client = client,
                onBack = { overlay = null },
                arg = email.trim().lowercase(),
            )
            return
        }
    }

    fun submit() {
        if (busy) return
        val normalized = email.trim().lowercase()
        if (normalized.isEmpty() || password.isEmpty()) {
            error = "اكتب البريد الإلكتروني وكلمة المرور الأول."
            return
        }
        if (mode == "signup" && username.trim().isEmpty()) {
            error = "اكتب اسم المستخدم الأول."
            return
        }
        busy = true
        error = null
        if (mode == "signup") {
            scope.launch {
                val r = withContext(Dispatchers.IO) { api.signup(normalized, password, username.trim()) }
                busy = false
                if (r.ok) {
                    if (r.session) onSignedIn() else overlay = "verify"
                } else {
                    error = r.message ?: "مش قادر أعمل الحساب. جرّب تاني."
                }
            }
            return
        }
        scope.launch {
            val result = withContext(Dispatchers.IO) { client.signIn(normalized, password) }
            busy = false
            result.fold(
                onSuccess = { onSignedIn() },
                onFailure = { error = it.message ?: "مش قادر أدخل. جرّب تاني." },
            )
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(c.background)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Spacer(Modifier.height(72.dp))
        Image(
            painter = painterResource(R.drawable.wanas_icon),
            contentDescription = "WANAS",
            contentScale = ContentScale.Crop,
            modifier = Modifier.size(88.dp).clip(RoundedCornerShape(24.dp)),
        )
        Spacer(Modifier.height(14.dp))
        Text("WANAS", style = MaterialTheme.typography.displaySmall, color = c.text)
        Text("مساحة الونس", style = MaterialTheme.typography.bodySmall, color = c.muted)
        Spacer(Modifier.height(30.dp))

        if (mode == "signup") {
            WanasField(
                value = username,
                onValueChange = { username = it },
                label = "اسم المستخدم (حروف إنجليزي وأرقام)",
                keyboardType = KeyboardType.Text,
            )
            Spacer(Modifier.height(12.dp))
        }
        WanasField(
            value = email,
            onValueChange = { email = it },
            label = "البريد الإلكتروني",
            keyboardType = KeyboardType.Email,
        )
        Spacer(Modifier.height(12.dp))
        WanasField(
            value = password,
            onValueChange = { password = it },
            label = "كلمة المرور",
            keyboardType = KeyboardType.Password,
            isPassword = true,
            onSubmit = { submit() },
        )

        error?.let {
            Spacer(Modifier.height(12.dp))
            Text(it, style = MaterialTheme.typography.bodySmall, color = c.red)
        }

        Spacer(Modifier.height(22.dp))
        Button(
            onClick = { submit() },
            enabled = !busy,
            shape = RoundedCornerShape(999.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = c.gold,
                contentColor = Color(0xFF000000),
                disabledContainerColor = c.goldSoft,
                disabledContentColor = c.muted,
            ),
            modifier = Modifier.fillMaxWidth().height(52.dp),
        ) {
            Text(
                text = when {
                    busy && mode == "signup" -> "بنعمل الحساب…"
                    busy -> "بيدخل…"
                    mode == "signup" -> "إنشاء الحساب وطلب كود التأكيد"
                    else -> "دخول"
                },
                style = MaterialTheme.typography.labelMedium,
            )
        }

        Spacer(Modifier.height(10.dp))
        if (mode == "signin") {
            TextButton(onClick = { overlay = "forgot" }) {
                Text("نسيت كلمة المرور؟", style = MaterialTheme.typography.labelLarge, color = c.muted)
            }
        }
        TextButton(onClick = {
            mode = if (mode == "signin") "signup" else "signin"
            error = null
        }) {
            Text(
                if (mode == "signin") "معندكش حساب؟ اعمل واحد" else "عندك حساب؟ سجّل دخول",
                style = MaterialTheme.typography.labelLarge,
                color = c.goldText,
            )
        }
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun WanasField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    keyboardType: KeyboardType = KeyboardType.Text,
    isPassword: Boolean = false,
    onSubmit: () -> Unit = {},
) {
    val c = LocalWanasColors.current
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label, style = MaterialTheme.typography.bodySmall, color = c.muted) },
        singleLine = true,
        shape = RoundedCornerShape(16.dp),
        // البريد وكلمة المرور لاتيني: اتجاه النص LTR وإلا الحروف بتتبدّل مكانها في واجهة RTL
        textStyle = MaterialTheme.typography.bodyLarge.copy(textDirection = TextDirection.Ltr),
        visualTransformation = if (isPassword) PasswordVisualTransformation() else androidx.compose.ui.text.input.VisualTransformation.None,
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType, imeAction = ImeAction.Next),
        colors = TextFieldDefaults.colors(
            focusedContainerColor = c.surface2,
            unfocusedContainerColor = c.surface2,
            focusedTextColor = c.text,
            unfocusedTextColor = c.text,
            focusedIndicatorColor = c.gold,
            unfocusedIndicatorColor = c.border,
            cursorColor = c.gold,
            focusedLabelColor = c.goldText,
            unfocusedLabelColor = c.muted,
        ),
        modifier = Modifier
            .fillMaxWidth()
            .semantics { contentDescription = label },
    )
}
