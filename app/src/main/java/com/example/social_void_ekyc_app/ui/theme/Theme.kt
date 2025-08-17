package com.example.social_void_ekyc_app.ui.theme

import android.app.Activity
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

private val light = lightColorScheme(
    primary = Color(0xFF2F80ED),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD6E4FF),
    onPrimaryContainer = Color(0xFF001A40),
    secondary = Color(0xFF6B7A90),
    onSecondary = Color.White,
    background = Color(0xFFF5F7FB),
    surface = Color(0xFFFFFFFF),
    error = Color(0xFFB3261E)
)

private val dark = darkColorScheme(
    primary = Color(0xFF8CB4FF),
    onPrimary = Color(0xFF002D6C),
    background = Color(0xFF0E141C),
    surface = Color(0xFF111827)
)

@Composable
fun AppTheme(darkTheme: Boolean = false, content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = if (darkTheme) dark else light, content = content)
}

