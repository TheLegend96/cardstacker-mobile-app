package com.deck.wallet.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.deck.wallet.model.CardFinish
import com.deck.wallet.model.CardFormatter
import com.deck.wallet.model.CardItem

/**
 * Picture-in-Picture reading card: carries the active card's metallic finish, subtle sheen,
 * and specular rim so it feels like the physical card itself floated up, while keeping the
 * 2x2 grouped digits, expiry, and CVV ultra-legible for typing into other apps.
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

  val finish = card.finish
  val darkInk = finish.darkInkOnCard
  val primaryInk = if (darkInk) Color(0xFF140C08) else Color(0xFFFFFFFF)
  val secondaryInk = if (darkInk) Color(0xFF4A4239) else Color(0xFFD6D2CC)
  val footerBg = if (darkInk) Color.White.copy(alpha = 0.42f) else Color.Black.copy(alpha = 0.28f)
  val footerBorder = if (darkInk) Color.Black.copy(alpha = 0.08f) else Color.White.copy(alpha = 0.12f)
  val rimColor = if (darkInk) Color.White.copy(alpha = 0.55f) else Color.White.copy(alpha = 0.22f)

  val chunkRows = CardFormatter.formatChunksForPip(card.digitsOnly, card.network)

  BoxWithConstraints(
    modifier =
      modifier
        .fillMaxSize()
        .background(finish.baseColor),
  ) {
    val compact = maxWidth < 210.dp || maxHeight < 130.dp
    val digitSize = if (compact) 17.sp else 20.sp
    val metaSize = if (compact) 11.sp else 13.sp
    val horizontalPad = if (compact) 12.dp else 14.dp
    val verticalPad = if (compact) 9.dp else 11.dp

    // Card material gradient + subtle corner sheen + metallic light sweep
    Canvas(modifier = Modifier.fillMaxSize()) {
      when (finish) {
        CardFinish.COPPER -> {
          drawRect(
            brush =
              Brush.linearGradient(
                colors = listOf(Color(0xFFBD471E), Color(0xFF8C2F2B), Color(0xFF212B6E)),
                start = Offset(0f, 0f),
                end = Offset(size.width, size.height),
              ),
          )
        }
        CardFinish.NAVY_PRISM -> {
          drawRect(
            brush =
              Brush.linearGradient(
                colors = listOf(Color(0xFF061224), Color(0xFF14315B), Color(0xFF071428)),
                start = Offset(0f, 0f),
                end = Offset(size.width, size.height),
              ),
          )
          val facet =
            Path().apply {
              moveTo(size.width * 0.45f, 0f)
              lineTo(size.width, size.height * 0.2f)
              lineTo(size.width * 0.7f, size.height)
              close()
            }
          drawPath(facet, Color(0xFF5D99DB).copy(alpha = 0.14f))
        }
        else -> {
          drawRect(
            brush =
              Brush.linearGradient(
                colors = listOf(finish.secondaryColor, finish.baseColor),
                start = Offset(0f, 0f),
                end = Offset(size.width, size.height),
              ),
          )
        }
      }

      // Soft ambient highlight from top-right
      drawCircle(
        brush =
          Brush.radialGradient(
            colors = listOf(finish.accentColor.copy(alpha = 0.22f), Color.Transparent),
            center = Offset(size.width * 0.92f, size.height * 0.08f),
            radius = size.maxDimension * 0.65f,
          ),
      )

      // Subtle diagonal metallic sheen
      drawRect(
        brush =
          Brush.linearGradient(
            0.0f to Color.White.copy(alpha = 0.06f),
            0.25f to Color.Transparent,
            0.44f to Color.White.copy(alpha = 0.11f),
            0.54f to Color.White.copy(alpha = 0.03f),
            0.72f to Color.Transparent,
            1.0f to Color.White.copy(alpha = 0.04f),
            start = Offset(0f, 0f),
            end = Offset(size.width, size.height),
          ),
      )

      // Gentle center contrast vignette so digits always pop cleanly
      if (!darkInk) {
        drawRect(Color.Black.copy(alpha = 0.14f))
      }
    }

    // Crisp 1dp inner metallic rim
    Box(
      modifier =
        Modifier
          .fillMaxSize()
          .border(1.dp, rimColor),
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
          fontSize = if (compact) 11.sp else 12.sp,
          fontWeight = FontWeight.SemiBold,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
          modifier = Modifier.weight(1f).padding(end = 8.dp),
        )
        Text(
          text = "${card.network.label} · ${card.kind.label}",
          color = secondaryInk,
          fontSize = 10.sp,
          fontWeight = FontWeight.Medium,
          maxLines = 1,
        )
      }

      // 2x2 large monospace digits
      Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(if (compact) 2.dp else 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
      ) {
        chunkRows.forEach { rowChunks ->
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            rowChunks.forEach { chunk ->
              Text(
                text = chunk,
                color = primaryInk,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                fontSize = digitSize,
                letterSpacing = 1.2.sp,
                maxLines = 1,
              )
            }
          }
        }
      }

      // Harmonized translucent pill for Expiry & CVV
      Row(
        modifier =
          Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(footerBg)
            .border(1.dp, footerBorder, RoundedCornerShape(8.dp))
            .padding(horizontal = 10.dp, vertical = if (compact) 4.dp else 5.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Row(
          horizontalArrangement = Arrangement.spacedBy(5.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = "EXP",
            color = secondaryInk,
            fontSize = 10.sp,
            fontWeight = FontWeight.Medium,
          )
          Text(
            text = card.expiry.ifBlank { "—" },
            color = primaryInk,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.SemiBold,
            fontSize = metaSize,
          )
        }

        Row(
          horizontalArrangement = Arrangement.spacedBy(5.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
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
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.SemiBold,
            fontSize = metaSize,
          )
        }
      }
    }
  }
}
