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
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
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
import com.example.ui.theme.EmeraldPrimaryBright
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
 * Top modern frosted-glass floating success toast (safe-area aware).
 * Features a subtle accent border glow, animated emerald checkmark circle,
 * close button, slide-down entrance, ~2.2s auto-dismiss, and slide-up fade out.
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
            .statusBarsPadding()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        contentAlignment = Alignment.TopCenter
    ) {
        AnimatedVisibility(
            visible = event != null,
            enter = fadeIn(tween(180)) + slideInVertically(
                animationSpec = spring(dampingRatio = 0.74f, stiffness = Spring.StiffnessMedium),
                initialOffsetY = { -it }
            ),
            exit = fadeOut(tween(220)) + slideOutVertically(
                animationSpec = tween(220, easing = FastOutSlowInEasing),
                targetOffsetY = { -it }
            )
        ) {
            if (event != null) {
                SuccessToastPill(
                    event = event,
                    onDismiss = { controller.dismiss() }
                )
            }
        }
    }
}

@Composable
private fun SuccessToastPill(
    event: SuccessToastEvent,
    onDismiss: () -> Unit
) {
    val checkProgress = remember { Animatable(0f) }
    val badgeScale = remember { Animatable(0.45f) }

    LaunchedEffect(event.id) {
        checkProgress.snapTo(0f)
        badgeScale.snapTo(0.45f)
        badgeScale.animateTo(
            targetValue = 1f,
            animationSpec = spring(dampingRatio = 0.56f, stiffness = Spring.StiffnessMediumLow)
        )
        checkProgress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 360, easing = FastOutSlowInEasing)
        )
    }

    val themeAccent = MaterialTheme.colorScheme.primary
    val checkColor = if (event.isError) MaterialTheme.colorScheme.error else EmeraldPrimaryBright
    val glowBorder = if (event.isError) MaterialTheme.colorScheme.error else themeAccent
    val glassSurface = MaterialTheme.colorScheme.surface.copy(alpha = 0.90f)
    val glassSheen = Brush.linearGradient(
        colors = listOf(
            Color.White.copy(alpha = 0.14f),
            Color.Transparent,
            glowBorder.copy(alpha = 0.08f)
        )
    )

    Surface(
        modifier = Modifier
            .widthIn(max = 420.dp)
            .shadow(
                elevation = 12.dp,
                shape = RoundedCornerShape(999.dp),
                ambientColor = glowBorder.copy(alpha = 0.28f),
                spotColor = glowBorder.copy(alpha = 0.34f)
            )
            .testTag("global_success_toast"),
        shape = RoundedCornerShape(999.dp),
        color = glassSurface,
        border = BorderStroke(
            width = 1.dp,
            brush = Brush.linearGradient(
                colors = listOf(
                    glowBorder.copy(alpha = 0.52f),
                    Color.White.copy(alpha = 0.30f),
                    glowBorder.copy(alpha = 0.36f)
                )
            )
        )
    ) {
        Row(
            modifier = Modifier
                .background(glassSheen)
                .padding(start = 10.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f, fill = false)
            ) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .scale(badgeScale.value)
                        .clip(CircleShape)
                        .background(checkColor.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.size(16.dp)) {
                        val w = size.width
                        val h = size.height
                        if (event.isError) {
                            val p = checkProgress.value
                            drawLine(
                                color = checkColor,
                                start = Offset(w * 0.25f, h * 0.25f),
                                end = Offset(w * (0.25f + 0.5f * p), h * (0.25f + 0.5f * p)),
                                strokeWidth = 2.4.dp.toPx(),
                                cap = StrokeCap.Round
                            )
                            drawLine(
                                color = checkColor,
                                start = Offset(w * 0.75f, h * 0.25f),
                                end = Offset(w * (0.75f - 0.5f * p), h * (0.25f + 0.5f * p)),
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
                                color = checkColor,
                                style = Stroke(
                                    width = 2.6.dp.toPx(),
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
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.width(6.dp))

            // Subtle accessible close × button (48.dp minimum touch target)
            Box(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .size(28.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onDismiss)
                    .testTag("global_success_toast_close"),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = "Dismiss notification",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}
