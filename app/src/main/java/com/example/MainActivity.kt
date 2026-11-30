package com.example

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.screens.AnimatedSplashScreen
import com.example.ui.screens.EraserDashboardScreen
import com.example.ui.screens.OtpVerificationScreen
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.viewmodel.EraserViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        )
        setContent {
            MyApplicationTheme {
                AbIphoneEraserApp()
            }
        }
    }
}

private enum class AppRootStage {
    SPLASH,
    OTP_GATE,
    DASHBOARD
}

@Composable
fun AbIphoneEraserApp(
    viewModel: EraserViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var splashCompleted by rememberSaveable { mutableStateOf(false) }

    val stage = when {
        !splashCompleted || uiState.isInitializing -> AppRootStage.SPLASH
        uiState.isUnlocked -> AppRootStage.DASHBOARD
        else -> AppRootStage.OTP_GATE
    }

    AnimatedContent(
        targetState = stage,
        transitionSpec = {
            (fadeIn(tween(380)) + scaleIn(initialScale = 0.96f, animationSpec = tween(380)))
                .togetherWith(fadeOut(tween(260)))
        },
        label = "app_root_transition"
    ) { currentStage ->
        when (currentStage) {
            AppRootStage.SPLASH -> {
                AnimatedSplashScreen(
                    onSplashFinished = { splashCompleted = true }
                )
            }
            AppRootStage.DASHBOARD -> {
                EraserDashboardScreen(
                    uiState = uiState,
                    onSelectTab = viewModel::selectTab,
                    onScanUsb = { viewModel.scanUsbDevices(silent = false) },
                    onSelectProtocol = viewModel::selectProtocol,
                    onExecuteProtocol = viewModel::executeSelectedProtocol,
                    onClearLogs = viewModel::clearLogs,
                    onSelectSeries = viewModel::selectModelSeries,
                    onStartGuideTimer = viewModel::startGuideTimer,
                    onStopGuideTimer = viewModel::stopGuideTimer,
                    onRefreshServer = viewModel::checkServerHealth,
                    onLockSession = viewModel::lockAndSignOut
                )
            }
            AppRootStage.OTP_GATE -> {
                OtpVerificationScreen(
                    uiState = uiState,
                    onOtpChanged = viewModel::onOtpChanged,
                    onVerifyOtp = viewModel::verifyOtp,
                    onClearOtp = viewModel::clearOtp,
                    onPasteOtp = viewModel::pasteOtp,
                    onRefreshServer = viewModel::checkServerHealth
                )
            }
        }
    }
}
