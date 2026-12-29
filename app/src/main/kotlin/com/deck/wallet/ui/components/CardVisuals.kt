package com.deck.wallet.ui.components

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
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
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.deck.wallet.data.CardImageVault
import com.deck.wallet.model.CardFinish
import com.deck.wallet.model.CardFormatter
import com.deck.wallet.model.CardItem
import com.deck.wallet.model.CardNetwork
import com.deck.wallet.model.CardPattern
import com.deck.wallet.model.DemoSampleDeck
import com.deck.wallet.model.defaultPattern
import com.deck.wallet.model.displayLabel
import com.deck.wallet.model.emvChipTone
import com.deck.wallet.ui.theme.DeckIcons
import com.deck.wallet.ui.theme.DeckPalette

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
  onOpenBankAccount: () -> Unit = {},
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
        onOpenBankAccount = onOpenBankAccount,
        modifier =
          Modifier.fillMaxSize().graphicsLayer {
            rotationY = 180f
          },
      )
    }
  }
}

private fun DrawScope.drawFinishBaseGradient(finish: CardFinish) {
  val colors =
    when (finish) {
      CardFinish.COPPER -> listOf(Color(0xFFE35A26), Color(0xFFBC3F4E), Color(0xFF283593))
      CardFinish.NAVY_PRISM -> listOf(Color(0xFF061224), Color(0xFF132F57), Color(0xFF061428))
      CardFinish.SLATE -> listOf(Color(0xFF1C1D20), Color(0xFF32353B), Color(0xFF16171A))
      CardFinish.GOLD -> listOf(Color(0xFFF0DAA0), Color(0xFFCDA75D), Color(0xFFA07A33))
      CardFinish.EMERALD -> listOf(finish.secondaryColor, finish.baseColor, Color(0xFF051D16))
      CardFinish.COBALT -> listOf(Color(0xFF1D5EC0), Color(0xFF0D3170), Color(0xFF061940))
      CardFinish.BURGUNDY -> listOf(Color(0xFF7D1E3A), Color(0xFF4F0E22), Color(0xFF2B0611))
      CardFinish.CRIMSON -> listOf(Color(0xFFCA2D4C), Color(0xFF87142D), Color(0xFF480917))
      CardFinish.OBSIDIAN -> listOf(Color(0xFF2C2927), Color(0xFF161515), Color(0xFF0A0A0B))
      CardFinish.SANDSTONE -> listOf(Color(0xFFF3EEE7), Color(0xFFE0D8CB), Color(0xFFC9BFB0))
      CardFinish.ROSE_QUARTZ -> listOf(Color(0xFFF0CFC7), Color(0xFFD1A095), Color(0xFFA86F65))
      CardFinish.ARCTIC_ICE -> listOf(Color(0xFFECF3FA), Color(0xFFCADAE9), Color(0xFFA5B9CE))
      CardFinish.MIDNIGHT_CARBON -> listOf(Color(0xFF1D1B1A), Color(0xFF111215), Color(0xFF07080A))
      CardFinish.FOREST_BRONZE -> listOf(Color(0xFF264334), Color(0xFF14271E), Color(0xFF0B1610))
      else -> listOf(finish.secondaryColor, finish.baseColor)
    }
  drawRect(
    brush =
      Brush.linearGradient(
        colors = colors,
        start = Offset(0f, 0f),
        end = Offset(size.width, size.height),
      ),
  )
}

