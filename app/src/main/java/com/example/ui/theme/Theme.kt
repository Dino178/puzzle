package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val VaultDarkColorScheme = darkColorScheme(
    primary = BurnishedGold,
    onPrimary = ObsidianDeep,
    primaryContainer = BurnishedGoldContainer,
    onPrimaryContainer = BurnishedGoldBright,
    secondary = CyanHolo,
    onSecondary = ObsidianDeep,
    secondaryContainer = CyanContainer,
    onSecondaryContainer = CyanHolo,
    tertiary = UltravioletClue,
    onTertiary = ObsidianDeep,
    tertiaryContainer = UltravioletContainer,
    onTertiaryContainer = UltravioletClue,
    background = ObsidianDeep,
    onBackground = ParchmentText,
    surface = ObsidianSurface,
    onSurface = ParchmentText,
    surfaceVariant = ObsidianSurfaceHigh,
    onSurfaceVariant = SlateMutedText,
    outline = ObsidianOutline,
    outlineVariant = ObsidianOutline.copy(alpha = 0.55f),
    error = CrimsonAlert,
    onError = ParchmentText,
    errorContainer = CrimsonContainer,
    onErrorContainer = CrimsonAlert,
)

val VaultShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun CipherVaultTheme(
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = VaultDarkColorScheme,
        typography = VaultTypography,
        shapes = VaultShapes,
        content = content,
    )
}
