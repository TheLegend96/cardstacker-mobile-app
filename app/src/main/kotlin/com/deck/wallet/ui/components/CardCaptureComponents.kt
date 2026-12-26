package com.deck.wallet.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.deck.wallet.ui.theme.DeckPalette
import com.deck.wallet.model.CardFinish
import com.deck.wallet.model.CardKind
import com.deck.wallet.model.CardNetwork
import com.deck.wallet.model.CardPattern
import com.deck.wallet.model.defaultPattern
import com.deck.wallet.model.displayLabel
import com.deck.wallet.ui.theme.DeckIcons

val CARD_CARRIER_CHOICES =
  listOf(
    CardNetwork.VISA,
    CardNetwork.MASTERCARD,
    CardNetwork.RUPAY,
    CardNetwork.AMEX,
  )

@Composable
fun CarrierSelectorRow(
  selected: CardNetwork,
  onSelect: (CardNetwork) -> Unit,
  unselectedBg: Color = DeckPalette.colors.chipSurface,
) {
  val colors = DeckPalette.colors
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    CARD_CARRIER_CHOICES.forEach { net ->
      val active = selected == net
      Box(
        modifier =
          Modifier
            .weight(1f)
            .height(36.dp)
            .clip(CircleShape)
            .background(if (active) colors.primaryAction else unselectedBg)
            .clickable { onSelect(net) },
        contentAlignment = Alignment.Center,
      ) {
        Text(
          text = net.label,
          color = if (active) colors.onPrimaryAction else colors.textSecondary,
          fontSize = 12.sp,
          fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
          maxLines = 1,
        )
      }
    }
  }
}

@Composable
fun CleanRowInput(
  label: String,
  value: String,
  onValueChange: (String) -> Unit,
  placeholder: String,
  fieldDescription: String,
  textStyle: TextStyle,
  keyboardOptions: KeyboardOptions,
  modifier: Modifier = Modifier,
  keyboardActions: KeyboardActions = KeyboardActions.Default,
  visualTransformation: VisualTransformation = VisualTransformation.None,
  errorMessage: String? = null,
  onFocusChange: (Boolean) -> Unit = {},
  trailingLabelContent: (@Composable () -> Unit)? = null,
) {
  val hasError = !errorMessage.isNullOrBlank()
  val colors = DeckPalette.colors
  Column(
    modifier = modifier.fillMaxWidth().padding(vertical = 11.dp),
    verticalArrangement = Arrangement.spacedBy(2.dp),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        Text(
          text = label,
          color = if (hasError) colors.negative else colors.textSecondary,
          fontSize = 12.sp,
          fontWeight = FontWeight.Medium,
        )
        if (hasError) {
          Canvas(
            modifier = Modifier.size(16.dp),
            onDraw = {
              val w = size.width
              val h = size.height
              drawCircle(color = Color(0xFFDC2626))
              drawLine(
                color = Color.White,
                start = Offset(w * 0.5f, h * 0.25f),
                end = Offset(w * 0.5f, h * 0.56f),
                strokeWidth = 1.8.dp.toPx(),
                cap = StrokeCap.Round,
              )
              drawCircle(
                color = Color.White,
                radius = 1.05.dp.toPx(),
                center = Offset(w * 0.5f, h * 0.74f),
              )
            },
          )
        }
      }
      if (trailingLabelContent != null) {
        trailingLabelContent()
      }
    }

    BasicTextField(
      value = value,
      onValueChange = onValueChange,
      singleLine = true,
      textStyle = textStyle,
      cursorBrush = SolidColor(if (hasError) colors.negative else colors.textPrimary),
      keyboardOptions = keyboardOptions,
      keyboardActions = keyboardActions,
      visualTransformation = visualTransformation,
      modifier =
        Modifier
          .fillMaxWidth()
          .onFocusChanged { onFocusChange(it.isFocused) }
          .semantics { contentDescription = fieldDescription },
      decorationBox = { innerTextField ->
        Box(modifier = Modifier.fillMaxWidth()) {
          if (value.isEmpty()) {
            Text(
              text = placeholder,
              style = textStyle.copy(color = colors.textMuted, fontWeight = FontWeight.Normal),
            )
          }
          innerTextField()
        }
      },
    )

    if (hasError) {
      Text(
        text = errorMessage.orEmpty(),
        color = colors.negative,
        fontSize = 11.sp,
        fontWeight = FontWeight.Medium,
      )
    }
  }
}