private fun DrawScope.drawCardPatternOverlay(finish: CardFinish, pattern: CardPattern) {
  val lineTint = if (finish.darkInkOnCard) Color(0xFF140C08) else Color.White
  val accentTint = finish.accentColor

  when (pattern) {
    CardPattern.SMOOTH -> {
      val glowColor =
        when (finish) {
          CardFinish.GOLD -> Color(0xFFFFF4D1).copy(alpha = 0.36f)
          CardFinish.SANDSTONE, CardFinish.ARCTIC_ICE -> Color.White.copy(alpha = 0.40f)
          CardFinish.ROSE_QUARTZ -> Color(0xFFFFECE8).copy(alpha = 0.36f)
          else -> accentTint.copy(alpha = 0.28f)
        }
      // Diagonal satin undertone gradient + upper-right studio bloom
      drawRect(
        brush =
          Brush.linearGradient(
            0.0f to lineTint.copy(alpha = if (finish.darkInkOnCard) 0.045f else 0.055f),
            0.48f to Color.Transparent,
            1.0f to finish.secondaryColor.copy(alpha = 0.24f),
            start = Offset(0f, 0f),
            end = Offset(size.width, size.height),
          ),
      )
      drawRect(
        brush =
          Brush.radialGradient(
            colors = listOf(glowColor, glowColor.copy(alpha = 0.08f), Color.Transparent),
            center = Offset(size.width * 0.84f, size.height * 0.14f),
            radius = size.maxDimension * 0.76f,
          ),
      )
    }

    CardPattern.PRISM -> {
      val prismAlpha = if (finish.darkInkOnCard) 0.24f else 0.26f
      val facet1 =
        Path().apply {
          moveTo(size.width * 0.34f, 0f)
          lineTo(size.width, size.height * 0.10f)
          lineTo(size.width * 0.64f, size.height)
          close()
        }
      drawPath(
        path = facet1,
        brush =
          Brush.linearGradient(
            colors = listOf(accentTint.copy(alpha = prismAlpha), accentTint.copy(alpha = 0.07f), Color.Transparent),
            start = Offset(size.width, 0f),
            end = Offset(size.width * 0.34f, size.height),
          ),
      )
      val facet2 =
        Path().apply {
          moveTo(size.width * 0.08f, size.height)
          lineTo(size.width * 0.56f, size.height * 0.24f)
          lineTo(size.width * 0.98f, size.height)
          close()
        }
      drawPath(
        path = facet2,
        brush =
          Brush.linearGradient(
            colors = listOf(lineTint.copy(alpha = if (finish.darkInkOnCard) 0.14f else 0.16f), Color.Transparent),
            start = Offset(size.width * 0.56f, size.height * 0.24f),
            end = Offset(size.width * 0.45f, size.height),
          ),
      )
      val facet3 =
        Path().apply {
          moveTo(size.width * 0.62f, 0f)
          lineTo(size.width, 0f)
          lineTo(size.width, size.height * 0.56f)
          close()
        }
      drawPath(
        path = facet3,
        brush =
          Brush.linearGradient(
            colors = listOf(accentTint.copy(alpha = prismAlpha * 0.9f), lineTint.copy(alpha = 0.06f), Color.Transparent),
            start = Offset(size.width, 0f),
            end = Offset(size.width * 0.62f, size.height * 0.56f),
          ),
      )
      drawLine(
        brush =
          Brush.linearGradient(
            colors = listOf(lineTint.copy(alpha = 0.24f), accentTint.copy(alpha = 0.16f), Color.Transparent),
            start = Offset(size.width * 0.34f, 0f),
            end = Offset(size.width * 0.64f, size.height),
          ),
        start = Offset(size.width * 0.34f, 0f),
        end = Offset(size.width * 0.64f, size.height),
        strokeWidth = 1.4f,
      )
    }

    CardPattern.DIAGONAL -> {
      // Subtle angled tonal sweep so brushed hairlines catch studio light
      drawRect(
        brush =
          Brush.linearGradient(
            0.0f to Color.Transparent,
            0.42f to lineTint.copy(alpha = if (finish.darkInkOnCard) 0.045f else 0.055f),
            0.68f to accentTint.copy(alpha = 0.11f),
            1.0f to Color.Transparent,
            start = Offset(0f, 0f),
            end = Offset(size.width, size.height),
          ),
      )
      val step = size.width / 14f
      val lightAlpha = if (finish.darkInkOnCard) 0.10f else 0.085f
      val shadowAlpha = if (finish.darkInkOnCard) 0.045f else 0.10f
      val highlightBrush =
        Brush.linearGradient(
          0.0f to lineTint.copy(alpha = lightAlpha * 0.35f),
          0.52f to lineTint.copy(alpha = lightAlpha * 1.25f),
          0.78f to accentTint.copy(alpha = 0.11f),
          1.0f to lineTint.copy(alpha = lightAlpha * 0.30f),
          start = Offset(0f, 0f),
          end = Offset(size.width, size.height),
        )
      val grooveBrush =
        Brush.linearGradient(
          0.0f to Color.Black.copy(alpha = shadowAlpha * 0.4f),
          0.55f to Color.Black.copy(alpha = shadowAlpha),
          1.0f to Color.Black.copy(alpha = shadowAlpha * 0.35f),
          start = Offset(0f, 0f),
          end = Offset(size.width, size.height),
        )
      for (i in -6..22) {
        val x = i * step
        drawLine(
          brush = highlightBrush,
          start = Offset(x, 0f),
          end = Offset(x + size.height * 0.72f, size.height),
          strokeWidth = 1.6f,
        )
        drawLine(
          brush = grooveBrush,
          start = Offset(x + 2.2f, 0f),
          end = Offset(x + 2.2f + size.height * 0.72f, size.height),
          strokeWidth = 1.0f,
        )
      }
    }

    CardPattern.PINSTRIPE -> {
      // Soft vertical & horizontal anodized sheen peeking through milled ribs
      drawRect(
        brush =
          Brush.horizontalGradient(
            0.0f to Color.Transparent,
            0.38f to lineTint.copy(alpha = 0.04f),
            0.74f to accentTint.copy(alpha = 0.12f),
            1.0f to Color.Transparent,
          ),
      )
      val step = size.width / 22f
      val ribLight = if (finish.darkInkOnCard) 0.10f else 0.09f
      val ribShadow = if (finish.darkInkOnCard) 0.05f else 0.11f
      val ribHighlightBrush =
        Brush.verticalGradient(
          0.0f to lineTint.copy(alpha = ribLight * 0.2f),
          0.35f to lineTint.copy(alpha = ribLight * 1.15f),
          0.65f to accentTint.copy(alpha = 0.12f),
          1.0f to lineTint.copy(alpha = ribLight * 0.2f),
        )
      val ribShadowBrush =
        Brush.verticalGradient(
          0.0f to Color.Black.copy(alpha = ribShadow * 0.2f),
          0.5f to Color.Black.copy(alpha = ribShadow),
          1.0f to Color.Black.copy(alpha = ribShadow * 0.2f),
        )
      for (i in 0..22) {
        val x = i * step
        drawLine(
          brush = ribHighlightBrush,
          start = Offset(x, 0f),
          end = Offset(x, size.height),
          strokeWidth = 1.25f,
        )
        drawLine(
          brush = ribShadowBrush,
          start = Offset(x + 1.8f, 0f),
          end = Offset(x + 1.8f, size.height),
          strokeWidth = 0.9f,
        )
      }
    }

    CardPattern.WAVES -> {
      // Soft atmospheric gradient wash behind sculpted contour ribbons
      drawRect(
        brush =
          Brush.radialGradient(
            colors = listOf(accentTint.copy(alpha = 0.18f), finish.secondaryColor.copy(alpha = 0.08f), Color.Transparent),
            center = Offset(size.width * 0.72f, size.height * 0.44f),
            radius = size.maxDimension * 0.72f,
          ),
      )
      val waveStrokeAlpha = if (finish.darkInkOnCard) 0.22f else 0.26f
      for (i in 0..6) {
        val yShift = i * (size.height * 0.11f)
        val crestAlpha = (waveStrokeAlpha - i * 0.022f).coerceAtLeast(0.08f)
        val wave =
          Path().apply {
            moveTo(-size.width * 0.05f, size.height * 0.85f - yShift * 0.35f)
            cubicTo(
              size.width * 0.28f,
              size.height * 0.35f + yShift * 0.45f,
              size.width * 0.62f,
              size.height * 0.98f - yShift * 0.55f,
              size.width * 1.05f,
              size.height * 0.18f + yShift * 0.35f,
            )
          }
        drawPath(
          path = wave,
          brush =
            Brush.linearGradient(
              0.0f to lineTint.copy(alpha = 0.04f),
              0.38f to accentTint.copy(alpha = crestAlpha),
              0.76f to lineTint.copy(alpha = crestAlpha * 0.85f),
              1.0f to Color.Transparent,
              start = Offset(0f, size.height * 0.8f),
              end = Offset(size.width, size.height * 0.2f),
            ),
          style = Stroke(width = 1.8f),
        )
      }
    }

    CardPattern.ORBIT -> {
      val center = Offset(size.width * 0.86f, size.height * 0.16f)
      drawRect(
        brush =
          Brush.radialGradient(
            colors = listOf(accentTint.copy(alpha = 0.22f), finish.secondaryColor.copy(alpha = 0.10f), Color.Transparent),
            center = center,
            radius = size.maxDimension * 0.78f,
          ),
      )
      val arcAlpha = if (finish.darkInkOnCard) 0.22f else 0.28f
      val ringBrushBase =
        Brush.linearGradient(
          0.0f to accentTint.copy(alpha = arcAlpha),
          0.52f to lineTint.copy(alpha = arcAlpha * 0.62f),
          1.0f to Color.Transparent,
          start = Offset(size.width, 0f),
          end = Offset(size.width * 0.15f, size.height),
        )
      for (i in 1..6) {
        val factor = (1f - i * 0.11f).coerceAtLeast(0.32f)
        drawCircle(
          brush =
            if (i <= 3) ringBrushBase
            else
              Brush.linearGradient(
                0.0f to accentTint.copy(alpha = arcAlpha * factor),
                0.65f to lineTint.copy(alpha = arcAlpha * factor * 0.45f),
                1.0f to Color.Transparent,
                start = Offset(size.width, 0f),
                end = Offset(size.width * 0.2f, size.height),
              ),
          radius = size.maxDimension * (0.14f + i * 0.11f),
          center = center,
          style = Stroke(width = if (i == 2 || i == 4) 1.8f else 1.1f),
        )
      }
    }

    CardPattern.CARBON -> {
      // Deep corner vignette + subtle specular top-right catchlight across weave
      drawRect(
        brush =
          Brush.linearGradient(
            0.0f to Color.Black.copy(alpha = if (finish.darkInkOnCard) 0.04f else 0.14f),
            0.55f to Color.Transparent,
            1.0f to accentTint.copy(alpha = 0.14f),
            start = Offset(0f, size.height),
            end = Offset(size.width, 0f),
          ),
      )
      val cell = size.width / 15f
      val baseAlpha = if (finish.darkInkOnCard) 0.085f else 0.075f
      val weaveBrush =
        Brush.linearGradient(
          0.0f to lineTint.copy(alpha = baseAlpha * 0.4f),
          0.55f to lineTint.copy(alpha = baseAlpha * 1.2f),
          1.0f to accentTint.copy(alpha = 0.12f),
          start = Offset(0f, size.height),
          end = Offset(size.width, 0f),
        )
      for (i in -8..20) {
        val x = i * cell
        drawLine(weaveBrush, Offset(x, 0f), Offset(x + size.height * 0.65f, size.height), strokeWidth = 1.1f)
        drawLine(weaveBrush, Offset(x + size.height * 0.65f, 0f), Offset(x, size.height), strokeWidth = 1.1f)
      }
      // Subtle fading micro-glints along upper-right weave intersections
      for (gx in 1..4) {
        for (gy in 1..2) {
          val dotAlpha = ((gx / 4f) * (if (gy == 1) 1f else 0.65f)) * 0.22f
          drawCircle(
            color = accentTint.copy(alpha = dotAlpha),
            radius = 1.7f,
            center = Offset(size.width * (0.58f + gx * 0.09f), size.height * (0.18f + gy * 0.22f)),
          )
        }
      }
    }

    CardPattern.SLASH -> {
      val slashTint =
        if (finish == CardFinish.OBSIDIAN) Color(0xFFD7A86E)
        else accentTint
      // Soft atmospheric under-bloom trailing beneath the diagonal horizon
      val underBloom =
        Path().apply {
          moveTo(0f, size.height * 0.88f)
          lineTo(size.width, size.height * 0.56f)
          lineTo(size.width, size.height)
          lineTo(0f, size.height)
          close()
        }
      drawPath(
        path = underBloom,
        brush =
          Brush.linearGradient(
            0.0f to slashTint.copy(alpha = 0.16f),
            0.55f to finish.secondaryColor.copy(alpha = 0.12f),
            1.0f to Color.Transparent,
            start = Offset(size.width * 0.65f, size.height * 0.65f),
            end = Offset(size.width * 0.25f, size.height),
          ),
      )
      val ribbon =
        Path().apply {
          moveTo(0f, size.height * 0.88f)
          lineTo(size.width, size.height * 0.56f)
          lineTo(size.width, size.height * 0.66f)
          lineTo(0f, size.height * 0.97f)
          close()
        }
      drawPath(
        path = ribbon,
        brush =
          Brush.linearGradient(
            0.0f to Color.Transparent,
            0.35f to slashTint.copy(alpha = if (finish.darkInkOnCard) 0.18f else 0.20f),
            0.78f to lineTint.copy(alpha = if (finish.darkInkOnCard) 0.14f else 0.16f),
            1.0f to slashTint.copy(alpha = if (finish.darkInkOnCard) 0.28f else 0.30f),
            start = Offset(0f, size.height * 0.92f),
            end = Offset(size.width, size.height * 0.58f),
          ),
      )
      drawLine(
        brush =
          Brush.linearGradient(
            0.0f to Color.Transparent,
            0.32f to slashTint.copy(alpha = if (finish.darkInkOnCard) 0.44f else 0.38f),
            1.0f to lineTint.copy(alpha = 0.34f),
            start = Offset(0f, size.height * 0.88f),
            end = Offset(size.width, size.height * 0.56f),
          ),
        start = Offset(0f, size.height * 0.88f),
        end = Offset(size.width, size.height * 0.56f),
        strokeWidth = 2.0f,
      )
      drawLine(
        brush =
          Brush.linearGradient(
            0.0f to Color.Transparent,
            0.45f to lineTint.copy(alpha = 0.18f),
            1.0f to slashTint.copy(alpha = 0.20f),
            start = Offset(0f, size.height * 0.97f),
            end = Offset(size.width, size.height * 0.66f),
          ),
        start = Offset(0f, size.height * 0.97f),
        end = Offset(size.width, size.height * 0.66f),
        strokeWidth = 1.1f,
      )
    }
  }
}

