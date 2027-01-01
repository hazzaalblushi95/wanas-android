package app.wanas.data

/**
 * قياس مراحل الفتح/التبديل — سطر واحد لكل مرحلة في logcat باسم `WanasPerf`.
 * الغرض: نعرف كل ثانية في فتح التاب جايه من فين (شبكة · معالجة · رسم) بدل التخمين.
 * السطور دي بتتقرا من `scripts/release_smoke.sh` وبتطلع في اللوج باسم PERF.
 */
object Perf {
    private val start = System.nanoTime()

    /** بداية القياس لمهمة معيّنة (نانو). */
    fun mark(): Long = System.nanoTime()

    fun sinceStartMs(): Long = (System.nanoTime() - start) / 1_000_000

    fun log(tag: String, stage: String, from: Long = start) {
        val ms = (System.nanoTime() - from) / 1_000_000
        android.util.Log.i("WanasPerf", "$tag $stage ms=$ms total_ms=${sinceStartMs()}")
    }
}
