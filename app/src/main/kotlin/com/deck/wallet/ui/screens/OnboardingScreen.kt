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
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.deck.wallet.R
import com.deck.wallet.data.DeckBackupHelper
import com.deck.wallet.model.CardFinish
import com.deck.wallet.model.CardFormatter
import com.deck.wallet.model.CardItem
import com.deck.wallet.model.CardKind
import com.deck.wallet.model.CardNetwork
import com.deck.wallet.model.ScannedCardDraft
import com.deck.wallet.ui.components.CardScanCapturePanel
import com.deck.wallet.ui.components.CarrierSelectorRow
import com.deck.wallet.ui.components.BestForPickerRow
import com.deck.wallet.ui.components.CleanRowInput
import com.deck.wallet.ui.components.EmvChip
import com.deck.wallet.ui.components.FinishSwatchDot
import com.deck.wallet.ui.components.FinishSwatchRail
import com.deck.wallet.ui.components.FlippableCard
import com.deck.wallet.ui.components.SheetDivider
import com.deck.wallet.ui.components.cardNumberVisualTransformation
import com.deck.wallet.ui.components.expiryVisualTransformation
import com.deck.wallet.ui.theme.DeckIcons
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class OnboardingStep {
  WELCOME,
  CAPTURE_METHOD,
  CARD_IDENTITY,
  CARD_NUMBERS,
}

private enum class CaptureSubMode {
  MENU,
  SCAN,
}

private data class StorySlide(
  val title: String,
  val subtitle: String,
)

private val STORY_SLIDES =
  listOf(
    StorySlide(
      title = "Every card.\nOne stack.",
      subtitle = "Credit and debit, organized cleanly offline.",
    ),
    StorySlide(
      title = "Float over\ncheckout.",
      subtitle = "Keep your card on top while you type.",
    ),
    StorySlide(
      title = "Locked on\nyour phone.",
      subtitle = "Encrypted locally. Zero cloud sync.",
    ),
  )

