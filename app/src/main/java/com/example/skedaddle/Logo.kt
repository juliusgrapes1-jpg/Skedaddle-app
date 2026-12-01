package com.example.skedaddle

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

val SkedBlue = Color(0xFF2563EB)
val SkedBackground = Color(0xFFF5F9FA)
val SkedGrey = Color(0xFF6B7280)
val SkedLightBlue = Color(0xFFDBEAFE)

private val logoBlue = Color(0xFF4A63F0)
private val logoPurple = Color(0xFF9B5CF6)
private val logoRing = Color(0xFFE4DCFF)

@Composable
fun SkedaddleLogo(modifier: Modifier = Modifier, logoSize: Dp = 150.dp) {
    Canvas(modifier = modifier.size(logoSize)) {
        val s = size.minDimension / 120f
        fun p(x: Float, y: Float) = Offset(x * s, y * s)

        // Rounded square with the blue to purple gradient
        drawRoundRect(
            brush = Brush.linearGradient(
                listOf(logoBlue, logoPurple),
                start = Offset.Zero,
                end = Offset(size.width, size.height)
            ),
            cornerRadius = CornerRadius(30f * s, 30f * s)
        )

        // Clock face
        val c = p(58f, 58f)
        drawCircle(Color.White.copy(alpha = 0.3f), radius = 46f * s, center = c, style = Stroke(width = 2f * s))
        drawCircle(Color.White, radius = 37f * s, center = c)
        drawCircle(logoRing, radius = 32f * s, center = c, style = Stroke(width = 3f * s))

        // Tick marks
        for (i in 0 until 12) {
            val a = i * 30.0 * PI / 180.0
            val dx = sin(a).toFloat()
            val dy = -cos(a).toFloat()
            val bold = i % 3 == 0
            val r1 = if (bold) 21f else 24f
            val r2 = 27f
            drawLine(
                color = if (bold) logoBlue else logoPurple,
                start = Offset(c.x + dx * r1 * s, c.y + dy * r1 * s),
                end = Offset(c.x + dx * r2 * s, c.y + dy * r2 * s),
                strokeWidth = (if (bold) 3.5f else 2f) * s,
                cap = StrokeCap.Round
            )
        }

        // Hands and center dot
        drawLine(logoBlue, c, p(58f, 37f), strokeWidth = 5.5f * s, cap = StrokeCap.Round)
        drawLine(logoPurple, c, p(71f, 65f), strokeWidth = 5.5f * s, cap = StrokeCap.Round)
        drawCircle(logoBlue, radius = 4.5f * s, center = c)

        // Check badge
        val b = p(93f, 93f)
        drawCircle(Color.White, radius = 15f * s, center = b)
        drawCircle(logoPurple, radius = 15f * s, center = b, style = Stroke(width = 3f * s))
        val check = Path().apply {
            moveTo(86f * s, 93f * s)
            lineTo(91f * s, 98f * s)
            lineTo(100f * s, 88f * s)
        }
        drawPath(
            check,
            logoBlue,
            style = Stroke(width = 4.5f * s, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
    }
}