internal fun expiryFieldError(
  expiryDigits: String,
  isFocused: Boolean,
): String? {
  if (expiryDigits.isEmpty()) return null
  if (expiryDigits.length >= 2) {
    val month = expiryDigits.take(2).toIntOrNull() ?: 0
    if (month !in 1..12) return "Enter month 01–12"
  }
  if (expiryDigits.length < 4) {
    return if (!isFocused) "Finish MM/YY" else null
  }
  val formatted = com.deck.wallet.model.CardFormatter.formatExpiryInput(expiryDigits)
  return if (com.deck.wallet.model.CardFormatter.isValidExpiry(formatted)) null else "Use MM/YY"
}

internal fun cvvFieldError(
  cvvDigits: String,
  requiredLen: Int,
  isFocused: Boolean,
): String? {
  if (cvvDigits.isEmpty() || cvvDigits.length >= requiredLen) return null
  return if (!isFocused) "Enter $requiredLen digits" else null
}

private val BEST_FOR_CATEGORIES =
  listOf(
    "Travel & lounges",
    "Dining & food",
    "Online shopping",
    "Groceries",
    "Fuel & commute",
    "Bills & utilities",
    "Movies & events",
    "Everyday UPI",
    "Zero forex",
    "Cashback & rewards",
  )

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun BestForPickerRow(
  value: String,
  onValueChange: (String) -> Unit,
  fieldDescription: String = "Best for note",
  modifier: Modifier = Modifier,
) {
  var showSheet by remember { mutableStateOf(false) }
  val focusManager = LocalFocusManager.current
  val keyboardController = LocalSoftwareKeyboardController.current
  val colors = DeckPalette.colors

  fun hideKeyboard() {
    focusManager.clearFocus(force = true)
    keyboardController?.hide()
  }

  Row(
    modifier =
      modifier
        .fillMaxWidth()
        .clickable {
          hideKeyboard()
          showSheet = true
        }
        .padding(vertical = 11.dp)
        .semantics { contentDescription = fieldDescription },
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.SpaceBetween,
  ) {
    Column(
      modifier = Modifier.weight(1f),
      verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
      Text(
        text = "Best for (optional)",
        color = colors.textSecondary,
        fontSize = 12.sp,
        fontWeight = FontWeight.Medium,
      )
      Text(
        text = value.ifBlank { "Choose a category" },
        color = if (value.isBlank()) colors.textMuted else colors.textPrimary,
        fontSize = 15.sp,
        fontWeight = if (value.isBlank()) FontWeight.Normal else FontWeight.Medium,
      )
    }
    Box(
      modifier =
        Modifier
          .padding(start = 8.dp)
          .size(30.dp)
          .clip(CircleShape)
          .background(colors.chipSurface),
      contentAlignment = Alignment.Center,
    ) {
      Icon(
        imageVector = DeckIcons.ChevronDown,
        contentDescription = "Choose category",
        tint = colors.textPrimary,
        modifier = Modifier.size(16.dp),
      )
    }
  }

  if (showSheet) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var showCustomInput by remember(value) {
      mutableStateOf(value.isNotBlank() && value !in BEST_FOR_CATEGORIES)
    }
    var customDraft by remember(value) { mutableStateOf(value) }

    ModalBottomSheet(
      onDismissRequest = {
        hideKeyboard()
        showSheet = false
      },
      sheetState = sheetState,
      containerColor = colors.surface,
      contentColor = colors.textPrimary,
      shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
    ) {
      Column(
        modifier =
          Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp)
            .padding(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = "Best for",
            color = colors.textPrimary,
            fontSize = 19.sp,
            fontWeight = FontWeight.SemiBold,
          )
          if (value.isNotBlank()) {
            TextButton(
              onClick = {
                hideKeyboard()
                onValueChange("")
                showSheet = false
              },
            ) {
              Text("Clear", color = colors.textSecondary, fontSize = 14.sp, fontWeight = FontWeight.Medium)
            }
          }
        }

        FlowRow(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          BEST_FOR_CATEGORIES.forEach { category ->
            val selected = value == category
            Box(
              modifier =
                Modifier
                  .clip(CircleShape)
                  .background(if (selected) colors.primaryAction else colors.raised)
                  .border(1.dp, if (selected) colors.primaryAction else colors.borderSubtle, CircleShape)
                  .clickable {
                    hideKeyboard()
                    onValueChange(category)
                    showSheet = false
                  }
                  .padding(horizontal = 14.dp, vertical = 9.dp),
            ) {
              Text(
                text = category,
                color = if (selected) colors.onPrimaryAction else colors.textPrimary,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
              )
            }
          }
        }

        if (!showCustomInput) {
          Row(
            modifier =
              Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(colors.raised)
                .border(1.dp, colors.borderSubtle, RoundedCornerShape(14.dp))
                .clickable { showCustomInput = true }
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Text(
              text = "Write a custom note…",
              color = colors.textSecondary,
              fontSize = 14.sp,
              fontWeight = FontWeight.Medium,
            )
            Text(
              text = "+",
              color = colors.textPrimary,
              fontSize = 16.sp,
              fontWeight = FontWeight.Medium,
            )
          }
        } else {
          Row(
            modifier =
              Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(colors.raised)
                .border(1.dp, colors.borderSubtle, RoundedCornerShape(14.dp))
                .padding(start = 14.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            BasicTextField(
              value = customDraft,
              onValueChange = { customDraft = it.take(36) },
              singleLine = true,
              textStyle = TextStyle(color = colors.textPrimary, fontSize = 15.sp, fontWeight = FontWeight.Medium),
              cursorBrush = SolidColor(colors.textPrimary),
              modifier = Modifier.weight(1f),
              decorationBox = { inner ->
                if (customDraft.isEmpty()) {
                  Text("e.g. Airport lounge, Forex", color = colors.textMuted, fontSize = 15.sp)
                }
                inner()
              },
            )
            Box(
              modifier =
                Modifier
                  .clip(CircleShape)
                  .background(colors.primaryAction)
                  .clickable {
                    hideKeyboard()
                    onValueChange(customDraft.trim())
                    showSheet = false
                  }
                  .padding(horizontal = 14.dp, vertical = 8.dp),
            ) {
              Text("Save", color = colors.onPrimaryAction, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            }
          }
        }
      }
    }
  }
}

