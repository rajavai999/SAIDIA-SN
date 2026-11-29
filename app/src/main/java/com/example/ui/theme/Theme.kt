package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val LightColorScheme = lightColorScheme(
    primary = VibrantOrange,
    onPrimary = PureWhite,
    primaryContainer = SoftOrangeContainer,
    onPrimaryContainer = OnSoftOrange,
    secondary = Charcoal,
    onSecondary = PureWhite,
    secondaryContainer = SurfaceVariantLight,
    onSecondaryContainer = Charcoal,
    tertiary = EmeraldAction,
    onTertiary = PureWhite,
    background = OffWhiteBackground,
    onBackground = Charcoal,
    surface = CardSurfaceLight,
    onSurface = Charcoal,
    surfaceVariant = SurfaceVariantLight,
    onSurfaceVariant = MutedGray,
    outline = OutlineLight,
    error = ErrorRed,
    onError = PureWhite
)

private val DarkColorScheme = darkColorScheme(
    primary = VibrantOrange,
    onPrimary = PureWhite,
    primaryContainer = DeepOrange,
    onPrimaryContainer = PureWhite,
    secondary = PureWhite,
    onSecondary = Charcoal,
    secondaryContainer = DarkSurfaceVariant,
    onSecondaryContainer = PureWhite,
    tertiary = EmeraldAction,
    onTertiary = PureWhite,
    background = DarkBackground,
    onBackground = PureWhite,
    surface = DarkSurface,
    onSurface = PureWhite,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = OutlineLight,
    outline = DarkOutline,
    error = ErrorRed,
    onError = PureWhite
)

private val AdminLightColorScheme = lightColorScheme(
    primary = VibrantOrange,
    onPrimary = PureWhite,
    primaryContainer = SoftOrangeContainer,
    onPrimaryContainer = OnSoftOrange,
    secondary = AdminDeepSlate,
    onSecondary = PureWhite,
    secondaryContainer = AdminSurfaceVariantLight,
    onSecondaryContainer = AdminMidnightNavy,
    tertiary = AdminTealAccent,
    onTertiary = PureWhite,
    background = AdminBackgroundLight,
    onBackground = AdminMidnightNavy,
    surface = AdminSurfaceLight,
    onSurface = AdminMidnightNavy,
    surfaceVariant = AdminSurfaceVariantLight,
    onSurfaceVariant = MutedGray,
    outline = AdminOutlineLight,
    error = ErrorRed,
    onError = PureWhite
)

private val AdminDarkColorScheme = darkColorScheme(
    primary = VibrantOrange,
    onPrimary = PureWhite,
    primaryContainer = DeepOrange,
    onPrimaryContainer = PureWhite,
    secondary = AdminTealAccent,
    onSecondary = PureWhite,
    secondaryContainer = AdminDeepSlate,
    onSecondaryContainer = PureWhite,
    tertiary = AdminIndigoAccent,
    onTertiary = PureWhite,
    background = AdminMidnightNavy,
    onBackground = PureWhite,
    surface = AdminDeepSlate,
    onSurface = PureWhite,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = OutlineLight,
    outline = DarkOutline,
    error = ErrorRed,
    onError = PureWhite
)

val SaidiaShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp)
)

@Composable
fun SaidiaSnTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        shapes = SaidiaShapes,
        content = content
    )
}

@Composable
fun SaidiaAdminTheme(
    darkTheme: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) AdminDarkColorScheme else AdminLightColorScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        shapes = SaidiaShapes,
        content = content
    )
}
