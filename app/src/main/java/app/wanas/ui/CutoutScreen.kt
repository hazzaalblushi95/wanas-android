package app.wanas.ui

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.wanas.data.Cutout
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** تفريغ صورة من خلفيتها — على الجهاز، من غير نت. */
@Composable
fun CutoutScreen(onBack: () -> Unit) {
    val c = LocalWanasColors.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var original by remember { mutableStateOf<Bitmap?>(null) }
    var cut by remember { mutableStateOf<Bitmap?>(null) }
    var busy by remember { mutableStateOf(false) }
    var note by remember { mutableStateOf("اختار صورة من المعرض") }

    val pick = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        busy = true
        note = "بنجهّز الصورة…"
        scope.launch {
            val bmp = withContext(Dispatchers.IO) {
                context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it) }
            }
            if (bmp == null) {
                busy = false
                note = "مقدرناش نقرا الصورة"
                return@launch
            }
            original = bmp
            val (out, ratio) = withContext(Dispatchers.IO) { Cutout.removeBackground(bmp) }
            cut = out
            busy = false
            note = if (ratio < 0.01f) {
                "الخلفية مش واضحة في الصورة دي — جرّب صورة بخلفية سادة"
            } else {
                "اتشال ${"%.0f".format(ratio * 100)}٪ من الصورة (الخلفية)"
            }
        }
    }

    Column(modifier = Modifier.fillMaxSize().semantics { contentDescription = "تفريغ صورة" }) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                "رجوع",
                style = MaterialTheme.typography.bodySmall,
                color = c.goldText,
                modifier = Modifier
                    .background(c.surface2, RoundedCornerShape(999.dp))
                    .clickable { onBack() }
                    .padding(horizontal = 10.dp, vertical = 6.dp)
                    .semantics { contentDescription = "رجوع من التفريغ" },
            )
            Spacer(Modifier.size(10.dp))
            Text("تفريغ صورة", style = MaterialTheme.typography.titleMedium, color = c.text)
        }
        Box(Modifier.fillMaxWidth().height(0.5.dp).background(c.border))

        Column(
            modifier = Modifier.fillMaxSize().padding(18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(340.dp)
                    .background(c.surface2, RoundedCornerShape(16.dp)),
                contentAlignment = Alignment.Center,
            ) {
                val shown = cut ?: original
                if (shown != null) {
                    Image(
                        bitmap = shown.asImageBitmap(),
                        contentDescription = if (cut != null) "الصورة بعد التفريغ" else "الصورة الأصلية",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxSize().padding(8.dp),
                    )
                } else {
                    Text("\uD83D\uDDBC", fontSize = 34.sp)
                }
            }
            Spacer(Modifier.height(10.dp))
            Text(note, style = MaterialTheme.typography.bodySmall, color = c.muted, textAlign = TextAlign.Center)
            Spacer(Modifier.height(14.dp))
            Text(
                if (busy) "…" else "اختار صورة",
                style = MaterialTheme.typography.titleSmall,
                color = c.background,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .background(c.gold, RoundedCornerShape(999.dp))
                    .clickable(enabled = !busy) {
                        pick.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    }
                    .padding(vertical = 14.dp)
                    .semantics { contentDescription = "اختار صورة للتفريغ" },
            )
        }
    }
}
