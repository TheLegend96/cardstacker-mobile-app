package com.deck.wallet.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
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
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import kotlin.math.roundToInt
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.deck.wallet.model.BankRoutingFormat
import com.deck.wallet.model.CardBankMatcher
import com.deck.wallet.model.CardFinish
import com.deck.wallet.model.CardFormatter
import com.deck.wallet.model.CardItem
import com.deck.wallet.model.CardKind
import com.deck.wallet.model.CardNetwork
import com.deck.wallet.model.CardPattern
import com.deck.wallet.model.defaultPattern
import com.deck.wallet.model.displayLabel
import com.deck.wallet.ui.components.BestForPickerRow
import com.deck.wallet.ui.components.CardKindAndNetworkRow
import com.deck.wallet.ui.components.CardStyleCustomizer
import com.deck.wallet.ui.components.CardStyleTab
import com.deck.wallet.ui.components.CarrierSelectorRow
import com.deck.wallet.ui.components.CleanRowInput
import com.deck.wallet.ui.components.FlippableCard
import com.deck.wallet.ui.components.SheetDivider
import com.deck.wallet.ui.components.cardNumberVisualTransformation
import com.deck.wallet.ui.components.expiryFieldError
import com.deck.wallet.ui.components.expiryVisualTransformation
import com.deck.wallet.ui.theme.DeckIcons
import com.deck.wallet.ui.theme.DeckPalette
import java.util.UUID
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddEditCardSheet(
  existingCard: CardItem?,
  defaultKind: CardKind,
  onDismiss: () -> Unit,
  onSave: (CardItem) -> Unit,
  onDelete: ((CardItem) -> Unit)? = null,
  onSaveNewWithCelebration: ((CardItem, android.graphics.Rect?) -> Unit)? = null,
) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  val colors = DeckPalette.colors
  val region = DeckPalette.region

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    containerColor = colors.surface,
    contentColor = colors.textPrimary,
    shape = RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp),
    dragHandle = {
      Box(
        modifier =
          Modifier
            .padding(vertical = 12.dp)
            .width(38.dp)
            .height(4.dp)
            .clip(CircleShape)
            .background(colors.hairline),
      )
    },
  ) {
    AddEditCardContent(
      existingCard = existingCard,
      defaultKind = defaultKind,
      onDismiss = onDismiss,
      onSave = onSave,
      onDelete = onDelete,
      onSaveNewWithCelebration = onSaveNewWithCelebration,
    )
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddEditCardContent(
  existingCard: CardItem?,
  defaultKind: CardKind,
  onDismiss: () -> Unit,
  onSave: (CardItem) -> Unit,
  onDelete: ((CardItem) -> Unit)? = null,
  onSaveNewWithCelebration: ((CardItem, android.graphics.Rect?) -> Unit)? = null,
  initialStyleTab: CardStyleTab = CardStyleTab.COLOR,
  initialCardFlipped: Boolean = false,
) {
  val haptics = LocalHapticFeedback.current
  val focusManager = LocalFocusManager.current
  val keyboardController = LocalSoftwareKeyboardController.current
  val colors = DeckPalette.colors
  val region = DeckPalette.region
  var isCommittingAdd by remember { mutableStateOf(false) }
  var pendingAddedCard by remember { mutableStateOf<CardItem?>(null) }
  var previewCardBounds by remember { mutableStateOf<android.graphics.Rect?>(null) }
  val chromeAlpha by
    animateFloatAsState(
      targetValue = if (isCommittingAdd) 0f else 1f,
      animationSpec = tween(durationMillis = 170),
      label = "add_sheet_chrome_alpha",
    )
  val cardLiftScale by
    animateFloatAsState(
      targetValue = if (isCommittingAdd) 1.05f else 1f,
      animationSpec = spring(dampingRatio = 0.78f, stiffness = 320f),
      label = "add_sheet_card_lift",
    )

  LaunchedEffect(pendingAddedCard) {
    val cardToCommit = pendingAddedCard ?: return@LaunchedEffect
    delay(190L)
    onSaveNewWithCelebration?.invoke(cardToCommit, previewCardBounds)
  }

  val initialDigits =
    remember(existingCard?.id) {
      existingCard?.digitsOnly.orEmpty()
    }
  val initialDetectedNetwork =
    remember(existingCard?.id) {
      when {
        existingCard != null -> existingCard.network
        else -> CardNetwork.OTHER
      }
    }

  var cardFlipped by remember { mutableStateOf(initialCardFlipped) }

  var nickname by remember { mutableStateOf(existingCard?.nickname.orEmpty()) }
  var kind by remember { mutableStateOf(existingCard?.kind ?: defaultKind) }
  var rawDigits by remember { mutableStateOf(initialDigits) }
  var holderName by remember { mutableStateOf(existingCard?.holderName.orEmpty()) }
  var expiryDigits by remember {
    mutableStateOf(
      existingCard?.expiry.orEmpty().filter(Char::isDigit).take(4),
    )
  }
  var cvv by remember {
    mutableStateOf(
      existingCard?.cvv.orEmpty().filter(Char::isDigit).take(4),
    )
  }
  var note by remember { mutableStateOf(existingCard?.note.orEmpty()) }
  var accountDigits by remember { mutableStateOf(CardFormatter.cleanAccountDigits(existingCard?.accountNumber.orEmpty())) }
  var routingFormat by remember(existingCard?.id, region) {
    mutableStateOf(existingCard?.resolvedRoutingFormat(region) ?: region.defaultRoutingFormat)
  }
  var ifscCode by remember(existingCard?.id) {
    val initialFmt = existingCard?.resolvedRoutingFormat(region) ?: region.defaultRoutingFormat
    mutableStateOf(CardFormatter.cleanRoutingCode(existingCard?.ifscCode.orEmpty(), initialFmt))
  }
  var showRoutingFormatSheet by remember { mutableStateOf(false) }
  var pinned by remember { mutableStateOf(existingCard?.pinned ?: false) }
  var finishId by remember { mutableStateOf(existingCard?.finishId ?: CardFinish.NAVY_PRISM.id) }
  var patternId by remember { mutableStateOf(existingCard?.patternId) }
  var customFrontImageId by remember { mutableStateOf(existingCard?.customFrontImageId) }
  var backFinishId by remember { mutableStateOf(existingCard?.backFinishId) }
  var customBackColorArgb by remember { mutableStateOf(existingCard?.customBackColorArgb) }
  var matchedPhotoColorArgb by remember { mutableStateOf(existingCard?.customBackColorArgb) }
  var showPhotoSourceSheet by remember { mutableStateOf(false) }
  var chosenNetwork by remember { mutableStateOf(initialDetectedNetwork) }
  var networkManuallyChosen by remember { mutableStateOf(existingCard != null && existingCard.network != CardNetwork.OTHER) }
  var styleManuallyChosen by remember { mutableStateOf(existingCard != null) }
  var kindManuallyChosen by remember { mutableStateOf(existingCard != null) }
  val bankSuggestion = remember(nickname) { CardBankMatcher.match(nickname) }

  var validationError by remember { mutableStateOf<String?>(null) }
  var confirmDelete by remember { mutableStateOf(false) }

  val nameFocus = remember { FocusRequester() }
  val holderFocus = remember { FocusRequester() }
  val numberFocus = remember { FocusRequester() }
  val expiryFocus = remember { FocusRequester() }
  val cvvFocus = remember { FocusRequester() }

  LaunchedEffect(cardFlipped) {
    if (cardFlipped) {
      delay(220)
      val detectedNet =
        if (networkManuallyChosen) chosenNetwork
        else if (rawDigits.length >= 4) CardFormatter.detectNetwork(rawDigits)
        else chosenNetwork
      val targetCvvLen = if (detectedNet == CardNetwork.AMEX) 4 else 3
      if (expiryDigits.length < 4) {
        runCatching { expiryFocus.requestFocus() }
      } else if (cvv.length < targetCvvLen) {
        runCatching { cvvFocus.requestFocus() }
      } else {
        focusManager.clearFocus(force = true)
        keyboardController?.hide()
      }
    }
  }

  val formattedExpiry = remember(expiryDigits) { CardFormatter.formatExpiryInput(expiryDigits) }
  val activeNetwork =
    if (networkManuallyChosen) chosenNetwork
    else if (rawDigits.length >= 4) CardFormatter.detectNetwork(rawDigits, region).takeIf { it != CardNetwork.OTHER } ?: chosenNetwork
    else chosenNetwork

  val selectedFinish =
    CardFinish.entries.firstOrNull { it.id == finishId } ?: CardFinish.NAVY_PRISM
  val selectedPattern =
    CardPattern.entries.firstOrNull { it.id == patternId } ?: selectedFinish.defaultPattern

  val effectiveNickname =
    nickname.trim().ifBlank {
      if (activeNetwork != CardNetwork.OTHER) "${activeNetwork.label} ${kind.displayLabel(region)}"
      else "${kind.displayLabel(region)} Card"
    }

  val previewCard =
    CardItem(
      id = existingCard?.id ?: "preview",
      nickname = nickname.trim(),
      issuer = existingCard?.issuer?.takeIf { it.isNotBlank() } ?: bankSuggestion?.bankLabel ?: "",
      kind = kind,
      network = activeNetwork,
      number = rawDigits,
      holderName = "",
      expiry = formattedExpiry,
      cvv = cvv,
      finishId = finishId,
      patternId = patternId,
      customFrontImageId = customFrontImageId,
      backFinishId = backFinishId,
      customBackColorArgb = customBackColorArgb,
      note = "",
      pinned = pinned,
    )

  val expiryToSaveCheck = if (expiryDigits.isEmpty()) "" else formattedExpiry
  val targetNumberLen = CardFormatter.minDigitsForNetwork(activeNetwork)
  val hasValidNumberForSave =
    if (existingCard != null) (rawDigits.length == 4 || rawDigits.length >= targetNumberLen)
    else rawDigits.length >= targetNumberLen
  val hasValidBankRouting = kind != CardKind.DEBIT || CardFormatter.isValidRoutingCode(ifscCode, routingFormat)
  val isFormValid =
    hasValidNumberForSave &&
      nickname.trim().isNotEmpty() &&
      CardFormatter.isValidExpiry(expiryToSaveCheck) &&
      (cvv.isEmpty() || cvv.length in 3..4) &&
      hasValidBankRouting

  fun attemptSave(allowAutoNickname: Boolean) {
    val cleanHolder = existingCard?.holderName.orEmpty().trim()
    val cleanName =
      if (allowAutoNickname) effectiveNickname
      else nickname.trim()
    val expiryToSave = if (expiryDigits.isEmpty()) "" else formattedExpiry

    when {
      !hasValidNumberForSave -> {
        cardFlipped = false
        validationError = "Enter the full $targetNumberLen-digit card number."
      }
      cleanName.isEmpty() -> {
        cardFlipped = false
        validationError = "Give this card a name (${region.cardNamePlaceholder})."
      }
      !CardFormatter.isValidExpiry(expiryToSave) -> {
        cardFlipped = true
        validationError = "Use MM/YY format for expiry."
      }
      cvv.isNotEmpty() && cvv.length !in 3..4 -> {
        cardFlipped = true
        validationError = "CVV must be 3 or 4 digits."
      }
      kind == CardKind.DEBIT && !CardFormatter.isValidRoutingCode(ifscCode, routingFormat) -> {
        cardFlipped = true
        validationError = routingFormat.validationMessage
      }
      else -> {
        val builtCard =
          CardItem(
            id = existingCard?.id ?: UUID.randomUUID().toString(),
            nickname = cleanName,
            issuer = existingCard?.issuer?.takeIf { it.isNotBlank() } ?: bankSuggestion?.bankLabel ?: cleanName,
            kind = kind,
            network = activeNetwork,
            number = rawDigits,
            holderName = cleanHolder,
            expiry = expiryToSave,
            cvv = cvv,
            finishId = finishId,
            patternId = patternId,
            customFrontImageId = customFrontImageId,
            backFinishId = backFinishId,
            customBackColorArgb = customBackColorArgb,
            note = note.trim(),
            accountNumber = if (kind == CardKind.DEBIT) accountDigits else "",
            ifscCode = if (kind == CardKind.DEBIT) ifscCode else "",
            bankRoutingFormat = if (kind == CardKind.DEBIT && ifscCode.isNotBlank()) routingFormat.name else existingCard?.bankRoutingFormat,
            pinned = pinned,
            updatedAt = System.currentTimeMillis(),
          )
        if (existingCard == null && onSaveNewWithCelebration != null) {
          if (!isCommittingAdd) {
            cardFlipped = false
            isCommittingAdd = true
            pendingAddedCard = builtCard
          }
        } else {
          onSave(builtCard)
        }
      }
    }
  }

  Column(
    modifier =
      Modifier
        .fillMaxWidth()
        .padding(horizontal = 20.dp)
        .imePadding()
        .navigationBarsPadding(),
  ) {
    Column(
      modifier =
        Modifier
          .weight(1f, fill = false)
          .verticalScroll(rememberScrollState()),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
    // Header
    Row(
      modifier =
        Modifier
          .fillMaxWidth()
          .graphicsLayer {
            alpha = chromeAlpha
            translationY = (1f - chromeAlpha) * -12f
          },
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Text(
        text = if (existingCard != null) "Edit card" else "Add card",
        fontSize = 23.sp,
        fontWeight = FontWeight.SemiBold,
        color = colors.textPrimary,
      )
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        if (existingCard != null && onDelete != null) {
          Box(
            modifier =
              Modifier
                .size(36.dp)
                .clip(CircleShape)
                .background(colors.negativeSurface)
                .clickable { confirmDelete = true },
            contentAlignment = Alignment.Center,
          ) {
            Icon(
              imageVector = DeckIcons.Trash,
              contentDescription = "Delete card",
              tint = colors.negative,
              modifier = Modifier.size(16.dp),
            )
          }
        }
        Box(
          modifier =
            Modifier
              .size(36.dp)
              .clip(CircleShape)
              .background(colors.chipSurface)
              .clickable(onClick = onDismiss),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = DeckIcons.Close,
            contentDescription = "Close",
            tint = colors.textPrimary,
            modifier = Modifier.size(16.dp),
          )
        }
      }
    }

    // Live 3D Flippable Card Preview (pure physical look — tap card to flip anytime)
    Column(
      modifier = Modifier.fillMaxWidth(),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      FlippableCard(
        card = previewCard,
        isFlipped = cardFlipped,
        numberRevealed = true,
        copiedField = null,
        onToggleFlip = {
          haptics.performHapticFeedback(HapticFeedbackType.LongPress)
          cardFlipped = !cardFlipped
        },
        onToggleReveal = {},
        onCopyNumber = {},
        onEdit = {
          haptics.performHapticFeedback(HapticFeedbackType.LongPress)
          cardFlipped = !cardFlipped
        },
        showCardActions = false,
        modifier =
          Modifier
            .width(256.dp)
            .graphicsLayer {
              scaleX = cardLiftScale
              scaleY = cardLiftScale
            }
            .onGloballyPositioned { coords ->
              val b = coords.boundsInWindow()
              previewCardBounds =
                android.graphics.Rect(
                  b.left.roundToInt(),
                  b.top.roundToInt(),
                  b.right.roundToInt(),
                  b.bottom.roundToInt(),
                )
            },
      )

      Box(
        modifier =
          Modifier
            .fillMaxWidth()
            .graphicsLayer {
              alpha = chromeAlpha
              translationY = (1f - chromeAlpha) * 18f
            },
      ) {
        Column(
          modifier = Modifier.fillMaxWidth(),
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          CardStyleCustomizer(
            finish = selectedFinish,
            selectedPattern = selectedPattern,
            onSelectFinish = { id ->
              finishId = id
              styleManuallyChosen = true
              customFrontImageId = null
              cardFlipped = false
              haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            },
            onSelectPattern = { id ->
              patternId = id
              styleManuallyChosen = true
              cardFlipped = false
              haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            },
            initialTab = initialStyleTab,
            customFrontImageId = customFrontImageId,
            onAddCustomPhotoClick = {
              cardFlipped = false
              haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
              showPhotoSourceSheet = true
            },
            backFinishId = backFinishId,
            customBackColorArgb = customBackColorArgb,
            matchedPhotoColorArgb = matchedPhotoColorArgb,
            onSelectBackFinish = { id ->
              backFinishId = id
              cardFlipped = true
              haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            },
            onSelectCustomBackColor = { argb ->
              customBackColorArgb = argb
              cardFlipped = true
              haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            },
            onTabChanged = { tab ->
              cardFlipped = tab == CardStyleTab.BACK
            },
          )

          com.deck.wallet.ui.components.CardCustomPhotoCoordinator(
            showSourceSheet = showPhotoSourceSheet,
            hasCustomPhoto = !customFrontImageId.isNullOrBlank(),
            onDismissSourceSheet = { showPhotoSourceSheet = false },
            onCustomPhotoSaved = { savedId, colorAnalysis ->
              styleManuallyChosen = true
              customFrontImageId = savedId
              finishId = colorAnalysis.matchedFinishId
              matchedPhotoColorArgb = colorAnalysis.dominantColorArgb
              if (colorAnalysis.dominantColorArgb != null) {
                customBackColorArgb = colorAnalysis.dominantColorArgb
                backFinishId = null
              } else {
                customBackColorArgb = null
                backFinishId = colorAnalysis.matchedFinishId
              }
              cardFlipped = false
            },
            onRemoveCustomPhoto = {
              customFrontImageId = null
              matchedPhotoColorArgb = null
              customBackColorArgb = null
              backFinishId = null
              cardFlipped = false
            },
          )
        }
      }
    }

    Column(
      modifier =
        Modifier
          .fillMaxWidth()
          .graphicsLayer {
            alpha = chromeAlpha
            translationY = (1f - chromeAlpha) * 24f
          },
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
    // Type selector (Credit / Debit) + Network picker + Favorite pill
    CardKindAndNetworkRow(
      kind = kind,
      activeNetwork = activeNetwork,
      onSelectKind = {
        kind = it
        kindManuallyChosen = true
      },
      onSelectNetwork = { net ->
        chosenNetwork = net
        networkManuallyChosen = true
      },
      trailingAction = {
        Box(
          modifier =
            Modifier
              .height(34.dp)
              .clip(CircleShape)
              .background(if (pinned) colors.primaryAction else colors.chipSurface)
              .clickable {
                pinned = !pinned
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
              }
              .padding(horizontal = 12.dp),
          contentAlignment = Alignment.Center,
        ) {
          Text(
            text = "Favorite",
            color = if (pinned) colors.onPrimaryAction else colors.textMuted,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
          )
        }
      },
    )

    // Grouped Form Container synchronized with Card Front vs Card Back (auto-flips at 16 digits)
    AnimatedContent(
      targetState = cardFlipped,
      transitionSpec = { fadeIn() togetherWith fadeOut() },
      label = "form_side_transition",
    ) { showingBack ->
      if (!showingBack) {
        Column(
          modifier =
            Modifier
              .fillMaxWidth()
              .clip(RoundedCornerShape(18.dp))
              .background(colors.raised)
              .padding(horizontal = 16.dp),
        ) {
          CleanRowInput(
            label = "Card name",
            value = nickname,
            onValueChange = { nextName ->
              val clamped = nextName.take(38)
              nickname = clamped
              validationError = null
              if (existingCard == null) {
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
              }
            },
            placeholder = region.cardNamePlaceholder,
            fieldDescription = "Card name",
            textStyle = TextStyle(color = colors.textPrimary, fontSize = 16.sp, fontWeight = FontWeight.SemiBold),
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words, imeAction = ImeAction.Next),
            keyboardActions = KeyboardActions(onNext = { runCatching { numberFocus.requestFocus() } }),
            modifier = Modifier.focusRequester(nameFocus),
          )

          if (existingCard == null && bankSuggestion != null) {
            Text(
              text = "Matched · ${bankSuggestion.bankLabel} (${bankSuggestion.finish.label})",
              color = colors.textMuted,
              fontSize = 11.sp,
              fontWeight = FontWeight.Medium,
              modifier = Modifier.padding(bottom = 8.dp),
            )
          }

          SheetDivider()

          CleanRowInput(
            label = "Card number",
            value = rawDigits,
            onValueChange = { next ->
              val detected = CardFormatter.detectNetwork(next, region)
              val effectiveNet = if (networkManuallyChosen) chosenNetwork else detected
              val maxLen = CardFormatter.maxDigitsForNetwork(effectiveNet)
              val clean = next.filter(Char::isDigit).take(maxLen)
              val prevLen = rawDigits.length
              rawDigits = clean
              validationError = null

              if (!networkManuallyChosen && clean.length >= 4 && detected != CardNetwork.OTHER) {
                chosenNetwork = detected
              }

              val targetLen = CardFormatter.minDigitsForNetwork(if (networkManuallyChosen) chosenNetwork else detected)
              // Auto-flip card to the back once full card digits are entered
              if (prevLen < targetLen && clean.length == targetLen && !cardFlipped) {
                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                cardFlipped = true
              }
            },
            placeholder = "Card number or last 4",
            fieldDescription = "Card number",
            textStyle =
              TextStyle(
                color = colors.textPrimary,
                fontSize = 16.sp,
                fontWeight = FontWeight.Medium,
                letterSpacing = 0.4.sp,
                fontFeatureSettings = "tnum",
              ),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Next),
            keyboardActions = KeyboardActions(onNext = { cardFlipped = true }),
            visualTransformation =
              remember(activeNetwork, rawDigits.length) {
                cardNumberVisualTransformation(activeNetwork, rawDigits.length)
              },
            modifier = Modifier.focusRequester(numberFocus),
          )
        }
      } else {
        Column(
          modifier =
            Modifier
              .fillMaxWidth()
              .clip(RoundedCornerShape(18.dp))
              .background(colors.raised)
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
                expiryDigits = clean
                validationError = null
                if (prevLen < 4 && clean.length == 4) {
                  val targetCvvLen = if (activeNetwork == CardNetwork.AMEX) 4 else 3
                  if (cvv.length < targetCvvLen) {
                    runCatching { cvvFocus.requestFocus() }
                  } else {
                    focusManager.clearFocus(force = true)
                    keyboardController?.hide()
                  }
                }
              },
              placeholder = "MM/YY",
              fieldDescription = "Expiry",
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
                    val targetCvvLen = if (activeNetwork == CardNetwork.AMEX) 4 else 3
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
              onValueChange = {
                val clean = it.filter(Char::isDigit).take(4)
                val prevLen = cvv.length
                cvv = clean
                validationError = null
                val targetCvvLen = if (activeNetwork == CardNetwork.AMEX) 4 else 3
                if (prevLen < targetCvvLen && clean.length == targetCvvLen) {
                  focusManager.clearFocus(force = true)
                  keyboardController?.hide()
                }
              },
              placeholder = "Optional",
              fieldDescription = "CVV",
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
            onValueChange = { note = it.take(36) },
            fieldDescription = "Best for note",
          )

          if (kind == CardKind.DEBIT) {
            SheetDivider()

            Column(
              modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
              verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
              ) {
                Icon(
                  imageVector = DeckIcons.Lock,
                  contentDescription = null,
                  tint = colors.textSecondary,
                  modifier = Modifier.size(11.dp),
                )
                Text(
                  text = "Bank account · Locked with biometrics",
                  color = colors.textSecondary,
                  fontSize = 11.5.sp,
                  fontWeight = FontWeight.Medium,
                )
              }

              CleanRowInput(
                label = "Account number",
                value = accountDigits,
                onValueChange = {
                  accountDigits = CardFormatter.cleanAccountDigits(it)
                  validationError = null
                },
                placeholder = "Optional · Account or IBAN",
                fieldDescription = "Account number",
                textStyle =
                  TextStyle(
                    color = colors.textPrimary,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Medium,
                    fontFeatureSettings = "tnum",
                  ),
                keyboardOptions =
                  KeyboardOptions(
                    capitalization = KeyboardCapitalization.Characters,
                    keyboardType = KeyboardType.Ascii,
                    imeAction = ImeAction.Next,
                  ),
              )

              SheetDivider()

              Row(
                modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
              ) {
                Row(
                  modifier =
                    Modifier
                      .clip(CircleShape)
                      .clickable {
                        focusManager.clearFocus(force = true)
                        keyboardController?.hide()
                        showRoutingFormatSheet = true
                      }
                      .padding(vertical = 2.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                  Text(
                    text = routingFormat.label,
                    color = colors.coral,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                  )
                  Icon(
                    imageVector = DeckIcons.ChevronDown,
                    contentDescription = "Choose bank code format",
                    tint = colors.coral,
                    modifier = Modifier.size(12.dp),
                  )
                }
              }

              CleanRowInput(
                label = "",
                value = ifscCode,
                onValueChange = {
                  ifscCode = CardFormatter.cleanRoutingCode(it, routingFormat)
                  validationError = null
                },
                placeholder = routingFormat.placeholder,
                fieldDescription = routingFormat.label,
                textStyle =
                  TextStyle(
                    color = colors.textPrimary,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Medium,
                    letterSpacing = 0.6.sp,
                  ),
                keyboardOptions =
                  KeyboardOptions(
                    capitalization = KeyboardCapitalization.Characters,
                    keyboardType =
                      if (routingFormat == BankRoutingFormat.ROUTING || routingFormat == BankRoutingFormat.SORT_CODE) {
                        KeyboardType.Number
                      } else {
                        KeyboardType.Ascii
                      },
                    imeAction = ImeAction.Done,
                  ),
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
        }
      }
    }

    if (validationError != null) {
      Text(
        text = validationError!!,
        color = colors.negative,
        fontSize = 13.sp,
        fontWeight = FontWeight.Medium,
      )
    }
    }
    }

    Row(
      modifier =
        Modifier
          .fillMaxWidth()
          .padding(top = 12.dp, bottom = 16.dp)
          .graphicsLayer {
            alpha = chromeAlpha
            translationY = (1f - chromeAlpha) * 24f
          },
      horizontalArrangement = Arrangement.spacedBy(12.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Button(
        onClick = { attemptSave(allowAutoNickname = false) },
        enabled = isFormValid && !isCommittingAdd,
        shape = CircleShape,
        colors =
          ButtonDefaults.buttonColors(
            containerColor = colors.primaryAction,
            contentColor = colors.onPrimaryAction,
            disabledContainerColor = colors.hairline,
            disabledContentColor = colors.textMuted,
          ),
        modifier = Modifier.weight(1f).height(52.dp),
      ) {
        Text(
          text = if (existingCard != null) "Save changes" else "Add to wallet",
          fontSize = 15.sp,
          fontWeight = FontWeight.SemiBold,
        )
      }
    }
  }

  if (showRoutingFormatSheet) {
    ModalBottomSheet(
      onDismissRequest = { showRoutingFormatSheet = false },
      containerColor = colors.surface,
      contentColor = colors.textPrimary,
      shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
    ) {
      Column(
        modifier =
          Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .padding(bottom = 28.dp)
            .navigationBarsPadding(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Text(
          text = "Bank code format",
          fontSize = 18.sp,
          fontWeight = FontWeight.SemiBold,
          color = colors.textPrimary,
          modifier = Modifier.padding(bottom = 6.dp),
        )
        BankRoutingFormat.entries.forEach { option ->
          val isSelected = routingFormat == option
          Row(
            modifier =
              Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(if (isSelected) colors.primaryAction else colors.raised)
                .clickable {
                  routingFormat = option
                  ifscCode = CardFormatter.cleanRoutingCode(ifscCode, option)
                  validationError = null
                  showRoutingFormatSheet = false
                  haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                }
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
              Text(
                text = option.label,
                color = if (isSelected) colors.onPrimaryAction else colors.textPrimary,
                fontSize = 15.sp,
                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
              )
              Text(
                text = option.placeholder,
                color = if (isSelected) colors.onPrimaryAction.copy(alpha = 0.72f) else colors.textSecondary,
                fontSize = 12.sp,
              )
            }
            if (isSelected) {
              Icon(
                imageVector = DeckIcons.Check,
                contentDescription = null,
                tint = colors.onPrimaryAction,
                modifier = Modifier.size(16.dp),
              )
            }
          }
        }
      }
    }
  }

  if (confirmDelete && existingCard != null && onDelete != null) {
    ModalBottomSheet(
      onDismissRequest = { confirmDelete = false },
      containerColor = colors.surface,
      contentColor = colors.textPrimary,
      shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
    ) {
      Column(
        modifier =
          Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .padding(bottom = 28.dp)
            .navigationBarsPadding(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Text(
          text = "Delete ${existingCard.nickname}?",
          fontSize = 20.sp,
          fontWeight = FontWeight.SemiBold,
          color = colors.textPrimary,
        )
        Text(
          text = "Card ending in ${existingCard.last4} will be removed from this device.",
          fontSize = 14.sp,
          color = colors.textSecondary,
        )
        Row(
          modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Box(
            modifier =
              Modifier
                .weight(1f)
                .height(50.dp)
                .clip(CircleShape)
                .background(colors.chipSurface)
                .clickable { confirmDelete = false },
            contentAlignment = Alignment.Center,
          ) {
            Text(
              text = "Cancel",
              color = colors.textPrimary,
              fontSize = 15.sp,
              fontWeight = FontWeight.Medium,
            )
          }
          Box(
            modifier =
              Modifier
                .weight(1f)
                .height(50.dp)
                .clip(CircleShape)
                .background(Color(0xFFDC2626))
                .clickable {
                  confirmDelete = false
                  onDelete(existingCard)
                },
            contentAlignment = Alignment.Center,
          ) {
            Text(
              text = "Delete",
              color = Color.White,
              fontSize = 15.sp,
              fontWeight = FontWeight.SemiBold,
            )
          }
        }
      }
    }
  }
}
