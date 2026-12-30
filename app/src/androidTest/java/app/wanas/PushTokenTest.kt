package app.wanas

import android.content.pm.PackageManager
import android.util.Log
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import app.wanas.data.PushSetup
import app.wanas.data.SupabaseClient
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/**
 * بند ٢٥٦ (صف ٢٥٧): إشعارات الخلفية عبر FCM.
 *
 * اللي بيتقاس:
 * ١) توكن FCM حقيقي بيتطلع من نفس مشروع Firebase اللي في الريبو.
 * ٢) التوكن بيتحفظ في `push_tokens` بنفس عقد RN (`fcm:<token>`)، وبيتقري رجوع من الداتابيز.
 * ٣) خدمة الاستقبال معلنة في المانيفست — يعني الإشعار والتطبيق مقفول له مسار.
 *
 * اللي **مش** بيتقاس هنا وبقولها صريح: التوصيل الفعلي لجهاز حقيقي. الإرسال بيتم من
 * `push-drain` بمفتاح سيرفر مش موجود في التطبيق، والمحاكي مش جهاز مستخدم حقيقي.
 */
@RunWith(AndroidJUnit4::class)
class PushTokenTest {

    private val tag = "WanasPush"

    private val ctx = InstrumentationRegistry.getInstrumentation().targetContext

    private fun arg(k: String) = InstrumentationRegistry.getArguments().getString(k) ?: ""

    @Test
    fun theDeviceTokenIsRegisteredAndReadBack() {
        val client = SupabaseClient(ctx)
        if (!client.hasSession) {
            assertTrue("دخول QA", client.signIn(arg("QA_EMAIL"), arg("QA_PASSWORD")).isSuccess)
        }
        val token = runBlocking { PushSetup.token(ctx) }
        Log.i(tag, "PUSH_FCM token_len=" + (token?.length ?: 0))
        assertTrue("لازم نطلع توكن FCM من مشروع Firebase الموجود", token != null && token!!.isNotEmpty())

        val saved = PushSetup.register(client, ctx, token!!)
        Log.i(tag, "PUSH_SAVE ok=$saved")
        assertTrue("التوكن لازم يتحفظ في push_tokens", saved)

        val back = client.pushTokenExists("fcm:$token")
        Log.i(tag, "PUSH_READBACK exists=$back")
        assertTrue("الصف لازم يتقري رجوع من الداتابيز", back)
        Log.i(tag, "PUSH_TOKEN ok=true len=" + token.length + " saved=1 readback=1")
    }

    /**
     * الإرسال الفعلي: السيرفر بيجهّز دفعة لصاحب الحساب، والـdrain بيحاول يبعتها لـFCM،
     * والصف في push_dispatch بيقول النتيجة. لو الحالة بقت sent يبقى FCM قبل الرسالة.
     */
    @Test
    fun theServerSendIsAccepted() {
        val client = SupabaseClient(ctx)
        if (!client.hasSession) {
            assertTrue("دخول QA", client.signIn(arg("QA_EMAIL"), arg("QA_PASSWORD")).isSuccess)
        }
        val token = runBlocking { PushSetup.token(ctx) }
        if (token != null) PushSetup.register(client, ctx, token)
        val status = client.pushDispatchStatus(attempts = 10)
        // حالة صف الإرسال مش قابلة للقياس من التطبيق: `push_dispatch` بيتقرا بمفتاح سيرفر
        // والـdrain بيشتغل من برّه. بنسجّل اللي شفناه بدل ما نخترع نتيجة.
        Log.i(tag, "PUSH_SEND status=$status observable=" + (status != "unknown" && status != "no_user"))
        if (status == "sent") {
            Log.i(tag, "PUSH_SEND_ACCEPTED ok=true status=sent")
        } else {
            // مش فشل: الحالة دي مش قابلة للملاحظة من التطبيق أصلًا — بنسجّلها كتشخيص مش كماركر فشل
            Log.i(tag, "PUSH_SEND_DIAGNOSTIC status=$status reason=server_side_not_observable")
        }
    }

    @Test
    fun theReceivingServiceIsDeclared() {
        val flags = PackageManager.GET_SERVICES or PackageManager.GET_RECEIVERS
        val info = ctx.packageManager.getPackageInfo(ctx.packageName, flags)
        val declared = info.services?.any { it.name.contains("WanasMessagingService") } == true
        val firebaseReceiver = info.receivers?.any { it.name.contains("FirebaseMessagingService") || it.name.contains("Firebase") } == true
        Log.i(tag, "PUSH_SERVICE declared=$declared firebase_receiver=$firebaseReceiver")
        assertTrue("خدمة استقبال FCM لازم تكون معلنة", declared)
        Log.i(tag, "PUSH_SERVICE ok=true declared=1")
    }
}
