package com.example.skedaddle

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val welcomeBlue = Color(0xFF4A63F0)
private val welcomePurple = Color(0xFF9B5CF6)
private val welcomeGradient = listOf(welcomeBlue, welcomePurple)

// Background style: 0 = soft color glow, 1 = flowing lines
private const val BG_STYLE = 0

private fun DrawScope.welcomeBackground() {
    val w = size.width
    val h = size.height
    if (BG_STYLE == 0) {
        fun glow(cx: Float, cy: Float, color: Color) {
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(color, Color.Transparent),
                    center = Offset(cx * w, cy * h),
                    radius = w * 0.95f
                )
            )
        }
        glow(0.12f, 0.06f, welcomeBlue.copy(alpha = 0.34f))
        glow(0.92f, 0.10f, welcomePurple.copy(alpha = 0.32f))
        glow(0.88f, 0.58f, Color(0xFF78A0FF).copy(alpha = 0.22f))
        glow(0.04f, 0.68f, Color(0xFFBE8CFF).copy(alpha = 0.22f))
    } else {
        val sx = w / 330f
        val sy = h / 714f
        for (i in 0 until 12) {
            val y = 40f + i * 9f
            val op = 0.34f - i * 0.022f
            val path = Path().apply {
                moveTo(-20f * sx, (y + 50f) * sy)
                cubicTo(70f * sx, (y - 30f) * sy, 170f * sx, (y + 130f) * sy, 350f * sx, (y + 20f) * sy)
            }
            drawPath(
                path,
                brush = Brush.horizontalGradient(
                    listOf(welcomeBlue.copy(alpha = op), welcomePurple.copy(alpha = op)),
                    startX = 0f, endX = w
                ),
                style = Stroke(width = 1.4.dp.toPx())
            )
        }
        for (j in 0 until 8) {
            val y = 500f + j * 9f
            val op = 0.16f - j * 0.015f
            val path = Path().apply {
                moveTo(-20f * sx, (y + 30f) * sy)
                cubicTo(90f * sx, (y - 40f) * sy, 200f * sx, (y + 70f) * sy, 350f * sx, (y - 10f) * sy)
            }
            drawPath(
                path,
                brush = Brush.horizontalGradient(
                    listOf(welcomeBlue.copy(alpha = op), welcomePurple.copy(alpha = op)),
                    startX = 0f, endX = w
                ),
                style = Stroke(width = 1.2.dp.toPx())
            )
        }
    }
}

@Composable
fun WelcomeScreen(onGetStarted: () -> Unit, onLogIn: () -> Unit) {
    val c = SkedTheme.colors
    val screenHeight = LocalConfiguration.current.screenHeightDp
    val logoSize = if (screenHeight < 720) 170.dp else 215.dp

    Column(
        modifier = Modifier
            .fillMaxSize()
            .skedBackdrop()
            .drawBehind { welcomeBackground() }
            .systemBarsPadding()
            .padding(horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Title, logo and tagline together in the middle
        Column(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = buildAnnotatedString {
                    withStyle(SpanStyle(color = SkedBlue)) { append("Sked") }
                    withStyle(SpanStyle(color = c.textPrimary)) { append("addle") }
                },
                fontSize = 38.sp,
                fontWeight = FontWeight.Medium
            )
            Spacer(Modifier.height(22.dp))
            SkedaddleLogo(logoSize = logoSize)
            Spacer(Modifier.height(22.dp))
            Text(
                text = buildAnnotatedString {
                    withStyle(SpanStyle(color = c.textPrimary)) { append("Your academic life,\n") }
                    withStyle(SpanStyle(brush = Brush.linearGradient(welcomeGradient))) {
                        append("organized.")
                    }
                },
                fontSize = 20.sp,
                lineHeight = 27.sp,
                fontWeight = FontWeight.Medium,
                textAlign = TextAlign.Center
            )
        }

        // Bottom: features and buttons
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FeatureTile(
                    Icons.Filled.DateRange, "Smart\nScheduling",
                    c.accentSoft, c.accentText, Modifier.weight(1f)
                )
                FeatureTile(
                    Icons.Filled.Notifications, "Timely\nReminders",
                    c.amberSoft, c.amberText, Modifier.weight(1f)
                )
                FeatureTile(
                    Icons.Filled.CheckCircle, "Stay\nProductive",
                    SkedTints.greenSoft, SkedTints.greenText, Modifier.weight(1f)
                )
            }

            Spacer(Modifier.height(20.dp))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .clip(RoundedCornerShape(28.dp))
                    .background(Brush.linearGradient(welcomeGradient))
                    .clickable { onGetStarted() },
                contentAlignment = Alignment.Center
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Get Started", fontSize = 16.sp, fontWeight = FontWeight.Medium, color = Color.White)
                    Spacer(Modifier.width(8.dp))
                    Text("→", fontSize = 18.sp, color = Color.White)
                }
            }

            Spacer(Modifier.height(10.dp))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .clip(RoundedCornerShape(28.dp))
                    .background(c.card)
                    .border(1.dp, c.border, RoundedCornerShape(28.dp))
                    .clickable { onLogIn() },
                contentAlignment = Alignment.Center
            ) {
                Text("Log In", fontSize = 15.sp, color = c.textPrimary)
            }

            Spacer(Modifier.height(12.dp))
        }
    }
}

@Composable
private fun FeatureTile(
    icon: ImageVector,
    title: String,
    chipColor: Color,
    iconColor: Color,
    modifier: Modifier = Modifier
) {
    val c = SkedTheme.colors
    val shape = RoundedCornerShape(16.dp)
    Column(
        modifier = modifier
            .background(c.card, shape)
            .border(1.dp, c.border, shape)
            .padding(vertical = 14.dp, horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .background(chipColor, RoundedCornerShape(11.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = iconColor, modifier = Modifier.size(19.dp))
        }
        Spacer(Modifier.height(9.dp))
        Text(
            title,
            fontSize = 12.sp,
            lineHeight = 16.sp,
            fontWeight = FontWeight.Medium,
            color = c.textPrimary,
            textAlign = TextAlign.Center
        )
    }
}