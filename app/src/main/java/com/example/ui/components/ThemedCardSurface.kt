package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.CardGradientPreset
import com.example.ui.theme.CardMaterialStyle
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Returns the primary foreground color for crisp legibility on any card material.
 */
fun cardContentColor(style: CardMaterialStyle): Color =
    if (style.isDarkText) Color(0xFF1E293B) else Color.White

fun cardSecondaryContentColor(style: CardMaterialStyle): Color =
    if (style.isDarkText) Color(0xFF475569) else Color.White.copy(alpha = 0.84f)

/**
 * Tactile 3-tier material card surface supporting all 10 card materials:
 * Water Glass, Flower, Embossed 3D, Gradient (5 presets), Neumorphic, Metallic,
 * Holographic, Carbon Fiber, Frosted Bento, and Linen.
 */
@Composable
fun ThemedCardSurface(
    style: CardMaterialStyle,
    gradientPreset: CardGradientPreset = CardGradientPreset.EMERALD,
    cornerRadius: Dp = 24.dp,
    elevation: Dp = 4.dp,
    modifier: Modifier = Modifier,
    customTint: Color? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val shape = RoundedCornerShape(cornerRadius)
    val border = when (style) {
        CardMaterialStyle.WATER_GLASS -> BorderStroke(1.2.dp, Color.White.copy(alpha = 0.55f))
        CardMaterialStyle.FLOWER -> BorderStroke(1.dp, Color(0xFFF472B6).copy(alpha = 0.45f))
        CardMaterialStyle.EMBOSSED_3D -> BorderStroke(1.5.dp, Color.White.copy(alpha = 0.28f))
        CardMaterialStyle.NEUMORPHIC -> BorderStroke(1.dp, Color.White.copy(alpha = 0.7f))
        CardMaterialStyle.METALLIC -> BorderStroke(1.dp, Color(0xFFE2E8F0).copy(alpha = 0.35f))
        CardMaterialStyle.HOLOGRAPHIC -> BorderStroke(1.2.dp, Color.White.copy(alpha = 0.42f))
        CardMaterialStyle.FROSTED_BENTO -> BorderStroke(1.dp, Color.White.copy(alpha = 0.75f))
        CardMaterialStyle.LINEN -> BorderStroke(1.dp, Color(0xFFD6C7B2).copy(alpha = 0.7f))
        else -> null
    }

    val backgroundBrush = cardBackgroundBrush(style, gradientPreset, customTint)

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = shape,
        border = border,
        elevation = CardDefaults.cardElevation(
            defaultElevation = when (style) {
                CardMaterialStyle.EMBOSSED_3D -> (elevation + 3.dp).coerceAtMost(14.dp)
                CardMaterialStyle.NEUMORPHIC -> (elevation + 1.dp).coerceAtMost(10.dp)
                else -> elevation
            }
        ),
        colors = CardDefaults.cardColors(containerColor = Color.Transparent)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(backgroundBrush)
        ) {
            Canvas(modifier = Modifier.matchParentSize()) {
                when (style) {
                    CardMaterialStyle.WATER_GLASS -> drawWaterGlassTexture()
                    CardMaterialStyle.FLOWER -> drawFlowerTexture()
                    CardMaterialStyle.EMBOSSED_3D -> drawEmbossedTexture()
                    CardMaterialStyle.GRADIENT -> drawGradientGeometry()
                    CardMaterialStyle.NEUMORPHIC -> drawNeumorphicTexture()
                    CardMaterialStyle.METALLIC -> drawMetallicTexture()
                    CardMaterialStyle.HOLOGRAPHIC -> drawHolographicTexture()
                    CardMaterialStyle.CARBON_FIBER -> drawCarbonFiberTexture()
                    CardMaterialStyle.FROSTED_BENTO -> drawFrostedBentoTexture()
                    CardMaterialStyle.LINEN -> drawLinenTexture()
                }
            }
            content()
        }
    }
}

private fun cardBackgroundBrush(
    style: CardMaterialStyle,
    preset: CardGradientPreset,
    customTint: Color?
): Brush = when (style) {
    CardMaterialStyle.WATER_GLASS -> Brush.linearGradient(
        colors = listOf(Color(0xFF0C4A6E), Color(0xFF0284C7), Color(0xFF22D3EE))
    )
    CardMaterialStyle.FLOWER -> Brush.linearGradient(
        colors = listOf(Color(0xFFFFF1F2), Color(0xFFFCE7F3), Color(0xFFEDE9FE))
    )
    CardMaterialStyle.EMBOSSED_3D -> Brush.linearGradient(
        colors = listOf(Color(0xFF1E293B), Color(0xFF334155), Color(0xFF0F172A))
    )
    CardMaterialStyle.GRADIENT -> {
        val colors = if (customTint != null) {
            listOf(customTint.copy(alpha = 0.96f), customTint.copy(alpha = 0.72f), Color(0xFF0F172A).copy(alpha = 0.92f))
        } else {
            preset.colors
        }
        Brush.linearGradient(colors = colors)
    }
    CardMaterialStyle.NEUMORPHIC -> Brush.linearGradient(
        colors = listOf(Color(0xFFEAF0F6), Color(0xFFE2E8F0), Color(0xFFF1F5F9))
    )
    CardMaterialStyle.METALLIC -> Brush.linearGradient(
        colors = listOf(Color(0xFF111827), Color(0xFF475569), Color(0xFF1F2937), Color(0xFF64748B))
    )
    CardMaterialStyle.HOLOGRAPHIC -> Brush.linearGradient(
        colors = listOf(Color(0xFF312E81), Color(0xFF0EA5E9), Color(0xFFA855F7), Color(0xFF10B981))
    )
    CardMaterialStyle.CARBON_FIBER -> Brush.linearGradient(
        colors = listOf(Color(0xFF0F172A), Color(0xFF1E293B), Color(0xFF090D16))
    )
    CardMaterialStyle.FROSTED_BENTO -> Brush.linearGradient(
        colors = listOf(Color(0xFFF8FAFC), Color(0xFFE0F2FE), Color(0xFFECFDF5))
    )
    CardMaterialStyle.LINEN -> Brush.linearGradient(
        colors = listOf(Color(0xFFFAF6F0), Color(0xFFF3ECE1), Color(0xFFEBE2D3))
    )
}

