package app.wanas.data

/**
 * قياس مراحل الفتح/التبديل — سطر واحد لكل مرحلة في logcat باسم `WanasPerf`.
 * الغرض: نعرف كل ثانية في فتح التاب جايه من فين (شبكة · معالجة · رسم) بدل التخمين.
 * السطور دي بتتقرا من `scripts/release_smoke.sh` وبتطلع في اللوج باسم PERF.
 */
object Perf {
    private val start = System.nanoTime()

    /** ملف المراحل — بنقراه من الجهاز في release-smoke (لوجكات مابتنفعش على نسخة الـrelease). */
    @Volatile
    private var sink: java.io.File? = null

    fun attach(ctx: android.content.Context) {
        if (sink != null) return
        sink = try {
            java.io.File(ctx.getExternalFilesDir(null) ?: ctx.filesDir, "perf.log").also {
                it.writeText("")
            }
        } catch (e: Exception) {
            null
        }
    }

    /** بداية القياس لمهمة معيّنة (نانو). */
    fun mark(): Long = System.nanoTime()

    fun sinceStartMs(): Long = (System.nanoTime() - start) / 1_000_000

    fun log(tag: String, stage: String, from: Long = start) {
        val ms = (System.nanoTime() - from) / 1_000_000
        android.util.Log.i("WanasPerf", "$tag $stage ms=$ms total_ms=${sinceStartMs()}")
        try {
            sink?.appendText("$tag $stage ms=$ms total_ms=${sinceStartMs()}\n")
        } catch (e: Exception) {
            // لو الملف مقفول مش مشكلة — القياس مش لازم يعطّل حاجة
        }
    }
}
