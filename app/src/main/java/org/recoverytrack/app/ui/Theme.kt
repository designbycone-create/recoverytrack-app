package org.recoverytrack.app.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val Teal = Color(0xFF1F5F57)
val TealDark = Color(0xFF164743)
val Ink = Color(0xFF192B2E)
val Cream = Color(0xFFF7EBDE)
val Paper = Color(0xFFFBF8F4)
val Sun = Color(0xFFF3873F)
val Marker = Color(0xFFF8C662)
val Accent = Color(0xFFB35309)
val Line = Color(0xFFE5DCD1)
val Muted = Color(0xFF5E7478)
val Help = Color(0xFFBA1C1C)

private val scheme = lightColorScheme(
    primary = Teal,
    onPrimary = Color.White,
    secondary = Accent,
    onSecondary = Color.White,
    background = Paper,
    onBackground = Ink,
    surface = Color.White,
    onSurface = Ink,
    surfaceVariant = Cream,
    onSurfaceVariant = Muted,
    error = Help,
    outline = Line,
)

@Composable
fun StillRisingTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = scheme, content = content)
}
