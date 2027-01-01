package app.wanas.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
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
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import app.wanas.R
import app.wanas.data.ActiveCall
import app.wanas.data.CallHost
import app.wanas.data.CallRoomBroadcast
import app.wanas.data.CallSignal
import app.wanas.data.CallSignals
import app.wanas.data.SupabaseClient
import app.wanas.data.WanasConfig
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
                // بند ٥٣: شاشة البداية المتحركة فوق كل حاجة (١٫٨ث على الأقل ثم Fade)
                var splashGone by remember { mutableStateOf(false) }
                UpdateGate(client = client) {
                MaintenanceGate(client = client) {
                when {
                    !booted -> LaunchScreen()
                    !unlocked -> AppLockScreen(pin = pin, onUnlocked = { unlocked = true })
                    !signedIn -> LoginScreen(client = client, onSignedIn = { signedIn = true })
                    rulesNeeded -> FirstRunRulesGate(client = client, onAccepted = {
                        rulesNeeded = false
                        app.wanas.data.DebugGates.forceRulesGate = false
                    })
                    else -> app.wanas.ui.pkg_c.RealMfaGateHost(onSignOut = {
                        client.signOut()
                        signedIn = false
                    }) {
                    androidx.compose.foundation.layout.Box(
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        HomeShell(client = client, onSignOut = {
                            client.signOut()
                            signedIn = false
                        })
                        // بند ٢٤٨: المكالمة الواردة بتظهر فوق أي شاشة
                        IncomingCallHost(client = client)
                        // بند ٢٤: مضيف المكالمة العالمي — الغرفة بتفضل متركّبة بعد الخروج من الشاشة
                        CallHostRoot(client = client)
                    }
                    }
                }
                }
                }
                // بند ٥٣: الشاشة المتحركة آخر حاجة عشان تترسم فوق التطبيق كله
                if (!splashGone) {
                    LaunchSplash(
                        fontsReady = true,
                        dark = dark,
                        onGone = { splashGone = true },
                    )
                }
            }
        }
    }
}

/**
 * بند ٢٤: المضيف العالمي — بيرسم الغرفة كاملة أو النافذة العائمة فوق أي شاشة،
 * وبيمسك إعلان التسجيل في الغرفة وإنهاء المكالمة للطرف التاني.
 */
@Composable
private fun CallHostRoot(client: SupabaseClient) {
    val call = rememberCallHost()
    var recording by remember { mutableStateOf(false) }
    var peerRecording by remember { mutableStateOf(false) }
    val broadcast = remember { CallRoomBroadcast(WanasConfig.SUPABASE_URL, WanasConfig.SUPABASE_ANON, client.accessToken) }
    val room = call?.room

    DisposableEffect(room) {
        if (room == null) {
            recording = false
            peerRecording = false
            broadcast.close()
        } else {
            broadcast.start(room) { peerRecording = it }
        }
        onDispose { broadcast.close() }
    }

    val endCall: () -> Unit = {
        val cur = CallHost.get()
        CallHost.endSignal(cur)?.let { pair ->
            runCatching {
                CallSignals(WanasConfig.SUPABASE_URL, WanasConfig.SUPABASE_ANON, client.accessToken)
                    .sendOnStart(pair.second, pair.first, CallSignal("ended", pair.second))
            }
        }
        broadcast.close()
        CallHost.end()
    }

    val insetsTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding().value
    val conf = LocalConfiguration.current

    CallHostOverlay(
        call = call,
        recording = recording,
        peerRecording = peerRecording,
        insetsTop = insetsTop,
        screenWidth = conf.screenWidthDp.toFloat(),
        screenHeight = conf.screenHeightDp.toFloat(),
        onMinimize = { CallHost.setMinimized(true) },
        onExpand = { CallHost.setMinimized(false) },
        onEnd = endCall,
        onToggleRecording = {
            val next = !recording
            recording = next
            val sent = broadcast.sendRecording(next)
            android.util.Log.i("WanasCallHost", "CALL_HOST_REC_TOGGLE on=$next sent=$sent")
        },
        room = {
            val c = call
            if (c != null) {
                app.wanas.ui.pkg_c.CallRoomBody(
                    client = client,
                    peerId = c.peer,
                    video = c.video,
                    onEnd = endCall,
                    onMinimize = { CallHost.setMinimized(true) },
                    minimized = c.minimized,
                )
            }
        },
    )
}
