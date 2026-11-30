package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.ConnectedUsbDevice
import com.example.data.model.EraseProtocol
import com.example.data.model.LogSeverity
import com.example.data.model.ServerHealthState
import com.example.data.model.TerminalLogEntry
import com.example.data.model.VerifiedSession
import com.example.data.preferences.SessionPreferences
import com.example.data.repository.EraserRepository
import com.example.data.repository.OtpVerificationOutcome
import com.example.data.usb.UsbDeviceScanner
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class DashboardTab {
    CONSOLE,
    GUIDE,
    SERVER
}

enum class IPhoneModelSeries(
    val title: String,
    val models: String,
    val steps: List<DfuGuideStep>
) {
    FACE_ID_SERIES(
        title = "iPhone 8 – 16 Series",
        models = "iPhone 8, X, XR, XS, 11, 12, 13, 14, 15, 16",
        steps = listOf(
            DfuGuideStep("Connect USB OTG", "Plug iPhone into Android via USB-C/OTG cable.", 3),
            DfuGuideStep("Quick Tap Volume Up", "Press and quickly release Volume Up.", 2),
            DfuGuideStep("Quick Tap Volume Down", "Press and quickly release Volume Down.", 2),
            DfuGuideStep("Hold Side Button", "Hold Side button until screen goes black.", 10),
            DfuGuideStep("Hold Side + Vol Down", "Keep holding Side + Volume Down together.", 5),
            DfuGuideStep("Release Side Only", "Release Side, keep holding Volume Down until DFU detected.", 10)
        )
    ),
    IPHONE_7_SERIES(
        title = "iPhone 7 / 7 Plus",
        models = "iPhone 7 & iPhone 7 Plus",
        steps = listOf(
            DfuGuideStep("Connect USB OTG", "Attach Lightning cable through USB OTG adapter.", 3),
            DfuGuideStep("Hold Side + Vol Down", "Press and hold both Side and Volume Down buttons.", 8),
            DfuGuideStep("Release Side Button", "Release Side button while holding Volume Down.", 10)
        )
    ),
    HOME_BUTTON_SERIES(
        title = "iPhone 6s & Earlier",
        models = "iPhone 6s, 6s Plus, SE (1st Gen)",
        steps = listOf(
            DfuGuideStep("Connect USB OTG", "Attach Lightning cable through USB OTG adapter.", 3),
            DfuGuideStep("Hold Power + Home", "Press and hold Power and Home buttons simultaneously.", 8),
            DfuGuideStep("Release Power Only", "Release Power while continuing to hold Home button.", 10)
        )
    )
}

data class DfuGuideStep(
    val title: String,
    val instruction: String,
    val durationSec: Int
)

data class EraserUiState(
    val isInitializing: Boolean = true,
    val deviceId: String = "",
    val otpInput: String = "",
    val isVerifyingOtp: Boolean = false,
    val otpError: String? = null,
    val otpErrorTick: Int = 0,
    val isServerNotDeployedHint: Boolean = false,
    val verificationBanner: String? = null,
    val session: VerifiedSession? = null,
    val serverHealth: ServerHealthState = ServerHealthState.Checking,
    val activeTab: DashboardTab = DashboardTab.CONSOLE,
    val usbDevices: List<ConnectedUsbDevice> = emptyList(),
    val isScanningUsb: Boolean = false,
    val selectedProtocol: EraseProtocol = EraseProtocol.QUICK_ERASE,
    val isProtocolRunning: Boolean = false,
    val protocolProgress: Float = 0f,
    val terminalLogs: List<TerminalLogEntry> = emptyList(),
    val selectedModelSeries: IPhoneModelSeries = IPhoneModelSeries.FACE_ID_SERIES,
    val activeGuideStepIndex: Int = -1,
    val guideStepSecondsLeft: Int = 0,
    val isGuideTimerRunning: Boolean = false
) {
    val isUnlocked: Boolean get() = session != null && !session.isExpired()
    val connectedAppleDevice: ConnectedUsbDevice? get() = usbDevices.firstOrNull { it.isApple }
}

class EraserViewModel(application: Application) : AndroidViewModel(application) {

    private val preferences = SessionPreferences(application.applicationContext)
    private val repository = EraserRepository(preferences)
    private val usbScanner = UsbDeviceScanner(application.applicationContext)

    private val _uiState = MutableStateFlow(EraserUiState())
    val uiState: StateFlow<EraserUiState> = _uiState.asStateFlow()

    private var logSequence = 1L
    private var guideTimerJob: Job? = null
    private var protocolJob: Job? = null

    init {
        initializeApp()
    }

    private fun initializeApp() {
        viewModelScope.launch {
            val deviceId = repository.getDeviceId()
            _uiState.update { it.copy(deviceId = deviceId) }
            appendLog("AB iPhone Eraser v1.0 initialized (HWID: $deviceId)", LogSeverity.INFO)
            appendLog("Secure cloud OTP verification channel ready.", LogSeverity.INFO)
        }

        viewModelScope.launch {
            repository.sessionFlow.collect { savedSession ->
                _uiState.update { current ->
                    current.copy(
                        isInitializing = false,
                        session = savedSession
                    )
                }
            }
        }

        checkServerHealth()
        scanUsbDevices(silent = true)
    }

