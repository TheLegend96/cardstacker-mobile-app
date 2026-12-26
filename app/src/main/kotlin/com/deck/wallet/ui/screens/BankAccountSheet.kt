package com.deck.wallet.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.deck.wallet.model.CardFormatter
import com.deck.wallet.model.CardItem
import com.deck.wallet.model.displayLabel
import com.deck.wallet.ui.components.FinishSwatchDot
import com.deck.wallet.ui.components.SheetDivider
import com.deck.wallet.ui.theme.DeckIcons
import com.deck.wallet.ui.theme.DeckPalette
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BankAccountDetailsSheet(
  card: CardItem,
  onCopyAccount: (String) -> Unit,
  onCopyIfsc: (String) -> Unit,
  onCopyBoth: (String) -> Unit,
  onDismiss: () -> Unit,
) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  val colors = DeckPalette.colors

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
    BankAccountDetailsContent(
      card = card,
      onCopyAccount = onCopyAccount,
      onCopyIfsc = onCopyIfsc,
      onCopyBoth = onCopyBoth,
      onDismiss = onDismiss,
    )
  }
}

@Composable
fun BankAccountDetailsContent(
  card: CardItem,
  onCopyAccount: (String) -> Unit,
  onCopyIfsc: (String) -> Unit,
  onCopyBoth: (String) -> Unit,
  onDismiss: () -> Unit,
) {
  val haptics = LocalHapticFeedback.current
  val colors = DeckPalette.colors
  var copiedField by remember(card.id) { mutableStateOf<String?>(null) }

  LaunchedEffect(copiedField) {
    if (copiedField != null) {
      delay(1_800L)
      copiedField = null
    }
  }

  val region = DeckPalette.region
  val routingFormat = card.resolvedRoutingFormat(region)
  val formattedAccount = CardFormatter.formatAccountNumber(card.accountNumber)
  val formattedRouting = CardFormatter.formatRoutingDisplay(card.ifscCode, routingFormat)
  val hasAccount = formattedAccount.isNotEmpty()
  val hasRouting = formattedRouting.isNotEmpty()

  Column(
    modifier =
      Modifier
        .fillMaxWidth()
        .padding(horizontal = 20.dp)
        .padding(bottom = 24.dp)
        .navigationBarsPadding(),
    verticalArrangement = Arrangement.spacedBy(16.dp),
  ) {
    // Header
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Row(
        modifier = Modifier.weight(1f),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        FinishSwatchDot(finish = card.finish, sizeDp = 28)
        Column {
          Text(
            text = card.nickname.ifBlank { card.issuer.ifBlank { "${card.kind.displayLabel(region)} account" } },
            fontSize = 20.sp,
            fontWeight = FontWeight.SemiBold,
            color = colors.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          Text(
            text = "${card.kind.displayLabel(region)} account · Card ending ${card.last4}",
            fontSize = 13.sp,
            color = colors.textSecondary,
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

    // Account Number & IFSC Grouped Card
    Column(
      modifier =
        Modifier
          .fillMaxWidth()
          .clip(RoundedCornerShape(18.dp))
          .background(colors.raised)
          .padding(horizontal = 16.dp),
    ) {
      BankDetailRow(
        label = "Account number",
        value = formattedAccount.ifEmpty { "Not added" },
        enabled = hasAccount,
        copied = copiedField == "account",
        onCopy = {
          haptics.performHapticFeedback(HapticFeedbackType.LongPress)
          copiedField = "account"
          onCopyAccount(card.accountNumber)
        },
      )

      SheetDivider()

      BankDetailRow(
        label = routingFormat.label,
        value = formattedRouting.ifEmpty { "Not added" },
        enabled = hasRouting,
        copied = copiedField == "routing",
        letterSpacingSp = 0.8f,
        onCopy = {
          haptics.performHapticFeedback(HapticFeedbackType.LongPress)
          copiedField = "routing"
          onCopyIfsc(formattedRouting)
        },
      )
    }

    if (hasAccount && hasRouting) {
      Button(
        onClick = {
          haptics.performHapticFeedback(HapticFeedbackType.LongPress)
          copiedField = "both"
          onCopyBoth("Account: $formattedAccount\n${routingFormat.shortLabel}: $formattedRouting")
        },
        shape = CircleShape,
        colors =
          ButtonDefaults.buttonColors(
            containerColor = colors.primaryAction,
            contentColor = colors.onPrimaryAction,
          ),
        modifier = Modifier.fillMaxWidth().height(52.dp),
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Icon(
            imageVector = if (copiedField == "both") DeckIcons.Check else DeckIcons.Copy,
            contentDescription = null,
            tint = colors.onPrimaryAction,
            modifier = Modifier.size(16.dp),
          )
          Text(
            text = if (copiedField == "both") "Copied details" else "Copy bank details",
            fontSize = 15.sp,
            fontWeight = FontWeight.SemiBold,
          )
        }
      }
    }
  }
}

@Composable
private fun BankDetailRow(
  label: String,
  value: String,
  enabled: Boolean,
  copied: Boolean,
  letterSpacingSp: Float = 0.4f,
  onCopy: () -> Unit,
) {
  val colors = DeckPalette.colors
  Row(
    modifier =
      Modifier
        .fillMaxWidth()
        .padding(vertical = 14.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.SpaceBetween,
  ) {
    Column(
      modifier = Modifier.weight(1f).padding(end = 12.dp),
      verticalArrangement = Arrangement.spacedBy(3.dp),
    ) {
      Text(
        text = label,
        color = colors.textSecondary,
        fontSize = 12.sp,
        fontWeight = FontWeight.Medium,
      )
      Text(
        text = value,
        color = if (enabled) colors.textPrimary else colors.textMuted,
        fontSize = 18.sp,
        fontWeight = FontWeight.SemiBold,
        style = TextStyle(fontFeatureSettings = "tnum"),
        letterSpacing = letterSpacingSp.sp,
      )
    }

    if (enabled) {
      Row(
        modifier =
          Modifier
            .height(34.dp)
            .clip(CircleShape)
            .background(if (copied) colors.primaryAction else colors.surface)
            .clickable(onClick = onCopy)
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
      ) {
        Icon(
          imageVector = if (copied) DeckIcons.Check else DeckIcons.Copy,
          contentDescription = "Copy $label",
          tint = if (copied) colors.onPrimaryAction else colors.textPrimary,
          modifier = Modifier.size(14.dp),
        )
        Text(
          text = if (copied) "Copied" else "Copy",
          color = if (copied) colors.onPrimaryAction else colors.textPrimary,
          fontSize = 12.5.sp,
          fontWeight = FontWeight.Medium,
        )
      }
    }
  }
}
