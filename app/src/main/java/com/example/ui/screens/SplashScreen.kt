package com.example.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.components.BrandLogoView
import com.example.ui.theme.LocalAppIconBranding
import com.example.util.AppLanguage
import com.example.util.LaunchFlowController
import com.example.util.Strings
import kotlinx.coroutines.delay

/**
 * Smooth, flicker-free custom animated splash screen (~1.2s).
 * Displays the Admin-configured logo (instant fallback to default My Finance mark),
 * subtle scale-in (0.86 -> 1.0), soft theme-matched ambient glow pulse,
 * app name without any currency code, and minimal animated loading dots.
 * Respects system reduced-motion setting.
 */
@Composable
fun SplashScreen(
    language: AppLanguage,
    onFinished: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val reducedMotion = remember { LaunchFlowController.isReducedMotionEnabled(context) }
    val branding = LocalAppIconBranding.current

    val logoScale = remember { Animatable(if (reducedMotion) 1f else 0.86f) }
    val contentAlpha = remember { Animatable(if (reducedMotion) 1f else 0f) }

    LaunchedEffect(Unit) {
        if (!reducedMotion) {
            contentAlpha.animateTo(1f, animationSpec = tween(320, easing = FastOutSlowInEasing))
            logoScale.animateTo(1f, animationSpec = tween(520, easing = FastOutSlowInEasing))
            delay(LaunchFlowController.SPLASH_DURATION_MS - 620L)
        } else {
            delay(LaunchFlowController.SPLASH_REDUCED_MOTION_MS)
        }
        onFinished()
    }

    val glowColor = branding.preset.accentColor
    val primary = MaterialTheme.colorScheme.primary
    val bgTop = MaterialTheme.colorScheme.background
    val bgBottom = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)

    val glowScale: Float
    val glowAlpha: Float
    val dotPhase: Float
    if (reducedMotion) {
        glowScale = 1f
        glowAlpha = 0.16f
        dotPhase = 0f
    } else {
        val infinite = rememberInfiniteTransition(label = "splash_ambient")
        val s by infinite.animateFloat(
            initialValue = 0.94f,
            targetValue = 1.12f,
            animationSpec = infiniteRepeatable(
                animation = tween(1050, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "glow_scale"
        )
        val a by infinite.animateFloat(
            initialValue = 0.14f,
            targetValue = 0.28f,
            animationSpec = infiniteRepeatable(
                animation = tween(1050, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "glow_alpha"
        )
        val d by infinite.animateFloat(
            initialValue = 0f,
            targetValue = 3f,
            animationSpec = infiniteRepeatable(
                animation = tween(900, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "dot_phase"
        )
        glowScale = s
        glowAlpha = a
        dotPhase = d
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(bgTop, bgBottom)))
            .testTag("splash_screen"),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.alpha(contentAlpha.value)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.size(164.dp)
            ) {
                // Soft ambient glow pulse matching active theme / logo accent
                Box(
                    modifier = Modifier
                        .size(152.dp)
                        .scale(glowScale)
                        .clip(CircleShape)
                        .background(
                            Brush.radialGradient(
                                colors = listOf(
                                    glowColor.copy(alpha = glowAlpha),
                                    primary.copy(alpha = glowAlpha * 0.45f),
                                    Color.Transparent
                                )
                            )
                        )
                )
                BrandLogoView(
                    size = 86.dp,
                    cornerRadius = 24.dp,
                    branding = branding,
                    modifier = Modifier
                        .scale(logoScale.value)
                        .testTag("splash_brand_logo")
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            Text(
                text = Strings.appName(language),
                style = MaterialTheme.typography.headlineMedium.copy(
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = (-0.5).sp
                ),
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.testTag("splash_app_name")
            )

            Spacer(modifier = Modifier.height(22.dp))

            // Minimal 3 loading dots
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                repeat(3) { idx ->
                    val active = if (reducedMotion) true else {
                        val dist = kotlin.math.abs(dotPhase - (idx + 0.5f))
                        dist < 0.75f
                    }
                    Box(
                        modifier = Modifier
                            .size(if (active) 8.dp else 6.dp)
                            .clip(CircleShape)
                            .background(
                                if (active) primary else primary.copy(alpha = 0.28f)
                            )
                    )
                }
            }
        }
    }
}
