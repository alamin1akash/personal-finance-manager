package com.example.ui.components

import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.AppIconBrandingConfig
import com.example.ui.theme.LocalAppIconBranding
import java.io.File

/**
 * Renders the active My Finance brand logo: uploaded custom logo image if present,
 * otherwise the selected built-in launcher icon preset.
 */
@Composable
fun BrandLogoView(
    size: Dp = 44.dp,
    cornerRadius: Dp = 14.dp,
    branding: AppIconBrandingConfig = LocalAppIconBranding.current,
    modifier: Modifier = Modifier
) {
    val customBitmap = remember(branding.customLogoPath, branding.logoVersion) {
        branding.customLogoPath?.let { path ->
            runCatching {
                val f = File(path)
                if (f.exists()) BitmapFactory.decodeFile(f.absolutePath)?.asImageBitmap() else null
            }.getOrNull()
        }
    }

    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(cornerRadius))
            .background(
                Brush.linearGradient(
                    colors = listOf(branding.preset.primaryColor, branding.preset.accentColor)
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        if (customBitmap != null) {
            Image(
                bitmap = customBitmap,
                contentDescription = "My Finance Logo",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Icon(
                imageVector = Icons.Default.AccountBalanceWallet,
                contentDescription = "My Finance",
                tint = branding.preset.glyphColor,
                modifier = Modifier.size(size * 0.56f)
            )
        }
    }
}
