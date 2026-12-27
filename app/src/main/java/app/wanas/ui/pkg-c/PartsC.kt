package app.wanas.ui.pkg_c

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import app.wanas.ui.LocalWanasColors

/**
 * قطع واجهة مشتركة بين شاشات الحزمة ج (الدخول والإعدادات والدين).
 * نفس أسلوب شاشات ونس الموجودة: خلفية سودا، ذهبي، كايرو، زوايا ٢٤.
 */

@Composable
internal fun CBackHeader(title: String, subtitle: String? = null, onBack: () -> Unit) {
    val c = LocalWanasColors.current
    Column(Modifier.fillMaxWidth().background(c.background)) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                StringsC.t("back"),
                style = MaterialTheme.typography.bodySmall,
                color = c.goldText,
                modifier = Modifier
                    .background(c.surface2, RoundedCornerShape(999.dp))
                    .clickable { onBack() }
                    .padding(horizontal = 10.dp, vertical = 6.dp)
                    .semantics { contentDescription = "رجوع من $title" },
            )
            Spacer(Modifier.width(10.dp))
            Column {
                Text(title, style = MaterialTheme.typography.titleMedium, color = c.text)
                if (subtitle != null) {
                    Text(subtitle, style = MaterialTheme.typography.bodySmall, color = c.muted)
                }
            }
        }
        Spacer(Modifier.fillMaxWidth().height(0.5.dp).background(c.border))
    }
}

@Composable
internal fun CField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    keyboardType: KeyboardType = KeyboardType.Text,
    isPassword: Boolean = false,
    ltr: Boolean = true,
    enabled: Boolean = true,
) {
    val c = LocalWanasColors.current
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label, style = MaterialTheme.typography.bodySmall, color = c.muted) },
        singleLine = true,
        enabled = enabled,
        shape = RoundedCornerShape(16.dp),
        textStyle = MaterialTheme.typography.bodyLarge.let {
            if (ltr) it.copy(textDirection = TextDirection.Ltr) else it
        },
        visualTransformation = if (isPassword) PasswordVisualTransformation() else VisualTransformation.None,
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
        modifier = Modifier.fillMaxWidth().semantics { contentDescription = label },
    )
}

@Composable
internal fun CButton(label: String, enabled: Boolean = true, desc: String = label, onClick: () -> Unit) {
    val c = LocalWanasColors.current
    Text(
        label,
        style = MaterialTheme.typography.labelLarge,
        color = if (enabled) c.background else c.muted,
        modifier = Modifier
            .fillMaxWidth()
            .background(if (enabled) c.gold else c.surface2, RoundedCornerShape(999.dp))
            .clickable(enabled = enabled) { onClick() }
            .padding(vertical = 14.dp)
            .semantics { contentDescription = desc },
    )
}

@Composable
internal fun CInlineButton(label: String, gold: Boolean = false, enabled: Boolean = true, desc: String = label, onClick: () -> Unit) {
    val c = LocalWanasColors.current
    Text(
        label,
        style = MaterialTheme.typography.labelLarge,
        color = if (!enabled) c.muted else if (gold) c.background else c.text,
        modifier = Modifier
            .background(if (!enabled) c.surface2 else if (gold) c.gold else c.surface2, RoundedCornerShape(999.dp))
            .clickable(enabled = enabled) { onClick() }
            .padding(horizontal = 14.dp, vertical = 8.dp)
            .semantics { contentDescription = desc },
    )
}

@Composable
internal fun CNote(text: String, error: Boolean = false) {
    val c = LocalWanasColors.current
    Text(
        text,
        style = MaterialTheme.typography.bodySmall,
        color = if (error) c.red else c.muted,
        modifier = Modifier
            .fillMaxWidth()
            .background(if (error) c.surface else c.surface, RoundedCornerShape(14.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp),
    )
}

@Composable
internal fun CCard(content: @Composable () -> Unit) {
    val c = LocalWanasColors.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(c.surface2, RoundedCornerShape(20.dp))
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        content()
    }
}
