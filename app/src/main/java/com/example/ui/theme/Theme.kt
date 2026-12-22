package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Immutable
data class SemanticColors(
    val success: Color,
    val disabledBg: Color,
    val disabledContent: Color,
)

private val AppSemanticColors = SemanticColors(
    success = SuccessGreen,
    disabledBg = DisabledButtonBg,
    disabledContent = DisabledButtonText,
)

val LocalSemanticColors = staticCompositionLocalOf { AppSemanticColors }

private val WhiteBlackRedColorScheme = lightColorScheme(
    primary = CherryRed,
    onPrimary = PureWhite,
    primaryContainer = CherryRedLight,
    onPrimaryContainer = CherryRedDark,
    secondary = CrispBlack,
    onSecondary = PureWhite,
    secondaryContainer = SoftWhite,
    onSecondaryContainer = CrispBlack,
    background = PureWhite,
    onBackground = CrispBlack,
    surface = PureWhite,
    onSurface = CrispBlack,
    surfaceVariant = SoftWhite,
    onSurfaceVariant = MutedGray,
    surfaceContainerLowest = PureWhite,
    surfaceContainerLow = SoftWhite,
    surfaceContainer = SoftWhite,
    surfaceContainerHigh = Color(0xFFF3F3F3),
    outline = Color(0xFFCCCCCC),
    outlineVariant = HairlineGray,
    error = ErrorCrimson,
    onError = PureWhite,
    errorContainer = ErrorContainerLight,
    onErrorContainer = ErrorCrimson,
)

val AppShapes = Shapes(
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(10.dp),
    large = RoundedCornerShape(14.dp),
    extraLarge = RoundedCornerShape(20.dp),
)

@Composable
fun ToolLocalTheme(
    content: @Composable () -> Unit,
) {
    CompositionLocalProvider(LocalSemanticColors provides AppSemanticColors) {
        MaterialTheme(
            colorScheme = WhiteBlackRedColorScheme,
            typography = AppTypography,
            shapes = AppShapes,
            content = content,
        )
    }
}
