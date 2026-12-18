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
  fun sampleDeck(): List<CardItem> =
    listOf(
      CardItem(
        id = "preview-infinia",
        nickname = "HDFC Infinia",
        issuer = "HDFC Bank",
        kind = CardKind.CREDIT,
        network = CardNetwork.VISA,
        number = "4532891044216995",
        holderName = "Pruthviraj Mane",
        expiry = "08/29",
        cvv = "418",
        finishId = CardFinish.NAVY_PRISM.id,
        note = "Travel & lounges",
      ),
      CardItem(
        id = "preview-swiggy",
        nickname = "Swiggy HDFC",
        issuer = "HDFC Bank",
        kind = CardKind.CREDIT,
        network = CardNetwork.MASTERCARD,
        number = "5412780422190832",
        holderName = "Pruthviraj Mane",
        expiry = "11/28",
        cvv = "762",
        finishId = CardFinish.COPPER.id,
        note = "Food & online",
      ),
      CardItem(
        id = "preview-hsbc",
        nickname = "HSBC Premier",
        issuer = "HSBC",
        kind = CardKind.CREDIT,
        network = CardNetwork.MASTERCARD,
        number = "5291340081144216",
        holderName = "Pruthviraj Mane",
        expiry = "04/30",
        cvv = "905",
        finishId = CardFinish.SLATE.id,
        note = "Zero forex",
      ),
      CardItem(
        id = "preview-idfc",
        nickname = "IDFC FIRST",
        issuer = "IDFC FIRST Bank",
        kind = CardKind.DEBIT,
        network = CardNetwork.VISA,
        number = "4147209188307024",
        holderName = "Pruthviraj Mane",
        expiry = "06/29",
        cvv = "234",
        finishId = CardFinish.BURGUNDY.id,
        note = "Salary account",
      ),
      CardItem(
        id = "preview-emeralde",
        nickname = "ICICI Emeralde",
        issuer = "ICICI Bank",
        kind = CardKind.CREDIT,
        network = CardNetwork.VISA,
        number = "4386510299471560",
        holderName = "Pruthviraj Mane",
        expiry = "09/29",
        cvv = "641",
        finishId = CardFinish.EMERALD.id,
        note = "Primary bills",
      ),
      CardItem(
        id = "preview-cashback",
        nickname = "SBI Cashback",
        issuer = "State Bank of India",
        kind = CardKind.CREDIT,
        network = CardNetwork.VISA,
        number = "4716902311584281",
        holderName = "Pruthviraj Mane",
        expiry = "02/28",
        cvv = "519",
        finishId = CardFinish.VIOLET_INK.id,
        note = "Online 5% back",
      ),
      CardItem(
        id = "preview-yes",
        nickname = "YES Bank Select",
        issuer = "YES Bank",
        kind = CardKind.DEBIT,
        network = CardNetwork.MASTERCARD,
        number = "5521940072319802",
        holderName = "Pruthviraj Mane",
        expiry = "12/28",
        cvv = "387",
        finishId = CardFinish.COBALT.id,
      ),
      CardItem(
        id = "preview-federal",
        nickname = "Federal Titanium",
        issuer = "Federal Bank",
        kind = CardKind.DEBIT,
        network = CardNetwork.RUPAY,
        number = "6070941288036148",
        holderName = "Pruthviraj Mane",
        expiry = "05/29",
        cvv = "814",
        finishId = CardFinish.SANDSTONE.id,
        note = "UPI & ATM",
      ),
    )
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
