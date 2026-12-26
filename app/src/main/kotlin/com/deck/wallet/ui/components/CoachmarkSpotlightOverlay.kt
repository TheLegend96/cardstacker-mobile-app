package com.deck.wallet.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.deck.wallet.model.CardItem
import com.deck.wallet.model.DeckFilter
import com.deck.wallet.ui.theme.DeckIcons
import kotlin.math.PI
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlinx.coroutines.delay

enum class CoachmarkStep {
  CARD_BROWSE,
  DOCK_FILTER,
  ADD_CARD,
  REMOVE_SAMPLES,
}

/**
 * Full-screen interactive spotlight walkthrough over a softly blurred background layer.
 * Uses live CRED-style tactile gesture motion, borderless physical card depth, and
 * concrete delete-flow visuals without wireframe strokes or redundant step dots.
 */
@Composable
fun CoachmarkSpotlightOverlay(
  activeCard: CardItem,
  previewCards: List<CardItem> = listOf(activeCard),
  allCount: Int,
  creditCount: Int,
  debitCount: Int,
  showFilters: Boolean,
  sampleCardsCount: Int,
  activeCardBounds: Rect?,
  addButtonBounds: Rect?,
  dockBounds: Rect?,
  onRemoveSamples: () -> Unit,
  onDismiss: () -> Unit,
  initialStep: Int = 0,
  modifier: Modifier = Modifier,
) {
  val density = LocalDensity.current
  val haptics = LocalHapticFeedback.current
  val isPreview = LocalInspectionMode.current
  val steps = CoachmarkStep.entries
  var stepIndex by remember(initialStep) { mutableIntStateOf(initialStep.coerceIn(0, steps.lastIndex)) }
  val step = steps[stepIndex]

  fun advanceOrFinish() {
    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
    if (stepIndex < steps.lastIndex) {
      stepIndex += 1
    } else {
      onDismiss()
    }
  }

  BackHandler(enabled = true) {
    if (stepIndex > 0) {
      stepIndex -= 1
    } else {
      onDismiss()
    }
  }

  BoxWithConstraints(
    modifier =
      modifier
        .fillMaxSize()
        .background(Color(0xBC06070B))
        .clickable(
          interactionSource = remember { MutableInteractionSource() },
          indication = null,
          onClick = {},
        ),
  ) {
    val viewportW = maxWidth.value
    val viewportH = maxHeight.value
    val viewportWPx = with(density) { maxWidth.toPx() }
    val viewportHPx = with(density) { maxHeight.toPx() }

    AnimatedContent(
      targetState = step,
      transitionSpec = {
        (fadeIn(tween(240, easing = FastOutSlowInEasing)) +
          scaleIn(tween(260, easing = FastOutSlowInEasing), initialScale = 0.98f)) togetherWith
          fadeOut(tween(150))
      },
      label = "coachmark_step",
    ) { currentStep ->
      Box(modifier = Modifier.fillMaxSize()) {
        when (currentStep) {
          CoachmarkStep.CARD_BROWSE -> {
            val fallbackW = with(density) { (viewportW * 0.87f).coerceAtMost(360f).dp.toPx() }
            val fallbackH = fallbackW * 3f / 5f
            val cardRect =
              activeCardBounds ?: Rect(
                left = (viewportWPx - fallbackW) * 0.5f,
                top = viewportHPx * 0.44f,
                right = (viewportWPx + fallbackW) * 0.5f,
                bottom = viewportHPx * 0.44f + fallbackH,
              )
            val cardWidthDp = with(density) { cardRect.width.toDp() }
            val cardTopDp = with(density) { cardRect.top.toDp() }
            val stackCards =
              remember(activeCard, previewCards) {
                val others = previewCards.filterNot { it.id == activeCard.id }.take(2)
                listOf(activeCard) + others
              }
            var frontIndex by remember(stackCards) { mutableIntStateOf(0) }
            var isCardFlipped by remember { mutableStateOf(false) }
            var isCardNumberRevealed by remember { mutableStateOf(false) }
            var hasInteractedCard by remember { mutableStateOf(false) }
            var dragOffsetY by remember { mutableFloatStateOf(0f) }

            val frontSampleCard = stackCards[frontIndex]
            val orderedBackCards =
              remember(stackCards, frontIndex) {
                if (stackCards.size <= 1) emptyList()
                else (1 until stackCards.size).map { delta ->
                  stackCards[(frontIndex + delta) % stackCards.size]
                }
              }
            val topPeekHeightDp = (orderedBackCards.size * 28f)
            val calloutBottomSpaceDp = (viewportH - cardTopDp.value + topPeekHeightDp + 34f).coerceAtLeast(180f)

            // Smooth CRED-style thumb glide until the user tries swiping or flipping themselves
            val gesturePhase =
              if (isPreview) 0.35f
              else {
                val infinite = rememberInfiniteTransition(label = "card_gesture")
                infinite.animateFloat(
                  initialValue = 0f,
                  targetValue = 1f,
                  animationSpec = infiniteRepeatable(tween(2400, easing = LinearEasing), RepeatMode.Restart),
                  label = "card_gesture_phase",
                ).value
              }
            val glideWave = if (hasInteractedCard) 0f else sin(gesturePhase * 2f * PI.toFloat())
            val glideShiftPx = with(density) { (glideWave * 10f).dp.toPx() } + dragOffsetY
            val tiltDeg = if (hasInteractedCard) (-dragOffsetY / 45f).coerceIn(-6f, 6f) else (-glideWave * 3.0f)
            val tapRingT = ((gesturePhase - 0.58f) / 0.28f).coerceIn(0f, 1f)
            val dragStepThresholdPx = with(density) { 48.dp.toPx() }

            // Render back sample cards peeking cleanly behind the interactive front card
            for (backDepth in orderedBackCards.lastIndex downTo 0) {
              val depth = backDepth + 1
              val backCard = orderedBackCards[backDepth]
              val backScale = (1f - depth * 0.06f)
              val backOffsetYDp = -(depth * 28f) + (glideWave * depth * 3f)
              Box(
                modifier =
                  Modifier
                    .offset {
                      IntOffset(
                        cardRect.left.roundToInt(),
                        (cardRect.top + with(density) { backOffsetYDp.dp.toPx() }).roundToInt(),
                      )
                    }
                    .width(cardWidthDp)
                    .aspectRatio(5f / 3f)
                    .graphicsLayer {
                      scaleX = backScale
                      scaleY = backScale
                      transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0.5f, 0f)
                    }
                    .shadow(16.dp, RoundedCornerShape(16.dp), ambientColor = Color(0x66000000))
                    .clip(RoundedCornerShape(16.dp)),
              ) {
                CardFrontFace(
                  card = backCard,
                  receded = true,
                  modifier = Modifier.fillMaxSize(),
                )
              }
            }

            // Interactive front card — real vertical swipe across sample stack + tap to 3D flip
            Box(
              modifier =
                Modifier
                  .offset { IntOffset(cardRect.left.roundToInt(), (cardRect.top + glideShiftPx).roundToInt()) }
                  .width(cardWidthDp)
                  .aspectRatio(5f / 3f)
                  .graphicsLayer {
                    scaleX = 1.015f
                    scaleY = 1.015f
                    rotationX = tiltDeg
                    cameraDistance = 14f * density.density
                  }
                  .pointerInput(stackCards.size, isCardFlipped) {
                    if (!isCardFlipped && stackCards.size > 1) {
                      detectVerticalDragGestures(
                        onDragEnd = { dragOffsetY = 0f },
                        onDragCancel = { dragOffsetY = 0f },
                        onVerticalDrag = { _, dragAmount ->
                          hasInteractedCard = true
                          dragOffsetY += dragAmount
                          if (dragOffsetY > dragStepThresholdPx) {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            frontIndex = (frontIndex + 1) % stackCards.size
                            dragOffsetY = 0f
                          } else if (dragOffsetY < -dragStepThresholdPx) {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            frontIndex = (frontIndex - 1 + stackCards.size) % stackCards.size
                            dragOffsetY = 0f
                          }
                        },
                      )
                    }
                  }
                  .shadow(28.dp, RoundedCornerShape(16.dp), ambientColor = Color(0x88000000), spotColor = Color(0xAA000000))
                  .clip(RoundedCornerShape(16.dp)),
            ) {
              FlippableCard(
                card = frontSampleCard,
                isFlipped = isCardFlipped,
                numberRevealed = isCardNumberRevealed,
                copiedField = null,
                onToggleFlip = {
                  haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                  hasInteractedCard = true
                  isCardFlipped = !isCardFlipped
                  if (!isCardFlipped) isCardNumberRevealed = false
                },
                onToggleReveal = { isCardNumberRevealed = !isCardNumberRevealed },
                onCopyNumber = {},
                onEdit = {},
                modifier = Modifier.fillMaxSize(),
              )

              if (!hasInteractedCard) {
                Box(
                  modifier =
                    Modifier
                      .align(Alignment.Center)
                      .offset(y = (glideWave * -18f).dp),
                  contentAlignment = Alignment.Center,
                ) {
                  if (tapRingT > 0.01f && tapRingT < 0.99f) {
                    Box(
                      modifier =
                        Modifier
                          .size((28f + tapRingT * 28f).dp)
                          .alpha((1f - tapRingT) * 0.65f)
                          .border(1.5.dp, Color.White, CircleShape),
                    )
                  }
                  TactileTouchOrb()
                }
              }
            }

            CoachmarkFloatingCopy(
              stepNumber = 1,
              totalSteps = steps.size,
              title = "Swipe and flip cards",
              body =
                if (isCardFlipped) {
                  "Card back shows digits, CVV, Copy, and Edit. Tap the card again to flip back, or click Next."
                } else {
                  "Swipe vertically to try switching ${frontSampleCard.nickname}, or tap it to flip and inspect details."
                },
              primaryLabel = "Next",
              onPrimaryClick = { advanceOrFinish() },
              onSkipClick = onDismiss,
              modifier =
                Modifier
                  .align(Alignment.BottomCenter)
                  .padding(horizontal = 28.dp)
                  .padding(bottom = calloutBottomSpaceDp.dp),
            )
          }

          CoachmarkStep.DOCK_FILTER -> {
            val measuredDockTopDp =
              if (dockBounds != null) with(density) { dockBounds.top.toDp().value }
              else viewportH - 92f

            var demoFilter by remember { mutableStateOf(DeckFilter.ALL) }
            var hasInteractedFilter by remember { mutableStateOf(false) }
            var searchPreviewActive by remember { mutableStateOf(false) }
            if (!isPreview) {
              LaunchedEffect(showFilters, hasInteractedFilter) {
                if (hasInteractedFilter) return@LaunchedEffect
                val sequence =
                  if (showFilters) {
                    buildList {
                      add(DeckFilter.ALL)
                      if (creditCount > 0) add(DeckFilter.CREDIT)
                      if (debitCount > 0) add(DeckFilter.DEBIT)
                    }
                  } else {
                    listOf(DeckFilter.ALL)
                  }
                var idx = 0
                while (sequence.size > 1 && !hasInteractedFilter) {
                  delay(950L)
                  if (hasInteractedFilter) break
                  idx = (idx + 1) % sequence.size
                  demoFilter = sequence[idx]
                }
              }
            }

            val orbSlideFrac =
              if (isPreview) 0.50f
              else {
                when (demoFilter) {
                  DeckFilter.ALL -> 0.16f
                  DeckFilter.CREDIT -> 0.50f
                  DeckFilter.DEBIT -> 0.84f
                }
              }

            Box(
              modifier =
                Modifier
                  .align(Alignment.BottomCenter)
                  .fillMaxWidth(),
            ) {
              WalletFloatingBottomDock(
                allCount = allCount,
                creditCount = creditCount,
                debitCount = debitCount,
                showFilters = showFilters,
                selectedFilter = demoFilter,
                onSelectFilter = { selected ->
                  haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                  hasInteractedFilter = true
                  searchPreviewActive = false
                  demoFilter = selected
                },
                onOpenSearch = {
                  haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                  hasInteractedFilter = true
                  searchPreviewActive = !searchPreviewActive
                },
              )

              if (showFilters && !hasInteractedFilter) {
                val pillCenterOffsetDp = ((orbSlideFrac - 0.5f) * 144f) - 29f
                Box(
                  modifier =
                    Modifier
                      .align(Alignment.Center)
                      .navigationBarsPadding()
                      .offset(x = pillCenterOffsetDp.dp, y = (-2).dp),
                ) {
                  TactileTouchOrb(sizeDp = 24.dp)
                }
              }
            }

            val liveFilterStatus =
              when {
                searchPreviewActive -> "Search filters live by bank, card network, or last 4 digits"
                demoFilter == DeckFilter.ALL -> "Showing all $allCount cards"
                demoFilter == DeckFilter.CREDIT -> "Filtered to $creditCount Credit cards"
                else -> "Filtered to $debitCount Savings cards"
              }
            CoachmarkFloatingCopy(
              stepNumber = 2,
              totalSteps = steps.size,
              title = "Switch Credit and Savings",
              body = "Try tapping All, Credit, Savings, or Search below ($liveFilterStatus). Click Next when ready.",
              primaryLabel = "Next",
              onPrimaryClick = { advanceOrFinish() },
              onSkipClick = onDismiss,
              modifier =
                Modifier
                  .align(Alignment.BottomCenter)
                  .padding(horizontal = 28.dp)
                  .padding(bottom = (viewportH - measuredDockTopDp + 38f).coerceAtLeast(136f).dp),
            )
          }

          CoachmarkStep.ADD_CARD -> {
            val btnSizePx = with(density) { 38.dp.toPx() }
            val fallbackLeftPx = viewportWPx - with(density) { (18 + 38 + 8 + 38).dp.toPx() }
            val fallbackTopPx = with(density) { 9.dp.toPx() }
            val addRect =
              addButtonBounds ?: Rect(
                left = fallbackLeftPx,
                top = fallbackTopPx,
                right = fallbackLeftPx + btnSizePx,
                bottom = fallbackTopPx + btnSizePx,
              )

            val tapProgress =
              if (isPreview) 0.42f
              else {
                val infinite = rememberInfiniteTransition(label = "add_tap")
                infinite.animateFloat(
                  initialValue = 0f,
                  targetValue = 1f,
                  animationSpec = infiniteRepeatable(tween(1900, easing = FastOutSlowInEasing), RepeatMode.Restart),
                  label = "add_tap_progress",
                ).value
              }
            val pressScale = if (tapProgress in 0.08f..0.28f) 0.92f else 1f
            val rippleRadiusDp = 24f + tapProgress * 22f
            val rippleAlpha = ((1f - tapProgress) * 0.55f).coerceIn(0f, 0.55f)

            Canvas(modifier = Modifier.fillMaxSize()) {
              drawCircle(
                color = Color.White.copy(alpha = rippleAlpha),
                radius = rippleRadiusDp.dp.toPx(),
                center = addRect.center,
                style = Stroke(width = 1.5.dp.toPx()),
              )
            }

            CalmChromeCircleButton(
              icon = DeckIcons.Plus,
              contentDescription = "Add card",
              onClick = { advanceOrFinish() },
              sizeDp = 38.dp,
              iconSizeDp = 17.dp,
              modifier =
                Modifier
                  .offset { IntOffset(addRect.left.roundToInt(), addRect.top.roundToInt()) }
                  .graphicsLayer {
                    scaleX = pressScale
                    scaleY = pressScale
                  },
            )

            Box(
              modifier =
                Modifier.offset {
                  IntOffset(
                    (addRect.center.x - with(density) { 8.dp.toPx() }).roundToInt(),
                    (addRect.center.y + with(density) { 4.dp.toPx() }).roundToInt(),
                  )
                },
            ) {
              TactileTouchOrb(sizeDp = 22.dp)
            }

            val calloutTopDp = with(density) { (addRect.bottom + 44.dp.toPx()).toDp() }
            CoachmarkFloatingCopy(
              stepNumber = 3,
              totalSteps = steps.size,
              title = "Add your own cards",
              body = "Tap + anytime to add a card. Type a bank or card name like HDFC or SBI to match its style offline.",
              primaryLabel = "Next",
              onPrimaryClick = { advanceOrFinish() },
              onSkipClick = onDismiss,
              modifier =
                Modifier
                  .align(Alignment.TopCenter)
                  .padding(top = calloutTopDp, start = 28.dp, end = 28.dp),
            )
          }

          CoachmarkStep.REMOVE_SAMPLES -> {
            val previewW = (viewportW - 56f).coerceIn(260f, 340f)
            val previewWPx = with(density) { previewW.dp.toPx() }
            val previewHPx = previewWPx * 3f / 5f
            val cardTopPx = (viewportHPx * 0.21f).coerceAtLeast(with(density) { 80.dp.toPx() })
            val cardLeftPx = (viewportWPx - previewWPx) * 0.5f

            val tapProgress =
              if (isPreview) 0.48f
              else {
                val infinite = rememberInfiniteTransition(label = "edit_card_hint")
                infinite.animateFloat(
                  initialValue = 0f,
                  targetValue = 1f,
                  animationSpec = infiniteRepeatable(tween(2200, easing = FastOutSlowInEasing), RepeatMode.Restart),
                  label = "edit_card_hint_progress",
                ).value
              }
            val cardFloatShiftPx = with(density) { (sin(tapProgress * 2f * PI.toFloat()) * 4f).dp.toPx() }

            // Pure borderless flipped card back — zero modal overlays covering it
            Box(
              modifier =
                Modifier
                  .offset { IntOffset(cardLeftPx.roundToInt(), (cardTopPx + cardFloatShiftPx).roundToInt()) }
                  .width(previewW.dp)
                  .aspectRatio(5f / 3f)
                  .graphicsLayer {
                    scaleX = 1.015f
                    scaleY = 1.015f
                  }
                  .shadow(28.dp, RoundedCornerShape(16.dp), ambientColor = Color(0x88000000), spotColor = Color(0xAA000000))
                  .clip(RoundedCornerShape(16.dp)),
            ) {
              FlippableCard(
                card = activeCard,
                isFlipped = true,
                numberRevealed = false,
                copiedField = null,
                onToggleFlip = {},
                onToggleReveal = {},
                onCopyNumber = {},
                onEdit = {},
                modifier = Modifier.fillMaxSize(),
              )

              // Soft tactile touch-orb over 'Edit' on top-right without any stroke ring
              Box(
                modifier =
                  Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 18.dp, end = 22.dp),
              ) {
                TactileTouchOrb(sizeDp = 20.dp)
              }
            }

            val calloutTopDp = with(density) { (cardTopPx + previewHPx + 36.dp.toPx()).toDp() }
            CoachmarkFloatingCopy(
              stepNumber = 4,
              totalSteps = steps.size,
              title = "Delete any card anytime",
              body = "Flip a card and tap Edit, then use the trash icon to burn it—or clear all sample cards together right now.",
              primaryLabel = "Keep exploring",
              onPrimaryClick = onDismiss,
              onSkipClick = if (sampleCardsCount > 0) onRemoveSamples else null,
              skipLabel = if (sampleCardsCount > 0) "Remove $sampleCardsCount samples" else "",
              skipIsDestructive = true,
              modifier =
                Modifier
                  .align(Alignment.TopCenter)
                  .padding(top = calloutTopDp, start = 28.dp, end = 28.dp)
                  .navigationBarsPadding(),
            )
          }
        }
      }
    }
  }
}

