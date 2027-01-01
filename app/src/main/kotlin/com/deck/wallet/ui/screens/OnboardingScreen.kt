package com.deck.wallet.ui.screens

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.deck.wallet.R
import com.deck.wallet.data.DeckBackupHelper
import com.deck.wallet.model.CardBankMatcher
import com.deck.wallet.model.CardFinish
import com.deck.wallet.model.CardFormatter
import com.deck.wallet.model.CardItem
import com.deck.wallet.model.CardKind
import com.deck.wallet.model.CardNetwork
import com.deck.wallet.model.CardPattern
import com.deck.wallet.model.CreditCardPreset
import com.deck.wallet.model.defaultPattern
import com.deck.wallet.ui.components.BestForPickerRow
import com.deck.wallet.ui.components.CardBackStyle
import com.deck.wallet.ui.components.CardBrushedMetalSurface
import com.deck.wallet.ui.components.CardFrontSurfaceCanvas
import com.deck.wallet.ui.components.CardKindAndNetworkRow
import com.deck.wallet.ui.components.CardStyleCustomizer
import com.deck.wallet.ui.components.CardStyleTab
import com.deck.wallet.ui.components.CleanRowInput
import com.deck.wallet.ui.components.CreditCardSmartPickerRail
import com.deck.wallet.ui.components.EmvChip
import com.deck.wallet.ui.components.FlippableCard
import com.deck.wallet.ui.components.SheetDivider
import com.deck.wallet.ui.components.cardNumberVisualTransformation
import com.deck.wallet.ui.components.expiryFieldError
import com.deck.wallet.ui.components.expiryVisualTransformation
import com.deck.wallet.ui.theme.DeckIcons
import com.deck.wallet.ui.theme.DeckPalette
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class OnboardingStep {
  WELCOME,
  CARD_IDENTITY,
  CARD_NUMBERS,
}

private data class StorySlide(
  val title: String,
  val subtitle: String,
)

private val STORY_SLIDES =
  listOf(
    StorySlide(
      title = "Keep cards on top",
      subtitle = "Float full card numbers over checkout so you never lose your place",
    ),
    StorySlide(
      title = "Every card, ready to flip",
      subtitle = "Switch Credit and Debit by thumb, flip for CVV, or unlock bank details",
    ),
    StorySlide(
      title = "Locked on your device",
      subtitle = "Encrypted locally with hardware keys and zero network access",
    ),
  )

