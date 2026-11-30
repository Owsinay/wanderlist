package com.wanderlist.data.fake

import com.wanderlist.ui.lock.BiometricAvailability
import com.wanderlist.ui.lock.BiometricStatus

class FakeBiometricAvailability(var status: BiometricStatus = BiometricStatus.AVAILABLE) : BiometricAvailability {
    override fun check(): BiometricStatus = status
}
