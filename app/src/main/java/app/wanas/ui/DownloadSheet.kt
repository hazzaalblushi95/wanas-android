package app.wanas.ui

import android.content.Context
import android.graphics.BitmapFactory
import android.util.Log
import androidx.compose.foundation.background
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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import app.wanas.data.FeedPost
import app.wanas.data.ImageExport
import app.wanas.data.Watermark
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File

private const val WM_TAG = "WanasWatermark"

private fun wmPrefs(ctx: Context) = ctx.getSharedPreferences("wanas_watermark", Context.MODE_PRIVATE)

/**
 * شيت التنزيل: الختم فيه لوجو ونس + @حساب صاحب المنشور، وينفع المستخدم يكتب سطر عليه.
 * بيشتغل على الصور والفيديو بنفس الشكل، والناتج بيروح للمعرض مباشرة.
 */
@Composable
fun DownloadSheet(post: FeedPost, onClose: () -> Unit) {
    val c = LocalWanasColors.current
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var text by remember { mutableStateOf(wmPrefs(ctx).getString("text", "").orEmpty()) }
    var busy by remember { mutableStateOf(false) }
    var note by remember { mutableStateOf<String?>(null) }
    val handle = post.authorUsername

    Dialog(onDismissRequest = { if (!busy) onClose() }) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(c.background, RoundedCornerShape(20.dp))
                .padding(16.dp)
                .semantics { contentDescription = "شيت التنزيل" },
        ) {
            Text("تنزيل المنشور", style = MaterialTheme.typography.titleMedium, color = c.text)
            Spacer(Modifier.height(4.dp))
            Text(
                "الختم: لوجو ونس" + (if (handle != null) " + @" + handle else ""),
                style = MaterialTheme.typography.bodySmall,
                color = c.muted,
            )
            Spacer(Modifier.height(12.dp))
            Text("نص على الختم (اختياري)", style = MaterialTheme.typography.bodySmall, color = c.muted)
            Spacer(Modifier.height(4.dp))
            BasicTextField(
                value = text,
                onValueChange = { text = it },
                singleLine = true,
                textStyle = MaterialTheme.typography.bodyMedium.copy(color = c.text),
                cursorBrush = SolidColor(c.gold),
                modifier = Modifier
                    .fillMaxWidth()
                    .background(c.surface2, RoundedCornerShape(12.dp))
                    .padding(12.dp)
                    .semantics { contentDescription = "نص الختم" },
            )
            note?.let {
                Spacer(Modifier.height(10.dp))
                Text(it, style = MaterialTheme.typography.bodySmall, color = c.goldText)
            }
            Spacer(Modifier.height(14.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = if (busy) "…" else "تنزيل",
                    style = MaterialTheme.typography.titleSmall,
                    color = c.background,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .weight(1f)
                        .background(c.gold, RoundedCornerShape(999.dp))
                        .clickable(enabled = !busy) {
                            wmPrefs(ctx).edit().putString("text", text).apply()
                            busy = true
                            note = null
                            val custom = text.trim()
                            scope.launch {
                                runDownload(ctx, post, custom, handle, onNote = { note = it }, onDone = { busy = false })
                            }
                        }
                        .padding(vertical = 13.dp)
                        .semantics { contentDescription = "تنزيل بختم" },
                )
                Text(
                    text = "إلغاء",
                    style = MaterialTheme.typography.titleSmall,
                    color = c.text,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .weight(1f)
                        .background(c.surface2, RoundedCornerShape(999.dp))
                        .clickable(enabled = !busy) { onClose() }
                        .padding(vertical = 13.dp)
                        .semantics { contentDescription = "إلغاء التنزيل" },
                )
            }
        }
    }
}

private suspend fun runDownload(
    ctx: Context,
    post: FeedPost,
    custom: String,
    handle: String?,
    onNote: (String) -> Unit,
    onDone: () -> Unit,
) {
    val url = post.mediaUrl
    if (url.isNullOrBlank()) {
        Log.w(WM_TAG, "dl ok=false reason=no_media post=${post.id}")
        onNote("مفيش ميديا في المنشور")
        onDone()
        return
    }
    val client = OkHttpClient()
    try {
        if (post.mediaType == "video") {
            onNote("بننزّل الفيديو…")
            val input = File(ctx.cacheDir, "wm-in.mp4")
            withContext(Dispatchers.IO) {
                client.newCall(Request.Builder().url(url).build()).execute().use { r ->
                    val body = r.body
                    if (body == null) throw IllegalStateException("رد فاضي من السيرفر")
                    body.byteStream().use { s -> input.outputStream().use { s.copyTo(it) } }
                }
            }
            Log.i(WM_TAG, "dl vid ok=true bytes=${input.length()}")
            val out = File(ctx.cacheDir, "wm-out.mp4")
            withContext(Dispatchers.Main) {
                Watermark.watermarkVideo(ctx, input, out, handle, custom) { ok, err ->
                    if (ok) {
                        val uri = ImageExport.saveVideoToGallery(ctx, out)
                        onNote(if (uri != null) "الفيديو اتحفظ في المعرض بالختم" else "الحفظ فشل")
                    } else {
                        onNote("الختم فشل: " + (err ?: ""))
                    }
                    onDone()
                }
            }
            return
        }
        onNote("بننزّل الصورة…")
        val bytes = withContext(Dispatchers.IO) {
            client.newCall(Request.Builder().url(url).build()).execute().use { r -> r.body?.bytes() }
        }
        val src = bytes?.let { BitmapFactory.decodeByteArray(it, 0, it.size) }
        if (src == null) {
            Log.w(WM_TAG, "dl img ok=false reason=decode")
            onNote("الصورة مش اتقرأت")
            onDone()
            return
        }
        val stamped = Watermark.onImage(ctx, src, handle, custom)
        val uri = ImageExport.saveToGallery(ctx, stamped, "wanas-post")
        Log.i(WM_TAG, "img save ok=${uri != null} uri=$uri")
        onNote(if (uri != null) "الصورة اتحفظت في المعرض بالختم" else "الحفظ فشل")
        onDone()
    } catch (t: Throwable) {
        Log.w(WM_TAG, "dl fail ${t.javaClass.simpleName}: ${t.message}")
        onNote("فشل: " + (t.message ?: t.javaClass.simpleName))
        onDone()
    }
}
