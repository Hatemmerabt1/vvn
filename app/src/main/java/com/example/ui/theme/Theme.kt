package com.example.ui.theme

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
import androidx.compose.ui.unit.dp

@Immutable
data class StrengthSemanticColors(
    val ready: Color,
    val readyContainer: Color,
    val recovering: Color,
    val recoveringContainer: Color,
    val fatigue: Color,
    val fatigueContainer: Color,
    val warmup: Color,
    val dropSet: Color,
    val myoRep: Color,
    val prAccent: Color
)

val LocalStrengthColors = staticCompositionLocalOf {
    StrengthSemanticColors(
        ready = EmeraldReady,
        readyContainer = EmeraldContainer,
        recovering = AmberWarm,
        recoveringContainer = AmberContainer,
        fatigue = CoralAlert,
        fatigueContainer = CoralContainer,
        warmup = SlateTextSecondary,
        dropSet = ElectricCyan,
        myoRep = AmberWarm,
        prAccent = VoltLime
    )
}

private val DarkColorScheme = darkColorScheme(
    primary = VoltLime,
    onPrimary = OnVoltLime,
    primaryContainer = VoltLimeContainer,
    onPrimaryContainer = OnVoltLimeContainer,
    secondary = ElectricCyan,
    onSecondary = OnElectricCyan,
    secondaryContainer = ElectricCyanContainer,
    onSecondaryContainer = OnElectricCyanContainer,
    tertiary = AmberWarm,
    onTertiary = OnAmberWarm,
    tertiaryContainer = AmberContainer,
    onTertiaryContainer = OnAmberContainer,
    error = CoralAlert,
    onError = OnCoralAlert,
    errorContainer = CoralContainer,
    onErrorContainer = OnCoralContainer,
    background = ObsidianBg,
    onBackground = SlateTextPrimary,
    surface = ObsidianSurface,
    onSurface = SlateTextPrimary,
    surfaceVariant = ObsidianSurfaceHigh,
    onSurfaceVariant = SlateTextSecondary,
    surfaceContainerLowest = ObsidianBg,
    surfaceContainerLow = ObsidianSurface,
    surfaceContainer = ObsidianSurfaceHigh,
    surfaceContainerHigh = ObsidianSurfaceHighest,
    outline = ObsidianOutline,
    outlineVariant = ObsidianOutline
)

private val LightColorScheme = lightColorScheme(
    primary = DeepLime,
    onPrimary = Color.White,
    primaryContainer = DeepLimeContainer,
    onPrimaryContainer = OnDeepLimeContainer,
    secondary = DeepCyan,
    onSecondary = Color.White,
    secondaryContainer = DeepCyanContainer,
    onSecondaryContainer = OnDeepCyanContainer,
    tertiary = LightAmber,
    onTertiary = Color.White,
    tertiaryContainer = LightAmberContainer,
    onTertiaryContainer = OnLightAmberContainer,
    error = LightCoral,
    onError = Color.White,
    errorContainer = LightCoralContainer,
    onErrorContainer = OnLightCoralContainer,
    background = AlabasterBg,
    onBackground = InkTextPrimary,
    surface = AlabasterSurface,
    onSurface = InkTextPrimary,
    surfaceVariant = AlabasterSurfaceHigh,
    onSurfaceVariant = InkTextSecondary,
    surfaceContainerLowest = AlabasterSurface,
    surfaceContainerLow = AlabasterBg,
    surfaceContainer = AlabasterSurfaceHigh,
    surfaceContainerHigh = Color(0xFFE2E8F0),
    outline = AlabasterOutline,
    outlineVariant = AlabasterOutline
)

private val DarkStrengthColors = StrengthSemanticColors(
    ready = EmeraldReady,
    readyContainer = EmeraldContainer,
    recovering = AmberWarm,
    recoveringContainer = AmberContainer,
    fatigue = CoralAlert,
    fatigueContainer = CoralContainer,
    warmup = SlateTextSecondary,
    dropSet = ElectricCyan,
    myoRep = AmberWarm,
    prAccent = VoltLime
)

private val LightStrengthColors = StrengthSemanticColors(
    ready = Color(0xFF059669),
    readyContainer = Color(0xFFD1FAE5),
    recovering = LightAmber,
    recoveringContainer = LightAmberContainer,
    fatigue = LightCoral,
    fatigueContainer = LightCoralContainer,
    warmup = InkTextSecondary,
    dropSet = DeepCyan,
    myoRep = LightAmber,
    prAccent = DeepLime
)

private val AppShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp)
)

@Composable
fun StrengthLogTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val semanticColors = if (darkTheme) DarkStrengthColors else LightStrengthColors

    CompositionLocalProvider(LocalStrengthColors provides semanticColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            shapes = AppShapes,
            content = content
        )
    }
}
