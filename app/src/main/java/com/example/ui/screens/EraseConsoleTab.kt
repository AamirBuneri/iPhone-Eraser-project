package com.example.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.PhoneIphone
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material.icons.rounded.Usb
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.ConnectedUsbDevice
import com.example.data.model.EraseProtocol
import com.example.data.model.LogSeverity
import com.example.data.model.TerminalLogEntry
import com.example.ui.components.GlassPanel
import com.example.ui.components.PrimaryCyanActionButton
import com.example.ui.theme.AlertCrimson
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.NeonMint
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianCard
import com.example.ui.theme.ObsidianDeep
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.SignalAmber
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.viewmodel.EraserUiState

@Composable
fun EraseConsoleTab(
    uiState: EraserUiState,
    onScanUsb: () -> Unit,
    onSelectProtocol: (EraseProtocol) -> Unit,
    onExecuteProtocol: () -> Unit,
    onClearLogs: () -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Real USB OTG Apple Device Scanner Card
        item {
            UsbDeviceRadarCard(
                appleDevice = uiState.connectedAppleDevice,
                totalUsbCount = uiState.usbDevices.size,
                isScanning = uiState.isScanningUsb,
                onScanUsb = onScanUsb
            )
        }

        // Erase & Utility Protocols
        item {
            Text(
                text = stringResource(R.string.console_modes_title),
                style = MaterialTheme.typography.titleMedium,
                color = TextPrimary
            )
        }

        items(EraseProtocol.entries) { protocol ->
            ProtocolOptionCard(
                protocol = protocol,
                selected = uiState.selectedProtocol == protocol,
                enabled = !uiState.isProtocolRunning,
                onClick = { onSelectProtocol(protocol) }
            )
        }

        // Execute Button & Progress Bar
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                val animatedProgress by animateFloatAsState(
                    targetValue = uiState.protocolProgress,
                    animationSpec = tween(durationMillis = 320),
                    label = "protocol_progress"
                )
                if (uiState.isProtocolRunning || uiState.protocolProgress > 0f) {
                    LinearProgressIndicator(
                        progress = { animatedProgress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(50)),
                        color = ElectricCyan,
                        trackColor = ObsidianElevated
                    )
                }

                PrimaryCyanActionButton(
                    text = "${stringResource(R.string.console_run_action)}: ${uiState.selectedProtocol.title}",
                    isLoading = uiState.isProtocolRunning,
                    enabled = !uiState.isProtocolRunning,
                    onClick = onExecuteProtocol,
                    modifier = Modifier.testTag("execute_protocol_button")
                )
            }
        }

        // Live Telemetry Terminal
        item {
            TerminalConsoleCard(
                logs = uiState.terminalLogs,
                onClear = onClearLogs
            )
        }
    }
}

@Composable
private fun UsbDeviceRadarCard(
    appleDevice: ConnectedUsbDevice?,
    totalUsbCount: Int,
    isScanning: Boolean,
    onScanUsb: () -> Unit
) {
    val radarTransition = rememberInfiniteTransition(label = "usb_radar")
    val radarAngle by radarTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (isScanning) 1100 else 3600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "radar_angle"
    )
    val ringPulse by radarTransition.animateFloat(
        initialValue = 0.4f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1600),
            repeatMode = RepeatMode.Reverse
        ),
        label = "ring_pulse"
    )

    val accent = when {
        appleDevice != null -> NeonMint
        totalUsbCount > 0 -> SignalAmber
        else -> ElectricCyan
    }

    val statusTitle = when {
        appleDevice != null -> stringResource(R.string.console_usb_connected)
        totalUsbCount > 0 -> stringResource(R.string.console_usb_other)
        else -> stringResource(R.string.console_usb_waiting)
    }

    GlassPanel(accentBorder = accent) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Box(
                modifier = Modifier.size(74.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val radius = size.minDimension / 2f
                    drawCircle(
                        color = accent.copy(alpha = 0.14f),
                        radius = radius
                    )
                    drawCircle(
                        color = accent.copy(alpha = 0.35f * ringPulse),
                        radius = radius * 0.85f,
                        style = Stroke(width = 1.6f)
                    )
                    drawArc(
                        brush = Brush.sweepGradient(
                            colors = listOf(Color.Transparent, accent)
                        ),
                        startAngle = radarAngle,
                        sweepAngle = 110f,
                        useCenter = false,
                        style = Stroke(width = 3.2f, cap = StrokeCap.Round)
                    )
                }
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(ObsidianDeep.copy(alpha = 0.85f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (appleDevice != null) Icons.Rounded.PhoneIphone else Icons.Rounded.Usb,
                        contentDescription = stringResource(R.string.cd_usb_radar),
                        tint = accent,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = statusTitle,
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary
                )
                if (appleDevice != null) {
                    Text(
                        text = "${appleDevice.productName} · ${appleDevice.mode.label}",
                        style = MaterialTheme.typography.bodySmall,
                        color = NeonMint
                    )
                    Text(
                        text = "VID ${appleDevice.vendorHex} · PID ${appleDevice.productHex}",
                        fontFamily = JetBrainsMonoFontFamily,
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary
                    )
                } else {
                    Text(
                        text = "Attach iPhone via USB-C / OTG cable to read live Apple USB descriptors (VID 0x05AC).",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        Surface(
            onClick = onScanUsb,
            enabled = !isScanning,
            shape = RoundedCornerShape(12.dp),
            color = ObsidianElevated,
            border = BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .testTag("scan_usb_button")
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Refresh,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (isScanning) "Scanning USB Host Bus…" else stringResource(R.string.console_scan_usb),
                    style = MaterialTheme.typography.labelLarge,
                    color = TextPrimary
                )
            }
        }
    }
}

