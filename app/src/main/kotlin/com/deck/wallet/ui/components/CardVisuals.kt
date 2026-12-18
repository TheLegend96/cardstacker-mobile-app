package com.deck.wallet.ui.components

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.deck.wallet.model.CardFinish
import com.deck.wallet.model.CardFormatter
import com.deck.wallet.model.CardItem
import com.deck.wallet.model.CardNetwork
import com.deck.wallet.ui.theme.DeckIcons

private val FlipEasing = CubicBezierEasing(0.45f, 0f, 0.18f, 1f)

@Composable
fun FlippableCard(
  card: CardItem,
  isFlipped: Boolean,
  numberRevealed: Boolean,
  copiedField: String?,
  onToggleFlip: () -> Unit,
  onToggleReveal: () -> Unit,
  onCopyNumber: () -> Unit,
  onEdit: () -> Unit,
  modifier: Modifier = Modifier,
  showCardActions: Boolean = true,
) {
  val rotation by
    animateFloatAsState(
      targetValue = if (isFlipped) 180f else 0f,
      animationSpec = tween(durationMillis = 850, easing = FlipEasing),
      label = "card_flip_rotation",
    )
  val flipScale by
    animateFloatAsState(
      targetValue = if (isFlipped) 1.035f else 1f,
      animationSpec = tween(durationMillis = 850, easing = FlipEasing),
      label = "card_flip_scale",
    )
  val density = LocalDensity.current.density
  val showingBack = rotation >= 90f

  Box(
    modifier =
      modifier
        .fillMaxWidth()
        .aspectRatio(5f / 3f)
        .graphicsLayer {
          rotationY = rotation
          scaleX = flipScale
          scaleY = flipScale
          cameraDistance = 12.5f * density
        }
        .shadow(
          elevation = 18.dp,
          shape = RoundedCornerShape(16.dp),
          ambientColor = Color(0x1E241A14),
          spotColor = Color(0x45241A14),
        )
        .clip(RoundedCornerShape(16.dp)),
  ) {
    if (!showingBack) {
      CardFrontFace(
        card = card,
        modifier =
          Modifier
            .fillMaxSize()
            .clickable(
              interactionSource = remember { MutableInteractionSource() },
              indication = null,
              onClick = onToggleFlip,
            ),
      )
    } else {
      CardBackFace(
        card = card,
        numberRevealed = numberRevealed,
        copiedField = copiedField,
        onToggleReveal = onToggleReveal,
        onCopyNumber = onCopyNumber,
        onEdit = onEdit,
        showCardActions = showCardActions,
        onFlipFront = onToggleFlip,
        modifier =
          Modifier.fillMaxSize().graphicsLayer {
            rotationY = 180f
          },
      )
    }
  }
}

