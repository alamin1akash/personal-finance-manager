package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay

data class SuccessToastEvent(
    val id: Long = System.nanoTime(),
    val message: String,
    val isError: Boolean = false
)

@Stable
class SuccessToastController {
    var currentEvent by mutableStateOf<SuccessToastEvent?>(null)
        private set

    fun show(message: String, isError: Boolean = false) {
        currentEvent = SuccessToastEvent(message = message, isError = isError)
    }

    fun showSaved(isBn: Boolean) {
        show(if (isBn) "সফলভাবে সেভ হয়েছে" else "Saved successfully")
    }

    fun dismiss() {
        currentEvent = null
    }
}

val LocalSuccessToast = staticCompositionLocalOf<SuccessToastController?> { null }

/**
 * Compact, non-blocking floating glass/pill toast with animated checkmark stroke draw.
 * Auto-dismisses after ~2.2 seconds.
 */
@Composable
fun SuccessToastHost(
    controller: SuccessToastController,
    modifier: Modifier = Modifier
) {
    val event = controller.currentEvent

    LaunchedEffect(event?.id) {
        if (event != null) {
            delay(2200L)
            if (controller.currentEvent?.id == event.id) {
                controller.dismiss()
            }
        }
    }

    Box(
        modifier = modifier
            .navigationBarsPadding()
            .padding(horizontal = 20.dp, vertical = 14.dp),
        contentAlignment = Alignment.BottomCenter
    ) {
        AnimatedVisibility(
            visible = event != null,
            enter = fadeIn(tween(180)) + slideInVertically(
                animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMedium),
                initialOffsetY = { it / 2 }
            ),
            exit = fadeOut(tween(220)) + slideOutVertically(
                animationSpec = tween(220),
                targetOffsetY = { it / 2 }
            )
        ) {
            if (event != null) {
                SuccessToastPill(event = event)
            }
        }
    }
}

@Composable
private fun SuccessToastPill(event: SuccessToastEvent) {
    val checkProgress = rememberAnimatable(0f)
    val badgeScale = rememberAnimatable(0.5f)

    LaunchedEffect(event.id) {
        checkProgress.snapTo(0f)
        badgeScale.snapTo(0.45f)
        badgeScale.animateTo(
            targetValue = 1f,
            animationSpec = spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessMediumLow)
        )
        checkProgress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 360, easing = FastOutSlowInEasing)
        )
    }

    val accent = if (event.isError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
    val container = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f)
    val borderColor = accent.copy(alpha = 0.35f)

    Surface(
        modifier = Modifier.testTag("global_success_toast"),
        shape = RoundedCornerShape(999.dp),
        color = container,
        border = BorderStroke(1.dp, borderColor),
        shadowElevation = 8.dp
    ) {
        Row(
            modifier = Modifier.padding(start = 8.dp, end = 16.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .size(26.dp)
                    .scale(badgeScale.value)
                    .clip(CircleShape)
                    .background(accent.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.size(16.dp)) {
                    val w = size.width
                    val h = size.height
                    if (event.isError) {
                        val p = checkProgress.value
                        drawLine(
                            color = accent,
                            start = androidx.compose.ui.geometry.Offset(w * 0.25f, h * 0.25f),
                            end = androidx.compose.ui.geometry.Offset(w * (0.25f + 0.5f * p), h * (0.25f + 0.5f * p)),
                            strokeWidth = 2.4.dp.toPx(),
                            cap = StrokeCap.Round
                        )
                        drawLine(
                            color = accent,
                            start = androidx.compose.ui.geometry.Offset(w * 0.75f, h * 0.25f),
                            end = androidx.compose.ui.geometry.Offset(w * (0.75f - 0.5f * p), h * (0.25f + 0.5f * p)),
                            strokeWidth = 2.4.dp.toPx(),
                            cap = StrokeCap.Round
                        )
                    } else {
                        val fullPath = Path().apply {
                            moveTo(w * 0.18f, h * 0.54f)
                            lineTo(w * 0.42f, h * 0.78f)
                            lineTo(w * 0.84f, h * 0.26f)
                        }
                        val measure = PathMeasure()
                        measure.setPath(fullPath, false)
                        val segment = Path()
                        measure.getSegment(0f, measure.length * checkProgress.value, segment, true)
                        drawPath(
                            path = segment,
                            color = accent,
                            style = Stroke(
                                width = 2.5.dp.toPx(),
                                cap = StrokeCap.Round,
                                join = StrokeJoin.Round
                            )
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = event.message,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun rememberAnimatable(initialValue: Float): Animatable<Float, *> {
    return androidx.compose.runtime.remember { Animatable(initialValue) }
}
