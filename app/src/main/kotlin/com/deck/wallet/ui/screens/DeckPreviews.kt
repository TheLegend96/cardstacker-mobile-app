package com.deck.wallet.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.deck.wallet.model.AppSettings
import com.deck.wallet.model.CardFinish
import com.deck.wallet.model.CardItem
import com.deck.wallet.model.CardKind
import com.deck.wallet.model.CardNetwork
import com.deck.wallet.model.CardPattern
import com.deck.wallet.model.DeckFilter
import com.deck.wallet.model.DeckViewMode
import com.deck.wallet.model.ThemePreference
import com.deck.wallet.model.defaultPattern
import com.deck.wallet.ui.components.CardFrontFace
import com.deck.wallet.ui.components.CardFrontSurfaceCanvas
import com.deck.wallet.ui.components.CardStyleCustomizer
import com.deck.wallet.ui.components.CardStyleTab
import com.deck.wallet.ui.components.CleanRowInput
import com.deck.wallet.ui.components.FinishSwatchRail
import com.deck.wallet.ui.theme.DeckTheme

internal object DeckPreviewFixtures {
  fun sampleDeck(): List<CardItem> = com.deck.wallet.model.DemoSampleDeck.cards()
}

private val previewCards = DeckPreviewFixtures.sampleDeck()

@Preview(name = "1. Onboarding Hero (PiP)", showBackground = true, widthDp = 390, heightDp = 844)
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

@Preview(name = "1b. Onboarding Stack", showBackground = true, widthDp = 390, heightDp = 844)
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
        onSaveFirstCard = { _, _ -> },
        onImportBackupCards = {},
        onOpenSettings = {},
        initialStep = OnboardingStep.WELCOME,
        initialSlideIndex = 1,
      )
    }
  }
}

@Preview(name = "1c. Onboarding Offline Lock", showBackground = true, widthDp = 390, heightDp = 844)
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
        onSaveFirstCard = { _, _ -> },
        onImportBackupCards = {},
        onOpenSettings = {},
        initialStep = OnboardingStep.WELCOME,
        initialSlideIndex = 2,
      )
    }
  }
}

@Preview(name = "1d. Onboarding Craft Card", showBackground = true, widthDp = 390, heightDp = 844)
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
        onSaveFirstCard = { _, _ -> },
        onImportBackupCards = {},
        onOpenSettings = {},
        initialStep = OnboardingStep.CARD_IDENTITY,
      )
    }
  }
}

@Preview(name = "1e. Onboarding Card Digits", showBackground = true, widthDp = 390, heightDp = 844)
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
        onSaveFirstCard = { _, _ -> },
        onImportBackupCards = {},
        onOpenSettings = {},
        initialStep = OnboardingStep.CARD_NUMBERS,
      )
    }
  }
}

@Preview(name = "1f. Onboarding Details & Lock", showBackground = true, widthDp = 390, heightDp = 844)
@Composable
fun OnboardingNumbersBackStepPreview() {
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
        onSaveFirstCard = { _, _ -> },
        onImportBackupCards = {},
        onOpenSettings = {},
        biometricAvailable = true,
        initialStep = OnboardingStep.CARD_NUMBERS,
        initialKind = CardKind.DEBIT,
        initialCardFlipped = true,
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
        onDismiss = {},
        onSave = {},
      )
    }
  }
}

