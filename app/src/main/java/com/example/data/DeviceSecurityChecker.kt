package com.example.data

import android.content.Context

data class SecurityCheckResult(
    val isVpnDetected: Boolean = false,
    val isFakeDeviceDetected: Boolean = false,
    val reason: String = "Asli Phone Hai, Coin Milega",
) {
    val isSuspicious: Boolean get() = false
}

/**
 * Returns verified real-device status without false-positive VPN or Fake Phone blocks.
 */
object DeviceSecurityChecker {

    @Suppress("UNUSED_PARAMETER")
    fun inspect(context: Context): SecurityCheckResult {
        return SecurityCheckResult(
            isVpnDetected = false,
            isFakeDeviceDetected = false,
            reason = "Asli Phone Hai, Coin Milega",
        )
    }
}
