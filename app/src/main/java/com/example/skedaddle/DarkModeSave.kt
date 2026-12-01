package com.example.skedaddle

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext

@Composable
fun PersistSettings() {
    val context = LocalContext.current
    val prefs = remember {
        context.getSharedPreferences("skedaddle_settings", Context.MODE_PRIVATE)
    }

    // Load saved choices once, before the first screen is drawn
    remember {
        AppSettings.darkMode = prefs.getBoolean("dark", false)
        val saved = prefs.getString("textSize", AppSettings.textSize.name)
        AppSettings.textSize =
            TextSizeOption.values().firstOrNull { it.name == saved } ?: AppSettings.textSize
        true
    }

    // Save every time a choice changes
    LaunchedEffect(AppSettings.darkMode, AppSettings.textSize) {
        prefs.edit()
            .putBoolean("dark", AppSettings.darkMode)
            .putString("textSize", AppSettings.textSize.name)
            .apply()
    }
}