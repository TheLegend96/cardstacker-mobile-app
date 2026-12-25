package com.deck.wallet.ui.screens

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredHeight
import androidx.compose.foundation.layout.requiredWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.util.lerp
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.deck.wallet.R
import com.deck.wallet.model.AppSettings
import com.deck.wallet.model.CardItem
import com.deck.wallet.model.CardKind
import com.deck.wallet.model.DeckFilter
import com.deck.wallet.model.DeckViewMode
import com.deck.wallet.ui.components.CardFrontFace
import com.deck.wallet.ui.components.DeckMotion
import com.deck.wallet.ui.components.EmvChip
import com.deck.wallet.ui.components.FlippableCard
import com.deck.wallet.ui.components.WalletHardwareMetrics
import com.deck.wallet.ui.theme.DeckHaptics
import com.deck.wallet.ui.theme.DeckIcons
import com.deck.wallet.ui.theme.DeckSoundEffects
import com.deck.wallet.ui.theme.DeckPalette
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sign
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

private val SMALL_DECK_SCALES = floatArrayOf(1.06f, 1f, 0.925f, 0.855f, 0.785f)

@Composable
fun DeckMainScreen(
  cards: List<CardItem>,
  filter: DeckFilter,
  activeCardId: String?,
  isFlipped: Boolean,
  isNumberRevealed: Boolean,
  copiedField: String?,
  settings: AppSettings,
  isLocked: Boolean,
  lockError: String?,
  onUnlockClick: () -> Unit,
  onSelectFilter: (DeckFilter) -> Unit,
  onSelectCard: (String) -> Unit,
  onSelectCardAndFlip: (String) -> Unit = onSelectCard,
  onToggleFlip: () -> Unit,
  onClearFlip: () -> Unit = onToggleFlip,
  onToggleReveal: () -> Unit,
  onCopyNumber: (CardItem) -> Unit,
  onCopyExpiry: (CardItem) -> Unit,
  onCopyCvv: (CardItem) -> Unit,
  onFloatPip: (CardItem) -> Unit,
  onOpenAdd: () -> Unit,
  onOpenEdit: (CardItem) -> Unit,
  onOpenBankAccount: (CardItem) -> Unit = {},
  onToggleViewMode: () -> Unit,
  onOpenSettings: () -> Unit,
  onSaveFirstCard: (CardItem) -> Unit = {},
  onImportBackupCards: (List<CardItem>) -> Unit = {},
  biometricAvailable: Boolean = false,
  onEnableBiometricLock: (Boolean) -> Unit = {},
  onActiveCardBoundsChanged: (android.graphics.Rect) -> Unit,
  hiddenCardId: String? = null,
  stackCollapsed: Boolean = false,
  stackHidden: Boolean = false,
  suppressEmptyOnboarding: Boolean = false,
  modifier: Modifier = Modifier,
) {
  if (isLocked) {
    LockScreen(
      error = lockError,
      onUnlock = onUnlockClick,
      modifier = modifier,
    )
    return
  }

  val visibleCards =
    remember(cards, filter) {
      when (filter) {
        DeckFilter.ALL -> cards
        DeckFilter.CREDIT -> cards.filter { it.kind == CardKind.CREDIT }
        DeckFilter.DEBIT -> cards.filter { it.kind == CardKind.DEBIT }
      }
    }
  val activeCard =
    remember(visibleCards, activeCardId) {
      visibleCards.firstOrNull { it.id == activeCardId } ?: visibleCards.firstOrNull()
    }

  val creditCount = cards.count { it.kind == CardKind.CREDIT }
  val showFilters = creditCount > 0 && creditCount < cards.size

  Box(
    modifier =
      modifier
        .fillMaxSize()
        .background(
          Brush.linearGradient(
            colors = listOf(Color(0xFFEAEAEC), Color(0xFFE2E2E5), Color(0xFFDADADE)),
          ),
        )
        .statusBarsPadding(),
  ) {
    if (cards.isEmpty()) {
      if (!suppressEmptyOnboarding) {
        Box(modifier = Modifier.fillMaxSize().navigationBarsPadding()) {
          OnboardingExperience(
            hasCompletedOnboardingBefore = settings.hasCompletedOnboarding,
            biometricAvailable = biometricAvailable,
            initialBiometricLock = settings.requireBiometric,
            onSaveFirstCard = { card, lockEnabled ->
              if (biometricAvailable && lockEnabled != settings.requireBiometric) {
                onEnableBiometricLock(lockEnabled)
              }
              onSaveFirstCard(card)
            },
            onImportBackupCards = onImportBackupCards,
            onOpenSettings = onOpenSettings,
          )
        }
      }
    } else if (activeCard != null) {
      when (settings.viewMode) {
        DeckViewMode.STACK -> {
          CardStackStage(
            allCards = cards,
            cards = visibleCards,
            filter = filter,
            showFilters = showFilters,
            creditCount = creditCount,
            debitCount = cards.size - creditCount,
            activeCard = activeCard,
            isFlipped = isFlipped,
            isNumberRevealed = isNumberRevealed,
            copiedField = copiedField,
            onSelectFilter = onSelectFilter,
            onAddCard = { onOpenAdd() },
            onSelectCard = onSelectCard,
            onSelectCardAndFlip = onSelectCardAndFlip,
            onToggleFlip = onToggleFlip,
            onClearFlip = onClearFlip,
            onToggleReveal = onToggleReveal,
            onCopyNumber = { onCopyNumber(activeCard) },
            onEdit = { onOpenEdit(activeCard) },
            onOpenBankAccount = { onOpenBankAccount(activeCard) },
            onOpenSettings = onOpenSettings,
            onFloatPip = { onFloatPip(activeCard) },
            hiddenCardId = hiddenCardId,
            stackCollapsed = stackCollapsed,
            stackHidden = stackHidden,
            onActiveCardBoundsChanged = onActiveCardBoundsChanged,
            modifier = Modifier.fillMaxSize(),
          )
        }
        DeckViewMode.GRID,
        DeckViewMode.LIST -> {
          CardCatalogStage(
            viewMode = settings.viewMode,
            allCards = cards,
            cards = visibleCards,
            filter = filter,
            showFilters = showFilters,
            creditCount = creditCount,
            debitCount = cards.size - creditCount,
            activeCard = activeCard,
            isFlipped = isFlipped,
            isNumberRevealed = isNumberRevealed,
            copiedField = copiedField,
            onSelectFilter = onSelectFilter,
            onAddCard = { onOpenAdd() },
            onSelectCardAndFlip = onSelectCardAndFlip,
            onToggleFlip = onToggleFlip,
            onClearFlip = onClearFlip,
            onToggleReveal = onToggleReveal,
            onCopyNumber = { card -> onCopyNumber(card) },
            onEdit = { card -> onOpenEdit(card) },
            onOpenBankAccount = { card -> onOpenBankAccount(card) },
            onOpenSettings = onOpenSettings,
            onFloatPip = { card -> onFloatPip(card) },
            onActiveCardBoundsChanged = onActiveCardBoundsChanged,
            hiddenCardId = hiddenCardId,
            modifier = Modifier.fillMaxSize(),
          )
        }
      }
    }
  }
}

