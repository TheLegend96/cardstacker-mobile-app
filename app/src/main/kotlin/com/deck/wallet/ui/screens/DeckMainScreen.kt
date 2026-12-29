package com.deck.wallet.ui.screens

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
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
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.BoxScope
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
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredHeight
import androidx.compose.foundation.layout.requiredWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.util.lerp
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.deck.wallet.R
import com.deck.wallet.data.DeckBackupHelper
import com.deck.wallet.model.AppSettings
import com.deck.wallet.model.CardItem
import com.deck.wallet.model.CardKind
import com.deck.wallet.model.CardNetwork
import com.deck.wallet.model.DeckFilter
import com.deck.wallet.model.DeckViewMode
import com.deck.wallet.ui.components.CalmChromeCircleButton
import com.deck.wallet.ui.components.CardFrontFace
import com.deck.wallet.ui.components.CoachmarkSpotlightOverlay
import com.deck.wallet.ui.components.DeckMotion
import com.deck.wallet.ui.components.EmvChip
import com.deck.wallet.ui.components.FlippableCard
import com.deck.wallet.ui.components.NetworkWordmark
import com.deck.wallet.ui.components.WalletBottomDockHost
import com.deck.wallet.ui.components.WalletDeckTopHeader
import com.deck.wallet.ui.components.WalletHardwareMetrics
import com.deck.wallet.ui.components.filterWalletCards
import com.deck.wallet.ui.components.liquidGlassCapsule
import com.deck.wallet.ui.theme.DeckHaptics
import com.deck.wallet.ui.theme.DeckIcons
import com.deck.wallet.ui.theme.DeckSoundEffects
import com.deck.wallet.ui.theme.DeckPalette
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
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
  onTrySampleCards: (() -> Unit)? = null,
  onClearSampleCards: () -> Unit = {},
  onDismissSampleGuide: () -> Unit = {},
  showSampleGuide: Boolean = false,
  sampleCardsCount: Int = 0,
  firstRealCardPromptName: String? = null,
  onDismissFirstRealCardPrompt: () -> Unit = {},
  onImportBackupCards: (List<CardItem>) -> Unit = {},
  biometricAvailable: Boolean = false,
  onEnableBiometricLock: (Boolean) -> Unit = {},
  onActiveCardBoundsChanged: (android.graphics.Rect) -> Unit,
  hiddenCardId: String? = null,
  stackCollapsed: Boolean = false,
  stackHidden: Boolean = false,
  entranceEpoch: Int = 0,
  holdCollapsedForReveal: Boolean = false,
  suppressEmptyOnboarding: Boolean = false,
  isCardPipLocked: (CardItem) -> Boolean = { false },
  initialSearchOpen: Boolean = false,
  initialSearchNetwork: CardNetwork? = null,
  initialWalkthroughStep: Int = 0,
  previewSearchDockReserveDp: Float = 0f,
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
  var lastConsumedEntranceEpoch by rememberSaveable { mutableIntStateOf(0) }
  var isSearchOpen by remember(cards.isEmpty()) { mutableStateOf(initialSearchOpen) }
  var searchQuery by remember { mutableStateOf("") }
  var searchKind by remember { mutableStateOf<CardKind?>(null) }
  var searchNetwork by remember { mutableStateOf<CardNetwork?>(initialSearchNetwork) }

  fun closeSearch() {
    isSearchOpen = false
    searchQuery = ""
    searchKind = null
    searchNetwork = null
  }

  val stageCards =
    remember(visibleCards, cards, isSearchOpen, searchQuery, searchKind, searchNetwork) {
      if (isSearchOpen) {
        filterWalletCards(
          cards = cards,
          query = searchQuery,
          kind = searchKind,
          network = searchNetwork,
        )
      } else {
        visibleCards
      }
    }
  val stageActiveCard =
    remember(stageCards, activeCardId) {
      stageCards.firstOrNull { it.id == activeCardId } ?: stageCards.firstOrNull()
    }

  LaunchedEffect(settings.viewMode, holdCollapsedForReveal, entranceEpoch, stageActiveCard) {
    val shouldAdvanceOutsideStack =
      !holdCollapsedForReveal &&
        entranceEpoch > lastConsumedEntranceEpoch &&
        (settings.viewMode != DeckViewMode.STACK || stageActiveCard == null)
    if (shouldAdvanceOutsideStack) {
      lastConsumedEntranceEpoch = entranceEpoch
    }
  }

  var rootPosInRoot by remember { mutableStateOf(Offset.Zero) }
  var addBtnBoundsRoot by remember { mutableStateOf<Rect?>(null) }
  var dockBoundsRoot by remember { mutableStateOf<Rect?>(null) }
  var frontCardBoundsRoot by remember { mutableStateOf<Rect?>(null) }

  val isPreviewMode = LocalInspectionMode.current
  var coachmarkRevealReady by remember(entranceEpoch, showSampleGuide) { mutableStateOf(isPreviewMode) }
  LaunchedEffect(showSampleGuide, holdCollapsedForReveal, entranceEpoch, isPreviewMode) {
    if (isPreviewMode) {
      coachmarkRevealReady = true
    } else if (showSampleGuide && !holdCollapsedForReveal) {
      coachmarkRevealReady = false
      kotlinx.coroutines.delay(460L)
      coachmarkRevealReady = true
    } else {
      coachmarkRevealReady = false
    }
  }

  val coachmarkVisible =
    showSampleGuide &&
      coachmarkRevealReady &&
      sampleCardsCount > 0 &&
      stageActiveCard != null &&
      !isFlipped &&
      !isSearchOpen &&
      !stackCollapsed &&
      !stackHidden
  val stageBlurDp by
    animateDpAsState(
      targetValue = if (coachmarkVisible) 14.dp else 0.dp,
      animationSpec = tween(260, easing = FastOutSlowInEasing),
      label = "coachmark_stage_blur",
    )

  val sharedBottomDock: @Composable BoxScope.() -> Unit = {
    WalletBottomDockHost(
      allCards = cards,
      allCount = cards.size,
      creditCount = creditCount,
      debitCount = cards.size - creditCount,
      showFilters = showFilters,
      selectedFilter = filter,
      isSearchOpen = isSearchOpen,
      searchQuery = searchQuery,
      searchKind = searchKind,
      searchNetwork = searchNetwork,
      onSelectFilter = onSelectFilter,
      onOpenSearch = {
        if (isFlipped) onClearFlip()
        isSearchOpen = true
      },
      onSearchQueryChange = { searchQuery = it },
      onSearchKindChange = { searchKind = it },
      onSearchNetworkChange = { searchNetwork = it },
      onCloseSearch = { closeSearch() },
      modifier =
        Modifier
          .align(Alignment.BottomCenter)
          .zIndex(960f)
          .onGloballyPositioned { dockBoundsRoot = it.boundsInRoot() },
    )
  }

  val colors = DeckPalette.colors
  val canvasMiddle =
    if (colors.isDark) {
      Color(
        red = (colors.background.red + colors.backgroundBottom.red) * 0.5f,
        green = (colors.background.green + colors.backgroundBottom.green) * 0.5f,
        blue = (colors.background.blue + colors.backgroundBottom.blue) * 0.5f,
      )
    } else {
      Color(0xFFEEEEF1)
    }

  Box(
    modifier =
      modifier
        .fillMaxSize()
        .onGloballyPositioned { rootPosInRoot = it.positionInRoot() },
  ) {
    Box(
      modifier =
        Modifier
          .fillMaxSize()
          .then(if (stageBlurDp > 0.2.dp) Modifier.blur(stageBlurDp) else Modifier)
          .background(
            Brush.linearGradient(
              colors = listOf(colors.background, canvasMiddle, colors.backgroundBottom),
            ),
          )
          .statusBarsPadding(),
    ) {
    if (cards.isEmpty()) {
      if (!suppressEmptyOnboarding) {
        EmptyWalletDottedStage(
          onAddCard = { onOpenAdd() },
          onTrySampleCards = onTrySampleCards,
          onImportBackupCards = onImportBackupCards,
          onOpenSettings = onOpenSettings,
          modifier = Modifier.fillMaxSize().navigationBarsPadding(),
        )
      }
    } else if (stageCards.isEmpty() && isSearchOpen) {
      Box(modifier = Modifier.fillMaxSize()) {
        WalletDeckTopHeader(
          onAddCard = { onOpenAdd() },
          onOpenSettings = onOpenSettings,
          modifier = Modifier.align(Alignment.TopCenter).zIndex(920f),
        )
        Column(
          modifier =
            Modifier
              .align(Alignment.Center)
              .padding(horizontal = 24.dp)
              .padding(bottom = 110.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Text(
            text = "No matching cards",
            fontSize = 17.sp,
            fontWeight = FontWeight.SemiBold,
            color = colors.textPrimary,
          )
          Text(
            text = "Try another card name, network, or last 4",
            fontSize = 13.sp,
            color = colors.textMuted,
          )
          Spacer(Modifier.height(6.dp))
          Box(
            modifier =
              Modifier
                .clip(CircleShape)
                .background(colors.surface)
                .border(1.dp, colors.borderSubtle, CircleShape)
                .clickable {
                  searchQuery = ""
                  searchKind = null
                  searchNetwork = null
                }
                .padding(horizontal = 16.dp, vertical = 9.dp),
          ) {
            Text(
              text = "Clear filters",
              fontSize = 13.sp,
              fontWeight = FontWeight.Medium,
              color = colors.textPrimary,
            )
          }
        }
        sharedBottomDock()
      }
    } else if (stageActiveCard != null) {
      when (settings.viewMode) {
        DeckViewMode.STACK -> {
          CardStackStage(
            allCards = cards,
            cards = stageCards,
            filter = filter,
            showFilters = showFilters,
            isSearchOpen = isSearchOpen,
            previewSearchDockReserveDp = previewSearchDockReserveDp,
            creditCount = creditCount,
            debitCount = cards.size - creditCount,
            activeCard = stageActiveCard,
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
            onCopyNumber = { onCopyNumber(stageActiveCard) },
            onEdit = { onOpenEdit(stageActiveCard) },
            onOpenBankAccount = { onOpenBankAccount(stageActiveCard) },
            onOpenSettings = onOpenSettings,
            onFloatPip = { onFloatPip(stageActiveCard) },
            isPipLocked = isCardPipLocked(stageActiveCard),
            bottomDockContent = sharedBottomDock,
            hiddenCardId = hiddenCardId,
            stackCollapsed = stackCollapsed,
            stackHidden = stackHidden,
            entranceEpoch = entranceEpoch,
            holdCollapsedForReveal = holdCollapsedForReveal,
            lastConsumedEntranceEpoch = lastConsumedEntranceEpoch,
            onConsumeEntranceEpoch = { epoch -> lastConsumedEntranceEpoch = epoch },
            onActiveCardBoundsChanged = onActiveCardBoundsChanged,
            onActiveCardRootRectChanged = { frontCardBoundsRoot = it },
            onAddBoundsChanged = { addBtnBoundsRoot = it },
            modifier = Modifier.fillMaxSize(),
          )
        }
        DeckViewMode.GRID,
        DeckViewMode.LIST -> {
          CardCatalogStage(
            viewMode = settings.viewMode,
            allCards = cards,
            cards = stageCards,
            filter = filter,
            showFilters = showFilters,
            creditCount = creditCount,
            debitCount = cards.size - creditCount,
            activeCard = stageActiveCard,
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
            isCardPipLocked = isCardPipLocked,
            bottomDockContent = sharedBottomDock,
            onActiveCardBoundsChanged = onActiveCardBoundsChanged,
            hiddenCardId = hiddenCardId,
            onAddBoundsChanged = { addBtnBoundsRoot = it },
            modifier = Modifier.fillMaxSize(),
          )
        }
      }
    }
    }

    AnimatedVisibility(
      visible = coachmarkVisible,
      enter = fadeIn(tween(380, easing = FastOutSlowInEasing)),
      exit = fadeOut(tween(180)),
      modifier = Modifier.fillMaxSize().zIndex(2000f),
    ) {
      val targetCard = stageActiveCard
      if (targetCard != null) {
        CoachmarkSpotlightOverlay(
          activeCard = targetCard,
          previewCards = stageCards.take(3),
          allCount = cards.size,
          creditCount = creditCount,
          debitCount = cards.size - creditCount,
          showFilters = showFilters,
          sampleCardsCount = sampleCardsCount,
          activeCardBounds = frontCardBoundsRoot?.translate(-rootPosInRoot),
          addButtonBounds = addBtnBoundsRoot?.translate(-rootPosInRoot),
          dockBounds = dockBoundsRoot?.translate(-rootPosInRoot),
          onRemoveSamples = onClearSampleCards,
          onDismiss = onDismissSampleGuide,
          initialStep = initialWalkthroughStep,
          modifier = Modifier.fillMaxSize(),
        )
      }
    }

    val promptCardName = firstRealCardPromptName
    AnimatedVisibility(
      visible =
        promptCardName != null &&
          sampleCardsCount > 0 &&
          !coachmarkVisible &&
          !isSearchOpen &&
          !isFlipped,
      enter = fadeIn(tween(220)),
      exit = fadeOut(tween(160)),
      modifier =
        Modifier
          .align(Alignment.TopCenter)
          .statusBarsPadding()
          .padding(top = 66.dp, start = 20.dp, end = 20.dp)
          .zIndex(1500f),
    ) {
      if (promptCardName != null) {
        Row(
          modifier =
            Modifier
              .fillMaxWidth()
              .shadow(10.dp, RoundedCornerShape(18.dp), ambientColor = Color(0x1C000000))
              .clip(RoundedCornerShape(18.dp))
              .background(colors.surface)
              .border(0.8.dp, colors.hairline, RoundedCornerShape(18.dp))
              .padding(horizontal = 14.dp, vertical = 12.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
          ) {
            Text(
              text = "Added $promptCardName",
              fontSize = 14.sp,
              fontWeight = FontWeight.SemiBold,
              color = colors.textPrimary,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
            Text(
              text = "Clear the $sampleCardsCount sample cards now?",
              fontSize = 12.sp,
              color = colors.textSecondary,
            )
          }
          Box(
            modifier =
              Modifier
                .clip(CircleShape)
                .background(colors.chipSurface)
                .clickable {
                  onDismissFirstRealCardPrompt()
                }
                .padding(horizontal = 12.dp, vertical = 7.dp),
          ) {
            Text(
              text = "Keep",
              fontSize = 12.sp,
              fontWeight = FontWeight.Medium,
              color = colors.textSecondary,
            )
          }
          Box(
            modifier =
              Modifier
                .clip(CircleShape)
                .background(colors.negativeSurface)
                .clickable {
                  onDismissFirstRealCardPrompt()
                  onClearSampleCards()
                }
                .padding(horizontal = 12.dp, vertical = 7.dp),
          ) {
            Text(
              text = "Clear samples",
              fontSize = 12.sp,
              fontWeight = FontWeight.SemiBold,
              color = colors.negative,
            )
          }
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
  isSearchOpen: Boolean = false,
  previewSearchDockReserveDp: Float = 0f,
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
  isPipLocked: Boolean = false,
  bottomDockContent: @Composable BoxScope.() -> Unit,
  hiddenCardId: String? = null,
  stackCollapsed: Boolean = false,
  stackHidden: Boolean = false,
  entranceEpoch: Int = 0,
  holdCollapsedForReveal: Boolean = false,
  lastConsumedEntranceEpoch: Int = 0,
  onConsumeEntranceEpoch: (Int) -> Unit = {},
  onActiveCardBoundsChanged: (android.graphics.Rect) -> Unit,
  onActiveCardRootRectChanged: ((Rect) -> Unit)? = null,
  onAddBoundsChanged: ((Rect) -> Unit)? = null,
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

  // Direct clean card-stack presentation with center-opening fan reveal on launch / unlock
  val p = 1f
  val latestLastConsumedEpoch by rememberUpdatedState(lastConsumedEntranceEpoch)
  val latestOnConsumeEntranceEpoch by rememberUpdatedState(onConsumeEntranceEpoch)
  val fanAnim =
    remember {
      Animatable(
        if (isPreview || (!holdCollapsedForReveal && entranceEpoch <= lastConsumedEntranceEpoch)) 1f else 0f,
      )
    }
  LaunchedEffect(isPreview, holdCollapsedForReveal, entranceEpoch) {
    if (isPreview) {
      fanAnim.snapTo(1f)
      return@LaunchedEffect
    }
    if (holdCollapsedForReveal) {
      fanAnim.snapTo(0f)
      return@LaunchedEffect
    }
    if (entranceEpoch > latestLastConsumedEpoch) {
      latestOnConsumeEntranceEpoch(entranceEpoch)
      fanAnim.snapTo(0f)
      fanAnim.animateTo(
        targetValue = 1f,
        animationSpec = tween(durationMillis = 680, easing = LinearEasing),
      )
    } else if (fanAnim.value < 0.999f) {
      fanAnim.snapTo(1f)
    }
  }
  val fanT = fanAnim.value
  val dockUiT = 1f
  val navBarBottomDp = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding().value
  val imeBottomDp = WindowInsets.ime.asPaddingValues().calculateBottomPadding().value
  val rawBottomDockReserveDp =
    if (isSearchOpen) {
      max(navBarBottomDp + 148f, max(imeBottomDp, previewSearchDockReserveDp) + 150f)
    } else {
      navBarBottomDp + 86f
    }
  val bottomDockReserveDp by
    animateFloatAsState(
      targetValue = rawBottomDockReserveDp,
      animationSpec = spring(dampingRatio = 0.88f, stiffness = 360f),
      label = "deck_bottom_reserve",
    )

  BoxWithConstraints(modifier = modifier.fillMaxSize().clipToBounds()) {
    val viewportW = maxWidth.value
    val viewportH = maxHeight.value

    // Unified 56dp WalletDeck top bar safe zone above the classic card stack
    val logoSafeBottomDp = 64f

    val normalAvailable = max(160f, viewportH - logoSafeBottomDp - (navBarBottomDp + 86f))
    val baseCardWidthDp = min(440f, min(viewportW * 0.87f, normalAvailable / 1.24f))
    val available = max(148f, viewportH - logoSafeBottomDp - bottomDockReserveDp)
    // Keep physical card width consistent while searching; only clamp on ultra-short viewports
    val cardWidthDp =
      if (isSearchOpen) min(baseCardWidthDp, max(280f, (available - 28f) / 0.60f))
      else baseCardWidthDp
    val cardHeightDp = cardWidthDp * 3f / 5f

    val ratio = cardWidthDp / 440f
    val maxSpreadDp = max(44f, available - cardHeightDp - 8f)
    val stackHeightForLayout =
      when (cards.size) {
        1 -> cardHeightDp
        2 -> cardHeightDp + if (isSearchOpen) min(32f, maxSpreadDp * 0.36f) else min(54f, maxSpreadDp * 0.38f)
        3 -> cardHeightDp + if (isSearchOpen) min(58f, maxSpreadDp * 0.56f) else min(96f, maxSpreadDp * 0.58f)
        else -> {
          val multiCardSpread =
            when {
              isSearchOpen -> 108f
              cards.size >= 8 -> max(144f, cardHeightDp * 1.48f)
              cards.size >= 6 -> max(136f, cardHeightDp * 1.36f)
              else -> max(124f, cardHeightDp * 1.22f)
            }
          cardHeightDp + min(maxSpreadDp, multiCardSpread)
        }
      }
    // Keep search results grounded right above the search bar instead of floating near the header
    val frontTopTarget =
      if (cards.size <= 3) {
        val ratioY = if (isSearchOpen) 0.74f else 0.68f
        logoSafeBottomDp + (available - cardHeightDp) * ratioY
      } else {
        val originFactor =
          when {
            isSearchOpen -> 0.56f
            cards.size >= 8 -> 0.34f
            cards.size >= 6 -> 0.40f
            else -> 0.45f
          }
        val origin =
          (logoSafeBottomDp + (available - stackHeightForLayout) * originFactor)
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
      // Unified WalletDeck top bar shared across Stack, Grid, and List
      WalletDeckTopHeader(
        onAddCard = onAddCard,
        onOpenSettings = onOpenSettings,
        onAddBoundsChanged = onAddBoundsChanged,
        modifier = Modifier.align(Alignment.TopCenter).zIndex(920f),
      )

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
            cards.size <= 6 -> 0.79f
            cards.size <= 10 -> 0.81f
            else -> 0.835f
          }
        val decayDenom = (1f - perspectiveDecay.pow(maxBackDepth)).coerceAtLeast(0.001f)

        val entranceEasing = CubicBezierEasing(0.16f, 1f, 0.28f, 1f)
        val packedScaleBase = 0.86f
        val packedFrontTopDp =
          ((viewportH - cardHeightDp * packedScaleBase) * 0.50f)
            .coerceIn(
              logoSafeBottomDp + 24f,
              max(logoSafeBottomDp + 24f, viewportH - bottomDockReserveDp - cardHeightDp * packedScaleBase),
            )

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
                else -> 0.54f + 0.46f * 0.885f.pow(depth)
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
            val cardFanT =
              if (fanT >= 0.999f) {
                1f
              } else {
                val maxStagger = 0.22f
                val stagger = (packedDepth / 7f) * maxStagger
                val linearCardT = ((fanT - stagger) / (1f - maxStagger)).coerceIn(0f, 1f)
                entranceEasing.transform(linearCardT)
              }
            val packedAbsYDp = packedFrontTopDp - packedDepth * 3.8f
            val packedCardScale = (packedScaleBase - packedDepth * 0.015f).coerceAtLeast(0.66f)
            val renderAbsYDp =
              if (cardFanT >= 0.999f) settledAbsYDp
              else lerp(packedAbsYDp, settledAbsYDp, cardFanT)
            val renderScale =
              if (cardFanT >= 0.999f) scale
              else lerp(packedCardScale, scale, cardFanT)

            val entry = enteringEntries[card.id]
            val entryShiftXPx = (entry?.xFactor?.value ?: 0f) * viewportWPx
            val entryRotZ = entry?.rotZ?.value ?: 0f
            val entryAlpha = entry?.alpha?.value ?: 1f
            val packVisibility = if (depth > 7.2f) cardFanT else 1f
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
            val rearShadowDp = lerp(1.5f, rearShadowValue, cardFanT).dp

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
                            (if (cards.size == 1) singleCardDragY.floatValue * cardFanT else 0f) +
                            activeParallaxShiftYPx
                        rotationX = tiltX
                        rotationY = parallaxX * 1.6f * parallaxFactor
                        rotationZ = entryRotZ
                        scaleX = renderScale
                        scaleY = renderScale
                        alpha = if (card.id == hiddenCardId) 0f else effectiveOpacity
                        transformOrigin =
                          if (isFlipped || (cards.size == 1 && cardFanT >= 0.999f)) TransformOrigin(0.5f, 0.5f)
                          else TransformOrigin(0.5f, 0f)
                      }
                      .onGloballyPositioned { coords ->
                        onActiveCardRootRectChanged?.invoke(coords.boundsInRoot())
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

      // Contextual PiP button hovering cleanly between the flipped card and the floating bottom dock
      val frontCardOffsetTopDp =
        if (cards.size == 1) animatedSmallDeckOrigin
        else frontTopTarget
      val pipButtonTopDp =
        (frontCardOffsetTopDp + cardHeightDp + 12f).coerceAtMost(viewportH - bottomDockReserveDp - 50f)
      Box(
        modifier =
          Modifier
            .fillMaxWidth()
            .offset(y = pipButtonTopDp.dp)
            .zIndex(950f),
        contentAlignment = Alignment.TopCenter,
      ) {
        AnimatedVisibility(
          visible = isFlipped && !stackCollapsed && !stackHidden,
          enter =
            fadeIn(tween(200)) +
              scaleIn(initialScale = 0.86f, animationSpec = spring(dampingRatio = 0.75f, stiffness = 440f)),
          exit =
            fadeOut(tween(140)) +
              scaleOut(targetScale = 0.86f),
        ) {
          FloatOverAppsActionPill(
            isProLocked = isPipLocked,
            onClick = onFloatPip,
          )
        }
      }

      // Unified bottom dock (filter + Search OR live inline search tray)
      bottomDockContent()
    }
  }
}

@Composable
private fun EmptyWalletDottedStage(
  onAddCard: () -> Unit,
  onTrySampleCards: (() -> Unit)?,
  onImportBackupCards: (List<CardItem>) -> Unit,
  onOpenSettings: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val colors = DeckPalette.colors
  val context = LocalContext.current
  val haptics = LocalHapticFeedback.current
  val scope = rememberCoroutineScope()

  var showRestoreIntroSheet by remember { mutableStateOf(false) }
  var pendingRestoreUri by remember { mutableStateOf<Uri?>(null) }
  var passphrase by remember { mutableStateOf("") }
  var revealPassphrase by remember { mutableStateOf(false) }
  var restoreError by remember { mutableStateOf<String?>(null) }

  val restoreLauncher =
    rememberLauncherForActivityResult(
      contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
      if (uri != null) {
        pendingRestoreUri = uri
        passphrase = ""
        restoreError = null
      }
    }

  val isPreview = LocalInspectionMode.current
  val centerDropProgress = remember { Animatable(if (isPreview) 1f else 0f) }
  val centerAlpha = remember { Animatable(if (isPreview) 1f else 0f) }
  val leftWingDropProgress = remember { Animatable(if (isPreview) 1f else 0f) }
  val leftAlpha = remember { Animatable(if (isPreview) 1f else 0f) }
  val rightWingDropProgress = remember { Animatable(if (isPreview) 1f else 0f) }
  val rightAlpha = remember { Animatable(if (isPreview) 1f else 0f) }

  LaunchedEffect(isPreview) {
    if (!isPreview) {
      launch {
        centerAlpha.animateTo(1f, animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing))
      }
      launch {
        centerDropProgress.animateTo(
          targetValue = 1f,
          animationSpec = spring(dampingRatio = 0.74f, stiffness = Spring.StiffnessMediumLow),
        )
      }
      launch {
        kotlinx.coroutines.delay(75L)
        launch {
          leftAlpha.animateTo(1f, animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing))
        }
        leftWingDropProgress.animateTo(
          targetValue = 1f,
          animationSpec = spring(dampingRatio = 0.76f, stiffness = Spring.StiffnessMediumLow),
        )
      }
      launch {
        kotlinx.coroutines.delay(140L)
        launch {
          rightAlpha.animateTo(1f, animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing))
        }
        rightWingDropProgress.animateTo(
          targetValue = 1f,
          animationSpec = spring(dampingRatio = 0.76f, stiffness = Spring.StiffnessMediumLow),
        )
      }
    }
  }

  val driftTransition = rememberInfiniteTransition(label = "empty_wings_drift")
  val leftWingDriftDp by
    driftTransition.animateFloat(
      initialValue = -1.8f,
      targetValue = 1.8f,
      animationSpec =
        infiniteRepeatable(
          animation = tween(durationMillis = 4400, easing = FastOutSlowInEasing),
          repeatMode = RepeatMode.Reverse,
        ),
      label = "left_wing_drift_y",
    )
  val rightWingDriftDp by
    driftTransition.animateFloat(
      initialValue = 1.8f,
      targetValue = -1.8f,
      animationSpec =
        infiniteRepeatable(
          animation = tween(durationMillis = 4800, easing = FastOutSlowInEasing),
          repeatMode = RepeatMode.Reverse,
        ),
      label = "right_wing_drift_y",
    )

  Box(modifier = modifier.fillMaxSize()) {
    WalletDeckTopHeader(
      onAddCard = onAddCard,
      onOpenSettings = onOpenSettings,
      modifier = Modifier.align(Alignment.TopCenter).zIndex(920f),
    )

    Column(
      modifier =
        Modifier
          .align(Alignment.Center)
          .padding(bottom = 44.dp)
          .fillMaxWidth()
          .padding(horizontal = 24.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      val leftT = leftWingDropProgress.value
      val rightT = rightWingDropProgress.value
      val centerT = centerDropProgress.value
      val driftScale = if (isPreview) 0f else 1f

      Box(
        modifier =
          Modifier
            .fillMaxWidth()
            .height(236.dp),
        contentAlignment = Alignment.Center,
      ) {
        // Left back card (monochrome slate grey, same ISO proportions, cascades & fans out)
        EmptyWingCardSilhouette(
          tint = if (colors.isDark) Color(0xFF23252E) else Color(0xFFDCDFE6),
          chipTint = if (colors.isDark) Color(0x2EFFFFFF) else Color(0x1C000000),
          networkMark = CardNetwork.MASTERCARD,
          networkInk = if (colors.isDark) Color(0xFF9096A8) else Color(0xFF5A6070),
          dark = colors.isDark,
          modifier =
            Modifier
              .width(244.dp)
              .aspectRatio(1.586f)
              .offset(
                x = lerp(0f, -42f, leftT).dp,
                y = (lerp(-140f, -30f, leftT) + leftWingDriftDp * driftScale).dp,
              )
              .graphicsLayer {
                rotationZ = lerp(0f, -9.5f, leftT)
                val s = lerp(0.86f, 1f, leftT)
                scaleX = s
                scaleY = s
                alpha = leftAlpha.value * (if (colors.isDark) 0.94f else 0.98f)
              },
        )

        // Right back card (neutral cool grey/off-white — matches palette with zero warm tint)
        EmptyWingCardSilhouette(
          tint = if (colors.isDark) Color(0xFF1D1F27) else Color(0xFFEAECEF),
          chipTint = if (colors.isDark) Color(0x26FFFFFF) else Color(0x16000000),
          networkMark = CardNetwork.AMEX,
          networkInk = if (colors.isDark) Color(0xFF888E9E) else Color(0xFF525866),
          dark = colors.isDark,
          modifier =
            Modifier
              .width(244.dp)
              .aspectRatio(1.586f)
              .offset(
                x = lerp(0f, 44f, rightT).dp,
                y = (lerp(-140f, -28f, rightT) + rightWingDriftDp * driftScale).dp,
              )
              .graphicsLayer {
                rotationZ = lerp(0f, 9.5f, rightT)
                val s = lerp(0.86f, 1f, rightT)
                scaleX = s
                scaleY = s
                alpha = rightAlpha.value * (if (colors.isDark) 0.95f else 0.98f)
              },
        )

        // Foreground VISA hero card (real ID-1 aspect ratio 1.586, crisp shadow & tactile drop)
        Box(
          modifier =
            Modifier
              .width(268.dp)
              .aspectRatio(1.586f)
              .offset(y = lerp(-150f, 18f, centerT).dp)
              .graphicsLayer {
                val scale = lerp(0.86f, 1f, centerT)
                scaleX = scale
                scaleY = scale
                alpha = centerAlpha.value
              }
              .shadow(
                elevation = if (colors.isDark) 28.dp else 24.dp,
                shape = RoundedCornerShape(16.dp),
                ambientColor = if (colors.isDark) Color(0x88000000) else Color(0x22000000),
                spotColor = if (colors.isDark) Color(0xA4000000) else Color(0x30000000),
              )
              .shadow(
                elevation = if (colors.isDark) 10.dp else 6.dp,
                shape = RoundedCornerShape(16.dp),
                ambientColor = if (colors.isDark) Color(0x55000000) else Color(0x14000000),
                spotColor = if (colors.isDark) Color(0x70000000) else Color(0x1C000000),
              )
              .clip(RoundedCornerShape(16.dp))
              .background(if (colors.isDark) Color(0xFF15161B) else Color.White)
              .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
              ) {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onAddCard()
              }
              .padding(20.dp),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth().align(Alignment.TopStart),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            NetworkWordmark(
              network = CardNetwork.VISA,
              ink = if (colors.isDark) Color(0xFFE2E6F0) else Color(0xFF1B2336),
            )
            Text(
              text = "••••",
              fontSize = 13.sp,
              fontWeight = FontWeight.Medium,
              letterSpacing = 2.sp,
              color = colors.textMuted.copy(alpha = 0.55f),
            )
          }

          // Clean metallic EMV chip silhouette
          Box(
            modifier =
              Modifier
                .align(Alignment.CenterStart)
                .padding(top = 6.dp)
                .size(width = 30.dp, height = 21.dp)
                .clip(RoundedCornerShape(5.dp))
                .background(if (colors.isDark) Color(0xFF252731) else Color(0xFFECEEF2))
                .border(
                  0.75.dp,
                  if (colors.isDark) Color(0x28FFFFFF) else Color(0x18000000),
                  RoundedCornerShape(5.dp),
                ),
          )

          Row(
            modifier = Modifier.fillMaxWidth().align(Alignment.BottomStart),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Box(
              modifier =
                Modifier
                  .width(124.dp)
                  .height(7.dp)
                  .clip(CircleShape)
                  .background(if (colors.isDark) Color(0xFF242630) else Color(0xFFE7EAEE)),
            )
            Box(
              modifier =
                Modifier
                  .width(42.dp)
                  .height(6.dp)
                  .clip(CircleShape)
                  .background(if (colors.isDark) Color(0xFF20222B) else Color(0xFFECEEF2)),
            )
          }
        }
      }

      Spacer(Modifier.height(28.dp))

      Column(
        modifier = Modifier.widthIn(max = 264.dp).fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Row(
          modifier =
            Modifier
              .fillMaxWidth()
              .height(50.dp)
              .shadow(
                elevation = if (colors.isDark) 16.dp else 12.dp,
                shape = CircleShape,
                ambientColor = Color(0x28000000),
                spotColor = Color(0x38000000),
              )
              .clip(CircleShape)
              .background(colors.primaryAction)
              .clickable {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onAddCard()
              },
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        ) {
          Icon(
            imageVector = DeckIcons.Plus,
            contentDescription = "Add card",
            tint = colors.onPrimaryAction,
            modifier = Modifier.size(16.dp),
          )
          Text(
            text = "Add first card",
            fontSize = 15.sp,
            fontWeight = FontWeight.SemiBold,
            color = colors.onPrimaryAction,
          )
        }

        if (onTrySampleCards != null) {
          Box(
            modifier =
              Modifier
                .fillMaxWidth()
                .height(46.dp)
                .clip(CircleShape)
                .border(
                  width = 1.dp,
                  color = if (colors.isDark) Color(0x33FFFFFF) else Color(0x24000000),
                  shape = CircleShape,
                )
                .clickable {
                  haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                  onTrySampleCards()
                },
            contentAlignment = Alignment.Center,
          ) {
            Text(
              text = "Try sample deck",
              fontSize = 14.sp,
              fontWeight = FontWeight.Medium,
              color = colors.textPrimary,
            )
          }
        }
      }

      if (restoreError != null) {
        Spacer(Modifier.height(14.dp))
        Text(
          text = restoreError.orEmpty(),
          fontSize = 12.sp,
          color = colors.negative,
          textAlign = TextAlign.Center,
        )
      }
    }

    Column(
      modifier =
        Modifier
          .align(Alignment.BottomCenter)
          .navigationBarsPadding()
          .padding(horizontal = 24.dp)
          .padding(bottom = 20.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
      Text(
        text = "Want to restore your card deck?",
        fontSize = 12.5.sp,
        lineHeight = 17.sp,
        color = colors.textMuted,
        textAlign = TextAlign.Center,
      )
      Text(
        text = "Restore .deck",
        fontSize = 13.5.sp,
        fontWeight = FontWeight.SemiBold,
        textDecoration = TextDecoration.Underline,
        color = colors.textPrimary,
        modifier =
          Modifier
            .clip(CircleShape)
            .clickable {
              haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
              restoreError = null
              showRestoreIntroSheet = true
            }
            .padding(horizontal = 14.dp, vertical = 6.dp),
      )
    }
  }

  if (showRestoreIntroSheet) {
    RestoreBackupIntroSheet(
      onDismiss = { showRestoreIntroSheet = false },
      onContinue = {
        showRestoreIntroSheet = false
        restoreLauncher.launch(arrayOf("*/*"))
      },
    )
  }

  if (pendingRestoreUri != null) {
    BackupPassphraseSheet(
      title = "Restore backup",
      subtitle = "Enter the passphrase used when creating this .deck file.",
      confirmLabel = "Restore cards",
      passphrase = passphrase,
      revealPassphrase = revealPassphrase,
      confirmEnabled = passphrase.isNotBlank(),
      onPassphraseChange = { passphrase = it },
      onToggleReveal = { revealPassphrase = !revealPassphrase },
      onDismiss = { pendingRestoreUri = null },
      onConfirm = {
        val uri = pendingRestoreUri ?: return@BackupPassphraseSheet
        val pass = passphrase
        pendingRestoreUri = null
        scope.launch {
          val decoded =
            withContext(Dispatchers.IO) {
              runCatching {
                val payload =
                  context.contentResolver.openInputStream(uri)?.use { it.readBytes().toString(Charsets.UTF_8) }
                    ?: error("Couldn't read backup file")
                DeckBackupHelper.decryptBackup(payload, pass).getOrThrow()
              }
            }
          decoded
            .onSuccess { restored ->
              restoreError = null
              onImportBackupCards(restored)
            }
            .onFailure {
              restoreError = "Wrong passphrase or invalid .deck file"
            }
        }
      },
    )
  }
}

@Composable
private fun EmptyWingCardSilhouette(
  tint: Color,
  chipTint: Color,
  networkMark: CardNetwork,
  networkInk: Color,
  dark: Boolean,
  modifier: Modifier = Modifier,
) {
  Box(
    modifier =
      modifier
        .shadow(
          elevation = if (dark) 16.dp else 12.dp,
          shape = RoundedCornerShape(16.dp),
          ambientColor = if (dark) Color(0x5A000000) else Color(0x18000000),
          spotColor = if (dark) Color(0x78000000) else Color(0x24000000),
        )
        .clip(RoundedCornerShape(16.dp))
        .background(tint)
        .padding(16.dp),
  ) {
    Box(
      modifier =
        Modifier
          .align(Alignment.TopStart)
          .size(width = 28.dp, height = 20.dp)
          .clip(RoundedCornerShape(4.dp))
          .background(chipTint),
    )
    Box(
      modifier =
        Modifier
          .align(Alignment.TopEnd)
          .graphicsLayer { alpha = 0.72f },
    ) {
      if (networkMark == CardNetwork.MASTERCARD) {
        // Monochrome overlapping circles to keep the back stack strictly grey-and-white tonal
        Canvas(modifier = Modifier.size(width = 26.dp, height = 16.dp)) {
          val r = size.height * 0.46f
          val cy = size.height * 0.5f
          drawCircle(
            color = networkInk.copy(alpha = 0.58f),
            radius = r,
            center = Offset(size.width * 0.34f, cy),
          )
          drawCircle(
            color = networkInk.copy(alpha = 0.38f),
            radius = r,
            center = Offset(size.width * 0.66f, cy),
          )
        }
      } else {
        NetworkWordmark(network = networkMark, ink = networkInk)
      }
    }
    Box(
      modifier =
        Modifier
          .align(Alignment.BottomStart)
          .width(88.dp)
          .height(6.dp)
          .clip(CircleShape)
          .background(chipTint),
    )
  }
}

@Composable
internal fun WalletBrandMedallion(
  sizeDp: androidx.compose.ui.unit.Dp = 96.dp,
  modifier: Modifier = Modifier,
) {
  val colors = DeckPalette.colors
  val medallionBrush =
    if (colors.isDark) {
      Brush.radialGradient(
        listOf(Color(0xFF242936), Color(0xFF161922), Color(0xFF0D0E13)),
      )
    } else {
      Brush.linearGradient(
        listOf(Color(0xFFF2F5FA), Color(0xFFE5ECF5), Color(0xFFD5DFEC)),
      )
    }
  val ringColor = if (colors.isDark) Color(0x22FFFFFF) else colors.hairline

  Box(
    modifier =
      modifier
        .size(sizeDp)
        .shadow(
          elevation = if (colors.isDark) 14.dp else 8.dp,
          shape = CircleShape,
          ambientColor = Color(0x22000000),
          spotColor = Color(0x30000000),
        )
        .clip(CircleShape)
        .background(medallionBrush)
        .border(0.8.dp, ringColor, CircleShape),
    contentAlignment = Alignment.Center,
  ) {
    Image(
      painter = painterResource(id = R.drawable.walletdeck_emblem),
      contentDescription = "WalletDeck",
      contentScale = ContentScale.Fit,
      modifier = Modifier.size(sizeDp * 0.68f),
    )
  }
}

@Composable
internal fun WalletBrandLaunchSplash(
  modifier: Modifier = Modifier,
) {
  val launchColors = DeckPalette.colors
  Box(
    modifier =
      modifier
        .fillMaxSize()
        .background(launchColors.background),
    contentAlignment = Alignment.Center,
  ) {
    Image(
      painter = painterResource(id = R.drawable.walletdeck_emblem),
      contentDescription = "WalletDeck",
      contentScale = ContentScale.Fit,
      modifier = Modifier.size(180.dp),
    )
  }
}

@Composable
internal fun LockScreen(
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
      painter = painterResource(id = R.drawable.walletdeck_emblem),
      contentDescription = "WalletDeck locked",
      contentScale = ContentScale.Fit,
      modifier =
        Modifier
          .size(160.dp)
          .clickable(
            interactionSource = remember { MutableInteractionSource() },
            indication = null,
            onClick = onUnlock,
          ),
    )
    Spacer(Modifier.height(24.dp))
    Text(
      text = "WalletDeck is locked",
      style = MaterialTheme.typography.headlineMedium,
      color = colors.textPrimary,
    )
    Spacer(Modifier.height(6.dp))
    Text(
      text = error ?: "Use fingerprint or device PIN to view cards",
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
      Text("Unlock wallet", fontSize = 15.sp, fontWeight = FontWeight.Medium)
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RestoreBackupIntroSheet(
  onDismiss: () -> Unit,
  onContinue: () -> Unit,
) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  val colors = DeckPalette.colors

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    containerColor = colors.surface,
    contentColor = colors.textPrimary,
    shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
  ) {
    RestoreBackupIntroContent(
      onDismiss = onDismiss,
      onContinue = onContinue,
      modifier =
        Modifier
          .fillMaxWidth()
          .padding(horizontal = 24.dp)
          .padding(bottom = 28.dp)
          .navigationBarsPadding(),
    )
  }
}