@Composable
fun CardFrontSurfaceCanvas(
  finish: CardFinish,
  modifier: Modifier = Modifier,
  cornerRadius: Dp = 16.dp,
  receded: Boolean = false,
) {
  val cardShape = RoundedCornerShape(cornerRadius)
  Box(
    modifier =
      modifier
        .clip(cardShape)
        .background(finish.baseColor),
  ) {
    Canvas(modifier = Modifier.fillMaxSize()) {
      when (finish) {
        CardFinish.COPPER -> {
          drawRect(
            brush =
              Brush.linearGradient(
                colors = listOf(Color(0xFFE05724), Color(0xFFB83E4C), Color(0xFF283593)),
                start = Offset(0f, 0f),
                end = Offset(size.width, size.height),
              ),
          )
        }
        CardFinish.NAVY_PRISM -> {
          drawRect(
            brush =
              Brush.linearGradient(
                colors = listOf(Color(0xFF061224), Color(0xFF122C52), Color(0xFF07162C)),
                start = Offset(0f, 0f),
                end = Offset(size.width, size.height),
              ),
          )
          val facet1 =
            Path().apply {
              moveTo(size.width * 0.42f, 0f)
              lineTo(size.width, size.height * 0.15f)
              lineTo(size.width * 0.68f, size.height)
              close()
            }
          drawPath(facet1, Color(0xFF4F89C9).copy(alpha = 0.12f))
          val facet2 =
            Path().apply {
              moveTo(size.width * 0.12f, size.height)
              lineTo(size.width * 0.58f, size.height * 0.28f)
              lineTo(size.width * 0.96f, size.height)
              close()
            }
          drawPath(facet2, Color(0xFF8AB9F1).copy(alpha = 0.08f))
        }
        CardFinish.SLATE -> {
          drawRect(
            brush =
              Brush.linearGradient(
                colors = listOf(Color(0xFF1C1C1E), Color(0xFF2E3035), Color(0xFF18191B)),
              ),
          )
          val step = size.width / 18f
          for (i in -6..22) {
            val x = i * step
            drawLine(
              color = Color.White.copy(alpha = 0.035f),
              start = Offset(x, 0f),
              end = Offset(x + size.height * 0.7f, size.height),
              strokeWidth = 1.5f,
            )
          }
        }
        CardFinish.GOLD -> {
          drawRect(
            brush =
              Brush.linearGradient(
                colors = listOf(Color(0xFFEBD395), Color(0xFFC8A156), Color(0xFF9E7730)),
                start = Offset(0f, 0f),
                end = Offset(size.width, size.height),
              ),
          )
          drawCircle(
            brush =
              Brush.radialGradient(
                colors = listOf(Color(0xFFFFF1C7).copy(alpha = 0.28f), Color.Transparent),
                center = Offset(size.width * 0.85f, size.height * 0.14f),
                radius = size.maxDimension * 0.60f,
              ),
          )
        }
        CardFinish.EMERALD -> {
          drawRect(
            brush =
              Brush.linearGradient(
                colors = listOf(finish.secondaryColor, finish.baseColor, Color(0xFF062119)),
                start = Offset(0f, 0f),
                end = Offset(size.width, size.height),
              ),
          )
          drawCircle(
            brush =
              Brush.radialGradient(
                colors = listOf(finish.accentColor.copy(alpha = 0.20f), Color.Transparent),
                center = Offset(size.width * 0.88f, size.height * 0.14f),
                radius = size.maxDimension * 0.60f,
              ),
          )
        }
        CardFinish.COBALT -> {
          drawRect(
            brush =
              Brush.linearGradient(
                colors = listOf(Color(0xFF1A58B2), Color(0xFF0C2E6B), Color(0xFF061B44)),
                start = Offset(0f, 0f),
                end = Offset(size.width, size.height),
              ),
          )
          drawCircle(
            brush =
              Brush.radialGradient(
                colors = listOf(Color(0xFF76B4FF).copy(alpha = 0.24f), Color.Transparent),
                center = Offset(size.width * 0.82f, size.height * 0.18f),
                radius = size.maxDimension * 0.55f,
              ),
          )
        }
        CardFinish.BURGUNDY -> {
          drawRect(
            brush =
              Brush.linearGradient(
                colors = listOf(Color(0xFF7A1D38), Color(0xFF4C0D20), Color(0xFF2B0611)),
                start = Offset(0f, 0f),
                end = Offset(size.width, size.height),
              ),
          )
          drawCircle(
            brush =
              Brush.radialGradient(
                colors = listOf(Color(0xFFE07A96).copy(alpha = 0.18f), Color.Transparent),
                center = Offset(size.width * 0.90f, size.height * 0.12f),
                radius = size.maxDimension * 0.58f,
              ),
          )
        }
        CardFinish.CRIMSON -> {
          drawRect(
            brush =
              Brush.linearGradient(
                colors = listOf(Color(0xFFC52B4A), Color(0xFF83132B), Color(0xFF480917)),
                start = Offset(0f, 0f),
                end = Offset(size.width, size.height),
              ),
          )
          drawCircle(
            brush =
              Brush.radialGradient(
                colors = listOf(Color(0xFFFF8AA0).copy(alpha = 0.22f), Color.Transparent),
                center = Offset(size.width * 0.86f, size.height * 0.16f),
                radius = size.maxDimension * 0.58f,
              ),
          )
        }
        CardFinish.OBSIDIAN -> {
          drawRect(
            brush =
              Brush.linearGradient(
                colors = listOf(Color(0xFF2B2826), Color(0xFF161515), Color(0xFF0C0C0D)),
                start = Offset(0f, 0f),
                end = Offset(size.width, size.height),
              ),
          )
          drawLine(
            color = Color(0xFFD4A46A).copy(alpha = 0.22f),
            start = Offset(0f, size.height * 0.86f),
            end = Offset(size.width, size.height * 0.62f),
            strokeWidth = 1.4f,
          )
        }
        CardFinish.SANDSTONE -> {
          drawRect(
            brush =
              Brush.linearGradient(
                colors = listOf(Color(0xFFF0EBE3), Color(0xFFDDD5C8), Color(0xFFC9BFAE)),
                start = Offset(0f, 0f),
                end = Offset(size.width, size.height),
              ),
          )
          val step = size.width / 26f
          for (i in 0..26) {
            val x = i * step
            drawLine(
              color = Color(0xFF5D5346).copy(alpha = 0.04f),
              start = Offset(x, 0f),
              end = Offset(x, size.height),
              strokeWidth = 1f,
            )
          }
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
          drawCircle(
            brush =
              Brush.radialGradient(
                colors = listOf(finish.accentColor.copy(alpha = 0.22f), Color.Transparent),
                center = Offset(size.width * 0.90f, size.height * 0.14f),
                radius = size.maxDimension * 0.62f,
              ),
          )
        }
      }

      // Specular metallic light sweep across card surface (.card-front::after)
      drawRect(
        brush =
          Brush.linearGradient(
            0.0f to Color.White.copy(alpha = 0.10f),
            0.22f to Color.Transparent,
            0.42f to Color.White.copy(alpha = 0.14f),
            0.52f to Color.White.copy(alpha = 0.06f),
            0.70f to Color.Transparent,
            1.0f to Color.White.copy(alpha = 0.05f),
            start = Offset(0f, 0f),
            end = Offset(size.width, size.height),
          ),
      )

      if (receded) {
        drawRect(Color(0x240C1018))
      }
    }

    // Crisp 1dp metallic inner edge rim
    Box(
      modifier =
        Modifier
          .fillMaxSize()
          .border(1.dp, Color.White.copy(alpha = 0.16f), cardShape),
    )
  }
}

