package com.wanderlist.ui.lock

import androidx.activity.compose.LocalActivity
import androidx.biometric.BiometricPrompt
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.wanderlist.R

/** Pokazuje [content] dopiero po odblokowaniu; w przeciwnym razie ekran blokady z BiometricPrompt. */
@Composable
fun AppLockGate(
    modifier: Modifier = Modifier,
    viewModel: LockViewModel = hiltViewModel(),
    content: @Composable () -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    when (val current = state) {
        LockState.Checking -> Surface(modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {}
        LockState.Unlocked -> content()
        is LockState.Locked -> {
            val activity = LocalActivity.current as? FragmentActivity
            // Zmiana klucza uruchamia monit ponownie po kliknięciu „Odblokuj”.
            var attempt by remember { mutableIntStateOf(0) }
            val title = stringResource(R.string.lock_prompt_title)
            val subtitle = stringResource(R.string.lock_prompt_subtitle)
            LaunchedEffect(attempt) {
                activity?.let {
                    showPrompt(it, title, subtitle, viewModel::onAuthenticated, viewModel::onAuthenticationFailed)
                }
            }
            LockContent(
                message = stringResource(if (current.failed) R.string.lock_failed else R.string.lock_message),
                primaryLabel = stringResource(R.string.lock_unlock),
                onPrimary = { attempt++ },
                modifier = modifier,
            )
        }
        is LockState.CannotAuthenticate -> LockContent(
            message = stringResource(R.string.lock_cannot_authenticate),
            primaryLabel = stringResource(R.string.lock_disable),
            onPrimary = viewModel::disableLock,
            modifier = modifier,
        )
    }
}

@Composable
internal fun LockContent(
    message: String,
    primaryLabel: String,
    onPrimary: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Box(Modifier.padding(24.dp), contentAlignment = Alignment.Center) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Icon(Icons.Filled.Lock, contentDescription = null, modifier = Modifier.size(56.dp))
                Text(stringResource(R.string.app_name), style = MaterialTheme.typography.headlineMedium)
                Text(message, textAlign = TextAlign.Center)
                Button(onClick = onPrimary) { Text(primaryLabel) }
            }
        }
    }
}

private fun showPrompt(
    activity: FragmentActivity,
    title: String,
    subtitle: String,
    onSuccess: () -> Unit,
    onFailure: () -> Unit,
) {
    val prompt = BiometricPrompt(
        activity,
        ContextCompat.getMainExecutor(activity),
        object : BiometricPrompt.AuthenticationCallback() {
            override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) = onSuccess()
            override fun onAuthenticationError(errorCode: Int, errString: CharSequence) = onFailure()
        },
    )
    val info = BiometricPrompt.PromptInfo.Builder()
        .setTitle(title)
        .setSubtitle(subtitle)
        .setAllowedAuthenticators(APP_LOCK_AUTHENTICATORS)
        .build()
    prompt.authenticate(info)
}