private class FilterCardFlight(
  val card: CardItem,
  val startYDp: Float,
  val startScale: Float,
  val startZ: Float,
  val xFactor: Animatable<Float, *>,
  val alpha: Animatable<Float, *>,
  val rotZ: Animatable<Float, *>,
)

private class FilterCardEntry(
  val xFactor: Animatable<Float, *>,
  val alpha: Animatable<Float, *>,
  val rotZ: Animatable<Float, *>,
)

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun CardStackStage(
  allCards: List<CardItem>,
  cards: List<CardItem>,
  filter: DeckFilter,
  showFilters: Boolean,
  creditCount: Int,
  debitCount: Int,
  activeCard: CardItem,
  isFlipped: Boolean,
  isNumberRevealed: Boolean,
  copiedField: String?,
  onSelectFilter: (DeckFilter) -> Unit,
  onAddCard: () -> Unit,
  onSelectCard: (String) -> Unit,
  onSelectCardAndFlip: (String) -> Unit,
  onToggleFlip: () -> Unit,
  onClearFlip: () -> Unit,
  onToggleReveal: () -> Unit,
  onCopyNumber: () -> Unit,
  onEdit: () -> Unit,
  onOpenBankAccount: () -> Unit = {},
  onOpenSettings: () -> Unit,
  onFloatPip: () -> Unit,
  hiddenCardId: String? = null,
  stackCollapsed: Boolean = false,
  stackHidden: Boolean = false,
  onActiveCardBoundsChanged: (android.graphics.Rect) -> Unit,
  modifier: Modifier = Modifier,
) {
  val density = LocalDensity.current
  val haptics = LocalHapticFeedback.current
  val scope = rememberCoroutineScope()
  val context = LocalContext.current
  val view = LocalView.current
  val isPreview = LocalInspectionMode.current

  // Subtle phone-tilt parallax ONLY for the bottom/frontmost card when flipped
  var parallaxX by remember { mutableFloatStateOf(0f) }
  var parallaxY by remember { mutableFloatStateOf(0f) }
  val parallaxFactor by
    animateFloatAsState(
      targetValue = if (isFlipped) 1f else 0f,
      animationSpec = tween(220),
      label = "flipped_parallax",
    )

  DisposableEffect(isPreview, isFlipped) {
    if (isPreview || !isFlipped) {
      parallaxX = 0f
      parallaxY = 0f
      return@DisposableEffect onDispose {}
    }
    val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
    val sensor =
      sensorManager?.getDefaultSensor(Sensor.TYPE_GAME_ROTATION_VECTOR)
        ?: sensorManager?.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
    if (sensorManager == null || sensor == null) return@DisposableEffect onDispose {}

    var baseRoll = 0f
    var basePitch = 0f
    var initialized = false
    val rotMatrix = FloatArray(9)
    val orientation = FloatArray(3)

    val listener =
      object : SensorEventListener {
        override fun onSensorChanged(event: SensorEvent) {
          SensorManager.getRotationMatrixFromVector(rotMatrix, event.values)
          SensorManager.getOrientation(rotMatrix, orientation)
          val pitch = orientation[1]
          val roll = orientation[2]
          if (!initialized) {
            basePitch = pitch
            baseRoll = roll
            initialized = true
            return
          }
          // Slowly drift resting baseline so holding phone at any angle feels centered
          basePitch += (pitch - basePitch) * 0.015f
          baseRoll += (roll - baseRoll) * 0.015f

          val targetX = ((roll - baseRoll) * 2.8f).coerceIn(-1f, 1f)
          val targetY = ((pitch - basePitch) * 2.8f).coerceIn(-1f, 1f)
          val nextX = parallaxX + (targetX - parallaxX) * 0.16f
          val nextY = parallaxY + (targetY - parallaxY) * 0.16f
          if (abs(nextX - parallaxX) > 0.004f) parallaxX = nextX
          if (abs(nextY - parallaxY) > 0.004f) parallaxY = nextY
        }

        override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
      }

    sensorManager.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_GAME)
    onDispose {
      sensorManager.unregisterListener(listener)
    }
  }

  val activeIndex = cards.indexOfFirst { it.id == activeCard.id }.coerceAtLeast(0)
  val latestIsFlipped by rememberUpdatedState(isFlipped)
  val latestOnClearFlip by rememberUpdatedState(onClearFlip)
  var position by remember(filter, cards.size) { mutableFloatStateOf(activeIndex.toFloat()) }
  var target by remember(filter, cards.size) { mutableFloatStateOf(activeIndex.toFloat()) }
  var velocity by remember(filter, cards.size) { mutableFloatStateOf(0f) }
  var springJob by remember(filter, cards.size) { mutableStateOf<Job?>(null) }
  var lastHapticIndex by remember(filter, cards.size) { mutableIntStateOf(activeIndex) }

  fun stopSpring() {
    springJob?.cancel()
    springJob = null
    velocity = 0f
  }

  fun animateTo(
    nextTarget: Float,
    initialVelocity: Float = velocity,
    flipOnArrive: Boolean = false,
    playThudOnSettle: Boolean = false,
  ) {
    if (abs(position - nextTarget) > 0.002f && latestIsFlipped) {
      latestOnClearFlip()
    }
    target = nextTarget
    velocity = initialVelocity
    springJob?.cancel()
    springJob =
      scope.launch {
        var lastNanos = 0L
        while (isActive) {
          val done =
            withFrameNanos { now ->
              val dt =
                if (lastNanos == 0L) 0.016f
                else ((now - lastNanos) / 1_000_000_000f).coerceIn(0.001f, 0.032f)
              lastNanos = now

              val step = DeckMotion.springStep(position, velocity, target, dt)
              position = step.position
              velocity = step.velocity

              val rounded = DeckMotion.wrap(position.roundToInt(), cards.size)
              if (rounded != lastHapticIndex) {
                lastHapticIndex = rounded
                DeckHaptics.playSwipeDetent(context, view)
                DeckSoundEffects.playScrollTick(context)
              }

              if (abs(position - target) < 0.002f && abs(velocity) < 0.025f) {
                position = target
                velocity = 0f
                val selected = cards[DeckMotion.wrap(target.roundToInt(), cards.size)]
                if (flipOnArrive) {
                  DeckHaptics.playSwipeSnapThud(context, view)
                  DeckSoundEffects.playSnapThud(context)
                  onSelectCardAndFlip(selected.id)
                } else {
                  if (playThudOnSettle) {
                    DeckHaptics.playSwipeSnapThud(context, view)
                    DeckSoundEffects.playSnapThud(context)
                  }
                  if (selected.id != activeCard.id) {
                    onSelectCard(selected.id)
                  }
                }
                true
              } else {
                false
              }
            }
          if (done) break
        }
      }
  }

  // Collapse/fan-out progress for focused Add-card & Delete-card solo moments
  val collapseProgress by
    animateFloatAsState(
      targetValue = if (stackCollapsed) 1f else 0f,
      animationSpec =
        if (stackCollapsed) tween(220, easing = CubicBezierEasing(0.4f, 0f, 1f, 1f))
        else spring(dampingRatio = 0.72f, stiffness = 200f),
      label = "stack_collapse",
    )
  val stackVisibilityAlpha by
    animateFloatAsState(
      targetValue = if (stackHidden) 0f else 1f,
      animationSpec = if (stackHidden) tween(140) else tween(220),
      label = "stack_visibility",
    )

  // Per-card horizontal flight state for side-by-side filter switching (All / Credit / Debit)
  var prevFilter by remember { mutableStateOf(filter) }
  var prevVisibleCards by remember { mutableStateOf(cards) }
  val lastRenderedPose = remember { mutableMapOf<String, Triple<Float, Float, Float>>() }
  val exitingFlights = remember { mutableStateListOf<FilterCardFlight>() }
  val enteringEntries = remember { mutableStateMapOf<String, FilterCardEntry>() }

  LaunchedEffect(filter) {
    val oldFilter = prevFilter
    val oldCards = prevVisibleCards
    val newCards = cards
    prevFilter = filter
    prevVisibleCards = newCards
    if (oldFilter == filter) return@LaunchedEffect

    val oldIds = oldCards.map { it.id }.toSet()
    val newIds = newCards.map { it.id }.toSet()
    val leavingCards = oldCards.filter { it.id !in newIds }
    val arrivingCards = newCards.filter { it.id !in oldIds }

    val (exitDir, enterDir) =
      when {
        oldFilter == DeckFilter.CREDIT && filter == DeckFilter.DEBIT -> -1f to 1f
        oldFilter == DeckFilter.DEBIT && filter == DeckFilter.CREDIT -> 1f to -1f
        oldFilter == DeckFilter.CREDIT && filter == DeckFilter.ALL -> -1f to -1f
        oldFilter == DeckFilter.DEBIT && filter == DeckFilter.ALL -> -1f to 1f
        else -> -1f to 1f
      }

    exitingFlights.clear()
    enteringEntries.clear()

    // Calm, visible horizontal fly-out behind the active stack for cards leaving due to filter criteria
    leavingCards.forEachIndexed { orderIdx, card ->
      val pose = lastRenderedPose[card.id] ?: Triple(200f, 0.92f, 600f - orderIdx * 40f)
      val flight =
        FilterCardFlight(
          card = card,
          startYDp = pose.first,
          startScale = pose.second,
          startZ = (275f - orderIdx * 6f).coerceIn(210f, 285f),
          xFactor = Animatable(0f),
          alpha = Animatable(1f),
          rotZ = Animatable(0f),
        )
      exitingFlights.add(flight)
      launch {
        delay(orderIdx.coerceAtMost(6) * 35L)
        launch {
          flight.xFactor.animateTo(
            targetValue = exitDir * 1.28f,
            animationSpec = tween(480, easing = CubicBezierEasing(0.32f, 0f, 0.28f, 1f)),
          )
        }
        launch {
          flight.rotZ.animateTo(
            targetValue = exitDir * 7.5f,
            animationSpec = tween(480, easing = CubicBezierEasing(0.32f, 0f, 0.28f, 1f)),
          )
        }
        launch {
          delay(210L)
          flight.alpha.animateTo(0f, tween(270))
        }
        delay(500L)
        exitingFlights.remove(flight)
      }
    }

    // Smooth staggered horizontal arrival from left/right for newly matching cards
    arrivingCards.forEachIndexed { orderIdx, card ->
      val entry =
        FilterCardEntry(
          xFactor = Animatable(enterDir * 1.22f),
          alpha = Animatable(0f),
          rotZ = Animatable(enterDir * 6.5f),
        )
      enteringEntries[card.id] = entry
      launch {
        delay(orderIdx.coerceAtMost(6) * 45L + 75L)
        launch { entry.alpha.animateTo(1f, tween(220)) }
        launch {
          entry.xFactor.animateTo(
            targetValue = 0f,
            animationSpec = tween(540, easing = CubicBezierEasing(0.18f, 0.90f, 0.24f, 1f)),
          )
        }
        launch {
          entry.rotZ.animateTo(
            targetValue = 0f,
            animationSpec = tween(540, easing = CubicBezierEasing(0.18f, 0.90f, 0.24f, 1f)),
          )
        }
        delay(560L)
        enteringEntries.remove(card.id)
      }
    }
  }

  // Keep prevVisibleCards in sync when cards are added/deleted on the same filter
  LaunchedEffect(cards) {
    if (prevFilter == filter) {
      prevVisibleCards = cards
    }
  }

  // Keep continuous spring synchronized when activeCard changes externally (e.g. filter/add)
  LaunchedEffect(activeIndex, cards.size) {
    val forward = DeckMotion.wrapFloat(activeIndex - target, cards.size.coerceAtLeast(1))
    val delta = if (forward > cards.size / 2f) forward - cards.size else forward
    if (abs(delta) > 0.01f) {
      animateTo(target + delta)
    }
  }

  // Animated metallic Titanium Cardholder launch & fan-out reveal (hold 340ms -> smooth unsheathe & fan)
  val launchAnim = remember { Animatable(if (isPreview) 1f else 0f) }
  var launchReplayNonce by remember { mutableIntStateOf(0) }
  LaunchedEffect(launchReplayNonce) {
    if (isPreview) {
      launchAnim.snapTo(1f)
      return@LaunchedEffect
    }
    if (launchReplayNonce > 0) {
      if (latestIsFlipped) latestOnClearFlip()
      stopSpring()
      launchAnim.animateTo(
        targetValue = 0f,
        animationSpec = tween(320, easing = FastOutSlowInEasing),
      )
    } else {
      launchAnim.snapTo(0f)
    }
    delay(340L)
    launchAnim.animateTo(
      targetValue = 1f,
      animationSpec = tween(720, easing = LinearEasing),
    )
    DeckHaptics.playSwipeSnapThud(context, view)
  }

  val p = launchAnim.value.coerceIn(0f, 1f)
  val navBarBottomDp = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding().value

  BoxWithConstraints(modifier = modifier.fillMaxSize().clipToBounds()) {
    val viewportW = maxWidth.value
    val viewportH = maxHeight.value

    // Sacred top logo safe zone so even 10-20+ stacked cards never crowd or touch the Flame icon
    val logoHeightDp = if (viewportH <= 560f) 56f else 72f
    val logoTopBaseDp = if (viewportH <= 560f) 10f else 22f
    val logoSafeBottomDp = logoTopBaseDp + logoHeightDp + 16f

    val frame =
      WalletHardwareMetrics.compute(
        viewportW = viewportW,
        viewportH = viewportH,
        navBarBottomDp = navBarBottomDp,
        launchProgress = p,
      )
    val fanT = frame.fanT
    val dockUiT = frame.dockUiT

    val available = max(160f, viewportH - logoSafeBottomDp - frame.bottomDockReserveDp)
    val cardWidthDp = min(440f, min(viewportW * 0.87f, available / 1.24f))
    val cardHeightDp = cardWidthDp * 3f / 5f

    val ratio = cardWidthDp / 440f
    val maxSpreadDp = max(76f, available - cardHeightDp - 8f)
    val stackHeightForLayout =
      when (cards.size) {
        1 -> cardHeightDp
        2 -> cardHeightDp + min(54f, maxSpreadDp * 0.38f)
        3 -> cardHeightDp + min(96f, maxSpreadDp * 0.58f)
        else -> cardHeightDp + min(maxSpreadDp, max(120f, cardHeightDp * 1.14f))
      }
    // Keep 1–3 cards and 4+ cards balanced cleanly in the lower-middle thumb zone
    val frontTopTarget =
      if (cards.size <= 3) {
        logoSafeBottomDp + (available - cardHeightDp) * 0.68f
      } else {
        val origin =
          (logoSafeBottomDp + (available - stackHeightForLayout) * 0.48f)
            .coerceAtLeast(logoSafeBottomDp)
        origin + (stackHeightForLayout - cardHeightDp)
      }
    val smallDeckOrigin =
      (frontTopTarget - (stackHeightForLayout - cardHeightDp))
        .coerceAtLeast(logoSafeBottomDp)
    val animatedSmallDeckOrigin by
      animateFloatAsState(
        targetValue = smallDeckOrigin,
        animationSpec = spring(dampingRatio = 0.86f, stiffness = 340f),
        label = "deck_origin_glide",
      )
    val exit = (viewportH - smallDeckOrigin) / ratio + 36f

    val smallPoseStops =
      remember(cards.size, cardHeightDp, ratio, frontTopTarget, smallDeckOrigin) {
        when (cards.size) {
          1 -> floatArrayOf(0f, 0f)
          2 -> {
            val backY = 0f
            val frontY = (frontTopTarget - smallDeckOrigin) / ratio
            floatArrayOf(frontY + 120f / ratio, frontY, backY, backY - 14f)
          }
          3 -> {
            val frontY = (frontTopTarget - smallDeckOrigin) / ratio
            val midY = frontY * 0.48f
            val backY = 0f
            floatArrayOf(frontY + 120f / ratio, frontY, midY, backY, backY - 14f)
          }
          else -> FloatArray(0)
        }
      }

    val singleCardDragY = remember { mutableFloatStateOf(0f) }
    val dragDistancePx = with(density) { (if (cards.size <= 3) 108.dp else 124.dp).toPx() }
    val dragSlopPx = with(density) { 6.dp.toPx() }
    val minCommitPx = with(density) { 20.dp.toPx() }
    val ignoreTapsUntilMs = remember { mutableLongStateOf(0L) }
    val lastDownWasStationaryTap = remember { mutableStateOf(false) }
    val velocityTracker = remember { VelocityTracker() }

    fun canAcceptCardTap(): Boolean {
      if (launchAnim.value < 0.99f) return false
      if (!lastDownWasStationaryTap.value) return false
      if (android.os.SystemClock.uptimeMillis() < ignoreTapsUntilMs.longValue) return false
      if (abs(position - target) > 0.08f) return false
      lastDownWasStationaryTap.value = false
      return true
    }

    Box(
      modifier =
        Modifier
          .fillMaxSize()
          .pointerInput(cards.size, dragDistancePx) {
            awaitEachGesture {
              val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
              if (launchAnim.value < 0.99f) return@awaitEachGesture
              val downPos = down.position
              val downUptime = down.uptimeMillis
              val wasSettledOnDown =
                abs(position - target) < 0.08f &&
                  abs(velocity) < 0.14f &&
                  (springJob?.isActive != true)

              lastDownWasStationaryTap.value = false
              velocityTracker.resetTracking()
              velocityTracker.addPosition(downUptime, downPos)

              var lastPos = downPos
              var lastUptime = downUptime
              var startPos = position
              var maxTravelPx = 0f
              var movedBeyondSlop = false
              var requestedUnflipThisGesture = false
              var multiTouch = false
              var detented = false

              while (true) {
                val event = awaitPointerEvent(PointerEventPass.Initial)
                if (event.changes.count { it.pressed } > 1) {
                  multiTouch = true
                }
                val change = event.changes.firstOrNull { it.id == down.id } ?: break

                // Measure movement & velocity BEFORE checking !pressed so fast 1-frame flicks are caught
                lastPos = change.position
                lastUptime = change.uptimeMillis
                velocityTracker.addPosition(lastUptime, lastPos)

                val dx = lastPos.x - downPos.x
                val dy = lastPos.y - downPos.y
                val dist = kotlin.math.hypot(dx, dy)
                if (dist > maxTravelPx) maxTravelPx = dist

                if (!movedBeyondSlop && (maxTravelPx > dragSlopPx || multiTouch)) {
                  movedBeyondSlop = true
                  ignoreTapsUntilMs.longValue = android.os.SystemClock.uptimeMillis() + 380L
                  if (cards.size >= 2) {
                    if (latestIsFlipped && !requestedUnflipThisGesture) {
                      requestedUnflipThisGesture = true
                      latestOnClearFlip()
                    }
                    stopSpring()
                    startPos = position
                  }
                }

                if (movedBeyondSlop) {
                  // Consume EVERY drag event including the final UP event so clickable children never fire
                  change.consume()
                  ignoreTapsUntilMs.longValue = android.os.SystemClock.uptimeMillis() + 380L
                  if (change.pressed) {
                    if (cards.size == 1) {
                      val maxPullPx = with(density) { 46.dp.toPx() }
                      singleCardDragY.floatValue = maxPullPx * kotlin.math.tanh(dy / (maxPullPx * 2.1f))
                      if (!detented && abs(dy) > with(density) { 36.dp.toPx() }) {
                        detented = true
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                      }
                    } else {
                      if (latestIsFlipped && !requestedUnflipThisGesture) {
                        requestedUnflipThisGesture = true
                        latestOnClearFlip()
                      }
                      position = startPos + dy / dragDistancePx
                      val rounded = DeckMotion.wrap(position.roundToInt(), cards.size)
                      if (rounded != lastHapticIndex) {
                        lastHapticIndex = rounded
                        DeckHaptics.playSwipeDetent(context, view)
                        DeckSoundEffects.playScrollTick(context)
                      }
                    }
                  }
                }

                if (!change.pressed) {
                  break
                }
              }

              if (movedBeyondSlop) {
                lastDownWasStationaryTap.value = false
                ignoreTapsUntilMs.longValue = android.os.SystemClock.uptimeMillis() + 240L
                if (cards.size == 1) {
                  scope.launch {
                    var v = 0f
                    var p = singleCardDragY.floatValue
                    var last = 0L
                    while (isActive) {
                      val done =
                        withFrameNanos { now ->
                          val dt = if (last == 0L) 0.016f else ((now - last) / 1_000_000_000f).coerceIn(0.001f, 0.032f)
                          last = now
                          val step = DeckMotion.springStep(p, v, 0f, dt)
                          p = step.position
                          v = step.velocity
                          singleCardDragY.floatValue = p
                          abs(p) < 0.3f && abs(v) < 1f
                        }
                      if (done) {
                        singleCardDragY.floatValue = 0f
                        break
                      }
                    }
                  }
                } else {
                  val velY = velocityTracker.calculateVelocity().y
                  val totalDy = lastPos.y - downPos.y
                  val baseSteps = (totalDy / dragDistancePx).roundToInt()
                  val flickBonus = if (abs(velY) > 2200f) sign(velY).toInt() else 0
                  var steps = (baseSteps + flickBonus).coerceIn(-2, 2)
                  if (steps == 0) {
                    steps =
                      when {
                        abs(velY) > 320f -> sign(velY).toInt()
                        abs(totalDy) > minCommitPx -> sign(totalDy).toInt()
                        else -> 0
                      }
                  }
                  val releaseVelocity = DeckMotion.clamp((velY / 1400f) * 0.9f, -4.5f, 4.5f)
                  animateTo(startPos.roundToInt().toFloat() + steps, releaseVelocity, playThudOnSettle = true)
                }
              } else {
                if (!wasSettledOnDown && cards.size >= 2) {
                  // Touching a moving stack stops/settles it smoothly rather than opening/flipping
                  lastDownWasStationaryTap.value = false
                  animateTo(position.roundToInt().toFloat(), 0f)
                } else {
                  val heldDuration = lastUptime - downUptime
                  lastDownWasStationaryTap.value =
                    !multiTouch && maxTravelPx <= dragSlopPx && heldDuration in 0L..420L
                }
              }
            }
          },
    ) {
      // Bold Deck flame mark pinned cleanly in its sacred top zone above the card stack
      // Tap replays the titanium wallet launch choreography; long-press opens Settings
      Box(
        modifier =
          Modifier
            .fillMaxWidth()
            .padding(top = logoTopBaseDp.dp)
            .zIndex(20f),
        contentAlignment = Alignment.Center,
      ) {
        Image(
          painter = painterResource(id = R.drawable.deck_flame),
          contentDescription = "Deck (tap to replay wallet reveal, long-press for settings)",
          contentScale = ContentScale.Fit,
          modifier =
            Modifier
              .height(logoHeightDp.dp)
              .alpha(lerp(0.75f, 1f, dockUiT))
              .combinedClickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {
                  if (launchAnim.value >= 0.99f && !latestIsFlipped) {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    launchReplayNonce++
                  }
                },
                onLongClick = {
                  haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                  onOpenSettings()
                },
              ),
        )
      }

      // Metallic Wallet BACK SHELL (zIndex = 200f): sits BEHIND tucked cards & filter flights
      Box(
        modifier =
          Modifier
            .fillMaxWidth()
            .offset(y = frame.walletTopDp.dp)
            .zIndex(200f),
        contentAlignment = Alignment.TopCenter,
      ) {
        Image(
          painter = painterResource(id = R.drawable.deck_wallet_back),
          contentDescription = null,
          contentScale = ContentScale.FillBounds,
          modifier =
            Modifier
              .requiredWidth(frame.walletWidthDp.dp)
              .requiredHeight(frame.walletHeightDp.dp)
              .graphicsLayer {
                rotationX = frame.walletPitchX
                cameraDistance = 12f * density.density
              },
        )
      }

      // Card stack origin container with per-card horizontal filter flights & collapse/fan-out
      Box(
        modifier =
          Modifier
            .fillMaxSize()
            .zIndex(300f)
            .graphicsLayer { alpha = stackVisibilityAlpha },
        contentAlignment = Alignment.TopCenter,
      ) {
        val viewportWPx = with(density) { viewportW.dp.toPx() }

        // Exiting cards from previous filter fly smoothly out sideways BEHIND the active stack
        exitingFlights.forEach { flight ->
          key("exit_${flight.card.id}") {
            Box(
              modifier =
                Modifier
                  .width(cardWidthDp.dp)
                  .aspectRatio(5f / 3f)
                  .zIndex(flight.startZ)
                  .graphicsLayer {
                    translationX = flight.xFactor.value * viewportWPx
                    translationY = with(density) { flight.startYDp.dp.toPx() }
                    rotationZ = flight.rotZ.value
                    scaleX = flight.startScale
                    scaleY = flight.startScale
                    alpha = flight.alpha.value
                    transformOrigin = TransformOrigin(0.5f, 0.5f)
                  }
                  .shadow(
                    elevation = 6.dp,
                    shape = RoundedCornerShape(16.dp),
                    ambientColor = Color(0x14101620),
                    spotColor = Color(0x280D1522),
                  )
                  .clip(RoundedCornerShape(16.dp)),
            ) {
              CardFrontFace(
                card = flight.card,
                receded = false,
                modifier = Modifier.fillMaxSize(),
              )
            }
          }
        }

        val frontIndex = DeckMotion.wrap(position.roundToInt(), cards.size)
        val isSmallStack = cards.size in 2..3
        val wrapBias = if (isSmallStack) 0.5f else 0.45f
        val frontBaseY = (frontTopTarget - smallDeckOrigin) / ratio
        val collapsedYDp = frontBaseY * ratio
        val maxBackDepth = (cards.size - 1).toFloat().coerceAtLeast(1f)
        val perspectiveDecay =
          when {
            cards.size <= 6 -> 0.77f
            cards.size <= 10 -> 0.76f
            else -> 0.74f
          }
        val decayDenom = (1f - perspectiveDecay.pow(maxBackDepth)).coerceAtLeast(0.001f)

        val packedScaleBase = 0.90f
        val packedFrontTopDp = frame.centerWalletTopDp + 4f

        cards.forEachIndexed { index, card ->
          val depth = DeckMotion.wrapFloat(index - position + wrapBias, cards.size) - wrapBias
          val opacity =
            when {
              cards.size == 1 -> 1f
              isSmallStack -> {
                val exitAlpha = DeckMotion.clamp((depth + 0.5f) * 2.4f, 0f, 1f)
                val backAlpha = DeckMotion.clamp((cards.size - 0.5f - depth) * 2.4f, 0f, 1f)
                exitAlpha * backAlpha
              }
              else -> {
                val exitAlpha = DeckMotion.clamp((depth + 0.45f) * 2.4f, 0f, 1f)
                val backAlpha = DeckMotion.clamp((cards.size - 0.45f - depth) * 2.4f, 0f, 1f)
                exitAlpha * backAlpha
              }
            }

          if (opacity > 0.005f) {
            val baseYDp =
              when {
                cards.size == 1 -> 0f
                isSmallStack -> DeckMotion.curve(smallPoseStops, depth) * ratio
                depth < 0f -> {
                  val t = (-depth).coerceIn(0f, 1f)
                  val eased = t * (1.25f - 0.25f * t)
                  (frontBaseY + (exit - frontBaseY) * eased) * ratio
                }
                depth <= maxBackDepth -> {
                  val norm = (1f - perspectiveDecay.pow(depth)) / decayDenom
                  frontBaseY * (1f - norm) * ratio
                }
                else -> -12f * (depth - maxBackDepth).coerceIn(0f, 1f) * ratio
              }
            val baseScale =
              when {
                cards.size == 1 -> 1f - abs(singleCardDragY.floatValue) * 0.0005f
                isSmallStack -> DeckMotion.curve(SMALL_DECK_SCALES, depth)
                depth < 0f -> 1f + 0.08f * (-depth).coerceIn(0f, 1f)
                else -> 0.52f + 0.48f * 0.86f.pow(depth)
              }
            val isFrontmost = index == frontIndex
            val cardZ = (820f - depth * 35f).coerceIn(300f, 880f)
            lastRenderedPose[card.id] = Triple(animatedSmallDeckOrigin + baseYDp, baseScale, cardZ)

            val yDp =
              if (isFrontmost || cards.size == 1) baseYDp
              else lerp(baseYDp, collapsedYDp, collapseProgress)
            val scale =
              if (isFrontmost || cards.size == 1) baseScale
              else lerp(baseScale, 0.92f, collapseProgress)

            val settledAbsYDp = animatedSmallDeckOrigin + yDp
            val packedDepth = depth.coerceIn(0f, 7f)
            val packedAbsYDp = packedFrontTopDp - packedDepth * 5.2f
            val packedCardScale = (packedScaleBase - packedDepth * 0.012f).coerceAtLeast(0.65f)
            val renderAbsYDp =
              if (fanT >= 0.999f) settledAbsYDp
              else lerp(packedAbsYDp, settledAbsYDp, fanT)
            val renderScale =
              if (fanT >= 0.999f) scale
              else lerp(packedCardScale, scale, fanT)

            val entry = enteringEntries[card.id]
            val entryShiftXPx = (entry?.xFactor?.value ?: 0f) * viewportWPx
            val entryRotZ = entry?.rotZ?.value ?: 0f
            val entryAlpha = entry?.alpha?.value ?: 1f
            val packVisibility = if (depth > 7.2f) fanT else 1f
            val effectiveOpacity =
              opacity * entryAlpha * packVisibility * (if (isFrontmost) 1f else (1f - collapseProgress).coerceIn(0f, 1f))

            val tiltX =
              if (cards.size == 1 && !isFlipped) {
                (-singleCardDragY.floatValue / with(density) { 42.dp.toPx() }) * 5f
              } else {
                parallaxY * 1.6f * parallaxFactor
              }
            val activeParallaxShiftXPx = with(density) { (parallaxX * 2.6f * parallaxFactor).dp.toPx() }
            val activeParallaxShiftYPx = with(density) { (parallaxY * 2.0f * parallaxFactor).dp.toPx() }
            val rearShadowValue = (8f - depth.coerceAtLeast(0f) * 1.1f).coerceIn(1.5f, 8f)
            val rearShadowDp = lerp(1.5f, rearShadowValue, fanT).dp

            if (isFrontmost) {
              key(card.id) {
                FlippableCard(
                  card = card,
                  isFlipped = isFlipped && card.id == activeCard.id,
                  numberRevealed = isNumberRevealed,
                  copiedField = copiedField,
                  onToggleFlip = {
                    if (canAcceptCardTap()) {
                      haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                      onToggleFlip()
                    }
                  },
                  onToggleReveal = onToggleReveal,
                  onCopyNumber = onCopyNumber,
                  onEdit = onEdit,
                  onOpenBankAccount = onOpenBankAccount,
                  modifier =
                    Modifier
                      .width(cardWidthDp.dp)
                      .zIndex(cardZ)
                      .graphicsLayer {
                        translationX = activeParallaxShiftXPx + entryShiftXPx
                        translationY =
                          with(density) { renderAbsYDp.dp.toPx() } +
                            (if (cards.size == 1) singleCardDragY.floatValue * fanT else 0f) +
                            activeParallaxShiftYPx
                        rotationX = tiltX
                        rotationY = parallaxX * 1.6f * parallaxFactor
                        rotationZ = entryRotZ
                        scaleX = renderScale
                        scaleY = renderScale
                        alpha = if (card.id == hiddenCardId) 0f else effectiveOpacity
                        transformOrigin =
                          if (isFlipped || (cards.size == 1 && fanT > 0.98f)) TransformOrigin(0.5f, 0.5f)
                          else TransformOrigin(0.5f, 0f)
                      }
                      .onGloballyPositioned { coords ->
                        val bounds: Rect = coords.boundsInWindow()
                        onActiveCardBoundsChanged(
                          android.graphics.Rect(
                            bounds.left.roundToInt(),
                            bounds.top.roundToInt(),
                            bounds.right.roundToInt(),
                            bounds.bottom.roundToInt(),
                          ),
                        )
                      },
                )
              }
            } else {
              key(card.id) {
                Box(
                  modifier =
                    Modifier
                      .width(cardWidthDp.dp)
                      .aspectRatio(5f / 3f)
                      .zIndex(cardZ)
                      .graphicsLayer {
                        translationX = entryShiftXPx
                        translationY = with(density) { renderAbsYDp.dp.toPx() }
                        rotationZ = entryRotZ
                        scaleX = renderScale
                        scaleY = renderScale
                        alpha = effectiveOpacity
                        transformOrigin = TransformOrigin(0.5f, 0f)
                      }
                      .shadow(
                        elevation = rearShadowDp,
                        shape = RoundedCornerShape(16.dp),
                        ambientColor = Color(0x18101620),
                        spotColor = Color(0x320D1522),
                      )
                      .clip(RoundedCornerShape(16.dp))
                      .clickable(
                        enabled = p >= 0.99f && effectiveOpacity > 0.02f && depth > -0.45f && !stackCollapsed && !stackHidden,
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                      ) {
                        if (canAcceptCardTap()) {
                          animateTo((position + depth).roundToInt().toFloat(), 0f, flipOnArrive = true)
                        }
                      },
                ) {
                  CardFrontFace(
                    card = card,
                    receded = isFlipped,
                    modifier = Modifier.fillMaxSize(),
                  )
                }
              }
            }
          }
        }
      }

      // Metallic Wallet FRONT CURVED POCKET PLATE (zIndex = 900f):
      // Masks cards during Hold & Eject so they slide physically up out of the brushed-silver lip,
      // then stretches full-bleed edge-to-end as the lower hardware shelf.
      Box(
        modifier =
          Modifier
            .fillMaxWidth()
            .offset(y = frame.walletTopDp.dp)
            .zIndex(900f),
        contentAlignment = Alignment.TopCenter,
      ) {
        Image(
          painter = painterResource(id = R.drawable.deck_wallet_front),
          contentDescription = null,
          contentScale = ContentScale.FillBounds,
          modifier =
            Modifier
              .requiredWidth(frame.walletWidthDp.dp)
              .requiredHeight(frame.walletHeightDp.dp)
              .graphicsLayer {
                rotationX = frame.walletPitchX
                cameraDistance = 12f * density.density
              },
        )
      }

      // Contextual PiP button hovering cleanly between the flipped card and the docked titanium shelf
      val frontCardOffsetTopDp =
        if (cards.size == 1) animatedSmallDeckOrigin
        else frontTopTarget
      val pipButtonTopDp =
        (frontCardOffsetTopDp + cardHeightDp + 10f).coerceAtMost(frame.dockWalletTopDp - 44f)
      Box(
        modifier =
          Modifier
            .fillMaxWidth()
            .offset(y = pipButtonTopDp.dp)
            .zIndex(950f),
        contentAlignment = Alignment.TopCenter,
      ) {
        AnimatedVisibility(
          visible = isFlipped && !stackCollapsed && !stackHidden && p > 0.88f,
          enter =
            fadeIn(tween(200)) +
              scaleIn(initialScale = 0.86f, animationSpec = spring(dampingRatio = 0.75f, stiffness = 440f)),
          exit =
            fadeOut(tween(140)) +
              scaleOut(targetScale = 0.86f),
        ) {
          Row(
            modifier =
              Modifier
                .shadow(6.dp, CircleShape, ambientColor = Color(0x1E000000), spotColor = Color(0x24000000))
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.96f))
                .border(1.dp, Color(0x12000000), CircleShape)
                .clickable {
                  haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                  onFloatPip()
                }
                .padding(horizontal = 18.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Icon(
              imageVector = DeckIcons.PipWindow,
              contentDescription = "Minimize card to float over other apps",
              tint = Color(0xFF171718),
              modifier = Modifier.size(17.dp),
            )
            Text(
              text = "Float over apps",
              fontSize = 13.sp,
              fontWeight = FontWeight.SemiBold,
              color = Color(0xFF171718),
            )
          }
        }
      }

      // Docked wallet interactive hardware controls: white '+' clasp inside dark pocket + sliding frosted pill
      if (dockUiT > 0.01f) {
        MetallicWalletDockControls(
          walletTopDp = frame.walletTopDp,
          walletHeightDp = frame.walletHeightDp,
          viewportHeightDp = viewportH,
          navBarBottomDp = navBarBottomDp,
          dockUiT = dockUiT,
          allCount = allCards.size,
          creditCount = creditCount,
          debitCount = debitCount,
          showFilters = showFilters,
          selectedFilter = filter,
          onSelectFilter = onSelectFilter,
          onAddCard = onAddCard,
        )
      }
    }
  }
}