@Composable
fun CardFrontFace(
  card: CardItem,
  modifier: Modifier = Modifier,
  compact: Boolean = false,
  receded: Boolean = false,
) {
  val finish = card.finish
  val ink = if (finish.darkInkOnCard) Color(0xFF140C08) else Color(0xFFFDFBF7)
  val cornerRadius = if (compact) 7.dp else 16.dp
  val cardShape = RoundedCornerShape(cornerRadius)

  Box(
    modifier = modifier.clip(cardShape),
  ) {
    CardFrontSurfaceCanvas(
      finish = finish,
      cornerRadius = cornerRadius,
      receded = receded,
      modifier = Modifier.fillMaxSize(),
    )

    if (compact) {
      Box(modifier = Modifier.fillMaxSize().padding(7.dp)) {
        Text(
          text = card.nickname.ifBlank { "Deck" },
          color = ink,
          fontSize = 8.sp,
          fontWeight = FontWeight.Bold,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
          modifier = Modifier.align(Alignment.TopStart).padding(end = 22.dp),
        )
        Text(
          text = "•••• ${card.last4}",
          color = ink.copy(alpha = 0.9f),
          fontSize = 7.sp,
          style = androidx.compose.ui.text.TextStyle(fontFeatureSettings = "tnum"),
          modifier = Modifier.align(Alignment.TopEnd),
        )
        EmvChip(
          gold = finish.goldChip,
          width = 13.dp,
          height = 9.dp,
          modifier = Modifier.align(Alignment.CenterStart),
        )
        Text(
          text = card.kind.label.uppercase(),
          color = ink.copy(alpha = 0.85f),
          fontSize = 6.sp,
          fontWeight = FontWeight.SemiBold,
          letterSpacing = 0.8.sp,
          modifier = Modifier.align(Alignment.BottomStart),
        )
      }
    } else {
      Box(modifier = Modifier.fillMaxSize().padding(horizontal = 20.dp, vertical = 18.dp)) {
        Text(
          text = card.nickname.ifBlank { card.issuer },
          color = ink.copy(alpha = 0.96f),
          fontSize = 15.sp,
          fontWeight = FontWeight.Bold,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
          modifier = Modifier.align(Alignment.TopStart).padding(end = 84.dp),
        )

        Text(
          text = "•••• ${card.last4}",
          color = ink.copy(alpha = 0.96f),
          fontSize = 14.sp,
          fontWeight = FontWeight.Medium,
          style = androidx.compose.ui.text.TextStyle(fontFeatureSettings = "tnum"),
          modifier = Modifier.align(Alignment.TopEnd),
        )

        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          modifier = Modifier.align(Alignment.CenterStart).padding(top = 6.dp),
        ) {
          EmvChip(gold = finish.goldChip)
          Icon(
            imageVector = DeckIcons.Contactless,
            contentDescription = null,
            tint = ink.copy(alpha = 0.85f),
            modifier = Modifier.size(20.dp),
          )
        }

        Text(
          text = card.kind.label.uppercase(),
          color = ink.copy(alpha = 0.9f),
          fontSize = 10.sp,
          fontWeight = FontWeight.SemiBold,
          letterSpacing = 1.8.sp,
          modifier = Modifier.align(Alignment.BottomStart),
        )

        Box(modifier = Modifier.align(Alignment.BottomEnd)) {
          NetworkWordmark(network = card.network, ink = ink)
        }
      }
    }
  }
}

