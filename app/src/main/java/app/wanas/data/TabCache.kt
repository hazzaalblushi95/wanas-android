package app.wanas.data

/**
 * كاش في الذاكرة لبيانات التابات — عشان الرجوع لتاب يعرض اللي عندنا فورًا
 * ويجدّد في الخلفية (stale-while-revalidate)، مش يعيد كل نداءات الشبكة من الصفر.
 *
 * القاعدة (أمر main ١/١): الكاش يفضل صح — أي تجديد بيوصل من السيرفر بيستبدل اللي في الكاش
 * وبيعيد الرسم، فالجديد (منشور/رسالة) بيظهر. مفيش كاش دايم على القرص ولا حاجة بتتقفل.
 */
object TabCache {

    @Volatile var feed: List<FeedPost>? = null
        private set

    @Volatile var profilePosts: List<FeedPost>? = null
        private set

    @Volatile var profileStats: Triple<Int, Int, Int>? = null
        private set

    @Volatile var profile: Profile? = null
        private set

    @Volatile var conversations: List<Conversation>? = null
        private set

    /**
     * الـURLs الموقّعة للميديا (غلاف/أفاتار/صور الصفوف). التوقيع نداء شبكة بثانية تقريبًا،
     * فبنوقّع مرة واحدة وبنحتفظ بالنتيجة — والرجوع للتاب بيبقى ٠ مللي.
     */
    @Volatile
    private var signedUrls: Map<String, String> = emptyMap()

    /** عدّاد كل تغيير — الاختبار بيقيس عليه إن الكاش بيتكتب فيه فعلًا. */
    @Volatile var writes: Int = 0
        private set

    fun setFeed(value: List<FeedPost>) {
        feed = value
        writes++
    }

    fun setProfilePosts(value: List<FeedPost>) {
        profilePosts = value
        writes++
    }

    fun setProfileStats(value: Triple<Int, Int, Int>?) {
        profileStats = value
        writes++
    }

    fun setProfile(value: Profile?) {
        profile = value
        writes++
    }

    fun setConversations(value: List<Conversation>) {
        conversations = value
        writes++
    }

    fun signedUrl(path: String): String? = signedUrls[path]

    fun putSigned(values: Map<String, String>) {
        if (values.isEmpty()) return
        signedUrls = signedUrls + values
        writes++
    }

    /** بعد حذف منشور أو تسجيل خروج: نفضّي الكاش كله. */
    fun clear() {
        feed = null
        profilePosts = null
        profileStats = null
        profile = null
        conversations = null
        signedUrls = emptyMap()
        writes++
    }
}