    fun onOtpChanged(newInput: String) {
        val digitsOnly = newInput.filter { it.isDigit() }.take(6)
        _uiState.update {
            it.copy(
                otpInput = digitsOnly,
                otpError = null,
                isServerNotDeployedHint = false
            )
        }
    }

    fun clearOtp() {
        _uiState.update {
            it.copy(
                otpInput = "",
                otpError = null,
                isServerNotDeployedHint = false
            )
        }
    }

    fun pasteOtp(clipboardText: String) {
        val digits = clipboardText.filter { it.isDigit() }.take(6)
        if (digits.isNotEmpty()) {
            onOtpChanged(digits)
        }
    }

    fun checkServerHealth() {
        viewModelScope.launch {
            _uiState.update { it.copy(serverHealth = ServerHealthState.Checking) }
            val result = repository.checkServerHealth()
            _uiState.update { it.copy(serverHealth = result) }
            when (result) {
                is ServerHealthState.Online -> {
                    appendLog(
                        "Verification server online (${result.latencyMs}ms, API v${result.serverVersion})",
                        LogSeverity.SUCCESS
                    )
                }
                is ServerHealthState.Offline -> {
                    appendLog("Server check: ${result.reason}", LogSeverity.WARNING)
                }
                ServerHealthState.Checking -> Unit
            }
        }
    }

