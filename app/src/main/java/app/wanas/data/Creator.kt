package app.wanas.data

/** صف منشور في لوحة المنشئ — نفس أعمدة creator.tsx. */
data class CreatorPostRow(
    val id: String,
    val body: String,
    val likes: Int,
    val comments: Int,
    val createdAt: String?,
)

/** أرقام لوحة المنشئ — كلها محسوبة من الداتا بيز، مفيش أرقام ثابتة. */
data class CreatorStats(
    val posts: Int,
    val reactions: Int,
    val comments: Int,
    val storyViews: Int,
    val followers: Int,
    val earningsEgp: Double,
    val latest: List<CreatorPostRow>,
)

/** صف أرباح من creator_earnings. */
data class EarningRow(
    val id: String,
    val source: String,
    val amount: Double,
    val note: String?,
    val createdAt: String?,
)

/** طلب سحب من withdraw_requests. */
data class WithdrawRow(
    val id: String,
    val amount: Double,
    val status: String,
    val createdAt: String?,
)

/** اشتراك ونس — طلب وموافقة المالك (مفيش دفع داخل التطبيق). */
data class SubscriptionRow(
    val id: String,
    val userId: String,
    val plan: String,
    val status: String,
    val createdAt: String?,
    val endsAt: String?,
)
