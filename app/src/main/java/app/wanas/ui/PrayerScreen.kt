package app.wanas.ui

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import app.wanas.data.PrayerTimesCalc
import java.util.Calendar

private fun prayerPrefs(ctx: Context) = ctx.getSharedPreferences("wanas_prayer", Context.MODE_PRIVATE)

/** مواقيت الصلاة — حساب على الجهاز (الهيئة المصرية افتراضيًا) + التاريخ الهجري. */
@Composable
fun PrayerScreen(onBack: () -> Unit) {
    val c = LocalWanasColors.current
    val ctx = LocalContext.current
    val prefs = remember { prayerPrefs(ctx) }
    var cityIndex by remember { mutableStateOf(prefs.getInt("city", 0)) }
    var methodIndex by remember { mutableStateOf(prefs.getInt("method", 0)) }
    val city = PrayerTimesCalc.CITIES[cityIndex.coerceIn(0, PrayerTimesCalc.CITIES.size - 1)]
    val method = PrayerTimesCalc.METHODS[methodIndex.coerceIn(0, PrayerTimesCalc.METHODS.size - 1)]

    val cal = remember { Calendar.getInstance() }
    val times = remember(cityIndex, methodIndex) {
        PrayerTimesCalc.times(
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH) + 1,
            cal.get(Calendar.DAY_OF_MONTH),
            city,
            method,
        )
    }
    val hijri = remember(cityIndex) {
        PrayerTimesCalc.hijri(
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH) + 1,
            cal.get(Calendar.DAY_OF_MONTH),
        )
    }

    LaunchedEffect(cityIndex, methodIndex) {
        val (ok, detail) = PrayerTimesCalc.selfTest()
        android.util.Log.i("WanasPrayer", "selftest ok=$ok $detail")
        android.util.Log.i(
            "WanasPrayer",
            "city=${city.name} method=${method.key} hijri=${hijri.third} " +
                PrayerTimesCalc.PRAYER_KEYS.joinToString(" ") { k ->
                    "$k=" + PrayerTimesCalc.format(times[k] ?: 0.0)
                },
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
            .semantics { contentDescription = "شاشة مواقيت الصلاة" },
    ) {
        Text(
            Lang.t("common.back"),
            style = MaterialTheme.typography.labelLarge,
            color = c.goldText,
            modifier = Modifier
                .clickable { onBack() }
                .padding(vertical = 6.dp)
                .semantics { contentDescription = "رجوع من الصلاة" },
        )
        Spacer(Modifier.height(8.dp))
        Text("مواقيت الصلاة", style = MaterialTheme.typography.titleMedium, color = c.text)
        Spacer(Modifier.height(4.dp))
        Text(hijri.third, style = MaterialTheme.typography.bodyMedium, color = c.goldText)
        Spacer(Modifier.height(4.dp))
        Text(
            "${city.name} · ${method.label}",
            style = MaterialTheme.typography.bodySmall,
            color = c.muted,
        )
        Spacer(Modifier.height(12.dp))
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            PrayerTimesCalc.CITIES.take(4).forEachIndexed { i, ct ->
                Text(
                    ct.name,
                    maxLines = 1,
                    softWrap = false,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (cityIndex == i) c.background else c.text,
                    modifier = Modifier
                        .background(if (cityIndex == i) c.gold else c.surface2, RoundedCornerShape(999.dp))
                        .clickable {
                            cityIndex = i
                            prefs.edit().putInt("city", i).apply()
                        }
                        .padding(horizontal = 12.dp, vertical = 7.dp)
                        .semantics { contentDescription = "مدينة ${ct.name}" },
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            PrayerTimesCalc.METHODS.take(3).forEachIndexed { i, m ->
                Text(
                    m.label,
                    maxLines = 1,
                    softWrap = false,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (methodIndex == i) c.background else c.text,
                    modifier = Modifier
                        .background(if (methodIndex == i) c.gold else c.surface2, RoundedCornerShape(999.dp))
                        .clickable {
                            methodIndex = i
                            prefs.edit().putInt("method", i).apply()
                        }
                        .padding(horizontal = 12.dp, vertical = 7.dp)
                        .semantics { contentDescription = "طريقة ${m.label}" },
                )
            }
        }
        Spacer(Modifier.height(14.dp))
        PrayerTimesCalc.PRAYER_KEYS.forEach { key ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp)
                    .background(c.surface, RoundedCornerShape(14.dp))
                    .padding(14.dp)
                    .semantics { contentDescription = "وقت ${PrayerTimesCalc.PRAYER_LABELS[key]}" },
                verticalAlignment = Alignment.CenterVertically,
            ) {
                // بند ٧٩: أيقونة الوقت بالرسمة المميزة قبل الاسم
                PrayerIcon(name = key, size = 20)
                Spacer(Modifier.width(10.dp))
                Text(
                    PrayerTimesCalc.PRAYER_LABELS[key] ?: key,
                    style = MaterialTheme.typography.bodyMedium,
                    color = c.text,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    PrayerTimesCalc.format(times[key] ?: 0.0),
                    style = MaterialTheme.typography.titleSmall,
                    color = c.goldText,
                )
            }
        }
        Spacer(Modifier.height(14.dp))
        Text(
            "الحساب على الجهاز، من غير نت ولا خدمة خارجية.",
            style = MaterialTheme.typography.bodySmall,
            color = c.muted,
        )
        Spacer(Modifier.height(24.dp))
    }
}
