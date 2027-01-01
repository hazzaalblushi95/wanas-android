package app.wanas.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import app.wanas.data.SupabaseClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject

/** درجات التنزيل — نفس `SCOPES` و`TYPES` في RN بالحرف. */
val DL_SCOPES = listOf("all" to "الجميع", "friends" to "الأصدقاء", "me" to "أنا بس")
val DL_TYPES = listOf(
    "image" to "\uD83D\uDDBC الصور",
    "video" to "\uD83C\uDFAC الفيديوهات",
    "file" to "\uD83D\uDCC4 الملفات",
    "voice" to "\uD83C\uDF99 الفويسات",
    "audio" to "\uD83C\uDFB5 المقاطع الصوتية",
)
const val DL_DEFAULT_KEY = "wanas.dlDefault"

/**
 * خصوصية التنزيل — المكافئ لـ`components/download-privacy.tsx` (القسم ١٧):
 * درجة عامة + استثناء لكل نوع + علامة مائية اختيارية + «اجعلها الافتراضي».
 */
@Composable
fun DownloadPrivacySheet(
    visible: Boolean,
    postId: String,
    onClose: () -> Unit,
    clientOverride: SupabaseClient? = null,
) {
    if (!visible) return
    val c = LocalWanasColors.current
    val context = LocalContext.current
    val client = remember { clientOverride ?: SupabaseClient(context) }
    val prefs = remember { context.getSharedPreferences("wanas_dl", android.content.Context.MODE_PRIVATE) }
    var music by remember { mutableStateOf(JSONObject()) }
    var asDefault by remember { mutableStateOf(prefs.contains(DL_DEFAULT_KEY)) }

    LaunchedEffect(postId) {
        val m = withContext(Dispatchers.IO) { client.postMusicJson(postId) } ?: JSONObject()
        music = m
        android.util.Log.i(
            "WanasDownloadPrivacy",
            "DL_PRIVACY_LOAD post=$postId dl=" + m.optString("dl") + " dlt=" + m.optJSONObject("dlt")?.length() + " wm=" + m.optInt("wm", 1),
        )
    }

    fun patch(p: JSONObject) {
        music = music.apply { p.keys().asSequence().forEach { k -> put(k, p.opt(k)) } }
        val post = postId
        Thread {
            client.patchPostMusic(post, p)
        }.start()
    }

    Dialog(onDismissRequest = onClose, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(androidx.compose.ui.graphics.Color(0x8C000000))
                .clickable { onClose() }
                .testTag("download-privacy"),
            contentAlignment = Alignment.BottomCenter,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp))
                    .background(c.background)
                    .padding(16.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    "مين يقدر ينزّل محتوى المنشور؟",
                    color = c.text,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    "ده تقييد جوه ونس (الزر بيتقفل لغيرك)، مش حماية كاملة من حد بيصوّر الشاشة.",
                    color = c.muted,
                    fontSize = 12.sp,
                )
                // الدرجة العامة
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    DL_SCOPES.forEach { (key, label) ->
                        DlChip(
                            label = label,
                            on = (music.optString("dl").ifEmpty { "all" }) == key,
                            tag = "dl-scope-" + key,
                        ) {
                            patch(JSONObject().put("dl", key))
                        }
                    }
                }
                Text("حسب نوع المحتوى (اختياري)", color = c.muted, fontSize = 12.sp)
                DL_TYPES.forEach { (type, label) ->
                    val cur = music.optJSONObject("dlt")?.optString(type)?.ifEmpty { null }
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(label, color = c.text, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            DlChip(label = "زي العام", on = cur == null, tag = "dl-type-" + type + "-inherit") {
                                val next = JSONObject()
                                music.optJSONObject("dlt")?.let { old ->
                                    old.keys().asSequence().forEach { k -> if (k != type) next.put(k, old.opt(k)) }
                                }
                                patch(JSONObject().put("dlt", next))
                            }
                            DL_SCOPES.forEach { (key, scopeLabel) ->
                                DlChip(label = scopeLabel, on = cur == key, tag = "dl-type-" + type + "-" + key) {
                                    val next = JSONObject()
                                    music.optJSONObject("dlt")?.let { old ->
                                        old.keys().asSequence().forEach { k -> next.put(k, old.opt(k)) }
                                    }
                                    next.put(type, key)
                                    patch(JSONObject().put("dlt", next))
                                }
                            }
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Switch(
                        checked = music.optInt("wm", 1) != 0,
                        onCheckedChange = { v -> patch(JSONObject().put("wm", if (v) 1 else 0)) },
                        colors = SwitchDefaults.colors(checkedTrackColor = c.gold),
                        modifier = Modifier.testTag("dl-watermark"),
                    )
                    Text("علامة مائية باسمي على الصور المنزّلة", color = c.text, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Switch(
                        checked = asDefault,
                        onCheckedChange = { v ->
                            asDefault = v
                            if (v) {
                                prefs.edit().putString(
                                    DL_DEFAULT_KEY,
                                    JSONObject()
                                        .put("dl", music.optString("dl").ifEmpty { "all" })
                                        .put("dlt", music.optJSONObject("dlt") ?: JSONObject())
                                        .put("wm", music.optInt("wm", 1))
                                        .toString(),
                                ).apply()
                            } else {
                                prefs.edit().remove(DL_DEFAULT_KEY).apply()
                            }
                            android.util.Log.i("WanasDownloadPrivacy", "DL_PRIVACY_DEFAULT on=" + v)
                        },
                        colors = SwitchDefaults.colors(checkedTrackColor = c.gold),
                        modifier = Modifier.testTag("dl-default"),
                    )
                    Text("اجعل الدرجة دي الافتراضي لمنشوراتي الجديدة", color = c.text, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun DlChip(label: String, on: Boolean, tag: String, onClick: () -> Unit) {
    val c = LocalWanasColors.current
    Box(
        modifier = Modifier
            .heightIn(min = 44.dp)
            .clip(RoundedCornerShape(999.dp))
            .background(if (on) c.gold else c.surface2)
            .clickable { onClick() }
            .padding(horizontal = 12.dp, vertical = 6.dp)
            .testTag(tag),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            label,
            color = if (on) c.background else c.text,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
        )
    }
}