@Composable
fun SheetDivider() {
  Box(
    modifier =
      Modifier
        .fillMaxWidth()
        .height(1.dp)
        .background(DeckPalette.colors.hairline),
  )
}

enum class CardStyleTab(val label: String) {
  COLOR("Color"),
  PATTERN("Pattern"),
  BACK("Back"),
}

@Composable
fun CardStyleCustomizer(
  finish: CardFinish,
  selectedPattern: CardPattern,
  onSelectFinish: (String) -> Unit,
  onSelectPattern: (String) -> Unit,
  initialTab: CardStyleTab = CardStyleTab.COLOR,
  tabContainerColor: Color = DeckPalette.colors.chipSurface,
  patternChipIdleColor: Color = DeckPalette.colors.raised,
  customFrontImageId: String? = null,
  onAddCustomPhotoClick: (() -> Unit)? = null,
  backFinishId: String? = null,
  customBackColorArgb: Long? = null,
  matchedPhotoColorArgb: Long? = null,
  onSelectBackFinish: ((String?) -> Unit)? = null,
  onSelectCustomBackColor: ((Long?) -> Unit)? = null,
  onTabChanged: ((CardStyleTab) -> Unit)? = null,
) {
  val colors = DeckPalette.colors
  var activeTab by remember { mutableStateOf(initialTab) }
  val availableTabs =
    remember(onSelectBackFinish) {
      if (onSelectBackFinish != null) CardStyleTab.entries
      else listOf(CardStyleTab.COLOR, CardStyleTab.PATTERN)
    }

  Column(
    modifier = Modifier.fillMaxWidth(),
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    Row(
      modifier =
        Modifier
          .clip(CircleShape)
          .background(tabContainerColor)
          .padding(3.dp),
      horizontalArrangement = Arrangement.spacedBy(2.dp),
    ) {
      availableTabs.forEach { tab ->
        val selected = activeTab == tab
        Box(
          modifier =
            Modifier
              .height(28.dp)
              .clip(CircleShape)
              .then(
                if (selected) Modifier.shadow(1.dp, CircleShape).background(colors.surface)
                else Modifier,
              )
              .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
              ) {
                activeTab = tab
                onTabChanged?.invoke(tab)
              }
              .padding(horizontal = 14.dp),
          contentAlignment = Alignment.Center,
        ) {
          Text(
            text = tab.label,
            color = if (selected) colors.textPrimary else colors.textSecondary,
            fontSize = 12.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
          )
        }
      }
    }

    val helperHint =
      when {
        activeTab == CardStyleTab.BACK -> "Choose back card background color"
        activeTab == CardStyleTab.COLOR && !customFrontImageId.isNullOrBlank() ->
          "Custom front photo active · Tap thumbnail to change"
        else -> null
      }
    if (helperHint != null) {
      Text(
        text = helperHint,
        fontSize = 11.sp,
        color = colors.textMuted,
      )
    }

    AnimatedContent(
      targetState = activeTab,
      transitionSpec = { fadeIn() togetherWith fadeOut() },
      label = "card_style_tab",
    ) { tab ->
      when (tab) {
        CardStyleTab.COLOR -> {
          FinishSwatchRail(
            selectedFinishId = finish.id,
            onSelectFinish = onSelectFinish,
            customFrontImageId = customFrontImageId,
            onAddCustomPhotoClick = onAddCustomPhotoClick,
          )
        }
        CardStyleTab.PATTERN -> {
          PatternSwatchRail(
            finish = finish,
            selectedPatternId = selectedPattern.id,
            onSelectPattern = onSelectPattern,
            chipIdleColor = patternChipIdleColor,
          )
        }
        CardStyleTab.BACK -> {
          BackColorSwatchRail(
            frontFinish = finish,
            backFinishId = backFinishId,
            customBackColorArgb = customBackColorArgb,
            matchedPhotoColorArgb = matchedPhotoColorArgb,
            onSelectBackFinish = onSelectBackFinish ?: {},
            onSelectCustomBackColor = onSelectCustomBackColor ?: {},
          )
        }
      }
    }
  }
}

