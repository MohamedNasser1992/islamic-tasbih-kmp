package com.islamic.tasbih.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import androidx.compose.ui.unit.sp
import com.islamic.tasbih.R
import com.islamic.tasbih.domain.util.ArabicFormatter
import com.islamic.tasbih.ui.theme.LocalAccessibilityMode
import java.util.Locale

/**
 * Large, accessible circular Tasbih counter button (>= 120dp minimum, typically 220-260dp).
 *
 * Accessibility design:
 * - Single unified focus target with dynamic contentDescription.
 * - LiveRegionMode.Polite announces increments without interrupting ongoing speech (even when haptics are disabled).
 * - In Enhanced Accessibility Mode, adds remaining count / goal status to the description and disables
 *   non-essential animations.
 * - Custom accessibility action "إعادة تعيين" allows screen reader users to reset
 *   directly from the counter without hunting for the reset button.
 */
@Composable
fun TasbihCounter(
    count: Int,
    target: Int,
    activeDhikrText: String?,
    onIncrement: () -> Unit,
    onRequestReset: () -> Unit,
    modifier: Modifier = Modifier
) {
    val locale = Locale.getDefault()
    val enhancedAccessibility = LocalAccessibilityMode.current
    val safeTarget = target.coerceAtLeast(1)

    val formattedCount = ArabicFormatter.formatNumber(count, locale)
    val formattedTarget = ArabicFormatter.formatNumber(safeTarget, locale)
    val activeLabel = activeDhikrText?.takeIf { it.isNotBlank() }
        ?: stringResource(R.string.tasbih_free_mode)

    val cd = if (enhancedAccessibility) {
        if (count >= safeTarget) {
            stringResource(
                R.string.tasbih_counter_verbose_reached_cd,
                activeLabel,
                formattedCount,
                formattedTarget
            )
        } else {
            val remainingFormatted = ArabicFormatter.formatNumber(safeTarget - count, locale)
            stringResource(
                R.string.tasbih_counter_verbose_cd,
                activeLabel,
                formattedCount,
                formattedTarget,
                remainingFormatted
            )
        }
    } else if (activeDhikrText.isNullOrBlank()) {
        stringResource(R.string.tasbih_counter_cd, formattedCount, formattedTarget)
    } else {
        stringResource(
            R.string.tasbih_counter_with_dhikr_cd,
            activeDhikrText,
            formattedCount,
            formattedTarget
        )
    }
    val resetActionLabel = stringResource(R.string.tasbih_action_reset)

    val rawProgress = (count.toFloat() / safeTarget.toFloat()).coerceIn(0f, 1f)
    val animatedProgress by animateFloatAsState(
        targetValue = rawProgress,
        animationSpec = if (enhancedAccessibility) snap() else tween(durationMillis = 220),
        label = "tasbihProgress"
    )

    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (!enhancedAccessibility && isPressed) 0.96f else 1f,
        animationSpec = if (enhancedAccessibility) snap() else spring(dampingRatio = 0.65f, stiffness = 500f),
        label = "tasbihScale"
    )

    val primaryColor = MaterialTheme.colorScheme.primary
    val trackColor = MaterialTheme.colorScheme.surfaceVariant
    val containerColor = if (count >= safeTarget) {
        MaterialTheme.colorScheme.primaryContainer
    } else {
        MaterialTheme.colorScheme.surfaceContainer
    }
    val ringHighlightColor = if (count >= safeTarget) {
        MaterialTheme.colorScheme.secondary
    } else {
        primaryColor
    }
    val countColor = if (count >= safeTarget) {
        MaterialTheme.colorScheme.onPrimaryContainer
    } else {
        MaterialTheme.colorScheme.onSurface
    }

    BoxWithConstraints(
        modifier = modifier,
        contentAlignment = Alignment.Center
    ) {
        val circleSize = min(maxWidth * 0.72f, 260.dp).coerceAtLeast(160.dp)

        Box(
            modifier = Modifier
                .size(circleSize)
                .scale(scale)
                .clip(CircleShape)
                .background(containerColor)
                .semantics {
                    contentDescription = cd
                    role = Role.Button
                    liveRegion = LiveRegionMode.Polite
                    customActions = listOf(
                        CustomAccessibilityAction(resetActionLabel) {
                            onRequestReset()
                            true
                        }
                    )
                }
                .clickable(
                    interactionSource = interactionSource,
                    indication = ripple(bounded = true),
                    onClick = onIncrement
                ),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize().padding(10.dp)) {
                val strokeWidth = 14.dp.toPx()
                val diameter = size.minDimension - strokeWidth
                val topLeft = Offset(
                    (size.width - diameter) / 2f,
                    (size.height - diameter) / 2f
                )
                val arcSize = Size(diameter, diameter)

                drawArc(
                    color = trackColor,
                    startAngle = -90f,
                    sweepAngle = 360f,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                )

                if (animatedProgress > 0f) {
                    drawArc(
                        color = ringHighlightColor,
                        startAngle = -90f,
                        sweepAngle = 360f * animatedProgress,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                    )
                }
            }

            // Visual count inside circle; cleared from semantics so TalkBack uses unified outer node
            Text(
                text = formattedCount,
                color = countColor,
                style = MaterialTheme.typography.displayLarge.copy(
                    fontSize = if (formattedCount.length > 4) 34.sp else 44.sp,
                    fontWeight = FontWeight.Bold
                ),
                maxLines = 1,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .padding(horizontal = 24.dp)
                    .clearAndSetSemantics {}
            )
        }
    }
}
