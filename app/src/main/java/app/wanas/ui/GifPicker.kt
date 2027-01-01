package app.wanas.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import app.wanas.data.Gif
import app.wanas.data.Gifs
import coil.compose.AsyncImage
import kotlinx.coroutines.delay
import okhttp3.OkHttpClient

/** البحث في Giphy بياخد كلمة وبيرجّع صفحة — في الاختبار بنحقن نسخة مزيّفة بدل الشبكة. */
typealias GifFetcher = suspend (String) -> Gifs.Page

/**
 * منتقي GIF — المكافئ لـ`components/gif-picker.tsx`:
 * سِت سفلي ٧٢٪، عنوان «GIF» وزرار إغلاق، بحث بيهدّي ٣٥٠ مللي، شبكة ٣ أعمدة،
 * وحالة انتظار/خطأ/«مفيش نتائج»، وسطر «GIFs powered by GIPHY»، والضغط بياخد الرابط ويقفل.
 */
@Composable
fun GifPicker(
    visible: Boolean,
    onClose: () -> Unit,
    onPick: (String) -> Unit,
    fetcher: GifFetcher? = null,
) {
    if (!visible) return
    Dialog(onDismissRequest = onClose, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0x99000000))
                .testTag("gif-picker"),
            contentAlignment = Alignment.BottomCenter,
        ) {
            GifPickerBody(onClose = onClose, onPick = onPick, fetcher = fetcher)
        }
    }
}

/** جسم السِت لوحده عشان الاختبار يقدر يلمسه من غير الـDialog. */
@Composable
fun GifPickerBody(
    onClose: () -> Unit,
    onPick: (String) -> Unit,
    fetcher: GifFetcher? = null,
    debounceMs: Long = 350,
    sheetHeightFraction: Float = 0.72f,
) {
    val c = LocalWanasColors.current
    val client = remember { OkHttpClient() }
    // عشان لامدا البحث تتغيّر من غير ما الـeffect يعيد نفسه في لوب
    val fetch by rememberUpdatedState(fetcher)
    var query by remember { mutableStateOf("") }
    var loading by remember { mutableStateOf(true) }
    var gifs by remember { mutableStateOf<List<Gif>>(emptyList()) }
    var error by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(query) {
        loading = true
        if (debounceMs > 0) delay(debounceMs)
        val result = fetch?.invoke(query) ?: Gifs.fetch(client, query)
        gifs = result.gifs
        error = result.error
        loading = false
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .fillMaxSize(sheetHeightFraction)
            .clip(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
            .background(c.background)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(c.surface2)
                    .clickable { onClose() }
                    .testTag("gif-close"),
                contentAlignment = Alignment.Center,
            ) {
                Text("\u2715", fontSize = 16.sp, color = c.text)
            }
            Text("GIF", color = c.text, fontSize = 16.sp, fontWeight = FontWeight.Bold)
            Box(Modifier.size(44.dp))
        }
        BasicTextField(
            value = query,
            onValueChange = { query = it },
            singleLine = true,
            textStyle = androidx.compose.ui.text.TextStyle(color = c.text, fontSize = 13.sp),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 44.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(c.surface2)
                .padding(horizontal = 14.dp, vertical = 12.dp)
                .testTag("gif-search"),
            decorationBox = { inner ->
                if (query.isEmpty()) {
                    Text("دوّر على GIF…", color = c.muted, fontSize = 13.sp)
                }
                inner()
            },
        )
        if (loading) {
            Box(Modifier.fillMaxWidth().padding(top = 12.dp), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(
                    color = c.goldText,
                    modifier = Modifier.size(28.dp).testTag("gif-loading"),
                )
            }
        }
        val err = error
        if (!loading && err != null) {
            Text(
                err,
                color = c.muted,
                fontSize = 12.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().testTag("gif-error"),
            )
        }
        if (!loading && err == null && gifs.isEmpty()) {
            Text(
                Gifs.EMPTY,
                color = c.muted,
                fontSize = 12.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().testTag("gif-empty"),
            )
        }
        LazyVerticalGrid(
            columns = GridCells.Fixed(3),
            modifier = Modifier.fillMaxWidth().weight(1f).testTag("gif-grid"),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            items(gifs, key = { it.id.ifEmpty { it.url } }) { g ->
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .background(c.surface2)
                        .clickable {
                            onPick(g.url)
                            onClose()
                        }
                        .testTag("gif-cell"),
                ) {
                    AsyncImage(
                        model = g.preview,
                        contentDescription = g.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }
        }
        Text(
            "GIFs powered by GIPHY",
            color = c.muted,
            fontSize = 10.sp,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

/** نفس الـpadding السفلي بتاع RN (safe-area + ٨) — بيتحسب بره عشان الاختبار يشوفه. */
fun gifSheetBottomPadding(insetBottomDp: Int): Int = maxOf(16, insetBottomDp + 8)
