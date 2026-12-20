package com.deck.wallet.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.deck.wallet.model.AppSettings
import com.deck.wallet.model.CardFinish
import com.deck.wallet.model.CardItem
import com.deck.wallet.model.CardKind
import com.deck.wallet.model.CardNetwork
import com.deck.wallet.model.DeckFilter
import com.deck.wallet.model.ThemePreference
import com.deck.wallet.ui.theme.DeckTheme

internal object DeckPreviewFixtures {
  fun sampleDeck(): List<CardItem> = com.deck.wallet.model.DemoSampleDeck.cards()
}

private val previewCards = DeckPreviewFixtures.sampleDeck()

@Preview(name = "1. Onboarding Welcome", showBackground = true, widthDp = 390, heightDp = 844)
@Composable
fun OnboardingIntroPreview() {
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
      onActiveCardBoundsChanged = {},
    )
  }
}

@Preview(name = "1b. Onboarding Slide 2 (PiP)", showBackground = true, widthDp = 390, heightDp = 844)
@Composable
fun OnboardingSlide2Preview() {
  DeckTheme(preference = ThemePreference.LIGHT) {
    Box(
      modifier =
        Modifier
          .fillMaxSize()
          .background(
            Brush.linearGradient(listOf(Color(0xFFEAEAEC), Color(0xFFE2E2E5), Color(0xFFDADADE))),
          )
          .statusBarsPadding()
          .navigationBarsPadding(),
    ) {
      OnboardingExperience(
        hasCompletedOnboardingBefore = false,
        onSaveFirstCard = {},
        onImportBackupCards = {},
        onOpenSettings = {},
        initialStep = OnboardingStep.WELCOME,
        initialSlideIndex = 1,
      )
    }
  }
}

@Preview(name = "1b2. Onboarding Slide 3 (Vault)", showBackground = true, widthDp = 390, heightDp = 844)
@Composable
fun OnboardingSlide3Preview() {
  DeckTheme(preference = ThemePreference.LIGHT) {
    Box(
      modifier =
        Modifier
          .fillMaxSize()
          .background(
            Brush.linearGradient(listOf(Color(0xFFEAEAEC), Color(0xFFE2E2E5), Color(0xFFDADADE))),
          )
          .statusBarsPadding()
          .navigationBarsPadding(),
    ) {
      OnboardingExperience(
        hasCompletedOnboardingBefore = false,
        onSaveFirstCard = {},
        onImportBackupCards = {},
        onOpenSettings = {},
        initialStep = OnboardingStep.WELCOME,
        initialSlideIndex = 2,
      )
    }
  }
}

@Preview(name = "1c. Onboarding Identity Step", showBackground = true, widthDp = 390, heightDp = 844)
@Composable
fun OnboardingIdentityStepPreview() {
  DeckTheme(preference = ThemePreference.LIGHT) {
    Box(
      modifier =
        Modifier
          .fillMaxSize()
          .background(
            Brush.linearGradient(listOf(Color(0xFFEAEAEC), Color(0xFFE2E2E5), Color(0xFFDADADE))),
          )
          .statusBarsPadding()
          .navigationBarsPadding(),
    ) {
      OnboardingExperience(
        hasCompletedOnboardingBefore = false,
        onSaveFirstCard = {},
        onImportBackupCards = {},
        onOpenSettings = {},
        initialStep = OnboardingStep.CARD_IDENTITY,
      )
    }
  }
}

@Preview(name = "1d. Onboarding Capture Step", showBackground = true, widthDp = 390, heightDp = 844)
@Composable
fun OnboardingCaptureStepPreview() {
  DeckTheme(preference = ThemePreference.LIGHT) {
    Box(
      modifier =
        Modifier
          .fillMaxSize()
          .background(
            Brush.linearGradient(listOf(Color(0xFFEAEAEC), Color(0xFFE2E2E5), Color(0xFFDADADE))),
          )
          .statusBarsPadding()
          .navigationBarsPadding(),
    ) {
      OnboardingExperience(
        hasCompletedOnboardingBefore = false,
        onSaveFirstCard = {},
        onImportBackupCards = {},
        onOpenSettings = {},
        initialStep = OnboardingStep.CAPTURE_METHOD,
      )
    }
  }
}

@Preview(name = "1e. Onboarding Numbers Step", showBackground = true, widthDp = 390, heightDp = 844)
@Composable
fun OnboardingNumbersStepPreview() {
  DeckTheme(preference = ThemePreference.LIGHT) {
    Box(
      modifier =
        Modifier
          .fillMaxSize()
          .background(
            Brush.linearGradient(listOf(Color(0xFFEAEAEC), Color(0xFFE2E2E5), Color(0xFFDADADE))),
          )
          .statusBarsPadding()
          .navigationBarsPadding(),
    ) {
      OnboardingExperience(
        hasCompletedOnboardingBefore = false,
        onSaveFirstCard = {},
        onImportBackupCards = {},
        onOpenSettings = {},
        initialStep = OnboardingStep.CARD_NUMBERS,
      )
    }
  }
}

