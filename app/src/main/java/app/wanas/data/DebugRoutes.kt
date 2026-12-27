package app.wanas.data

/**
 * مسار تشخيصي (نسخة التصحيح بس): بيسمح للـCI يفتح أي راوت جوه التطبيق
 * عن طريق `adb shell am start -n app.wanas/.MainActivity --es wanasDebugRoute "/council/<id>"`
 * عشان الشاشات الجديدة تتصوّر من غير ما نضيف أعلام تنقل حقيقية.
 */
object DebugRoutes {
    var target: String? = null
}