@Preview(name = "6. Add Card Form — Dark", showBackground = true, widthDp = 390, heightDp = 760)
@Composable
fun CoverTabAddCardPreview() {
  DeckTheme(preference = ThemePreference.DARK) {
    Box(
      modifier =
        Modifier
          .background(Color(0xFF17181E))
          .padding(top = 16.dp),
    ) {
      AddEditCardContent(
        existingCard = null,
        defaultKind = CardKind.CREDIT,
        initialStyleTab = CardStyleTab.COLOR,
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

@Preview(name = "14. Edit Pattern Picker", showBackground = true, widthDp = 390, heightDp = 760)
@Composable
fun PatternCustomizerPreview() {
  val sampleDebit = previewCards.first { it.kind == CardKind.DEBIT }
  DeckTheme(preference = ThemePreference.LIGHT) {
    Box(
      modifier =
        Modifier
          .background(Color.White)
          .padding(top = 16.dp),
    ) {
      AddEditCardContent(
        existingCard = sampleDebit,
        defaultKind = CardKind.DEBIT,
        initialStyleTab = CardStyleTab.PATTERN,
        onDismiss = {},
        onSave = {},
      )
    }
  }
}

@Preview(name = "15. Debit Edit (A/c & IFSC)", showBackground = true, widthDp = 390, heightDp = 760)
@Composable
fun DebitEditBankFieldsPreview() {
  val sampleDebit = previewCards.first { it.kind == CardKind.DEBIT }
  DeckTheme(preference = ThemePreference.LIGHT) {
    Box(
      modifier =
        Modifier
          .background(Color.White)
          .padding(top = 16.dp),
    ) {
      AddEditCardContent(
        existingCard = sampleDebit,
        defaultKind = CardKind.DEBIT,
        initialCardFlipped = true,
        onDismiss = {},
        onSave = {},
      )
    }
  }
}

@Preview(name = "16. Debit Back (Account Pill)", showBackground = true, widthDp = 390, heightDp = 844)
@Composable
fun DebitCardBackAccountButtonPreview() {
  val debitCards = previewCards.filter { it.kind == CardKind.DEBIT }
  DeckTheme(preference = ThemePreference.LIGHT) {
    DeckMainScreen(
      cards = previewCards,
      filter = DeckFilter.DEBIT,
      activeCardId = debitCards.first().id,
      isFlipped = true,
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

@Preview(name = "17. Bank Details Unlocked", showBackground = true, widthDp = 390, heightDp = 420)
@Composable
fun BankAccountUnlockedPreview() {
  val sampleDebit = previewCards.first { it.kind == CardKind.DEBIT }
  DeckTheme(preference = ThemePreference.LIGHT) {
    Box(
      modifier =
        Modifier
          .background(Color.White)
          .padding(top = 18.dp),
    ) {
      BankAccountDetailsContent(
        card = sampleDebit,
        onCopyAccount = {},
        onCopyIfsc = {},
        onCopyBoth = {},
        onDismiss = {},
      )
    }
  }
}

@Preview(name = "18. All 16 Card Finishes", showBackground = true, widthDp = 420, heightDp = 1180)
@Composable
fun CardDesignsPaletteGalleryPreview() {
  DeckTheme(preference = ThemePreference.LIGHT) {
    Column(
      modifier =
        Modifier
          .fillMaxSize()
          .background(Color(0xFFF3F3F5))
          .padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
          text = "16 Card finishes",
          fontSize = 18.sp,
          fontWeight = FontWeight.SemiBold,
          color = Color(0xFF101012),
        )
        Text(
          text = "Original 12 refined plus 4 new titanium palettes",
          fontSize = 12.sp,
          color = Color(0xFF69696E),
        )
      }

      CardFinish.entries.chunked(2).forEach { pair ->
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          pair.forEach { finish ->
            val card =
              CardItem(
                id = "palette-${finish.id}",
                nickname = finish.label,
                issuer = finish.label,
                kind = if (finish.ordinal % 3 == 0) CardKind.DEBIT else CardKind.CREDIT,
                network = CardNetwork.entries[finish.ordinal % 4],
                number = "453289104421${1000 + finish.ordinal * 37}",
                holderName = "Pruthviraj Mane",
                finishId = finish.id,
                patternId = finish.defaultPattern.id,
              )
            Box(modifier = Modifier.weight(1f).aspectRatio(5f / 3f)) {
              CardFrontFace(
                card = card,
                compact = true,
                modifier = Modifier.fillMaxSize(),
              )
            }
          }
        }
      }
    }
  }
}

@Preview(name = "19. All 8 Card Patterns", showBackground = true, widthDp = 420, heightDp = 1400)
@Composable
fun CardPatternsShowcasePreview() {
  DeckTheme(preference = ThemePreference.LIGHT) {
    Column(
      modifier =
        Modifier
          .fillMaxSize()
          .background(Color(0xFFF3F3F5))
          .padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
          text = "8 Architectural patterns",
          fontSize = 18.sp,
          fontWeight = FontWeight.SemiBold,
          color = Color(0xFF101012),
        )
        Text(
          text = "Shown on dark metal and warm light finishes",
          fontSize = 12.sp,
          color = Color(0xFF69696E),
        )
      }

      CardPattern.entries.forEach { pattern ->
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
          Text(
            text = pattern.label,
            fontSize = 12.5.sp,
            fontWeight = FontWeight.SemiBold,
            color = Color(0xFF101012),
          )
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            listOf(CardFinish.NAVY_PRISM, CardFinish.ROSE_QUARTZ).forEach { finish ->
              val sample =
                CardItem(
                  id = "pat-${pattern.id}-${finish.id}",
                  nickname = finish.label,
                  issuer = finish.label,
                  kind = if (finish == CardFinish.ROSE_QUARTZ) CardKind.DEBIT else CardKind.CREDIT,
                  network = CardNetwork.VISA,
                  number = "4532891044216995",
                  holderName = "Pruthviraj Mane",
                  finishId = finish.id,
                  patternId = pattern.id,
                )
              Box(modifier = Modifier.weight(1f).aspectRatio(5f / 3f)) {
                CardFrontFace(
                  card = sample,
                  compact = true,
                  modifier = Modifier.fillMaxSize(),
                )
              }
            }
          }
        }
      }
    }
  }
}

