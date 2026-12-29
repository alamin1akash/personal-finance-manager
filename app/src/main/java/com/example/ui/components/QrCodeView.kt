package com.example.ui.components

import android.graphics.Bitmap
import android.graphics.Color as AndroidColor
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter

/**
 * Generates a crisp, scannable QR code ImageBitmap locally using ZXing.
 * Zero camera/storage permissions required. Always renders on a white quiet zone
 * so scanners work cleanly in both Light and Dark modes.
 */
@Composable
fun QrCodeView(
    content: String,
    contentDescription: String,
    size: Dp = 196.dp,
    modifier: Modifier = Modifier
) {
    val bitmap: ImageBitmap? = remember(content) {
        generateQrBitmap(content, 512)?.asImageBitmap()
    }

    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(16.dp))
            .background(Color.White)
            .padding(12.dp),
        contentAlignment = Alignment.Center
    ) {
        if (bitmap != null) {
            Image(
                bitmap = bitmap,
                contentDescription = contentDescription,
                modifier = Modifier.size(size - 24.dp)
            )
        } else {
            Text(
                text = "QR unavailable",
                style = MaterialTheme.typography.bodySmall,
                color = Color.DarkGray
            )
        }
    }
}

private fun generateQrBitmap(content: String, pxSize: Int): Bitmap? {
    if (content.isBlank()) return null
    return try {
        val hints = mapOf(
            EncodeHintType.MARGIN to 1,
            EncodeHintType.CHARACTER_SET to "UTF-8"
        )
        val matrix = QRCodeWriter().encode(content, BarcodeFormat.QR_CODE, pxSize, pxSize, hints)
        val pixels = IntArray(pxSize * pxSize)
        for (y in 0 until pxSize) {
            val offset = y * pxSize
            for (x in 0 until pxSize) {
                pixels[offset + x] = if (matrix.get(x, y)) AndroidColor.BLACK else AndroidColor.WHITE
            }
        }
        Bitmap.createBitmap(pxSize, pxSize, Bitmap.Config.ARGB_8888).apply {
            setPixels(pixels, 0, pxSize, 0, 0, pxSize, pxSize)
        }
    } catch (_: Exception) {
        null
    }
}
