package app.wanas.data

/** أوسمة ونس الأسبوعية — من جدول medals (بيتحدّث كل جمعة). */
data class MedalAward(val medal: String, val weekStart: String?, val name: String)

/** أنواع الأوسمة ونصّها — نفس MEDAL_LABELS في RN بالحرف. */
val MEDAL_LABELS = linkedMapOf(
    "star_of_week" to "نجم الأسبوع",
    "golden_council" to "المجلس الذهبي",
    "friendly" to "الونيس",
)

val MEDAL_EMOJI = linkedMapOf(
    "star_of_week" to "⭐",
    "golden_council" to "🏛",
    "friendly" to "🫂",
)

val MEDAL_DESC = linkedMapOf(
    "star_of_week" to "أكتر واحد بوستات وتفاعلات",
    "golden_council" to "صاحب أكتر مجلس فيه حضور",
    "friendly" to "أكتر واحد بيتكلم مع ناس جديدة",
)