enum class CardBackStyle {
  SATIN_GLOW,
  BRUSHED_METAL,
  RECESSED_WELL,
}

@Composable
fun CardBrushedMetalSurface(
  finish: CardFinish,
  modifier: Modifier = Modifier,
  backStyle: CardBackStyle = CardBackStyle.BRUSHED_METAL,
  cornerRadius: Dp = 16.dp,
) {
  val isSwiggyWarm = finish == CardFinish.COPPER
  val isLightInkSurface = finish.darkInkOnCard || isSwiggyWarm
  val ink = if (isLightInkSurface) Color(0xFF140C08) else Color.White

  Box(modifier = modifier.background(finish.baseColor)) {
    Canvas(modifier = Modifier.fillMaxSize()) {
      when {
        isSwiggyWarm -> {
          drawRect(
            brush =
              Brush.linearGradient(
                colors = listOf(Color(0xFFFFB655), Color(0xFFF17732), Color(0xFFFF9859)),
                start = Offset(0f, 0f),
                end = Offset(size.width, size.height),
              ),
          )
        }
        finish == CardFinish.NAVY_PRISM -> {
          drawRect(
            brush =
              Brush.linearGradient(
                colors = listOf(Color(0xFF061224), Color(0xFF122C52), Color(0xFF07162C)),
                start = Offset(0f, 0f),
                end = Offset(size.width, size.height),
              ),
          )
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

      when (backStyle) {
        CardBackStyle.SATIN_GLOW -> {
          drawCircle(
            brush =
              Brush.radialGradient(
                colors = listOf(finish.accentColor.copy(alpha = 0.28f), Color.Transparent),
                center = Offset(size.width * 0.94f, size.height * 0.06f),
                radius = size.maxDimension * 0.72f,
              ),
          )
          drawCircle(
            brush =
              Brush.radialGradient(
                colors = listOf(Color.Black.copy(alpha = if (isLightInkSurface) 0.06f else 0.34f), Color.Transparent),
                center = Offset(size.width * 0.05f, size.height * 0.96f),
                radius = size.maxDimension * 0.65f,
              ),
          )
          drawRect(
            brush =
              Brush.linearGradient(
                0.0f to Color.White.copy(alpha = 0.05f),
                0.45f to Color.White.copy(alpha = 0.08f),
                0.75f to Color.Transparent,
                start = Offset(0f, 0f),
                end = Offset(size.width, size.height),
              ),
          )
        }

        CardBackStyle.BRUSHED_METAL -> {
          val step = size.width / 24f
          for (i in -8..28) {
            val x = i * step
            drawLine(
              color = ink.copy(alpha = 0.025f),
              start = Offset(x, 0f),
              end = Offset(x + size.height * 0.55f, size.height),
              strokeWidth = 1.2f,
            )
          }
          drawRect(
            brush =
              Brush.linearGradient(
                0.0f to Color.Transparent,
                0.32f to Color.White.copy(alpha = 0.11f),
                0.46f to Color.White.copy(alpha = 0.18f),
                0.60f to Color.White.copy(alpha = 0.04f),
                0.82f to Color.Transparent,
                start = Offset(0f, 0f),
                end = Offset(size.width, size.height),
              ),
          )
        }

        CardBackStyle.RECESSED_WELL -> {
          drawCircle(
            brush =
              Brush.radialGradient(
                colors = listOf(finish.accentColor.copy(alpha = 0.20f), Color.Transparent),
                center = Offset(size.width * 0.88f, size.height * 0.14f),
                radius = size.maxDimension * 0.60f,
              ),
          )
          if (!isLightInkSurface) {
            drawRect(Color.Black.copy(alpha = 0.16f))
          }
        }
      }
    }

    Box(
      modifier =
        Modifier
          .fillMaxSize()
          .border(1.dp, Color.White.copy(alpha = 0.20f), RoundedCornerShape(cornerRadius)),
    )
  }
}

@Composable
fun CardBackFace(
  card: CardItem,
  numberRevealed: Boolean,
  copiedField: String?,
  onToggleReveal: () -> Unit,
  onCopyNumber: () -> Unit,
  onEdit: () -> Unit,
  onFlipFront: () -> Unit,
  modifier: Modifier = Modifier,
  backStyle: CardBackStyle = CardBackStyle.BRUSHED_METAL,
  showCardActions: Boolean = true,
) {
  val finish = card.finish
  val isSwiggyWarm = finish == CardFinish.COPPER
  val isLightInkSurface = finish.darkInkOnCard || isSwiggyWarm
  val ink = if (isLightInkSurface) Color(0xFF140C08) else Color.White
  val mutedInk = ink.copy(alpha = 0.72f)
  val chipBg = if (isLightInkSurface) Color.Black.copy(alpha = 0.08f) else Color.White.copy(alpha = 0.12f)
  val chipBorder = if (isLightInkSurface) Color.Black.copy(alpha = 0.10f) else Color.White.copy(alpha = 0.18f)

  val numberText =
    if (numberRevealed && card.hasFullNumber) {
      card.digitsOnly.chunked(4).joinToString(" ")
    } else {
      "•••• •••• •••• ${card.last4}"
    }

  Box(
    modifier =
      modifier
        .clickable(
          interactionSource = remember { MutableInteractionSource() },
          indication = null,
          onClick = onFlipFront,
        ),
  ) {
    CardBrushedMetalSurface(
      finish = finish,
      backStyle = backStyle,
      cornerRadius = 16.dp,
      modifier = Modifier.fillMaxSize(),
    )

    // Subtle diagonal metallic shimmer sweep across the flipped card back
    val shimmerTransition = androidx.compose.animation.core.rememberInfiniteTransition(label = "card_back_shimmer")
    val shimmerPhase by
      shimmerTransition.animateFloat(
        initialValue = -0.35f,
        targetValue = 1.45f,
        animationSpec =
          androidx.compose.animation.core.infiniteRepeatable(
            animation =
              tween(
                durationMillis = 3200,
                delayMillis = 1100,
                easing = CubicBezierEasing(0.35f, 0f, 0.25f, 1f),
              ),
            repeatMode = androidx.compose.animation.core.RepeatMode.Restart,
          ),
        label = "shimmer_phase",
      )
    Canvas(modifier = Modifier.fillMaxSize()) {
      val w = size.width
      val h = size.height
      val bandStart = Offset(w * (shimmerPhase - 0.24f), 0f)
      val bandEnd = Offset(w * (shimmerPhase + 0.24f), h)
      val highlightAlpha = if (isLightInkSurface) 0.22f else 0.085f
      drawRect(
        brush =
          Brush.linearGradient(
            colors =
              listOf(
                Color.Transparent,
                Color.White.copy(alpha = highlightAlpha),
                Color.Transparent,
              ),
            start = bandStart,
            end = bandEnd,
          ),
      )
    }

    Column(
      modifier = Modifier.fillMaxSize().padding(20.dp),
      verticalArrangement = Arrangement.SpaceBetween,
    ) {
      // Top row: Card name on left (matching front), plain "Edit" text button on top-right
      if (showCardActions || card.nickname.isNotBlank() || card.issuer.isNotBlank()) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Text(
            text = card.nickname.ifBlank { card.issuer },
            color = ink,
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f).padding(end = 12.dp),
          )

          if (showCardActions) {
            Box(
              modifier =
                Modifier
                  .clip(RoundedCornerShape(8.dp))
                  .clickable(onClick = onEdit)
                  .padding(horizontal = 8.dp, vertical = 6.dp),
              contentAlignment = Alignment.Center,
            ) {
              Text(
                text = "Edit",
                color = ink.copy(alpha = 0.85f),
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
              )
            }
          }
        }
      }

      // Card number + Copy pill (with subtle recessed plate in Option C)
      Column {
        if (copiedField == "number") {
          Text(
            text = "Copied",
            color = ink.copy(alpha = 0.92f),
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
          )
        }
        val wellModifier =
          if (backStyle == CardBackStyle.RECESSED_WELL) {
            Modifier
              .fillMaxWidth()
              .clip(RoundedCornerShape(12.dp))
              .background(if (isLightInkSurface) Color.White.copy(alpha = 0.35f) else Color.Black.copy(alpha = 0.24f))
              .border(1.dp, chipBorder, RoundedCornerShape(12.dp))
              .padding(horizontal = 12.dp, vertical = 8.dp)
          } else {
            Modifier.fillMaxWidth()
          }
        Row(
          modifier = wellModifier,
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Text(
            text = numberText,
            color = ink,
            fontSize = if (showCardActions) 18.sp else 14.5.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = if (showCardActions) 0.6.sp else 0.35.sp,
            style = androidx.compose.ui.text.TextStyle(fontFeatureSettings = "tnum"),
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.weight(1f),
          )
          if (showCardActions && card.hasFullNumber) {
            Box(
              modifier =
                Modifier
                  .size(34.dp)
                  .clip(CircleShape)
                  .background(chipBg)
                  .clickable(onClick = onCopyNumber),
              contentAlignment = Alignment.Center,
            ) {
              Icon(
                imageVector = if (copiedField == "number") DeckIcons.Check else DeckIcons.Copy,
                contentDescription = "Copy card number",
                tint = ink,
                modifier = Modifier.size(15.dp),
              )
            }
          }
        }
      }

      // Expiry + CVV + Show/Hide toggle pill
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Row(horizontalArrangement = Arrangement.spacedBy(32.dp)) {
          Column {
            Text(
              text = "Expiry",
              color = mutedInk,
              fontSize = 11.sp,
              fontWeight = FontWeight.Medium,
            )
            val expiringSoon = CardFormatter.isExpiringSoon(card.expiry)
            Text(
              text = if (expiringSoon && card.expiry.isNotBlank()) "${card.expiry} · Soon" else card.expiry.ifBlank { "—" },
              color = if (expiringSoon) ink.copy(alpha = 0.95f) else ink,
              fontSize = 15.sp,
              fontWeight = FontWeight.SemiBold,
              style = androidx.compose.ui.text.TextStyle(fontFeatureSettings = "tnum"),
            )
          }
          Column {
            Text(
              text = "CVV",
              color = mutedInk,
              fontSize = 11.sp,
              fontWeight = FontWeight.Medium,
            )
            val cvvDisplay =
              when {
                card.cvv.isBlank() -> "—"
                numberRevealed -> card.cvv
                else -> "•••"
              }
            Text(
              text = cvvDisplay,
              color = ink,
              fontSize = 15.sp,
              fontWeight = FontWeight.SemiBold,
              style = androidx.compose.ui.text.TextStyle(fontFeatureSettings = "tnum"),
            )
          }
          if (card.note.isNotBlank()) {
            Column(modifier = Modifier.weight(1f, fill = false)) {
              Text(
                text = "Best for",
                color = mutedInk,
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
              )
              Text(
                text = card.note,
                color = ink.copy(alpha = 0.92f),
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }
        }

        if (showCardActions && (card.hasFullNumber || card.cvv.isNotBlank())) {
          Box(
            modifier =
              Modifier
                .size(38.dp)
                .clip(CircleShape)
                .background(if (numberRevealed) ink.copy(alpha = 0.20f) else chipBg)
                .clickable(onClick = onToggleReveal),
            contentAlignment = Alignment.Center,
          ) {
            Icon(
              imageVector = if (numberRevealed) DeckIcons.EyeOff else DeckIcons.Eye,
              contentDescription = if (numberRevealed) "Hide details" else "Show details",
              tint = ink,
              modifier = Modifier.size(17.dp),
            )
          }
        }
      }
    }
  }
}

