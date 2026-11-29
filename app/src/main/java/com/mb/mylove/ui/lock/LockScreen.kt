package com.mb.mylove.ui.lock

import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import com.mb.mylove.R
import com.mb.mylove.data.prefs.UserSettings
import com.mb.mylove.domain.PinHasher
import com.mb.mylove.ui.me.PinField

/** Shown over everything while the app is locked. Unlocks with the PIN, or with a fingerprint or face if that is switched on. */
@Composable
fun LockScreen(settings: UserSettings, onUnlocked: () -> Unit) {
    var pin by remember { mutableStateOf("") }
    var wrong by remember { mutableStateOf(false) }
    val activity = LocalContext.current as? FragmentActivity
    val canUseBiometric = settings.biometricUnlock && activity != null &&
        BiometricManager.from(activity).canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_WEAK) == BiometricManager.BIOMETRIC_SUCCESS

    fun askBiometric() {
        val host = activity ?: return
        val prompt = BiometricPrompt(
            host,
            ContextCompat.getMainExecutor(host),
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) = onUnlocked()
            },
        )
        prompt.authenticate(
            BiometricPrompt.PromptInfo.Builder()
                .setTitle(host.getString(R.string.app_name))
                .setSubtitle(host.getString(R.string.unlock_subtitle))
                .setNegativeButtonText(host.getString(R.string.use_pin))
                .build(),
        )
    }

    LaunchedEffect(canUseBiometric) { if (canUseBiometric) askBiometric() }

    Column(
        Modifier.fillMaxSize().safeDrawingPadding().padding(32.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(stringResource(R.string.app_name), style = MaterialTheme.typography.headlineMedium)
        Text(stringResource(R.string.unlock_subtitle), color = MaterialTheme.colorScheme.onSurfaceVariant)
        PinField(stringResource(R.string.pin), pin) {
            pin = it
            wrong = false
        }
        if (wrong) Text(stringResource(R.string.pin_wrong), color = MaterialTheme.colorScheme.error)
        Button(
            onClick = {
                val hash = settings.pinHash
                val salt = settings.pinSalt
                if (hash != null && salt != null && PinHasher.matches(pin, salt, hash)) {
                    onUnlocked()
                } else {
                    wrong = true
                    pin = ""
                }
            },
            enabled = PinHasher.isValidPin(pin),
            modifier = Modifier.fillMaxWidth(),
        ) { Text(stringResource(R.string.unlock)) }
        if (canUseBiometric) {
            OutlinedButton(onClick = ::askBiometric, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.use_biometric)) }
        }
    }
}