/**
 * High-velocity fintech onboarding: live product hero without gate slides,
 * directly into a 2-step card builder with instant 3D preview and optional vault lock.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun OnboardingExperience(
  hasCompletedOnboardingBefore: Boolean,
  onSaveFirstCard: (CardItem, Boolean) -> Unit,
  onImportBackupCards: (List<CardItem>) -> Unit,
  onOpenSettings: () -> Unit,
  onTrySampleCards: (() -> Unit)? = null,
  modifier: Modifier = Modifier,
  biometricAvailable: Boolean = false,
  initialBiometricLock: Boolean = true,
  initialStep: OnboardingStep =
    if (hasCompletedOnboardingBefore) OnboardingStep.CARD_IDENTITY else OnboardingStep.WELCOME,
  initialSlideIndex: Int = 0,
  initialKind: CardKind = CardKind.CREDIT,
  initialCardFlipped: Boolean = false,
) {
  val context = LocalContext.current
  val haptics = LocalHapticFeedback.current
  val scope = rememberCoroutineScope()

  var currentStep by remember { mutableStateOf(initialStep) }
  var isDealingCelebration by remember { mutableStateOf(false) }

  // First-card builder state
  var nickname by remember { mutableStateOf("") }
  var rawDigits by remember { mutableStateOf("") }
  var expiryDigits by remember { mutableStateOf("") }
  var cvv by remember { mutableStateOf("") }
  var note by remember { mutableStateOf("") }
  var accountDigits by remember { mutableStateOf("") }
  var ifscCode by remember { mutableStateOf("") }
  var kind by remember { mutableStateOf(initialKind) }
  var finishId by remember { mutableStateOf(CardFinish.NAVY_PRISM.id) }
  var patternId by remember { mutableStateOf<String?>(null) }
  var chosenNetwork by remember { mutableStateOf(CardNetwork.OTHER) }
  var networkManuallyChosen by remember { mutableStateOf(false) }
  var styleManuallyChosen by remember { mutableStateOf(false) }
  var kindManuallyChosen by remember { mutableStateOf(false) }
  var noteManuallyChosen by remember { mutableStateOf(false) }
  var pinned by remember { mutableStateOf(true) }
  var cardFlipped by remember { mutableStateOf(initialCardFlipped) }
  var enableBiometricLock by remember { mutableStateOf(initialBiometricLock) }
  var stepError by remember { mutableStateOf<String?>(null) }

  // Encrypted .deck backup restore
  var pendingImportUri by remember { mutableStateOf<Uri?>(null) }
  var passphraseInput by remember { mutableStateOf("") }
  var revealPassphrase by remember { mutableStateOf(false) }
  var backupError by remember { mutableStateOf<String?>(null) }

  val importLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
      if (uri != null) {
        passphraseInput = ""
        revealPassphrase = false
        backupError = null
        pendingImportUri = uri
      }
    }

  val formattedExpiry = remember(expiryDigits) { CardFormatter.formatExpiryInput(expiryDigits) }
  val activeNetwork =
    if (networkManuallyChosen) chosenNetwork
    else if (rawDigits.length >= 4) CardFormatter.detectNetwork(rawDigits).takeIf { it != CardNetwork.OTHER } ?: chosenNetwork
    else chosenNetwork
  val selectedFinish = CardFinish.entries.firstOrNull { it.id == finishId } ?: CardFinish.NAVY_PRISM
  val selectedPattern = CardPattern.entries.firstOrNull { it.id == patternId } ?: selectedFinish.defaultPattern

  val effectivePreviewName = nickname.ifBlank { "My card" }
  val bankSuggestion = remember(nickname) { CardBankMatcher.match(nickname) }

  val craftPreviewCard =
    CardItem(
      id = "onboarding-draft",
      nickname = effectivePreviewName,
      issuer = bankSuggestion?.bankLabel ?: effectivePreviewName,
      kind = kind,
      network = activeNetwork,
      number = rawDigits,
      holderName = "",
      expiry = formattedExpiry,
      cvv = cvv,
      finishId = finishId,
      patternId = selectedPattern.id,
      note = note.trim(),
      accountNumber = if (kind == CardKind.DEBIT) accountDigits else "",
      ifscCode = if (kind == CardKind.DEBIT) ifscCode else "",
      pinned = pinned,
    )

  fun advanceFromIdentity() {
    val cleanName = nickname.trim()
    if (cleanName.isEmpty()) {
      stepError = "Enter a card name"
      return
    }
    stepError = null
    cardFlipped = initialCardFlipped || rawDigits.length >= 13
    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
    currentStep = OnboardingStep.CARD_NUMBERS
  }

  fun navigateBack(): Boolean {
    stepError = null
    if (isDealingCelebration) return true
    return when (currentStep) {
      OnboardingStep.WELCOME -> false
      OnboardingStep.CARD_IDENTITY -> {
        currentStep = OnboardingStep.WELCOME
        true
      }
      OnboardingStep.CARD_NUMBERS -> {
        if (cardFlipped) {
          cardFlipped = false
        } else {
          currentStep = OnboardingStep.CARD_IDENTITY
        }
        true
      }
    }
  }

  BackHandler(enabled = currentStep != OnboardingStep.WELCOME || isDealingCelebration) {
    navigateBack()
  }

  fun triggerSealAndSave() {
    val cleanName =
      nickname.trim().ifBlank {
        if (activeNetwork != CardNetwork.OTHER) "${activeNetwork.label} ${kind.label}"
        else "${kind.label} Card"
      }
    val expiryToSave = if (expiryDigits.isEmpty()) "" else formattedExpiry

    when {
      rawDigits.length != 4 && rawDigits.length !in 13..16 -> {
        cardFlipped = false
        stepError = "Enter 4 or 13–16 digits"
        return
      }
      !CardFormatter.isValidExpiry(expiryToSave) -> {
        cardFlipped = true
        stepError = "Use MM/YY format"
        return
      }
      cvv.isNotEmpty() && cvv.length !in 3..4 -> {
        cardFlipped = true
        stepError = "CVV must be 3 or 4 digits"
        return
      }
      kind == CardKind.DEBIT && !CardFormatter.isValidIfsc(ifscCode) -> {
        cardFlipped = true
        stepError = "Enter a valid 11-character IFSC code"
        return
      }
    }

    val builtCard =
      CardItem(
        id = UUID.randomUUID().toString(),
        nickname = cleanName,
        issuer = cleanName,
        kind = kind,
        network = activeNetwork,
        number = rawDigits,
        holderName = "",
        expiry = expiryToSave,
        cvv = cvv,
        finishId = finishId,
        patternId = selectedPattern.id,
        note = note.trim(),
        accountNumber = if (kind == CardKind.DEBIT) CardFormatter.cleanAccountDigits(accountDigits) else "",
        ifscCode = if (kind == CardKind.DEBIT) CardFormatter.cleanIfsc(ifscCode) else "",
        pinned = pinned,
        updatedAt = System.currentTimeMillis(),
      )

    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
    isDealingCelebration = true
    scope.launch {
      delay(780)
      onSaveFirstCard(builtCard, enableBiometricLock)
    }
  }

  Box(modifier = modifier.fillMaxSize()) {
    Column(
      modifier =
        Modifier
          .fillMaxSize()
          .imePadding(),
    ) {
      Column(
        modifier =
          Modifier
            .weight(1f)
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp)
            .padding(bottom = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
      ) {
        Spacer(Modifier.height(12.dp))

        OnboardingTopBar(
          step = currentStep,
          onBack = { navigateBack() },
          onOpenSettings = onOpenSettings,
        )

        AnimatedContent(
          targetState = currentStep,
          transitionSpec = {
            val forward = targetState.ordinal >= initialState.ordinal
            (slideInHorizontally(tween(240)) { if (forward) it / 4 else -it / 4 } + fadeIn(tween(200))) togetherWith
              (slideOutHorizontally(tween(180)) { if (forward) -it / 5 else it / 5 } + fadeOut(tween(160)))
          },
          label = "onboarding_step_stage",
          modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
        ) { step ->
          when (step) {
            OnboardingStep.WELCOME ->
              StoryOnboardingStage(
                initialSlideIndex = initialSlideIndex,
                onGetStarted = {
                  haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                  stepError = null
                  currentStep = OnboardingStep.CARD_IDENTITY
                },
                onTrySampleCards = onTrySampleCards,
                onRestoreBackup = {
                  backupError = null
                  importLauncher.launch(arrayOf("*/*"))
                },
                backupError = backupError,
              )

            OnboardingStep.CARD_IDENTITY ->
              CardIdentityStage(
                previewCard = craftPreviewCard,
                selectedFinish = selectedFinish,
                selectedPattern = selectedPattern,
                kind = kind,
                activeNetwork = activeNetwork,
                nickname = nickname,
                matchedBankLabel = bankSuggestion?.bankLabel,
                stepError = stepError,
                onSelectFinish = { id ->
                  finishId = id
                  styleManuallyChosen = true
                  haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                },
                onSelectPattern = { id ->
                  patternId = id
                  styleManuallyChosen = true
                  haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                },
                onSelectKind = { next ->
                  kind = next
                  kindManuallyChosen = true
                },
                onSelectNetwork = { net ->
                  chosenNetwork = net
                  networkManuallyChosen = true
                },
                onNicknameChange = { nextName ->
                  val clamped = nextName.take(38)
                  nickname = clamped
                  stepError = null
                  val match = CardBankMatcher.match(clamped)
                  if (match != null) {
                    if (!styleManuallyChosen) {
                      finishId = match.finish.id
                      patternId = match.pattern.id
                    }
                    if (!kindManuallyChosen && match.suggestedKind != null) {
                      kind = match.suggestedKind
                    }
                    if (!networkManuallyChosen && rawDigits.length < 4 && match.suggestedNetwork != null) {
                      chosenNetwork = match.suggestedNetwork
                    }
                  }
                },
                onSelectCreditPreset = { preset ->
                  nickname = preset.displayName
                  stepError = null
                  if (!styleManuallyChosen) {
                    finishId = preset.finish.id
                    patternId = preset.pattern.id
                  }
                  if (!networkManuallyChosen && rawDigits.length < 4) {
                    chosenNetwork = preset.network
                  }
                  if (!noteManuallyChosen) {
                    note = preset.bestFor
                  }
                },
                onContinue = { advanceFromIdentity() },
              )

            OnboardingStep.CARD_NUMBERS ->
              CardNumbersStage(
                previewCard = craftPreviewCard,
                cardFlipped = cardFlipped,
                rawDigits = rawDigits,
                activeNetwork = activeNetwork,
                kind = kind,
                expiryDigits = expiryDigits,
                cvv = cvv,
                note = note,
                accountDigits = accountDigits,
                ifscCode = ifscCode,
                pinned = pinned,
                biometricAvailable = biometricAvailable,
                enableBiometricLock = enableBiometricLock,
                stepError = stepError,
                onToggleCardFlip = {
                  haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                  cardFlipped = !cardFlipped
                  stepError = null
                },
                onDigitsChange = { next ->
                  val clean = next.filter(Char::isDigit).take(16)
                  val prevLen = rawDigits.length
                  rawDigits = clean
                  stepError = null

                  val detected = CardFormatter.detectNetwork(clean)
                  if (!networkManuallyChosen && clean.length >= 4 && detected != CardNetwork.OTHER) {
                    chosenNetwork = detected
                  }
                  val effectiveNet = if (networkManuallyChosen) chosenNetwork else detected
                  val targetLen = if (effectiveNet == CardNetwork.AMEX) 15 else 16
                  if (prevLen < targetLen && clean.length == targetLen && !cardFlipped) {
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    cardFlipped = true
                  }
                },
                onExpiryChange = { next ->
                  expiryDigits = next.filter(Char::isDigit).take(4)
                  stepError = null
                },
                onCvvChange = { next ->
                  cvv = next.filter(Char::isDigit).take(4)
                  stepError = null
                },
                onNoteChange = { next ->
                  noteManuallyChosen = next.isNotBlank()
                  note = next.take(36)
                },
                onAccountChange = {
                  accountDigits = CardFormatter.cleanAccountDigits(it)
                  stepError = null
                },
                onIfscChange = {
                  ifscCode = CardFormatter.cleanIfsc(it)
                  stepError = null
                },
                onTogglePin = {
                  pinned = !pinned
                  haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                },
                onToggleBiometricLock = {
                  enableBiometricLock = it
                  haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                },
                onInvalidFront = { msg -> stepError = msg },
              )
          }
        }
      }

      if (currentStep == OnboardingStep.CARD_IDENTITY || currentStep == OnboardingStep.CARD_NUMBERS) {
        val colors = DeckPalette.colors
        Box(
          modifier =
            Modifier
              .fillMaxWidth()
              .padding(horizontal = 24.dp)
              .padding(top = 8.dp, bottom = 16.dp),
        ) {
          if (currentStep == OnboardingStep.CARD_IDENTITY) {
            Button(
              onClick = { advanceFromIdentity() },
              shape = CircleShape,
              colors =
                ButtonDefaults.buttonColors(
                  containerColor = colors.primaryAction,
                  contentColor = colors.onPrimaryAction,
                ),
              modifier = Modifier.fillMaxWidth().height(54.dp),
            ) {
              Text("Continue", fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
              Spacer(Modifier.width(8.dp))
              Icon(DeckIcons.ArrowRight, contentDescription = null, modifier = Modifier.size(16.dp))
            }
          } else {
            Button(
              onClick = {
                if (!cardFlipped) {
                  if (rawDigits.length == 4 || rawDigits.length in 13..16) {
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    cardFlipped = true
                    stepError = null
                  } else {
                    stepError = "Enter 4 or 13–16 digits"
                  }
                } else {
                  triggerSealAndSave()
                }
              },
              shape = CircleShape,
              colors =
                ButtonDefaults.buttonColors(
                  containerColor = colors.primaryAction,
                  contentColor = colors.onPrimaryAction,
                ),
              modifier = Modifier.fillMaxWidth().height(54.dp),
            ) {
              if (cardFlipped) {
                Icon(DeckIcons.ShieldCheck, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Save to wallet", fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
              } else {
                Text("Continue", fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.width(8.dp))
                Icon(DeckIcons.ArrowRight, contentDescription = null, modifier = Modifier.size(16.dp))
              }
            }
          }
        }
      }
    }

    AnimatedVisibility(
      visible = isDealingCelebration,
      enter = fadeIn(tween(220)) + scaleIn(tween(260), initialScale = 0.94f),
      exit = fadeOut(tween(180)),
      modifier = Modifier.fillMaxSize(),
    ) {
      VaultDealOverlay(card = craftPreviewCard)
    }
  }

  if (pendingImportUri != null) {
    BackupPassphraseSheet(
      title = "Restore backup",
      subtitle = "Enter the passphrase used when exporting this .deck file.",
      confirmLabel = "Restore cards",
      passphrase = passphraseInput,
      revealPassphrase = revealPassphrase,
      confirmEnabled = passphraseInput.isNotBlank(),
      onPassphraseChange = { passphraseInput = it },
      onToggleReveal = { revealPassphrase = !revealPassphrase },
      onDismiss = { pendingImportUri = null },
      onConfirm = {
        val uri = pendingImportUri ?: return@BackupPassphraseSheet
        val pass = passphraseInput
        pendingImportUri = null
        scope.launch {
          val decoded =
            withContext(Dispatchers.IO) {
              runCatching {
                val payload =
                  context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                    ?: error("Couldn't read selected backup file")
                DeckBackupHelper.decryptBackup(payload, pass).getOrThrow()
              }
            }
          decoded
            .onSuccess { restored ->
              backupError = null
              onImportBackupCards(restored)
            }
            .onFailure { err ->
              backupError = err.message ?: "Incorrect passphrase or invalid .deck backup"
            }
        }
      },
    )
  }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun OnboardingTopBar(
  step: OnboardingStep,
  onBack: () -> Unit,
  onOpenSettings: () -> Unit,
) {
  val colors = DeckPalette.colors
  if (step == OnboardingStep.WELCOME) {
    Row(
      modifier = Modifier.fillMaxWidth().height(48.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Box(
        modifier =
          Modifier
            .size(36.dp)
            .clip(CircleShape)
            .combinedClickable(
              interactionSource = remember { MutableInteractionSource() },
              indication = null,
              onClick = onOpenSettings,
              onLongClick = onOpenSettings,
            ),
        contentAlignment = Alignment.Center,
      ) {
        Image(
          painter = painterResource(id = R.drawable.walletdeck_emblem),
          contentDescription = "WalletDeck",
          contentScale = ContentScale.Fit,
          modifier = Modifier.size(32.dp),
        )
      }

      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Row(
          modifier =
            Modifier
              .height(32.dp)
              .clip(CircleShape)
              .background(colors.surface.copy(alpha = 0.92f))
              .border(1.dp, colors.borderSubtle, CircleShape)
              .padding(horizontal = 12.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Icon(
            imageVector = DeckIcons.Lock,
            contentDescription = null,
            tint = colors.textSecondary,
            modifier = Modifier.size(12.dp),
          )
          Text(
            text = "Offline · AES-256",
            color = colors.textSecondary,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
          )
        }

        Box(
          modifier =
            Modifier
              .size(36.dp)
              .clip(CircleShape)
              .background(colors.surface.copy(alpha = 0.92f))
              .border(1.dp, colors.borderSubtle, CircleShape)
              .clickable(onClick = onOpenSettings),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = DeckIcons.SettingsCog,
            contentDescription = "Open settings",
            tint = colors.textPrimary,
            modifier = Modifier.size(17.dp),
          )
        }
      }
    }
    return
  }

  val stepNumber = if (step == OnboardingStep.CARD_IDENTITY) 1 else 2

  Row(
    modifier = Modifier.fillMaxWidth().height(48.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.SpaceBetween,
  ) {
    Box(
      modifier =
        Modifier
          .size(36.dp)
          .clip(CircleShape)
          .background(colors.surface.copy(alpha = 0.92f))
          .border(1.dp, colors.borderSubtle, CircleShape)
          .clickable(onClick = onBack),
      contentAlignment = Alignment.Center,
    ) {
      Icon(
        imageVector = DeckIcons.ArrowLeft,
        contentDescription = "Back",
        tint = colors.textPrimary,
        modifier = Modifier.size(16.dp),
      )
    }

    Row(
      horizontalArrangement = Arrangement.spacedBy(8.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      repeat(2) { idx ->
        val active = idx == (stepNumber - 1)
        val done = idx < (stepNumber - 1)
        val width by
          animateDpAsState(
            targetValue = if (active) 36.dp else 18.dp,
            animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
            label = "step_pill_w",
          )
        val color by
          animateColorAsState(
            targetValue = if (active || done) colors.primaryAction else colors.hairline,
            animationSpec = tween(220),
            label = "step_pill_color",
          )
        Box(
          modifier =
            Modifier
              .width(width)
              .height(4.dp)
              .clip(CircleShape)
              .background(color),
        )
      }
    }

    Box(
      modifier = Modifier.width(36.dp),
      contentAlignment = Alignment.CenterEnd,
    ) {
      Text(
        text = "$stepNumber/2",
        color = colors.textMuted,
        fontSize = 12.sp,
        fontWeight = FontWeight.Medium,
        style = TextStyle(fontFeatureSettings = "tnum"),
      )
    }
  }
}

@Composable
private fun StoryOnboardingStage(
  initialSlideIndex: Int,
  onGetStarted: () -> Unit,
  onRestoreBackup: () -> Unit,
  backupError: String?,
  onTrySampleCards: (() -> Unit)? = null,
) {
  val pagerState = rememberPagerState(initialPage = initialSlideIndex, pageCount = { STORY_SLIDES.size })
  val scope = rememberCoroutineScope()
  val haptics = LocalHapticFeedback.current
  val colors = DeckPalette.colors
  val currentSlide = STORY_SLIDES[pagerState.currentPage]

  Column(
    modifier = Modifier.fillMaxWidth(),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    HorizontalPager(
      state = pagerState,
      modifier = Modifier.fillMaxWidth().height(344.dp),
    ) { page ->
      Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center,
      ) {
        when (page) {
          0 -> OnboardingPipHero()
          1 -> OnboardingStackHero()
          else -> OnboardingVaultHero()
        }
      }
    }

    Spacer(Modifier.height(12.dp))

    Row(
      horizontalArrangement = Arrangement.spacedBy(8.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      repeat(STORY_SLIDES.size) { idx ->
        val selected = idx == pagerState.currentPage
        val w by
          animateDpAsState(
            targetValue = if (selected) 24.dp else 6.dp,
            animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
            label = "story_dot_w",
          )
        val dotColor by
          animateColorAsState(
            targetValue = if (selected) colors.primaryAction else colors.hairline,
            animationSpec = tween(200),
            label = "story_dot_c",
          )
        Box(
          modifier =
            Modifier
              .width(w)
              .height(6.dp)
              .clip(CircleShape)
              .background(dotColor)
              .clickable {
                scope.launch { pagerState.animateScrollToPage(idx) }
              },
        )
      }
    }

    Spacer(Modifier.height(24.dp))

    AnimatedContent(
      targetState = currentSlide,
      transitionSpec = { fadeIn(tween(200)) togetherWith fadeOut(tween(140)) },
      label = "story_copy",
    ) { slide ->
      Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Text(
          text = slide.title,
          fontSize = 30.sp,
          lineHeight = 36.sp,
          fontWeight = FontWeight.SemiBold,
          letterSpacing = (-0.5).sp,
          color = colors.textPrimary,
          textAlign = TextAlign.Center,
        )
        Text(
          text = slide.subtitle,
          fontSize = 15.sp,
          lineHeight = 22.sp,
          color = colors.textSecondary,
          textAlign = TextAlign.Center,
        )
      }
    }

    Spacer(Modifier.height(24.dp))

    Button(
      onClick = {
        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        onGetStarted()
      },
      shape = CircleShape,
      colors =
        ButtonDefaults.buttonColors(
          containerColor = colors.primaryAction,
          contentColor = colors.onPrimaryAction,
        ),
      modifier = Modifier.fillMaxWidth().height(54.dp),
    ) {
      Text(
        text = "Add your first card",
        fontSize = 15.sp,
        fontWeight = FontWeight.SemiBold,
      )
      Spacer(Modifier.width(8.dp))
      Icon(
        imageVector = DeckIcons.ArrowRight,
        contentDescription = null,
        modifier = Modifier.size(16.dp),
      )
    }

    if (onTrySampleCards != null) {
      Spacer(Modifier.height(10.dp))
      Box(
        modifier =
          Modifier
            .fillMaxWidth()
            .height(48.dp)
            .clip(CircleShape)
            .background(colors.surface.copy(alpha = 0.92f))
            .border(1.dp, colors.borderSubtle, CircleShape)
            .clickable {
              haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
              onTrySampleCards()
            },
        contentAlignment = Alignment.Center,
      ) {
        Text(
          text = "Try 14 sample cards",
          color = colors.textPrimary,
          fontSize = 14.sp,
          fontWeight = FontWeight.SemiBold,
        )
      }
    }

    Spacer(Modifier.height(8.dp))

    TextButton(
      onClick = onRestoreBackup,
      modifier = Modifier.height(40.dp),
    ) {
      Text(
        text = "Restore encrypted backup",
        color = colors.textSecondary,
        fontSize = 14.sp,
        fontWeight = FontWeight.Medium,
      )
    }

    if (backupError != null) {
      Text(
        text = backupError,
        color = colors.negative,
        fontSize = 12.sp,
        fontWeight = FontWeight.Medium,
        textAlign = TextAlign.Center,
      )
    }
  }
}

@Composable
private fun OnboardingPipHero() {
  val colors = DeckPalette.colors
  Box(
    modifier = Modifier.size(width = 328.dp, height = 340.dp),
    contentAlignment = Alignment.Center,
  ) {
    // Realistic merchant checkout micro-sheet
    Column(
      modifier =
        Modifier
          .width(232.dp)
          .offset(x = (-22).dp, y = 58.dp)
          .shadow(16.dp, RoundedCornerShape(20.dp), ambientColor = Color(0x1F000000))
          .clip(RoundedCornerShape(20.dp))
          .background(colors.surface)
          .border(1.dp, colors.borderSubtle, RoundedCornerShape(20.dp))
          .padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = "Skyline Rail",
          color = colors.textPrimary,
          fontSize = 13.sp,
          fontWeight = FontWeight.SemiBold,
        )
        Text(
          text = "₹2,490",
          color = colors.textPrimary,
          fontSize = 13.sp,
          fontWeight = FontWeight.SemiBold,
          style = TextStyle(fontFeatureSettings = "tnum"),
        )
      }

      Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
        Text(
          text = "Card number",
          color = colors.textSecondary,
          fontSize = 11.sp,
          fontWeight = FontWeight.Medium,
        )
        Box(
          modifier =
            Modifier
              .fillMaxWidth()
              .clip(RoundedCornerShape(10.dp))
              .background(colors.raised)
              .border(1.2.dp, colors.primaryAction, RoundedCornerShape(10.dp))
              .padding(horizontal = 12.dp, vertical = 9.dp),
        ) {
          Text(
            text = "4532  8910  |",
            color = colors.textPrimary,
            fontSize = 13.sp,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.SemiBold,
          )
        }
      }

      Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Column(
          modifier =
            Modifier
              .weight(1f)
              .clip(RoundedCornerShape(10.dp))
              .background(colors.raised)
              .padding(horizontal = 10.dp, vertical = 7.dp),
          verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
          Text("Expiry", color = colors.textSecondary, fontSize = 10.sp)
          Text("08/29", color = colors.textPrimary, fontSize = 12.sp, fontWeight = FontWeight.Medium)
        }
        Column(
          modifier =
            Modifier
              .weight(1f)
              .clip(RoundedCornerShape(10.dp))
              .background(colors.raised)
              .padding(horizontal = 10.dp, vertical = 7.dp),
          verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
          Text("CVV", color = colors.textSecondary, fontSize = 10.sp)
          Text("418", color = colors.textPrimary, fontSize = 12.sp, fontWeight = FontWeight.Medium)
        }
      }

      Box(
        modifier =
          Modifier
            .fillMaxWidth()
            .height(34.dp)
            .clip(CircleShape)
            .background(colors.primaryAction),
        contentAlignment = Alignment.Center,
      ) {
        Text(
          text = "Pay ₹2,490",
          color = colors.onPrimaryAction,
          fontSize = 12.sp,
          fontWeight = FontWeight.SemiBold,
        )
      }
    }

    // Subtle pointer arc from floating PiP window down to active typing box
    val arcInk = colors.textSecondary.copy(alpha = 0.45f)
    Canvas(modifier = Modifier.fillMaxSize()) {
      drawArc(
        color = arcInk,
        startAngle = 310f,
        sweepAngle = 82f,
        useCenter = false,
        topLeft = Offset(size.width * 0.61f, size.height * 0.34f),
        size = Size(size.width * 0.25f, size.height * 0.27f),
        style = Stroke(width = 2.6f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f))),
      )
    }

    // Floating Picture-in-Picture metallic window hovering cleanly above checkout header
    Box(
      modifier =
        Modifier
          .width(214.dp)
          .height(98.dp)
          .offset(x = 26.dp, y = (-110).dp)
          .shadow(20.dp, RoundedCornerShape(16.dp), ambientColor = Color(0x40000000))
          .clip(RoundedCornerShape(16.dp))
          .border(1.dp, Color.White.copy(alpha = 0.24f), RoundedCornerShape(16.dp)),
    ) {
      CardBrushedMetalSurface(
        finish = CardFinish.NAVY_PRISM,
        backStyle = CardBackStyle.BRUSHED_METAL,
        cornerRadius = 16.dp,
        modifier = Modifier.fillMaxSize(),
      )
      Column(
        modifier = Modifier.fillMaxSize().padding(horizontal = 14.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.SpaceBetween,
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = "HDFC Infinia",
            color = Color.White.copy(alpha = 0.9f),
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          Icon(
            imageVector = DeckIcons.PipWindow,
            contentDescription = null,
            tint = Color.White.copy(alpha = 0.78f),
            modifier = Modifier.size(13.dp),
          )
        }
        Text(
          text = "4532  8910  4421  6995",
          color = Color.White,
          fontSize = 12.5.sp,
          fontFamily = FontFamily.Monospace,
          fontWeight = FontWeight.SemiBold,
          style = TextStyle(fontFeatureSettings = "tnum"),
        )
        Text(
          text = "08/29  ·  CVV 418",
          color = Color.White.copy(alpha = 0.8f),
          fontSize = 10.sp,
          fontFamily = FontFamily.Monospace,
          style = TextStyle(fontFeatureSettings = "tnum"),
        )
      }
    }
  }
}

