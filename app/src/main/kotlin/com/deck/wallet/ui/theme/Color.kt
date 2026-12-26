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
  val raised: Color = Color(0xFFF5F5F7),
  val chipSurface: Color = Color(0xFFF1F1F4),
  val hairline: Color = Color(0xFFE3E3E6),
  val borderSubtle: Color = Color(0x14000000),
  val textPrimary: Color = Color(0xFF101012),
  val textSecondary: Color = Color(0xFF545458),
  val textMuted: Color = Color(0xFF6B6B72),
  val primaryAction: Color = Color(0xFF171718),
  val onPrimaryAction: Color = Color(0xFFFFFFFF),
  val accent: Color = Color(0xFF2058B1),
  val onAccent: Color = Color(0xFFFFFFFF),
  val coral: Color = Color(0xFFF44D27),
  val coralTint: Color = Color(0xFFFFF8F6),
  val positive: Color = Color(0xFF16803C),
  val negative: Color = Color(0xFFDC2626),
  val negativeSurface: Color = Color(0xFFFEF2F2),
)

enum class DarkSurfaceTone {
  NEAR_DARK,
  MEDIUM_DARK,
}

val LightDeckColors = DeckColors()

/** Deep ink near-dark palette: restrained charcoal-obsidian studio surface with crisp 1px hairlines. */
val NearDarkDeckColors =
  DeckColors(
    isDark = true,
    background = Color(0xFF0E0F13),
    backgroundBottom = Color(0xFF0A0B0E),
    surface = Color(0xFF17181E),
    raised = Color(0xFF20222A),
    chipSurface = Color(0xFF272A34),
    hairline = Color(0xFF2A2C36),
    borderSubtle = Color(0x1FFFFFFF),
    textPrimary = Color(0xFFF3F4F6),
    textSecondary = Color(0xFFA0A3AE),
    textMuted = Color(0xFF7D808D),
    primaryAction = Color(0xFFF3F4F6),
    onPrimaryAction = Color(0xFF101116),
    accent = Color(0xFF5B8FF2),
    onAccent = Color(0xFFFFFFFF),
    coral = Color(0xFFF45D3A),
    coralTint = Color(0xFF2B1C19),
    positive = Color(0xFF4ADE80),
    negative = Color(0xFFF87171),
    negativeSurface = Color(0xFF2D191B),
  )

/** Elevated medium-dark graphite palette for comparison and softer surface hierarchy. */
val MediumDarkDeckColors =
  DeckColors(
    isDark = true,
    background = Color(0xFF171920),
    backgroundBottom = Color(0xFF13151B),
    surface = Color(0xFF20232C),
    raised = Color(0xFF282C37),
    chipSurface = Color(0xFF313542),
    hairline = Color(0xFF343845),
    borderSubtle = Color(0x22FFFFFF),
    textPrimary = Color(0xFFF4F5F7),
    textSecondary = Color(0xFFA9ADB8),
    textMuted = Color(0xFF838795),
    primaryAction = Color(0xFFF4F5F7),
    onPrimaryAction = Color(0xFF14161B),
    accent = Color(0xFF6699F6),
    onAccent = Color(0xFFFFFFFF),
    coral = Color(0xFFF45D3A),
    coralTint = Color(0xFF31201C),
    positive = Color(0xFF4ADE80),
    negative = Color(0xFFF87171),
    negativeSurface = Color(0xFF321B1D),
  )

val LocalDeckColors = staticCompositionLocalOf { LightDeckColors }
