package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.draw.scale
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.AlertCrimson
import com.example.ui.theme.CrimsonContainer
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianDeep
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.TextPrimary
import kotlin.math.roundToInt

@Composable
fun AnimatedOtpCodeInput(
    otpValue: String,
    onOtpChanged: (String) -> Unit,
    onDone: () -> Unit,
    isError: Boolean,
    errorShakeTick: Int,
    enabled: Boolean,
    modifier: Modifier = Modifier
) {
    var isFocused by remember { mutableStateOf(false) }
    val shakeOffset = remember { Animatable(0f) }

    LaunchedEffect(errorShakeTick) {
        if (errorShakeTick > 0) {
            val pattern = listOf(-14f, 14f, -10f, 10f, -5f, 5f, 0f)
            pattern.forEach { target ->
                shakeOffset.animateTo(
                    targetValue = target,
                    animationSpec = tween(durationMillis = 42, easing = FastOutSlowInEasing)
                )
            }
        }
    }

    val cursorTransition = rememberInfiniteTransition(label = "otp_cursor")
    val cursorAlpha by cursorTransition.animateFloat(
        initialValue = 1f,
        targetValue = 0.1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 550),
            repeatMode = RepeatMode.Reverse
        ),
        label = "cursor_blink"
    )

    BasicTextField(
        value = otpValue,
        onValueChange = { raw ->
            val filtered = raw.filter { it.isDigit() }.take(6)
            onOtpChanged(filtered)
        },
        enabled = enabled,
        singleLine = true,
        cursorBrush = SolidColor(Color.Transparent),
        keyboardOptions = KeyboardOptions(
            keyboardType = KeyboardType.NumberPassword,
            imeAction = ImeAction.Done
        ),
        keyboardActions = KeyboardActions(
            onDone = { onDone() }
        ),
        modifier = modifier
            .fillMaxWidth()
            .offset { IntOffset(shakeOffset.value.roundToInt(), 0) }
            .onFocusChanged { isFocused = it.isFocused }
            .testTag("otp_code_input"),
        decorationBox = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                for (index in 0 until 6) {
                    val char = otpValue.getOrNull(index)?.toString() ?: ""
                    val isFilled = char.isNotEmpty()
                    val isActiveCell = isFocused && (
                        index == otpValue.length ||
                            (otpValue.length == 6 && index == 5)
                        )

                    val cellScale by animateFloatAsState(
                        targetValue = when {
                            isActiveCell -> 1.05f
                            isFilled -> 1.02f
                            else -> 1f
                        },
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioMediumBouncy,
                            stiffness = Spring.StiffnessMedium
                        ),
                        label = "cell_scale_$index"
                    )

                    val borderColor by animateColorAsState(
                        targetValue = when {
                            isError -> AlertCrimson
                            isActiveCell -> ElectricCyan
                            isFilled -> ElectricCyan.copy(alpha = 0.65f)
                            else -> ObsidianBorder
                        },
                        animationSpec = tween(durationMillis = 180),
                        label = "cell_border_$index"
                    )

                    val bgBrush = when {
                        isError -> Brush.verticalGradient(
                            listOf(CrimsonContainer.copy(alpha = 0.55f), ObsidianDeep)
                        )
                        isFilled -> Brush.verticalGradient(
                            listOf(ElectricCyan.copy(alpha = 0.16f), ObsidianElevated)
                        )
                        isActiveCell -> Brush.verticalGradient(
                            listOf(ElectricCyan.copy(alpha = 0.10f), ObsidianElevated)
                        )
                        else -> Brush.verticalGradient(
                            listOf(ObsidianElevated.copy(alpha = 0.7f), ObsidianDeep.copy(alpha = 0.9f))
                        )
                    }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .aspectRatio(0.84f)
                            .scale(cellScale)
                            .clip(RoundedCornerShape(14.dp))
                            .background(bgBrush)
                            .border(
                                width = if (isActiveCell || isError) 1.8.dp else 1.dp,
                                color = borderColor,
                                shape = RoundedCornerShape(14.dp)
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        if (isFilled) {
                            Text(
                                text = char,
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 22.sp,
                                color = TextPrimary
                            )
                        } else if (isActiveCell) {
                            Box(
                                modifier = Modifier
                                    .width(2.dp)
                                    .height(22.dp)
                                    .background(
                                        ElectricCyan.copy(alpha = cursorAlpha),
                                        RoundedCornerShape(2.dp)
                                    )
                            )
                        } else {
                            Box(
                                modifier = Modifier
                                    .width(6.dp)
                                    .height(6.dp)
                                    .background(
                                        MaterialTheme.colorScheme.outline.copy(alpha = 0.7f),
                                        RoundedCornerShape(50)
                                    )
                            )
                        }
                    }
                }
            }
        }
    )
}
