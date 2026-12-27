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
