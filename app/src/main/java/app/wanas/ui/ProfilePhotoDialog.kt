package app.wanas.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import app.wanas.data.ProfilePhotoActions

/**
 * بند ٨١ — نافذة صورة الملف بعد القص: عنوان، «انشر كمنشور»، عنوان المنشور، و«اخفيه من ملفي».
 * نفس `profile.tsx` في RN: الاتنين الأولانيين دايمًا موجودين، والباقي بيبان مع المنشور بس.
 */
@Composable
fun ProfilePhotoDialog(
    kind: String,
    saving: Boolean,
    asPost: Boolean,
    hideOnProfile: Boolean,
    caption: String,
    error: String? = null,
    onAsPost: (Boolean) -> Unit = {},
    onHide: (Boolean) -> Unit = {},
    onCaption: (String) -> Unit = {},
    onConfirm: () -> Unit = {},
    onCancel: () -> Unit = {},
) {
    val c = LocalWanasColors.current
    val k = ProfilePhotoActions.kindOf(kind)
    Dialog(onDismissRequest = { if (ProfilePhotoActions.confirmEnabled(saving)) onCancel() }) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(c.background, RoundedCornerShape(18.dp))
                .padding(18.dp)
                .testTag("photo-dialog")
                .semantics { contentDescription = ProfilePhotoActions.title(k) },
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                ProfilePhotoActions.title(k),
                style = MaterialTheme.typography.titleMedium,
                color = c.text,
                modifier = Modifier.testTag("photo-title"),
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    ProfilePhotoActions.asPostLabel(),
                    style = MaterialTheme.typography.bodyMedium,
                    color = c.text,
                )
                Switch(
                    checked = asPost,
                    onCheckedChange = { onAsPost(it) },
                    modifier = Modifier
                        .testTag("photo-aspost")
                        .semantics { contentDescription = ProfilePhotoActions.asPostLabel() },
                )
            }
            if (ProfilePhotoActions.hideRowVisible(asPost)) {
                Column(Modifier.fillMaxWidth().testTag("photo-post-block")) {
                    BasicTextField(
                        value = caption,
                        onValueChange = { onCaption(ProfilePhotoActions.clampCaption(it)) },
                        singleLine = true,
                        textStyle = MaterialTheme.typography.bodyMedium.copy(color = c.text),
                        cursorBrush = SolidColor(c.gold),
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(c.surface, RoundedCornerShape(12.dp))
                            .border(1.dp, c.border, RoundedCornerShape(12.dp))
                            .padding(10.dp)
                            .testTag("photo-caption")
                            .semantics { contentDescription = ProfilePhotoActions.captionHint(k) },
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth().testTag("photo-hide"),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            ProfilePhotoActions.hideLabel(),
                            style = MaterialTheme.typography.bodyMedium,
                            color = c.text,
                            fontSize = 13.sp,
                        )
                        Switch(
                            checked = hideOnProfile,
                            onCheckedChange = { onHide(it) },
                            modifier = Modifier
                                .testTag("photo-hide-switch")
                                .semantics { contentDescription = ProfilePhotoActions.hideLabel() },
                        )
                    }
                }
            }
            if (error != null) {
                Text(
                    error,
                    style = MaterialTheme.typography.bodySmall,
                    color = c.red,
                    modifier = Modifier.fillMaxWidth().testTag("photo-error"),
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    ProfilePhotoActions.confirmLabel(),
                    style = MaterialTheme.typography.titleSmall,
                    color = c.background,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .weight(1f)
                        .background(c.gold, RoundedCornerShape(12.dp))
                        .clickable { if (ProfilePhotoActions.confirmEnabled(saving)) onConfirm() }
                        .padding(vertical = 12.dp)
                        .testTag("photo-confirm")
                        .semantics { contentDescription = ProfilePhotoActions.confirmLabel() },
                )
                Text(
                    ProfilePhotoActions.cancelLabel(),
                    style = MaterialTheme.typography.titleSmall,
                    color = c.text,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .weight(1f)
                        .background(c.surface, RoundedCornerShape(12.dp))
                        .border(1.dp, c.border, RoundedCornerShape(12.dp))
                        .clickable { if (ProfilePhotoActions.confirmEnabled(saving)) onCancel() }
                        .padding(vertical = 12.dp)
                        .testTag("photo-cancel")
                        .semantics { contentDescription = ProfilePhotoActions.cancelLabel() },
                )
            }
        }
    }
}
