package com.deck.wallet.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import com.deck.wallet.model.ThemePreference

object DeckPalette {
  val colors: DeckColors
    @Composable
    @ReadOnlyComposable
    get() = LocalDeckColors.current
}

@Composable
fun DeckTheme(
  preference: ThemePreference = ThemePreference.LIGHT,
  content: @Composable () -> Unit,
) {
  val deckColors = LightDeckColors
  val materialScheme =
    lightColorScheme(
      primary = deckColors.primaryAction,
      onPrimary = deckColors.onPrimaryAction,
      secondary = deckColors.accent,
      onSecondary = deckColors.onAccent,
      background = deckColors.background,
      onBackground = deckColors.textPrimary,
      surface = deckColors.surface,
      onSurface = deckColors.textPrimary,
      surfaceVariant = deckColors.raised,
      onSurfaceVariant = deckColors.textSecondary,
      outline = deckColors.hairline,
      error = deckColors.negative,
    )

  CompositionLocalProvider(LocalDeckColors provides deckColors) {
    MaterialTheme(
      colorScheme = materialScheme,
      typography = DeckTypography,
      content = content,
    )
  }
}
