package app.wanas

import android.util.Log
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.wanas.data.Gif
import app.wanas.data.Gifs
import app.wanas.ui.GifPickerBody
import app.wanas.ui.WanasDirection
import app.wanas.ui.WanasTheme
import app.wanas.ui.gifSheetBottomPadding
import kotlinx.coroutines.runBlocking
import okhttp3.OkHttpClient
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * بند ٤١ — مكوّن gif-picker: بحث Giphy حقيقي (trending من غير كلمة · search بكلمة)،
 * شبكة ٣ أعمدة، والضغط بياخد رابط GIF ويقفل. المكافئ لـ`components/gif-picker.tsx`.
 * الاختبار بيحقن نسخة بحث مزيّفة — مفيش شبكة ولا مفتاح مطلوب.
 */
@RunWith(AndroidJUnit4::class)
class GifPickerTest {

    private val tag = "WanasGifTest"

    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private fun sample(n: Int = 6): List<Gif> = (1..n).map {
        Gif(
            id = "g$it",
            title = "GIF $it",
            preview = "https://media.example.invalid/$it-preview.gif",
            url = "https://media.example.invalid/$it.gif",
        )
    }

    @Test
    fun thePickerShowsTheGridAndPickingClosesIt() {
        val page = Gifs.Page(sample(), null)
        var picked: String? = null
        var closed = false
        rule.setContent {
            WanasTheme {
                WanasDirection {
                    Box(Modifier.fillMaxSize()) {
                        GifPickerBody(
                            onClose = { closed = true },
                            onPick = { picked = it },
                            fetcher = { page },
                            debounceMs = 0,
                        )
                    }
                }
            }
        }
        rule.waitUntil(10_000) {
            rule.onAllNodesWithTag("gif-cell").fetchSemanticsNodes().isNotEmpty()
        }
        val cells = rule.onAllNodesWithTag("gif-cell").fetchSemanticsNodes().size
        rule.onAllNodesWithTag("gif-cell")[0].performClick()
        rule.waitForIdle()
        val first = sample().first().url
        val ok = cells == 6 && picked == first && closed
        Log.i(tag, "GIF_PICKER ok=$ok cells=$cells picked=$picked closed=$closed url_is_medium=$first")
        assertEquals(6, cells)
        assertEquals(first, picked)
        assertTrue("المنتقي ماقفلش بعد الاختيار", closed)
    }

    @Test
    fun theSearchGoesToGiphyWithTheTypedWord() {
        val queries = ArrayList<String>()
        rule.setContent {
            WanasTheme {
                WanasDirection {
                    Box(Modifier.fillMaxSize()) {
                        GifPickerBody(
                            onClose = {},
                            onPick = {},
                            fetcher = { q ->
                                queries.add(q)
                                Gifs.Page(sample(3), null)
                            },
                            debounceMs = 0,
                        )
                    }
                }
            }
        }
        rule.waitUntil(10_000) { queries.isNotEmpty() }
        rule.onNodeWithTag("gif-search").performTextInput("قطط")
        rule.waitUntil(10_000) { queries.lastOrNull() == "قطط" }
        val ok = queries.first() == "" && queries.last() == "قطط"
        Log.i(tag, "GIF_SEARCH ok=$ok queries=${queries.size} first='${queries.first()}' last='${queries.last()}'")
        assertEquals("أول بحث لازم يبقى trending من غير كلمة", "", queries.first())
        assertEquals("قطط", queries.last())
    }

    @Test
    fun theEndpointMatchesReactNative() {
        val trending = Gifs.endpoint("", 0, "K")
        val search = Gifs.endpoint("  قطط  ", 24, "K")
        val ok = trending.startsWith("https://api.giphy.com/v1/gifs/trending?") &&
            search.startsWith("https://api.giphy.com/v1/gifs/search?") &&
            trending.contains("limit=24") && trending.contains("rating=pg-13") &&
            trending.contains("lang=ar") && !trending.contains("&q=") &&
            search.contains("&q=") && search.contains("offset=24")
        Log.i(tag, "GIF_ENDPOINT ok=$ok limit=${Gifs.LIMIT} rating=${Gifs.RATING} lang=${Gifs.LANG} trending_q=${trending.contains("&q=")} search_q=${search.contains("&q=")}")
        assertTrue("الـendpoint مش زي RN", ok)
    }

    @Test
    fun theJsonPicksTheMediumUrlAndTheFixedPreview() {
        val json = """
            {"data":[
              {"id":"a","title":"اول","images":{"fixed_width":{"url":"https://x/fixed-a.gif"},"downsized_medium":{"url":"https://x/medium-a.gif"},"original":{"url":"https://x/orig-a.gif"}}},
              {"id":"b","images":{"original":{"url":"https://x/orig-b.gif"}}},
              {"id":"c","title":"من غير صور","images":{}}
            ]}
        """.trimIndent()
        val gifs = Gifs.parse(json)
        val a = gifs.firstOrNull { it.id == "a" }
        val b = gifs.firstOrNull { it.id == "b" }
        val ok = gifs.size == 2 &&
            a?.url == "https://x/medium-a.gif" && a.preview == "https://x/fixed-a.gif" && a.title == "اول" &&
            b?.url == "https://x/orig-b.gif" && b.preview == "https://x/orig-b.gif" && b.title == "GIF"
        Log.i(tag, "GIF_PARSE ok=$ok n=${gifs.size} a_url=${a?.url} a_preview=${a?.preview} b_title=${b?.title}")
        assertEquals(2, gifs.size)
        assertEquals("https://x/medium-a.gif", a?.url)
        assertEquals("https://x/fixed-a.gif", a?.preview)
    }

    @Test
    fun withoutAKeyThePickerSaysSoInsteadOfFakingGifs() {
        val page = runBlocking { Gifs.fetch(OkHttpClient(), "قطط", 0, key = "") }
        val msg = page.error
        val ok = page.gifs.isEmpty() && msg == Gifs.NO_KEY && msg.contains("GIPHY_API_KEY")
        Log.i(tag, "GIF_NO_KEY ok=$ok gifs=${page.gifs.size} says_build_key=${msg?.contains("GIPHY_API_KEY")} msg_len=${msg?.length}")
        assertTrue("من غير مفتاح لازم رسالة واضحة", ok)
    }

    @Test
    fun theEmptyStateAndTheBottomPaddingMatchReactNative() {
        val page = Gifs.Page(emptyList(), null)
        rule.setContent {
            WanasTheme {
                WanasDirection {
                    Box(Modifier.fillMaxSize()) {
                        GifPickerBody(onClose = {}, onPick = {}, fetcher = { page }, debounceMs = 0)
                    }
                }
            }
        }
        rule.waitUntil(10_000) {
            rule.onAllNodesWithTag("gif-empty").fetchSemanticsNodes().isNotEmpty()
        }
        val emptyShown = rule.onAllNodesWithTag("gif-empty").fetchSemanticsNodes().isNotEmpty()
        val pad = gifSheetBottomPadding(0)
        val padWithInset = gifSheetBottomPadding(34)
        val ok = emptyShown && pad == 16 && padWithInset == 42
        Log.i(tag, "GIF_EMPTY ok=$ok empty=$emptyShown pad=$pad pad_inset=$padWithInset")
        assertTrue("حالة «مفيش نتائج» مش ظاهرة", emptyShown)
        assertEquals(42, padWithInset)
    }
}
