package app.wanas.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.wanas.data.PinStore
import kotlinx.coroutines.launch

/** شاشة قفل ونس: بتظهر قبل التطبيق لو فيه PIN، وبتفتح بالرمز. */
@Composable
fun AppLockScreen(pin: PinStore, onUnlocked: () -> Unit) {
    var value by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    val c = LocalWanasColors.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(c.background)
            .padding(24.dp)
            .semantics { contentDescription = "قفل ونس" },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text("W", style = MaterialTheme.typography.headlineLarge, color = c.goldText, fontSize = 40.sp)
        Spacer(Modifier.height(10.dp))
        Text("ونس مقفول", style = MaterialTheme.typography.titleMedium, color = c.text)
        Spacer(Modifier.height(6.dp))
        Text(
            "اكتب رمز PIN عشان تفتح",
            style = MaterialTheme.typography.bodySmall,
            color = c.muted,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(18.dp))
        OutlinedTextField(
            value = value,
            onValueChange = { v ->
                value = v.filter { it.isDigit() }.take(8)
                error = null
            },
            singleLine = true,
            visualTransformation = PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
            textStyle = MaterialTheme.typography.titleLarge,
            modifier = Modifier.fillMaxWidth().semantics { contentDescription = "رمز PIN" },
        )
        if (error != null) {
            Spacer(Modifier.height(6.dp))
            Text(error!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
        }
        Spacer(Modifier.height(14.dp))
        Text(
            "فتح",
            style = MaterialTheme.typography.titleSmall,
            color = c.goldText,
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .background(c.gold, RoundedCornerShape(999.dp))
                .clickable {
                    val r = pin.verify(value)
                    if (r.ok) {
                        onUnlocked()
                    } else {
                        // نفس رسالة RN: «استنى X ثانية وجرّب تاني» (Math.ceil)
                        error = if (r.waitMs > 0) {
                            "استنى " + ((r.waitMs + 999) / 1000) + " ثانية وجرّب تاني"
                        } else {
                            "الرمز غلط، جرّب تاني"
                        }
                        value = ""
                    }
                }
                .padding(vertical = 14.dp)
                .semantics { contentDescription = "فتح القفل" },
            textAlign = TextAlign.Center,
        )
    }
}

/** إعداد/تغيير/إزالة رمز القفل من الإعدادات. */
@Composable
fun PinSettingsCard(pin: PinStore) {
    val c = LocalWanasColors.current
    var open by remember { mutableStateOf(false) }
    var first by remember { mutableStateOf("") }
    var second by remember { mutableStateOf("") }
    var msg by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(c.surface, RoundedCornerShape(16.dp))
            .padding(14.dp),
    ) {
        Text(
            if (pin.hasPin()) "قفل ونس مفعّل — اضغط عشان تغيّر الرمز أو تشيله" else "قفل ونس برمز PIN",
            style = MaterialTheme.typography.bodyMedium,
            color = c.text,
            modifier = Modifier
                .fillMaxWidth()
                .clickable { open = !open }
                .semantics { contentDescription = "قفل التطبيق" },
        )
        if (open) {
            Spacer(Modifier.height(10.dp))
            OutlinedTextField(
                value = first,
                onValueChange = { first = it.filter { ch -> ch.isDigit() }.take(8); msg = null },
                singleLine = true,
                placeholder = { Text("رمز من ٤ لـ٨ أرقام", style = MaterialTheme.typography.bodySmall, color = c.muted) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                visualTransformation = PasswordVisualTransformation(),
                modifier = Modifier.fillMaxWidth().semantics { contentDescription = "رمز جديد" },
            )
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = second,
                onValueChange = { second = it.filter { ch -> ch.isDigit() }.take(8); msg = null },
                singleLine = true,
                placeholder = { Text("أكّد الرمز", style = MaterialTheme.typography.bodySmall, color = c.muted) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                visualTransformation = PasswordVisualTransformation(),
                modifier = Modifier.fillMaxWidth().semantics { contentDescription = "تأكيد الرمز" },
            )
            Spacer(Modifier.height(10.dp))
            Text(
                "حفظ الرمز",
                style = MaterialTheme.typography.titleSmall,
                color = c.goldText,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .background(c.gold, RoundedCornerShape(999.dp))
                    .clickable {
                        msg = when {
                            first.length !in 4..8 -> "الرمز لازم ٤ لـ٨ أرقام"
                            first != second -> "الرمزين مش زي بعض"
                            pin.setPin(first) -> {
                                first = ""; second = ""; open = false
                                "الرمز اتحفظ"
                            }
                            else -> "مقدرناش نحفظ الرمز"
                        }
                    }
                    .padding(vertical = 12.dp)
                    .semantics { contentDescription = "حفظ الرمز" },
            )
            if (pin.hasPin()) {
                Spacer(Modifier.height(8.dp))
                Text(
                    "شيل القفل",
                    style = MaterialTheme.typography.bodySmall,
                    color = c.muted,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { pin.clear(); open = false; msg = "اتشال القفل" }
                        .padding(8.dp)
                        .semantics { contentDescription = "شيل القفل" },
                )
            }
        }
        if (msg != null) {
            Spacer(Modifier.height(8.dp))
            Text(msg!!, style = MaterialTheme.typography.bodySmall, color = c.muted)
        }
    }
}


/** «مين يقدر يبعتلك ونسة» — نفس إعداد السيرفر: الكل · الأصدقاء · مفيش حد. */
@Composable
fun MessageSettingsCard(client: app.wanas.data.SupabaseClient) {
    val c = LocalWanasColors.current
    var who by remember { mutableStateOf<String?>(null) }
    var msg by remember { mutableStateOf<String?>(null) }
    androidx.compose.runtime.LaunchedEffect(Unit) {
        who = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { client.messageSettings() }
    }
    val options = listOf(
        "everyone" to "الكل",
        "friends" to "الأصدقاء بس",
        "nobody" to "مفيش حد",
    )
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(c.surface, RoundedCornerShape(16.dp))
            .padding(14.dp),
    ) {
        Text("مين يقدر يبعتلك ونسة", style = MaterialTheme.typography.bodyMedium, color = c.text)
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            options.forEach { (key, label) ->
                val on = who == key
                Text(
                    label,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (on) c.goldText else c.muted,
                    modifier = Modifier
                        .background(if (on) c.gold else c.surface2, RoundedCornerShape(999.dp))
                        .clickable {
                            who = key
                            msg = null
                            kotlinx.coroutines.MainScope().launch {
                                val ok = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                                    client.setMessageSettings(key)
                                }
                                msg = if (ok) "اتحفظ" else "مقدرناش نحفظ الاختيار"
                            }
                        }
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                        .semantics { contentDescription = "مين يقدر يبعتلك " + label },
                )
            }
        }
        if (msg != null) {
            Spacer(Modifier.height(6.dp))
            Text(msg!!, style = MaterialTheme.typography.bodySmall, color = c.muted)
        }
    }
}