@Composable
fun CardPatternThumbnail(
  finish: CardFinish,
  pattern: CardPattern,
  modifier: Modifier = Modifier,
) {
  val shape = RoundedCornerShape(5.dp)
  Box(
    modifier =
      modifier
        .size(width = 28.dp, height = 18.dp)
        .clip(shape)
        .background(finish.baseColor)
        .border(0.75.dp, Color.White.copy(alpha = 0.25f), shape),
  ) {
    Canvas(modifier = Modifier.fillMaxSize()) {
      drawFinishBaseGradient(finish)
      drawCardPatternOverlay(finish, pattern)
    }
  }
}

@Composable
fun CardFrontSurfaceCanvas(
  finish: CardFinish,
  modifier: Modifier = Modifier,
  pattern: CardPattern = finish.defaultPattern,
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
      drawFinishBaseGradient(finish)
      drawCardPatternOverlay(finish, pattern)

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

    // Machined top-left specular bevel fading softly into dark bottom-right edge
    Box(
      modifier =
        Modifier
          .fillMaxSize()
          .border(
            width = 1.dp,
            brush =
              Brush.linearGradient(
                colors =
                  listOf(
                    Color.White.copy(alpha = if (finish.darkInkOnCard) 0.42f else 0.28f),
                    Color.White.copy(alpha = 0.08f),
                    Color.Black.copy(alpha = 0.16f),
                  ),
              ),
            shape = cardShape,
          ),
    )
  }
}

