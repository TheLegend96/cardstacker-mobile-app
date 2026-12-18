package com.deck.wallet.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

@Immutable
data class DeckColors(
  val isDark: Boolean = false,
  val background: Color = Color(0xFFE6E6E9),
  val backgroundBottom: Color = Color(0xFFDDDDE0),
  val surface: Color = Color(0xFFFFFFFF),
  val raised: Color = Color(0xFFF6F6F7),
  val hairline: Color = Color(0xFFE3E3E6),
  val textPrimary: Color = Color(0xFF101012),
  val textSecondary: Color = Color(0xFF545455),
  val textMuted: Color = Color(0xFF656569),
  val primaryAction: Color = Color(0xFF171718),
  val onPrimaryAction: Color = Color(0xFFFFFFFF),
  val accent: Color = Color(0xFF2058B1),
  val onAccent: Color = Color(0xFFFFFFFF),
  val positive: Color = Color(0xFF16803C),
  val negative: Color = Color(0xFFC52929),
)

val LightDeckColors = DeckColors()

val LocalDeckColors = staticCompositionLocalOf { LightDeckColors }
