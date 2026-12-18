package io.zam.luna.ui

import android.content.Context
import android.content.ContextWrapper
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity

typealias BiometricGate = (title: String, onSuccess: () -> Unit, onError: (String) -> Unit) -> Unit

@Composable
fun rememberBiometricGate(onAuthStateChange: (Boolean) -> Unit = {}): BiometricGate {
    val context = LocalContext.current
    val activity = remember(context) { context.findFragmentActivity() }
    return remember(activity, onAuthStateChange) {
        { title: String, onSuccess: () -> Unit, onError: (String) -> Unit ->
            val target = activity
            if (target == null) {
                onError("Biometric unlock is unavailable")
            } else {
                val authenticators = BiometricManager.Authenticators.BIOMETRIC_WEAK or
                    BiometricManager.Authenticators.DEVICE_CREDENTIAL
                val availability = BiometricManager.from(target).canAuthenticate(authenticators)
                if (availability != BiometricManager.BIOMETRIC_SUCCESS) {
                    onError("Set up a fingerprint, face unlock, or device PIN first")
                } else {
                    onAuthStateChange(true)
                    val callback = object : BiometricPrompt.AuthenticationCallback() {
                        override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                            onAuthStateChange(false)
                            onSuccess()
                        }

                        override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                            onAuthStateChange(false)
                            onError(errString.toString())
                        }

                        override fun onAuthenticationFailed() {
                            // Keep prompt open until success or error/cancel.
                        }
                    }
                    val prompt = BiometricPrompt(
                        target,
                        ContextCompat.getMainExecutor(target),
                        callback
                    )
                    val info = BiometricPrompt.PromptInfo.Builder()
                        .setTitle(title)
                        .setSubtitle("Use fingerprint, face unlock, or device PIN")
                        .setAllowedAuthenticators(authenticators)
                        .build()
                    prompt.authenticate(info)
                }
            }
            Unit
        }
    }
}

fun Context.findFragmentActivity(): FragmentActivity? {
    var current: Context = this
    while (current is ContextWrapper) {
        if (current is FragmentActivity) return current
        current = current.baseContext
    }
    return null
}