@Composable
internal fun MetallicWalletDockControls(
  walletTopDp: Float,
  walletHeightDp: Float,
  viewportHeightDp: Float,
  navBarBottomDp: Float,
  dockUiT: Float,
  allCount: Int,
  creditCount: Int,
  debitCount: Int,
  showFilters: Boolean,
  selectedFilter: DeckFilter,
  onSelectFilter: (DeckFilter) -> Unit,
  onAddCard: () -> Unit,
) {
  val haptics = LocalHapticFeedback.current
  val counts =
    mapOf(
      DeckFilter.ALL to allCount,
      DeckFilter.CREDIT to creditCount,
      DeckFilter.DEBIT to debitCount,
    )

  val plusSizeDp = WalletHardwareMetrics.PLUS_SIZE_DP
  val plusTopDp = walletTopDp + walletHeightDp * WalletHardwareMetrics.PLUS_CENTER_RATIO - plusSizeDp / 2f

  // White circular '+' button nested 100% INSIDE the dark pocket cavity above the curved silver lip
  Box(
    modifier =
      Modifier
        .fillMaxWidth()
        .offset(y = plusTopDp.dp)
        .zIndex(960f),
    contentAlignment = Alignment.TopCenter,
  ) {
    Box(
      modifier =
        Modifier
          .size(plusSizeDp.dp)
          .graphicsLayer {
            val s = lerp(0.68f, 1f, dockUiT)
            scaleX = s
            scaleY = s
            alpha = dockUiT
          }
          .shadow(
            elevation = 8.dp,
            shape = CircleShape,
            ambientColor = Color(0x2A000000),
            spotColor = Color(0x44000000),
          )
          .clip(CircleShape)
          .background(Color.White)
          .border(1.dp, Color(0x18FFFFFF), CircleShape)
          .clickable(enabled = dockUiT > 0.85f) {
            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            onAddCard()
          },
      contentAlignment = Alignment.Center,
    ) {
      Icon(
        imageVector = DeckIcons.Plus,
        contentDescription = "Add card",
        tint = Color(0xFF171718),
        modifier = Modifier.size(19.dp),
      )
    }
  }

  // Frosted high-contrast sliding pill ('All / Credit / Debit') seated in the lower brushed titanium plate
  if (showFilters) {
    val filterTopDp =
      (walletTopDp + walletHeightDp * WalletHardwareMetrics.FILTER_TOP_RATIO)
        .coerceAtMost(viewportHeightDp - navBarBottomDp - 52f)
    Box(
      modifier =
        Modifier
          .fillMaxWidth()
          .offset(y = filterTopDp.dp)
          .zIndex(960f),
      contentAlignment = Alignment.TopCenter,
    ) {
      val segments = DeckFilter.entries
      val selectedIdx = segments.indexOf(selectedFilter).coerceAtLeast(0)
      val segmentWidthDp = 70.dp
      val pillPadding = 3.5.dp
      var isScrubbing by remember { mutableStateOf(false) }
      var scrubIndex by remember { mutableIntStateOf(selectedIdx) }
      val activeSegmentIdx = if (isScrubbing) scrubIndex else selectedIdx

      val indicatorOffset by
        animateDpAsState(
          targetValue = segmentWidthDp * activeSegmentIdx,
          animationSpec =
            spring(
              dampingRatio = 0.82f,
              stiffness = 460f,
            ),
          label = "pill_slide",
        )
      val indicatorScale by
        animateFloatAsState(
          targetValue = if (isScrubbing) 0.95f else 1f,
          animationSpec = spring(stiffness = 500f),
          label = "pill_press",
        )

      val density = LocalDensity.current
      val segWidthPx = with(density) { segmentWidthDp.toPx() }

      Box(
        modifier =
          Modifier
            .graphicsLayer { alpha = dockUiT }
            .shadow(8.dp, CircleShape, ambientColor = Color(0x18000000), spotColor = Color(0x2C000000))
            .clip(CircleShape)
            .background(Color(0xFFF6F6F8).copy(alpha = 0.94f))
            .border(1.dp, Color(0x22FFFFFF), CircleShape)
            .padding(pillPadding)
            .pointerInput(segments, counts) {
              detectHorizontalDragGestures(
                onDragStart = { offset ->
                  isScrubbing = true
                  val idx = (offset.x / segWidthPx).toInt().coerceIn(0, segments.lastIndex)
                  scrubIndex = idx
                },
                onDragCancel = { isScrubbing = false },
                onDragEnd = {
                  isScrubbing = false
                  val chosen = segments[scrubIndex]
                  if ((counts[chosen] ?: 0) > 0 && chosen != selectedFilter) {
                    onSelectFilter(chosen)
                  }
                },
                onHorizontalDrag = { change, _ ->
                  val idx = (change.position.x / segWidthPx).toInt().coerceIn(0, segments.lastIndex)
                  if (idx != scrubIndex && (counts[segments[idx]] ?: 0) > 0) {
                    scrubIndex = idx
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onSelectFilter(segments[idx])
                  }
                },
              )
            },
      ) {
        // Sliding black pill indicator underneath labels
        Box(
          modifier =
            Modifier
              .offset(x = indicatorOffset)
              .width(segmentWidthDp)
              .height(38.dp)
              .graphicsLayer {
                scaleX = indicatorScale
                scaleY = indicatorScale
              }
              .clip(CircleShape)
              .background(Color(0xFF171718)),
        )

        Row(verticalAlignment = Alignment.CenterVertically) {
          segments.forEachIndexed { idx, item ->
            val selected = idx == activeSegmentIdx
            val count = counts[item] ?: 0
            val enabled = count > 0
            val labelColor by
              animateColorAsState(
                targetValue =
                  when {
                    selected -> Color.White
                    enabled -> Color(0xFF545455)
                    else -> Color(0xFF545455).copy(alpha = 0.43f)
                  },
                animationSpec = tween(180),
                label = "pill_label_color",
              )

            Row(
              modifier =
                Modifier
                  .width(segmentWidthDp)
                  .height(38.dp)
                  .clip(CircleShape)
                  .clickable(
                    enabled = enabled,
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                  ) {
                    if (item != selectedFilter) {
                      haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                      onSelectFilter(item)
                    }
                  },
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally),
            ) {
              Text(
                text = item.label,
                color = labelColor,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
              )
              if (selected) {
                Text(
                  text = count.toString(),
                  color = Color.White.copy(alpha = 0.78f),
                  fontSize = 12.sp,
                  maxLines = 1,
                )
              }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun LockScreen(
  error: String?,
  onUnlock: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val colors = DeckPalette.colors
  Column(
    modifier =
      modifier
        .fillMaxSize()
        .background(colors.background)
        .navigationBarsPadding()
        .padding(24.dp),
    verticalArrangement = Arrangement.Center,
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    Image(
      painter = painterResource(id = R.drawable.deck_lock_mascot),
      contentDescription = null,
      contentScale = ContentScale.Fit,
      modifier = Modifier.size(188.dp),
    )
    Spacer(Modifier.height(14.dp))
    Text(
      text = "Deck is locked",
      style = MaterialTheme.typography.headlineMedium,
      color = colors.textPrimary,
    )
    Spacer(Modifier.height(6.dp))
    Text(
      text = error ?: "Verify with biometrics or device PIN to view your cards.",
      style = MaterialTheme.typography.bodyMedium,
      color = if (error != null) colors.negative else colors.textSecondary,
      textAlign = TextAlign.Center,
    )
    Spacer(Modifier.height(24.dp))
    Button(
      onClick = onUnlock,
      shape = CircleShape,
      colors =
        ButtonDefaults.buttonColors(
          containerColor = colors.primaryAction,
          contentColor = colors.onPrimaryAction,
        ),
      modifier = Modifier.height(48.dp),
    ) {
      Text("Unlock", fontSize = 15.sp, fontWeight = FontWeight.Medium)
    }
  }
}
