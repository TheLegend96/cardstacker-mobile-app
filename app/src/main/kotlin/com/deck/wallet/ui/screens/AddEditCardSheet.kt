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
import com.deck.wallet.model.CardFinish
import com.deck.wallet.model.CardFormatter
import com.deck.wallet.model.CardItem
import com.deck.wallet.model.CardKind
import com.deck.wallet.model.CardNetwork
import com.deck.wallet.model.CardPattern
import com.deck.wallet.model.defaultPattern
import com.deck.wallet.ui.components.BestForPickerRow
import com.deck.wallet.ui.components.CardStyleCustomizer
import com.deck.wallet.ui.components.CardStyleTab
import com.deck.wallet.ui.components.CarrierSelectorRow
import com.deck.wallet.ui.components.CleanRowInput
import com.deck.wallet.ui.components.FlippableCard
import com.deck.wallet.ui.components.SheetDivider
import com.deck.wallet.ui.components.cardNumberVisualTransformation
import com.deck.wallet.ui.components.expiryVisualTransformation
import com.deck.wallet.ui.theme.DeckIcons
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

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    containerColor = Color.White,
    contentColor = Color(0xFF101012),
    shape = RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp),
    dragHandle = {
      Box(
        modifier =
          Modifier
            .padding(vertical = 12.dp)
            .width(38.dp)
            .height(4.dp)
            .clip(CircleShape)
            .background(Color(0xFFD6D6D6)),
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
  var ifscCode by remember { mutableStateOf(CardFormatter.cleanIfsc(existingCard?.ifscCode.orEmpty())) }
  var pinned by remember { mutableStateOf(existingCard?.pinned ?: false) }
  var finishId by remember { mutableStateOf(existingCard?.finishId ?: CardFinish.NAVY_PRISM.id) }
  var patternId by remember { mutableStateOf(existingCard?.patternId) }
  var chosenNetwork by remember { mutableStateOf(initialDetectedNetwork) }
  var networkManuallyChosen by remember { mutableStateOf(existingCard != null && existingCard.network != CardNetwork.OTHER) }

  var showCarrierPicker by remember { mutableStateOf(false) }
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
    else if (rawDigits.length >= 4) CardFormatter.detectNetwork(rawDigits).takeIf { it != CardNetwork.OTHER } ?: chosenNetwork
    else chosenNetwork

  val selectedFinish =
    CardFinish.entries.firstOrNull { it.id == finishId } ?: CardFinish.NAVY_PRISM
  val selectedPattern =
    CardPattern.entries.firstOrNull { it.id == patternId } ?: selectedFinish.defaultPattern

  val effectiveNickname =
    nickname.trim().ifBlank {
      if (activeNetwork != CardNetwork.OTHER) "${activeNetwork.label} ${kind.label}"
      else "${kind.label} Card"
    }

  val previewCard =
    CardItem(
      id = existingCard?.id ?: "preview",
      nickname = "",
      issuer = "",
      kind = kind,
      network = activeNetwork,
      number = rawDigits,
      holderName = "",
      expiry = formattedExpiry,
      cvv = cvv,
      finishId = finishId,
      patternId = patternId,
      note = "",
      pinned = pinned,
    )

  val expiryToSaveCheck = if (expiryDigits.isEmpty()) "" else formattedExpiry
  val targetNumberLen = if (activeNetwork == CardNetwork.AMEX) 15 else 16
  val hasValidNumberForSave =
    if (existingCard != null) (rawDigits.length == 4 || rawDigits.length >= targetNumberLen)
    else rawDigits.length >= targetNumberLen
  val hasValidBankIfsc = kind != CardKind.DEBIT || CardFormatter.isValidIfsc(ifscCode)
  val isFormValid =
    hasValidNumberForSave &&
      nickname.trim().isNotEmpty() &&
      CardFormatter.isValidExpiry(expiryToSaveCheck) &&
      (cvv.isEmpty() || cvv.length in 3..4) &&
      hasValidBankIfsc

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
        validationError = "Give this card a name (e.g. HDFC Infinia)."
      }
      !CardFormatter.isValidExpiry(expiryToSave) -> {
        cardFlipped = true
        validationError = "Use MM/YY format for expiry."
      }
      cvv.isNotEmpty() && cvv.length !in 3..4 -> {
        cardFlipped = true
        validationError = "CVV must be 3 or 4 digits."
      }
      kind == CardKind.DEBIT && !CardFormatter.isValidIfsc(ifscCode) -> {
        cardFlipped = true
        validationError = "Enter a valid 11-character IFSC code (e.g. HDFC0001234)."
      }
      else -> {
        val builtCard =
          CardItem(
            id = existingCard?.id ?: UUID.randomUUID().toString(),
            nickname = cleanName,
            issuer = existingCard?.issuer ?: cleanName,
            kind = kind,
            network = activeNetwork,
            number = rawDigits,
            holderName = cleanHolder,
            expiry = expiryToSave,
            cvv = cvv,
            finishId = finishId,
            patternId = patternId,
            note = note.trim(),
            accountNumber = if (kind == CardKind.DEBIT) accountDigits else "",
            ifscCode = if (kind == CardKind.DEBIT) ifscCode else "",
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
        color = Color(0xFF101012),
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
                .background(Color(0xFFFEF2F2))
                .clickable { confirmDelete = true },
            contentAlignment = Alignment.Center,
          ) {
            Icon(
              imageVector = DeckIcons.Trash,
              contentDescription = "Delete card",
              tint = Color(0xFFB91C1C),
              modifier = Modifier.size(16.dp),
            )
          }
        }
        Box(
          modifier =
            Modifier
              .size(36.dp)
              .clip(CircleShape)
              .background(Color(0xFFF1F1F4))
              .clickable(onClick = onDismiss),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = DeckIcons.Close,
            contentDescription = "Close",
            tint = Color(0xFF101012),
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
              haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            },
            onSelectPattern = { id ->
              patternId = id
              cardFlipped = false
              haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            },
            initialTab = initialStyleTab,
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
    // Type selector (Credit / Debit) + Pin toggle chip
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Row(
        modifier =
          Modifier
            .clip(CircleShape)
            .background(Color(0xFFF1F1F4))
            .padding(3.dp),
      ) {
        CardKind.entries.forEach { option ->
          val selected = kind == option
          Box(
            modifier =
              Modifier
                .height(34.dp)
                .clip(CircleShape)
                .then(
                  if (selected) Modifier.shadow(1.dp, CircleShape).background(Color.White)
                  else Modifier,
                )
                .clickable {
                  kind = option
                  haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                }
                .padding(horizontal = 16.dp),
            contentAlignment = Alignment.Center,
          ) {
            Text(
              text = option.label,
              color = if (selected) Color(0xFF101012) else Color(0xFF69696E),
              fontSize = 13.sp,
              fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            )
          }
        }
      }

      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        Row(
          modifier =
            Modifier
              .height(34.dp)
              .clip(CircleShape)
              .background(Color(0xFFF1F1F4))
              .clickable {
                focusManager.clearFocus(force = true)
                keyboardController?.hide()
                showCarrierPicker = true
              }
              .padding(horizontal = 12.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          Text(
            text = activeNetwork.label,
            color = Color(0xFF101012),
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
          )
          Icon(
            imageVector = DeckIcons.ChevronDown,
            contentDescription = "Choose card network",
            tint = Color(0xFF545458),
            modifier = Modifier.size(13.dp),
          )
        }

        Box(
          modifier =
            Modifier
              .height(34.dp)
              .clip(CircleShape)
              .background(if (pinned) Color(0xFF101012) else Color(0xFFF1F1F4))
              .clickable {
                pinned = !pinned
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
              }
              .padding(horizontal = 12.dp),
          contentAlignment = Alignment.Center,
        ) {
          Text(
            text = "Favorite",
            color = if (pinned) Color.White else Color(0xFF656569),
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
          )
        }
      }
    }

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
              .background(Color(0xFFF5F5F7))
              .padding(horizontal = 16.dp),
        ) {
          CleanRowInput(
            label = "Card name",
            value = nickname,
            onValueChange = {
              nickname = it.take(38)
              validationError = null
            },
            placeholder = "e.g. HDFC Infinia",
            fieldDescription = "Card name",
            textStyle = TextStyle(color = Color(0xFF101012), fontSize = 16.sp, fontWeight = FontWeight.SemiBold),
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words, imeAction = ImeAction.Next),
            keyboardActions = KeyboardActions(onNext = { runCatching { numberFocus.requestFocus() } }),
            modifier = Modifier.focusRequester(nameFocus),
          )

          SheetDivider()

          CleanRowInput(
            label = "Card number",
            value = rawDigits,
            onValueChange = { next ->
              val clean = next.filter(Char::isDigit).take(16)
              val prevLen = rawDigits.length
              rawDigits = clean
              validationError = null

              val detected = CardFormatter.detectNetwork(clean)
              if (!networkManuallyChosen && clean.length >= 4 && detected != CardNetwork.OTHER) {
                chosenNetwork = detected
              }

              val effectiveNet = if (networkManuallyChosen) chosenNetwork else detected
              val targetLen = if (effectiveNet == CardNetwork.AMEX) 15 else 16
              // Auto-flip card to the back once full 16 (or 15 Amex) digits are entered
              if (prevLen < targetLen && clean.length == targetLen && !cardFlipped) {
                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                cardFlipped = true
              }
            },
            placeholder = "Full 16 digits or last 4",
            fieldDescription = "Card number",
            textStyle =
              TextStyle(
                color = Color(0xFF101012),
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
              .background(Color(0xFFF5F5F7))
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

            Box(modifier = Modifier.width(1.dp).height(44.dp).background(Color(0xFFE3E3E6)))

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
                  tint = Color(0xFF69696E),
                  modifier = Modifier.size(11.dp),
                )
                Text(
                  text = "Bank account · Locked with fingerprint",
                  color = Color(0xFF69696E),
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
                placeholder = "Optional · Savings account",
                fieldDescription = "Account number",
                textStyle =
                  TextStyle(
                    color = Color(0xFF101012),
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Medium,
                    fontFeatureSettings = "tnum",
                  ),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Next),
              )

              SheetDivider()

              CleanRowInput(
                label = "IFSC code",
                value = ifscCode,
                onValueChange = {
                  ifscCode = CardFormatter.cleanIfsc(it)
                  validationError = null
                },
                placeholder = "Optional · e.g. HDFC0001234",
                fieldDescription = "IFSC code",
                textStyle =
                  TextStyle(
                    color = Color(0xFF101012),
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Medium,
                    letterSpacing = 0.6.sp,
                  ),
                keyboardOptions =
                  KeyboardOptions(
                    capitalization = KeyboardCapitalization.Characters,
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
        color = Color(0xFFA42C3C),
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
            containerColor = Color.Black,
            contentColor = Color.White,
            disabledContainerColor = Color(0xFFE5E5EA),
            disabledContentColor = Color(0xFF919198),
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

  if (showCarrierPicker) {
    ModalBottomSheet(
      onDismissRequest = { showCarrierPicker = false },
      containerColor = Color.White,
      contentColor = Color(0xFF101012),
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
          text = "Card network",
          fontSize = 18.sp,
          fontWeight = FontWeight.SemiBold,
          color = Color(0xFF101012),
          modifier = Modifier.padding(bottom = 6.dp),
        )
        listOf(
          CardNetwork.VISA,
          CardNetwork.MASTERCARD,
          CardNetwork.RUPAY,
          CardNetwork.AMEX,
        ).forEach { net ->
          val isSelected = activeNetwork == net
          Row(
            modifier =
              Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(if (isSelected) Color(0xFF101012) else Color(0xFFF5F5F7))
                .clickable {
                  chosenNetwork = net
                  networkManuallyChosen = true
                  showCarrierPicker = false
                  haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                }
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Text(
              text = net.label,
              color = if (isSelected) Color.White else Color(0xFF101012),
              fontSize = 15.sp,
              fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
            )
            if (isSelected) {
              Icon(
                imageVector = DeckIcons.Check,
                contentDescription = null,
                tint = Color.White,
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
      containerColor = Color.White,
      contentColor = Color(0xFF101012),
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
          color = Color(0xFF101012),
        )
        Text(
          text = "Card ending in ${existingCard.last4} will be removed from your deck.",
          fontSize = 14.sp,
          color = Color(0xFF69696E),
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
                .background(Color(0xFFF1F1F4))
                .clickable { confirmDelete = false },
            contentAlignment = Alignment.Center,
          ) {
            Text(
              text = "Cancel",
              color = Color(0xFF101012),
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
