package com.deck.wallet.ui.screens

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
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
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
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
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
import com.deck.wallet.ui.components.CardFrontFace
import com.deck.wallet.ui.components.DeckMotion
import com.deck.wallet.ui.components.EmvChip
import com.deck.wallet.ui.components.FlippableCard
import com.deck.wallet.ui.theme.DeckIcons
import com.deck.wallet.ui.theme.DeckPalette
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sign
import kotlinx.coroutines.Job
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

private val POSE_RAW_STOPS = floatArrayOf(338f, 254f, 178f, 110f, 51f, 0f, -15f)
private val SCALE_STOPS = floatArrayOf(1.10f, 1f, 0.925f, 0.855f, 0.785f, 0.715f, 0.645f, 0.58f)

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
  onToggleReveal: () -> Unit,
  onCopyNumber: (CardItem) -> Unit,
  onCopyExpiry: (CardItem) -> Unit,
  onCopyCvv: (CardItem) -> Unit,
  onFloatPip: (CardItem) -> Unit,
  onOpenAdd: (scanFirst: Boolean) -> Unit,
  onOpenEdit: (CardItem) -> Unit,
  onToggleViewMode: () -> Unit,
  onOpenSettings: () -> Unit,
  onLoadSampleDeck: () -> Unit,
  onActiveCardBoundsChanged: (android.graphics.Rect) -> Unit,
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
        .statusBarsPadding()
        .navigationBarsPadding(),
  ) {
    if (cards.isEmpty()) {
      EmptyWalletView(
        onAddManual = { onOpenAdd(false) },
        onScanCard = { onOpenAdd(true) },
        onLoadSample = onLoadSampleDeck,
        onOpenSettings = onOpenSettings,
      )
    } else if (activeCard != null) {
      Box(modifier = Modifier.fillMaxSize()) {
        CardStackStage(
          cards = visibleCards,
          activeCard = activeCard,
          isFlipped = isFlipped,
          isNumberRevealed = isNumberRevealed,
          copiedField = copiedField,
          onSelectCard = onSelectCard,
          onSelectCardAndFlip = onSelectCardAndFlip,
          onToggleFlip = onToggleFlip,
          onToggleReveal = onToggleReveal,
          onCopyNumber = { onCopyNumber(activeCard) },
          onEdit = { onOpenEdit(activeCard) },
          onOpenSettings = onOpenSettings,
          onActiveCardBoundsChanged = onActiveCardBoundsChanged,
          modifier = Modifier.fillMaxSize(),
        )

        Box(
          modifier = Modifier.align(Alignment.BottomCenter),
        ) {
          OriginalBottomDock(
            allCount = cards.size,
            creditCount = creditCount,
            debitCount = cards.size - creditCount,
            showFilters = showFilters,
            isFlipped = isFlipped,
            selectedFilter = filter,
            onSelectFilter = onSelectFilter,
            onFloatPip = { onFloatPip(activeCard) },
            onAddCard = { onOpenAdd(false) },
          )
        }
      }
    }
  }
}

