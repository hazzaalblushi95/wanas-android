package app.wanas.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import app.wanas.R
import app.wanas.data.SupabaseClient
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

@Composable
fun WanasApp() {
    val context = LocalContext.current
    val client = remember { SupabaseClient(context.applicationContext) }
    var booted by remember { mutableStateOf(false) }
    var signedIn by remember { mutableStateOf(false) }
    val pin = remember { app.wanas.data.PinStore(context.applicationContext) }
    var unlocked by remember { mutableStateOf(!pin.hasPin()) }

    LaunchedEffect(Unit) {
        signedIn = client.hasSession
        delay(600)
        booted = true
        app.wanas.data.CrashReporter.markBoot(context.applicationContext, "mounted")
    }

    // رجوع الدخول من رابط والمستخدم على شاشة الدخول: من غير إعادة تشغيل
    val authTick = app.wanas.data.AuthSignal.tick.value
    LaunchedEffect(authTick) {
        if (authTick > 0 && client.hasSession && !signedIn) {
            signedIn = true
            android.util.Log.i("WanasAuth", "AUTH_CALLBACK_HOME signedIn=true tick=$authTick")
        }
    }

    // بند ٢٥٦: تسجيل توكن الجهاز في push_tokens بعد الدخول (نفس مسار RN)
    LaunchedEffect(signedIn) {
        if (!signedIn) return@LaunchedEffect
        val token = app.wanas.data.PushSetup.token(context.applicationContext)
        if (token != null) {
            val ok = withContext(kotlinx.coroutines.Dispatchers.IO) {
                app.wanas.data.PushSetup.register(client, context.applicationContext, token)
            }
            android.util.Log.i("WanasPush", "PUSH_TOKEN ok=" + ok + " prefix=" + token.take(12))
        } else {
            android.util.Log.i("WanasPush", "PUSH_TOKEN ok=false reason=no_fcm_token")
        }
    }

    // بند ٦٩: نغمة الإشعارات وإنت فاتح ونس — نفس notification-sound.tsx
    DisposableEffect(signedIn) {
        if (!signedIn) {
            onDispose { }
        } else {
            val uid = client.myId()
            val notifWatcher = app.wanas.data.RealtimeWatcher(
                baseUrl = app.wanas.data.WanasConfig.SUPABASE_URL,
                anonKey = app.wanas.data.WanasConfig.SUPABASE_ANON,
                accessToken = client.accessToken,
                onUpdate = {
                    app.wanas.data.NotificationSound.play(context.applicationContext)
                },
                table = "notifications",
                event = "INSERT",
                filter = uid?.let { "recipient_id=eq." + it },
            )
            notifWatcher.start()
            android.util.Log.i("WanasNotifSound", "NOTIF_WATCH start filter=" + (uid != null))
            onDispose { notifWatcher.stop() }
        }
    }

    // بند ٢٢٩: بوابة قواعد المجتمع أول دخول (مرة واحدة) — نفس شرط RN بالظبط
    var rulesNeeded by remember { mutableStateOf(false) }
    LaunchedEffect(signedIn) {
        if (!signedIn) {
            rulesNeeded = false
            return@LaunchedEffect
        }
        val prefs = context.getSharedPreferences("wanas_rules", android.content.Context.MODE_PRIVATE)
        val local = prefs.getBoolean("accepted", false)
        val remote = if (local) null else withContext(kotlinx.coroutines.Dispatchers.IO) { client.rulesAcceptedAt() }
        rulesNeeded = app.wanas.data.DebugGates.forceRulesGate || (!local && remote == null)
        android.util.Log.i(
            "WanasRules",
            "RULES_GATE needed=" + rulesNeeded + " local=" + local + " remote=" + (remote != null) +
                " forced=" + app.wanas.data.DebugGates.forceRulesGate,
        )
    }

    val langPrefs = remember { context.getSharedPreferences("wanas_lang", android.content.Context.MODE_PRIVATE) }
    remember { LangMode.code = langPrefs.getString("code", "ar") ?: "ar"; true }
    val langCode = LangMode.code
    val rtl = Lang.isRtl(langCode)
    android.util.Log.i("WanasLang", "applied code=$langCode dir=${if (rtl) "rtl" else "ltr"}")

    val themePrefs = remember { context.getSharedPreferences("wanas_theme", android.content.Context.MODE_PRIVATE) }
    remember { ThemeMode.value = themePrefs.getString("mode", "system") ?: "system"; true }
    val themeMode = ThemeMode.value
    val systemDark = androidx.compose.foundation.isSystemInDarkTheme()
    val dark = when (themeMode) {
        "dark" -> true
        "light" -> false
        else -> systemDark
    }
    android.util.Log.i("WanasTheme", "mode=$themeMode dark=$dark")
    SecureWindow(enabled = pin.hasPin())
    WanasTheme(darkTheme = dark) {
        WanasDirection(code = langCode) {
            Surface(modifier = Modifier.fillMaxSize(), color = LocalWanasColors.current.background) {
                UpdateGate(client = client) {
                MaintenanceGate(client = client) {
                when {
                    !booted -> SplashScreen()
                    !unlocked -> AppLockScreen(pin = pin, onUnlocked = { unlocked = true })
                    !signedIn -> LoginScreen(client = client, onSignedIn = { signedIn = true })
                    rulesNeeded -> FirstRunRulesGate(client = client, onAccepted = {
                        rulesNeeded = false
                        app.wanas.data.DebugGates.forceRulesGate = false
                    })
                    else -> androidx.compose.foundation.layout.Box(
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        HomeShell(client = client, onSignOut = {
                            client.signOut()
                            signedIn = false
                        })
                        // بند ٢٤٨: المكالمة الواردة بتظهر فوق أي شاشة
                        IncomingCallHost(client = client)
                    }
                }
                }
                }
            }
        }
    }
}

@Composable
private fun SplashScreen() {
    val c = LocalWanasColors.current
    Box(
        modifier = Modifier.fillMaxSize().background(c.background),
        contentAlignment = Alignment.Center,
    ) {
        Image(
            painter = painterResource(R.drawable.wanas_logo),
            contentDescription = "WANAS",
            contentScale = ContentScale.Fit,
            modifier = Modifier.size(132.dp),
        )
    }
}