@Composable
private fun ProtocolOptionCard(
    protocol: EraseProtocol,
    selected: Boolean,
    enabled: Boolean,
    onClick: () -> Unit
) {
    val borderColor by animateColorAsState(
        targetValue = if (selected) ElectricCyan else ObsidianBorder,
        animationSpec = tween(200),
        label = "protocol_border"
    )
    val tagColor = when (protocol.riskTag) {
        "ERASE" -> AlertCrimson
        "DEEP" -> SignalAmber
        "SAFE" -> NeonMint
        else -> ElectricCyan
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(
                if (selected) ElectricCyan.copy(alpha = 0.11f) else ObsidianCard.copy(alpha = 0.85f)
            )
            .border(
                width = if (selected) 1.5.dp else 1.dp,
                color = borderColor,
                shape = RoundedCornerShape(18.dp)
            )
            .clickable(enabled = enabled, onClick = onClick)
            .padding(15.dp)
            .testTag("protocol_${protocol.id}"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(tagColor.copy(alpha = 0.14f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = if (selected) Icons.Rounded.PlayArrow else Icons.Rounded.Security,
                contentDescription = null,
                tint = tagColor,
                modifier = Modifier.size(20.dp)
            )
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = protocol.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = TextPrimary
                )
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(tagColor.copy(alpha = 0.18f))
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = protocol.riskTag,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = tagColor
                    )
                }
            }
            Text(
                text = protocol.subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary
            )
            Text(
                text = "Target: ${protocol.requiredMode}",
                fontFamily = JetBrainsMonoFontFamily,
                style = MaterialTheme.typography.labelSmall,
                color = TextMuted
            )
        }
    }
}

@Composable
private fun TerminalConsoleCard(
    logs: List<TerminalLogEntry>,
    onClear: () -> Unit
) {
    GlassPanel(
        accentBorder = ObsidianBorder,
        contentPadding = PaddingValues(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Terminal,
                    contentDescription = null,
                    tint = ElectricCyan,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = stringResource(R.string.console_terminal_title),
                    style = MaterialTheme.typography.titleSmall,
                    color = TextPrimary
                )
            }
            Surface(
                onClick = onClear,
                shape = RoundedCornerShape(8.dp),
                color = ObsidianElevated,
                modifier = Modifier.testTag("clear_logs_button")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteSweep,
                        contentDescription = null,
                        tint = TextSecondary,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = stringResource(R.string.console_clear_logs),
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(ObsidianDeep)
                .border(1.dp, ObsidianBorder.copy(alpha = 0.6f), RoundedCornerShape(14.dp))
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (logs.isEmpty()) {
                Text(
                    text = "> Ready. Waiting for USB OTG command…",
                    fontFamily = JetBrainsMonoFontFamily,
                    style = MaterialTheme.typography.labelSmall,
                    color = TextMuted
                )
            } else {
                logs.takeLast(10).forEach { entry ->
                    val color = when (entry.severity) {
                        LogSeverity.INFO -> TextSecondary
                        LogSeverity.SUCCESS -> NeonMint
                        LogSeverity.WARNING -> SignalAmber
                        LogSeverity.ERROR -> AlertCrimson
                    }
                    Text(
                        text = "[${entry.timestamp}] ${entry.message}",
                        fontFamily = JetBrainsMonoFontFamily,
                        style = MaterialTheme.typography.labelSmall,
                        color = color
                    )
                }
            }
        }
    }
}