@Composable
fun rememberCardFrontBitmap(imageId: String?): ImageBitmap? {
  if (imageId.isNullOrBlank()) return null
  if (LocalInspectionMode.current) return null
  val context = LocalContext.current
  val cached = remember(imageId) { CardImageVault.cachedImage(imageId) }
  val loaded by
    produceState<ImageBitmap?>(initialValue = cached, key1 = imageId) {
      if (value == null) {
        value = CardImageVault.loadCardFront(context, imageId)
      }
    }
  return loaded ?: cached
}

@Composable
private fun rememberTopStripDarkInk(
  bitmap: ImageBitmap,
  fallbackDarkInk: Boolean,
): Boolean =
  remember(bitmap, fallbackDarkInk) {
    runCatching {
      val androidBmp = bitmap.asAndroidBitmap()
      val w = androidBmp.width
      val h = androidBmp.height
      if (w < 8 || h < 8) return@runCatching fallbackDarkInk
      var sumLum = 0f
      var count = 0
      val x0 = (w * 0.06f).toInt()
      val x1 = (w * 0.88f).toInt().coerceAtLeast(x0 + 1)
      val y0 = (h * 0.06f).toInt()
      val y1 = (h * 0.28f).toInt().coerceAtLeast(y0 + 1)
      val stepX = ((x1 - x0) / 10).coerceAtLeast(1)
      val stepY = ((y1 - y0) / 4).coerceAtLeast(1)
      var y = y0
      while (y <= y1 && y < h) {
        var x = x0
        while (x <= x1 && x < w) {
          val px = androidBmp.getPixel(x, y)
          val r = ((px shr 16) and 0xFF) / 255f
          val g = ((px shr 8) and 0xFF) / 255f
          val b = (px and 0xFF) / 255f
          sumLum += 0.299f * r + 0.587f * g + 0.114f * b
          count++
          x += stepX
        }
        y += stepY
      }
      if (count == 0) fallbackDarkInk else (sumLum / count) > 0.54f
    }.getOrDefault(fallbackDarkInk)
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
  val customFrontBitmap = rememberCardFrontBitmap(card.customFrontImageId)

  Box(
    modifier = modifier.clip(cardShape),
  ) {
    if (customFrontBitmap != null) {
      val backAppearance = card.resolveBackAppearance()
      val useDarkInk =
        rememberTopStripDarkInk(
          bitmap = customFrontBitmap,
          fallbackDarkInk = backAppearance.darkInkOnCard,
        )
      val photoInk = if (useDarkInk) Color(0xFF140C08) else Color.White
      val topMistColor = if (useDarkInk) Color(0x88FFFFFF) else Color(0x8C0B0C10)
      val textShadowColor = if (useDarkInk) Color(0x55FFFFFF) else Color(0x88000000)
      val titleText = card.nickname.ifBlank { card.issuer }

      Image(
        bitmap = customFrontBitmap,
        contentDescription = card.nickname.ifBlank { "Card front" },
        contentScale = ContentScale.Crop,
        modifier = Modifier.fillMaxSize(),
      )

      // Subtle top contrast gradient so floating card name stays legible over any card art
      if (titleText.isNotBlank() || card.digitsOnly.isNotEmpty() || receded) {
        Box(
          modifier =
            Modifier
              .fillMaxSize()
              .background(
                Brush.verticalGradient(
                  0.0f to if (receded) topMistColor.copy(alpha = 0.78f) else topMistColor.copy(alpha = 0.56f),
                  0.34f to Color.Transparent,
                  1.0f to if (receded) Color(0x280C1018) else Color.Transparent,
                ),
              ),
        )
        Box(
          modifier =
            Modifier
              .fillMaxSize()
              .padding(
                horizontal = if (compact) 8.dp else 20.dp,
                vertical = if (compact) 7.dp else if (receded) 14.dp else 16.dp,
              ),
        ) {
          if (titleText.isNotBlank()) {
            Text(
              text = titleText,
              color = photoInk,
              fontSize = if (compact) 9.sp else 15.sp,
              fontWeight = FontWeight.Bold,
              style =
                androidx.compose.ui.text.TextStyle(
                  shadow =
                    androidx.compose.ui.graphics.Shadow(
                      color = textShadowColor,
                      offset = Offset(0f, 1.5f),
                      blurRadius = 6f,
                    ),
                ),
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
              modifier = Modifier.align(Alignment.TopStart).padding(end = if (compact) 28.dp else 84.dp),
            )
          }
          if (card.digitsOnly.isNotEmpty()) {
            Text(
              text = "•••• ${card.last4}",
              color = photoInk.copy(alpha = 0.94f),
              fontSize = if (compact) 8.sp else 14.sp,
              fontWeight = FontWeight.Medium,
              style =
                androidx.compose.ui.text.TextStyle(
                  fontFeatureSettings = "tnum",
                  shadow =
                    androidx.compose.ui.graphics.Shadow(
                      color = textShadowColor,
                      offset = Offset(0f, 1.5f),
                      blurRadius = 6f,
                    ),
                ),
              modifier = Modifier.align(Alignment.TopEnd),
            )
          }
        }
      }
      Box(
        modifier =
          Modifier
            .fillMaxSize()
            .border(
              width = 1.dp,
              brush =
                Brush.linearGradient(
                  colors =
                    listOf(
                      Color.White.copy(alpha = 0.30f),
                      Color.White.copy(alpha = 0.08f),
                      Color.Black.copy(alpha = 0.22f),
                    ),
                ),
              shape = cardShape,
            ),
      )
      return
    }

    CardFrontSurfaceCanvas(
      finish = finish,
      pattern = card.pattern,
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
          tone = finish.emvChipTone,
          width = 13.dp,
          height = 9.dp,
          modifier = Modifier.align(Alignment.CenterStart),
        )
        Text(
          text = card.kind.displayLabel(DeckPalette.region).uppercase(),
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
          EmvChip(tone = finish.emvChipTone)
          Icon(
            imageVector = DeckIcons.Contactless,
            contentDescription = null,
            tint = ink.copy(alpha = 0.85f),
            modifier = Modifier.size(20.dp),
          )
        }

        Text(
          text = card.kind.displayLabel(DeckPalette.region).uppercase(),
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
  customBackColorArgb: Long? = null,
) {
  val appearance = com.deck.wallet.model.resolveCardBackAppearance(finish, customBackColorArgb)
  val isSwiggyWarm = !appearance.isCustomColor && finish == CardFinish.COPPER
  val isLightInkSurface = appearance.darkInkOnCard
  val ink = if (isLightInkSurface) Color(0xFF140C08) else Color.White

  Box(modifier = modifier.background(appearance.baseColor)) {
    Canvas(modifier = Modifier.fillMaxSize()) {
      if (isSwiggyWarm) {
        drawRect(
          brush =
            Brush.linearGradient(
              colors = listOf(Color(0xFFFFB655), Color(0xFFF17732), Color(0xFFFF9859)),
              start = Offset(0f, 0f),
              end = Offset(size.width, size.height),
            ),
        )
      } else {
        drawRect(
          brush =
            Brush.linearGradient(
              colors = listOf(appearance.secondaryColor, appearance.baseColor),
              start = Offset(0f, 0f),
              end = Offset(size.width, size.height),
            ),
        )
      }

      when (backStyle) {
        CardBackStyle.SATIN_GLOW -> {
          drawCircle(
            brush =
              Brush.radialGradient(
                colors = listOf(appearance.accentColor.copy(alpha = 0.28f), Color.Transparent),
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
                colors = listOf(appearance.accentColor.copy(alpha = 0.20f), Color.Transparent),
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
  onOpenBankAccount: () -> Unit = {},
) {
  val backAppearance = card.resolveBackAppearance()
  val isLightInkSurface = backAppearance.darkInkOnCard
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
      finish = backAppearance.presetFinish,
      backStyle = backStyle,
      cornerRadius = 16.dp,
      customBackColorArgb = card.customBackColorArgb,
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
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              if (card.hasBankDetails) {
                Row(
                  modifier =
                    Modifier
                      .clip(CircleShape)
                      .background(chipBg)
                      .border(0.75.dp, chipBorder, CircleShape)
                      .clickable(onClick = onOpenBankAccount)
                      .padding(horizontal = 10.dp, vertical = 5.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                  Icon(
                    imageVector = DeckIcons.Lock,
                    contentDescription = "Unlock bank account details",
                    tint = ink.copy(alpha = 0.88f),
                    modifier = Modifier.size(11.dp),
                  )
                  Text(
                    text = "Account",
                    color = ink.copy(alpha = 0.92f),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                  )
                }
              }
              if (DemoSampleDeck.isSampleCard(card)) {
                Box(
                  modifier =
                    Modifier
                      .clip(CircleShape)
                      .background(chipBg)
                      .border(0.75.dp, chipBorder, CircleShape)
                      .padding(horizontal = 9.dp, vertical = 4.dp),
                  contentAlignment = Alignment.Center,
                ) {
                  Text(
                    text = "Sample",
                    color = ink.copy(alpha = 0.72f),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                  )
                }
              } else {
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
  width: Dp = 38.dp,
  height: Dp = 27.dp,
) {
  EmvChip(
    tone = if (gold) com.deck.wallet.model.EmvChipTone.GOLD else com.deck.wallet.model.EmvChipTone.PLATINUM,
    modifier = modifier,
    width = width,
    height = height,
  )
}

@Composable
fun EmvChip(
  tone: com.deck.wallet.model.EmvChipTone = com.deck.wallet.model.EmvChipTone.GOLD,
  modifier: Modifier = Modifier,
  width: Dp = 38.dp,
  height: Dp = 27.dp,
) {
  val palette =
    when (tone) {
      com.deck.wallet.model.EmvChipTone.GOLD ->
        listOf(
          Color(0xFFF6E2A5),
          Color(0xFFD5B15E),
          Color(0xFFEDD284),
          Color(0xFFAC832E),
        )
      com.deck.wallet.model.EmvChipTone.PLATINUM ->
        listOf(
          Color(0xFFF4F6FA),
          Color(0xFFC5CCD6),
          Color(0xFFE7ECF2),
          Color(0xFF9AA3B0),
        )
      com.deck.wallet.model.EmvChipTone.TITANIUM ->
        listOf(
          Color(0xFF5A5E68),
          Color(0xFF33363E),
          Color(0xFF4B4F59),
          Color(0xFF23252C),
        )
    }

  val grooveColor =
    when (tone) {
      com.deck.wallet.model.EmvChipTone.GOLD -> Color(0xFF594010).copy(alpha = 0.70f)
      com.deck.wallet.model.EmvChipTone.PLATINUM -> Color(0xFF3D4552).copy(alpha = 0.65f)
      com.deck.wallet.model.EmvChipTone.TITANIUM -> Color(0xFFD5DAE3).copy(alpha = 0.56f)
    }

  val outerStroke =
    when (tone) {
      com.deck.wallet.model.EmvChipTone.GOLD -> Color(0xFF634812).copy(alpha = 0.65f)
      com.deck.wallet.model.EmvChipTone.PLATINUM -> Color(0xFF47505E).copy(alpha = 0.55f)
      com.deck.wallet.model.EmvChipTone.TITANIUM -> Color(0xFF14161B).copy(alpha = 0.85f)
    }

  val highlightRim =
    when (tone) {
      com.deck.wallet.model.EmvChipTone.GOLD -> Color(0xFFFFF7DB).copy(alpha = 0.55f)
      com.deck.wallet.model.EmvChipTone.PLATINUM -> Color.White.copy(alpha = 0.72f)
      com.deck.wallet.model.EmvChipTone.TITANIUM -> Color.White.copy(alpha = 0.22f)
    }

  Canvas(modifier = modifier.size(width, height)) {
    val w = size.width
    val h = size.height
    val corner = h * 0.20f
    val grooveW = (h * 0.042f).coerceAtLeast(0.75f)
    val rimW = (h * 0.045f).coerceAtLeast(0.8f)

    // Brushed metallic chip body
    drawRoundRect(
      brush =
        Brush.linearGradient(
          colors = palette,
          start = Offset.Zero,
          end = Offset(w, h),
        ),
      cornerRadius = CornerRadius(corner, corner),
    )

    // Subtle specular sheen band across chip surface
    drawRoundRect(
      brush =
        Brush.linearGradient(
          colors = listOf(Color.White.copy(alpha = 0.16f), Color.Transparent, Color.Black.copy(alpha = 0.10f)),
          start = Offset(0f, 0f),
          end = Offset(w, h),
        ),
      cornerRadius = CornerRadius(corner, corner),
    )

    // Micro-engraved ISO/IEC 7816-2 contact geometry (6 side pads + rounded center shield)
    val leftBridgeX = w * 0.31f
    val rightBridgeX = w * 0.69f
    val islandLeft = w * 0.34f
    val islandRight = w * 0.66f
    val islandTop = h * 0.24f
    val islandBottom = h * 0.76f
    val islandRadius = h * 0.12f

    // Center island border
    drawRoundRect(
      color = grooveColor,
      topLeft = Offset(islandLeft, islandTop),
      size = Size(islandRight - islandLeft, islandBottom - islandTop),
      cornerRadius = CornerRadius(islandRadius, islandRadius),
      style = Stroke(width = grooveW),
    )

    // Top & bottom center bridge lines
    drawLine(
      color = grooveColor,
      start = Offset(w * 0.50f, 0f),
      end = Offset(w * 0.50f, islandTop),
      strokeWidth = grooveW,
    )
    drawLine(
      color = grooveColor,
      start = Offset(w * 0.50f, islandBottom),
      end = Offset(w * 0.50f, h),
      strokeWidth = grooveW,
    )

    // Left vertical channel & 3 contact pads
    val leftChannelPath =
      androidx.compose.ui.graphics.Path().apply {
        moveTo(leftBridgeX, 0f)
        lineTo(leftBridgeX, h * 0.32f)
        quadraticTo(leftBridgeX, h * 0.50f, islandLeft, h * 0.50f)
        moveTo(leftBridgeX, h)
        lineTo(leftBridgeX, h * 0.68f)
        quadraticTo(leftBridgeX, h * 0.50f, islandLeft, h * 0.50f)
      }
    drawPath(
      path = leftChannelPath,
      color = grooveColor,
      style = Stroke(width = grooveW),
    )
    drawLine(
      color = grooveColor,
      start = Offset(0f, h * 0.33f),
      end = Offset(leftBridgeX, h * 0.33f),
      strokeWidth = grooveW,
    )
    drawLine(
      color = grooveColor,
      start = Offset(0f, h * 0.67f),
      end = Offset(leftBridgeX, h * 0.67f),
      strokeWidth = grooveW,
    )

    // Right vertical channel & 3 contact pads
    val rightChannelPath =
      androidx.compose.ui.graphics.Path().apply {
        moveTo(rightBridgeX, 0f)
        lineTo(rightBridgeX, h * 0.32f)
        quadraticTo(rightBridgeX, h * 0.50f, islandRight, h * 0.50f)
        moveTo(rightBridgeX, h)
        lineTo(rightBridgeX, h * 0.68f)
        quadraticTo(rightBridgeX, h * 0.50f, islandRight, h * 0.50f)
      }
    drawPath(
      path = rightChannelPath,
      color = grooveColor,
      style = Stroke(width = grooveW),
    )
    drawLine(
      color = grooveColor,
      start = Offset(rightBridgeX, h * 0.33f),
      end = Offset(w, h * 0.33f),
      strokeWidth = grooveW,
    )
    drawLine(
      color = grooveColor,
      start = Offset(rightBridgeX, h * 0.67f),
      end = Offset(w, h * 0.67f),
      strokeWidth = grooveW,
    )

    // Crisp recessed outer frame + top-left inner highlight bevel
    drawRoundRect(
      color = highlightRim,
      topLeft = Offset(rimW * 0.9f, rimW * 0.9f),
      size = Size((w - rimW * 1.8f).coerceAtLeast(1f), (h - rimW * 1.8f).coerceAtLeast(1f)),
      cornerRadius = CornerRadius((corner - rimW * 0.5f).coerceAtLeast(1f), (corner - rimW * 0.5f).coerceAtLeast(1f)),
      style = Stroke(width = (grooveW * 0.7f).coerceAtLeast(0.5f)),
    )
    drawRoundRect(
      color = outerStroke,
      cornerRadius = CornerRadius(corner, corner),
      style = Stroke(width = rimW),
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
    CardNetwork.DISCOVER -> {
      Text(
        text = "DISCOVER",
        color = ink,
        fontSize = 11.5.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = 0.6.sp,
      )
    }
    CardNetwork.DINERS -> {
      Text(
        text = "DINERS",
        color = ink,
        fontSize = 12.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = 0.5.sp,
      )
    }
    CardNetwork.JCB -> {
      Text(
        text = "JCB",
        color = ink,
        fontSize = 13.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = 0.5.sp,
      )
    }
    CardNetwork.UNIONPAY -> {
      Text(
        text = "UnionPay",
        color = ink,
        fontSize = 12.5.sp,
        fontWeight = FontWeight.SemiBold,
      )
    }
    CardNetwork.OTHER -> Unit
  }
}
