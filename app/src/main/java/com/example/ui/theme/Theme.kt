package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.i18n.AppLanguage
import com.example.i18n.LocalAppLanguage

private val LightColorScheme = lightColorScheme(
    primary = OrangePrimary,
    onPrimary = Color.White,
    primaryContainer = OrangeSoft,
    onPrimaryContainer = OrangeOnContainer,
    secondary = OrangeVibrant,
    onSecondary = Color.White,
    secondaryContainer = AmberContainer,
    onSecondaryContainer = AmberOnContainer,
    tertiary = EmeraldBright,
    onTertiary = Color.White,
    tertiaryContainer = MintMist,
    onTertiaryContainer = Color(0xFF14532D),
    background = CrispWhiteBackground,
    onBackground = InkPrimary,
    surface = PureWhiteCard,
    onSurface = InkPrimary,
    surfaceVariant = WarmSurfaceVariant,
    onSurfaceVariant = InkMuted,
    surfaceContainerLowest = CrispWhiteBackground,
    surfaceContainerLow = SoftWhiteSurface,
    surfaceContainer = OrangeMist,
    surfaceContainerHigh = OrangeSoft,
    outline = WarmOutline,
    outlineVariant = WarmOutlineLight,
    error = CoralError,
    onError = Color.White,
    errorContainer = CoralContainer,
    onErrorContainer = CoralOnContainer
)

private val DarkColorScheme = darkColorScheme(
    primary = DarkPrimary,
    onPrimary = DarkOnPrimary,
    primaryContainer = DarkPrimaryContainer,
    onPrimaryContainer = DarkOnPrimaryContainer,
    secondary = DarkSecondary,
    onSecondary = DarkOnSecondary,
    secondaryContainer = DarkSecondaryContainer,
    onSecondaryContainer = DarkOnSecondaryContainer,
    tertiary = EmeraldBright,
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFF133A2E),
    onTertiaryContainer = MintMist,
    background = DarkBg,
    onBackground = DarkInk,
    surface = DarkSurface,
    onSurface = DarkInk,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkInkMuted,
    outline = DarkOutline,
    outlineVariant = Color(0xFF3A2D26),
    error = Color(0xFFFF8A75),
    onError = Color(0xFF5D1305),
    errorContainer = Color(0xFF7D2312),
    onErrorContainer = Color(0xFFFFDAD3)
)

val EconShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun EconHscTheme(
    language: AppLanguage = AppLanguage.EN,
    darkTheme: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    CompositionLocalProvider(LocalAppLanguage provides language) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = typographyForLanguage(language),
            shapes = EconShapes,
            content = content
        )
    }
}
