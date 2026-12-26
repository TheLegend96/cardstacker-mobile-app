package com.deck.wallet.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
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
  darkTone: DarkSurfaceTone = DarkSurfaceTone.NEAR_DARK,
  content: @Composable () -> Unit,
) {
  val systemDark = isSystemInDarkTheme()
  val useDark =
    when (preference) {
      ThemePreference.SYSTEM -> systemDark
      ThemePreference.LIGHT -> false
      ThemePreference.DARK -> true
    }
  val deckColors =
    if (!useDark) LightDeckColors
    else when (darkTone) {
      DarkSurfaceTone.NEAR_DARK -> NearDarkDeckColors
      DarkSurfaceTone.MEDIUM_DARK -> MediumDarkDeckColors
    }

  val materialScheme =
    if (deckColors.isDark) {
      darkColorScheme(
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
    } else {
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
    }

  if (!LocalInspectionMode.current) {
    val view = LocalView.current
    SideEffect {
      val window = (view.context as? Activity)?.window ?: return@SideEffect
      val controller = WindowCompat.getInsetsController(window, view)
      controller.isAppearanceLightStatusBars = !deckColors.isDark
      controller.isAppearanceLightNavigationBars = !deckColors.isDark
    }
  }

  CompositionLocalProvider(LocalDeckColors provides deckColors) {
    MaterialTheme(
      colorScheme = materialScheme,
      typography = DeckTypography,
      content = content,
    )
  }
}
