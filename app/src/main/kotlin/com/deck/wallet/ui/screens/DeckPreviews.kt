package com.deck.wallet.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.deck.wallet.model.AppSettings
import com.deck.wallet.model.CardKind
import com.deck.wallet.model.DeckFilter
import com.deck.wallet.model.SampleCards
import com.deck.wallet.model.ThemePreference
import com.deck.wallet.ui.components.CardBackFace
import com.deck.wallet.ui.components.CardBackStyle
import com.deck.wallet.ui.theme.DeckTheme

private val sampleCards = SampleCards.createStarterDeck()

@Preview(name = "1. Empty Wallet", showBackground = true, widthDp = 390, heightDp = 844)
@Composable
fun EmptyWalletPreview() {
  DeckTheme(preference = ThemePreference.LIGHT) {
    DeckMainScreen(
      cards = emptyList(),
      filter = DeckFilter.ALL,
      activeCardId = null,
      isFlipped = false,
      isNumberRevealed = false,
      copiedField = null,
      settings = AppSettings(),
      isLocked = false,
      lockError = null,
      onUnlockClick = {},
      onSelectFilter = {},
      onSelectCard = {},
      onToggleFlip = {},
      onToggleReveal = {},
      onCopyNumber = {},
      onCopyExpiry = {},
      onCopyCvv = {},
      onFloatPip = {},
      onOpenAdd = {},
      onOpenEdit = {},
      onToggleViewMode = {},
      onOpenSettings = {},
      onLoadSampleDeck = {},
      onActiveCardBoundsChanged = {},
    )
  }
}

@Preview(name = "2. Card Stack", showBackground = true, widthDp = 390, heightDp = 844)
@Composable
fun CardStackLightPreview() {
  DeckTheme(preference = ThemePreference.LIGHT) {
    DeckMainScreen(
      cards = sampleCards,
      filter = DeckFilter.ALL,
      activeCardId = sampleCards.first().id,
      isFlipped = false,
      isNumberRevealed = false,
      copiedField = null,
      settings = AppSettings(),
      isLocked = false,
      lockError = null,
      onUnlockClick = {},
      onSelectFilter = {},
      onSelectCard = {},
      onToggleFlip = {},
      onToggleReveal = {},
      onCopyNumber = {},
      onCopyExpiry = {},
      onCopyCvv = {},
      onFloatPip = {},
      onOpenAdd = {},
      onOpenEdit = {},
      onToggleViewMode = {},
      onOpenSettings = {},
      onLoadSampleDeck = {},
      onActiveCardBoundsChanged = {},
    )
  }
}

@Preview(name = "2b. Debit Only (3 Cards)", showBackground = true, widthDp = 390, heightDp = 844)
@Composable
fun SmallDeckThreeCardsPreview() {
  DeckTheme(preference = ThemePreference.LIGHT) {
    DeckMainScreen(
      cards = sampleCards.filter { it.kind == CardKind.DEBIT },
      filter = DeckFilter.DEBIT,
      activeCardId = sampleCards.first { it.kind == CardKind.DEBIT }.id,
      isFlipped = false,
      isNumberRevealed = false,
      copiedField = null,
      settings = AppSettings(),
      isLocked = false,
      lockError = null,
      onUnlockClick = {},
      onSelectFilter = {},
      onSelectCard = {},
      onToggleFlip = {},
      onToggleReveal = {},
      onCopyNumber = {},
      onCopyExpiry = {},
      onCopyCvv = {},
      onFloatPip = {},
      onOpenAdd = {},
      onOpenEdit = {},
      onToggleViewMode = {},
      onOpenSettings = {},
      onLoadSampleDeck = {},
      onActiveCardBoundsChanged = {},
    )
  }
}

@Preview(name = "3. Card Back Revealed", showBackground = true, widthDp = 390, heightDp = 844)
@Composable
fun CardBackRevealedPreview() {
  DeckTheme(preference = ThemePreference.LIGHT) {
    DeckMainScreen(
      cards = sampleCards,
      filter = DeckFilter.ALL,
      activeCardId = sampleCards.first().id,
      isFlipped = true,
      isNumberRevealed = true,
      copiedField = null,
      settings = AppSettings(),
      isLocked = false,
      lockError = null,
      onUnlockClick = {},
      onSelectFilter = {},
      onSelectCard = {},
      onToggleFlip = {},
      onToggleReveal = {},
      onCopyNumber = {},
      onCopyExpiry = {},
      onCopyCvv = {},
      onFloatPip = {},
      onOpenAdd = {},
      onOpenEdit = {},
      onToggleViewMode = {},
      onOpenSettings = {},
      onLoadSampleDeck = {},
      onActiveCardBoundsChanged = {},
    )
  }
}

@Preview(name = "4. Android PiP Window", showBackground = true, widthDp = 240, heightDp = 150)
@Composable
fun PipWindowPreview() {
  DeckTheme(preference = ThemePreference.LIGHT) {
    PipReadingOverlay(
      card = sampleCards.first(),
      cvvVisible = true,
    )
  }
}

@Preview(name = "5. Add Card Form", showBackground = true, widthDp = 390, heightDp = 760)
@Composable
fun AddCardFormPreview() {
  DeckTheme(preference = ThemePreference.LIGHT) {
    Box(
      modifier =
        Modifier
          .background(Color.White)
          .padding(top = 16.dp),
    ) {
      AddEditCardContent(
        existingCard = null,
        defaultKind = CardKind.CREDIT,
        startInScanMode = false,
        onDismiss = {},
        onSave = {},
      )
    }
  }
}