private fun DrawScope.drawWaterGlassTexture() {
    // Organic aqua wave layers
    val wave1 = Path().apply {
        moveTo(0f, size.height * 0.62f)
        cubicTo(
            size.width * 0.28f, size.height * 0.44f,
            size.width * 0.68f, size.height * 0.85f,
            size.width, size.height * 0.56f
        )
        lineTo(size.width, size.height)
        lineTo(0f, size.height)
        close()
    }
    drawPath(wave1, color = Color.White.copy(alpha = 0.14f))

    val wave2 = Path().apply {
        moveTo(0f, size.height * 0.8f)
        cubicTo(
            size.width * 0.35f, size.height * 0.66f,
            size.width * 0.72f, size.height * 0.96f,
            size.width, size.height * 0.74f
        )
        lineTo(size.width, size.height)
        lineTo(0f, size.height)
        close()
    }
    drawPath(wave2, color = Color(0xFFA5F3FC).copy(alpha = 0.18f))

    // Frosted specular bubbles
    drawCircle(Color.White.copy(alpha = 0.12f), radius = size.height * 0.46f, center = Offset(size.width * 0.88f, size.height * 0.14f))
    drawCircle(Color.White.copy(alpha = 0.09f), radius = size.height * 0.22f, center = Offset(size.width * 0.18f, size.height * 0.22f))
    drawLine(
        brush = Brush.linearGradient(listOf(Color.White.copy(alpha = 0.45f), Color.Transparent)),
        start = Offset(0f, size.height * 0.08f),
        end = Offset(size.width * 0.8f, 0f),
        strokeWidth = 3f
    )
}

private fun DrawScope.drawFlowerTexture() {
    val petalCenter = Offset(size.width * 0.86f, size.height * 0.28f)
    val petalRadius = size.height * 0.22f
    for (i in 0 until 6) {
        val angle = i * (2.0 * PI / 6.0)
        val cx = petalCenter.x + (cos(angle) * petalRadius * 0.78).toFloat()
        val cy = petalCenter.y + (sin(angle) * petalRadius * 0.78).toFloat()
        drawCircle(
            color = if (i % 2 == 0) Color(0xFFF472B6).copy(alpha = 0.26f) else Color(0xFFC084FC).copy(alpha = 0.22f),
            radius = petalRadius * 0.56f,
            center = Offset(cx, cy)
        )
    }
    drawCircle(Color(0xFFFDE047).copy(alpha = 0.45f), radius = petalRadius * 0.26f, center = petalCenter)

    // Delicate botanical stem & leaf
    val stem = Path().apply {
        moveTo(size.width * 0.72f, size.height)
        quadraticTo(size.width * 0.84f, size.height * 0.65f, petalCenter.x, petalCenter.y + petalRadius * 0.4f)
    }
    drawPath(stem, color = Color(0xFF10B981).copy(alpha = 0.28f), style = Stroke(width = 3.5f, cap = StrokeCap.Round))

    // Second corner blossom
    val smallCenter = Offset(size.width * 0.1f, size.height * 0.86f)
    for (i in 0 until 5) {
        val angle = i * (2.0 * PI / 5.0)
        drawCircle(
            color = Color(0xFFFB7185).copy(alpha = 0.18f),
            radius = size.height * 0.1f,
            center = Offset(
                smallCenter.x + (cos(angle) * size.height * 0.1).toFloat(),
                smallCenter.y + (sin(angle) * size.height * 0.1).toFloat()
            )
        )
    }
}

