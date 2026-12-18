package com.deck.wallet.ui.components

import android.graphics.Rect
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.lerp
import com.deck.wallet.model.CardItem
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Full-screen card arrival transition inspired by physical card unboxing:
 * 1) Continues the cleared white bottom sheet while a subtle finish-tinted sleeve unfolds.
 * 2) Lifts & enlarges the card forward out of the sheet with a refined specular sheen.
 * 3) Pauses briefly with a quiet "Added to deck" label.
 * 4) Glides and settles cleanly into the active front slot of the stack.
 */
@Composable
fun CardAddedCelebrationOverlay(
  card: CardItem,
  startRect: Rect?,
  targetRect: Rect?,
  totalCardsCount: Int,
  onTouchdownReveal: () -> Unit,
  onFinished: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val density = LocalDensity.current
  val haptics = LocalHapticFeedback.current

  val liftProgress = remember(card.id) { Animatable(0f) }
  val landProgress = remember(card.id) { Animatable(0f) }
  val scrimAlpha = remember(card.id) { Animatable(0.95f) }
  val sleeveOpen = remember(card.id) { Animatable(0f) }
  val sleeveAlpha = remember(card.id) { Animatable(0f) }
  val sheenPhase = remember(card.id) { Animatable(-0.35f) }
  val labelAlpha = remember(card.id) { Animatable(0f) }

  LaunchedEffect(card.id) {
    // Beat 1: Unfold subtle sleeve & lift card out of the cleared sheet
    launch {
      sleeveAlpha.animateTo(1f, tween(180))
      delay(280L)
      sleeveAlpha.animateTo(0f, tween(280))
    }
    launch {
      sleeveOpen.animateTo(1f, tween(360, easing = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)))
    }
    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
    liftProgress.animateTo(
      targetValue = 1f,
      animationSpec = spring(dampingRatio = 0.78f, stiffness = 240f),
    )

    // Beat 2: Hero sheen + quiet confirmation caption while the sheet scrim clears
    launch {
      sheenPhase.animateTo(1.4f, tween(520, easing = CubicBezierEasing(0.32f, 0f, 0.2f, 1f)))
    }
    launch {
      labelAlpha.animateTo(1f, tween(180))
      delay(260L)
      labelAlpha.animateTo(0f, tween(170))
    }
    launch {
      delay(180L)
      scrimAlpha.animateTo(0f, tween(420, easing = CubicBezierEasing(0.3f, 0f, 0.2f, 1f)))
    }
    delay(320L)

    // Beat 3: Glide smoothly into the exact front slot of the real stack
    landProgress.animateTo(
      targetValue = 1f,
      animationSpec = tween(420, easing = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)),
    )
    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
    onTouchdownReveal()
    delay(60L)
    onFinished()
  }

  BoxWithConstraints(
    modifier = modifier.fillMaxSize(),
  ) {
    val viewportW = maxWidth.value
    val viewportH = maxHeight.value
    val viewportWPx = with(density) { maxWidth.toPx() }
    val viewportHPx = with(density) { maxHeight.toPx() }

    // Mirror DeckMainScreen's exact card & front-slot formula as fallback when targetRect isn't yet measured
    val logoHeightDp = if (viewportH <= 560f) 56f else 72f
    val logoTopBaseDp = if (viewportH <= 560f) 10f else 22f
    val logoSafeBottomDp = logoTopBaseDp + logoHeightDp + 16f
    val bottomDockReserve = if (viewportH <= 480f) 108f else 132f
    val available = max(160f, viewportH - logoSafeBottomDp - bottomDockReserve)
    val deckCardWidthDp = min(440f, min(viewportW * 0.87f, available / 1.24f))
    val deckCardHeightDp = deckCardWidthDp * 3f / 5f
    val maxSpreadDp = max(76f, available - deckCardHeightDp - 8f)
    val stackHeightForLayout =
      when (totalCardsCount) {
        1 -> deckCardHeightDp
        2 -> deckCardHeightDp + min(54f, maxSpreadDp * 0.38f)
        3 -> deckCardHeightDp + min(96f, maxSpreadDp * 0.58f)
        else -> deckCardHeightDp + min(maxSpreadDp, max(120f, deckCardHeightDp * 1.14f))
      }
    val fallbackFrontTopDp =
      if (totalCardsCount <= 3) {
        logoSafeBottomDp + (available - deckCardHeightDp) * 0.80f
      } else {
        val origin =
          (logoSafeBottomDp + (available - stackHeightForLayout) * 0.56f)
            .coerceAtLeast(logoSafeBottomDp)
        origin + (stackHeightForLayout - deckCardHeightDp)
      }

    val deckWidthPx = with(density) { deckCardWidthDp.dp.toPx() }
    val deckHeightPx = with(density) { deckCardHeightDp.dp.toPx() }
    val fallbackTargetCenterX = viewportWPx / 2f
    val fallbackTargetCenterY = with(density) { (fallbackFrontTopDp + deckCardHeightDp / 2f).dp.toPx() }

    val destWidthPx = targetRect?.width()?.toFloat()?.takeIf { it > 40f } ?: deckWidthPx
    val destCenterX = targetRect?.exactCenterX()?.takeIf { it > 1f } ?: fallbackTargetCenterX
    val destCenterY = targetRect?.exactCenterY()?.takeIf { it > 1f } ?: fallbackTargetCenterY

    val originWidthPx = startRect?.width()?.toFloat()?.takeIf { it > 40f } ?: with(density) { 256.dp.toPx() }
    val originCenterX = startRect?.exactCenterX()?.takeIf { it > 1f } ?: viewportWPx / 2f
    val originCenterY = startRect?.exactCenterY()?.takeIf { it > 1f } ?: viewportHPx * 0.56f

    // Hero enlarged presentation sits cleanly centered slightly above vertical midpoint
    val heroWidthPx = (deckWidthPx * 1.07f).coerceAtMost(viewportWPx * 0.92f)
    val heroCenterX = viewportWPx / 2f
    val heroCenterY = viewportHPx * 0.44f

    val lift = liftProgress.value.coerceIn(0f, 1.08f)
    val land = landProgress.value.coerceIn(0f, 1f)

    // Smoothly interpolate card center & scale across Start -> Hero -> Stack Target
    val baseCenterX = lerp(lerp(originCenterX, heroCenterX, lift), destCenterX, land)
    val baseCenterY = lerp(lerp(originCenterY, heroCenterY, lift), destCenterY, land)
    val currentScale =
      lerp(
        lerp(originWidthPx / deckWidthPx, heroWidthPx / deckWidthPx, lift),
        destWidthPx / deckWidthPx,
        land,
      )

    val restingTiltX = if (totalCardsCount <= 3) 4.5f else 2.2f
    val currentRotX = lerp(lerp(11f, -2f, lift.coerceIn(0f, 1f)), restingTiltX, land)
    val currentElevationDp = lerp(lerp(14f, 30f, lift.coerceIn(0f, 1f)), 18f, land)

    // Soft light backdrop that smoothly continues the cleared bottom sheet
    Box(
      modifier =
        Modifier
          .fillMaxSize()
          .background(Color(0xFFF6F6F8).copy(alpha = scrimAlpha.value)),
    )

    // Subtle folded card-sleeve pocket inspired by physical unboxing, tinted with the card's own finish
    val sleeveA = sleeveAlpha.value
    if (sleeveA > 0.01f) {
      val sleeveWidthDp = deckCardWidthDp * 0.90f
      val sleeveHeightDp = deckCardHeightDp * 0.88f
      val open = sleeveOpen.value
      val accentTint = card.finish.accentColor
      val baseTint = card.finish.secondaryColor
      val sleeveTopY = originCenterY - with(density) { (sleeveHeightDp * 0.56f).dp.toPx() }
      val sleeveLeftX = originCenterX - with(density) { (sleeveWidthDp / 2f).dp.toPx() }

      Box(
        modifier =
          Modifier
            .offset { IntOffset(sleeveLeftX.roundToInt(), sleeveTopY.roundToInt()) }
            .size(width = sleeveWidthDp.dp, height = sleeveHeightDp.dp)
            .graphicsLayer {
              alpha = sleeveA * 0.72f
              rotationX = -58f * open
              cameraDistance = 12f * density.density
              transformOrigin = TransformOrigin(0.5f, 1f)
              scaleX = 0.92f + 0.14f * open
              scaleY = 0.92f + 0.10f * open
            },
      ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
          drawRoundRect(
            brush =
              Brush.linearGradient(
                colors =
                  listOf(
                    Color.White.copy(alpha = 0.96f),
                    accentTint.copy(alpha = 0.22f),
                    baseTint.copy(alpha = 0.28f),
                  ),
                start = Offset(0f, 0f),
                end = Offset(size.width, size.height),
              ),
            size = Size(size.width, size.height),
            cornerRadius = CornerRadius(with(density) { 20.dp.toPx() }),
          )
        }
      }
    }

    // Hero flying card (always front face, sharp and legible)
    val cardTopLeftX = baseCenterX - deckWidthPx / 2f
    val cardTopLeftY = baseCenterY - deckHeightPx / 2f
    Box(
      modifier =
        Modifier
          .offset { IntOffset(cardTopLeftX.roundToInt(), cardTopLeftY.roundToInt()) }
          .width(deckCardWidthDp.dp)
          .aspectRatio(5f / 3f)
          .graphicsLayer {
            scaleX = currentScale
            scaleY = currentScale
            rotationX = currentRotX
            cameraDistance = 13f * density.density
            transformOrigin = TransformOrigin.Center
          }
          .shadow(
            elevation = currentElevationDp.dp,
            shape = RoundedCornerShape(16.dp),
            ambientColor = Color(0x1E141418),
            spotColor = Color(0x40141418),
          )
          .clip(RoundedCornerShape(16.dp)),
    ) {
      CardFrontFace(
        card = card,
        modifier = Modifier.fillMaxSize(),
      )

      // Delicate single specular sheen sweep at hero peak
      val phase = sheenPhase.value
      if (phase > -0.34f && phase < 1.39f) {
        Canvas(modifier = Modifier.fillMaxSize()) {
          val w = size.width
          val h = size.height
          drawRect(
            brush =
              Brush.linearGradient(
                colors =
                  listOf(
                    Color.Transparent,
                    Color.White.copy(alpha = if (card.finish.darkInkOnCard) 0.26f else 0.20f),
                    Color.Transparent,
                  ),
                start = Offset(w * (phase - 0.26f), 0f),
                end = Offset(w * (phase + 0.26f), h),
              ),
          )
        }
      }
    }

    // Whisper-quiet caption during the calm hero beat
    if (labelAlpha.value > 0.01f) {
      val captionY = heroCenterY + (deckHeightPx * (heroWidthPx / deckWidthPx)) / 2f + with(density) { 26.dp.toPx() }
      Box(
        modifier =
          Modifier
            .fillMaxSize()
            .graphicsLayer { alpha = labelAlpha.value },
        contentAlignment = Alignment.TopCenter,
      ) {
        Text(
          text = "Added to deck",
          color = Color(0xFF4A4A52),
          fontSize = 14.sp,
          fontWeight = FontWeight.Medium,
          modifier = Modifier.offset { IntOffset(0, captionY.roundToInt()) },
        )
      }
    }
  }
}
