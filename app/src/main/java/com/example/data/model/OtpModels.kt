package com.example.data.model

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class OtpVerifyRequest(
    @Json(name = "otp") val otp: String,
    @Json(name = "device_id") val deviceId: String,
    @Json(name = "app_version") val appVersion: String = "1.0"
)

@JsonClass(generateAdapter = true)
data class OtpVerifyResponse(
    @Json(name = "success") val success: Boolean = false,
    @Json(name = "message") val message: String = "",
    @Json(name = "token") val token: String? = null,
    @Json(name = "plan") val plan: String? = null,
    @Json(name = "expires_at") val expiresAt: Long? = null,
    @Json(name = "server_time") val serverTime: Long? = null
)

@JsonClass(generateAdapter = true)
data class ServerHealthResponse(
    @Json(name = "success") val success: Boolean = false,
    @Json(name = "status") val status: String = "unknown",
    @Json(name = "service") val service: String = "",
    @Json(name = "version") val version: String = "",
    @Json(name = "server_time") val serverTime: Long? = null
)

data class VerifiedSession(
    val token: String,
    val plan: String,
    val expiresAtEpochSec: Long,
    val verifiedAtEpochSec: Long,
    val maskedOtp: String
) {
    fun isExpired(nowEpochSec: Long = System.currentTimeMillis() / 1000L): Boolean {
        return expiresAtEpochSec > 0L && nowEpochSec >= expiresAtEpochSec
    }
}

sealed interface ServerHealthState {
    data object Checking : ServerHealthState
    data class Online(val latencyMs: Long, val serverVersion: String) : ServerHealthState
    data class Offline(val reason: String) : ServerHealthState
}

enum class AppleUsbMode(val label: String) {
    NORMAL("iOS Normal Mode"),
    RECOVERY("Recovery Mode (iBoot)"),
    DFU("DFU Mode"),
    APPLE_OTHER("Apple USB Device"),
    NON_APPLE("Non-Apple USB Device")
}

data class ConnectedUsbDevice(
    val deviceName: String,
    val productName: String,
    val manufacturerName: String,
    val vendorId: Int,
    val productId: Int,
    val isApple: Boolean,
    val mode: AppleUsbMode,
    val hasPermission: Boolean
) {
    val vendorHex: String get() = "0x%04X".format(vendorId)
    val productHex: String get() = "0x%04X".format(productId)
}

enum class EraseProtocol(
    val id: String,
    val title: String,
    val subtitle: String,
    val requiredMode: String,
    val riskTag: String
) {
    QUICK_ERASE(
        id = "quick_erase",
        title = "Standard Factory Erase",
        subtitle = "Prepares full user data & settings wipe via Apple USB handshake",
        requiredMode = "Normal / Recovery",
        riskTag = "ERASE"
    ),
    DEEP_DFU_WIPE(
        id = "deep_dfu",
        title = "Deep Recovery / DFU Wipe",
        subtitle = "Targets devices in Recovery (0x1281) or DFU (0x1227) state",
        requiredMode = "Recovery / DFU",
        riskTag = "DEEP"
    ),
    EXIT_RECOVERY(
        id = "exit_recovery",
        title = "Exit Recovery Loop",
        subtitle = "Sends USB reboot probe to exit stuck Recovery Mode screen",
        requiredMode = "Recovery Mode",
        riskTag = "SAFE"
    ),
    USB_DIAGNOSTICS(
        id = "usb_diag",
        title = "USB Bus & VID/PID Probe",
        subtitle = "Reads live Android OTG USB descriptors and Apple mode flags",
        requiredMode = "Any USB OTG",
        riskTag = "DIAG"
    )
}

enum class LogSeverity { INFO, SUCCESS, WARNING, ERROR }

data class TerminalLogEntry(
    val id: Long,
    val timestamp: String,
    val message: String,
    val severity: LogSeverity
)
