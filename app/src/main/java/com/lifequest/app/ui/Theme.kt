package com.lifequest.app.ui
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
private val LifeQuestColors = darkColorScheme(
    primary = Color(0xFFB69CFF), onPrimary = Color(0xFF21134D),
    secondary = Color(0xFF68E0D0), background = Color(0xFF0B0A12),
    surface = Color(0xFF151321), surfaceVariant = Color(0xFF242136),
    onBackground = Color(0xFFF3F0FF), onSurface = Color(0xFFF3F0FF),
    onSurfaceVariant = Color(0xFFB5B0C8)
)
@Composable fun LifeQuestTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = LifeQuestColors, content = content)
}