@Composable
private fun OnboardingStackHero() {
  Box(
    modifier = Modifier.size(width = 320.dp, height = 316.dp),
    contentAlignment = Alignment.Center,
  ) {
    // Back Coral Dusk Horizon card
    Box(
      modifier =
        Modifier
          .width(214.dp)
          .aspectRatio(1.586f)
          .offset(x = (-22).dp, y = (-40).dp)
          .graphicsLayer { rotationZ = -9f }
          .shadow(10.dp, RoundedCornerShape(16.dp), ambientColor = Color(0x28000000)),
    ) {
      CardFrontSurfaceCanvas(
        finish = CardFinish.COPPER,
        pattern = CardPattern.SLASH,
        cornerRadius = 16.dp,
        modifier = Modifier.fillMaxSize(),
      )
    }

    // Middle Rose Titanium Contour card
    Box(
      modifier =
        Modifier
          .width(214.dp)
          .aspectRatio(1.586f)
          .offset(x = 24.dp, y = (-18).dp)
          .graphicsLayer { rotationZ = 7f }
          .shadow(12.dp, RoundedCornerShape(16.dp), ambientColor = Color(0x24000000)),
    ) {
      CardFrontSurfaceCanvas(
        finish = CardFinish.ROSE_QUARTZ,
        pattern = CardPattern.WAVES,
        cornerRadius = 16.dp,
        modifier = Modifier.fillMaxSize(),
      )
    }

    // Foreground Midnight Navy Prism card with real chip & typography
    Box(
      modifier =
        Modifier
          .width(236.dp)
          .aspectRatio(1.586f)
          .offset(y = 20.dp)
          .graphicsLayer { rotationZ = -1.5f }
          .shadow(20.dp, RoundedCornerShape(16.dp), ambientColor = Color(0x3D000000)),
    ) {
      CardFrontSurfaceCanvas(
        finish = CardFinish.NAVY_PRISM,
        pattern = CardPattern.PRISM,
        cornerRadius = 16.dp,
        modifier = Modifier.fillMaxSize(),
      )
      Box(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        Row(
          modifier = Modifier.fillMaxWidth().align(Alignment.TopStart),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text("HDFC Infinia", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Medium)
          Text(
            text = "•••• 6995",
            color = Color.White.copy(alpha = 0.85f),
            fontSize = 12.sp,
            fontFamily = FontFamily.Monospace,
          )
        }
        Row(
          modifier = Modifier.align(Alignment.CenterStart),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          EmvChip(gold = false, width = 30.dp, height = 22.dp)
          Icon(
            imageVector = DeckIcons.Contactless,
            contentDescription = null,
            tint = Color.White.copy(alpha = 0.82f),
            modifier = Modifier.size(16.dp),
          )
        }
        Row(
          modifier = Modifier.fillMaxWidth().align(Alignment.BottomStart),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.Bottom,
        ) {
          Text("Credit", color = Color.White.copy(alpha = 0.72f), fontSize = 11.sp, fontWeight = FontWeight.Medium)
          Text("VISA", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
        }
      }
    }

    // Grounded bank details chip peeking at bottom edge
    val chipColors = DeckPalette.colors
    Row(
      modifier =
        Modifier
          .offset(x = 34.dp, y = 104.dp)
          .shadow(10.dp, CircleShape, ambientColor = Color(0x1E000000))
          .clip(CircleShape)
          .background(chipColors.surface)
          .border(1.dp, chipColors.borderSubtle, CircleShape)
          .padding(horizontal = 14.dp, vertical = 9.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Icon(
        imageVector = DeckIcons.Lock,
        contentDescription = null,
        tint = chipColors.textPrimary,
        modifier = Modifier.size(14.dp),
      )
      Text(
        text = "Savings A/c & IFSC locked",
        color = chipColors.textPrimary,
        fontSize = 12.sp,
        fontWeight = FontWeight.Medium,
      )
    }
  }
}

@Composable
private fun OnboardingVaultHero() {
  val colors = DeckPalette.colors
  Column(
    modifier = Modifier.width(284.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    // Crisp Emerald Orbit metal card above security spec table
    Box(
      modifier =
        Modifier
          .fillMaxWidth()
          .aspectRatio(1.72f)
          .shadow(16.dp, RoundedCornerShape(16.dp), ambientColor = Color(0x32000000)),
    ) {
      CardFrontSurfaceCanvas(
        finish = CardFinish.EMERALD,
        pattern = CardPattern.ORBIT,
        cornerRadius = 16.dp,
        modifier = Modifier.fillMaxSize(),
      )
      Box(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        Row(
          modifier = Modifier.fillMaxWidth().align(Alignment.TopStart),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text("ICICI Emeralde", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Medium)
          Text("•••• 1560", color = Color.White.copy(alpha = 0.85f), fontSize = 12.sp, fontFamily = FontFamily.Monospace)
        }
        EmvChip(gold = true, width = 30.dp, height = 22.dp, modifier = Modifier.align(Alignment.BottomStart))
      }
    }

    // Concise aligned hardware proof rows
    Column(
      modifier =
        Modifier
          .fillMaxWidth()
          .shadow(10.dp, RoundedCornerShape(16.dp), ambientColor = Color(0x16000000))
          .clip(RoundedCornerShape(16.dp))
          .background(colors.surface)
          .border(1.dp, colors.borderSubtle, RoundedCornerShape(16.dp))
          .padding(horizontal = 16.dp, vertical = 12.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      SecurityProofRow(icon = DeckIcons.ShieldCheck, label = "AES-256 hardware keystore")
      SecurityProofRow(icon = DeckIcons.Lock, label = "100% offline · zero network access")
      SecurityProofRow(icon = DeckIcons.EyeOff, label = "Screenshot block & clipboard wipe")
    }
  }
}

@Composable
private fun SecurityProofRow(icon: ImageVector, label: String) {
  val colors = DeckPalette.colors
  Row(
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    Box(
      modifier =
        Modifier
          .size(24.dp)
          .clip(CircleShape)
          .background(colors.raised),
      contentAlignment = Alignment.Center,
    ) {
      Icon(
        imageVector = icon,
        contentDescription = null,
        tint = colors.textPrimary,
        modifier = Modifier.size(14.dp),
      )
    }
    Text(
      text = label,
      color = colors.textPrimary,
      fontSize = 13.sp,
      fontWeight = FontWeight.Medium,
    )
  }
}

@Composable
private fun CardIdentityStage(
  previewCard: CardItem,
  selectedFinish: CardFinish,
  selectedPattern: CardPattern,
  kind: CardKind,
  activeNetwork: CardNetwork,
  nickname: String,
  matchedBankLabel: String? = null,
  stepError: String?,
  onSelectFinish: (String) -> Unit,
  onSelectPattern: (String) -> Unit,
  onSelectKind: (CardKind) -> Unit,
  onSelectNetwork: (CardNetwork) -> Unit,
  onNicknameChange: (String) -> Unit,
  onSelectCreditPreset: (CreditCardPreset) -> Unit = {},
  onContinue: () -> Unit,
) {
  val colors = DeckPalette.colors
  Column(
    modifier = Modifier.fillMaxWidth(),
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    Text(
      text = "Craft your card",
      fontSize = 26.sp,
      fontWeight = FontWeight.SemiBold,
      letterSpacing = (-0.4).sp,
      color = colors.textPrimary,
      modifier = Modifier.fillMaxWidth(),
    )

    FlippableCard(
      card = previewCard,
      isFlipped = false,
      numberRevealed = true,
      copiedField = null,
      showCardActions = false,
      onToggleFlip = {},
      onToggleReveal = {},
      onCopyNumber = {},
      onEdit = {},
      modifier = Modifier.width(276.dp),
    )

    CardStyleCustomizer(
      finish = selectedFinish,
      selectedPattern = selectedPattern,
      onSelectFinish = onSelectFinish,
      onSelectPattern = onSelectPattern,
      initialTab = CardStyleTab.COLOR,
      tabContainerColor = colors.chipSurface,
      patternChipIdleColor = colors.raised,
    )

    CardKindAndNetworkRow(
      kind = kind,
      activeNetwork = activeNetwork,
      onSelectKind = onSelectKind,
      onSelectNetwork = onSelectNetwork,
      surfaceBg = colors.surface,
    )

    Column(
      modifier =
        Modifier
          .fillMaxWidth()
          .clip(RoundedCornerShape(16.dp))
          .background(colors.surface)
          .border(1.dp, colors.borderSubtle, RoundedCornerShape(16.dp))
          .padding(horizontal = 16.dp),
    ) {
      CleanRowInput(
        label = "Card name",
        value = nickname,
        onValueChange = onNicknameChange,
        placeholder = "e.g. HDFC Infinia",
        fieldDescription = "Onboarding card name",
        textStyle = TextStyle(color = colors.textPrimary, fontSize = 16.sp, fontWeight = FontWeight.SemiBold),
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words, imeAction = ImeAction.Next),
        keyboardActions = KeyboardActions(onNext = { onContinue() }),
      )
      if (kind == CardKind.CREDIT) {
        CreditCardSmartPickerRail(
          nickname = nickname,
          region = DeckPalette.region,
          onSelectBank = onNicknameChange,
          onSelectPreset = onSelectCreditPreset,
          matchedLabel = matchedBankLabel?.let { "Matched · $it (${selectedFinish.label})" },
          chipBackground = colors.chipSurface,
        )
      } else if (matchedBankLabel != null) {
        Text(
          text = "Matched · $matchedBankLabel (${selectedFinish.label})",
          color = colors.textMuted,
          fontSize = 11.sp,
          fontWeight = FontWeight.Medium,
          modifier = Modifier.padding(bottom = 10.dp),
        )
      }
    }

    if (stepError != null) {
      Text(
        text = stepError,
        color = DeckPalette.colors.negative,
        fontSize = 13.sp,
        fontWeight = FontWeight.Medium,
        modifier = Modifier.fillMaxWidth(),
      )
    }
  }
}

@Composable
private fun CardNumbersStage(
  previewCard: CardItem,
  cardFlipped: Boolean,
  rawDigits: String,
  activeNetwork: CardNetwork,
  kind: CardKind,
  expiryDigits: String,
  cvv: String,
  note: String,
  accountDigits: String,
  ifscCode: String,
  pinned: Boolean,
  biometricAvailable: Boolean,
  enableBiometricLock: Boolean,
  stepError: String?,
  onToggleCardFlip: () -> Unit,
  onDigitsChange: (String) -> Unit,
  onExpiryChange: (String) -> Unit,
  onCvvChange: (String) -> Unit,
  onNoteChange: (String) -> Unit,
  onAccountChange: (String) -> Unit,
  onIfscChange: (String) -> Unit,
  onTogglePin: () -> Unit,
  onToggleBiometricLock: (Boolean) -> Unit,
  onInvalidFront: (String) -> Unit,
) {
  val expiryFocus = remember { FocusRequester() }
  val cvvFocus = remember { FocusRequester() }
  val focusManager = LocalFocusManager.current
  val keyboardController = LocalSoftwareKeyboardController.current
  val targetCvvLen = if (previewCard.network == CardNetwork.AMEX) 4 else 3

  LaunchedEffect(cardFlipped) {
    if (cardFlipped) {
      delay(220)
      if (expiryDigits.length < 4) {
        runCatching { expiryFocus.requestFocus() }
      } else if (cvv.length < targetCvvLen) {
        runCatching { cvvFocus.requestFocus() }
      }
    }
  }

  Column(
    modifier = Modifier.fillMaxWidth(),
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    Text(
      text = if (cardFlipped) "Details & lock" else "Card digits",
      fontSize = 26.sp,
      fontWeight = FontWeight.SemiBold,
      letterSpacing = (-0.4).sp,
      color = Color(0xFF141416),
      modifier = Modifier.fillMaxWidth(),
    )

    FlippableCard(
      card = previewCard,
      isFlipped = cardFlipped,
      numberRevealed = true,
      copiedField = null,
      showCardActions = false,
      onToggleFlip = onToggleCardFlip,
      onToggleReveal = {},
      onCopyNumber = {},
      onEdit = onToggleCardFlip,
      modifier = Modifier.width(276.dp),
    )

    AnimatedContent(
      targetState = cardFlipped,
      transitionSpec = { fadeIn(tween(220)) togetherWith fadeOut(tween(180)) },
      label = "onboarding_numbers_side",
    ) { showingBack ->
      if (!showingBack) {
        Column(
          modifier = Modifier.fillMaxWidth(),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          val colors = DeckPalette.colors
          Column(
            modifier =
              Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(colors.surface)
                .border(1.dp, colors.borderSubtle, RoundedCornerShape(16.dp))
                .padding(horizontal = 16.dp),
          ) {
            CleanRowInput(
              label = "Card number",
              value = rawDigits,
              onValueChange = onDigitsChange,
              placeholder = "Full 16 digits or last 4",
              fieldDescription = "Onboarding card number",
              textStyle =
                TextStyle(
                  color = colors.textPrimary,
                  fontSize = 16.sp,
                  fontWeight = FontWeight.Medium,
                  letterSpacing = 0.4.sp,
                  fontFeatureSettings = "tnum",
                ),
              keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Next),
              keyboardActions =
                KeyboardActions(
                  onNext = {
                    if (rawDigits.length == 4 || rawDigits.length in 13..16) {
                      onToggleCardFlip()
                    } else {
                      onInvalidFront("Enter 4 or 13–16 digits")
                    }
                  },
                ),
              visualTransformation =
                remember(activeNetwork, rawDigits.length) {
                  cardNumberVisualTransformation(activeNetwork, rawDigits.length)
                },
            )
          }

          Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            val targetLen = if (activeNetwork == CardNetwork.AMEX) 15 else 16
            val thresholds = listOf(4, 8, 12, targetLen)
            thresholds.forEach { threshold ->
              val filled = rawDigits.length >= threshold
              val barColor by
                animateColorAsState(
                  targetValue = if (filled) colors.primaryAction else colors.hairline,
                  animationSpec = tween(180),
                  label = "digit_group_bar",
                )
              Box(
                modifier =
                  Modifier
                    .weight(1f)
                    .height(4.dp)
                    .clip(CircleShape)
                    .background(barColor),
              )
            }
          }

          Text(
            text = "16 digits automatically flips the card",
            color = colors.textSecondary,
            fontSize = 12.sp,
            modifier = Modifier.padding(horizontal = 4.dp),
          )
        }
      } else {
        val colors = DeckPalette.colors
        Column(
          modifier = Modifier.fillMaxWidth(),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Column(
            modifier =
              Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(colors.surface)
                .border(1.dp, colors.borderSubtle, RoundedCornerShape(16.dp))
                .padding(horizontal = 16.dp),
          ) {
            var expiryFocused by remember { mutableStateOf(false) }
            val expiryErr = expiryFieldError(expiryDigits, expiryFocused)
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              CleanRowInput(
                label = "Expiry",
                value = expiryDigits,
                onValueChange = { next ->
                  val clean = next.filter(Char::isDigit).take(4)
                  val prevLen = expiryDigits.length
                  onExpiryChange(clean)
                  if (prevLen < 4 && clean.length == 4) {
                    if (cvv.length < targetCvvLen) {
                      runCatching { cvvFocus.requestFocus() }
                    } else {
                      focusManager.clearFocus(force = true)
                      keyboardController?.hide()
                    }
                  }
                },
                placeholder = "MM/YY",
                fieldDescription = "Onboarding expiry",
                errorMessage = expiryErr,
                onFocusChange = { expiryFocused = it },
                textStyle =
                  TextStyle(
                    color = colors.textPrimary,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Medium,
                    fontFeatureSettings = "tnum",
                  ),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Next),
                keyboardActions =
                  KeyboardActions(
                    onNext = {
                      if (cvv.length < targetCvvLen) {
                        runCatching { cvvFocus.requestFocus() }
                      } else {
                        focusManager.clearFocus(force = true)
                        keyboardController?.hide()
                      }
                    },
                  ),
                visualTransformation = remember { expiryVisualTransformation() },
                modifier = Modifier.weight(1f).focusRequester(expiryFocus),
              )

              Box(modifier = Modifier.width(1.dp).height(44.dp).background(colors.hairline))

              CleanRowInput(
                label = "CVV",
                value = cvv,
                onValueChange = { next ->
                  val prevLen = cvv.length
                  onCvvChange(next)
                  val cleanLen = next.filter(Char::isDigit).take(4).length
                  if (prevLen < targetCvvLen && cleanLen == targetCvvLen) {
                    focusManager.clearFocus(force = true)
                    keyboardController?.hide()
                  }
                },
                placeholder = "Optional",
                fieldDescription = "Onboarding CVV",
                textStyle =
                  TextStyle(
                    color = colors.textPrimary,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Medium,
                    fontFeatureSettings = "tnum",
                  ),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
                keyboardActions =
                  KeyboardActions(
                    onDone = {
                      focusManager.clearFocus(force = true)
                      keyboardController?.hide()
                    },
                  ),
                modifier = Modifier.weight(1f).padding(start = 16.dp).focusRequester(cvvFocus),
              )
            }

            SheetDivider()

            BestForPickerRow(
              value = note,
              onValueChange = onNoteChange,
              fieldDescription = "Onboarding best for note",
            )

            if (kind == CardKind.DEBIT) {
              SheetDivider()

              Row(
                modifier = Modifier.fillMaxWidth().padding(top = 10.dp, bottom = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                Icon(
                  imageVector = DeckIcons.Lock,
                  contentDescription = null,
                  tint = colors.textSecondary,
                  modifier = Modifier.size(13.dp),
                )
                Text(
                  text = "Bank account · Locked with fingerprint",
                  color = colors.textSecondary,
                  fontSize = 12.sp,
                  fontWeight = FontWeight.Medium,
                )
              }

              CleanRowInput(
                label = "Account number (optional)",
                value = accountDigits,
                onValueChange = onAccountChange,
                placeholder = "e.g. 100482917364",
                fieldDescription = "Onboarding account number",
                textStyle =
                  TextStyle(
                    color = colors.textPrimary,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Medium,
                    fontFeatureSettings = "tnum",
                  ),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Next),
              )

              SheetDivider()

              CleanRowInput(
                label = "IFSC code (optional)",
                value = ifscCode,
                onValueChange = onIfscChange,
                placeholder = "e.g. IDFB0020101",
                fieldDescription = "Onboarding IFSC code",
                textStyle =
                  TextStyle(
                    color = colors.textPrimary,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Medium,
                    letterSpacing = 0.6.sp,
                  ),
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters, imeAction = ImeAction.Done),
                keyboardActions =
                  KeyboardActions(
                    onDone = {
                      focusManager.clearFocus(force = true)
                      keyboardController?.hide()
                    },
                  ),
              )
            }
          }

          if (biometricAvailable) {
            Row(
              modifier =
                Modifier
                  .fillMaxWidth()
                  .clip(RoundedCornerShape(16.dp))
                  .background(colors.surface)
                  .border(1.dp, colors.borderSubtle, RoundedCornerShape(16.dp))
                  .clickable { onToggleBiometricLock(!enableBiometricLock) }
                  .padding(horizontal = 16.dp, vertical = 10.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
              Icon(
                imageVector = DeckIcons.ShieldCheck,
                contentDescription = null,
                tint = colors.textPrimary,
                modifier = Modifier.size(16.dp),
              )
              Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
              ) {
                Text(
                  text = "Lock app with fingerprint",
                  color = colors.textPrimary,
                  fontSize = 14.sp,
                  fontWeight = FontWeight.Medium,
                )
                Text(
                  text = "Require phone unlock on open",
                  color = colors.textSecondary,
                  fontSize = 12.sp,
                )
              }
              Switch(
                checked = enableBiometricLock,
                onCheckedChange = onToggleBiometricLock,
                colors =
                  SwitchDefaults.colors(
                    checkedThumbColor = Color.White,
                    checkedTrackColor = colors.coral,
                    uncheckedThumbColor = Color.White,
                    uncheckedTrackColor = colors.hairline,
                  ),
              )
            }
          }

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Box(
              modifier =
                Modifier
                  .height(34.dp)
                  .clip(CircleShape)
                  .background(if (pinned) colors.primaryAction else colors.surface.copy(alpha = 0.92f))
                  .border(1.dp, colors.borderSubtle, CircleShape)
                  .clickable(onClick = onTogglePin)
                  .padding(horizontal = 14.dp),
              contentAlignment = Alignment.Center,
            ) {
              Text(
                text = "Favorite",
                color = if (pinned) colors.onPrimaryAction else colors.textSecondary,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
              )
            }

            TextButton(onClick = onToggleCardFlip) {
              Text(
                text = "Edit digits",
                color = colors.textSecondary,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
              )
            }
          }
        }
      }
    }

    if (stepError != null) {
      Text(
        text = stepError,
        color = DeckPalette.colors.negative,
        fontSize = 13.sp,
        fontWeight = FontWeight.Medium,
        modifier = Modifier.fillMaxWidth(),
      )
    }
  }
}

