package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val EmberforgeColorScheme = darkColorScheme(
    primary = EmberAmber,
    onPrimary = OnEmber,
    primaryContainer = EmberDeep,
    onPrimaryContainer = EmberGold,
    secondary = ArcaneCyan,
    onSecondary = OnArcane,
    secondaryContainer = ArcaneCyanDeep,
    onSecondaryContainer = ArcaneCyan,
    tertiary = RunicViolet,
    onTertiary = ForgeObsidian,
    tertiaryContainer = RunicVioletDeep,
    onTertiaryContainer = RunicViolet,
    background = ForgeObsidian,
    onBackground = ParchmentLight,
    surface = ForgeSlate,
    onSurface = ParchmentLight,
    surfaceVariant = ForgeAnvil,
    onSurfaceVariant = SlateMuted,
    surfaceContainerLowest = ForgeObsidian,
    surfaceContainerLow = ForgeSlate,
    surfaceContainer = ForgeAnvil,
    surfaceContainerHigh = ForgeAnvilHigh,
    surfaceContainerHighest = ForgeBronzeBorder,
    outline = ForgeBronzeBorder,
    outlineVariant = ForgeAnvilHigh,
    error = StatusDanger,
    onError = ForgeObsidian,
    errorContainer = StatusDangerDeep,
    onErrorContainer = StatusDanger
)

private val EmberforgeShapes = Shapes(
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Immutable
data class ForgeSemanticColors(
    val gold: Color = EmberGold,
    val success: Color = StatusSuccess,
    val successContainer: Color = StatusSuccessDeep,
    val warning: Color = StatusWarning,
    val danger: Color = StatusDanger,
    val dangerContainer: Color = StatusDangerDeep,
    val mutedText: Color = SlateMuted,
    val subtleText: Color = SlateSubtle,
    val rarityCommon: Color = RarityCommon,
    val rarityMagic: Color = RarityMagic,
    val rarityRare: Color = RarityRare,
    val rarityUnique: Color = RarityUnique,
    val rarityMythic: Color = RarityMythic
)

val LocalForgeColors = staticCompositionLocalOf { ForgeSemanticColors() }

@Composable
fun EmberforgeTheme(
    content: @Composable () -> Unit
) {
    CompositionLocalProvider(LocalForgeColors provides ForgeSemanticColors()) {
        MaterialTheme(
            colorScheme = EmberforgeColorScheme,
            typography = EmberforgeTypography,
            shapes = EmberforgeShapes,
            content = content
        )
    }
}
