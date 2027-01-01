package app.wanas.ui

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import app.wanas.data.ImageCrop
import app.wanas.data.PickedMedia
import java.io.File
import java.io.FileOutputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * بند ٤٨ — محرّر قص وتموضع للصورة الشخصية والغلاف، المكافئ لـ`components/image-cropper.tsx`:
 * سحب لتحريك الصورة، قرصة لتكبير/تصغير، أزرار ± وتدوير ٩٠° وإعادة ضبط،
 * معاينة حيّة للشكل النهائي، والمخرج JPEG بعرض ١٠٨٠ (دايرة) أو ١٩٢٠ (غلاف) من غير تكبير فوق دقة الأصل.
 */
@Composable
fun ImageCropper(
    source: PickedMedia?,
    shape: String,
    onCancel: () -> Unit,
    onDone: (PickedMedia) -> Unit,
) {
    if (source == null) return
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var bitmap by remember(source.uri) { mutableStateOf<Bitmap?>(null) }
    LaunchedEffect(source.uri) {
        bitmap = withContext(Dispatchers.IO) {
            runCatching {
                context.contentResolver.openInputStream(Uri.parse(source.uri))?.use { BitmapFactory.decodeStream(it) }
            }.getOrNull()
        }
        if (bitmap == null) onCancel()
    }
    Dialog(onDismissRequest = onCancel, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        ImageCropperBody(
            bitmap = bitmap,
            shape = shape,
            onCancel = onCancel,
            onDone = { out ->
                scope.launch {
                    val saved = withContext(Dispatchers.IO) {
                        runCatching {
                            val dir = File(context.cacheDir, "crop").apply { mkdirs() }
                            val file = File(dir, "$shape-${System.currentTimeMillis()}.jpg")
                            FileOutputStream(file).use { out.compress(Bitmap.CompressFormat.JPEG, 100, it) }
                            PickedMedia(
                                uri = Uri.fromFile(file).toString(),
                                name = file.name,
                                mime = "image/jpeg",
                                size = file.length(),
                            )
                        }.getOrNull()
                    }
                    if (saved == null) onCancel() else onDone(saved)
                }
            },
        )
    }
}

