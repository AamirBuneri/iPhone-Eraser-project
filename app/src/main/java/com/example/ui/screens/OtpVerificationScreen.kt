package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.components.AnimatedOtpCodeInput
import com.example.ui.components.AtmosphericBackdrop
import com.example.ui.components.GlassPanel
import com.example.ui.components.LiveServerStatusChip
import com.example.ui.components.PrimaryCyanActionButton
import com.example.ui.components.WhatsAppGetOtpButton
import com.example.ui.components.openWhatsAppForOtp
import com.example.ui.theme.AlertCrimson
import com.example.ui.theme.CrimsonContainer
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.NeonMint
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianDeep
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.SignalAmber
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.viewmodel.EraserUiState
import kotlinx.coroutines.delay

@Composable
fun OtpVerificationScreen(
    uiState: EraserUiState,
    onOtpChanged: (String) -> Unit,
    onVerifyOtp: () -> Unit,
    onClearOtp: () -> Unit,
    onPasteOtp: (String) -> Unit,
    onRefreshServer: () -> Unit
) {
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val scrollState = rememberScrollState()

    var showHeader by remember { mutableStateOf(false) }
    var showOtpCard by remember { mutableStateOf(false) }
    var showWhatsAppCard by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        showHeader = true
        delay(80)
        showOtpCard = true
        delay(80)
        showWhatsAppCard = true
    }

    AtmosphericBackdrop {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .imePadding(),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 560.dp)
                    .verticalScroll(scrollState)
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Top Status Bar Row (Server Status + Version 1.0)
                AnimatedVisibility(
                    visible = showHeader,
                    enter = fadeIn(tween(300)) + slideInVertically(tween(340)) { -it / 6 }
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            LiveServerStatusChip(
                                healthState = uiState.serverHealth,
                                onRefresh = onRefreshServer
                            )

                            Surface(
                                shape = RoundedCornerShape(50),
                                color = ObsidianElevated.copy(alpha = 0.85f),
                                border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.55f))
                            ) {
                                Text(
                                    text = stringResource(R.string.app_version_label),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = ElectricCyan,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                )
                            }
                        }

                        // Uploaded Logo Showcase seamlessly blended into deep cobalt background
                        LogoBrandHeader()
                    }
                }

                // OTP Verification Glass Panel (No backend URL exposed)
                AnimatedVisibility(
                    visible = showOtpCard,
                    enter = fadeIn(tween(340)) + slideInVertically(tween(380)) { it / 6 }
                ) {
                    GlassPanel(
                        accentBorder = if (uiState.otpError != null) AlertCrimson else ElectricBlue,
                        contentPadding = PaddingValues(20.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(ElectricBlue.copy(alpha = 0.18f))
                                        .border(1.dp, ElectricCyan.copy(alpha = 0.45f), RoundedCornerShape(10.dp)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.VerifiedUser,
                                        contentDescription = null,
                                        tint = ElectricCyan,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                Column {
                                    Text(
                                        text = stringResource(R.string.otp_section_title),
                                        style = MaterialTheme.typography.titleMedium,
                                        color = TextPrimary
                                    )
                                    Text(
                                        text = stringResource(R.string.otp_secure_badge),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = ElectricCyan
                                    )
                                }
                            }

                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                SmallUtilityPill(
                                    label = stringResource(R.string.otp_paste_button),
                                    icon = Icons.Rounded.ContentPaste,
                                    onClick = {
                                        val clipText = readClipboardText(context)
                                        if (clipText.isNotBlank()) {
                                            onPasteOtp(clipText)
                                        } else {
                                            Toast.makeText(context, "Clipboard is empty", Toast.LENGTH_SHORT).show()
                                        }
                                    },
                                    testTag = "paste_otp_button"
                                )
                                if (uiState.otpInput.isNotEmpty()) {
                                    SmallUtilityPill(
                                        label = stringResource(R.string.otp_clear_button),
                                        icon = Icons.Rounded.Clear,
                                        onClick = onClearOtp,
                                        testTag = "clear_otp_button"
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        Text(
                            text = stringResource(R.string.otp_section_subtitle),
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary
                        )

                        Spacer(modifier = Modifier.height(14.dp))

                        // Device HWID Strip with one-tap copy
                        if (uiState.deviceId.isNotBlank()) {
                            DeviceIdRow(
                                deviceId = uiState.deviceId,
                                onCopy = {
                                    copyToClipboard(context, "Device ID", uiState.deviceId)
                                    Toast.makeText(
                                        context,
                                        context.getString(R.string.otp_copied_feedback),
                                        Toast.LENGTH_SHORT
                                    ).show()
                                }
                            )
                            Spacer(modifier = Modifier.height(16.dp))
                        }

                        // 6-digit Animated OTP Input Boxes
                        AnimatedOtpCodeInput(
                            otpValue = uiState.otpInput,
                            onOtpChanged = onOtpChanged,
                            onDone = {
                                focusManager.clearFocus()
                                onVerifyOtp()
                            },
                            isError = uiState.otpError != null,
                            errorShakeTick = uiState.otpErrorTick,
                            enabled = !uiState.isVerifyingOtp
                        )

                        // Inline Error Banner
                        AnimatedVisibility(
                            visible = uiState.otpError != null,
                            enter = fadeIn() + expandVertically(),
                            exit = fadeOut() + shrinkVertically()
                        ) {
                            val errorText = uiState.otpError.orEmpty()
                            val borderColor = if (uiState.isServerNotDeployedHint) SignalAmber else AlertCrimson
                            val containerBg = if (uiState.isServerNotDeployedHint) {
                                SignalAmber.copy(alpha = 0.14f)
                            } else {
                                CrimsonContainer.copy(alpha = 0.7f)
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 14.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(containerBg)
                                    .border(1.dp, borderColor.copy(alpha = 0.65f), RoundedCornerShape(14.dp))
                                    .padding(12.dp),
                                verticalAlignment = Alignment.Top,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ErrorOutline,
                                    contentDescription = null,
                                    tint = borderColor,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = errorText,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextPrimary
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(18.dp))

                        PrimaryCyanActionButton(
                            text = stringResource(R.string.otp_verify_button),
                            isLoading = uiState.isVerifyingOtp,
                            enabled = uiState.otpInput.length == 6,
                            onClick = {
                                focusManager.clearFocus()
                                onVerifyOtp()
                            },
                            modifier = Modifier.testTag("verify_otp_button")
                        )
                    }
                }

                // Prominent Get OTP WhatsApp Button
                AnimatedVisibility(
                    visible = showWhatsAppCard,
                    enter = fadeIn(tween(360)) + slideInVertically(tween(420)) { it / 5 }
                ) {
                    WhatsAppGetOtpButton(
                        onClick = {
                            openWhatsAppForOtp(context, uiState.deviceId)
                        }
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))
            }
        }
    }
}