@Composable
fun EmvChip(
  gold: Boolean,
  modifier: Modifier = Modifier,
  width: Dp = 36.dp,
  height: Dp = 24.dp,
) {
  val primary = if (gold) Color(0xFFE3C47D) else Color(0xFFD5D7DB)
  val edge = if (gold) Color(0xFFA7823B) else Color(0xFF8C929C)

  Canvas(modifier = modifier.size(width, height)) {
    val corner = size.height * 0.2f
    drawRoundRect(
      color = primary,
      cornerRadius = CornerRadius(corner, corner),
    )
    drawRoundRect(
      color = edge.copy(alpha = 0.65f),
      cornerRadius = CornerRadius(corner, corner),
      style = Stroke(width = 1.2f),
    )
    val lineColor = edge.copy(alpha = 0.55f)
    drawLine(
      color = lineColor,
      start = Offset(size.width * 0.34f, 0f),
      end = Offset(size.width * 0.34f, size.height),
      strokeWidth = 1f,
    )
    drawLine(
      color = lineColor,
      start = Offset(size.width * 0.66f, 0f),
      end = Offset(size.width * 0.66f, size.height),
      strokeWidth = 1f,
    )
    drawLine(
      color = lineColor,
      start = Offset(0f, size.height * 0.5f),
      end = Offset(size.width * 0.34f, size.height * 0.5f),
      strokeWidth = 1f,
    )
    drawLine(
      color = lineColor,
      start = Offset(size.width * 0.66f, size.height * 0.5f),
      end = Offset(size.width, size.height * 0.5f),
      strokeWidth = 1f,
    )
  }
}

@Composable
fun NetworkWordmark(network: CardNetwork, ink: Color) {
  when (network) {
    CardNetwork.MASTERCARD -> {
      Canvas(modifier = Modifier.width(36.dp).height(22.dp)) {
        val r = size.height * 0.45f
        drawCircle(
          color = Color(0xFFED001B),
          radius = r,
          center = Offset(r, size.height / 2f),
        )
        drawCircle(
          color = Color(0xFFFFAB00).copy(alpha = 0.9f),
          radius = r,
          center = Offset(size.width - r, size.height / 2f),
        )
      }
    }
    CardNetwork.VISA -> {
      Text(
        text = "VISA",
        color = ink,
        fontSize = 15.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = 0.5.sp,
      )
    }
    CardNetwork.RUPAY -> {
      Text(
        text = "RuPay",
        color = ink,
        fontSize = 14.sp,
        fontWeight = FontWeight.SemiBold,
      )
    }
    CardNetwork.AMEX -> {
      Text(
        text = "AMEX",
        color = ink,
        fontSize = 13.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = 0.6.sp,
      )
    }
    CardNetwork.OTHER -> Unit
  }
}