private fun DrawScope.drawEmbossedTexture() {
    // Inner bevel light edge
    drawRoundRect(
        color = Color.White.copy(alpha = 0.18f),
        topLeft = Offset(10f, 10f),
        size = Size(size.width - 20f, size.height - 20f),
        cornerRadius = CornerRadius(32f, 32f),
        style = Stroke(width = 2.5f)
    )
    // Metallic raised EMV chip silhouette
    drawRoundRect(
        brush = Brush.linearGradient(listOf(Color(0xFFFDE68A), Color(0xFFD97706))),
        topLeft = Offset(size.width * 0.82f, size.height * 0.62f),
        size = Size(44f, 32f),
        cornerRadius = CornerRadius(6f, 6f),
        alpha = 0.7f
    )
    drawCircle(Color.White.copy(alpha = 0.06f), radius = size.height * 0.7f, center = Offset(size.width * 0.15f, -size.height * 0.2f))
}

private fun DrawScope.drawGradientGeometry() {
    drawCircle(Color.White.copy(alpha = 0.07f), radius = size.height * 0.85f, center = Offset(size.width * 0.92f, size.height * 0.12f))
    drawCircle(Color.White.copy(alpha = 0.045f), radius = size.height * 0.55f, center = Offset(size.width * 0.72f, size.height * 0.98f))
}

private fun DrawScope.drawNeumorphicTexture() {
    // Dual soft highlight & recessed shadow ring
    drawRoundRect(
        color = Color.White.copy(alpha = 0.75f),
        topLeft = Offset(8f, 8f),
        size = Size(size.width - 22f, size.height - 22f),
        cornerRadius = CornerRadius(36f, 36f),
        style = Stroke(width = 3f)
    )
    drawCircle(Color(0xFF94A3B8).copy(alpha = 0.14f), radius = size.height * 0.55f, center = Offset(size.width * 0.9f, size.height * 0.85f))
}

private fun DrawScope.drawMetallicTexture() {
    // Brushed horizontal micro-grain
    var y = 0f
    while (y < size.height) {
        drawLine(
            color = Color.White.copy(alpha = 0.04f),
            start = Offset(0f, y),
            end = Offset(size.width, y),
            strokeWidth = 1.2f
        )
        y += 7f
    }
    // Diagonal titanium sheen sweep
    val sheen = Path().apply {
        moveTo(size.width * 0.35f, 0f)
        lineTo(size.width * 0.6f, 0f)
        lineTo(size.width * 0.28f, size.height)
        lineTo(size.width * 0.06f, size.height)
        close()
    }
    drawPath(sheen, color = Color.White.copy(alpha = 0.12f))
}

private fun DrawScope.drawHolographicTexture() {
    drawCircle(
        brush = Brush.radialGradient(listOf(Color(0xFFFDE047).copy(alpha = 0.28f), Color.Transparent)),
        radius = size.height * 0.65f,
        center = Offset(size.width * 0.25f, size.height * 0.2f)
    )
    drawCircle(
        brush = Brush.radialGradient(listOf(Color(0xFFF472B6).copy(alpha = 0.28f), Color.Transparent)),
        radius = size.height * 0.72f,
        center = Offset(size.width * 0.82f, size.height * 0.78f)
    )
    val band = Path().apply {
        moveTo(size.width * 0.55f, 0f)
        lineTo(size.width * 0.75f, 0f)
        lineTo(size.width * 0.35f, size.height)
        lineTo(size.width * 0.15f, size.height)
        close()
    }
    drawPath(band, color = Color.White.copy(alpha = 0.16f))
}

private fun DrawScope.drawCarbonFiberTexture() {
    val step = 16f
    var x = 0f
    while (x < size.width) {
        var y = 0f
        while (y < size.height) {
            val even = (((x / step).toInt() + (y / step).toInt()) % 2 == 0)
            drawRect(
                color = if (even) Color.White.copy(alpha = 0.065f) else Color.Black.copy(alpha = 0.22f),
                topLeft = Offset(x, y),
                size = Size(step - 1f, step - 1f)
            )
            y += step
        }
        x += step
    }
}

private fun DrawScope.drawFrostedBentoTexture() {
    drawRoundRect(
        color = Color.White.copy(alpha = 0.55f),
        topLeft = Offset(size.width * 0.58f, size.height * 0.14f),
        size = Size(size.width * 0.36f, size.height * 0.36f),
        cornerRadius = CornerRadius(24f, 24f)
    )
    drawRoundRect(
        color = Color(0xFF0EA5E9).copy(alpha = 0.12f),
        topLeft = Offset(size.width * 0.62f, size.height * 0.58f),
        size = Size(size.width * 0.32f, size.height * 0.3f),
        cornerRadius = CornerRadius(20f, 20f)
    )
}

private fun DrawScope.drawLinenTexture() {
    val step = 14f
    var y = 0f
    while (y < size.height) {
        drawLine(Color(0xFF9C8469).copy(alpha = 0.08f), Offset(0f, y), Offset(size.width, y), 1f)
        y += step
    }
    var x = 0f
    while (x < size.width) {
        drawLine(Color(0xFF9C8469).copy(alpha = 0.06f), Offset(x, 0f), Offset(x, size.height), 1f)
        x += step
    }
    // Warm stitched inner border
    drawRoundRect(
        color = Color(0xFF8C735B).copy(alpha = 0.28f),
        topLeft = Offset(12f, 12f),
        size = Size(size.width - 24f, size.height - 24f),
        cornerRadius = CornerRadius(28f, 28f),
        style = Stroke(width = 2f)
    )
}
