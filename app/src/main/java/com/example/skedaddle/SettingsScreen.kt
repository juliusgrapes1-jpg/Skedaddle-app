package com.example.skedaddle

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun SettingsScreen(
    onBack: () -> Unit,
    onHome: () -> Unit,
    onSchedule: () -> Unit,
    onAddClass: () -> Unit,
    onReminders: () -> Unit
) {
    val c = SkedTheme.colors
    val context = LocalContext.current

    Column(modifier = Modifier.fillMaxSize().skedBackdrop()) {

        Column(
            modifier = Modifier
                .weight(1f)
                .statusBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                BackButton(onClick = onBack)
                Spacer(Modifier.width(12.dp))
                Column {
                    Text("Settings", fontSize = 20.sp, fontWeight = FontWeight.Medium)
                    Text("Make the app feel right for you", fontSize = 12.sp, color = c.textSecondary)
                }
            }

            SettingsLabel("TEXT SIZE")
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .shadow(3.dp, RoundedCornerShape(16.dp))
                    .background(c.card, RoundedCornerShape(16.dp))
                    .padding(16.dp)
            ) {
                Text("Text size", fontSize = 16.sp, fontWeight = FontWeight.Medium)
                Text("Choose a comfortable reading size", fontSize = 12.sp, color = c.textSecondary)
                Spacer(Modifier.height(12.dp))
                SegmentedPicker(
                    options = TextSizeOption.values().map { it.label },
                    selected = AppSettings.textSize.label,
                    onSelect = { label ->
                        AppSettings.textSize = TextSizeOption.values().first { it.label == label }
                    }
                )
                Spacer(Modifier.height(14.dp))
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(c.field, RoundedCornerShape(12.dp))
                        .border(0.5.dp, c.border, RoundedCornerShape(12.dp))
                        .padding(14.dp)
                ) {
                    Text("PREVIEW", fontSize = 10.sp, color = c.textSecondary)
                    Spacer(Modifier.height(5.dp))
                    Text("Mobile Application Development", fontSize = 15.sp, fontWeight = FontWeight.Medium)
                    Spacer(Modifier.height(3.dp))
                    Text("8:00 AM – 10:00 AM · Acad 105", fontSize = 12.sp, color = c.textSecondary)
                }
            }

            SettingsLabel("APPEARANCE")
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .shadow(3.dp, RoundedCornerShape(16.dp))
                    .background(c.card, RoundedCornerShape(16.dp))
                    .padding(16.dp)
            ) {
                Text("Theme", fontSize = 16.sp, fontWeight = FontWeight.Medium)
                Text("Pick a light or dark look", fontSize = 12.sp, color = c.textSecondary)
                Spacer(Modifier.height(12.dp))
                SegmentedPicker(
                    options = listOf("Light", "Dark"),
                    selected = if (AppSettings.darkMode) "Dark" else "Light",
                    onSelect = { AppSettings.darkMode = (it == "Dark") },
                    labels = mapOf("Light" to "☀️  Light", "Dark" to "🌙  Dark")
                )
            }

            SettingsLabel("SOUND")
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .shadow(3.dp, RoundedCornerShape(16.dp))
                    .background(c.card, RoundedCornerShape(16.dp))
                    .padding(16.dp)
            ) {
                Text("Reminder sound", fontSize = 16.sp, fontWeight = FontWeight.Medium)
                Text("Play a sound when a class is about to start", fontSize = 12.sp, color = c.textSecondary)
                Spacer(Modifier.height(12.dp))
                SegmentedPicker(
                    options = listOf("On", "Off"),
                    selected = if (SoundSettings.enabled) "On" else "Off",
                    onSelect = { SoundSettings.set(context, it == "On") },
                    labels = mapOf("On" to "🔊  On", "Off" to "🔇  Off")
                )
            }

            Spacer(Modifier.height(16.dp))
        }

        SkedBottomBar(
            selected = "profile",
            onHome = onHome,
            onSchedule = onSchedule,
            onAddClass = onAddClass,
            onReminders = onReminders,
            onProfile = onBack
        )
    }
}

@Composable
private fun SettingsLabel(text: String) {
    Text(
        text,
        fontSize = 12.sp,
        fontWeight = FontWeight.Medium,
        color = SkedTheme.colors.textSecondary,
        modifier = Modifier.padding(top = 22.dp, bottom = 8.dp)
    )
}

@Composable
private fun SegmentedPicker(
    options: List<String>,
    selected: String,
    onSelect: (String) -> Unit,
    labels: Map<String, String> = emptyMap()
) {
    val c = SkedTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(c.track, RoundedCornerShape(12.dp))
            .padding(3.dp)
    ) {
        options.forEach { option ->
            val isOn = option == selected
            Box(
                modifier = Modifier
                    .weight(1f)
                    .background(
                        if (isOn) SkedBlue else Color.Transparent,
                        RoundedCornerShape(9.dp)
                    )
                    .clickable { onSelect(option) }
                    .padding(vertical = 11.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    labels[option] ?: option,
                    fontSize = 14.sp,
                    textAlign = TextAlign.Center,
                    fontWeight = if (isOn) FontWeight.Medium else FontWeight.Normal,
                    color = if (isOn) Color.White else c.textSecondary
                )
            }
        }
    }
}