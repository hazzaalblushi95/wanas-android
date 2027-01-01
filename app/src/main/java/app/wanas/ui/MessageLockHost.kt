package app.wanas.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import app.wanas.data.MessageLockRules
import app.wanas.data.MessageLockState
import app.wanas.data.PinStore

/**
 * بند ٦١ — مضيف قفل الونسة: بيراقب حياة التطبيق (الخلفية بتقفل، والرجوع بيجرّب البصمة)،
 * وبيعرض [MessageLockGate] فوق المحتوى لو «قفل الونسة» مفعّل. نفس `MessageLockGate` في RN.
 */
@Composable
fun MessageLockHost(
    enabled: Boolean,
    pin: PinStore,
    bioAvailable: () -> Boolean = { false },
    onBioRequest: ((ok: Boolean, cancelled: Boolean) -> Unit) -> Unit = { cb -> cb(false, true) },
    content: @Composable () -> Unit,
) {
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    var state by remember(enabled) {
        mutableStateOf(
            MessageLockState(
                enabled = enabled,
                locked = enabled,
                pinSet = pin.hasPin(),
                bioReady = null,
            ),
        )
    }

    DisposableEffect(lifecycle, enabled) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_STOP -> {
                    state = MessageLockRules.onBackground(state)
                    android.util.Log.i("WanasMsgLock", "MSG_LOCK on_background locked=" + state.locked)
                }
                Lifecycle.Event.ON_START -> {
                    if (state.locked && state.enabled) {
                        val ready = bioAvailable()
                        state = if (ready) {
                            onBioRequest { ok, cancelled ->
                                state = MessageLockRules.onBioResult(state, ok, cancelled)
                                android.util.Log.i("WanasMsgLock", "MSG_LOCK bio ok=" + ok + " cancelled=" + cancelled + " locked=" + state.locked)
                            }
                            state.copy(bioReady = true)
                        } else {
                            MessageLockRules.onNoBiometrics(state)
                        }
                    }
                }
                else -> {}
            }
        }
        lifecycle.addObserver(observer)
        onDispose { lifecycle.removeObserver(observer) }
    }

    if (MessageLockRules.visible(state.enabled, state.locked)) {
        MessageLockGate(
            pinSet = state.pinSet,
            bioReady = state.bioReady,
            error = state.error,
            onBio = {
                onBioRequest { ok, cancelled ->
                    state = MessageLockRules.onBioResult(state, ok, cancelled)
                }
            },
            onPin = { typed ->
                val check = pin.verify(typed)
                if (check.ok) {
                    state = MessageLockRules.onUnlocked(state)
                    android.util.Log.i("WanasMsgLock", "MSG_LOCK pin ok=true locked=" + state.locked)
                } else {
                    state = state.copy(error = "الرمز غلط، جرّب تاني.")
                    android.util.Log.i("WanasMsgLock", "MSG_LOCK pin ok=false wait=" + check.waitMs)
                }
            },
        )
    } else {
        content()
    }
}
