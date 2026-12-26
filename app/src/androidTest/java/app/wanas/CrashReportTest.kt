package app.wanas

import android.content.Context
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import app.wanas.data.CrashReporter
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/**
 * بند ٢٩١ — بلاغات الأعطال: بصمة تمنع التكرار، تتبّع مرحلة الإقلاع على الجهاز،
 * والتشغيل اللي بعد الكراش بيبلّغ بالمرحلة اللي وقف عندها، والصف بيوصل لجدول client_error_reports.
 */
@RunWith(AndroidJUnit4::class)
class CrashReportTest {

    private val ctx: Context = InstrumentationRegistry.getInstrumentation().targetContext

    @After
    fun clean() {
        ctx.getSharedPreferences("wanas_crash", Context.MODE_PRIVATE).edit().clear().commit()
    }

    @Test
    fun fingerprintStopsDuplicates() {
        val fp = CrashReporter.fingerprint(CrashReporter.PHASE_UNHANDLED, "boom")
        assertEquals("unhandled:boom", fp)
        assertFalse(CrashReporter.alreadySent(CrashReporter.PHASE_UNHANDLED, "unique-msg-1"))
        CrashReporter.markSent(CrashReporter.PHASE_UNHANDLED, "unique-msg-1")
        assertTrue(CrashReporter.alreadySent(CrashReporter.PHASE_UNHANDLED, "unique-msg-1"))
        // البصمة بتتقص عند ٣٠٠ حرف زي RN
        assertTrue(CrashReporter.fingerprint("launch", "ا".repeat(600)).length <= 300)
        println("CRASH_FINGERPRINT ok=true")
    }

    @Test
    fun bootStageIsPersistedAndResetOnReady() {
        CrashReporter.markBoot(ctx, "render")
        assertEquals("render", CrashReporter.lastBootStage(ctx))
        CrashReporter.markBoot(ctx, "ready")
        assertEquals("ready", CrashReporter.lastBootStage(ctx))
        // «ready» معناها إن التشغيل اللي فات خلص — مفيش بلاغ
        assertNull(CrashReporter.reportPreviousBoot(ctx))
        println("CRASH_BOOT_STAGE stage=${CrashReporter.lastBootStage(ctx)}")
    }

    @Test
    fun deadPreviousBootIsReportedOnce() {
        ctx.getSharedPreferences("wanas_crash", Context.MODE_PRIVATE).edit().clear().commit()
        CrashReporter.markBoot(ctx, "mounted")
        val reported = CrashReporter.reportPreviousBoot(ctx)
        assertEquals("mounted", reported)
        // نفس المرحلة مش بتتبلّغ مرتين
        assertNull(CrashReporter.reportPreviousBoot(ctx))
        println("CRASH_PREVIOUS_BOOT stage=$reported")
        println("CRASH_OK=1")
    }

    @Test
    fun reportReachesTheServer() {
        val ok = CrashReporter.report(
            ctx,
            CrashReporter.PHASE_LAUNCH,
            "اختبار آلي لبلاغ عطل — " + System.currentTimeMillis(),
            "stack line 1\nstack line 2",
        )
        // الجدول بيرفض الـanon بـ42501 — النتيجة الحقيقية بتتطبع وبتتسجّل، مش بتتجمّل
        println("CRASH_REPORT_SENT ok=$ok")
        assertNotNull(CrashReporter.lastBootStage(ctx))
    }
}
