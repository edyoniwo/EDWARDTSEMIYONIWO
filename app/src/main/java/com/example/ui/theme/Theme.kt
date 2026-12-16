package com.example.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

private val CampusDarkColorScheme = darkColorScheme(
    primary = TealLuminous,
    onPrimary = NavyObsidian,
    primaryContainer = TealDarkContainer,
    onPrimaryContainer = TealSoftContainer,
    secondary = GoldBright,
    onSecondary = NavyObsidian,
    secondaryContainer = GoldDarkContainer,
    onSecondaryContainer = GoldSoftContainer,
    tertiary = Color(0xFF60A5FA),
    onTertiary = NavyObsidian,
    background = NavyObsidian,
    onBackground = PureWhite,
    surface = NavyCardDark,
    onSurface = PureWhite,
    surfaceVariant = NavyElevatedDark,
    onSurfaceVariant = Color(0xFFCBD5E1),
    outline = DarkOutline,
    error = Color(0xFFF87171),
    onError = CrimsonDark,
    errorContainer = CrimsonDark,
    onErrorContainer = CrimsonSoft
)

private val CampusLightColorScheme = lightColorScheme(
    primary = NavyDeep,
    onPrimary = PureWhite,
    primaryContainer = Color(0xFFDCE8F8),
    onPrimaryContainer = NavyDeep,
    secondary = TealPrimary,
    onSecondary = PureWhite,
    secondaryContainer = TealSoftContainer,
    onSecondaryContainer = Color(0xFF0B4F4A),
    tertiary = GoldAccent,
    onTertiary = PureWhite,
    tertiaryContainer = GoldSoftContainer,
    onTertiaryContainer = Color(0xFF78350F),
    background = IvoryBackground,
    onBackground = SlateInk,
    surface = PureWhite,
    onSurface = SlateInk,
    surfaceVariant = SoftSurfaceVariant,
    onSurfaceVariant = SlateMuted,
    outline = SubtleOutline,
    error = CrimsonDanger,
    onError = PureWhite,
    errorContainer = CrimsonSoft,
    onErrorContainer = CrimsonDark
)

val CampusShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun CampusCoreTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> CampusDarkColorScheme
        else -> CampusLightColorScheme
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = CampusTypography,
        shapes = CampusShapes,
        content = content
    )
}