/** جسم المحرّر لوحده — الاختبار بيدخله بصورة مصنوعة من غير منتقي ملفات. */
@Composable
fun ImageCropperBody(
    bitmap: Bitmap?,
    shape: String,
    onCancel: () -> Unit,
    onDone: (Bitmap) -> Unit,
    frameWidthDp: Float = if (shape == "circle") 320f else 360f,
) {
    val c = LocalWanasColors.current
    val density = LocalDensity.current.density
    val aspect = if (shape == "circle") 1f else 3f
    val frameW = frameWidthDp
    val frameH = frameW / aspect

    var img by remember(bitmap) { mutableStateOf(bitmap) }
    var scale by remember(img) {
        mutableStateOf(
            if (img == null) 1f else ImageCrop.minScale(frameW, frameH, img!!.width.toFloat(), img!!.height.toFloat()),
        )
    }
    var minScale by remember(img) {
        mutableStateOf(
            if (img == null) 1f else ImageCrop.minScale(frameW, frameH, img!!.width.toFloat(), img!!.height.toFloat()),
        )
    }
    var offset by remember(img) { mutableStateOf(ImageCrop.Offset(0f, 0f)) }

    fun apply(nextScale: Float, x: Float, y: Float) {
        val bmp = img ?: return
        val ns = nextScale.coerceIn(minScale, ImageCrop.maxScale(minScale))
        val clamped = ImageCrop.clamp(ns, x, y, bmp.width.toFloat(), bmp.height.toFloat(), frameW, frameH)
        scale = ns
        offset = clamped
    }

    Box(Modifier.fillMaxSize().background(Color.Black).testTag("image-cropper")) {
        Column(Modifier.fillMaxSize().padding(top = 44.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    "إلغاء",
                    color = Color.White,
                    fontSize = 16.sp,
                    modifier = Modifier
                        .clickable { onCancel() }
                        .testTag("crop-cancel")
                        .semantics { contentDescription = "إلغاء القص" },
                )
                Text(
                    if (shape == "circle") "اضبط صورتك الشخصية" else "اضبط صورة الغلاف",
                    color = Color.White,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                )
                val bmp = img
                if (bmp == null) {
                    CircularProgressIndicator(color = c.gold, modifier = Modifier.size(20.dp).testTag("crop-busy"))
                } else {
                    Text(
                        "تم",
                        color = c.gold,
                        fontSize = 16.sp,
                        modifier = Modifier
                            .clickable {
                                val rect = ImageCrop.cropRect(
                                    scale,
                                    offset.x,
                                    offset.y,
                                    bmp.width,
                                    bmp.height,
                                    frameW,
                                    frameH,
                                )
                                val outW = ImageCrop.outputWidth(rect.w, ImageCrop.targetFor(shape))
                                onDone(ImageCrop.crop(bmp, rect, outW))
                            }
                            .testTag("crop-done")
                            .semantics { contentDescription = "تم القص" },
                    )
                }
            }
            Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                val bmp = img
                if (bmp == null) {
                    CircularProgressIndicator(color = c.gold)
                } else {
                    Box(
                        modifier = Modifier
                            .width(frameW.dp)
                            .height(frameH.dp)
                            .pointerInput(bmp, frameW, frameH) {
                                detectTransformGestures { _, pan, zoom, _ ->
                                    apply(
                                        scale * zoom,
                                        offset.x + pan.x / density,
                                        offset.y + pan.y / density,
                                    )
                                }
                            }
                            .testTag("crop-stage"),
                        contentAlignment = Alignment.Center,
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(if (shape == "circle") CircleShape else RoundedCornerShape(14.dp)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Image(
                                bitmap = bmp.asImageBitmap(),
                                contentDescription = "الصورة بتتقص",
                                contentScale = ContentScale.FillBounds,
                                modifier = Modifier
                                    .size(
                                        (bmp.width * scale).dp,
                                        (bmp.height * scale).dp,
                                    )
                                    .offset(offset.x.dp, offset.y.dp),
                            )
                        }
                        Box(
                            Modifier
                                .fillMaxSize()
                                .clip(if (shape == "circle") CircleShape else RoundedCornerShape(14.dp))
                                .background(Color.Transparent),
                        )
                    }
                }
            }
            Text(
                "اسحب لتحريك الصورة · اقرص بصباعين للتكبير والتصغير",
                color = Color(0xA6FFFFFF),
                fontSize = 12.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
            )
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                CropButton("\u2212", "تصغير", "crop-zoom-out") { apply(scale / 1.15f, offset.x, offset.y) }
                Box(
                    Modifier
                        .weight(1f)
                        .height(4.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(Color(0x33FFFFFF)),
                ) {
                    val pct = ImageCrop.zoomPercent(scale, minScale)
                    val fill = (minOf(100f, ((pct - 100) / 700f) * 100f + 4f)).coerceIn(0f, 100f)
                    Box(
                        Modifier
                            .fillMaxWidth(fill / 100f)
                            .height(4.dp)
                            .background(c.gold)
                            .testTag("crop-zoom-fill"),
                    )
                }
                CropButton("+", "تكبير", "crop-zoom-in") { apply(scale * 1.15f, offset.x, offset.y) }
                CropButton("\u21BB", "تدوير", "crop-rotate") {
                    val bmp = img
                    if (bmp != null) {
                        val rotated = ImageCrop.rotate90(bmp)
                        img = rotated
                        minScale = ImageCrop.minScale(frameW, frameH, rotated.width.toFloat(), rotated.height.toFloat())
                        scale = minScale
                        offset = ImageCrop.Offset(0f, 0f)
                    }
                }
                CropButton("\u2921", "إعادة ضبط", "crop-reset") { apply(minScale, 0f, 0f) }
            }
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text("هيظهر كده:", color = Color(0xCCFFFFFF), fontSize = 13.sp, fontWeight = FontWeight.Bold)
                val pk = if (shape == "circle") 72f / frameW else 160f / frameW
                Box(
                    modifier = Modifier
                        .width((frameW * pk).dp)
                        .height((frameH * pk).dp)
                        .clip(if (shape == "circle") CircleShape else RoundedCornerShape(8.dp))
                        .background(Color(0xFF222222)),
                    contentAlignment = Alignment.Center,
                ) {
                    val bmp = img
                    if (bmp != null) {
                        Image(
                            bitmap = bmp.asImageBitmap(),
                            contentDescription = "معاينة الشكل النهائي",
                            contentScale = ContentScale.FillBounds,
                            modifier = Modifier
                                .size((bmp.width * scale * pk).dp, (bmp.height * scale * pk).dp)
                                .offset((offset.x * pk).dp, (offset.y * pk).dp),
                        )
                    }
                }
                Text(
                    ImageCrop.zoomPercent(scale, minScale).toString() + "%",
                    color = Color(0xCCFFFFFF),
                    fontSize = 12.sp,
                    modifier = Modifier.testTag("crop-zoom-pct"),
                )
            }
        }
    }
}

@Composable
private fun CropButton(glyph: String, desc: String, tag: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(44.dp)
            .clip(CircleShape)
            .background(Color(0x24FFFFFF))
            .clickable { onClick() }
            .testTag(tag)
            .semantics { contentDescription = desc },
        contentAlignment = Alignment.Center,
    ) {
        Text(glyph, color = Color.White, fontSize = 18.sp)
    }
}

/** مقاس الإطار اللي RN بيحسبه من عرض الشاشة — بيتحسب بره عشان الاختبار يشوفه. */
fun cropperFrameWidth(screenWidthDp: Float, shape: String): Float =
    if (shape == "circle") minOf(screenWidthDp - 48f, 320f) else screenWidthDp - 24f

/** نسبة إطار المعاينة زي RN (دايرة ٧٢ من عرض الإطار، غلاف ١٦٠). */
fun cropperPreviewScale(frameWidth: Float, shape: String): Float =
    if (shape == "circle") 72f / frameWidth else 160f / frameWidth

/** مقاس المعاينة الحقيقي بالبكسل — للاختبار. */
fun cropperPreviewSize(frameWidth: Float, shape: String): Size {
    val aspect = if (shape == "circle") 1f else 3f
    val k = cropperPreviewScale(frameWidth, shape)
    return Size(frameWidth * k, (frameWidth / aspect) * k)
}
