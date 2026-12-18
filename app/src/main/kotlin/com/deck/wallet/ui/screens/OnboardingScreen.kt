package com.deck.wallet.ui.screens

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectDragGestures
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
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
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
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
import com.deck.wallet.ui.components.CleanRowInput
import com.deck.wallet.ui.components.FinishSwatchDot
import com.deck.wallet.ui.components.FinishSwatchRail
import com.deck.wallet.ui.components.FlippableCard
import com.deck.wallet.ui.components.SheetDivider
import com.deck.wallet.ui.components.cardNumberVisualTransformation
import com.deck.wallet.ui.components.expiryVisualTransformation
import com.deck.wallet.ui.theme.DeckIcons
import java.util.UUID
import kotlin.math.abs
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

private val HERO_SHOWCASE_CARD =
  CardItem(
    id = "onboarding-hero-preview",
    nickname = "Deck Vault",
    issuer = "Offline Card Stack",
    kind = CardKind.CREDIT,
    network = CardNetwork.VISA,
    number = "4532891044216995",
    holderName = "Pruthviraj Mane",
    expiry = "08/29",
    cvv = "418",
    finishId = CardFinish.OBSIDIAN.id,
    note = "Float over checkout in PiP",
  )

/**
 * Interactive 4-stage first-card onboarding journey with live 3D tilt/flip card preview,
 * miniature Picture-in-Picture checkout simulator, inline camera/NFC/step-by-step builder,
 * 16-digit 3D auto-flip, and vault-seal transition.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun OnboardingExperience(
  hasCompletedOnboardingBefore: Boolean,
  onSaveFirstCard: (CardItem) -> Unit,
  onImportBackupCards: (List<CardItem>) -> Unit,
  onOpenSettings: () -> Unit,
  modifier: Modifier = Modifier,
  initialStep: OnboardingStep =
    if (hasCompletedOnboardingBefore) OnboardingStep.CAPTURE_METHOD else OnboardingStep.WELCOME,
  initialPipDemoVisible: Boolean = false,
) {
  val context = LocalContext.current
  val haptics = LocalHapticFeedback.current
  val scope = rememberCoroutineScope()

  var currentStep by remember { mutableStateOf(initialStep) }
  var captureSubMode by remember { mutableStateOf(CaptureSubMode.MENU) }
  var cameFromCapture by remember { mutableStateOf(false) }
  var showPipDemo by remember { mutableStateOf(initialPipDemoVisible) }
  var heroFlipped by remember { mutableStateOf(false) }
  var isDealingCelebration by remember { mutableStateOf(false) }

  // Crafted first-card draft state carried smoothly across Steps 1 -> 2 -> 3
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

  // Encrypted .deck backup restore right from Stage 1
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
      else "My first card"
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
        stepError = "Enter 4 or 13–16 digits for the card number."
        return
      }
      cleanHolder.isEmpty() -> {
        currentStep = OnboardingStep.CARD_IDENTITY
        stepError = "Enter the cardholder name."
        return
      }
      !CardFormatter.isValidExpiry(expiryToSave) -> {
        cardFlipped = true
        stepError = "Use MM/YY format for expiry."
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
      delay(820)
      onSaveFirstCard(builtCard)
    }
  }

  Box(modifier = modifier.fillMaxSize()) {
    Column(
      modifier =
        Modifier
          .fillMaxSize()
          .verticalScroll(rememberScrollState())
          .padding(horizontal = 24.dp)
          .padding(bottom = 24.dp)
          .imePadding(),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      Spacer(Modifier.height(10.dp))

      OnboardingTopChrome(
        step = currentStep,
        captureSubMode = captureSubMode,
        onBack = { navigateBack() },
        onRevisitIntro = {
          captureSubMode = CaptureSubMode.MENU
          currentStep = OnboardingStep.WELCOME
        },
        onOpenSettings = onOpenSettings,
      )

      AnimatedContent(
        targetState = currentStep,
        transitionSpec = {
          val forward = targetState.ordinal >= initialState.ordinal
          (slideInHorizontally(tween(260)) { if (forward) it / 4 else -it / 4 } + fadeIn(tween(240))) togetherWith
            (slideOutHorizontally(tween(200)) { if (forward) -it / 5 else it / 5 } + fadeOut(tween(180)))
        },
        label = "onboarding_step_stage",
        modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
      ) { step ->
        when (step) {
          OnboardingStep.WELCOME ->
            WelcomeStage(
              showPipDemo = showPipDemo,
              heroFlipped = heroFlipped,
              onTogglePipDemo = {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                showPipDemo = !showPipDemo
              },
              onToggleHeroFlip = {
                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                showPipDemo = false
                heroFlipped = !heroFlipped
              },
              onStartAdding = {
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
                captureSubMode = next
              },
              onSelectManual = {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                cameFromCapture = false
                stepError = null
                currentStep = OnboardingStep.CARD_IDENTITY
              },
              onDraftCaptured = { draft -> applyCapturedDraft(draft) },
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
                  cleanName.isEmpty() -> {
                    stepError = "Give this card a name (for example, HDFC Infinia)."
                  }
                  holderName.trim().isEmpty() -> {
                    stepError = "Enter the cardholder name."
                  }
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

    AnimatedVisibility(
      visible = isDealingCelebration,
      enter = fadeIn(tween(220)) + scaleIn(tween(280), initialScale = 0.94f),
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
          Text("Enter the passphrase used when exporting this backup.")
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
private fun OnboardingTopChrome(
  step: OnboardingStep,
  captureSubMode: CaptureSubMode,
  onBack: () -> Unit,
  onRevisitIntro: () -> Unit,
  onOpenSettings: () -> Unit,
) {
  if (step == OnboardingStep.WELCOME) {
    Box(modifier = Modifier.fillMaxWidth().height(54.dp)) {
      Box(
        modifier =
          Modifier
            .align(Alignment.Center)
            .size(48.dp)
            .clip(CircleShape)
            .combinedClickable(
              interactionSource = remember { MutableInteractionSource() },
              indication = null,
              onClick = {},
              onLongClick = onOpenSettings,
            ),
        contentAlignment = Alignment.Center,
      ) {
        Image(
          painter = painterResource(id = R.drawable.deck_flame),
          contentDescription = "Deck mark",
          contentScale = ContentScale.Fit,
          modifier = Modifier.size(42.dp),
        )
      }

      Box(
        modifier =
          Modifier
            .align(Alignment.CenterEnd)
            .size(36.dp)
            .clip(CircleShape)
            .background(Color.White.copy(alpha = 0.86f))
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

  val stepLabel =
    when (step) {
      OnboardingStep.CAPTURE_METHOD ->
        when (captureSubMode) {
          CaptureSubMode.MENU -> "Step 1 of 3"
          CaptureSubMode.SCAN -> "Step 1 of 3 · Scan"
        }
      OnboardingStep.CARD_IDENTITY -> "Step 2 of 3"
      OnboardingStep.CARD_NUMBERS -> "Step 3 of 3"
      OnboardingStep.WELCOME -> ""
    }

  Row(
    modifier = Modifier.fillMaxWidth().height(54.dp),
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

    Column(
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      Row(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        repeat(3) { idx ->
          val active = idx == activeIdx
          val done = idx < activeIdx
          val width by
            animateDpAsState(
              targetValue = if (active) 36.dp else 18.dp,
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
      Text(
        text = stepLabel,
        color = Color(0xFF625B55),
        fontSize = 12.sp,
        fontWeight = FontWeight.Medium,
      )
    }

    if (step == OnboardingStep.CAPTURE_METHOD && captureSubMode == CaptureSubMode.MENU) {
      Text(
        text = "Preview",
        color = Color(0xFF5D5752),
        fontSize = 13.sp,
        fontWeight = FontWeight.Medium,
        modifier =
          Modifier
            .clip(CircleShape)
            .clickable(onClick = onRevisitIntro)
            .padding(horizontal = 8.dp, vertical = 6.dp),
      )
    } else {
      Spacer(Modifier.size(38.dp))
    }
  }
}

@Composable
private fun WelcomeStage(
  showPipDemo: Boolean,
  heroFlipped: Boolean,
  onTogglePipDemo: () -> Unit,
  onToggleHeroFlip: () -> Unit,
  onStartAdding: () -> Unit,
  onRestoreBackup: () -> Unit,
  backupError: String?,
) {
  Column(
    modifier = Modifier.fillMaxWidth(),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    Row(
      modifier =
        Modifier
          .clip(CircleShape)
          .background(Color.White.copy(alpha = 0.85f))
          .border(1.dp, Color(0x12000000), CircleShape)
          .padding(horizontal = 12.dp, vertical = 6.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      Icon(
        imageVector = DeckIcons.ShieldCheck,
        contentDescription = null,
        tint = Color(0xFF171718),
        modifier = Modifier.size(14.dp),
      )
      Text(
        text = "Offline vault · Picture-in-Picture ready",
        color = Color(0xFF2B2B2E),
        fontSize = 12.sp,
        fontWeight = FontWeight.Medium,
      )
    }

    Spacer(Modifier.height(16.dp))

    Text(
      text = "Cards ready while\ncheckouts stay open",
      fontSize = 29.sp,
      lineHeight = 34.sp,
      fontWeight = FontWeight.SemiBold,
      color = Color(0xFF141416),
      textAlign = TextAlign.Center,
    )

    Spacer(Modifier.height(8.dp))

    Text(
      text = "Tilt or flip the card below, or preview how Picture-in-Picture floats over any payment field.",
      fontSize = 14.sp,
      lineHeight = 20.sp,
      color = Color(0xFF625B55),
      textAlign = TextAlign.Center,
      modifier = Modifier.padding(horizontal = 8.dp),
    )

    Spacer(Modifier.height(22.dp))

    Box(
      modifier = Modifier.fillMaxWidth().height(236.dp),
      contentAlignment = Alignment.Center,
    ) {
      AnimatedContent(
        targetState = showPipDemo,
        transitionSpec = {
          (fadeIn(tween(260)) + scaleIn(tween(280), initialScale = 0.94f)) togetherWith
            fadeOut(tween(180))
        },
        label = "welcome_hero_pip_switch",
      ) { showingPip ->
        if (showingPip) {
          PipCheckoutDemoStage(onDismissPipDemo = onTogglePipDemo)
        } else {
          InteractiveTiltHeroCard(
            isFlipped = heroFlipped,
            onToggleFlip = onToggleHeroFlip,
          )
        }
      }
    }

    Spacer(Modifier.height(14.dp))

    Row(
      horizontalArrangement = Arrangement.spacedBy(10.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      StageActionPill(
        icon = DeckIcons.Flip,
        label = if (heroFlipped && !showPipDemo) "Show front" else "Flip card",
        selected = heroFlipped && !showPipDemo,
        onClick = onToggleHeroFlip,
      )
      StageActionPill(
        icon = DeckIcons.PipWindow,
        label = if (showPipDemo) "Back to 3D card" else "Preview PiP",
        selected = showPipDemo,
        onClick = onTogglePipDemo,
      )
    }

    Spacer(Modifier.height(28.dp))

    Button(
      onClick = onStartAdding,
      shape = CircleShape,
      colors =
        ButtonDefaults.buttonColors(
          containerColor = Color(0xFF171718),
          contentColor = Color.White,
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
private fun StageActionPill(
  icon: ImageVector,
  label: String,
  selected: Boolean,
  onClick: () -> Unit,
) {
  Row(
    modifier =
      Modifier
        .height(36.dp)
        .clip(CircleShape)
        .background(if (selected) Color(0xFF171718) else Color.White.copy(alpha = 0.9f))
        .border(1.dp, if (selected) Color(0xFF171718) else Color(0x14000000), CircleShape)
        .clickable(onClick = onClick)
        .padding(horizontal = 14.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(6.dp),
  ) {
    Icon(
      imageVector = icon,
      contentDescription = null,
      tint = if (selected) Color.White else Color(0xFF171718),
      modifier = Modifier.size(15.dp),
    )
    Text(
      text = label,
      color = if (selected) Color.White else Color(0xFF171718),
      fontSize = 13.sp,
      fontWeight = FontWeight.Medium,
    )
  }
}

@Composable
private fun InteractiveTiltHeroCard(
  isFlipped: Boolean,
  onToggleFlip: () -> Unit,
) {
  val context = LocalContext.current
  val isPreview = LocalInspectionMode.current
  val density = LocalDensity.current.density

  var gyroX by remember { mutableFloatStateOf(0f) }
  var gyroY by remember { mutableFloatStateOf(0f) }
  var dragX by remember { mutableFloatStateOf(0f) }
  var dragY by remember { mutableFloatStateOf(0f) }

  DisposableEffect(isPreview) {
    if (isPreview) return@DisposableEffect onDispose {}
    val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
    val sensor =
      sensorManager?.getDefaultSensor(Sensor.TYPE_GAME_ROTATION_VECTOR)
        ?: sensorManager?.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
    if (sensorManager == null || sensor == null) return@DisposableEffect onDispose {}

    var baseRoll = 0f
    var basePitch = 0f
    var init = false
    val rot = FloatArray(9)
    val orient = FloatArray(3)
    val listener =
      object : SensorEventListener {
        override fun onSensorChanged(event: SensorEvent) {
          SensorManager.getRotationMatrixFromVector(rot, event.values)
          SensorManager.getOrientation(rot, orient)
          val pitch = orient[1]
          val roll = orient[2]
          if (!init) {
            basePitch = pitch
            baseRoll = roll
            init = true
            return
          }
          basePitch += (pitch - basePitch) * 0.02f
          baseRoll += (roll - baseRoll) * 0.02f
          val rawX = ((roll - baseRoll) * 8f).coerceIn(-6f, 6f)
          val rawY = ((pitch - basePitch) * 6f).coerceIn(-5f, 5f)
          val targetX = if (abs(rawX) < 0.14f) 0f else rawX
          val targetY = if (abs(rawY) < 0.14f) 0f else rawY
          if (abs(targetX - gyroX) > 0.12f) gyroX = targetX
          if (abs(targetY - gyroY) > 0.12f) gyroY = targetY
        }

        override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
      }
    sensorManager.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_UI)
    onDispose { sensorManager.unregisterListener(listener) }
  }

  val smoothRotX by
    animateFloatAsState(
      targetValue = (dragY + gyroY).coerceIn(-14f, 14f),
      animationSpec = spring(stiffness = Spring.StiffnessMediumLow, dampingRatio = 0.72f),
      label = "hero_tilt_x",
    )
  val smoothRotY by
    animateFloatAsState(
      targetValue = (dragX + gyroX).coerceIn(-16f, 16f),
      animationSpec = spring(stiffness = Spring.StiffnessMediumLow, dampingRatio = 0.72f),
      label = "hero_tilt_y",
    )

  Box(
    modifier =
      Modifier
        .width(296.dp)
        .pointerInput(Unit) {
          detectDragGestures(
            onDragEnd = {
              dragX = 0f
              dragY = 0f
            },
            onDragCancel = {
              dragX = 0f
              dragY = 0f
            },
            onDrag = { change, dragAmount ->
              change.consume()
              dragX = (dragX + dragAmount.x * 0.14f).coerceIn(-14f, 14f)
              dragY = (dragY - dragAmount.y * 0.12f).coerceIn(-12f, 12f)
            },
          )
        }
        .graphicsLayer {
          rotationX = smoothRotX
          rotationY = smoothRotY
          cameraDistance = 14f * density
        },
  ) {
    FlippableCard(
      card = HERO_SHOWCASE_CARD,
      isFlipped = isFlipped,
      numberRevealed = true,
      copiedField = null,
      onToggleFlip = onToggleFlip,
      onToggleReveal = {},
      onCopyNumber = {},
      onEdit = onToggleFlip,
      modifier = Modifier.fillMaxWidth(),
    )
  }
}

@Composable
private fun PipCheckoutDemoStage(onDismissPipDemo: () -> Unit) {
  Box(
    modifier =
      Modifier
        .width(308.dp)
        .height(220.dp)
        .clip(RoundedCornerShape(22.dp))
        .background(Color.White)
        .border(1.dp, Color(0x14000000), RoundedCornerShape(22.dp))
        .clickable(onClick = onDismissPipDemo)
        .padding(16.dp),
  ) {
    Column(
      modifier = Modifier.fillMaxSize(),
      verticalArrangement = Arrangement.SpaceBetween,
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = "Checkout app",
          color = Color(0xFF141416),
          fontSize = 14.sp,
          fontWeight = FontWeight.SemiBold,
        )
        Box(
          modifier =
            Modifier
              .clip(CircleShape)
              .background(Color(0xFFEDF7F0))
              .padding(horizontal = 8.dp, vertical = 3.dp),
        ) {
          Text(
            text = "Stays open",
            color = Color(0xFF1F6B3A),
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
          )
        }
      }

      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Column(
          modifier =
            Modifier
              .fillMaxWidth()
              .clip(RoundedCornerShape(12.dp))
              .background(Color(0xFFF5F5F7))
              .padding(horizontal = 12.dp, vertical = 9.dp),
          verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
          Text("Card number", color = Color(0xFF717178), fontSize = 10.sp, fontWeight = FontWeight.Medium)
          Text(
            text = "4532  8910  4421  _",
            color = Color(0xFF141416),
            fontSize = 14.sp,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Medium,
          )
        }

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Box(
            modifier =
              Modifier
                .weight(1f)
                .clip(RoundedCornerShape(10.dp))
                .background(Color(0xFFF5F5F7))
                .padding(horizontal = 12.dp, vertical = 8.dp),
          ) {
            Text(
              text = "08/29",
              color = Color(0xFF545458),
              fontSize = 13.sp,
              fontFamily = FontFamily.Monospace,
            )
          }
          Box(
            modifier =
              Modifier
                .weight(1f)
                .clip(RoundedCornerShape(10.dp))
                .background(Color(0xFFF5F5F7))
                .padding(horizontal = 12.dp, vertical = 8.dp),
          ) {
            Text(
              text = "418",
              color = Color(0xFF545458),
              fontSize = 13.sp,
              fontFamily = FontFamily.Monospace,
            )
          }
        }
      }
    }

    // Floating miniature PiP card docked over the top-right edge
    Column(
      modifier =
        Modifier
          .align(Alignment.TopEnd)
          .offset(x = 4.dp, y = 26.dp)
          .width(210.dp)
          .shadow(14.dp, RoundedCornerShape(14.dp), ambientColor = Color(0x45000000))
          .clip(RoundedCornerShape(14.dp))
          .background(
            Brush.linearGradient(
              listOf(Color(0xFF0B192E), Color(0xFF173154), Color(0xFF0D203B)),
            ),
          )
          .border(1.dp, Color.White.copy(alpha = 0.22f), RoundedCornerShape(14.dp))
          .padding(horizontal = 12.dp, vertical = 10.dp),
      verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = "HDFC Infinia",
          color = Color.White.copy(alpha = 0.88f),
          fontSize = 11.sp,
          fontWeight = FontWeight.Medium,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Text(
          text = "PiP",
          color = Color.White.copy(alpha = 0.6f),
          fontSize = 10.sp,
          fontWeight = FontWeight.SemiBold,
        )
      }
      Text(
        text = "4532  8910  4421  6995",
        color = Color.White,
        fontSize = 12.sp,
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.SemiBold,
      )
      Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("EXP 08/29", color = Color.White.copy(alpha = 0.8f), fontSize = 10.sp, fontFamily = FontFamily.Monospace)
        Text("CVV 418", color = Color.White.copy(alpha = 0.8f), fontSize = 10.sp, fontFamily = FontFamily.Monospace)
      }
    }
  }
}

@Composable
private fun CaptureMethodStage(
  subMode: CaptureSubMode,
  onSelectSubMode: (CaptureSubMode) -> Unit,
  onSelectManual: () -> Unit,
  onDraftCaptured: (ScannedCardDraft) -> Unit,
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
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          Spacer(Modifier.height(6.dp))
          Text(
            text = "Add your first card",
            fontSize = 28.sp,
            fontWeight = FontWeight.SemiBold,
            color = Color(0xFF141416),
          )
          Text(
            text = "Scan the card digits or build it step by step. Everything stays offline.",
            fontSize = 14.sp,
            lineHeight = 20.sp,
            color = Color(0xFF625B55),
          )

          Spacer(Modifier.height(10.dp))

          CaptureOptionCard(
            icon = DeckIcons.Camera,
            title = "Scan card",
            subtitle = "Reads the 16-digit number and matches your card finish",
            badgeText = "Fastest",
            primaryHighlight = true,
            onClick = { onSelectSubMode(CaptureSubMode.SCAN) },
          )

          CaptureOptionCard(
            icon = DeckIcons.Edit,
            title = "Enter manually",
            subtitle = "Pick finish, carrier, and enter card digits yourself",
            badgeText = null,
            primaryHighlight = false,
            onClick = onSelectManual,
          )
        }

      CaptureSubMode.SCAN ->
        Column(
          modifier = Modifier.fillMaxWidth(),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Text(
            text = "Scan your card",
            fontSize = 24.sp,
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
private fun CaptureOptionCard(
  icon: ImageVector,
  title: String,
  subtitle: String,
  badgeText: String?,
  primaryHighlight: Boolean,
  onClick: () -> Unit,
) {
  Row(
    modifier =
      Modifier
        .fillMaxWidth()
        .shadow(
          elevation = if (primaryHighlight) 8.dp else 2.dp,
          shape = RoundedCornerShape(20.dp),
          ambientColor = Color(0x16000000),
          spotColor = Color(0x16000000),
        )
        .clip(RoundedCornerShape(20.dp))
        .background(Color.White)
        .border(1.dp, if (primaryHighlight) Color(0x1E000000) else Color(0x0E000000), RoundedCornerShape(20.dp))
        .clickable(onClick = onClick)
        .padding(16.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    Box(
      modifier =
        Modifier
          .size(44.dp)
          .clip(RoundedCornerShape(14.dp))
          .background(if (primaryHighlight) Color(0xFF171718) else Color(0xFFF3F3F6)),
      contentAlignment = Alignment.Center,
    ) {
      Icon(
        imageVector = icon,
        contentDescription = null,
        tint = if (primaryHighlight) Color.White else Color(0xFF171718),
        modifier = Modifier.size(20.dp),
      )
    }

    Column(
      modifier = Modifier.weight(1f),
      verticalArrangement = Arrangement.spacedBy(3.dp),
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Text(
          text = title,
          color = Color(0xFF141416),
          fontSize = 15.sp,
          fontWeight = FontWeight.SemiBold,
        )
        if (badgeText != null) {
          Box(
            modifier =
              Modifier
                .clip(CircleShape)
                .background(Color(0xFFF1F1F4))
                .padding(horizontal = 8.dp, vertical = 2.dp),
          ) {
            Text(
              text = badgeText,
              color = Color(0xFF171718),
              fontSize = 10.sp,
              fontWeight = FontWeight.SemiBold,
            )
          }
        }
      }
      Text(
        text = subtitle,
        color = Color(0xFF625B55),
        fontSize = 13.sp,
        lineHeight = 18.sp,
      )
    }

    Icon(
      imageVector = DeckIcons.ArrowRight,
      contentDescription = null,
      tint = Color(0xFF8A847E),
      modifier = Modifier.size(16.dp),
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
    Column(
      modifier = Modifier.fillMaxWidth(),
      verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
      Text(
        text = if (cameFromCapture) "Confirm finish & identity" else "Style your card",
        fontSize = 26.sp,
        fontWeight = FontWeight.SemiBold,
        color = Color(0xFF141416),
      )
      Text(
        text =
          if (cameFromCapture) "We matched your finish and captured card info. Tweak anything below."
          else "Pick a metallic finish, card type, and carrier.",
        fontSize = 14.sp,
        color = Color(0xFF625B55),
      )
    }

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
      modifier = Modifier.width(268.dp),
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

    // Credit / Debit segmented control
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
        keyboardActions = KeyboardActions(onNext = { runCatching { holderFocus.requestFocus() } }),
      )

      SheetDivider()

      CleanRowInput(
        label = "Cardholder",
        value = holderName,
        onValueChange = onHolderChange,
        placeholder = "Pruthviraj Mane",
        fieldDescription = "Onboarding cardholder",
        textStyle = TextStyle(color = Color(0xFF101012), fontSize = 16.sp, fontWeight = FontWeight.Medium),
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words, imeAction = ImeAction.Next),
        keyboardActions = KeyboardActions(onNext = { onContinue() }),
        modifier = Modifier.focusRequester(holderFocus),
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

    Button(
      onClick = onContinue,
      shape = CircleShape,
      colors =
        ButtonDefaults.buttonColors(
          containerColor = Color(0xFF171718),
          contentColor = Color.White,
        ),
      modifier = Modifier.fillMaxWidth().height(54.dp),
    ) {
      Text("Next: card numbers", fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
      Spacer(Modifier.width(8.dp))
      Icon(DeckIcons.ArrowRight, contentDescription = null, modifier = Modifier.size(17.dp))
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
    Column(
      modifier = Modifier.fillMaxWidth(),
      verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
      Text(
        text = if (cardFlipped) "Expiry, CVV & perks" else "Enter card digits",
        fontSize = 26.sp,
        fontWeight = FontWeight.SemiBold,
        color = Color(0xFF141416),
      )
      Text(
        text =
          if (cardFlipped) "Review the back details, then seal your card into the vault."
          else "The card flips in 3D as soon as the last digit lands.",
        fontSize = 14.sp,
        color = Color(0xFF625B55),
      )
    }

    FlippableCard(
      card = previewCard,
      isFlipped = cardFlipped,
      numberRevealed = true,
      copiedField = null,
      onToggleFlip = onToggleCardFlip,
      onToggleReveal = {},
      onCopyNumber = {},
      onEdit = onToggleCardFlip,
      modifier = Modifier.width(268.dp),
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
                  fontSize = 17.sp,
                  fontWeight = FontWeight.Medium,
                  fontFamily = FontFamily.Monospace,
                ),
              keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Next),
              keyboardActions =
                KeyboardActions(
                  onNext = {
                    if (rawDigits.length == 4 || rawDigits.length in 13..16) {
                      onToggleCardFlip()
                    } else {
                      onInvalidFront("Enter 4 or 13–16 digits for the card number.")
                    }
                  },
                ),
              visualTransformation =
                remember(activeNetwork, rawDigits.length) {
                  cardNumberVisualTransformation(activeNetwork, rawDigits.length)
                },
            )
          }

          // 4-group visual progress bars showing chunk completion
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
                    runCatching { cvvFocus.requestFocus() }
                  }
                },
                placeholder = "MM/YY",
                fieldDescription = "Onboarding expiry",
                textStyle =
                  TextStyle(
                    color = Color(0xFF101012),
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Medium,
                    fontFamily = FontFamily.Monospace,
                  ),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Next),
                keyboardActions = KeyboardActions(onNext = { runCatching { cvvFocus.requestFocus() } }),
                visualTransformation = remember { expiryVisualTransformation() },
                modifier = Modifier.weight(1f).focusRequester(expiryFocus),
              )

              Box(modifier = Modifier.width(1.dp).height(44.dp).background(Color(0xFFE3E3E6)))

              CleanRowInput(
                label = "CVV",
                value = cvv,
                onValueChange = onCvvChange,
                placeholder = "Optional",
                fieldDescription = "Onboarding CVV",
                textStyle =
                  TextStyle(
                    color = Color(0xFF101012),
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Medium,
                    fontFamily = FontFamily.Monospace,
                  ),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Next),
                modifier = Modifier.weight(1f).padding(start = 16.dp).focusRequester(cvvFocus),
              )
            }

            SheetDivider()

            CleanRowInput(
              label = "Best for (optional)",
              value = note,
              onValueChange = onNoteChange,
              placeholder = "e.g. Dining, Zero forex, Fuel",
              fieldDescription = "Onboarding best for note",
              textStyle = TextStyle(color = Color(0xFF101012), fontSize = 15.sp, fontWeight = FontWeight.Medium),
              keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Done),
              keyboardActions = KeyboardActions(onDone = { onSealIntoDeck() }),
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
                text = "Edit front digits",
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

    Button(
      onClick = {
        if (!cardFlipped) {
          if (rawDigits.length == 4 || rawDigits.length in 13..16) {
            onToggleCardFlip()
          } else {
            onInvalidFront("Enter 4 or 13–16 digits for the card number.")
          }
        } else {
          onSealIntoDeck()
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
        Text("Seal into my deck", fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
      } else {
        Text("Continue to card back", fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.width(8.dp))
        Icon(DeckIcons.ArrowRight, contentDescription = null, modifier = Modifier.size(17.dp))
      }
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
          text = "Sealed in vault · ${card.nickname}",
          color = Color.White,
          fontSize = 13.sp,
          fontWeight = FontWeight.SemiBold,
        )
      }
    }
  }
}