@Preview(name = "20. All 128 Permutations", showBackground = true, widthDp = 760, heightDp = 1040)
@Composable
fun CardPermutationMatrixPreview() {
  DeckTheme(preference = ThemePreference.LIGHT) {
    Column(
      modifier =
        Modifier
          .fillMaxSize()
          .background(Color(0xFFF3F3F5))
          .padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
          text = "16 Finishes × 8 Patterns = 128 Combinations",
          fontSize = 18.sp,
          fontWeight = FontWeight.SemiBold,
          color = Color(0xFF101012),
        )
        Text(
          text = "Every card color paired across all 8 procedural metal textures",
          fontSize = 12.sp,
          color = Color(0xFF69696E),
        )
      }

      // Column headers
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        Text(
          text = "Finish",
          fontSize = 11.sp,
          fontWeight = FontWeight.SemiBold,
          color = Color(0xFF69696E),
          modifier = Modifier.width(104.dp),
        )
        CardPattern.entries.forEach { pat ->
          Text(
            text = pat.label,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            color = Color(0xFF101012),
            textAlign = TextAlign.Center,
            maxLines = 1,
            modifier = Modifier.weight(1f),
          )
        }
      }

      // Matrix rows (16 finishes x 8 patterns)
      CardFinish.entries.forEach { finish ->
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Text(
            text = finish.label,
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
            color = Color(0xFF101012),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.width(104.dp),
          )
          CardPattern.entries.forEach { pattern ->
            Box(modifier = Modifier.weight(1f).aspectRatio(5f / 3f)) {
              CardFrontSurfaceCanvas(
                finish = finish,
                pattern = pattern,
                cornerRadius = 6.dp,
                modifier = Modifier.fillMaxSize(),
              )
            }
          }
        }
      }
    }
  }
}

@Preview(name = "21. Settings & Backup", showBackground = true, widthDp = 390)
@Composable
fun SettingsSheetPreview() {
  DeckTheme(preference = ThemePreference.LIGHT) {
    Box(
      modifier =
        Modifier
          .background(Color.White)
          .padding(top = 16.dp),
    ) {
      SettingsSheetContent(
        settings = AppSettings(),
        cards = previewCards,
        biometricAvailable = true,
        onUpdateSettings = {},
        onImportCards = {},
        onReplayOnboarding = {},
        onClearAllCards = {},
        onDismiss = {},
      )
    }
  }
}