@Composable
private fun VaultDealOverlay(card: CardItem) {
  val colors = DeckPalette.colors
  val canvasMiddle =
    if (colors.isDark) colors.background
    else Color(0xFFE2E2E5)
  Box(
    modifier =
      Modifier
        .fillMaxSize()
        .background(
          Brush.linearGradient(
            colors = listOf(colors.background, canvasMiddle, colors.backgroundBottom),
          ),
        )
        .padding(28.dp),
    contentAlignment = Alignment.Center,
  ) {
    Column(
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
      FlippableCard(
        card = card,
        isFlipped = false,
        numberRevealed = false,
        copiedField = null,
        onToggleFlip = {},
        onToggleReveal = {},
        onCopyNumber = {},
        onEdit = {},
        modifier = Modifier.width(284.dp),
      )

      Row(
        modifier =
          Modifier
            .clip(CircleShape)
            .background(colors.primaryAction)
            .padding(horizontal = 16.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Icon(
          imageVector = DeckIcons.ShieldCheck,
          contentDescription = null,
          tint = colors.onPrimaryAction,
          modifier = Modifier.size(16.dp),
        )
        Text(
          text = "Saved · ${card.nickname}",
          color = colors.onPrimaryAction,
          fontSize = 13.sp,
          fontWeight = FontWeight.SemiBold,
        )
      }
    }
  }
}