@Composable
private fun EmptyWalletView(
  onAddManual: () -> Unit,
  onScanCard: () -> Unit,
  onLoadSample: () -> Unit,
  onOpenSettings: () -> Unit,
) {
  val colors = DeckPalette.colors
  Column(
    modifier =
      Modifier
        .fillMaxSize()
        .padding(horizontal = 24.dp)
        .padding(top = 24.dp),
    verticalArrangement = Arrangement.Center,
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    Box(
      modifier = Modifier.width(250.dp).height(210.dp),
      contentAlignment = Alignment.BottomCenter,
    ) {
      Box(
        modifier =
          Modifier
            .width(220.dp)
            .aspectRatio(1.62f)
            .offset(x = (-12).dp, y = (-42).dp)
            .graphicsLayer { rotationZ = -17f }
            .shadow(10.dp, RoundedCornerShape(16.dp))
            .clip(RoundedCornerShape(16.dp))
            .background(
              Brush.linearGradient(
                listOf(Color(0xFFADB0B4), Color(0xFFFAFAFA), Color(0xFFC9CDD7), Color(0xFF8A939B)),
              ),
            ),
      )
      Box(
        modifier =
          Modifier
            .width(220.dp)
            .aspectRatio(1.62f)
            .offset(x = 12.dp, y = (-26).dp)
            .graphicsLayer { rotationZ = 13f }
            .shadow(10.dp, RoundedCornerShape(16.dp))
            .clip(RoundedCornerShape(16.dp))
            .background(
              Brush.linearGradient(
                listOf(Color(0xFFFE294E), Color(0xFFFE5933), Color(0xFFFF9053)),
              ),
            ),
      )
      Box(
        modifier =
          Modifier
            .width(228.dp)
            .aspectRatio(1.62f)
            .graphicsLayer { rotationZ = -4f }
            .shadow(14.dp, RoundedCornerShape(16.dp))
            .clip(RoundedCornerShape(16.dp))
            .background(
              Brush.linearGradient(
                listOf(Color(0xFF4E4E50), Color(0xFF222225), Color(0xFF101011)),
              ),
            )
            .padding(16.dp),
      ) {
        Text(
          text = "Deck",
          color = Color.White,
          fontWeight = FontWeight.Bold,
          fontSize = 18.sp,
          modifier = Modifier.align(Alignment.TopStart),
        )
        Image(
          painter = painterResource(id = R.drawable.deck_flame),
          contentDescription = null,
          modifier = Modifier.size(30.dp).align(Alignment.TopEnd),
        )
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          modifier = Modifier.align(Alignment.CenterStart),
        ) {
          EmvChip(gold = false, width = 28.dp, height = 20.dp)
          Icon(
            imageVector = DeckIcons.Contactless,
            contentDescription = null,
            tint = Color.White.copy(alpha = 0.82f),
            modifier = Modifier.size(16.dp),
          )
        }
        Text(
          text = "••••  ••••  ••••  0001",
          color = Color(0xFFEEEEEE),
          fontFamily = FontFamily.Monospace,
          fontSize = 11.sp,
          modifier = Modifier.align(Alignment.BottomStart),
        )
      }
    }

    Spacer(Modifier.height(34.dp))

    Text(
      text = "Start your deck",
      fontSize = 34.sp,
      fontWeight = FontWeight.SemiBold,
      color = colors.textPrimary,
      textAlign = TextAlign.Center,
    )
    Spacer(Modifier.height(8.dp))
    Text(
      text = "Add your credit or debit cards. Float any card in PiP.",
      style = MaterialTheme.typography.bodyMedium,
      color = Color(0xFF68615C),
      textAlign = TextAlign.Center,
    )

    Spacer(Modifier.height(26.dp))

    Column(
      modifier = Modifier.width(310.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      Button(
        onClick = onScanCard,
        shape = CircleShape,
        colors =
          ButtonDefaults.buttonColors(
            containerColor = Color(0xFF191817),
            contentColor = Color.White,
          ),
        modifier = Modifier.fillMaxWidth().height(54.dp),
      ) {
        Icon(DeckIcons.Camera, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(8.dp))
        Text("Scan a card", fontSize = 15.sp, fontWeight = FontWeight.Medium)
      }

      Button(
        onClick = onAddManual,
        shape = CircleShape,
        colors =
          ButtonDefaults.buttonColors(
            containerColor = Color.White.copy(alpha = 0.9f),
            contentColor = colors.textPrimary,
          ),
        modifier =
          Modifier
            .fillMaxWidth()
            .height(54.dp)
            .border(1.dp, Color(0x19453124), CircleShape),
      ) {
        Icon(DeckIcons.Edit, contentDescription = null, modifier = Modifier.size(17.dp))
        Spacer(Modifier.width(8.dp))
        Text("Enter manually", fontSize = 15.sp, fontWeight = FontWeight.Medium)
      }

      TextButton(onClick = onLoadSample) {
        Text(
          text = "Try the demo deck →",
          color = Color(0xFF625B55),
          fontSize = 14.sp,
          fontWeight = FontWeight.Medium,
        )
      }
      TextButton(onClick = onOpenSettings) {
        Text(
          text = "Settings & backup",
          color = Color(0xFF817A74),
          fontSize = 12.sp,
          fontWeight = FontWeight.Normal,
        )
      }
    }
  }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun CardStackStage(
  cards: List<CardItem>,
  activeCard: CardItem,
  isFlipped: Boolean,
  isNumberRevealed: Boolean,
  copiedField: String?,
  onSelectCard: (String) -> Unit,
  onSelectCardAndFlip: (String) -> Unit,
  onToggleFlip: () -> Unit,
  onToggleReveal: () -> Unit,
  onCopyNumber: () -> Unit,
  onEdit: () -> Unit,
  onOpenSettings: () -> Unit,
  onActiveCardBoundsChanged: (android.graphics.Rect) -> Unit,
  modifier: Modifier = Modifier,
) {
  val density = LocalDensity.current
  val haptics = LocalHapticFeedback.current
  val scope = rememberCoroutineScope()
  val context = LocalContext.current
  val isPreview = LocalInspectionMode.current

  // Subtle phone-tilt parallax (auto-calibrates smoothly around resting holding angle)
  var parallaxX by remember { mutableFloatStateOf(0f) }
  var parallaxY by remember { mutableFloatStateOf(0f) }

  DisposableEffect(isPreview) {
    if (isPreview) return@DisposableEffect onDispose {}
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
  var position by remember(cards.size) { mutableFloatStateOf(activeIndex.toFloat()) }
  var target by remember(cards.size) { mutableFloatStateOf(activeIndex.toFloat()) }
  var velocity by remember(cards.size) { mutableFloatStateOf(0f) }
  var springJob by remember { mutableStateOf<Job?>(null) }
  var lastHapticIndex by remember { mutableIntStateOf(activeIndex) }

  fun stopSpring() {
    springJob?.cancel()
    springJob = null
    velocity = 0f
  }

  fun animateTo(
    nextTarget: Float,
    initialVelocity: Float = velocity,
    flipOnArrive: Boolean = false,
  ) {
    if (abs(position - nextTarget) > 0.002f && isFlipped) {
      onToggleFlip()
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
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
              }

              if (abs(position - target) < 0.002f && abs(velocity) < 0.025f) {
                position = target
                velocity = 0f
                val selected = cards[DeckMotion.wrap(target.roundToInt(), cards.size)]
                if (flipOnArrive) {
                  haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                  onSelectCardAndFlip(selected.id)
                } else if (selected.id != activeCard.id) {
                  onSelectCard(selected.id)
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

  // Keep continuous spring synchronized when activeCard changes externally (e.g. filter/add)
  LaunchedEffect(activeIndex, cards.size) {
    val forward = DeckMotion.wrapFloat(activeIndex - target, cards.size.coerceAtLeast(1))
    val delta = if (forward > cards.size / 2f) forward - cards.size else forward
    if (abs(delta) > 0.01f) {
      animateTo(target + delta)
    }
  }

  BoxWithConstraints(modifier = modifier.fillMaxSize()) {
    val viewportW = maxWidth.value
    val viewportH = maxHeight.value

    // Balanced lower-center placement with crisp 3D depth & comfortable card proportions
    val brandHeight = if (viewportH <= 560f) 72f else 98f
    val bottomDockReserve = if (viewportH <= 480f) 94f else 104f
    val available = max(160f, viewportH - brandHeight - bottomDockReserve)
    val cardWidthDp = min(440f, min(viewportW * 0.87f, available / 1.26f))
    val cardHeightDp = cardWidthDp * 3f / 5f

    val ratio = cardWidthDp / 440f
    val spread = min(320f, available / ratio - 264f)
    val stackHeightForLayout =
      when (cards.size) {
        1 -> cardHeightDp
        2 -> cardHeightDp + 58f
        3 -> cardHeightDp + 104f
        else -> cardHeightDp + spread * ratio
      }
    // Place slightly below true center (58% down available space) for natural thumb reach + clean header rhythm
    val smallDeckOrigin =
      (brandHeight + (available - stackHeightForLayout) * 0.58f)
        .coerceAtLeast(brandHeight + 16f)
    val frontTopTarget =
      when (cards.size) {
        1 -> smallDeckOrigin
        2 -> smallDeckOrigin + 58f
        3 -> smallDeckOrigin + 104f
        else -> smallDeckOrigin + spread * ratio
      }
    val exit = (viewportH - smallDeckOrigin) / ratio + 36f

    val poseStops =
      remember(spread, exit, cards.size, cardHeightDp, ratio, frontTopTarget, smallDeckOrigin) {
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
          else ->
            FloatArray(8) { idx ->
              if (idx == 0) exit
              else POSE_RAW_STOPS[idx - 1] * spread / 338f
            }
        }
      }

    val singleCardDragY = remember { mutableFloatStateOf(0f) }
    val dragDistancePx = with(density) { 96.dp.toPx() }
    val dragSlopPx = with(density) { 12.dp.toPx() }
    val minCommitPx = with(density) { 20.dp.toPx() }
    val ignoreTapsUntilMs = remember { mutableLongStateOf(0L) }
    val velocityTracker = remember { VelocityTracker() }

    Box(
      modifier =
        Modifier
          .fillMaxSize()
          .pointerInput(cards.size, dragDistancePx) {
            awaitEachGesture {
              val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
              val downPos = down.position
              var lastPos = downPos
              var startPos = position
              var movedBeyondSlop = false
              var detented = false
              var pointerStillDown = true

              while (pointerStillDown) {
                val event = awaitPointerEvent(PointerEventPass.Initial)
                val change = event.changes.firstOrNull { it.id == down.id }
                if (change == null || !change.pressed) {
                  pointerStillDown = false
                  break
                }
                lastPos = change.position
                val dx = lastPos.x - downPos.x
                val dy = lastPos.y - downPos.y
                val dist = kotlin.math.hypot(dx, dy)

                if (!movedBeyondSlop && dist > dragSlopPx) {
                  movedBeyondSlop = true
                  ignoreTapsUntilMs.longValue = change.uptimeMillis + 300L
                  if (cards.size >= 2) {
                    stopSpring()
                    startPos = position
                    velocityTracker.resetTracking()
                  }
                }

                if (movedBeyondSlop) {
                  change.consume()
                  ignoreTapsUntilMs.longValue = change.uptimeMillis + 280L
                  if (cards.size == 1) {
                    val maxPullPx = with(density) { 46.dp.toPx() }
                    singleCardDragY.floatValue = maxPullPx * kotlin.math.tanh(dy / (maxPullPx * 2.1f))
                    if (!detented && abs(dy) > with(density) { 36.dp.toPx() }) {
                      detented = true
                      haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    }
                  } else {
                    if (isFlipped) onToggleFlip()
                    velocityTracker.addPosition(change.uptimeMillis, lastPos)
                    position = startPos + dy / dragDistancePx
                    val rounded = DeckMotion.wrap(position.roundToInt(), cards.size)
                    if (rounded != lastHapticIndex) {
                      lastHapticIndex = rounded
                      haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    }
                  }
                }
              }

              if (movedBeyondSlop) {
                ignoreTapsUntilMs.longValue = android.os.SystemClock.uptimeMillis() + 260L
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
                  val flickBonus =
                    when {
                      abs(velY) > 3800f -> sign(velY).toInt() * 2
                      abs(velY) > 2000f -> sign(velY).toInt()
                      else -> 0
                    }
                  var steps = (baseSteps + flickBonus).coerceIn(-3, 3)
                  if (steps == 0) {
                    steps =
                      when {
                        abs(velY) > 320f -> sign(velY).toInt()
                        abs(totalDy) > minCommitPx -> sign(totalDy).toInt()
                        else -> 0
                      }
                  }
                  val releaseVelocity = DeckMotion.clamp((velY / 1000f) * 1.4f, -8f, 8f)
                  animateTo(startPos.roundToInt().toFloat() + steps, releaseVelocity)
                }
              }
            }
          },
    ) {
      // Bold Deck flame mark centered cleanly above the card stack (long-press opens Settings)
      val logoHeightDp = if (viewportH <= 560f) 56f else 78f
      val logoTopDp = ((smallDeckOrigin - logoHeightDp) * 0.44f).coerceIn(10f, 38f)
      Box(
        modifier =
          Modifier
            .fillMaxWidth()
            .padding(top = logoTopDp.dp),
        contentAlignment = Alignment.Center,
      ) {
        Image(
          painter = painterResource(id = R.drawable.deck_flame),
          contentDescription = "Deck (long-press for settings)",
          contentScale = ContentScale.Fit,
          modifier =
            Modifier
              .height(logoHeightDp.dp)
              .combinedClickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {},
                onLongClick = {
                  haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                  onOpenSettings()
                },
              ),
        )
      }

      // Card stack origin container
      Box(
        modifier =
          Modifier
            .fillMaxWidth()
            .offset(y = smallDeckOrigin.dp),
        contentAlignment = Alignment.TopCenter,
      ) {
        val frontIndex = DeckMotion.wrap(position.roundToInt(), cards.size)
        val isSmallStack = cards.size in 2..3
        val wrapBias = if (isSmallStack) 0.5f else 1f

        cards.forEachIndexed { index, card ->
          val depth = DeckMotion.wrapFloat(index - position + wrapBias, cards.size) - wrapBias
          val opacity =
            when {
              cards.size == 1 -> 1f
              isSmallStack -> {
                // Smooth fade out past -0.45 and fade in as it settles into back slot
                val exitAlpha = DeckMotion.clamp((depth + 0.5f) * 2.4f, 0f, 1f)
                val backAlpha = DeckMotion.clamp((cards.size - 0.5f - depth) * 2.4f, 0f, 1f)
                exitAlpha * backAlpha
              }
              else ->
                DeckMotion.clamp((6f - depth) * 1.5f, 0f, 1f) *
                  DeckMotion.clamp((depth + 1f) * 7f, 0f, 1f)
            }

          if (opacity > 0.005f) {
            val yDp =
              if (cards.size == 1) 0f
              else DeckMotion.curve(poseStops, depth) * ratio
            val scale =
              when {
                cards.size == 1 -> 1f - abs(singleCardDragY.floatValue) * 0.0005f
                isSmallStack -> {
                  val smallScales = floatArrayOf(1.06f, 1f, 0.925f, 0.855f, 0.785f)
                  DeckMotion.curve(smallScales, depth)
                }
                else -> DeckMotion.curve(SCALE_STOPS, depth)
              }
            val tiltX =
              if (cards.size == 1) {
                (-singleCardDragY.floatValue / with(density) { 42.dp.toPx() }) * 8f + parallaxY * 2.5f
              } else {
                parallaxY * 2.2f
              }
            val parallaxShiftXPx = with(density) { (parallaxX * (3.5f + depth * 3.8f)).dp.toPx() }
            val parallaxShiftYPx = with(density) { (parallaxY * (2.0f + depth * 2.4f)).dp.toPx() }
            val isFrontmost = index == frontIndex
            val cardZ = 800f - depth * 90f

            if (isFrontmost) {
              FlippableCard(
                card = card,
                isFlipped = isFlipped,
                numberRevealed = isNumberRevealed,
                copiedField = copiedField,
                onToggleFlip = {
                  if (android.os.SystemClock.uptimeMillis() >= ignoreTapsUntilMs.longValue) {
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    onToggleFlip()
                  }
                },
                onToggleReveal = onToggleReveal,
                onCopyNumber = onCopyNumber,
                onEdit = onEdit,
                modifier =
                  Modifier
                    .width(cardWidthDp.dp)
                    .zIndex(cardZ)
                    .graphicsLayer {
                      translationX = parallaxShiftXPx
                      translationY =
                        (if (cards.size == 1) singleCardDragY.floatValue
                        else with(density) { yDp.dp.toPx() }) + parallaxShiftYPx
                      rotationX = tiltX
                      rotationY = parallaxX * 2.6f
                      scaleX = scale
                      scaleY = scale
                      alpha = opacity
                      transformOrigin = TransformOrigin(0.5f, if (cards.size == 1) 0.5f else 0f)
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
            } else {
              Box(
                modifier =
                  Modifier
                    .width(cardWidthDp.dp)
                    .aspectRatio(5f / 3f)
                    .zIndex(cardZ)
                    .graphicsLayer {
                      translationX = parallaxShiftXPx
                      translationY = with(density) { yDp.dp.toPx() } + parallaxShiftYPx
                      rotationX = parallaxY * 1.4f
                      rotationY = parallaxX * 1.8f
                      scaleX = scale
                      scaleY = scale
                      alpha = opacity
                      transformOrigin = TransformOrigin(0.5f, 0f)
                    }
                    .shadow(
                      elevation = 8.dp,
                      shape = RoundedCornerShape(16.dp),
                      ambientColor = Color(0x18101620),
                      spotColor = Color(0x320D1522),
                    )
                    .clip(RoundedCornerShape(16.dp))
                    .clickable(
                      enabled = opacity > 0.02f && depth > -0.45f,
                      interactionSource = remember { MutableInteractionSource() },
                      indication = null,
                    ) {
                      if (android.os.SystemClock.uptimeMillis() >= ignoreTapsUntilMs.longValue) {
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
  }
}

@Composable
private fun OriginalBottomDock(
  allCount: Int,
  creditCount: Int,
  debitCount: Int,
  showFilters: Boolean,
  isFlipped: Boolean,
  selectedFilter: DeckFilter,
  onSelectFilter: (DeckFilter) -> Unit,
  onFloatPip: () -> Unit,
  onAddCard: () -> Unit,
) {
  val haptics = LocalHapticFeedback.current
  val counts =
    mapOf(
      DeckFilter.ALL to allCount,
      DeckFilter.CREDIT to creditCount,
      DeckFilter.DEBIT to debitCount,
    )

  Row(
    modifier =
      Modifier
        .fillMaxWidth()
        .padding(horizontal = 16.dp, vertical = 22.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
  ) {
    // Contextual PiP button: floats in smoothly only when the user flips a card open
    AnimatedVisibility(
      visible = isFlipped,
      enter =
        fadeIn(tween(200)) +
          scaleIn(initialScale = 0.82f, animationSpec = spring(dampingRatio = 0.72f, stiffness = 420f)) +
          expandHorizontally(expandFrom = Alignment.CenterHorizontally),
      exit =
        fadeOut(tween(150)) +
          scaleOut(targetScale = 0.82f) +
          shrinkHorizontally(shrinkTowards = Alignment.CenterHorizontally),
    ) {
      Box(
        modifier =
          Modifier
            .size(50.dp)
            .shadow(6.dp, CircleShape, ambientColor = Color(0x1E000000), spotColor = Color(0x22000000))
            .clip(CircleShape)
            .background(Color.White.copy(alpha = 0.96f))
            .border(1.dp, Color(0x10000000), CircleShape)
            .clickable {
              haptics.performHapticFeedback(HapticFeedbackType.LongPress)
              onFloatPip()
            },
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = DeckIcons.PipWindow,
          contentDescription = "Open card in Picture-in-Picture",
          tint = Color(0xFF171718),
          modifier = Modifier.size(19.dp),
        )
      }
    }

    // Apple-style sliding pill segmented control (tap OR slide finger left/right)
    if (showFilters) {
      val segments = DeckFilter.entries
      val selectedIdx = segments.indexOf(selectedFilter).coerceAtLeast(0)
      val segmentWidthDp = 70.dp
      val pillPadding = 4.dp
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
            .shadow(4.dp, CircleShape, ambientColor = Color(0x18000000), spotColor = Color(0x18000000))
            .clip(CircleShape)
            .background(Color.White.copy(alpha = 0.95f))
            .border(1.dp, Color(0x0D000000), CircleShape)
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
              .height(44.dp)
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
                  .height(44.dp)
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

    if (showFilters) {
      Box(
        modifier =
          Modifier
            .size(50.dp)
            .shadow(4.dp, CircleShape, ambientColor = Color(0x18000000), spotColor = Color(0x18000000))
            .clip(CircleShape)
            .background(Color(0xFF171718))
            .clickable(onClick = onAddCard),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = DeckIcons.Plus,
          contentDescription = "Add card",
          tint = Color.White,
          modifier = Modifier.size(19.dp),
        )
      }
    } else {
      Row(
        modifier =
          Modifier
            .height(54.dp)
            .shadow(4.dp, CircleShape, ambientColor = Color(0x18000000), spotColor = Color(0x18000000))
            .clip(CircleShape)
            .background(Color(0xFF171718))
            .clickable(onClick = onAddCard)
            .padding(horizontal = 24.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Icon(
          imageVector = DeckIcons.Plus,
          contentDescription = null,
          tint = Color.White,
          modifier = Modifier.size(18.dp),
        )
        Text(
          text = "Add card",
          color = Color.White,
          fontSize = 15.sp,
          fontWeight = FontWeight.Medium,
        )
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
        .padding(24.dp),
    verticalArrangement = Arrangement.Center,
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    Icon(
      imageVector = DeckIcons.Lock,
      contentDescription = null,
      tint = colors.textPrimary,
      modifier = Modifier.size(28.dp),
    )
    Spacer(Modifier.height(16.dp))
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
