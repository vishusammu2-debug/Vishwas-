package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.data.ThemeAccent

val NuetronShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun NuetronTheme(
    accent: ThemeAccent = ThemeAccent.ELECTRIC_BLUE,
    content: @Composable () -> Unit
) {
    val primaryColor = when (accent) {
        ThemeAccent.ELECTRIC_BLUE -> ElectricBlue
        ThemeAccent.ICY_CYAN -> IcyCyan
        ThemeAccent.ROYAL_VIOLET -> SubtleViolet
    }
    val secondaryColor = when (accent) {
        ThemeAccent.ELECTRIC_BLUE -> IcyCyan
        ThemeAccent.ICY_CYAN -> ElectricBlue
        ThemeAccent.ROYAL_VIOLET -> IcyCyan
    }

    val colorScheme = darkColorScheme(
        primary = primaryColor,
        onPrimary = Color.White,
        primaryContainer = NavySurfaceHigh,
        onPrimaryContainer = MetallicSilver,
        secondary = secondaryColor,
        onSecondary = MidnightBlack,
        secondaryContainer = DeepNavy,
        onSecondaryContainer = IcyCyan,
        tertiary = SubtleViolet,
        onTertiary = Color.White,
        background = MidnightBlack,
        onBackground = MetallicSilver,
        surface = DeepNavy,
        onSurface = MetallicSilver,
        surfaceVariant = NavySurface,
        onSurfaceVariant = SilverMuted,
        outline = GlassBorder,
        error = CrimsonError,
        onError = Color.White
    )

    MaterialTheme(
        colorScheme = colorScheme,
        typography = NuetronTypography,
        shapes = NuetronShapes,
        content = content
    )
}
