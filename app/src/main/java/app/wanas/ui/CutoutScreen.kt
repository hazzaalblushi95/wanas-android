package app.wanas.ui

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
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
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.wanas.data.Cutout
import app.wanas.data.ImageExport
import app.wanas.data.Segmenter
import app.wanas.data.Watermark
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * تفريغ صورة من خلفيتها — على الجهاز، من غير نت.
 * الأول موديل تقسيم (MediaPipe Selfie Segmentation) لأن خلفيات الصور الحقيقية مش سادة،
 * ولو الموديل مش متاح بيرجع لخوارزمية ألوان الحواف.
 */
@Composable
fun CutoutScreen(onBack: () -> Unit, handle: String? = null) {
    val c = LocalWanasColors.current
    val context = LocalContext.current
    var stampOn by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    var original by remember { mutableStateOf<Bitmap?>(null) }
    var cut by remember { mutableStateOf<Bitmap?>(null) }
    var busy by remember { mutableStateOf(false) }
    var note by remember { mutableStateOf("اختار صورة من المعرض") }
    var method by remember { mutableStateOf("") }

    val pick = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        busy = true
        cut = null
        method = ""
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
            note = "بنفصل الشخص عن الخلفية…"
            val result = withContext(Dispatchers.IO) {
                val mask = Segmenter.foregroundMask(context, bmp)
                if (mask != null) Cutout.applyMask(bmp, mask) to "model"
                else Cutout.removeBackground(bmp) to "pixel"
            }
            val (out, ratio) = result.first
            method = result.second
            cut = out
            busy = false
            note = when {
                ratio < 0.01f -> "الخلفية مش واضحة في الصورة دي — جرّب صورة فيها شخص"
                method == "model" -> "اتشال ${"%.0f".format(ratio * 100)}٪ من الصورة (الخلفية) — بموديل التقسيم"
                else -> "اتشال ${"%.0f".format(ratio * 100)}٪ من الصورة (الخلفية)"
            }
        }
    }

    androidx.compose.runtime.LaunchedEffect(Unit) {
        android.util.Log.i("WanasCutout", "stamp switch initial on=$stampOn")
    }
    Column(modifier = Modifier.fillMaxSize().semantics { contentDescription = "تفريغ صورة" }) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                Lang.t("common.back"),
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
                if (shown != null && cut != null) {
                    Checkerboard(
                        modifier = Modifier.fillMaxSize().padding(8.dp).clip(RoundedCornerShape(10.dp)),
                        light = c.surface2,
                        dark = c.surface,
                    )
                }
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
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(999.dp))
                    .background(c.surface2)
                    .clickable {
                        stampOn = !stampOn
                        android.util.Log.i("WanasCutout", "stamp switch on=$stampOn")
                    }
                    .padding(horizontal = 14.dp, vertical = 8.dp)
                    .semantics { contentDescription = "سويتش الختم" },
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text("حط الختم", style = MaterialTheme.typography.titleSmall, color = c.text)
                    Text(
                        "لوجو ونس" + (if (handle != null) " + @" + handle else ""),
                        style = MaterialTheme.typography.bodySmall,
                        color = c.muted,
                    )
                }
                Switch(
                    checked = stampOn,
                    onCheckedChange = {
                        stampOn = it
                        android.util.Log.i("WanasCutout", "stamp switch on=$it")
                    },
                    modifier = Modifier.semantics { contentDescription = "حط الختم" },
                )
            }

            Spacer(Modifier.height(14.dp))
            Row(Modifier.fillMaxWidth()) {
                Text(
                    "حفظ في الجهاز",
                    style = MaterialTheme.typography.titleSmall,
                    color = if (cut == null) c.muted else c.background,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .weight(1f)
                        .background(if (cut == null) c.surface2 else c.gold, RoundedCornerShape(999.dp))
                        .clickable(enabled = cut != null) {
                            val bmp = cut ?: return@clickable
                            val out = if (stampOn) Watermark.onImage(context, bmp, handle, null) else bmp
                            val uri = ImageExport.saveToGallery(context, out)
                            Toast.makeText(
                                context,
                                if (uri != null) "اتحفظت في معرض الصور" else "الحفظ فشل",
                                Toast.LENGTH_SHORT,
                            ).show()
                        }
                        .padding(vertical = 14.dp)
                        .semantics { contentDescription = "حفظ النتيجة" },
                )
                Spacer(Modifier.size(10.dp))
                Text(
                    "مشاركة",
                    style = MaterialTheme.typography.titleSmall,
                    color = if (cut == null) c.muted else c.text,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .weight(1f)
                        .background(c.surface2, RoundedCornerShape(999.dp))
                        .clickable(enabled = cut != null) {
                            val bmp = cut ?: return@clickable
                            val out = if (stampOn) Watermark.onImage(context, bmp, handle, null) else bmp
                            ImageExport.share(context, out)
                        }
                        .padding(vertical = 14.dp)
                        .semantics { contentDescription = "مشاركة النتيجة" },
                )
            }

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

/** رقعة شطرنجية ورا الصورة المفرّغة — علامة الشفافية المعروفة. */
@Composable
private fun Checkerboard(modifier: Modifier, light: androidx.compose.ui.graphics.Color, dark: androidx.compose.ui.graphics.Color, cell: Dp = 14.dp) {
    Canvas(modifier) {
        val s = cell.toPx()
        var y = 0f
        var row = 0
        while (y < size.height) {
            var x = 0f
            var col = 0
            while (x < size.width) {
                drawRect(
                    color = if ((row + col) % 2 == 0) light else dark,
                    topLeft = Offset(x, y),
                    size = Size(minOf(s, size.width - x), minOf(s, size.height - y)),
                )
                x += s
                col++
            }
            y += s
            row++
        }
    }
}
