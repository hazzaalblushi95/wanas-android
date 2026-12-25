package app.wanas.ui

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import app.wanas.data.PrayerTimesCalc
import java.util.Calendar

private fun ramadanPrefs(ctx: Context) = ctx.getSharedPreferences("wanas_tasbih", Context.MODE_PRIVATE)

/** شاشة رمضان — التاريخ الهجري، الإفطار والسحور، وسبحة، ومداخل الأذكار والحديث. */
@Composable
fun RamadanScreen(onBack: () -> Unit, onOpenAdhkar: () -> Unit, onOpenHadith: () -> Unit) {
    val c = LocalWanasColors.current
    val ctx = LocalContext.current
    val prefs = remember { ramadanPrefs(ctx) }
    var count by remember { mutableStateOf(prefs.getInt("count", 0)) }
    var rounds by remember { mutableStateOf(prefs.getInt("rounds", 0)) }

    val cal = remember { Calendar.getInstance() }
    val city = PrayerTimesCalc.CITIES.first()
    val method = PrayerTimesCalc.METHODS.first()
    val times = remember {
        PrayerTimesCalc.times(
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH) + 1,
            cal.get(Calendar.DAY_OF_MONTH),
            city,
            method,
        )
    }
    val hijri = remember {
        PrayerTimesCalc.hijri(
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH) + 1,
            cal.get(Calendar.DAY_OF_MONTH),
        )
    }

    LaunchedEffect(Unit) {
        android.util.Log.i(
            "WanasRamadan",
            "hijri=" + hijri.third + " month=" + hijri.second +
                " iftar=" + PrayerTimesCalc.format(times["maghrib"] ?: 0.0) +
                " suhoor=" + PrayerTimesCalc.format(times["fajr"] ?: 0.0),
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
            .semantics { contentDescription = "شاشة رمضان" },
    ) {
        Text(
            Lang.t("common.back"),
            style = MaterialTheme.typography.labelLarge,
            color = c.goldText,
            modifier = Modifier
                .clickable { onBack() }
                .padding(vertical = 6.dp)
                .semantics { contentDescription = "رجوع من رمضان" },
        )
        Spacer(Modifier.height(8.dp))
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(c.goldSoft, RoundedCornerShape(20.dp))
                .padding(16.dp),
        ) {
            Text("رمضان كريم", style = MaterialTheme.typography.titleMedium, color = c.text)
            Spacer(Modifier.height(4.dp))
            Text(hijri.third, style = MaterialTheme.typography.bodyMedium, color = c.goldText)
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(18.dp)) {
                Column {
                    Text("السحور", style = MaterialTheme.typography.bodySmall, color = c.muted)
                    Text(
                        PrayerTimesCalc.format(times["fajr"] ?: 0.0),
                        style = MaterialTheme.typography.titleSmall,
                        color = c.text,
                    )
                }
                Column {
                    Text("الإفطار", style = MaterialTheme.typography.bodySmall, color = c.muted)
                    Text(
                        PrayerTimesCalc.format(times["maghrib"] ?: 0.0),
                        style = MaterialTheme.typography.titleSmall,
                        color = c.text,
                    )
                }
                Column {
                    Text("المدينة", style = MaterialTheme.typography.bodySmall, color = c.muted)
                    Text(city.name, style = MaterialTheme.typography.titleSmall, color = c.text)
                }
            }
        }
        Spacer(Modifier.height(16.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                "الأذكار والرقية",
                style = MaterialTheme.typography.titleSmall,
                color = c.background,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .weight(1f)
                    .background(c.gold, RoundedCornerShape(999.dp))
                    .clickable { onOpenAdhkar() }
                    .padding(vertical = 13.dp)
                    .semantics { contentDescription = "أذكار رمضان" },
            )
            Text(
                "الحديث الشريف",
                style = MaterialTheme.typography.titleSmall,
                color = c.text,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .weight(1f)
                    .background(c.surface2, RoundedCornerShape(999.dp))
                    .clickable { onOpenHadith() }
                    .padding(vertical = 13.dp)
                    .semantics { contentDescription = "حديث رمضان" },
            )
        }
        Spacer(Modifier.height(16.dp))
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(c.surface, RoundedCornerShape(20.dp))
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text("السبحة", style = MaterialTheme.typography.titleSmall, color = c.text)
            Spacer(Modifier.height(10.dp))
            Box(
                modifier = Modifier
                    .background(c.background, CircleShape)
                    .clickable {
                        count += 1
                        if (count >= 33) {
                            count = 0
                            rounds += 1
                        }
                        prefs.edit().putInt("count", count).putInt("rounds", rounds).apply()
                        android.util.Log.i("WanasRamadan", "tasbih count=" + count + " rounds=" + rounds)
                    }
                    .padding(horizontal = 44.dp, vertical = 44.dp)
                    .semantics { contentDescription = "سبحة رمضان" },
                contentAlignment = Alignment.Center,
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("$count", style = MaterialTheme.typography.titleLarge, color = c.goldText)
                    Text("/ 33", style = MaterialTheme.typography.bodySmall, color = c.muted)
                }
            }
            Spacer(Modifier.height(8.dp))
            Text("دورات: $rounds", style = MaterialTheme.typography.bodySmall, color = c.muted)
        }
        Spacer(Modifier.height(24.dp))
    }
}
