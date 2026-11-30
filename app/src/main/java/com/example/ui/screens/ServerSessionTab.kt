package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.NetworkCheck
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.components.GlassPanel
import com.example.ui.components.LiveServerStatusChip
import com.example.ui.components.WhatsAppGetOtpButton
import com.example.ui.components.openWhatsAppForOtp
import com.example.ui.theme.AlertCrimson
import com.example.ui.theme.CrimsonContainer
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.NeonMint
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.viewmodel.EraserUiState
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun ServerSessionTab(
    uiState: EraserUiState,
    onRefreshServer: () -> Unit,
    onLockSession: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val session = uiState.session

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Text(
                text = stringResource(R.string.session_title),
                style = MaterialTheme.typography.headlineSmall,
                color = TextPrimary
            )
        }

        // Verified License Card
        item {
            GlassPanel(accentBorder = NeonMint) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Verified,
                            contentDescription = null,
                            tint = NeonMint,
                            modifier = Modifier.size(26.dp)
                        )
                        Column {
                            Text(
                                text = "OTP Session Verified",
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary
                            )
                            Text(
                                text = "AB iPhone Eraser · Version 1.0",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(NeonMint.copy(alpha = 0.16f))
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = session?.plan ?: "PRO",
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.labelSmall,
                            color = NeonMint
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                SessionInfoRow("Hardware ID", uiState.deviceId)
                SessionInfoRow("OTP Verified", session?.maskedOtp ?: "••••••")
                SessionInfoRow(
                    "Session Valid Until",
                    formatEpochTime(session?.expiresAtEpochSec ?: 0L)
                )
            }
        }

        // Private Cloud Verification Status Card (No URL exposed)
        item {
            GlassPanel(accentBorder = ElectricCyan) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CloudDone,
                        contentDescription = null,
                        tint = ElectricCyan,
                        modifier = Modifier.size(22.dp)
                    )
                    Text(
                        text = "Verification Server Status",
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                LiveServerStatusChip(
                    healthState = uiState.serverHealth,
                    onRefresh = onRefreshServer
                )

                Spacer(modifier = Modifier.height(10.dp))

                Text(
                    text = "Encrypted HTTPS verification channel is configured privately inside the application.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )

                Spacer(modifier = Modifier.height(14.dp))

                Surface(
                    onClick = onRefreshServer,
                    shape = RoundedCornerShape(12.dp),
                    color = ObsidianElevated,
                    border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("test_server_button")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.NetworkCheck,
                            contentDescription = null,
                            tint = ElectricCyan,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.session_ping_button),
                            style = MaterialTheme.typography.labelLarge,
                            color = TextPrimary
                        )
                    }
                }
            }
        }

        // WhatsApp Support Button
        item {
            WhatsAppGetOtpButton(
                onClick = { openWhatsAppForOtp(context, uiState.deviceId) }
            )
        }

        // Lock & Sign Out
        item {
            Surface(
                onClick = onLockSession,
                shape = RoundedCornerShape(16.dp),
                color = CrimsonContainer.copy(alpha = 0.7f),
                border = BorderStroke(1.dp, AlertCrimson.copy(alpha = 0.65f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp)
                    .testTag("lock_session_button")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Lock,
                        contentDescription = stringResource(R.string.cd_lock_session),
                        tint = AlertCrimson,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.session_lock_button),
                        style = MaterialTheme.typography.labelLarge,
                        color = TextPrimary
                    )
                }
            }
        }
    }
}

@Composable
private fun SessionInfoRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 5.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = TextSecondary
        )
        Text(
            text = value,
            fontFamily = JetBrainsMonoFontFamily,
            fontWeight = FontWeight.Medium,
            style = MaterialTheme.typography.labelSmall,
            color = TextPrimary
        )
    }
}

private fun formatEpochTime(epochSec: Long): String {
    if (epochSec <= 0L) return "Active Session"
    val formatter = SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.US)
    return formatter.format(Date(epochSec * 1000L))
}