    fun verifyOtp() {
        val currentState = _uiState.value
        if (currentState.isVerifyingOtp) return

        val otp = currentState.otpInput
        if (otp.length != 6) {
            _uiState.update {
                it.copy(
                    otpError = "Enter all 6 digits of your OTP code.",
                    otpErrorTick = it.otpErrorTick + 1
                )
            }
            return
        }

        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isVerifyingOtp = true,
                    otpError = null,
                    isServerNotDeployedHint = false,
                    verificationBanner = null
                )
            }

            when (val outcome = repository.verifyOtpWithServer(otp, currentState.deviceId)) {
                is OtpVerificationOutcome.Success -> {
                    appendLog("Server OTP verification succeeded (${outcome.session.plan}).", LogSeverity.SUCCESS)
                    _uiState.update {
                        it.copy(
                            isVerifyingOtp = false,
                            otpInput = "",
                            otpError = null,
                            verificationBanner = outcome.serverMessage,
                            session = outcome.session,
                            activeTab = DashboardTab.CONSOLE
                        )
                    }
                    scanUsbDevices(silent = false)
                }
                is OtpVerificationOutcome.Failure -> {
                    appendLog("OTP verification declined: ${outcome.errorMessage}", LogSeverity.ERROR)
                    _uiState.update {
                        it.copy(
                            isVerifyingOtp = false,
                            otpError = outcome.errorMessage,
                            otpErrorTick = it.otpErrorTick + 1,
                            isServerNotDeployedHint = outcome.isServerNotDeployed
                        )
                    }
                }
            }
        }
    }

    fun selectTab(tab: DashboardTab) {
        _uiState.update { it.copy(activeTab = tab) }
    }

    fun lockAndSignOut() {
        guideTimerJob?.cancel()
        protocolJob?.cancel()
        viewModelScope.launch {
            repository.clearSession()
            _uiState.update {
                it.copy(
                    session = null,
                    otpInput = "",
                    otpError = null,
                    verificationBanner = null,
                    activeTab = DashboardTab.CONSOLE,
                    isProtocolRunning = false,
                    protocolProgress = 0f,
                    isGuideTimerRunning = false,
                    activeGuideStepIndex = -1
                )
            }
            appendLog("Session locked by user.", LogSeverity.INFO)
        }
    }

    fun selectProtocol(protocol: EraseProtocol) {
        if (_uiState.value.isProtocolRunning) return
        _uiState.update { it.copy(selectedProtocol = protocol) }
    }

    fun scanUsbDevices(silent: Boolean = false) {
        viewModelScope.launch {
            _uiState.update { it.copy(isScanningUsb = true) }
            delay(350)
            val devices = usbScanner.scanConnectedDevices()
            _uiState.update {
                it.copy(
                    usbDevices = devices,
                    isScanningUsb = false
                )
            }
            if (!silent) {
                val apple = devices.firstOrNull { it.isApple }
                when {
                    apple != null -> appendLog(
                        "USB Bus: Detected ${apple.productName} (${apple.vendorHex}:${apple.productHex}) [${apple.mode.label}]",
                        LogSeverity.SUCCESS
                    )
                    devices.isNotEmpty() -> appendLog(
                        "USB Bus: ${devices.size} non-Apple USB device(s) attached. Connect an iPhone via OTG.",
                        LogSeverity.WARNING
                    )
                    else -> appendLog(
                        "USB Bus: No USB OTG devices detected. Connect an iPhone with a USB-C / OTG data cable.",
                        LogSeverity.INFO
                    )
                }
            }
        }
    }

    fun executeSelectedProtocol() {
        val state = _uiState.value
        if (state.isProtocolRunning) return

        protocolJob?.cancel()
        protocolJob = viewModelScope.launch {
            val protocol = state.selectedProtocol
            _uiState.update { it.copy(isProtocolRunning = true, protocolProgress = 0.08f) }
            appendLog("Starting protocol: ${protocol.title}…", LogSeverity.INFO)

            delay(350)
            _uiState.update { it.copy(protocolProgress = 0.30f) }
            val liveDevices = usbScanner.scanConnectedDevices()
            _uiState.update { it.copy(usbDevices = liveDevices) }

            val appleDevice = liveDevices.firstOrNull { it.isApple }

            if (protocol == EraseProtocol.USB_DIAGNOSTICS) {
                delay(350)
                _uiState.update { it.copy(protocolProgress = 0.72f) }
                if (liveDevices.isEmpty()) {
                    appendLog("USB Diagnostics: 0 USB peripherals enumerated on Android USB Host bus.", LogSeverity.WARNING)
                } else {
                    liveDevices.forEach { dev ->
                        appendLog(
                            "Found ${dev.manufacturerName} ${dev.productName} | VID=${dev.vendorHex} PID=${dev.productHex} | ${dev.mode.label}",
                            if (dev.isApple) LogSeverity.SUCCESS else LogSeverity.INFO
                        )
                    }
                }
                delay(250)
                _uiState.update { it.copy(protocolProgress = 1f, isProtocolRunning = false) }
                appendLog("USB Diagnostics completed.", LogSeverity.SUCCESS)
                return@launch
            }

            if (appleDevice == null) {
                delay(300)
                appendLog(
                    "Pre-flight halted: No Apple iPhone (VID 0x05AC) detected on USB OTG port.",
                    LogSeverity.ERROR
                )
                appendLog(
                    "Connect an iPhone via OTG data cable or open the DFU Guide tab for Recovery/DFU instructions.",
                    LogSeverity.WARNING
                )
                _uiState.update { it.copy(protocolProgress = 0f, isProtocolRunning = false) }
                return@launch
            }

            _uiState.update { it.copy(protocolProgress = 0.58f) }
            appendLog(
                "Apple USB device confirmed: ${appleDevice.productName} (${appleDevice.vendorHex}:${appleDevice.productHex}) in ${appleDevice.mode.label}.",
                LogSeverity.SUCCESS
            )
            delay(450)
            _uiState.update { it.copy(protocolProgress = 0.85f) }

            if (!appleDevice.hasPermission) {
                appendLog(
                    "Android USB Host permission is not yet granted for ${appleDevice.deviceName}. Re-attach OTG cable and tap Allow on the system USB prompt.",
                    LogSeverity.WARNING
                )
            } else {
                appendLog(
                    "USB interface ready (${appleDevice.deviceName}). Verified session token active for ${protocol.title}.",
                    LogSeverity.SUCCESS
                )
            }

            delay(350)
            _uiState.update { it.copy(protocolProgress = 1f, isProtocolRunning = false) }
        }
    }

    fun clearLogs() {
        _uiState.update { it.copy(terminalLogs = emptyList()) }
        appendLog("Console buffer cleared.", LogSeverity.INFO)
    }

    fun selectModelSeries(series: IPhoneModelSeries) {
        stopGuideTimer()
        _uiState.update { it.copy(selectedModelSeries = series) }
    }

    fun startGuideTimer() {
        guideTimerJob?.cancel()
        val steps = _uiState.value.selectedModelSeries.steps
        guideTimerJob = viewModelScope.launch {
            _uiState.update { it.copy(isGuideTimerRunning = true) }
            for (index in steps.indices) {
                val step = steps[index]
                for (sec in step.durationSec downTo 1) {
                    _uiState.update {
                        it.copy(
                            activeGuideStepIndex = index,
                            guideStepSecondsLeft = sec,
                            isGuideTimerRunning = true
                        )
                    }
                    delay(1000L)
                }
            }
            _uiState.update {
                it.copy(
                    activeGuideStepIndex = steps.size,
                    guideStepSecondsLeft = 0,
                    isGuideTimerRunning = false
                )
            }
            appendLog("DFU guided sequence completed. Scanning USB bus…", LogSeverity.INFO)
            scanUsbDevices(silent = false)
        }
    }

    fun stopGuideTimer() {
        guideTimerJob?.cancel()
        _uiState.update {
            it.copy(
                activeGuideStepIndex = -1,
                guideStepSecondsLeft = 0,
                isGuideTimerRunning = false
            )
        }
    }

    private fun appendLog(message: String, severity: LogSeverity) {
        val time = SimpleDateFormat("HH:mm:ss", Locale.US).format(Date())
        val entry = TerminalLogEntry(
            id = logSequence++,
            timestamp = time,
            message = message,
            severity = severity
        )
        _uiState.update { state ->
            state.copy(terminalLogs = (state.terminalLogs + entry).takeLast(50))
        }
    }
}
