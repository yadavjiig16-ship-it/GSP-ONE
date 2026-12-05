package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.dp

private val AppShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun GspMartTheme(
    accentColor: Color = Amber500,
    content: @Composable () -> Unit
) {
    val onAccent = if (accentColor.luminance() > 0.42f) Slate950 else PureWhite
    val colorScheme = lightColorScheme(
        primary = accentColor,
        onPrimary = onAccent,
        primaryContainer = accentColor.copy(alpha = 0.16f),
        onPrimaryContainer = Slate900,
        secondary = Slate900,
        onSecondary = PureWhite,
        secondaryContainer = Slate800,
        onSecondaryContainer = PureWhite,
        tertiary = Emerald600,
        onTertiary = PureWhite,
        tertiaryContainer = Emerald50,
        onTertiaryContainer = Emerald700,
        error = Ruby600,
        onError = PureWhite,
        errorContainer = Ruby50,
        onErrorContainer = Ruby700,
        background = Slate50,
        onBackground = Slate900,
        surface = PureWhite,
        onSurface = Slate900,
        surfaceVariant = Slate100,
        onSurfaceVariant = Slate700,
        outline = Slate200,
        outlineVariant = Slate300,
    )

    MaterialTheme(
        colorScheme = colorScheme,
        typography = AppTypography,
        shapes = AppShapes,
        content = content
    )
}
