package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp

private val RifqatLightColorScheme = lightColorScheme(
    primary = EmeraldPrimary,
    onPrimary = Color.White,
    primaryContainer = EmeraldTint,
    onPrimaryContainer = EmeraldDeep,
    secondary = GoldMuted,
    onSecondary = Color.White,
    secondaryContainer = GoldSoftContainer,
    onSecondaryContainer = GoldDarkText,
    tertiary = EmeraldMedium,
    onTertiary = Color.White,
    tertiaryContainer = EmeraldTintSoft,
    onTertiaryContainer = EmeraldDeep,
    background = IvoryBackground,
    onBackground = CharcoalText,
    surface = IvorySurface,
    onSurface = CharcoalText,
    surfaceVariant = IvoryCard,
    onSurfaceVariant = SlateText,
    surfaceContainerLowest = IvoryCard,
    surfaceContainerLow = IvoryBackground,
    surfaceContainer = IvorySurface,
    surfaceContainerHigh = EmeraldTintSoft,
    outline = IvoryOutline,
    error = ErrorCrimson,
    onError = Color.White,
    errorContainer = ErrorContainerLight
)

private val RifqatDarkColorScheme = darkColorScheme(
    primary = GoldBright,
    onPrimary = NightEmeraldBg,
    primaryContainer = EmeraldPrimary,
    onPrimaryContainer = EmeraldTint,
    secondary = EmeraldLight,
    onSecondary = NightEmeraldBg,
    secondaryContainer = NightEmeraldElevated,
    onSecondaryContainer = GoldBright,
    tertiary = GoldMuted,
    onTertiary = NightEmeraldBg,
    background = NightEmeraldBg,
    onBackground = NightIvoryText,
    surface = NightEmeraldSurface,
    onSurface = NightIvoryText,
    surfaceVariant = NightEmeraldCard,
    onSurfaceVariant = NightMutedText,
    surfaceContainerLowest = NightEmeraldBg,
    surfaceContainerLow = NightEmeraldSurface,
    surfaceContainer = NightEmeraldCard,
    surfaceContainerHigh = NightEmeraldElevated,
    outline = NightEmeraldOutline,
    error = ErrorNight,
    onError = NightEmeraldBg,
    errorContainer = ErrorContainerNight
)

val RifqatShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun RifqatAlDhikrTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) RifqatDarkColorScheme else RifqatLightColorScheme
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = RifqatTypography,
            shapes = RifqatShapes,
            content = content
        )
    }
}
