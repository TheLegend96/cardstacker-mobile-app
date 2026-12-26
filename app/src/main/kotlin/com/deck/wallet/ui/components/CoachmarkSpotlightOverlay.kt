package com.deck.wallet.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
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
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.deck.wallet.model.CardItem
import com.deck.wallet.model.DeckFilter
import com.deck.wallet.ui.theme.DeckHaptics
import com.deck.wallet.ui.theme.DeckIcons
import com.deck.wallet.ui.theme.DeckPalette
import com.deck.wallet.ui.theme.DeckSoundEffects
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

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
  val context = LocalContext.current
  val view = LocalView.current
  val scope = rememberCoroutineScope()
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
            val scrollPos = remember(stackCards) { Animatable(0f) }
            var isCardFlipped by remember { mutableStateOf(false) }
            var isCardNumberRevealed by remember { mutableStateOf(false) }
            var hasInteractedCard by remember { mutableStateOf(false) }
            var demoFinished by remember { mutableStateOf(false) }
            val ignoreTapsUntilMs = remember { mutableLongStateOf(0L) }
            val latestIsFlipped by rememberUpdatedState(isCardFlipped)

            val demoOrbAlpha = remember { Animatable(if (isPreview) 1f else 0f) }
            val demoOrbOffsetY = remember { Animatable(0f) }
            val demoOrbScale = remember { Animatable(1f) }
            val demoTapRing = remember { Animatable(if (isPreview) 0.4f else 0f) }

            val topPeekHeightDp = ((stackCards.size - 1) * 28f)
            val calloutBottomSpaceDp = (viewportH - cardTopDp.value + topPeekHeightDp + 34f).coerceAtLeast(180f)

            // Play one-shot interactive demo: swipe -> switch card -> tap & flip -> flip back -> hand over control
            LaunchedEffect(stackCards, isPreview, hasInteractedCard) {
              if (isPreview || hasInteractedCard || demoFinished) return@LaunchedEffect
              delay(360L)
              demoOrbAlpha.animateTo(1f, tween(220))

              if (stackCards.size > 1) {
                val swipeMove = launch {
                  scrollPos.animateTo(1f, tween(680, easing = FastOutSlowInEasing))
                }
                val orbSlide = launch {
                  demoOrbOffsetY.animateTo(44f, tween(680, easing = FastOutSlowInEasing))
                }
                swipeMove.join()
                orbSlide.join()
                delay(420L)
                demoOrbOffsetY.animateTo(0f, tween(240, easing = FastOutSlowInEasing))
              }

              // Tap pulse -> Flip card in 3D to show back details
              demoOrbScale.animateTo(0.84f, tween(110))
              launch {
                demoTapRing.snapTo(0.01f)
                demoTapRing.animateTo(1f, tween(420))
              }
              demoOrbScale.animateTo(1f, tween(140))
              isCardFlipped = true
              delay(1350L)

              // Tap pulse -> Flip card back to front & fade orb cleanly to user control
              demoOrbScale.animateTo(0.84f, tween(110))
              launch {
                demoTapRing.snapTo(0.01f)
                demoTapRing.animateTo(1f, tween(420))
              }
              demoOrbScale.animateTo(1f, tween(140))
              isCardFlipped = false
              delay(320L)

              demoOrbAlpha.animateTo(0f, tween(280))
              demoFinished = true
            }

            val orbVisibleAlpha by
              animateFloatAsState(
                targetValue = if (hasInteractedCard || demoFinished) 0f else demoOrbAlpha.value,
                animationSpec = tween(180),
                label = "coachmark_orb_alpha",
              )
            val dragDistancePx = with(density) { 148.dp.toPx() }
            val dragSlopPx = with(density) { 8.dp.toPx() }

            val pos = scrollPos.value
            val count = stackCards.size.coerceAtLeast(1)
            val countFloat = count.toFloat()
            val frontIdx = ((pos.roundToInt() % count) + count) % count
            val isSettledAtFront = abs(pos - pos.roundToInt()) < 0.08f
            val frontSampleCard = stackCards[frontIdx]

            data class CoachmarkCardPose(
              val index: Int,
              val card: CardItem,
              val depth: Float,
            )

            val orderedCards =
              remember(stackCards, pos) {
                stackCards.mapIndexed { i, card ->
                  var d = ((i - pos) % countFloat + countFloat) % countFloat
                  if (d > countFloat - 0.52f) {
                    d -= countFloat
                  }
                  CoachmarkCardPose(index = i, card = card, depth = d)
                }.sortedByDescending { it.depth }
              }

            // Full-stack gesture catcher matching CardStackStage's PointerEventPass.Initial fluidity
            Box(
              modifier =
                Modifier
                  .fillMaxSize()
                  .pointerInput(stackCards.size) {
                    if (stackCards.size <= 1) return@pointerInput
                    awaitEachGesture {
                      val down = awaitFirstDown(requireUnconsumed = false)
                      val downPos = down.position
                      // Only capture drags starting inside the card stack region (leave Copy/Next/Skip free)
                      val activeHitTop = cardRect.top - with(density) { (topPeekHeightDp + 24f).dp.toPx() }
                      val activeHitBottom = cardRect.bottom + with(density) { 48.dp.toPx() }
                      if (downPos.y < activeHitTop || downPos.y > activeHitBottom) return@awaitEachGesture

                      val velocityTracker = VelocityTracker()
                      velocityTracker.addPosition(down.uptimeMillis, downPos)
                      var movedBeyondSlop = false
                      var startPos = scrollPos.value
                      var lastHapticIdx = ((startPos.roundToInt() % count) + count) % count
                      var unflippedThisDrag = false

                      while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Initial)
                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                        val curPos = change.position
                        velocityTracker.addPosition(change.uptimeMillis, curPos)
                        val dy = curPos.y - downPos.y
                        val dist = hypot(curPos.x - downPos.x, dy)

                        if (!movedBeyondSlop && dist > dragSlopPx) {
                          movedBeyondSlop = true
                          hasInteractedCard = true
                          ignoreTapsUntilMs.longValue = android.os.SystemClock.uptimeMillis() + 360L
                          if (latestIsFlipped && !unflippedThisDrag) {
                            unflippedThisDrag = true
                            isCardFlipped = false
                            isCardNumberRevealed = false
                          }
                          scope.launch { scrollPos.stop() }
                          startPos = scrollPos.value
                        }

                        if (movedBeyondSlop) {
                          change.consume()
                          ignoreTapsUntilMs.longValue = android.os.SystemClock.uptimeMillis() + 360L
                          if (change.pressed) {
                            val nextPos = startPos + dy / dragDistancePx
                            scope.launch { scrollPos.snapTo(nextPos) }
                            val rounded = ((nextPos.roundToInt() % count) + count) % count
                            if (rounded != lastHapticIdx) {
                              lastHapticIdx = rounded
                              DeckHaptics.playSwipeDetent(context, view)
                              DeckSoundEffects.playScrollTick(context)
                            }
                          }
                        }

                        if (!change.pressed) break
                      }

                      if (movedBeyondSlop) {
                        ignoreTapsUntilMs.longValue = android.os.SystemClock.uptimeMillis() + 260L
                        val velY = velocityTracker.calculateVelocity().y / dragDistancePx
                        val projected = scrollPos.value + (velY * 0.14f).coerceIn(-0.75f, 0.75f)
                        val snapTarget = projected.roundToInt().toFloat()
                        scope.launch {
                          scrollPos.animateTo(
                            targetValue = snapTarget,
                            animationSpec = spring(dampingRatio = 0.84f, stiffness = 360f),
                          )
                        }
                      }
                    }
                  },
            ) {
              for (entry in orderedCards) {
                val depth = entry.depth
                val isExiting = depth < 0f
                val cardOffsetYDp =
                  when {
                    isExiting -> -depth * 138f
                    else -> -(depth * 28f)
                  }
                val cardScale =
                  when {
                    isExiting -> (1.015f + (-depth) * 0.055f).coerceAtMost(1.06f)
                    else -> (1.015f - depth * 0.06f).coerceAtLeast(0.84f)
                  }
                val cardAlpha =
                  when {
                    isExiting -> ((depth + 0.48f) / 0.34f).coerceIn(0f, 1f)
                    depth > countFloat - 1f -> ((countFloat - 0.55f - depth) / 0.42f).coerceIn(0f, 1f)
                    else -> 1f
                  }
                val cardTiltX = if (isExiting) (-depth) * 8f else 0f
                val cardZ = 200f - depth * 20f
                val isFrontEntry = entry.index == frontIdx
                val flippedForThisCard = isCardFlipped && isFrontEntry && isSettledAtFront

                if (cardAlpha > 0.01f) {
                  key(entry.card.id) {
                    Box(
                      modifier =
                        Modifier
                          .offset {
                            IntOffset(
                              cardRect.left.roundToInt(),
                              (cardRect.top + with(density) { cardOffsetYDp.dp.toPx() }).roundToInt(),
                            )
                          }
                          .width(cardWidthDp)
                          .aspectRatio(5f / 3f)
                          .zIndex(cardZ)
                          .graphicsLayer {
                            scaleX = cardScale
                            scaleY = cardScale
                            alpha = cardAlpha
                            rotationX = cardTiltX
                            cameraDistance = 14f * density.density
                            transformOrigin = TransformOrigin(0.5f, if (isExiting) 0.5f else 0f)
                          }
                          .shadow(
                            elevation = if (depth < 0.5f) 26.dp else 14.dp,
                            shape = RoundedCornerShape(16.dp),
                            ambientColor = Color(0x88000000),
                            spotColor = Color(0xAA000000),
                          )
                          .clip(RoundedCornerShape(16.dp)),
                    ) {
                      FlippableCard(
                        card = entry.card,
                        isFlipped = flippedForThisCard,
                        numberRevealed = isCardNumberRevealed && flippedForThisCard,
                        copiedField = null,
                        onToggleFlip = {
                          if (isFrontEntry && isSettledAtFront &&
                            android.os.SystemClock.uptimeMillis() >= ignoreTapsUntilMs.longValue
                          ) {
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            hasInteractedCard = true
                            isCardFlipped = !isCardFlipped
                            if (!isCardFlipped) isCardNumberRevealed = false
                          }
                        },
                        onToggleReveal = { isCardNumberRevealed = !isCardNumberRevealed },
                        onCopyNumber = {},
                        onEdit = {},
                        modifier = Modifier.fillMaxSize(),
                      )
                    }
                  }
                }
              }

              if (orbVisibleAlpha > 0.02f) {
                val ringT = demoTapRing.value
                Box(
                  modifier =
                    Modifier
                      .offset {
                        IntOffset(cardRect.left.roundToInt(), cardRect.top.roundToInt())
                      }
                      .width(cardWidthDp)
                      .aspectRatio(5f / 3f)
                      .zIndex(260f),
                  contentAlignment = Alignment.Center,
                ) {
                  Box(
                    modifier =
                      Modifier
                        .alpha(orbVisibleAlpha)
                        .offset(y = demoOrbOffsetY.value.dp)
                        .graphicsLayer {
                          scaleX = demoOrbScale.value
                          scaleY = demoOrbScale.value
                        },
                    contentAlignment = Alignment.Center,
                  ) {
                    if (ringT > 0.01f && ringT < 0.99f) {
                      Box(
                        modifier =
                          Modifier
                            .size((28f + ringT * 28f).dp)
                            .alpha((1f - ringT) * 0.65f)
                            .border(1.5.dp, Color.White, CircleShape),
                      )
                    }
                    TactileTouchOrb()
                  }
                }
              }
            }

            CoachmarkFloatingCopy(
              stepNumber = 1,
              totalSteps = steps.size,
              title = "Swipe and flip cards",
              body = "Swipe up or down to switch cards. Tap the front card to flip and see details.",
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
                if (!showFilters || hasInteractedFilter) return@LaunchedEffect
                // Gentle one-shot glance across Credit -> All, then rest until the user taps
                delay(420L)
                if (hasInteractedFilter) return@LaunchedEffect
                if (creditCount > 0) {
                  demoFilter = DeckFilter.CREDIT
                  delay(780L)
                }
                if (!hasInteractedFilter) {
                  demoFilter = DeckFilter.ALL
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

            val debitLabel = DeckPalette.region.debitLabel
            val interactivePillNote =
              when {
                searchPreviewActive -> "Search filters by bank, network, or last 4"
                demoFilter == DeckFilter.ALL -> "Showing all $allCount cards"
                demoFilter == DeckFilter.CREDIT -> "Showing $creditCount Credit cards"
                else -> "Showing $debitCount $debitLabel cards"
              }
            Column(
              modifier =
                Modifier
                  .align(Alignment.BottomCenter)
                  .padding(horizontal = 28.dp)
                  .padding(bottom = (viewportH - measuredDockTopDp + 34f).coerceAtLeast(132f).dp),
              verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
              CoachmarkFloatingCopy(
                stepNumber = 2,
                totalSteps = steps.size,
                title = "Switch Credit and $debitLabel",
                body = "Filter by Credit or $debitLabel below, or tap Search to look up any card.",
                primaryLabel = "Next",
                onPrimaryClick = { advanceOrFinish() },
                onSkipClick = onDismiss,
                modifier = Modifier.fillMaxWidth(),
              )

              if (hasInteractedFilter) {
                Box(
                  modifier =
                    Modifier
                      .clip(CircleShape)
                      .background(Color.White.copy(alpha = 0.14f))
                      .padding(horizontal = 12.dp, vertical = 6.dp),
                ) {
                  Text(
                    text = interactivePillNote,
                    color = Color.White.copy(alpha = 0.88f),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                  )
                }
              }
            }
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

            // Note: keep CoachmarkStep.ADD_CARD / REMOVE_SAMPLES infinite hints using smooth sin/animateFloatAsState
            val tapProgress =
              if (isPreview) 0.42f
              else 0.42f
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
              body = "Tap + anytime to save a card. Bank names match card colors offline.",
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

            val tapProgress = 0.48f
            val cardFloatShiftPx = 0f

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
              body = "Tap Edit on your own cards to update or delete them, or clear demo cards below.",
              primaryLabel = "Keep exploring",
              onPrimaryClick = onDismiss,
              onSkipClick = if (sampleCardsCount > 0) onRemoveSamples else null,
              skipLabel = if (sampleCardsCount > 0) "Remove $sampleCardsCount demo cards" else "",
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
