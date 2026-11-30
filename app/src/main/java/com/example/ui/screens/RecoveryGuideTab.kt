package com.example.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.components.GlassPanel
import com.example.ui.components.PrimaryCyanActionButton
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.NeonMint
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianCard
import com.example.ui.theme.ObsidianDeep
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.OnCyan
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.viewmodel.DfuGuideStep
import com.example.ui.viewmodel.EraserUiState
import com.example.ui.viewmodel.IPhoneModelSeries

@Composable
fun RecoveryGuideTab(
    uiState: EraserUiState,
    onSelectSeries: (IPhoneModelSeries) -> Unit,
    onStartTimer: () -> Unit,
    onStopTimer: () -> Unit,
    modifier: Modifier = Modifier
) {
    val steps = uiState.selectedModelSeries.steps

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = stringResource(R.string.guide_title),
                    style = MaterialTheme.typography.headlineSmall,
                    color = TextPrimary
                )
                Text(
                    text = stringResource(R.string.guide_subtitle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
            }
        }

        // Model Selector Chips
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(IPhoneModelSeries.entries) { series ->
                    val isSelected = series == uiState.selectedModelSeries
                    Surface(
                        onClick = { onSelectSeries(series) },
                        shape = RoundedCornerShape(14.dp),
                        color = if (isSelected) ElectricCyan else ObsidianElevated,
                        border = BorderStroke(
                            1.dp,
                            if (isSelected) ElectricCyan else ObsidianBorder
                        ),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("series_${series.name.lowercase()}")
                    ) {
                        Box(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = series.title,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (isSelected) OnCyan else TextPrimary
                            )
                        }
                    }
                }
            }
        }

        // Active Countdown Banner
        item {
            GlassPanel(
                accentBorder = if (uiState.isGuideTimerRunning) ElectricCyan else ObsidianBorder
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = uiState.selectedModelSeries.title,
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary
                        )
                        Text(
                            text = uiState.selectedModelSeries.models,
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }

                    Box(
                        modifier = Modifier
                            .size(62.dp)
                            .clip(CircleShape)
                            .background(ObsidianDeep)
                            .border(
                                2.dp,
                                if (uiState.isGuideTimerRunning) ElectricCyan else ObsidianBorder,
                                CircleShape
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        if (uiState.isGuideTimerRunning) {
                            Text(
                                text = "${uiState.guideStepSecondsLeft}s",
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 18.sp,
                                color = ElectricCyan
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.Timer,
                                contentDescription = null,
                                tint = ElectricCyan,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                if (uiState.isGuideTimerRunning) {
                    Surface(
                        onClick = onStopTimer,
                        shape = RoundedCornerShape(14.dp),
                        color = ObsidianElevated,
                        border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.5f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 50.dp)
                            .testTag("guide_timer_button")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Replay,
                                contentDescription = null,
                                tint = ElectricCyan,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = stringResource(R.string.guide_stop_timer),
                                style = MaterialTheme.typography.labelLarge,
                                color = TextPrimary
                            )
                        }
                    }
                } else {
                    PrimaryCyanActionButton(
                        text = stringResource(R.string.guide_start_timer),
                        isLoading = false,
                        enabled = true,
                        onClick = onStartTimer,
                        modifier = Modifier.testTag("guide_timer_button")
                    )
                }
            }
        }

        // Step List
        itemsIndexed(steps) { index, step ->
            GuideStepRow(
                stepNumber = index + 1,
                step = step,
                isActive = uiState.isGuideTimerRunning && uiState.activeGuideStepIndex == index,
                isCompleted = uiState.activeGuideStepIndex > index,
                secondsRemaining = if (uiState.activeGuideStepIndex == index) uiState.guideStepSecondsLeft else null
            )
        }
    }
}

@Composable
private fun GuideStepRow(
    stepNumber: Int,
    step: DfuGuideStep,
    isActive: Boolean,
    isCompleted: Boolean,
    secondsRemaining: Int?
) {
    val borderColor by animateColorAsState(
        targetValue = when {
            isActive -> ElectricCyan
            isCompleted -> NeonMint.copy(alpha = 0.6f)
            else -> ObsidianBorder
        },
        animationSpec = tween(220),
        label = "step_border_$stepNumber"
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(
                when {
                    isActive -> ElectricCyan.copy(alpha = 0.14f)
                    isCompleted -> NeonMint.copy(alpha = 0.08f)
                    else -> ObsidianCard.copy(alpha = 0.82f)
                }
            )
            .border(
                width = if (isActive) 1.6.dp else 1.dp,
                color = borderColor,
                shape = RoundedCornerShape(18.dp)
            )
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(CircleShape)
                .background(
                    when {
                        isCompleted -> NeonMint.copy(alpha = 0.2f)
                        isActive -> ElectricCyan
                        else -> ObsidianElevated
                    }
                ),
            contentAlignment = Alignment.Center
        ) {
            if (isCompleted) {
                Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = null,
                    tint = NeonMint,
                    modifier = Modifier.size(20.dp)
                )
            } else if (isActive) {
                Icon(
                    imageVector = Icons.Rounded.PlayArrow,
                    contentDescription = null,
                    tint = OnCyan,
                    modifier = Modifier.size(18.dp)
                )
            } else {
                Text(
                    text = stepNumber.toString(),
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.Bold,
                    color = TextSecondary
                )
            }
        }

        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = step.title,
                style = MaterialTheme.typography.titleSmall,
                color = TextPrimary
            )
            Text(
                text = step.instruction,
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary
            )
        }

        Text(
            text = if (secondsRemaining != null) "${secondsRemaining}s" else "${step.durationSec}s",
            fontFamily = JetBrainsMonoFontFamily,
            fontWeight = FontWeight.Bold,
            style = MaterialTheme.typography.labelMedium,
            color = if (isActive) ElectricCyan else TextMuted
        )
    }
}