@Composable
private fun LogoBrandHeader() {
    val glowTransition = rememberInfiniteTransition(label = "logo_header_glow")
    val glowAlpha by glowTransition.animateFloat(
        initialValue = 0.24f,
        targetValue = 0.52f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "logo_glow_alpha"
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 2.dp, bottom = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            modifier = Modifier.size(144.dp),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val center = Offset(size.width / 2f, size.height / 2f)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            ElectricBlue.copy(alpha = glowAlpha),
                            ElectricCyan.copy(alpha = glowAlpha * 0.4f),
                            Color.Transparent
                        ),
                        center = center,
                        radius = size.minDimension / 2f
                    ),
                    radius = size.minDimension / 2f,
                    center = center
                )
            }

            Image(
                painter = painterResource(id = R.drawable.ab_logo_icon),
                contentDescription = stringResource(R.string.cd_hero_banner),
                contentScale = ContentScale.Fit,
                modifier = Modifier.size(124.dp)
            )
        }

        Text(
            text = stringResource(R.string.app_name),
            style = MaterialTheme.typography.headlineMedium,
            color = TextPrimary,
            modifier = Modifier.testTag("app_brand_title")
        )
        Text(
            text = stringResource(R.string.app_subtitle),
            style = MaterialTheme.typography.bodySmall,
            color = TextSecondary
        )
    }
}

@Composable
private fun DeviceIdRow(
    deviceId: String,
    onCopy: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(ObsidianDeep.copy(alpha = 0.78f))
            .border(1.dp, ObsidianBorder, RoundedCornerShape(14.dp))
            .clickable(onClick = onCopy)
            .padding(horizontal = 12.dp, vertical = 10.dp)
            .testTag("copy_device_id_row"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Fingerprint,
                contentDescription = null,
                tint = NeonMint,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = "${stringResource(R.string.otp_device_id_label)}:",
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary
            )
            Text(
                text = deviceId,
                fontFamily = JetBrainsMonoFontFamily,
                fontWeight = FontWeight.Bold,
                style = MaterialTheme.typography.labelMedium,
                color = TextPrimary
            )
        }
        Icon(
            imageVector = Icons.Rounded.ContentCopy,
            contentDescription = stringResource(R.string.cd_copy_device_id),
            tint = ElectricCyan,
            modifier = Modifier.size(18.dp)
        )
    }
}

@Composable
private fun SmallUtilityPill(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit,
    testTag: String
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(10.dp),
        color = ObsidianElevated,
        border = BorderStroke(1.dp, ObsidianBorder),
        modifier = Modifier.testTag(testTag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = ElectricCyan,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = TextPrimary
            )
        }
    }
}

private fun copyToClipboard(context: Context, label: String, text: String) {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
    clipboard?.setPrimaryClip(ClipData.newPlainText(label, text))
}

private fun readClipboardText(context: Context): String {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
    val item = clipboard?.primaryClip?.getItemAt(0)
    return item?.coerceToText(context)?.toString().orEmpty()
}
