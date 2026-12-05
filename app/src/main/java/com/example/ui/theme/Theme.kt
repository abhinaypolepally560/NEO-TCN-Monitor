package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val ClinicalLightColorScheme = lightColorScheme(
    primary = MedicalBlue,
    onPrimary = Color.White,
    primaryContainer = SkyTint,
    onPrimaryContainer = NavyPrimary,
    secondary = NavyPrimary,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFDCE7F7),
    onSecondaryContainer = NavyPrimary,
    tertiary = NormalEmerald,
    onTertiary = Color.White,
    tertiaryContainer = NormalEmeraldBg,
    onTertiaryContainer = Color(0xFF065F46),
    error = SeizureCrimson,
    onError = Color.White,
    errorContainer = SeizureCrimsonBg,
    onErrorContainer = Color(0xFF991B1B),
    background = IceBackground,
    onBackground = SlateText,
    surface = CardWhite,
    onSurface = SlateText,
    surfaceVariant = Color(0xFFEFF6FF),
    onSurfaceVariant = MutedSlate,
    outline = SoftBorder,
    outlineVariant = Color(0xFFE2E8F0)
)

val NeoGuardShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp)
)

@Composable
fun NeoGuardTheme(
    content: @Composable () -> Unit
) {
    // Deliberately enforces the requested crisp white, light-blue, and navy clinical dashboard palette
    MaterialTheme(
        colorScheme = ClinicalLightColorScheme,
        typography = NeoGuardTypography,
        shapes = NeoGuardShapes,
        content = content
    )
}
