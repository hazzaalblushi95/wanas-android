package app.wanas.ui

/**
 * تنقل من جوه الشاشات بدون تمرير callback لكل شاشة.
 * HomeShell بيحط الدالة، وأي شاشة بتنادي `Nav.to("/user/<id>")`.
 */
object Nav {
    var open: ((String) -> Unit)? = null

    /** تبديل التاب من جوه أي شاشة (RN بيستخدم مسارات `/(tabs)/…`). */
    var tab: ((Int) -> Unit)? = null

    fun to(route: String) {
        open?.invoke(route)
    }

    fun toTab(index: Int) {
        tab?.invoke(index)
    }
}

/**
 * طلب فتح الكومبوزر من أي شاشة — الريميكس مثلًا بيفتح الكومبوزر ومعاه مرجع الأصل.
 * HomeShell بيسمع الحالة دي ويفتح الشيت بالمرجع.
 */
object ComposerRequest {
    private val state = androidx.compose.runtime.mutableStateOf<Pair<String, String?>?>(null)

    /** بيتقرا جوه الكومبوزيشن — أي تغيير بيعيد الرسم. */
    val remixPost: Pair<String, String?>? get() = state.value

    fun openRemix(postId: String, handle: String?) {
        state.value = postId to handle
    }

    fun clear() {
        state.value = null
    }
}