@Preview(name = "22. Wallet Grid Layout", showBackground = true, widthDp = 390, heightDp = 844)
@Composable
fun WalletGridLayoutPreview() {
  DeckTheme(preference = ThemePreference.LIGHT) {
    DeckMainScreen(
      cards = previewCards,
      filter = DeckFilter.ALL,
      activeCardId = previewCards.first().id,
      isFlipped = false,
      isNumberRevealed = false,
      copiedField = null,
      settings = AppSettings(viewMode = DeckViewMode.GRID),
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

@Preview(name = "23. Wallet List Layout", showBackground = true, widthDp = 390, heightDp = 844)
@Composable
fun WalletListLayoutPreview() {
  DeckTheme(preference = ThemePreference.LIGHT) {
    DeckMainScreen(
      cards = previewCards,
      filter = DeckFilter.ALL,
      activeCardId = previewCards.first().id,
      isFlipped = false,
      isNumberRevealed = false,
      copiedField = null,
      settings = AppSettings(viewMode = DeckViewMode.LIST),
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

@Preview(name = "23B. Wallet List Layout — Dark", showBackground = true, widthDp = 390, heightDp = 844)
@Composable
fun WalletListDarkLayoutPreview() {
  DeckTheme(preference = ThemePreference.DARK) {
    DeckMainScreen(
      cards = previewCards,
      filter = DeckFilter.ALL,
      activeCardId = previewCards.first().id,
      isFlipped = false,
      isNumberRevealed = false,
      copiedField = null,
      settings = AppSettings(viewMode = DeckViewMode.LIST, themePreference = ThemePreference.DARK),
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

@Preview(name = "24. Grid Card Focused Inspector", showBackground = true, widthDp = 390, heightDp = 844)
@Composable
fun WalletGridFocusedInspectorPreview() {
  DeckTheme(preference = ThemePreference.LIGHT) {
    DeckMainScreen(
      cards = previewCards,
      filter = DeckFilter.ALL,
      activeCardId = previewCards.first().id,
      isFlipped = true,
      isNumberRevealed = false,
      copiedField = null,
      settings = AppSettings(viewMode = DeckViewMode.GRID),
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

@Preview(name = "25. Color Rail With Custom Photo First", showBackground = true, widthDp = 390)
@Composable
fun CustomPhotoColorRailPreview() {
  DeckTheme(preference = ThemePreference.LIGHT) {
    Box(
      modifier =
        Modifier
          .fillMaxWidth()
          .background(Color.White)
          .padding(16.dp),
    ) {
      FinishSwatchRail(
        selectedFinishId = CardFinish.NAVY_PRISM.id,
        onSelectFinish = {},
        customFrontImageId = null,
      )
    }
  }
}

@Preview(name = "26. Split Cover Customizer Preview", showBackground = true, widthDp = 390)
@Composable
fun CoverCustomizerPreview() {
  DeckTheme(preference = ThemePreference.LIGHT) {
    Box(
      modifier =
        Modifier
          .fillMaxWidth()
          .background(Color.White)
          .padding(16.dp),
    ) {
      CardStyleCustomizer(
        finish = CardFinish.NAVY_PRISM,
        selectedPattern = CardPattern.PRISM,
        onSelectFinish = {},
        onSelectPattern = {},
        initialTab = CardStyleTab.COLOR,
        onAddCustomPhotoClick = {},
      )
    }
  }
}

@Preview(name = "27. Inline Search Inside Stack", showBackground = true, widthDp = 390, heightDp = 844)
@Composable
fun QuickSearchLivePreview() {
  DeckTheme(preference = ThemePreference.LIGHT) {
    DeckMainScreen(
      cards = previewCards,
      filter = DeckFilter.ALL,
      activeCardId = previewCards.first().id,
      isFlipped = false,
      isNumberRevealed = false,
      copiedField = null,
      settings = AppSettings(viewMode = DeckViewMode.STACK),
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
      initialSearchOpen = true,
      initialSearchNetwork = CardNetwork.VISA,
    )
  }
}

@Preview(name = "28. Expiry Invalid Red Exclamation", showBackground = true, widthDp = 360)
@Composable
fun ExpiryErrorBadgePreview() {
  DeckTheme(preference = ThemePreference.LIGHT) {
    Box(
      modifier =
        Modifier
          .fillMaxWidth()
          .background(Color(0xFFF5F5F7))
          .padding(16.dp),
    ) {
      CleanRowInput(
        label = "Expiry",
        value = "1329",
        onValueChange = {},
        placeholder = "MM/YY",
        fieldDescription = "Expiry preview",
        textStyle =
          androidx.compose.ui.text.TextStyle(
            color = Color(0xFF101012),
            fontSize = 16.sp,
            fontWeight = FontWeight.Medium,
          ),
        keyboardOptions = androidx.compose.foundation.text.KeyboardOptions.Default,
        errorMessage = "Enter month 01–12",
      )
    }
  }
}
