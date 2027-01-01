package com.deck.wallet.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateContentSize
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
import androidx.compose.foundation.layout.widthIn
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.deck.wallet.ui.theme.DeckPalette
import com.deck.wallet.model.CardFinish
import com.deck.wallet.model.CardKind
import com.deck.wallet.model.CardNetwork
import com.deck.wallet.model.CardPattern
import com.deck.wallet.model.CreditCardCatalog
import com.deck.wallet.model.CreditCardPreset
import com.deck.wallet.model.WalletRegion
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
fun CreditCardSmartPickerRail(
  nickname: String,
  region: WalletRegion,
  onSelectBank: (String) -> Unit,
  onSelectPreset: (CreditCardPreset) -> Unit,
  matchedLabel: String? = null,
  chipBackground: Color = DeckPalette.colors.chipSurface,
  modifier: Modifier = Modifier,
) {
  val colors = DeckPalette.colors
  val haptics = LocalHapticFeedback.current
  val banks = remember(region) { CreditCardCatalog.topBanks(region) }
  val suggestions =
    remember(nickname, region) {
      CreditCardCatalog.suggestionsFor(nickname, region, limit = 10)
    }
  val exactPreset =
    remember(nickname, suggestions) {
      val trimmed = nickname.trim()
      suggestions.firstOrNull { it.displayName.equals(trimmed, ignoreCase = true) }
    }

  val showBanks = nickname.isBlank()
  val showVariants = nickname.isNotBlank() && exactPreset == null && suggestions.isNotEmpty()
  val statusText =
    when {
      exactPreset != null ->
        "Matched · ${exactPreset.bankFullName} · ${exactPreset.network.label} · ${exactPreset.bestFor}"
      !showVariants && matchedLabel != null -> matchedLabel
      else -> null
    }

  if (!showBanks && !showVariants && statusText == null) return

  Column(
    modifier =
      modifier
        .fillMaxWidth()
        .animateContentSize()
        .padding(bottom = 12.dp),
    verticalArrangement = Arrangement.spacedBy(7.dp),
  ) {
    if (showBanks) {
      Text(
        text = "Popular banks",
        color = colors.textMuted,
        fontSize = 11.sp,
        fontWeight = FontWeight.Medium,
      )
      Row(
        modifier =
          Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(7.dp),
      ) {
        banks.forEach { bank ->
          Box(
            modifier =
              Modifier
                .clip(CircleShape)
                .background(chipBackground)
                .clickable {
                  haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                  onSelectBank("$bank ")
                }
                .padding(horizontal = 12.dp, vertical = 7.dp),
          ) {
            Text(
              text = bank,
              color = colors.textPrimary,
              fontSize = 12.sp,
              fontWeight = FontWeight.Medium,
              maxLines = 1,
            )
          }
        }
      }
    } else if (showVariants) {
      Text(
        text = "Card variants",
        color = colors.textMuted,
        fontSize = 11.sp,
        fontWeight = FontWeight.Medium,
      )
      Row(
        modifier =
          Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        suggestions.forEach { preset ->
          Row(
            modifier =
              Modifier
                .clip(RoundedCornerShape(12.dp))
                .background(chipBackground)
                .clickable {
                  haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                  onSelectPreset(preset)
                }
                .padding(horizontal = 11.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Box(
              modifier =
                Modifier
                  .size(11.dp)
                  .clip(CircleShape)
                  .background(
                    Brush.linearGradient(
                      listOf(preset.finish.baseColor, preset.finish.secondaryColor),
                    ),
                  )
                  .border(
                    width = 0.8.dp,
                    color = if (colors.isDark) Color.White.copy(alpha = 0.24f) else Color.Black.copy(alpha = 0.12f),
                    shape = CircleShape,
                  ),
            )
            Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
              Text(
                text = preset.displayName,
                color = colors.textPrimary,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
              )
              Text(
                text = "${preset.network.label} · ${preset.bestFor}",
                color = colors.textMuted,
                fontSize = 10.5.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.widthIn(max = 176.dp),
              )
            }
          }
        }
      }
    } else if (statusText != null) {
      Text(
        text = statusText,
        color = colors.textMuted,
        fontSize = 11.sp,
        fontWeight = FontWeight.Medium,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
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
  customCoverLocked: Boolean = false,
  onAddCustomPhotoClick: (() -> Unit)? = null,
  onTabChanged: ((CardStyleTab) -> Unit)? = null,
) {
  val colors = DeckPalette.colors
  var activeTab by remember { mutableStateOf(initialTab) }
  val hasCustomCover = !customFrontImageId.isNullOrBlank()

  Column(
    modifier = Modifier.fillMaxWidth(),
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    Row(
      horizontalArrangement = Arrangement.spacedBy(8.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      // Preset front styling segmented pill: Color | Pattern
      Row(
        modifier =
          Modifier
            .clip(CircleShape)
            .background(tabContainerColor)
            .padding(3.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
      ) {
        CardStyleTab.entries.forEach { tab ->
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

      // Dedicated sibling pill: tapping opens the photo source bottom sheet directly
      if (onAddCustomPhotoClick != null) {
        Row(
          modifier =
            Modifier
              .height(34.dp)
              .clip(CircleShape)
              .background(if (hasCustomCover) colors.surface else tabContainerColor)
              .then(
                if (hasCustomCover) {
                  Modifier.border(0.8.dp, colors.coral.copy(alpha = 0.55f), CircleShape)
                } else {
                  Modifier
                },
              )
              .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
              ) { onAddCustomPhotoClick() }
              .padding(horizontal = 13.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Icon(
            imageVector = DeckIcons.Camera,
            contentDescription = if (hasCustomCover) "Edit card cover" else "Add card cover",
            tint = if (hasCustomCover) colors.textPrimary else colors.textSecondary,
            modifier = Modifier.size(14.dp),
          )
          Text(
            text = if (hasCustomCover) "Edit cover" else "Cover",
            color = if (hasCustomCover) colors.textPrimary else colors.textSecondary,
            fontSize = 12.sp,
            fontWeight = if (hasCustomCover) FontWeight.SemiBold else FontWeight.Medium,
          )
          if (customCoverLocked && !hasCustomCover) {
            Text(
              text = "Pro",
              fontSize = 10.sp,
              fontWeight = FontWeight.SemiBold,
              color = colors.coral,
              modifier =
                Modifier
                  .clip(CircleShape)
                  .background(colors.coralTint)
                  .padding(horizontal = 6.dp, vertical = 1.dp),
            )
          }
        }
      }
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
