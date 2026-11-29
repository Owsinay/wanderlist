package com.wanderlist.ui.lock

import android.content.Context
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricManager.Authenticators.BIOMETRIC_WEAK
import androidx.biometric.BiometricManager.Authenticators.DEVICE_CREDENTIAL
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

/** Czy urządzenie pozwala na uwierzytelnienie (biometria lub blokada ekranu). */
enum class BiometricStatus { AVAILABLE, NO_HARDWARE, NOT_ENROLLED, UNAVAILABLE }

interface BiometricAvailability {
    fun check(): BiometricStatus
}

/** Biometria lub PIN/wzór/hasło urządzenia – dzięki temu blokada działa też bez zapisanego odcisku palca. */
const val APP_LOCK_AUTHENTICATORS = BIOMETRIC_WEAK or DEVICE_CREDENTIAL

@Singleton
class SystemBiometricAvailability @Inject constructor(
    @ApplicationContext private val context: Context,
) : BiometricAvailability {
    override fun check(): BiometricStatus =
        when (BiometricManager.from(context).canAuthenticate(APP_LOCK_AUTHENTICATORS)) {
            BiometricManager.BIOMETRIC_SUCCESS -> BiometricStatus.AVAILABLE
            BiometricManager.BIOMETRIC_ERROR_NO_HARDWARE -> BiometricStatus.NO_HARDWARE
            BiometricManager.BIOMETRIC_ERROR_NONE_ENROLLED -> BiometricStatus.NOT_ENROLLED
            else -> BiometricStatus.UNAVAILABLE
        }
}
