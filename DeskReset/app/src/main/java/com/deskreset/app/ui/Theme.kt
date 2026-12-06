package com.deskreset.app.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

@Composable
fun DeskResetTheme(content: @Composable () -> Unit) {
    val scheme = if (isSystemInDarkTheme())
        darkColorScheme(primary = Color(0xFF5FD3A5), secondary = Color(0xFFFFB86B))
    else
        lightColorScheme(primary = Color(0xFF0F7A5A), secondary = Color(0xFFD97706))
    MaterialTheme(colorScheme = scheme, content = content)
}
