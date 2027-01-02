package app.wanas

import android.util.Log
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import app.wanas.data.PrayerIcons
import app.wanas.ui.PrayerIcon
import app.wanas.ui.WanasDirection
import app.wanas.ui.WanasTheme
import app.wanas.ui.icons.WanasIcons
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Rule
import org.junit.Test

/** بند ٧٩ — أيقونات مواقيت الصلاة: الخريطة، الاحتياطي، والرسم على الشاشة. */
class PrayerIconTest {

    @get:Rule
    val rule = createComposeRule()

    private val tag = "WanasPrayerIcon"

    @Test
    fun everyPrayerHasItsOwnArtwork() {
        val fajr = PrayerIcons.artName("prayer-fajr")
        val dhuhr = PrayerIcons.artName("prayer-dhuhr")
        val asr = PrayerIcons.artName("prayer-asr")
        val maghrib = PrayerIcons.artName("prayer-maghrib")
        val isha = PrayerIcons.artName("prayer-isha")
        val fallback = PrayerIcons.artName("prayer-unknown")
        val nullKey = PrayerIcons.artName(null)
        val byKey = PrayerIcons.artForKey("maghrib")
        val distinct = setOf(fajr, dhuhr, asr, maghrib, isha).size
        val ok = fajr == "fajr" && dhuhr == "sun" && asr == "cloudsun" && maghrib == "sunset" &&
            isha == "isha" && fallback == "moon" && nullKey == "moon" && byKey == "sunset" && distinct == 5
        Log.i(tag, "PRAYERICON_MAP ok=$ok fajr=$fajr dhuhr=$dhuhr asr=$asr maghrib=$maghrib isha=$isha fallback=$fallback")
        assertEquals("fajr", fajr)
        assertEquals("sun", dhuhr)
        assertEquals("cloudsun", asr)
        assertEquals("sunset", maghrib)
        assertEquals("isha", isha)
        assertEquals("moon", fallback)
        assertEquals(5, distinct)
    }

    @Test
    fun theArtworkActuallyExistsInTheIconSet() {
        val names = listOf("fajr", "sun", "cloudsun", "sunset", "isha", "moon")
        val missing = names.filter { WanasIcons.art(it) == null }
        val sizes = listOf(PrayerIcons.size(20), PrayerIcons.size(0), PrayerIcons.size(-3))
        val ok = missing.isEmpty() && sizes == listOf(20, 20, 20)
        Log.i(tag, "PRAYERICON_ART ok=$ok missing=$missing sizes=$sizes")
        assertEquals(emptyList<String>(), missing)
        assertEquals(listOf(20, 20, 20), sizes)
        assertNotNull(WanasIcons.art("fajr"))
    }

    @Test
    fun theIconRendersWithItsDescription() {
        rule.setContent {
            WanasTheme {
                WanasDirection {
                    Box(Modifier.fillMaxSize()) {
                        PrayerIcon(name = "prayer-maghrib", size = 24)
                    }
                }
            }
        }
        rule.waitForIdle()
        val icons = rule.onAllNodesWithTag("prayer-icon").fetchSemanticsNodes().size
        val descKey = androidx.compose.ui.semantics.SemanticsProperties.ContentDescription
        val described = rule.onAllNodesWithTag("prayer-icon").fetchSemanticsNodes()
            .firstOrNull()
            ?.config
            ?.let { cfg -> if (cfg.contains(descKey)) cfg[descKey].firstOrNull() else null }
        val ok = icons == 1 && described == "أيقونة المغرب"
        Log.i(tag, "PRAYERICON_RENDER ok=$ok icons=$icons desc=$described")
        assertEquals(1, icons)
        assertEquals("أيقونة المغرب", described)
    }

    @Test
    fun anUnknownPrayerStillDrawsTheMoon() {
        rule.setContent {
            WanasTheme {
                WanasDirection {
                    Box(Modifier.fillMaxSize()) {
                        PrayerIcon(name = "prayer-whatever", size = 20)
                    }
                }
            }
        }
        rule.waitForIdle()
        val icons = rule.onAllNodesWithTag("prayer-icon").fetchSemanticsNodes().size
        val ok = icons == 1 && PrayerIcons.artName("prayer-whatever") == "moon"
        Log.i(tag, "PRAYERICON_FALLBACK ok=$ok icons=$icons")
        assertEquals(1, icons)
    }
}
