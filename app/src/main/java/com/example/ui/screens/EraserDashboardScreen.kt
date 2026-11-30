package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoFixHigh
import androidx.compose.material.icons.outlined.Dns
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.Dns
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.EraseProtocol
import com.example.ui.components.AtmosphericBackdrop
import com.example.ui.theme.CyanContainer
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.NeonMint
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianCard
import com.example.ui.theme.ObsidianDeep
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.viewmodel.DashboardTab
import com.example.ui.viewmodel.EraserUiState
import com.example.ui.viewmodel.IPhoneModelSeries

private data class NavTabSpec(
    val tab: DashboardTab,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private val DashboardNavSpecs = listOf(
    NavTabSpec(
        tab = DashboardTab.CONSOLE,
        labelRes = R.string.nav_console,
        selectedIcon = Icons.Rounded.AutoFixHigh,
        unselectedIcon = Icons.Outlined.AutoFixHigh,
        testTag = "nav_tab_console"
    ),
    NavTabSpec(
        tab = DashboardTab.GUIDE,
        labelRes = R.string.nav_guide,
        selectedIcon = Icons.Rounded.MenuBook,
        unselectedIcon = Icons.Outlined.MenuBook,
        testTag = "nav_tab_guide"
    ),
    NavTabSpec(
        tab = DashboardTab.SERVER,
        labelRes = R.string.nav_server,
        selectedIcon = Icons.Rounded.Dns,
        unselectedIcon = Icons.Outlined.Dns,
        testTag = "nav_tab_server"
    )
)

@Composable
fun EraserDashboardScreen(
    uiState: EraserUiState,
    onSelectTab: (DashboardTab) -> Unit,
    onScanUsb: () -> Unit,
    onSelectProtocol: (EraseProtocol) -> Unit,
    onExecuteProtocol: () -> Unit,
    onClearLogs: () -> Unit,
    onSelectSeries: (IPhoneModelSeries) -> Unit,
    onStartGuideTimer: () -> Unit,
    onStopGuideTimer: () -> Unit,
    onRefreshServer: () -> Unit,
    onLockSession: () -> Unit
) {
    // Handle system Back button cleanly when on a secondary tab
    BackHandler(enabled = uiState.activeTab != DashboardTab.CONSOLE) {
        onSelectTab(DashboardTab.CONSOLE)
    }

    AtmosphericBackdrop {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useNavigationRail = maxWidth >= 680.dp

            if (useNavigationRail) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .windowInsetsPadding(WindowInsets.statusBars)
                ) {
                    NavigationRail(
                        containerColor = ObsidianCard.copy(alpha = 0.92f),
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        DashboardNavSpecs.forEach { spec ->
                            val selected = uiState.activeTab == spec.tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { onSelectTab(spec.tab) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) spec.selectedIcon else spec.unselectedIcon,
                                        contentDescription = stringResource(spec.labelRes)
                                    )
                                },
                                label = { Text(stringResource(spec.labelRes)) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = ElectricCyan,
                                    selectedTextColor = ElectricCyan,
                                    indicatorColor = CyanContainer,
                                    unselectedIconColor = TextSecondary,
                                    unselectedTextColor = TextSecondary
                                ),
                                modifier = Modifier.testTag(spec.testTag)
                            )
                        }
                    }

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        DashboardTopBar(
                            onLockSession = onLockSession,
                            modifier = Modifier.widthIn(max = 720.dp)
                        )
                        DashboardTabHost(
                            uiState = uiState,
                            onScanUsb = onScanUsb,
                            onSelectProtocol = onSelectProtocol,
                            onExecuteProtocol = onExecuteProtocol,
                            onClearLogs = onClearLogs,
                            onSelectSeries = onSelectSeries,
                            onStartGuideTimer = onStartGuideTimer,
                            onStopGuideTimer = onStopGuideTimer,
                            onRefreshServer = onRefreshServer,
                            onLockSession = onLockSession,
                            modifier = Modifier
                                .weight(1f)
                                .widthIn(max = 720.dp)
                        )
                    }
                }
            } else {
                Scaffold(
                    containerColor = Color.Transparent,
                    contentWindowInsets = WindowInsets(0, 0, 0, 0),
                    topBar = {
                        DashboardTopBar(
                            onLockSession = onLockSession,
                            modifier = Modifier.windowInsetsPadding(WindowInsets.statusBars)
                        )
                    },
                    bottomBar = {
                        NavigationBar(
                            containerColor = ObsidianCard.copy(alpha = 0.96f),
                            windowInsets = WindowInsets.navigationBars
                        ) {
                            DashboardNavSpecs.forEach { spec ->
                                val selected = uiState.activeTab == spec.tab
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { onSelectTab(spec.tab) },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) spec.selectedIcon else spec.unselectedIcon,
                                            contentDescription = stringResource(spec.labelRes)
                                        )
                                    },
                                    label = { Text(stringResource(spec.labelRes)) },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = ElectricCyan,
                                        selectedTextColor = ElectricCyan,
                                        indicatorColor = CyanContainer,
                                        unselectedIconColor = TextSecondary,
                                        unselectedTextColor = TextSecondary
                                    ),
                                    modifier = Modifier.testTag(spec.testTag)
                                )
                            }
                        }
                    }
                ) { innerPadding ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding),
                        contentAlignment = Alignment.TopCenter
                    ) {
                        DashboardTabHost(
                            uiState = uiState,
                            onScanUsb = onScanUsb,
                            onSelectProtocol = onSelectProtocol,
                            onExecuteProtocol = onExecuteProtocol,
                            onClearLogs = onClearLogs,
                            onSelectSeries = onSelectSeries,
                            onStartGuideTimer = onStartGuideTimer,
                            onStopGuideTimer = onStopGuideTimer,
                            onRefreshServer = onRefreshServer,
                            onLockSession = onLockSession,
                            modifier = Modifier
                                .fillMaxSize()
                                .widthIn(max = 600.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DashboardTopBar(
    onLockSession: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(ObsidianDeep.copy(alpha = 0.72f))
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = stringResource(R.string.app_name),
                    style = MaterialTheme.typography.titleLarge,
                    color = TextPrimary
                )
                Surface(
                    shape = RoundedCornerShape(50),
                    color = ObsidianElevated,
                    border = BorderStroke(1.dp, NeonMint.copy(alpha = 0.5f))
                ) {
                    Text(
                        text = "v1.0",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = NeonMint,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                }
            }
            Text(
                text = "Verified Console · Secure Cloud Auth",
                style = MaterialTheme.typography.labelSmall,
                color = TextSecondary
            )
        }

        IconButton(
            onClick = onLockSession,
            modifier = Modifier
                .size(48.dp)
                .testTag("top_bar_lock_button")
        ) {
            Icon(
                imageVector = Icons.Rounded.Lock,
                contentDescription = stringResource(R.string.cd_lock_session),
                tint = ElectricCyan
            )
        }
    }
}

