package com.deck.wallet.ui.components

import android.graphics.Rect
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import com.deck.wallet.model.CardItem
import com.deck.wallet.ui.theme.DeckHaptics
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Fully transparent card arrival animation over the live Deck stack:
 * - Zero white backdrop, zero rectangular sleeve boxes, zero distracting captions.
 * - Lifts the newly added card smoothly from its bottom-sheet position, gently enlarges it
 *   with a single refined specular sheen, then glides it squarely into the active front slot.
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
  val context = LocalContext.current
  val density = LocalDensity.current
  val view = LocalView.current

  val liftProgress = remember(card.id) { Animatable(0f) }
  val landProgress = remember(card.id) { Animatable(0f) }
  val sheenPhase = remember(card.id) { Animatable(-0.35f) }

  LaunchedEffect(card.id) {
    DeckHaptics.playCardAddedLift(context, view)
    liftProgress.animateTo(
      targetValue = 1f,
      animationSpec = spring(dampingRatio = 0.80f, stiffness = 280f),
    )

    launch {
      sheenPhase.animateTo(1.45f, tween(460, easing = CubicBezierEasing(0.32f, 0f, 0.2f, 1f)))
    }
    delay(220L)

    landProgress.animateTo(
      targetValue = 1f,
      animationSpec = tween(380, easing = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)),
    )
    DeckHaptics.playCardAddedTouchdown(context, view)
    onTouchdownReveal()
    delay(50L)
    onFinished()
  }

  BoxWithConstraints(modifier = modifier.fillMaxSize()) {
    val viewportW = maxWidth.value
    val viewportH = maxHeight.value
    val viewportWPx = with(density) { maxWidth.toPx() }
    val viewportHPx = with(density) { maxHeight.toPx() }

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
        logoSafeBottomDp + (available - deckCardHeightDp) * 0.68f
      } else {
        val origin =
          (logoSafeBottomDp + (available - stackHeightForLayout) * 0.48f)
            .coerceAtLeast(logoSafeBottomDp)
        origin + (stackHeightForLayout - deckCardHeightDp)
      }

    val deckWidthPx = with(density) { deckCardWidthDp.dp.toPx() }
    val deckHeightPx = with(density) { deckCardHeightDp.dp.toPx() }
    val destWidthPx = targetRect?.width()?.toFloat()?.takeIf { it > 40f } ?: deckWidthPx
    val destCenterX = targetRect?.exactCenterX()?.takeIf { it > 1f } ?: (viewportWPx / 2f)
    val destCenterY =
      targetRect?.exactCenterY()?.takeIf { it > 1f }
        ?: with(density) { (fallbackFrontTopDp + deckCardHeightDp / 2f).dp.toPx() }

    val originWidthPx = startRect?.width()?.toFloat()?.takeIf { it > 40f } ?: with(density) { 256.dp.toPx() }
    val originCenterX = startRect?.exactCenterX()?.takeIf { it > 1f } ?: (viewportWPx / 2f)
    val originCenterY = startRect?.exactCenterY()?.takeIf { it > 1f } ?: (viewportHPx * 0.54f)

    val heroWidthPx = (deckWidthPx * 1.05f).coerceAtMost(viewportWPx * 0.90f)
    val heroCenterX = viewportWPx / 2f
    val heroCenterY = viewportHPx * 0.45f

    val lift = liftProgress.value.coerceIn(0f, 1.06f)
    val land = landProgress.value.coerceIn(0f, 1f)

    val baseCenterX = lerp(lerp(originCenterX, heroCenterX, lift), destCenterX, land)
    val baseCenterY = lerp(lerp(originCenterY, heroCenterY, lift), destCenterY, land)
    val currentScale =
      lerp(
        lerp(originWidthPx / deckWidthPx, heroWidthPx / deckWidthPx, lift),
        destWidthPx / deckWidthPx,
        land,
      )
    val currentElevationDp = lerp(lerp(12f, 26f, lift.coerceIn(0f, 1f)), 16f, land)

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
            transformOrigin = TransformOrigin.Center
          }
          .shadow(
            elevation = currentElevationDp.dp,
            shape = RoundedCornerShape(16.dp),
            ambientColor = Color(0x1E141418),
            spotColor = Color(0x3D141418),
          )
          .clip(RoundedCornerShape(16.dp)),
    ) {
      CardFrontFace(
        card = card,
        modifier = Modifier.fillMaxSize(),
      )

      val phase = sheenPhase.value
      if (phase > -0.34f && phase < 1.44f) {
        Canvas(modifier = Modifier.fillMaxSize()) {
          val w = size.width
          val h = size.height
          drawRect(
            brush =
              Brush.linearGradient(
                colors =
                  listOf(
                    Color.Transparent,
                    Color.White.copy(alpha = if (card.finish.darkInkOnCard) 0.24f else 0.18f),
                    Color.Transparent,
                  ),
                start = Offset(w * (phase - 0.24f), 0f),
                end = Offset(w * (phase + 0.24f), h),
              ),
          )
        }
      }
    }
  }
}