/** Subtle frosted touch indicator orb modeled on physical thumb-gesture demos. */
@Composable
private fun TactileTouchOrb(sizeDp: androidx.compose.ui.unit.Dp = 26.dp) {
  Box(
    modifier =
      Modifier
        .size(sizeDp)
        .shadow(6.dp, CircleShape, ambientColor = Color(0x40000000))
        .clip(CircleShape)
        .background(Color.White.copy(alpha = 0.28f))
        .border(1.2.dp, Color.White.copy(alpha = 0.78f), CircleShape),
    contentAlignment = Alignment.Center,
  ) {
    Box(
      modifier =
        Modifier
          .size(sizeDp * 0.42f)
          .clip(CircleShape)
          .background(Color.White.copy(alpha = 0.92f)),
    )
  }
}

/**
 * Borderless floating editorial typography sitting directly over the blurred canvas scrim—
 * clean step label, headline, concise explanation, and primary/secondary actions.
 */
@Composable
private fun CoachmarkFloatingCopy(
  stepNumber: Int,
  totalSteps: Int,
  title: String,
  body: String,
  primaryLabel: String,
  onPrimaryClick: () -> Unit,
  onSkipClick: (() -> Unit)?,
  skipLabel: String = "Skip",
  skipIsDestructive: Boolean = false,
  modifier: Modifier = Modifier,
) {
  Column(
    modifier = modifier.fillMaxWidth(),
    verticalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    Text(
      text = "$stepNumber of $totalSteps",
      color = Color.White.copy(alpha = 0.56f),
      fontSize = 12.sp,
      fontWeight = FontWeight.Medium,
      style = TextStyle(fontFeatureSettings = "tnum"),
    )

    Text(
      text = title,
      color = Color.White,
      fontSize = 22.sp,
      fontWeight = FontWeight.SemiBold,
      letterSpacing = (-0.4).sp,
    )

    Text(
      text = body,
      color = Color.White.copy(alpha = 0.78f),
      fontSize = 14.sp,
      lineHeight = 20.sp,
    )

    Spacer(Modifier.height(6.dp))

    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      if (onSkipClick != null && skipLabel.isNotBlank()) {
        Box(
          modifier =
            Modifier
              .then(
                if (skipIsDestructive) {
                  Modifier
                    .height(42.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF331B19))
                    .clickable(onClick = onSkipClick)
                    .padding(horizontal = 18.dp)
                } else {
                  Modifier
                    .clip(CircleShape)
                    .clickable(onClick = onSkipClick)
                    .padding(horizontal = 4.dp, vertical = 9.dp)
                },
              ),
          contentAlignment = Alignment.Center,
        ) {
          Text(
            text = skipLabel,
            color = if (skipIsDestructive) Color(0xFFFF8F75) else Color.White.copy(alpha = 0.68f),
            fontSize = 13.5.sp,
            fontWeight = FontWeight.Medium,
          )
        }
      } else {
        Spacer(Modifier.width(1.dp))
      }

      Row(
        modifier =
          Modifier
            .height(42.dp)
            .clip(CircleShape)
            .background(Color.White)
            .clickable(onClick = onPrimaryClick)
            .padding(horizontal = 20.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        Text(
          text = primaryLabel,
          color = Color(0xFF101012),
          fontSize = 14.sp,
          fontWeight = FontWeight.SemiBold,
        )
        if (primaryLabel == "Next") {
          Icon(
            imageVector = DeckIcons.ArrowRight,
            contentDescription = null,
            tint = Color(0xFF101012),
            modifier = Modifier.size(14.dp),
          )
        }
      }
    }
  }
}