@Composable
private fun DashboardTabHost(
    uiState: EraserUiState,
    onScanUsb: () -> Unit,
    onSelectProtocol: (EraseProtocol) -> Unit,
    onExecuteProtocol: () -> Unit,
    onClearLogs: () -> Unit,
    onSelectSeries: (IPhoneModelSeries) -> Unit,
    onStartGuideTimer: () -> Unit,
    onStopGuideTimer: () -> Unit,
    onRefreshServer: () -> Unit,
    onLockSession: () -> Unit,
    modifier: Modifier = Modifier
) {
    AnimatedContent(
        targetState = uiState.activeTab,
        transitionSpec = {
            fadeIn(tween(220)) togetherWith fadeOut(tween(180))
        },
        modifier = modifier,
        label = "dashboard_tab_transition"
    ) { tab ->
        when (tab) {
            DashboardTab.CONSOLE -> EraseConsoleTab(
                uiState = uiState,
                onScanUsb = onScanUsb,
                onSelectProtocol = onSelectProtocol,
                onExecuteProtocol = onExecuteProtocol,
                onClearLogs = onClearLogs
            )
            DashboardTab.GUIDE -> RecoveryGuideTab(
                uiState = uiState,
                onSelectSeries = onSelectSeries,
                onStartTimer = onStartGuideTimer,
                onStopTimer = onStopGuideTimer
            )
            DashboardTab.SERVER -> ServerSessionTab(
                uiState = uiState,
                onRefreshServer = onRefreshServer,
                onLockSession = onLockSession
            )
        }
    }
}
