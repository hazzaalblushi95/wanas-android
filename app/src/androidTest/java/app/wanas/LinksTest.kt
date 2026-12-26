package app.wanas

import androidx.test.ext.junit.runners.AndroidJUnit4
import app.wanas.data.DeepLinks
import app.wanas.data.Links
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/**
 * بند ٢٨٨ — الروابط العميقة والمشاركة: نفس صيغ lib/links.ts في RN بالحرف،
 * وكل دومين بنشارك بيه فعلًا بيرجع للمسار الصح لما المستخدم يفتحه.
 */
@RunWith(AndroidJUnit4::class)
class LinksTest {

    @Test
    fun webAndAppLinksMatchRn() {
        assertEquals("https://wanas.surge.sh/post/abc", Links.webLink("/post/abc"))
        assertEquals("https://wanas.surge.sh/post/abc", Links.webLink("post/abc"))
        assertEquals("https://wanas.surge.sh/u/3bdullah", Links.webLink("/user/uid-1", "3bdullah"))
        // من غير username بيرجع للـid زي RN
        assertEquals("https://wanas.surge.sh/user/uid-1", Links.webLink("/user/uid-1", null))
        assertEquals("wanas://post/abc", Links.appLink("/post/abc"))
        assertEquals("wanas://post/abc", Links.appLink("post/abc"))
        println("LINKS_FORMAT web=${Links.webLink("/post/abc")} app=${Links.appLink("/post/abc")}")
    }

    @Test
    fun shareTextHasSnippetWebAndAppLink() {
        val text = Links.shareText("/post/abc", "نص المنشور")
        assertTrue(text.startsWith("نص المنشور\n"))
        assertTrue(text.contains("https://wanas.surge.sh/post/abc"))
        assertTrue(text.contains("wanas://post/abc"))
        // المقتطف بيتقص عند ١٢٠ حرف زي RN
        val long = "ا".repeat(300)
        val cut = Links.shareText("/post/abc", long)
        assertTrue(cut.startsWith("ا".repeat(120) + "\n"))
        assertFalse(cut.startsWith("ا".repeat(121)))
        println("LINKS_SHARE_TEXT len=${text.length} lines=${text.lines().size}")
    }

    @Test
    fun profileLinkUsesUsernameWhenPresent() {
        assertEquals("/u/3bdullah", Links.profilePath("uid-1", "3bdullah"))
        assertEquals("/user/uid-1", Links.profilePath("uid-1", null))
        assertTrue(Links.shareText(Links.profilePath("uid-1", "3bdullah")).contains("/u/3bdullah"))
        println("LINKS_PROFILE path=${Links.profilePath("uid-1", "3bdullah")}")
    }

    @Test
    fun deepLinksFromEverySharedDomain() {
        // رابط التطبيق
        assertEquals("post:abc", DeepLinks.parse("wanas://post/abc"))
        assertEquals("profile:3bdullah", DeepLinks.parse("wanas://u/3bdullah"))
        // الدومين الحالي اللي بنشارك بيه
        assertEquals("post:abc", DeepLinks.parse("https://wanas.surge.sh/post/abc"))
        assertEquals("profile:3bdullah", DeepLinks.parse("https://wanas.surge.sh/u/3bdullah"))
        assertEquals("post:abc", DeepLinks.parse("https://wanas.surge.sh/p/abc"))
        // الدومين القديم لسه شغال للروابط اللي اتبعتت قبل كده
        assertEquals("post:abc", DeepLinks.parse("https://aiproaz2026-jpg.github.io/post/abc"))
        assertEquals("profile:3bdullah", DeepLinks.parse("https://aiproaz2026-jpg.github.io/u/3bdullah"))
        assertEquals("userid:uid-1", DeepLinks.parse("https://wanas.surge.sh/user/uid-1"))
        // دومين غريب مش بيتفتح في التطبيق
        assertNull(DeepLinks.parse("https://example.com/post/abc"))
        assertNull(DeepLinks.parse(""))
        println("LINKS_DEEPLINK_OK domains=3")
    }

    @Test
    fun sharePathRoundTripsThroughParser() {
        // اللي بنشاركه فعلًا لازم يرجع يفتح الشاشة الصح
        val postPath = Links.postPath("abc")
        assertEquals("post:abc", DeepLinks.parse(Links.webLink(postPath)))
        assertEquals("post:abc", DeepLinks.parse(Links.appLink(postPath)))
        val profilePath = Links.profilePath("uid-1", "3bdullah")
        assertEquals("profile:3bdullah", DeepLinks.parse(Links.webLink(profilePath)))
        assertEquals("profile:3bdullah", DeepLinks.parse(Links.appLink(profilePath)))
        println("LINKS_ROUNDTRIP_OK post=true profile=true")
        println("LINKS_OK=1")
    }
}
