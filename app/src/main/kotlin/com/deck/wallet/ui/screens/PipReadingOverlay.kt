package com.deck.wallet.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.deck.wallet.model.CardFinish
import com.deck.wallet.model.CardFormatter
import com.deck.wallet.model.CardItem
import com.deck.wallet.model.displayLabel
import com.deck.wallet.ui.components.CardBackStyle
import com.deck.wallet.ui.components.CardBrushedMetalSurface
import com.deck.wallet.ui.theme.DeckPalette

/**
 * Picture-in-Picture reading card: shares the brushed-metal card-back surface and displays the
 * full card number on a single horizontal line with plainly visible Expiry & CVV directly on the
 * card (no boxed container).
 */
@Composable
fun PipReadingOverlay(
  card: CardItem?,
  cvvVisible: Boolean,
  modifier: Modifier = Modifier,
) {
  if (card == null) {
    Box(
      modifier = modifier.fillMaxSize().background(Color(0xFF151414)),
      contentAlignment = Alignment.Center,
    ) {
      Text(
        text = "No card selected",
        color = Color(0xFFB3AAA0),
        fontSize = 13.sp,
      )
    }
    return
  }

  val backAppearance = card.resolveBackAppearance()
  val darkInk = backAppearance.darkInkOnCard
  val primaryInk = if (darkInk) Color(0xFF140C08) else Color.White
  val secondaryInk = primaryInk.copy(alpha = 0.72f)

  val numberGroups = CardFormatter.formatSingleLineGroupsForPip(card.digitsOnly, card.network)
  val totalChars = numberGroups.sumOf { it.length }.coerceAtLeast(16)

  BoxWithConstraints(
    modifier = modifier.fillMaxSize(),
  ) {
    val compact = maxWidth < 210.dp || maxHeight < 130.dp
    val horizontalPad = if (compact) 12.dp else 16.dp
    val verticalPad = if (compact) 10.dp else 13.dp
    val baseDigitSp = (maxWidth.value * 0.068f).coerceIn(13.5f, 18.5f)
    val digitSize = (if (totalChars > 16) baseDigitSp * 16f / totalChars else baseDigitSp).sp
    val metaSize = if (compact) 12.sp else 14.sp

    CardBrushedMetalSurface(
      finish = backAppearance.presetFinish,
      backStyle = CardBackStyle.BRUSHED_METAL,
      cornerRadius = 0.dp,
      customBackColorArgb = card.customBackColorArgb,
      modifier = Modifier.fillMaxSize(),
    )

    Column(
      modifier =
        Modifier
          .fillMaxSize()
          .padding(horizontal = horizontalPad, vertical = verticalPad),
      verticalArrangement = Arrangement.SpaceBetween,
    ) {
      // Card identity row
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Text(
          text = card.nickname,
          color = primaryInk,
          fontSize = if (compact) 11.sp else 13.sp,
          fontWeight = FontWeight.SemiBold,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
          modifier = Modifier.weight(1f).padding(end = 8.dp),
        )
        Text(
          text = "${card.network.label} · ${card.kind.displayLabel(DeckPalette.region)}",
          color = secondaryInk,
          fontSize = if (compact) 10.sp else 11.sp,
          fontWeight = FontWeight.Medium,
          maxLines = 1,
        )
      }

      // Single-line 16-digit card number
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        numberGroups.forEach { chunk ->
          Text(
            text = chunk,
            color = primaryInk,
            fontWeight = FontWeight.SemiBold,
            fontSize = digitSize,
            letterSpacing = 0.4.sp,
            style = androidx.compose.ui.text.TextStyle(fontFeatureSettings = "tnum"),
            maxLines = 1,
            softWrap = false,
          )
        }
      }

      // Plainly visible Expiry & CVV directly on the brushed-metal card surface (no container)
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(if (compact) 24.dp else 32.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
          Text(
            text = "Expiry",
            color = secondaryInk,
            fontSize = 10.sp,
            fontWeight = FontWeight.Medium,
          )
          Text(
            text = card.expiry.ifBlank { "—" },
            color = primaryInk,
            fontWeight = FontWeight.SemiBold,
            fontSize = metaSize,
            style = androidx.compose.ui.text.TextStyle(fontFeatureSettings = "tnum"),
            maxLines = 1,
          )
        }

        Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
          Text(
            text = "CVV",
            color = secondaryInk,
            fontSize = 10.sp,
            fontWeight = FontWeight.Medium,
          )
          val cvvText =
            when {
              card.cvv.isBlank() -> "—"
              cvvVisible -> card.cvv
              else -> "•".repeat(card.cvv.length)
            }
          Text(
            text = cvvText,
            color = primaryInk,
            fontWeight = FontWeight.SemiBold,
            fontSize = metaSize,
            style = androidx.compose.ui.text.TextStyle(fontFeatureSettings = "tnum"),
            maxLines = 1,
          )
        }
      }
    }
  }
}