@Composable
internal fun RestoreBackupIntroContent(
  onDismiss: () -> Unit,
  onContinue: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val colors = DeckPalette.colors
  val haptics = LocalHapticFeedback.current

  Column(
    modifier = modifier,
    verticalArrangement = Arrangement.spacedBy(18.dp),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.Top,
    ) {
      Column(
        modifier = Modifier.weight(1f),
        verticalArrangement = Arrangement.spacedBy(3.dp),
      ) {
        Text(
          text = "Returning users",
          fontSize = 12.5.sp,
          fontWeight = FontWeight.Medium,
          color = colors.textMuted,
        )
        Text(
          text = "Restore saved cards",
          fontSize = 21.sp,
          fontWeight = FontWeight.SemiBold,
          letterSpacing = (-0.35).sp,
          color = colors.textPrimary,
        )
      }

      Box(
        modifier =
          Modifier
            .size(34.dp)
            .clip(CircleShape)
            .background(colors.chipSurface)
            .clickable {
              haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
              onDismiss()
            },
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = DeckIcons.Close,
          contentDescription = "Close",
          tint = colors.textPrimary,
          modifier = Modifier.size(15.dp),
        )
      }
    }

    // Elevated step container — soft neutral surface & drop shadow, zero heavy border strokes
    Column(
      modifier =
        Modifier
          .fillMaxWidth()
          .shadow(
            elevation = if (colors.isDark) 12.dp else 8.dp,
            shape = RoundedCornerShape(18.dp),
            ambientColor = if (colors.isDark) Color(0x55000000) else Color(0x14000000),
            spotColor = if (colors.isDark) Color(0x70000000) else Color(0x1C000000),
          )
          .clip(RoundedCornerShape(18.dp))
          .background(if (colors.isDark) Color(0xFF1D1F27) else Color(0xFFF6F7FA)),
    ) {
      RestoreIntroStepRow(
        icon = DeckIcons.DeckMark,
        title = "Pick your .deck backup",
        subtitle = "Choose the file exported from Settings",
      )
      Box(
        modifier =
          Modifier
            .fillMaxWidth()
            .padding(start = 62.dp, end = 16.dp)
            .height(0.75.dp)
            .background(colors.hairline),
      )
      RestoreIntroStepRow(
        icon = DeckIcons.Lock,
        title = "Unlock with passphrase",
        subtitle = "Decrypts offline right on this device",
      )
    }

    Column(
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Box(
        modifier =
          Modifier
            .fillMaxWidth()
            .height(50.dp)
            .shadow(
              elevation = 10.dp,
              shape = CircleShape,
              ambientColor = Color(0x22000000),
              spotColor = Color(0x32000000),
            )
            .clip(CircleShape)
            .background(colors.primaryAction)
            .clickable {
              haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
              onContinue()
            },
        contentAlignment = Alignment.Center,
      ) {
        Text(
          text = "Choose .deck file",
          fontSize = 15.sp,
          fontWeight = FontWeight.SemiBold,
          color = colors.onPrimaryAction,
        )
      }

      Row(
        modifier =
          Modifier
            .clip(CircleShape)
            .clickable {
              haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
              onDismiss()
            }
            .padding(horizontal = 12.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = "First time here?",
          fontSize = 13.sp,
          color = colors.textMuted,
        )
        Text(
          text = "Add a card instead",
          fontSize = 13.sp,
          fontWeight = FontWeight.SemiBold,
          color = colors.textPrimary,
        )
      }
    }
  }
}

@Composable
private fun RestoreIntroStepRow(
  icon: androidx.compose.ui.graphics.vector.ImageVector,
  title: String,
  subtitle: String,
) {
  val colors = DeckPalette.colors
  Row(
    modifier =
      Modifier
        .fillMaxWidth()
        .padding(horizontal = 16.dp, vertical = 14.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    Box(
      modifier =
        Modifier
          .size(34.dp)
          .clip(CircleShape)
          .background(if (colors.isDark) Color(0xFF282A34) else Color.White),
      contentAlignment = Alignment.Center,
    ) {
      Icon(
        imageVector = icon,
        contentDescription = null,
        tint = colors.textPrimary,
        modifier = Modifier.size(16.dp),
      )
    }
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
      Text(
        text = title,
        fontSize = 14.sp,
        fontWeight = FontWeight.SemiBold,
        color = colors.textPrimary,
      )
      Text(
        text = subtitle,
        fontSize = 12.5.sp,
        color = colors.textSecondary,
      )
    }
  }
}
