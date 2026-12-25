package com.deck.wallet.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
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
import com.deck.wallet.model.CardFinish
import com.deck.wallet.model.CardKind
import com.deck.wallet.model.CardNetwork
import com.deck.wallet.model.CardPattern
import com.deck.wallet.model.defaultPattern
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
  unselectedBg: Color = Color(0xFFF1F1F4),
) {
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
            .background(if (active) Color(0xFF101012) else unselectedBg)
            .clickable { onSelect(net) },
        contentAlignment = Alignment.Center,
      ) {
        Text(
          text = net.label,
          color = if (active) Color.White else Color(0xFF5A5A60),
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
) {
  Column(
    modifier = modifier.fillMaxWidth().padding(vertical = 11.dp),
    verticalArrangement = Arrangement.spacedBy(2.dp),
  ) {
    Text(
      text = label,
      color = Color(0xFF69696E),
      fontSize = 12.sp,
      fontWeight = FontWeight.Medium,
    )

    BasicTextField(
      value = value,
      onValueChange = onValueChange,
      singleLine = true,
      textStyle = textStyle,
      cursorBrush = SolidColor(Color(0xFF101012)),
      keyboardOptions = keyboardOptions,
      keyboardActions = keyboardActions,
      visualTransformation = visualTransformation,
      modifier = Modifier.fillMaxWidth().semantics { contentDescription = fieldDescription },
      decorationBox = { innerTextField ->
        Box(modifier = Modifier.fillMaxWidth()) {
          if (value.isEmpty()) {
            Text(
              text = placeholder,
              style = textStyle.copy(color = Color(0xFF919198), fontWeight = FontWeight.Normal),
            )
          }
          innerTextField()
        }
      },
    )
  }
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
        color = Color(0xFF69696E),
        fontSize = 12.sp,
        fontWeight = FontWeight.Medium,
      )
      Text(
        text = value.ifBlank { "Choose a category" },
        color = if (value.isBlank()) Color(0xFF919198) else Color(0xFF101012),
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
          .background(Color(0xFFF0F0F4)),
      contentAlignment = Alignment.Center,
    ) {
      Icon(
        imageVector = DeckIcons.ChevronDown,
        contentDescription = "Choose category",
        tint = Color(0xFF171718),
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
      containerColor = Color(0xFFF6F6F8),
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
            color = Color(0xFF111216),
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
              Text("Clear", color = Color(0xFF646873), fontSize = 14.sp, fontWeight = FontWeight.Medium)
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
                  .background(if (selected) Color(0xFF111216) else Color.White)
                  .border(1.dp, if (selected) Color(0xFF111216) else Color(0x14000000), CircleShape)
                  .clickable {
                    hideKeyboard()
                    onValueChange(category)
                    showSheet = false
                  }
                  .padding(horizontal = 14.dp, vertical = 9.dp),
            ) {
              Text(
                text = category,
                color = if (selected) Color.White else Color(0xFF171718),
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
                .background(Color.White)
                .border(1.dp, Color(0x12000000), RoundedCornerShape(14.dp))
                .clickable { showCustomInput = true }
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Text(
              text = "Write a custom note…",
              color = Color(0xFF646873),
              fontSize = 14.sp,
              fontWeight = FontWeight.Medium,
            )
            Text(
              text = "+",
              color = Color(0xFF111216),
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
                .background(Color.White)
                .border(1.dp, Color(0x1A000000), RoundedCornerShape(14.dp))
                .padding(start = 14.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            BasicTextField(
              value = customDraft,
              onValueChange = { customDraft = it.take(36) },
              singleLine = true,
              textStyle = TextStyle(color = Color(0xFF101012), fontSize = 15.sp, fontWeight = FontWeight.Medium),
              cursorBrush = SolidColor(Color(0xFF101012)),
              modifier = Modifier.weight(1f),
              decorationBox = { inner ->
                if (customDraft.isEmpty()) {
                  Text("e.g. Airport lounge, Forex", color = Color(0xFF919198), fontSize = 15.sp)
                }
                inner()
              },
            )
            Box(
              modifier =
                Modifier
                  .clip(CircleShape)
                  .background(Color(0xFF111216))
                  .clickable {
                    hideKeyboard()
                    onValueChange(customDraft.trim())
                    showSheet = false
                  }
                  .padding(horizontal = 14.dp, vertical = 8.dp),
            ) {
              Text("Save", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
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
        .background(Color(0xFFE3E3E6)),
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
  tabContainerColor: Color = Color(0xFFF1F1F4),
  patternChipIdleColor: Color = Color(0xFFF3F3F6),
  customFrontImageId: String? = null,
  onAddCustomPhotoClick: (() -> Unit)? = null,
) {
  var activeTab by remember { mutableStateOf(initialTab) }

  Column(
    modifier = Modifier.fillMaxWidth(),
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.spacedBy(10.dp),
  ) {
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
                if (selected) Modifier.shadow(1.dp, CircleShape).background(Color.White)
                else Modifier,
              )
              .clickable { activeTab = tab }
              .padding(horizontal = 14.dp),
          contentAlignment = Alignment.Center,
        ) {
          Text(
            text = tab.label,
            color = if (selected) Color(0xFF101012) else Color(0xFF69696E),
            fontSize = 12.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
          )
        }
      }
    }

    AnimatedContent(
      targetState = activeTab,
      transitionSpec = { fadeIn() togetherWith fadeOut() },
      label = "card_style_tab",
    ) { tab ->
      if (tab == CardStyleTab.COLOR) {
        FinishSwatchRail(
          selectedFinishId = finish.id,
          onSelectFinish = onSelectFinish,
          customFrontImageId = customFrontImageId,
          onAddCustomPhotoClick = onAddCustomPhotoClick,
        )
      } else {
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

@Composable
fun PatternSwatchRail(
  finish: CardFinish,
  selectedPatternId: String,
  onSelectPattern: (String) -> Unit,
  chipIdleColor: Color = Color(0xFFF3F3F6),
) {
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
            .background(if (selected) Color.White else chipIdleColor)
            .border(
              width = if (selected) 1.5.dp else 0.75.dp,
              color = if (selected) Color(0xFF101012) else Color(0x14000000),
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
          color = Color(0xFF101012),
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
  surfaceBg: Color = Color(0xFFF1F1F4),
  trailingAction: (@Composable () -> Unit)? = null,
) {
  val haptics = LocalHapticFeedback.current
  val focusManager = LocalFocusManager.current
  val keyboardController = LocalSoftwareKeyboardController.current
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
                if (selected) Modifier.shadow(1.dp, CircleShape).background(Color.White)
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

      trailingAction?.invoke()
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
        CARD_CARRIER_CHOICES.forEach { net ->
          val isSelected = activeNetwork == net
          Row(
            modifier =
              Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(if (isSelected) Color(0xFF101012) else Color(0xFFF5F5F7))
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
}

@Composable
fun FinishSwatchRail(
  selectedFinishId: String,
  onSelectFinish: (String) -> Unit,
  customFrontImageId: String? = null,
  onAddCustomPhotoClick: (() -> Unit)? = null,
) {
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
              if (selected) Modifier.border(2.dp, Color(0xFF101012), CircleShape)
              else Modifier,
            )
            .clickable { onSelectFinish(finish.id) }
            .padding(if (selected) 3.dp else 2.dp),
        contentAlignment = Alignment.Center,
      ) {
        FinishSwatchDot(finish = finish, sizeDp = 24)
      }
    }

    if (onAddCustomPhotoClick != null) {
      val hasCustomPhoto = !customFrontImageId.isNullOrBlank()
      val customBitmap = rememberCardFrontBitmap(customFrontImageId)
      Box(
        modifier =
          Modifier
            .size(30.dp)
            .clip(CircleShape)
            .then(
              if (hasCustomPhoto) Modifier.border(2.dp, Color(0xFF101012), CircleShape)
              else Modifier,
            )
            .clickable { onAddCustomPhotoClick() }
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
                .border(1.dp, Color.Black.copy(alpha = 0.14f), CircleShape),
          )
        } else {
          Box(
            modifier =
              Modifier
                .size(24.dp)
                .clip(CircleShape)
                .background(Color(0xFFEAEAEE))
                .border(1.dp, Color.Black.copy(alpha = 0.16f), CircleShape),
            contentAlignment = Alignment.Center,
          ) {
            Icon(
              imageVector = DeckIcons.Plus,
              contentDescription = "Add custom card photo",
              tint = Color(0xFF101012),
              modifier = Modifier.size(13.dp),
            )
          }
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
