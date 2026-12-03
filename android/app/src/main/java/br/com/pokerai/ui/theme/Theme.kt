package br.com.pokerai.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val PokerColorScheme = darkColorScheme(
    primary = PokerEmerald,
    onPrimary = PokerBackground,
    primaryContainer = PokerEmeraldDark,
    onPrimaryContainer = PokerTextPrimary,
    secondary = PokerGold,
    onSecondary = PokerBackground,
    background = PokerBackground,
    onBackground = PokerTextPrimary,
    surface = PokerSurface,
    onSurface = PokerTextPrimary,
    surfaceVariant = PokerSurfaceHigh,
    onSurfaceVariant = PokerTextSecondary,
    surfaceContainer = PokerSurface,
    surfaceContainerHigh = PokerSurfaceHigh,
    outline = PokerTextSecondary,
    error = PokerError,
)

@Composable
fun PokerAITheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = PokerColorScheme,
        content = content,
    )
}