@Preview(name = "2. Card Stack", showBackground = true, widthDp = 390, heightDp = 844)
@Composable
fun CardStackLightPreview() {
  DeckTheme(preference = ThemePreference.LIGHT) {
    DeckMainScreen(
      cards = previewCards,
      filter = DeckFilter.ALL,
      activeCardId = previewCards.first().id,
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
      onActiveCardBoundsChanged = {},
    )
  }
}

@Preview(name = "3. Card Back Revealed", showBackground = true, widthDp = 390, heightDp = 844)
@Composable
fun CardBackRevealedPreview() {
  DeckTheme(preference = ThemePreference.LIGHT) {
    DeckMainScreen(
      cards = previewCards,
      filter = DeckFilter.ALL,
      activeCardId = previewCards.first().id,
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
      onActiveCardBoundsChanged = {},
    )
  }
}

@Preview(name = "4. Android PiP Window", showBackground = true, widthDp = 240, heightDp = 150)
@Composable
fun PipWindowPreview() {
  DeckTheme(preference = ThemePreference.LIGHT) {
    PipReadingOverlay(
      card = previewCards.first(),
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

@Preview(name = "6. Scan Card Clean", showBackground = true, widthDp = 390, heightDp = 760)
@Composable
fun ScanCardFormPreview() {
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
        startInScanMode = true,
        onDismiss = {},
        onSave = {},
      )
    }
  }
}

@Preview(name = "7. Two Card Stack", showBackground = true, widthDp = 390, heightDp = 844)
@Composable
fun SmallDeckTwoCardsPreview() {
  val two = previewCards.take(2)
  DeckTheme(preference = ThemePreference.LIGHT) {
    DeckMainScreen(
      cards = two,
      filter = DeckFilter.ALL,
      activeCardId = two.first().id,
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
      onActiveCardBoundsChanged = {},
    )
  }
}

@Preview(name = "8. Single Card", showBackground = true, widthDp = 390, heightDp = 844)
@Composable
fun SingleCardPreview() {
  val one = previewCards.take(1)
  DeckTheme(preference = ThemePreference.LIGHT) {
    DeckMainScreen(
      cards = one,
      filter = DeckFilter.ALL,
      activeCardId = one.first().id,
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
      onActiveCardBoundsChanged = {},
    )
  }
}

@Preview(name = "9. Burn Transparent Mid", showBackground = true, widthDp = 390, heightDp = 844)
@Composable
fun CardBurnMidPreview() {
  val remaining = previewCards.drop(1)
  DeckTheme(preference = ThemePreference.LIGHT) {
    Box {
      DeckMainScreen(
        cards = remaining,
        filter = DeckFilter.ALL,
        activeCardId = remaining.first().id,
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
        onActiveCardBoundsChanged = {},
        stackCollapsed = true,
        stackHidden = true,
      )
      com.deck.wallet.ui.components.CardBurnDisintegrationOverlay(
        card = previewCards.first(),
        startRect = null,
        totalCardsCount = previewCards.size,
        onFinished = {},
        previewProgress = 0.50f,
      )
    }
  }
}

@Preview(name = "10. Wallet 0-350ms Hold", showBackground = true, widthDp = 390, heightDp = 844)
@Composable
fun WalletLaunchHoldPreview() {
  DeckTheme(preference = ThemePreference.LIGHT) {
    com.deck.wallet.ui.components.WalletLaunchShowcase(
      cards = previewCards,
      launchProgress = 0.0f,
    )
  }
}

@Preview(name = "11. Wallet Drop & Eject", showBackground = true, widthDp = 390, heightDp = 844)
@Composable
fun WalletLaunchEjectPreview() {
  DeckTheme(preference = ThemePreference.LIGHT) {
    com.deck.wallet.ui.components.WalletLaunchShowcase(
      cards = previewCards,
      launchProgress = 0.38f,
    )
  }
}

@Preview(name = "12. Wallet Settled Fan", showBackground = true, widthDp = 390, heightDp = 844)
@Composable
fun WalletLaunchSettledPreview() {
  DeckTheme(preference = ThemePreference.LIGHT) {
    com.deck.wallet.ui.components.WalletLaunchShowcase(
      cards = previewCards,
      launchProgress = 1.0f,
    )
  }
}

@Preview(name = "13. Wallet Card Flipped", showBackground = true, widthDp = 390, heightDp = 844)
@Composable
fun WalletLaunchFlippedPreview() {
  DeckTheme(preference = ThemePreference.LIGHT) {
    com.deck.wallet.ui.components.WalletLaunchShowcase(
      cards = previewCards,
      launchProgress = 1.0f,
      isFlipped = true,
    )
  }
}
