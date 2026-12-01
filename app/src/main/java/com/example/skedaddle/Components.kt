package com.example.skedaddle

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun BackButton(onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(40.dp)
            .background(SkedTheme.colors.card, CircleShape)
            .border(0.5.dp, SkedTheme.colors.border, CircleShape)
            .clickable { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Text("←", fontSize = 18.sp)
    }
}

@Composable
fun Modifier.skedBackdrop(): Modifier {
    val c = SkedTheme.colors
    val isDark = c.backgroundTop.luminance() < 0.5f

    val base = this.background(
        Brush.verticalGradient(
            colorStops = arrayOf(
                0.0f to c.backgroundTop,
                0.3f to c.backgroundMid,
                0.6f to c.backgroundBottom,
                1.0f to c.backgroundBottom
            )
        )
    )

    // No glow in dark mode
    if (isDark) return base

    return base.drawBehind {
        val w = size.width
        val h = size.height
        fun glow(cx: Float, cy: Float, color: Color) {
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(color, Color.Transparent),
                    center = Offset(cx * w, cy * h),
                    radius = w * 0.95f
                )
            )
        }
        glow(0.12f, 0.06f, Color(0xFF4A63F0).copy(alpha = 0.30f))
        glow(0.92f, 0.10f, Color(0xFF9B5CF6).copy(alpha = 0.28f))
        glow(0.88f, 0.62f, Color(0xFF78A0FF).copy(alpha = 0.18f))
        glow(0.04f, 0.78f, Color(0xFFBE8CFF).copy(alpha = 0.18f))
    }
}