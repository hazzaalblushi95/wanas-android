package app.wanas

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import app.wanas.data.DeepLinks
import app.wanas.ui.WanasApp

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        // بلاغات الأعطال (بند ٢٩١): هاندلر عام + تتبّع مرحلة الإقلاع
        app.wanas.data.Perf.attach(this)
        app.wanas.data.CrashReporter.install(this)
        app.wanas.data.CrashReporter.reportPreviousBoot(this)
        app.wanas.data.CrashReporter.markBoot(this, "render")
        if (BuildConfig.DEBUG) {
            intent?.getStringExtra("wanasDebugRoute")?.let {
                app.wanas.data.DebugRoutes.target = it
                android.util.Log.i("WanasRoutes", "DEBUG_ROUTE=$it")
            }
        }
        // رجوع الدخول الاجتماعي: نحفظ الجلسة قبل أي حاجة، وبعدها نفتح /auth-callback
        DeepLinks.authTokens(intent?.dataString)?.let { pair ->
            val saved = app.wanas.data.SupabaseClient(this)
                .saveSessionFromTokens(pair.first, pair.second)
            if (saved) {
                app.wanas.data.DebugRoutes.target = "/auth-callback"
                android.util.Log.i("WanasAuth", "AUTH_CALLBACK_ROUTE /auth-callback")
                app.wanas.data.AuthSignal.saved()
            }
        }
        // رابط عميق: wanas://post/<id> أو wanas://u/<username>
        DeepLinks.handle(intent?.dataString)
        // معاينة بوابة التحديث (بند ٢٨٩) — نسخة التصحيح بس
        if (BuildConfig.DEBUG && intent?.getStringExtra("wanasDebugGate") == "update") {
            app.wanas.data.DebugGates.forceUpdate = true
            android.util.Log.i("WanasUpdate", "UPDATE_GATE_DEBUG_INTENT")
        }
        if (BuildConfig.DEBUG) {
            intent?.getStringExtra("wanasDebugMinVersion")?.let {
                app.wanas.data.DebugGates.minVersionOverride = it
                android.util.Log.i("WanasUpdate", "UPDATE_MIN_OVERRIDE min=$it")
            }
            if (intent?.getBooleanExtra("wanasDebugRulesGate", false) == true) {
                app.wanas.data.DebugGates.forceRulesGate = true
                android.util.Log.i("WanasRules", "RULES_GATE_DEBUG_INTENT")
            }
            if (intent?.getStringExtra("wanasDebugGate") == "maintenance") {
                app.wanas.data.DebugGates.forceMaintenance = true
                app.wanas.data.DebugGates.maintenanceMessage = intent.getStringExtra("wanasDebugMaintenanceMessage")
                app.wanas.data.DebugGates.maintenanceUntil = intent.getStringExtra("wanasDebugMaintenanceUntil")
                android.util.Log.i("WanasMaintenance", "MAINTENANCE_DEBUG_INTENT")
            }
        }
        setContent { WanasApp() }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        DeepLinks.authTokens(intent.dataString)?.let { pair ->
            val saved = app.wanas.data.SupabaseClient(this)
                .saveSessionFromTokens(pair.first, pair.second)
            if (saved) {
                app.wanas.data.DebugRoutes.target = "/auth-callback"
                android.util.Log.i("WanasAuth", "AUTH_CALLBACK_ROUTE_NEW_INTENT /auth-callback")
                app.wanas.data.AuthSignal.saved()
            }
        }
        DeepLinks.handle(intent.dataString)
    }
}