/**
 * Cash App / Revolut-inspired minimal storytelling onboarding (3 illustrated slides)
 * flowing directly into guided first-card creation.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun OnboardingExperience(
  hasCompletedOnboardingBefore: Boolean,
  onSaveFirstCard: (CardItem) -> Unit,
  onImportBackupCards: (List<CardItem>) -> Unit,
  onOpenSettings: () -> Unit,
  modifier: Modifier = Modifier,
  onLaunchFullScreenScanner: (((ScannedCardDraft) -> Unit, () -> Unit) -> Unit)? = null,
  initialStep: OnboardingStep =
    if (hasCompletedOnboardingBefore) OnboardingStep.CAPTURE_METHOD else OnboardingStep.WELCOME,
  initialSlideIndex: Int = 0,
) {
  val context = LocalContext.current
  val haptics = LocalHapticFeedback.current
  val scope = rememberCoroutineScope()

  var currentStep by remember { mutableStateOf(initialStep) }
  var captureSubMode by remember { mutableStateOf(CaptureSubMode.MENU) }
  var cameFromCapture by remember { mutableStateOf(false) }
  var isDealingCelebration by remember { mutableStateOf(false) }

  // First-card builder state
  var nickname by remember { mutableStateOf("") }
  var holderName by remember { mutableStateOf("") }
  var rawDigits by remember { mutableStateOf("") }
  var expiryDigits by remember { mutableStateOf("") }
  var cvv by remember { mutableStateOf("") }
  var note by remember { mutableStateOf("") }
  var kind by remember { mutableStateOf(CardKind.CREDIT) }
  var finishId by remember { mutableStateOf(CardFinish.NAVY_PRISM.id) }
  var chosenNetwork by remember { mutableStateOf(CardNetwork.OTHER) }
  var networkManuallyChosen by remember { mutableStateOf(false) }
  var pinned by remember { mutableStateOf(true) }
  var cardFlipped by remember { mutableStateOf(false) }
  var stepError by remember { mutableStateOf<String?>(null) }

  // Encrypted .deck backup restore
  var pendingImportUri by remember { mutableStateOf<Uri?>(null) }
  var passphraseInput by remember { mutableStateOf("") }
  var backupError by remember { mutableStateOf<String?>(null) }

  val importLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
      if (uri != null) {
        passphraseInput = ""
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

  val effectivePreviewName =
    nickname.ifBlank {
      if (cameFromCapture && activeNetwork != CardNetwork.OTHER) "${activeNetwork.label} ${kind.label}"
      else "My card"
    }

  val craftPreviewCard =
    CardItem(
      id = "onboarding-draft",
      nickname = effectivePreviewName,
      issuer = effectivePreviewName,
      kind = kind,
      network = activeNetwork,
      number = rawDigits,
      holderName = holderName.ifBlank { "Cardholder" },
      expiry = formattedExpiry,
      cvv = cvv,
      finishId = finishId,
      note = note.trim(),
      pinned = pinned,
    )

  fun applyCapturedDraft(draft: ScannedCardDraft) {
    val cleanNumber = draft.number.filter(Char::isDigit).take(16)
    if (cleanNumber.isNotEmpty()) {
      rawDigits = cleanNumber
      if (!networkManuallyChosen) {
        val detected = CardFormatter.detectNetwork(cleanNumber)
        if (detected != CardNetwork.OTHER) chosenNetwork = detected
      }
    }
    val cleanExpiry = draft.expiry.filter(Char::isDigit).take(4)
    if (cleanExpiry.isNotEmpty()) expiryDigits = cleanExpiry
    val cleanCvv = draft.cvv.filter(Char::isDigit).take(4)
    if (cleanCvv.isNotEmpty()) cvv = cleanCvv
    if (draft.finishId != null) finishId = draft.finishId

    cameFromCapture = true
    captureSubMode = CaptureSubMode.MENU
    stepError = null
    cardFlipped = false
    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
    currentStep = OnboardingStep.CARD_IDENTITY
  }

  fun navigateBack(): Boolean {
    stepError = null
    if (isDealingCelebration) return true
    if (currentStep == OnboardingStep.CAPTURE_METHOD && captureSubMode != CaptureSubMode.MENU) {
      captureSubMode = CaptureSubMode.MENU
      return true
    }
    return when (currentStep) {
      OnboardingStep.WELCOME -> false
      OnboardingStep.CAPTURE_METHOD -> {
        currentStep = OnboardingStep.WELCOME
        true
      }
      OnboardingStep.CARD_IDENTITY -> {
        currentStep = OnboardingStep.CAPTURE_METHOD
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
    val cleanHolder = holderName.trim()
    val expiryToSave = if (expiryDigits.isEmpty()) "" else formattedExpiry

    when {
      rawDigits.length != 4 && rawDigits.length !in 13..16 -> {
        cardFlipped = false
        stepError = "Enter 4 or 13–16 digits."
        return
      }
      !CardFormatter.isValidExpiry(expiryToSave) -> {
        cardFlipped = true
        stepError = "Use MM/YY format."
        return
      }
      cvv.isNotEmpty() && cvv.length !in 3..4 -> {
        cardFlipped = true
        stepError = "CVV must be 3 or 4 digits."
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
        holderName = cleanHolder,
        expiry = expiryToSave,
        cvv = cvv,
        finishId = finishId,
        note = note.trim(),
        pinned = pinned,
        updatedAt = System.currentTimeMillis(),
      )

    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
    isDealingCelebration = true
    scope.launch {
      delay(780)
      onSaveFirstCard(builtCard)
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
        Spacer(Modifier.height(10.dp))

      OnboardingTopBar(
        step = currentStep,
        captureSubMode = captureSubMode,
        onBack = { navigateBack() },
        onSkipToAdd = {
          captureSubMode = CaptureSubMode.MENU
          currentStep = OnboardingStep.CAPTURE_METHOD
        },
        onOpenSettings = onOpenSettings,
      )

      AnimatedContent(
        targetState = currentStep,
        transitionSpec = {
          val forward = targetState.ordinal >= initialState.ordinal
          (slideInHorizontally(tween(250)) { if (forward) it / 4 else -it / 4 } + fadeIn(tween(220))) togetherWith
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
                captureSubMode = CaptureSubMode.MENU
                currentStep = OnboardingStep.CAPTURE_METHOD
              },
              onRestoreBackup = {
                backupError = null
                importLauncher.launch(arrayOf("*/*"))
              },
              backupError = backupError,
            )

          OnboardingStep.CAPTURE_METHOD ->
            CaptureMethodStage(
              subMode = captureSubMode,
              onSelectSubMode = { next ->
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                if (next == CaptureSubMode.SCAN && onLaunchFullScreenScanner != null) {
                  onLaunchFullScreenScanner(
                    { draft -> applyCapturedDraft(draft) },
                    {
                      cameFromCapture = false
                      stepError = null
                      currentStep = OnboardingStep.CARD_IDENTITY
                    },
                  )
                } else {
                  captureSubMode = next
                }
              },
              onSelectManual = {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                cameFromCapture = false
                stepError = null
                currentStep = OnboardingStep.CARD_IDENTITY
              },
              onDraftCaptured = { draft -> applyCapturedDraft(draft) },
              onRestoreBackup = {
                backupError = null
                importLauncher.launch(arrayOf("*/*"))
              },
            )

          OnboardingStep.CARD_IDENTITY ->
            CardIdentityStage(
              previewCard = craftPreviewCard,
              selectedFinish = selectedFinish,
              cameFromCapture = cameFromCapture,
              kind = kind,
              activeNetwork = activeNetwork,
              nickname = nickname,
              holderName = holderName,
              stepError = stepError,
              onSelectFinish = { id ->
                finishId = id
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
              },
              onSelectKind = { next ->
                kind = next
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
              },
              onSelectNetwork = { net ->
                chosenNetwork = net
                networkManuallyChosen = true
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
              },
              onNicknameChange = {
                nickname = it.take(38)
                stepError = null
              },
              onHolderChange = {
                holderName = it.take(42)
                stepError = null
              },
              onContinue = {
                val cleanName =
                  nickname.trim().ifBlank {
                    if (cameFromCapture && activeNetwork != CardNetwork.OTHER) {
                      "${activeNetwork.label} ${kind.label}".also { nickname = it }
                    } else ""
                  }
                when {
                  cleanName.isEmpty() -> stepError = "Enter a card name."
                  else -> {
                    stepError = null
                    cardFlipped = rawDigits.length >= 13
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    currentStep = OnboardingStep.CARD_NUMBERS
                  }
                }
              },
            )

          OnboardingStep.CARD_NUMBERS ->
            CardNumbersStage(
              previewCard = craftPreviewCard,
              cardFlipped = cardFlipped,
              rawDigits = rawDigits,
              activeNetwork = activeNetwork,
              expiryDigits = expiryDigits,
              cvv = cvv,
              note = note,
              pinned = pinned,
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
              onNoteChange = { note = it.take(36) },
              onTogglePin = {
                pinned = !pinned
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
              },
              onSealIntoDeck = { triggerSealAndSave() },
              onInvalidFront = { msg -> stepError = msg },
            )
        }
      }
      }

      if (currentStep == OnboardingStep.CARD_IDENTITY || currentStep == OnboardingStep.CARD_NUMBERS) {
        Box(
          modifier =
            Modifier
              .fillMaxWidth()
              .padding(horizontal = 24.dp)
              .padding(top = 8.dp, bottom = 16.dp),
        ) {
          if (currentStep == OnboardingStep.CARD_IDENTITY) {
            Button(
              onClick = {
                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                stepError = null
                currentStep = OnboardingStep.CARD_NUMBERS
              },
              shape = CircleShape,
              colors =
                ButtonDefaults.buttonColors(
                  containerColor = Color(0xFF171718),
                  contentColor = Color.White,
                ),
              modifier = Modifier.fillMaxWidth().height(54.dp),
            ) {
              Text("Continue", fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
              Spacer(Modifier.width(8.dp))
              Icon(DeckIcons.ArrowRight, contentDescription = null, modifier = Modifier.size(17.dp))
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
                    stepError = "Enter 4 or 13–16 digits."
                  }
                } else {
                  triggerSealAndSave()
                }
              },
              shape = CircleShape,
              colors =
                ButtonDefaults.buttonColors(
                  containerColor = Color(0xFF171718),
                  contentColor = Color.White,
                ),
              modifier = Modifier.fillMaxWidth().height(54.dp),
            ) {
              if (cardFlipped) {
                Icon(DeckIcons.ShieldCheck, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Save card", fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
              } else {
                Text("Continue", fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.width(8.dp))
                Icon(DeckIcons.ArrowRight, contentDescription = null, modifier = Modifier.size(17.dp))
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
    AlertDialog(
      onDismissRequest = { pendingImportUri = null },
      containerColor = Color.White,
      title = { Text("Restore .deck backup") },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Text("Enter your backup passphrase.")
          OutlinedTextField(
            value = passphraseInput,
            onValueChange = { passphraseInput = it },
            singleLine = true,
            visualTransformation = PasswordVisualTransformation(),
            placeholder = { Text("Passphrase") },
          )
        }
      },
      confirmButton = {
        TextButton(
          enabled = passphraseInput.isNotBlank(),
          onClick = {
            val uri = pendingImportUri ?: return@TextButton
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
        ) {
          Text("Restore", color = Color(0xFF101012), fontWeight = FontWeight.SemiBold)
        }
      },
      dismissButton = {
        TextButton(onClick = { pendingImportUri = null }) {
          Text("Cancel", color = Color(0xFF545455))
        }
      },
    )
  }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun OnboardingTopBar(
  step: OnboardingStep,
  captureSubMode: CaptureSubMode,
  onBack: () -> Unit,
  onSkipToAdd: () -> Unit,
  onOpenSettings: () -> Unit,
) {
  if (step == OnboardingStep.WELCOME) {
    Row(
      modifier = Modifier.fillMaxWidth().height(52.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Box(
        modifier =
          Modifier
            .size(38.dp)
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
          painter = painterResource(id = R.drawable.deck_flame),
          contentDescription = "Deck",
          contentScale = ContentScale.Fit,
          modifier = Modifier.size(34.dp),
        )
      }

      Text(
        text = "Skip",
        color = Color(0xFF5D5752),
        fontSize = 14.sp,
        fontWeight = FontWeight.Medium,
        modifier =
          Modifier
            .clip(CircleShape)
            .clickable(onClick = onSkipToAdd)
            .padding(horizontal = 12.dp, vertical = 8.dp),
      )
    }
    return
  }

  val activeIdx =
    when (step) {
      OnboardingStep.CAPTURE_METHOD -> 0
      OnboardingStep.CARD_IDENTITY -> 1
      OnboardingStep.CARD_NUMBERS -> 2
      OnboardingStep.WELCOME -> 0
    }

  Row(
    modifier = Modifier.fillMaxWidth().height(52.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.SpaceBetween,
  ) {
    Box(
      modifier =
        Modifier
          .size(38.dp)
          .clip(CircleShape)
          .background(Color.White.copy(alpha = 0.9f))
          .border(1.dp, Color(0x12000000), CircleShape)
          .clickable(onClick = onBack),
      contentAlignment = Alignment.Center,
    ) {
      Icon(
        imageVector = DeckIcons.ArrowLeft,
        contentDescription = "Back",
        tint = Color(0xFF171718),
        modifier = Modifier.size(17.dp),
      )
    }

    Row(
      horizontalArrangement = Arrangement.spacedBy(6.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      repeat(3) { idx ->
        val active = idx == activeIdx
        val done = idx < activeIdx
        val width by
          animateDpAsState(
            targetValue = if (active) 32.dp else 16.dp,
            animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
            label = "step_pill_w",
          )
        val color by
          animateColorAsState(
            targetValue = if (active || done) Color(0xFF171718) else Color(0xFFC8C8CE),
            animationSpec = tween(220),
            label = "step_pill_color",
          )
        Box(
          modifier =
            Modifier
              .width(width)
              .height(5.dp)
              .clip(CircleShape)
              .background(color),
        )
      }
    }

    if (step == OnboardingStep.CAPTURE_METHOD && captureSubMode == CaptureSubMode.MENU) {
      Box(
        modifier =
          Modifier
            .size(38.dp)
            .clip(CircleShape)
            .background(Color.White.copy(alpha = 0.9f))
            .border(1.dp, Color(0x12000000), CircleShape)
            .clickable(onClick = onOpenSettings),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = DeckIcons.SettingsSliders,
          contentDescription = "Open settings",
          tint = Color(0xFF171718),
          modifier = Modifier.size(16.dp),
        )
      }
    } else {
      Spacer(Modifier.size(38.dp))
    }
  }
}

@Composable
private fun StoryOnboardingStage(
  initialSlideIndex: Int,
  onGetStarted: () -> Unit,
  onRestoreBackup: () -> Unit,
  backupError: String?,
) {
  val pagerState = rememberPagerState(initialPage = initialSlideIndex, pageCount = { STORY_SLIDES.size })
  val scope = rememberCoroutineScope()
  val haptics = LocalHapticFeedback.current
  val currentSlide = STORY_SLIDES[pagerState.currentPage]

  Column(
    modifier = Modifier.fillMaxWidth(),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    HorizontalPager(
      state = pagerState,
      modifier = Modifier.fillMaxWidth().height(340.dp),
    ) { page ->
      Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center,
      ) {
        when (page) {
          0 -> OnboardingStackIllustration()
          1 -> OnboardingPipIllustration()
          else -> OnboardingVaultIllustration()
        }
      }
    }

    Spacer(Modifier.height(10.dp))

    // Minimalist dot indicator (Cash App / Revolut rhythm)
    Row(
      horizontalArrangement = Arrangement.spacedBy(8.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      repeat(STORY_SLIDES.size) { idx ->
        val selected = idx == pagerState.currentPage
        val w by
          animateDpAsState(
            targetValue = if (selected) 24.dp else 7.dp,
            animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
            label = "story_dot_w",
          )
        val dotColor by
          animateColorAsState(
            targetValue = if (selected) Color(0xFF171718) else Color(0xFFC5C5CB),
            animationSpec = tween(200),
            label = "story_dot_c",
          )
        Box(
          modifier =
            Modifier
              .width(w)
              .height(7.dp)
              .clip(CircleShape)
              .background(dotColor)
              .clickable {
                scope.launch { pagerState.animateScrollToPage(idx) }
              },
        )
      }
    }

    Spacer(Modifier.height(26.dp))

    AnimatedContent(
      targetState = currentSlide,
      transitionSpec = { fadeIn(tween(220)) togetherWith fadeOut(tween(150)) },
      label = "story_copy",
    ) { slide ->
      Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Text(
          text = slide.title,
          fontSize = 34.sp,
          lineHeight = 38.sp,
          fontWeight = FontWeight.SemiBold,
          letterSpacing = (-0.5).sp,
          color = Color(0xFF141416),
          textAlign = TextAlign.Center,
        )
        Text(
          text = slide.subtitle,
          fontSize = 15.sp,
          lineHeight = 22.sp,
          color = Color(0xFF625B55),
          textAlign = TextAlign.Center,
        )
      }
    }

    Spacer(Modifier.height(34.dp))

    val isLastSlide = pagerState.currentPage == STORY_SLIDES.lastIndex
    Button(
      onClick = {
        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        if (!isLastSlide) {
          scope.launch { pagerState.animateScrollToPage(pagerState.currentPage + 1) }
        } else {
          onGetStarted()
        }
      },
      shape = CircleShape,
      colors =
        ButtonDefaults.buttonColors(
          containerColor = Color(0xFF171718),
          contentColor = Color.White,
        ),
      modifier = Modifier.fillMaxWidth().height(54.dp),
    ) {
      Text(
        text = if (isLastSlide) "Add your first card" else "Next",
        fontSize = 15.sp,
        fontWeight = FontWeight.SemiBold,
      )
      Spacer(Modifier.width(8.dp))
      Icon(
        imageVector = DeckIcons.ArrowRight,
        contentDescription = null,
        modifier = Modifier.size(17.dp),
      )
    }

    Spacer(Modifier.height(10.dp))

    TextButton(onClick = onRestoreBackup) {
      Text(
        text = "Restore .deck backup",
        color = Color(0xFF545458),
        fontSize = 13.sp,
        fontWeight = FontWeight.Medium,
      )
    }

    if (backupError != null) {
      Text(
        text = backupError,
        color = Color(0xFFA42C3C),
        fontSize = 12.sp,
        fontWeight = FontWeight.Medium,
        textAlign = TextAlign.Center,
      )
    }
  }
}

@Composable
private fun OnboardingStackIllustration() {
  Box(
    modifier = Modifier.size(296.dp),
    contentAlignment = Alignment.Center,
  ) {
    // Soft backdrop disc
    Box(
      modifier =
        Modifier
          .size(236.dp)
          .clip(CircleShape)
          .background(Color.White.copy(alpha = 0.56f))
          .border(1.dp, Color(0x0F000000), CircleShape),
    )

    // Left-back Coral Dusk card
    Box(
      modifier =
        Modifier
          .width(196.dp)
          .aspectRatio(1.6f)
          .offset(x = (-22).dp, y = (-26).dp)
          .graphicsLayer { rotationZ = -14f }
          .shadow(12.dp, RoundedCornerShape(16.dp), ambientColor = Color(0x28000000))
          .clip(RoundedCornerShape(16.dp))
          .background(
            Brush.linearGradient(listOf(Color(0xFFE05724), Color(0xFFB83E4C), Color(0xFF283593))),
          ),
    )

    // Right-back Platinum Sandstone card
    Box(
      modifier =
        Modifier
          .width(196.dp)
          .aspectRatio(1.6f)
          .offset(x = 24.dp, y = (-12).dp)
          .graphicsLayer { rotationZ = 12f }
          .shadow(12.dp, RoundedCornerShape(16.dp), ambientColor = Color(0x24000000))
          .clip(RoundedCornerShape(16.dp))
          .background(
            Brush.linearGradient(listOf(Color(0xFFF3EFE8), Color(0xFFD8D0C1))),
          ),
    )

    // Center hero Obsidian card
    Box(
      modifier =
        Modifier
          .width(214.dp)
          .aspectRatio(1.6f)
          .offset(y = 18.dp)
          .graphicsLayer { rotationZ = -2f }
          .shadow(22.dp, RoundedCornerShape(16.dp), ambientColor = Color(0x45000000))
          .clip(RoundedCornerShape(16.dp))
          .background(
            Brush.linearGradient(listOf(Color(0xFF2C2A29), Color(0xFF151414), Color(0xFF0A0A0B))),
          )
          .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(16.dp))
          .padding(16.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth().align(Alignment.TopStart),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text("Deck", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
        Text("•••• 6995", color = Color.White.copy(alpha = 0.85f), fontSize = 12.sp, fontFamily = FontFamily.Monospace)
      }

      Row(
        modifier = Modifier.align(Alignment.CenterStart),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        EmvChip(gold = true, width = 28.dp, height = 20.dp)
        Icon(
          imageVector = DeckIcons.Contactless,
          contentDescription = null,
          tint = Color.White.copy(alpha = 0.8f),
          modifier = Modifier.size(16.dp),
        )
      }

      Row(
        modifier = Modifier.fillMaxWidth().align(Alignment.BottomStart),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Bottom,
      ) {
        Text("CREDIT", color = Color.White.copy(alpha = 0.65f), fontSize = 9.sp, letterSpacing = 1.sp)
        Text("VISA", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
      }
    }
  }
}

@Composable
private fun OnboardingPipIllustration() {
  Box(
    modifier = Modifier.size(296.dp),
    contentAlignment = Alignment.Center,
  ) {
    // Soft backdrop circle
    Box(
      modifier =
        Modifier
          .size(236.dp)
          .clip(CircleShape)
          .background(Color.White.copy(alpha = 0.56f))
          .border(1.dp, Color(0x0F000000), CircleShape),
    )

    // Stylized Checkout phone mockup
    Column(
      modifier =
        Modifier
          .width(198.dp)
          .height(242.dp)
          .offset(x = (-18).dp, y = 8.dp)
          .shadow(16.dp, RoundedCornerShape(24.dp), ambientColor = Color(0x28000000))
          .clip(RoundedCornerShape(24.dp))
          .background(Color.White)
          .border(1.dp, Color(0x14000000), RoundedCornerShape(24.dp))
          .padding(16.dp),
      verticalArrangement = Arrangement.SpaceBetween,
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Box(
          modifier =
            Modifier
              .width(64.dp)
              .height(10.dp)
              .clip(CircleShape)
              .background(Color(0xFFE6E6EA)),
        )
        Box(
          modifier =
            Modifier
              .size(8.dp)
              .clip(CircleShape)
              .background(Color(0xFF1F6B3A)),
        )
      }

      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Box(
          modifier =
            Modifier
              .fillMaxWidth(0.75f)
              .height(10.dp)
              .clip(CircleShape)
              .background(Color(0xFFF1F1F4)),
        )
        Box(
          modifier =
            Modifier
              .fillMaxWidth()
              .clip(RoundedCornerShape(10.dp))
              .background(Color(0xFFF5F5F7))
              .border(1.2.dp, Color(0xFF171718), RoundedCornerShape(10.dp))
              .padding(horizontal = 10.dp, vertical = 9.dp),
        ) {
          Text(
            text = "4532  8910  |",
            color = Color(0xFF141416),
            fontSize = 11.sp,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.SemiBold,
          )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          Box(
            modifier =
              Modifier
                .weight(1f)
                .height(28.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(Color(0xFFF5F5F7)),
          )
          Box(
            modifier =
              Modifier
                .weight(1f)
                .height(28.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(Color(0xFFF5F5F7)),
          )
        }
      }

      Box(
        modifier =
          Modifier
            .fillMaxWidth()
            .height(32.dp)
            .clip(CircleShape)
            .background(Color(0xFF171718)),
      )
    }

    // Dashed connector arc from PiP card down to active checkout input
    Canvas(modifier = Modifier.fillMaxSize()) {
      drawArc(
        color = Color(0x45171718),
        startAngle = 290f,
        sweepAngle = 70f,
        useCenter = false,
        topLeft = Offset(size.width * 0.48f, size.height * 0.34f),
        size = androidx.compose.ui.geometry.Size(size.width * 0.34f, size.height * 0.28f),
        style = Stroke(width = 3f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f))),
      )
    }

    // Floating PiP mini card proud of top-right corner
    Column(
      modifier =
        Modifier
          .width(184.dp)
          .offset(x = 34.dp, y = (-42).dp)
          .shadow(18.dp, RoundedCornerShape(14.dp), ambientColor = Color(0x45000000))
          .clip(RoundedCornerShape(14.dp))
          .background(Brush.linearGradient(listOf(Color(0xFF173154), Color(0xFF0B192E))))
          .border(1.dp, Color.White.copy(alpha = 0.22f), RoundedCornerShape(14.dp))
          .padding(horizontal = 12.dp, vertical = 10.dp),
      verticalArrangement = Arrangement.spacedBy(5.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Text(
          text = "HDFC Infinia",
          color = Color.White.copy(alpha = 0.88f),
          fontSize = 10.sp,
          fontWeight = FontWeight.Medium,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Icon(
          imageVector = DeckIcons.PipWindow,
          contentDescription = null,
          tint = Color.White.copy(alpha = 0.72f),
          modifier = Modifier.size(12.dp),
        )
      }
      Text(
        text = "4532  8910  4421  6995",
        color = Color.White,
        fontSize = 11.sp,
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.SemiBold,
      )
      Text(
        text = "08/29  ·  CVV 418",
        color = Color.White.copy(alpha = 0.78f),
        fontSize = 9.sp,
        fontFamily = FontFamily.Monospace,
      )
    }
  }
}

@Composable
private fun OnboardingVaultIllustration() {
  Box(
    modifier = Modifier.size(296.dp),
    contentAlignment = Alignment.Center,
  ) {
    // Concentric subtle hardware rings
    Box(
      modifier =
        Modifier
          .size(242.dp)
          .clip(CircleShape)
          .border(1.dp, Color(0x12000000), CircleShape),
    )
    Box(
      modifier =
        Modifier
          .size(192.dp)
          .clip(CircleShape)
          .background(Color.White.copy(alpha = 0.62f))
          .border(1.dp, Color(0x10000000), CircleShape),
    )

    // Tilted card tucked securely behind shield
    Box(
      modifier =
        Modifier
          .width(188.dp)
          .aspectRatio(1.6f)
          .offset(x = (-10).dp, y = (-8).dp)
          .graphicsLayer { rotationZ = -9f }
          .shadow(14.dp, RoundedCornerShape(16.dp), ambientColor = Color(0x2E000000))
          .clip(RoundedCornerShape(16.dp))
          .background(Brush.linearGradient(listOf(Color(0xFF155743), Color(0xFF0A3327))))
          .padding(14.dp),
    ) {
      EmvChip(gold = true, width = 26.dp, height = 18.dp, modifier = Modifier.align(Alignment.CenterStart))
    }

    // Crisp foreground security shield badge
    Box(
      modifier =
        Modifier
          .size(84.dp)
          .offset(x = 34.dp, y = 32.dp)
          .shadow(18.dp, CircleShape, ambientColor = Color(0x30000000))
          .clip(CircleShape)
          .background(Color(0xFF171718))
          .border(2.dp, Color.White, CircleShape),
      contentAlignment = Alignment.Center,
    ) {
      Icon(
        imageVector = DeckIcons.ShieldCheck,
        contentDescription = null,
        tint = Color.White,
        modifier = Modifier.size(34.dp),
      )
    }
  }
}

@Composable
private fun CaptureMethodStage(
  subMode: CaptureSubMode,
  onSelectSubMode: (CaptureSubMode) -> Unit,
  onSelectManual: () -> Unit,
  onDraftCaptured: (ScannedCardDraft) -> Unit,
  onRestoreBackup: () -> Unit,
) {
  AnimatedContent(
    targetState = subMode,
    transitionSpec = { fadeIn(tween(220)) togetherWith fadeOut(tween(180)) },
    label = "onboarding_capture_submode",
  ) { mode ->
    when (mode) {
      CaptureSubMode.MENU ->
        Column(
          modifier = Modifier.fillMaxWidth(),
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
          Spacer(Modifier.height(14.dp))
          Text(
            text = "Add your first card",
            fontSize = 30.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = (-0.4).sp,
            color = Color(0xFF141416),
            modifier = Modifier.fillMaxWidth(),
          )

          Spacer(Modifier.height(6.dp))

          CaptureMethodTile(
            icon = DeckIcons.Edit,
            title = "Enter manually",
            badgeText = null,
            primaryHighlight = true,
            onClick = onSelectManual,
          )

          CaptureMethodTile(
            icon = DeckIcons.Camera,
            title = "Scan card",
            badgeText = null,
            primaryHighlight = false,
            onClick = { onSelectSubMode(CaptureSubMode.SCAN) },
          )

          Spacer(Modifier.height(8.dp))

          TextButton(onClick = onRestoreBackup) {
            Text(
              text = "Restore .deck backup",
              color = Color(0xFF545458),
              fontSize = 13.sp,
              fontWeight = FontWeight.Medium,
            )
          }
        }

      CaptureSubMode.SCAN ->
        Column(
          modifier = Modifier.fillMaxWidth(),
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          Text(
            text = "Scan card",
            fontSize = 26.sp,
            fontWeight = FontWeight.SemiBold,
            color = Color(0xFF141416),
          )
          Box(
            modifier =
              Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .background(Color.White)
                .border(1.dp, Color(0x10000000), RoundedCornerShape(24.dp))
                .padding(16.dp),
          ) {
            CardScanCapturePanel(
              onDraftCaptured = onDraftCaptured,
              onSwitchToManual = onSelectManual,
              manualLabel = "Enter manually",
            )
          }
        }
    }
  }
}

@Composable
private fun CaptureMethodTile(
  icon: ImageVector,
  title: String,
  badgeText: String?,
  primaryHighlight: Boolean,
  onClick: () -> Unit,
) {
  Row(
    modifier =
      Modifier
        .fillMaxWidth()
        .height(80.dp)
        .shadow(
          elevation = if (primaryHighlight) 8.dp else 2.dp,
          shape = RoundedCornerShape(22.dp),
          ambientColor = Color(0x16000000),
          spotColor = Color(0x16000000),
        )
        .clip(RoundedCornerShape(22.dp))
        .background(Color.White)
        .border(1.dp, if (primaryHighlight) Color(0x1E000000) else Color(0x0E000000), RoundedCornerShape(22.dp))
        .clickable(onClick = onClick)
        .padding(horizontal = 18.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    Box(
      modifier =
        Modifier
          .size(46.dp)
          .clip(RoundedCornerShape(14.dp))
          .background(if (primaryHighlight) Color(0xFF171718) else Color(0xFFF3F3F6)),
      contentAlignment = Alignment.Center,
    ) {
      Icon(
        imageVector = icon,
        contentDescription = null,
        tint = if (primaryHighlight) Color.White else Color(0xFF171718),
        modifier = Modifier.size(21.dp),
      )
    }

    Row(
      modifier = Modifier.weight(1f),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Text(
        text = title,
        color = Color(0xFF141416),
        fontSize = 16.sp,
        fontWeight = FontWeight.SemiBold,
      )
      if (badgeText != null) {
        Box(
          modifier =
            Modifier
              .clip(CircleShape)
              .background(Color(0xFFF1F1F4))
              .padding(horizontal = 8.dp, vertical = 3.dp),
        ) {
          Text(
            text = badgeText,
            color = Color(0xFF171718),
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
          )
        }
      }
    }

    Icon(
      imageVector = DeckIcons.ArrowRight,
      contentDescription = null,
      tint = Color(0xFF8A847E),
      modifier = Modifier.size(17.dp),
    )
  }
}

@Composable
private fun CardIdentityStage(
  previewCard: CardItem,
  selectedFinish: CardFinish,
  cameFromCapture: Boolean,
  kind: CardKind,
  activeNetwork: CardNetwork,
  nickname: String,
  holderName: String,
  stepError: String?,
  onSelectFinish: (String) -> Unit,
  onSelectKind: (CardKind) -> Unit,
  onSelectNetwork: (CardNetwork) -> Unit,
  onNicknameChange: (String) -> Unit,
  onHolderChange: (String) -> Unit,
  onContinue: () -> Unit,
) {
  val holderFocus = remember { FocusRequester() }

  Column(
    modifier = Modifier.fillMaxWidth(),
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    Text(
      text = if (cameFromCapture) "Confirm finish" else "Make it yours",
      fontSize = 28.sp,
      fontWeight = FontWeight.SemiBold,
      letterSpacing = (-0.4).sp,
      color = Color(0xFF141416),
      modifier = Modifier.fillMaxWidth(),
    )

    if (cameFromCapture) {
      Row(
        modifier =
          Modifier
            .clip(CircleShape)
            .background(Color.White.copy(alpha = 0.9f))
            .border(1.dp, Color(0x12000000), CircleShape)
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(7.dp),
      ) {
        FinishSwatchDot(finish = selectedFinish, sizeDp = 12)
        Text(
          text = "16 digits captured · ${selectedFinish.label}",
          color = Color(0xFF171718),
          fontSize = 12.sp,
          fontWeight = FontWeight.Medium,
        )
      }
    }

    FlippableCard(
      card = previewCard,
      isFlipped = false,
      numberRevealed = true,
      copiedField = null,
      onToggleFlip = {},
      onToggleReveal = {},
      onCopyNumber = {},
      onEdit = {},
      modifier = Modifier.width(276.dp),
    )

    Column(
      modifier = Modifier.fillMaxWidth(),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      FinishSwatchRail(
        selectedFinishId = selectedFinish.id,
        onSelectFinish = onSelectFinish,
      )
      Text(
        text = selectedFinish.label,
        color = Color(0xFF625B55),
        fontSize = 12.sp,
        fontWeight = FontWeight.Medium,
      )
    }

    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Row(
        modifier =
          Modifier
            .clip(CircleShape)
            .background(Color.White.copy(alpha = 0.88f))
            .border(1.dp, Color(0x10000000), CircleShape)
            .padding(3.dp),
      ) {
        CardKind.entries.forEach { option ->
          val selected = kind == option
          Box(
            modifier =
              Modifier
                .height(34.dp)
                .clip(CircleShape)
                .background(if (selected) Color(0xFF171718) else Color.Transparent)
                .clickable { onSelectKind(option) }
                .padding(horizontal = 18.dp),
            contentAlignment = Alignment.Center,
          ) {
            Text(
              text = option.label,
              color = if (selected) Color.White else Color(0xFF5D5752),
              fontSize = 13.sp,
              fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            )
          }
        }
      }
      Text(
        text = "Carrier",
        color = Color(0xFF625B55),
        fontSize = 12.sp,
        fontWeight = FontWeight.Medium,
      )
    }

    CarrierSelectorRow(
      selected = activeNetwork,
      onSelect = onSelectNetwork,
      unselectedBg = Color.White.copy(alpha = 0.9f),
    )

    Column(
      modifier =
        Modifier
          .fillMaxWidth()
          .clip(RoundedCornerShape(18.dp))
          .background(Color.White)
          .border(1.dp, Color(0x10000000), RoundedCornerShape(18.dp))
          .padding(horizontal = 16.dp),
    ) {
      CleanRowInput(
        label = "Card name",
        value = nickname,
        onValueChange = onNicknameChange,
        placeholder = "e.g. HDFC Infinia",
        fieldDescription = "Onboarding card name",
        textStyle = TextStyle(color = Color(0xFF101012), fontSize = 16.sp, fontWeight = FontWeight.SemiBold),
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words, imeAction = ImeAction.Next),
        keyboardActions = KeyboardActions(onNext = { onContinue() }),
      )
    }

    if (stepError != null) {
      Text(
        text = stepError,
        color = Color(0xFFA42C3C),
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
  expiryDigits: String,
  cvv: String,
  note: String,
  pinned: Boolean,
  stepError: String?,
  onToggleCardFlip: () -> Unit,
  onDigitsChange: (String) -> Unit,
  onExpiryChange: (String) -> Unit,
  onCvvChange: (String) -> Unit,
  onNoteChange: (String) -> Unit,
  onTogglePin: () -> Unit,
  onSealIntoDeck: () -> Unit,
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
      } else if (cvv.length < 3) {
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
      text = if (cardFlipped) "Expiry & CVV" else "Card digits",
      fontSize = 28.sp,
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
          Column(
            modifier =
              Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(Color.White)
                .border(1.dp, Color(0x10000000), RoundedCornerShape(18.dp))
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
                  color = Color(0xFF101012),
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
                      onInvalidFront("Enter 4 or 13–16 digits.")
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
                  targetValue = if (filled) Color(0xFF171718) else Color(0xFFD2D2D8),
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
        }
      } else {
        Column(
          modifier = Modifier.fillMaxWidth(),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Column(
            modifier =
              Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(Color.White)
                .border(1.dp, Color(0x10000000), RoundedCornerShape(18.dp))
                .padding(horizontal = 16.dp),
          ) {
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
                textStyle =
                  TextStyle(
                    color = Color(0xFF101012),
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

              Box(modifier = Modifier.width(1.dp).height(44.dp).background(Color(0xFFE3E3E6)))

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
                    color = Color(0xFF101012),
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
                  .background(if (pinned) Color(0xFF171718) else Color.White.copy(alpha = 0.9f))
                  .border(1.dp, Color(0x12000000), CircleShape)
                  .clickable(onClick = onTogglePin)
                  .padding(horizontal = 14.dp),
              contentAlignment = Alignment.Center,
            ) {
              Text(
                text = if (pinned) "Pinned first" else "Pin first",
                color = if (pinned) Color.White else Color(0xFF5D5752),
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
              )
            }

            TextButton(onClick = onToggleCardFlip) {
              Text(
                text = "Edit digits",
                color = Color(0xFF545458),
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
        color = Color(0xFFA42C3C),
        fontSize = 13.sp,
        fontWeight = FontWeight.Medium,
        modifier = Modifier.fillMaxWidth(),
      )
    }
  }
}

@Composable
private fun VaultDealOverlay(card: CardItem) {
  Box(
    modifier =
      Modifier
        .fillMaxSize()
        .background(
          Brush.linearGradient(
            colors = listOf(Color(0xFFEAEAEC), Color(0xFFE2E2E5), Color(0xFFDADADE)),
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
            .background(Color(0xFF171718))
            .padding(horizontal = 16.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Icon(
          imageVector = DeckIcons.ShieldCheck,
          contentDescription = null,
          tint = Color.White,
          modifier = Modifier.size(16.dp),
        )
        Text(
          text = "Saved · ${card.nickname}",
          color = Color.White,
          fontSize = 13.sp,
          fontWeight = FontWeight.SemiBold,
        )
      }
    }
  }
}