@Composable
fun PatternSwatchRail(
  finish: CardFinish,
  selectedPatternId: String,
  onSelectPattern: (String) -> Unit,
  chipIdleColor: Color = DeckPalette.colors.raised,
) {
  val colors = DeckPalette.colors
  Row(
    modifier =
      Modifier
        .fillMaxWidth()
        .horizontalScroll(rememberScrollState())
        .padding(horizontal = 2.dp),
    horizontalArrangement = Arrangement.spacedBy(8.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    CardPattern.entries.forEach { pattern ->
      val selected = pattern.id == selectedPatternId
      Row(
        modifier =
          Modifier
            .height(32.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(if (selected) colors.surface else chipIdleColor)
            .border(
              width = if (selected) 1.5.dp else 0.75.dp,
              color = if (selected) colors.textPrimary else colors.borderSubtle,
              shape = RoundedCornerShape(10.dp),
            )
            .clickable { onSelectPattern(pattern.id) }
            .padding(start = 6.dp, end = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(7.dp),
      ) {
        CardPatternThumbnail(finish = finish, pattern = pattern)
        Text(
          text = pattern.label,
          color = colors.textPrimary,
          fontSize = 12.sp,
          fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
        )
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CardKindAndNetworkRow(
  kind: CardKind,
  activeNetwork: CardNetwork,
  onSelectKind: (CardKind) -> Unit,
  onSelectNetwork: (CardNetwork) -> Unit,
  surfaceBg: Color = DeckPalette.colors.chipSurface,
  trailingAction: (@Composable () -> Unit)? = null,
) {
  val haptics = LocalHapticFeedback.current
  val focusManager = LocalFocusManager.current
  val keyboardController = LocalSoftwareKeyboardController.current
  val colors = DeckPalette.colors
  var showCarrierPicker by remember { mutableStateOf(false) }

  Row(
    modifier = Modifier.fillMaxWidth(),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.SpaceBetween,
  ) {
    Row(
      modifier =
        Modifier
          .clip(CircleShape)
          .background(surfaceBg)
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
                if (selected) Modifier.shadow(1.dp, CircleShape).background(colors.surface)
                else Modifier,
              )
              .clickable {
                onSelectKind(option)
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
              }
              .padding(horizontal = 16.dp),
          contentAlignment = Alignment.Center,
        ) {
          Text(
            text = option.displayLabel(DeckPalette.region),
            color = if (selected) colors.textPrimary else colors.textSecondary,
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
            .background(surfaceBg)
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
          color = colors.textPrimary,
          fontSize = 12.sp,
          fontWeight = FontWeight.Medium,
        )
        Icon(
          imageVector = DeckIcons.ChevronDown,
          contentDescription = "Choose card network",
          tint = colors.textSecondary,
          modifier = Modifier.size(13.dp),
        )
      }

      trailingAction?.invoke()
    }
  }

  if (showCarrierPicker) {
    ModalBottomSheet(
      onDismissRequest = { showCarrierPicker = false },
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
          text = "Card network",
          fontSize = 18.sp,
          fontWeight = FontWeight.SemiBold,
          color = colors.textPrimary,
          modifier = Modifier.padding(bottom = 6.dp),
        )
        DeckPalette.region.preferredNetworks.forEach { net ->
          val isSelected = activeNetwork == net
          Row(
            modifier =
              Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(if (isSelected) colors.primaryAction else colors.raised)
                .clickable {
                  onSelectNetwork(net)
                  showCarrierPicker = false
                  haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                }
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Text(
              text = net.label,
              color = if (isSelected) colors.onPrimaryAction else colors.textPrimary,
              fontSize = 15.sp,
              fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
            )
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
}

@Composable
fun FinishSwatchRail(
  selectedFinishId: String,
  onSelectFinish: (String) -> Unit,
  customFrontImageId: String? = null,
  onAddCustomPhotoClick: (() -> Unit)? = null,
) {
  val colors = DeckPalette.colors
  Row(
    modifier =
      Modifier
        .fillMaxWidth()
        .horizontalScroll(rememberScrollState())
        .padding(horizontal = 2.dp),
    horizontalArrangement = Arrangement.spacedBy(10.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    // Optional custom card front photo trigger placed FIRST at the beginning of colors
    if (onAddCustomPhotoClick != null) {
      val hasCustomPhoto = !customFrontImageId.isNullOrBlank()
      val customBitmap = rememberCardFrontBitmap(customFrontImageId)
      Box(
        modifier =
          Modifier
            .size(30.dp)
            .clip(CircleShape)
            .then(
              if (hasCustomPhoto) Modifier.border(2.dp, colors.textPrimary, CircleShape)
              else Modifier,
            )
            .clickable(
              interactionSource = remember { MutableInteractionSource() },
              indication = null,
            ) { onAddCustomPhotoClick() }
            .padding(if (hasCustomPhoto) 3.dp else 2.dp),
        contentAlignment = Alignment.Center,
      ) {
        if (hasCustomPhoto && customBitmap != null) {
          androidx.compose.foundation.Image(
            bitmap = customBitmap,
            contentDescription = "Custom card photo",
            contentScale = androidx.compose.ui.layout.ContentScale.Crop,
            modifier =
              Modifier
                .size(24.dp)
                .clip(CircleShape)
                .border(1.dp, colors.borderSubtle, CircleShape),
          )
        } else {
          Box(
            modifier =
              Modifier
                .size(24.dp)
                .clip(CircleShape)
                .background(colors.chipSurface)
                .border(1.dp, colors.borderSubtle, CircleShape),
            contentAlignment = Alignment.Center,
          ) {
            Icon(
              imageVector = DeckIcons.Plus,
              contentDescription = "Add custom card photo",
              tint = colors.textPrimary,
              modifier = Modifier.size(13.dp),
            )
          }
        }
      }
    }

    CardFinish.entries.forEach { finish ->
      val selected = customFrontImageId == null && finish.id == selectedFinishId
      Box(
        modifier =
          Modifier
            .size(30.dp)
            .clip(CircleShape)
            .then(
              if (selected) Modifier.border(2.dp, colors.textPrimary, CircleShape)
              else Modifier,
            )
            .clickable(
              interactionSource = remember { MutableInteractionSource() },
              indication = null,
            ) { onSelectFinish(finish.id) }
            .padding(if (selected) 3.dp else 2.dp),
        contentAlignment = Alignment.Center,
      ) {
        FinishSwatchDot(finish = finish, sizeDp = 24)
      }
    }
  }
}

@Composable
fun BackColorSwatchRail(
  frontFinish: CardFinish,
  backFinishId: String?,
  customBackColorArgb: Long?,
  matchedPhotoColorArgb: Long?,
  onSelectBackFinish: (String?) -> Unit,
  onSelectCustomBackColor: (Long?) -> Unit,
) {
  var showCustomBackDialog by remember { mutableStateOf(false) }
  val colors = DeckPalette.colors

  Row(
    modifier =
      Modifier
        .fillMaxWidth()
        .horizontalScroll(rememberScrollState())
        .padding(horizontal = 2.dp),
    horizontalArrangement = Arrangement.spacedBy(10.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    // 1. Custom shade picker button first
    val hasCustomManualColor = customBackColorArgb != null && customBackColorArgb != matchedPhotoColorArgb
    Box(
      modifier =
        Modifier
          .size(30.dp)
          .clip(CircleShape)
          .then(
            if (hasCustomManualColor) Modifier.border(2.dp, colors.textPrimary, CircleShape)
            else Modifier,
          )
          .clickable(
            interactionSource = remember { MutableInteractionSource() },
            indication = null,
          ) { showCustomBackDialog = true }
          .padding(if (hasCustomManualColor) 3.dp else 2.dp),
      contentAlignment = Alignment.Center,
    ) {
      val fillBrush =
        if (hasCustomManualColor && customBackColorArgb != null) {
          Brush.linearGradient(listOf(Color(customBackColorArgb), Color(customBackColorArgb)))
        } else {
          Brush.sweepGradient(
            listOf(
              Color(0xFFE5484D),
              Color(0xFFF5A623),
              Color(0xFF34C759),
              Color(0xFF2E6CE6),
              Color(0xFF8E4EC6),
              Color(0xFFE5484D),
            ),
          )
        }
      Box(
        modifier =
          Modifier
            .size(24.dp)
            .clip(CircleShape)
            .background(fillBrush)
            .border(1.dp, colors.borderSubtle, CircleShape),
        contentAlignment = Alignment.Center,
      ) {
        if (!hasCustomManualColor) {
          Box(
            modifier =
              Modifier
                .size(10.dp)
                .clip(CircleShape)
                .background(colors.surface),
          )
        }
      }
    }

    // 2. Auto-matched dominant photo color dot (when a captured photo provided one)
    if (matchedPhotoColorArgb != null) {
      val selected = customBackColorArgb == matchedPhotoColorArgb
      Box(
        modifier =
          Modifier
            .size(30.dp)
            .clip(CircleShape)
            .then(
              if (selected) Modifier.border(2.dp, colors.textPrimary, CircleShape)
              else Modifier,
            )
            .clickable { onSelectCustomBackColor(matchedPhotoColorArgb) }
            .padding(if (selected) 3.dp else 2.dp),
        contentAlignment = Alignment.Center,
      ) {
        Box(
          modifier =
            Modifier
              .size(24.dp)
              .clip(CircleShape)
              .background(Color(matchedPhotoColorArgb))
              .border(1.dp, colors.borderSubtle, CircleShape),
        )
      }
    }

    // 3. All 16 CardFinish presets as manual back color options
    val activeBackPresetId = backFinishId ?: frontFinish.id
    CardFinish.entries.forEach { finish ->
      val selected = customBackColorArgb == null && finish.id == activeBackPresetId
      Box(
        modifier =
          Modifier
            .size(30.dp)
            .clip(CircleShape)
            .then(
              if (selected) Modifier.border(2.dp, colors.textPrimary, CircleShape)
              else Modifier,
            )
            .clickable {
              onSelectCustomBackColor(null)
              onSelectBackFinish(if (finish.id == frontFinish.id) null else finish.id)
            }
            .padding(if (selected) 3.dp else 2.dp),
        contentAlignment = Alignment.Center,
      ) {
        FinishSwatchDot(finish = finish, sizeDp = 24)
      }
    }
  }

  if (showCustomBackDialog) {
    CustomBackColorPickerDialog(
      initialArgb =
        customBackColorArgb
          ?: matchedPhotoColorArgb
          ?: (frontFinish.baseColor.toArgb().toLong() and 0xFFFFFFFFL),
      onDismiss = { showCustomBackDialog = false },
      onApply = { chosenArgb ->
        showCustomBackDialog = false
        onSelectCustomBackColor(chosenArgb)
      },
    )
  }
}

@Composable
private fun CustomBackColorPickerDialog(
  initialArgb: Long,
  onDismiss: () -> Unit,
  onApply: (Long) -> Unit,
) {
  val initialHsv =
    remember(initialArgb) {
      FloatArray(3).also { hsv ->
        android.graphics.Color.colorToHSV((initialArgb and 0xFFFFFFFFL).toInt(), hsv)
      }
    }
  var hue by remember { mutableFloatStateOf(initialHsv[0]) }
  var sat by remember { mutableFloatStateOf(initialHsv[1].coerceIn(0.05f, 1f)) }
  var value by remember { mutableFloatStateOf(initialHsv[2].coerceIn(0.08f, 0.96f)) }

  val currentColorInt =
    remember(hue, sat, value) {
      android.graphics.Color.HSVToColor(floatArrayOf(hue, sat, value))
    }
  val currentColorArgb = 0xFF000000L or (currentColorInt.toLong() and 0x00FFFFFFL)

  val colors = DeckPalette.colors
  androidx.compose.ui.window.Dialog(onDismissRequest = onDismiss) {
    Column(
      modifier =
        Modifier
          .fillMaxWidth()
          .clip(RoundedCornerShape(22.dp))
          .background(colors.surface)
          .padding(20.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Text(
          text = "Back color",
          fontSize = 17.sp,
          fontWeight = FontWeight.SemiBold,
          color = colors.textPrimary,
        )
        Box(
          modifier =
            Modifier
              .size(28.dp)
              .clip(CircleShape)
              .background(Color(currentColorArgb))
              .border(1.dp, colors.borderSubtle, CircleShape),
        )
      }

      Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(text = "Hue", fontSize = 12.sp, color = colors.textSecondary)
        androidx.compose.material3.Slider(
          value = hue,
          onValueChange = { hue = it },
          valueRange = 0f..360f,
          colors =
            androidx.compose.material3.SliderDefaults.colors(
              thumbColor = colors.primaryAction,
              activeTrackColor = colors.primaryAction,
            ),
        )
        Text(text = "Richness", fontSize = 12.sp, color = colors.textSecondary)
        androidx.compose.material3.Slider(
          value = sat,
          onValueChange = { sat = it },
          valueRange = 0f..1f,
          colors =
            androidx.compose.material3.SliderDefaults.colors(
              thumbColor = colors.primaryAction,
              activeTrackColor = colors.primaryAction,
            ),
        )
        Text(text = "Brightness", fontSize = 12.sp, color = colors.textSecondary)
        androidx.compose.material3.Slider(
          value = value,
          onValueChange = { value = it },
          valueRange = 0.06f..0.96f,
          colors =
            androidx.compose.material3.SliderDefaults.colors(
              thumbColor = colors.primaryAction,
              activeTrackColor = colors.primaryAction,
            ),
        )
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        androidx.compose.material3.Button(
          onClick = onDismiss,
          shape = CircleShape,
          colors =
            androidx.compose.material3.ButtonDefaults.buttonColors(
              containerColor = colors.chipSurface,
              contentColor = colors.textPrimary,
            ),
          modifier = Modifier.weight(1f).height(44.dp),
        ) {
          Text(text = "Cancel", fontSize = 13.sp, fontWeight = FontWeight.Medium)
        }
        androidx.compose.material3.Button(
          onClick = { onApply(currentColorArgb) },
          shape = CircleShape,
          colors =
            androidx.compose.material3.ButtonDefaults.buttonColors(
              containerColor = colors.primaryAction,
              contentColor = colors.onPrimaryAction,
            ),
          modifier = Modifier.weight(1.3f).height(44.dp),
        ) {
          Text(text = "Apply", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
        }
      }
    }
  }
}

@Composable
fun FinishSwatchDot(finish: CardFinish, sizeDp: Int) {
  val swatchBrush =
    if (finish == CardFinish.COPPER) {
      Brush.linearGradient(listOf(Color(0xFFE05724), Color(0xFFB83E4C), Color(0xFF283593)))
    } else {
      Brush.linearGradient(listOf(finish.secondaryColor, finish.baseColor))
    }
  Box(
    modifier =
      Modifier
        .size(sizeDp.dp)
        .clip(CircleShape)
        .background(swatchBrush)
        .border(1.dp, Color.Black.copy(alpha = 0.14f), CircleShape),
  )
}
