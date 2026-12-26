package com.islamic.tasbih.ui.components

import android.graphics.Paint
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import com.islamic.tasbih.R
import com.islamic.tasbih.domain.util.ArabicFormatter
import java.util.Locale
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Custom Compose Canvas Qibla compass.
 * Smoothly rotates via shortest-angle delta to avoid spinning across 0/360 degrees.
 */
@Composable
fun QiblaCompass(
    qiblaBearingDegrees: Double,
    deviceHeadingDegrees: Double,
    hasCompassSensor: Boolean,
    guidanceText: String,
    isAligned: Boolean,
    modifier: Modifier = Modifier
) {
    val locale = Locale.getDefault()
    val bearingInt = qiblaBearingDegrees.roundToInt() % 360
    val formattedBearing = ArabicFormatter.formatNumber(bearingInt, locale)
    val compassCd = stringResource(R.string.qibla_compass_cd, formattedBearing, guidanceText)

    val northLabel = stringResource(R.string.qibla_north_short)
    val eastLabel = stringResource(R.string.qibla_east_short)
    val southLabel = stringResource(R.string.qibla_south_short)
    val westLabel = stringResource(R.string.qibla_west_short)

    // Continuous unwrapped dial angle to prevent 359° -> 0° jump animation
    val targetDialAngle = if (hasCompassSensor) -deviceHeadingDegrees.toFloat() else 0f
    var unwrappedDialAngle by remember { mutableFloatStateOf(targetDialAngle) }
    val delta = ((targetDialAngle - unwrappedDialAngle + 540f) % 360f) - 180f
    unwrappedDialAngle += delta

    val animatedDialRotation by animateFloatAsState(
        targetValue = unwrappedDialAngle,
        animationSpec = tween(durationMillis = 160),
        label = "compassDial"
    )

    val dialSurface = MaterialTheme.colorScheme.surfaceContainer
    val ringColor = if (isAligned) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary
    val tickColor = MaterialTheme.colorScheme.onSurfaceVariant
    val northColor = MaterialTheme.colorScheme.error
    val needlePrimary = if (isAligned) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary
    val needleMuted = MaterialTheme.colorScheme.outline
    val labelTextColor = MaterialTheme.colorScheme.onSurface.toArgb()
    val northTextColor = MaterialTheme.colorScheme.error.toArgb()

    BoxWithConstraints(
        modifier = modifier,
        contentAlignment = Alignment.Center
    ) {
        val compassSize = min(maxWidth * 0.76f, 280.dp).coerceAtLeast(180.dp)

        Box(
            modifier = Modifier
                .size(compassSize)
                .semantics {
                    contentDescription = compassCd
                }
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val center = Offset(size.width / 2f, size.height / 2f)
                val radius = size.minDimension / 2f - 8.dp.toPx()

                // Dial background
                drawCircle(
                    color = dialSurface,
                    radius = radius,
                    center = center
                )
                drawCircle(
                    color = ringColor,
                    radius = radius,
                    center = center,
                    style = Stroke(width = 4.dp.toPx())
                )

                // Top phone-forward reference marker
                drawLine(
                    color = ringColor,
                    start = Offset(center.x, center.y - radius - 6.dp.toPx()),
                    end = Offset(center.x, center.y - radius + 12.dp.toPx()),
                    strokeWidth = 4.dp.toPx(),
                    cap = StrokeCap.Round
                )

                // Rotating compass rose + Qibla needle
                rotate(degrees = animatedDialRotation, pivot = center) {
                    for (deg in 0 until 360 step 15) {
                        val isMajor = deg % 90 == 0
                        val isMedium = deg % 45 == 0
                        val tickLen = when {
                            isMajor -> 14.dp.toPx()
                            isMedium -> 9.dp.toPx()
                            else -> 5.dp.toPx()
                        }
                        val rad = Math.toRadians((deg - 90).toDouble())
                        val outer = Offset(
                            center.x + (radius - 6.dp.toPx()) * cos(rad).toFloat(),
                            center.y + (radius - 6.dp.toPx()) * sin(rad).toFloat()
                        )
                        val inner = Offset(
                            center.x + (radius - 6.dp.toPx() - tickLen) * cos(rad).toFloat(),
                            center.y + (radius - 6.dp.toPx() - tickLen) * sin(rad).toFloat()
                        )
                        drawLine(
                            color = if (deg == 0) northColor else tickColor,
                            start = inner,
                            end = outer,
                            strokeWidth = if (isMajor) 3.dp.toPx() else 1.5.dp.toPx(),
                            cap = StrokeCap.Round
                        )
                    }

                    // Cardinal direction letters
                    val labelRadius = radius - 34.dp.toPx()
                    val cardinals = listOf(
                        0 to (northLabel to northTextColor),
                        90 to (eastLabel to labelTextColor),
                        180 to (southLabel to labelTextColor),
                        270 to (westLabel to labelTextColor)
                    )
                    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        textAlign = Paint.Align.CENTER
                        textSize = 15.dp.toPx()
                        isFakeBoldText = true
                    }
                    for ((deg, info) in cardinals) {
                        val (text, colorInt) = info
                        val rad = Math.toRadians((deg - 90).toDouble())
                        val tx = center.x + labelRadius * cos(rad).toFloat()
                        val ty = center.y + labelRadius * sin(rad).toFloat() + paint.textSize / 3f
                        paint.color = colorInt
                        drawContext.canvas.nativeCanvas.drawText(text, tx, ty, paint)
                    }

                    // Qibla arrow pointing toward Kaaba bearing
                    rotate(degrees = qiblaBearingDegrees.toFloat(), pivot = center) {
                        val arrowTipY = center.y - radius * 0.68f
                        val tailY = center.y + radius * 0.36f
                        val halfWidth = 11.dp.toPx()

                        val northArrow = Path().apply {
                            moveTo(center.x, arrowTipY)
                            lineTo(center.x - halfWidth, center.y)
                            lineTo(center.x + halfWidth, center.y)
                            close()
                        }
                        drawPath(path = northArrow, color = needlePrimary)

                        val tailArrow = Path().apply {
                            moveTo(center.x, tailY)
                            lineTo(center.x - halfWidth * 0.65f, center.y)
                            lineTo(center.x + halfWidth * 0.65f, center.y)
                            close()
                        }
                        drawPath(path = tailArrow, color = needleMuted)

                        // Kaaba icon badge near arrow tip
                        val kaabaSize = 14.dp.toPx()
                        drawRect(
                            color = ringColor,
                            topLeft = Offset(
                                center.x - kaabaSize / 2f,
                                arrowTipY - kaabaSize - 4.dp.toPx()
                            ),
                            size = androidx.compose.ui.geometry.Size(kaabaSize, kaabaSize)
                        )
                    }
                }

                // Center pivot dot
                drawCircle(
                    color = needlePrimary,
                    radius = 7.dp.toPx(),
                    center = center
                )
            }
        }
    }
}

