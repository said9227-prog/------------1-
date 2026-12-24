package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp

private val LightColorScheme = lightColorScheme(
    primary = EmeraldPrimary,
    onPrimary = EmeraldOnPrimary,
    primaryContainer = EmeraldPrimaryContainer,
    onPrimaryContainer = EmeraldOnPrimaryContainer,
    secondary = SlateSecondary,
    onSecondary = SlateOnSecondary,
    secondaryContainer = SlateSecondaryContainer,
    onSecondaryContainer = SlateOnSecondaryContainer,
    tertiary = AmberTertiary,
    onTertiary = AmberOnTertiary,
    tertiaryContainer = AmberTertiaryContainer,
    onTertiaryContainer = AmberOnTertiaryContainer,
    error = ErrorLight,
    onError = OnErrorLight,
    errorContainer = ErrorContainerLight,
    onErrorContainer = OnErrorContainerLight,
    background = BackgroundLight,
    onBackground = OnBackgroundLight,
    surface = SurfaceLight,
    onSurface = OnSurfaceLight,
    surfaceVariant = SurfaceVariantLight,
    onSurfaceVariant = OnSurfaceVariantLight,
    outline = OutlineLight,
    outlineVariant = OutlineVariantLight
)

private val DarkColorScheme = darkColorScheme(
    primary = EmeraldPrimaryDark,
    onPrimary = EmeraldOnPrimaryDark,
    primaryContainer = EmeraldPrimaryContainerDark,
    onPrimaryContainer = EmeraldOnPrimaryContainerDark,
    secondary = SlateSecondaryDark,
    onSecondary = SlateOnSecondaryDark,
    secondaryContainer = SlateSecondaryContainerDark,
    onSecondaryContainer = SlateOnSecondaryContainerDark,
    tertiary = AmberTertiaryDark,
    onTertiary = AmberOnTertiaryDark,
    tertiaryContainer = AmberTertiaryContainerDark,
    onTertiaryContainer = AmberOnTertiaryContainerDark,
    error = ErrorDark,
    onError = OnErrorDark,
    errorContainer = ErrorContainerDark,
    onErrorContainer = OnErrorContainerDark,
    background = BackgroundDark,
    onBackground = OnBackgroundDark,
    surface = SurfaceDark,
    onSurface = OnSurfaceDark,
    surfaceVariant = SurfaceVariantDark,
    onSurfaceVariant = OnSurfaceVariantDark,
    outline = OutlineDark,
    outlineVariant = OutlineVariantDark
)

val NahbalShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Immutable
data class ExpiryStatusColors(
    val validText: Color,
    val validBg: Color,
    val earlyText: Color,
    val earlyBg: Color,
    val importantText: Color,
    val importantBg: Color,
    val urgentText: Color,
    val urgentBg: Color,
    val expiredText: Color,
    val expiredBg: Color
)

private val LightExpiryColors = ExpiryStatusColors(
    validText = StatusValidText,
    validBg = StatusValidBg,
    earlyText = StatusEarlyText,
    earlyBg = StatusEarlyBg,
    importantText = StatusImportantText,
    importantBg = StatusImportantBg,
    urgentText = StatusUrgentText,
    urgentBg = StatusUrgentBg,
    expiredText = StatusExpiredText,
    expiredBg = StatusExpiredBg
)

private val DarkExpiryColors = ExpiryStatusColors(
    validText = StatusValidTextDark,
    validBg = StatusValidBgDark,
    earlyText = StatusEarlyTextDark,
    earlyBg = StatusEarlyBgDark,
    importantText = StatusImportantTextDark,
    importantBg = StatusImportantBgDark,
    urgentText = StatusUrgentTextDark,
    urgentBg = StatusUrgentBgDark,
    expiredText = StatusExpiredTextDark,
    expiredBg = StatusExpiredBgDark
)

val LocalExpiryStatusColors = staticCompositionLocalOf { LightExpiryColors }

@Composable
fun NahbalPharmaTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val expiryColors = if (darkTheme) DarkExpiryColors else LightExpiryColors

    CompositionLocalProvider(
        LocalLayoutDirection provides LayoutDirection.Rtl,
        LocalExpiryStatusColors provides expiryColors
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = NahbalTypography,
            shapes = NahbalShapes,
            content = content
        )
    }
}
