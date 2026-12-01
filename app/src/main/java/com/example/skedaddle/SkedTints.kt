package com.example.skedaddle

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

object SkedTints {
    val greenSoft: Color
        @Composable get() = if (AppSettings.darkMode) Color(0xFF14352A) else Color(0xFFDDF5E6)
    val greenText: Color
        @Composable get() = if (AppSettings.darkMode) Color(0xFF6EE7B7) else Color(0xFF17784A)
    val purpleSoft: Color
        @Composable get() = if (AppSettings.darkMode) Color(0xFF2A2250) else Color(0xFFEBE4FE)
    val purpleText: Color
        @Composable get() = if (AppSettings.darkMode) Color(0xFFC4B5FD) else Color(0xFF5B3FC4)
    val dangerSoft: Color
        @Composable get() = if (AppSettings.darkMode) Color(0xFF3A1F24) else Color(0xFFFFF5F5)
    val dangerText: Color
        @Composable get() = if (AppSettings.darkMode) Color(0xFFF87171) else Color(0xFFA32D2D)
    val dangerBorder: Color
        @Composable get() = if (AppSettings.darkMode) Color(0xFF6B2F38) else Color(0xFFE8A0A0)
}