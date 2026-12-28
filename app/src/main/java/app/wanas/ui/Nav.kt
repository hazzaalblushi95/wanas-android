package app.wanas.ui

/**
 * تنقل من جوه الشاشات بدون تمرير callback لكل شاشة.
 * HomeShell بيحط الدالة، وأي شاشة بتنادي `Nav.to("/user/<id>")`.
 */
object Nav {
    var open: ((String) -> Unit)? = null

    fun to(route: String) {
        open?.invoke(route)
    }
}

/**
 * طلب فتح الكومبوزر من أي شاشة — الريميكس مثلًا بيفتح الكومبوزر ومعاه مرجع الأصل.
 * HomeShell بيسمع الحالة دي ويفتح الشيت بالمرجع.
 */
object ComposerRequest {
    var remixPost by androidx.compose.runtime.mutableStateOf<Pair<String, String?>?>(null)

    fun openRemix(postId: String, handle: String?) {
        remixPost = postId to handle
    }

    fun clear() {
        remixPost = null
    }
}
