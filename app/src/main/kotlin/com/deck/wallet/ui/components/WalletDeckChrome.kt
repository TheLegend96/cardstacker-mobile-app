package com.deck.wallet.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.deck.wallet.model.CardItem
import com.deck.wallet.model.CardKind
import com.deck.wallet.model.CardNetwork
import com.deck.wallet.model.DeckFilter
import com.deck.wallet.ui.theme.DeckIcons
import com.deck.wallet.ui.theme.DeckPalette

/**
 * Unified 56dp WalletDeck top bar shared across Stack, Grid, and List:
 * clean-sans WalletDeck wordmark on the left, calm tactile Add (+) and Cogwheel Settings circles on the right.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun WalletDeckTopHeader(
  onAddCard: () -> Unit,
  onOpenSettings: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val haptics = LocalHapticFeedback.current
  Row(
    modifier =
      modifier
        .fillMaxWidth()
        .height(56.dp)
        .padding(horizontal = 18.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.SpaceBetween,
  ) {
    val colors = DeckPalette.colors
    Text(
      text = "WalletDeck",
      fontFamily = FontFamily.SansSerif,
      fontSize = 22.sp,
      fontWeight = FontWeight.SemiBold,
      letterSpacing = 0.4.sp,
      color = colors.textPrimary,
    )

    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      CalmChromeCircleButton(
        icon = DeckIcons.Plus,
        contentDescription = "Add card",
        onClick = {
          haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
          onAddCard()
        },
        sizeDp = 38.dp,
        iconSizeDp = 17.dp,
      )

      CalmChromeCircleButton(
        icon = DeckIcons.SettingsCog,
        contentDescription = "Settings",
        onClick = {
          haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
          onOpenSettings()
        },
        onLongClick = {
          haptics.performHapticFeedback(HapticFeedbackType.LongPress)
          onOpenSettings()
        },
        sizeDp = 38.dp,
        iconSizeDp = 18.dp,
      )
    }
  }
}

/**
 * Calm matte-white elevated circle button with subtle hairline border — clean and low-glare.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun CalmChromeCircleButton(
  icon: ImageVector,
  contentDescription: String?,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  onLongClick: (() -> Unit)? = null,
  sizeDp: Dp = 38.dp,
  iconSizeDp: Dp = 18.dp,
  elevationDp: Dp = 4.dp,
) {
  val colors = DeckPalette.colors
  val buttonBg = if (colors.isDark) colors.raised.copy(alpha = 0.96f) else colors.surface.copy(alpha = 0.96f)
  val buttonBorder = if (colors.isDark) colors.borderSubtle else Color.Black.copy(alpha = 0.08f)
  Box(
    modifier =
      modifier
        .size(sizeDp)
        .shadow(
          elevation = elevationDp,
          shape = CircleShape,
          ambientColor = Color(0x14000000),
          spotColor = Color(0x1E000000),
        )
        .clip(CircleShape)
        .background(buttonBg)
        .border(1.dp, buttonBorder, CircleShape)
        .then(
          if (onLongClick != null) {
            Modifier.combinedClickable(
              interactionSource = remember { MutableInteractionSource() },
              indication = null,
              onClick = onClick,
              onLongClick = onLongClick,
            )
          } else {
            Modifier.clickable(onClick = onClick)
          },
        ),
    contentAlignment = Alignment.Center,
  ) {
    Icon(
      imageVector = icon,
      contentDescription = contentDescription,
      tint = colors.textPrimary,
      modifier = Modifier.size(iconSizeDp),
    )
  }
}

/**
 * Subtle frosted Liquid Glass capsule surface used for floating pill navigation.
 */
internal fun Modifier.liquidGlassCapsule(darkGlass: Boolean = false): Modifier =
  this
    .background(
      if (darkGlass) {
        Brush.verticalGradient(
          0.0f to Color(0xFF2B2C32).copy(alpha = 0.92f),
          0.50f to Color(0xFF16171B).copy(alpha = 0.88f),
          1.0f to Color(0xFF222329).copy(alpha = 0.94f),
        )
      } else {
        Brush.verticalGradient(
          0.0f to Color.White.copy(alpha = 0.92f),
          0.52f to Color(0xFFF1F3F8).copy(alpha = 0.72f),
          1.0f to Color.White.copy(alpha = 0.86f),
        )
      },
    )
    .border(
      width = 1.dp,
      brush =
        if (darkGlass) {
          Brush.linearGradient(
            0.0f to Color.White.copy(alpha = 0.38f),
            1.0f to Color.White.copy(alpha = 0.16f),
          )
        } else {
          Brush.linearGradient(
            0.0f to Color.White.copy(alpha = 0.95f),
            0.5f to Color.Black.copy(alpha = 0.06f),
            1.0f to Color.White.copy(alpha = 0.82f),
          )
        },
      shape = CircleShape,
    )

@Composable
internal fun LiquidGlassCircleButton(
  icon: ImageVector,
  contentDescription: String?,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  onLongClick: (() -> Unit)? = null,
  darkGlass: Boolean = false,
  sizeDp: Dp = 40.dp,
  iconSizeDp: Dp = 18.dp,
) {
  CalmChromeCircleButton(
    icon = icon,
    contentDescription = contentDescription,
    onClick = onClick,
    modifier = modifier,
    onLongClick = onLongClick,
    sizeDp = sizeDp,
    iconSizeDp = iconSizeDp,
  )
}

@Composable
internal fun LiquidGlassPlusButton(
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  sizeDp: Dp = 40.dp,
) {
  CalmChromeCircleButton(
    icon = DeckIcons.Plus,
    contentDescription = "Add card",
    onClick = onClick,
    modifier = modifier,
    sizeDp = sizeDp,
  )
}

/**
 * Transitions cleanly at the bottom of Stack, Grid, and List between the frosted filter pill +
 * Search button and the inline thumb-first Search + Type/Network filter bar.
 */
@Composable
internal fun WalletBottomDockHost(
  allCards: List<CardItem>,
  allCount: Int,
  creditCount: Int,
  debitCount: Int,
  showFilters: Boolean,
  selectedFilter: DeckFilter,
  isSearchOpen: Boolean,
  searchQuery: String,
  searchKind: CardKind?,
  searchNetwork: CardNetwork?,
  onSelectFilter: (DeckFilter) -> Unit,
  onOpenSearch: () -> Unit,
  onSearchQueryChange: (String) -> Unit,
  onSearchKindChange: (CardKind?) -> Unit,
  onSearchNetworkChange: (CardNetwork?) -> Unit,
  onCloseSearch: () -> Unit,
  modifier: Modifier = Modifier,
) {
  AnimatedContent(
    targetState = isSearchOpen,
    transitionSpec = {
      (fadeIn(tween(180)) + slideInVertically(tween(200, easing = FastOutSlowInEasing)) { it / 5 }) togetherWith
        (fadeOut(tween(140)) + slideOutVertically(tween(140)) { it / 5 })
    },
    modifier = modifier,
    label = "bottom_dock_mode",
  ) { searching ->
    if (searching) {
      InlineSearchBottomDock(
        allCards = allCards,
        query = searchQuery,
        selectedKind = searchKind,
        selectedNetwork = searchNetwork,
        onQueryChange = onSearchQueryChange,
        onKindChange = onSearchKindChange,
        onNetworkChange = onSearchNetworkChange,
        onDismiss = onCloseSearch,
      )
    } else {
      WalletFloatingBottomDock(
        allCount = allCount,
        creditCount = creditCount,
        debitCount = debitCount,
        showFilters = showFilters,
        selectedFilter = selectedFilter,
        onSelectFilter = onSelectFilter,
        onOpenSearch = onOpenSearch,
      )
    }
  }
}

/**
 * Floating bottom dock pairing the frosted Liquid Glass All / Credit / Savings pill with a calm
 * matching circular Search trigger.
 */
@Composable
internal fun WalletFloatingBottomDock(
  allCount: Int,
  creditCount: Int,
  debitCount: Int,
  showFilters: Boolean,
  selectedFilter: DeckFilter,
  onSelectFilter: (DeckFilter) -> Unit,
  onOpenSearch: () -> Unit,
  modifier: Modifier = Modifier,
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
      modifier
        .fillMaxWidth()
        .navigationBarsPadding()
        .padding(horizontal = 18.dp, vertical = 14.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
  ) {
    if (showFilters) {
      val segments = DeckFilter.entries
      val selectedIdx = segments.indexOf(selectedFilter).coerceAtLeast(0)
      val segmentWidthDp = 76.dp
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

      val colors = DeckPalette.colors
      Box(
        modifier =
          Modifier
            .shadow(10.dp, CircleShape, ambientColor = Color(0x18101624), spotColor = Color(0x240D1522))
            .clip(CircleShape)
            .liquidGlassCapsule(darkGlass = colors.isDark)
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
        Box(
          modifier =
            Modifier
              .offset(x = indicatorOffset)
              .width(segmentWidthDp)
              .height(40.dp)
              .graphicsLayer {
                scaleX = indicatorScale
                scaleY = indicatorScale
              }
              .clip(CircleShape)
              .background(colors.primaryAction),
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
                    selected -> colors.onPrimaryAction
                    enabled -> colors.textSecondary
                    else -> colors.textSecondary.copy(alpha = 0.43f)
                  },
                animationSpec = tween(180),
                label = "pill_label_color",
              )

            Row(
              modifier =
                Modifier
                  .width(segmentWidthDp)
                  .height(40.dp)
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
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
              )
              if (selected) {
                Text(
                  text = count.toString(),
                  color = colors.onPrimaryAction.copy(alpha = 0.78f),
                  fontSize = 11.sp,
                  style = TextStyle(fontFeatureSettings = "tnum"),
                  maxLines = 1,
                )
              }
            }
          }
        }
      }
    }

    CalmChromeCircleButton(
      icon = DeckIcons.Search,
      contentDescription = "Search cards",
      onClick = {
        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        onOpenSearch()
      },
      sizeDp = 48.dp,
      iconSizeDp = 19.dp,
      elevationDp = 8.dp,
    )
  }
}

/**
 * Compact thumb-first inline Search tray anchored cleanly at the bottom of Stack, Grid, or List.
 * Includes only Type (Credit / Savings) & Network (Visa / Mastercard / RuPay / Amex) filter chips
 * above a live Search input bar and Close button.
 */
@Composable
internal fun InlineSearchBottomDock(
  allCards: List<CardItem>,
  query: String,
  selectedKind: CardKind?,
  selectedNetwork: CardNetwork?,
  onQueryChange: (String) -> Unit,
  onKindChange: (CardKind?) -> Unit,
  onNetworkChange: (CardNetwork?) -> Unit,
  onDismiss: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val haptics = LocalHapticFeedback.current
  val keyboardController = LocalSoftwareKeyboardController.current
  val colors = DeckPalette.colors
  val canvasColor = colors.background

  BackHandler(enabled = true) {
    keyboardController?.hide()
    onDismiss()
  }

  val availableNetworks =
    remember(allCards) {
      CardNetwork.entries.filter { net -> allCards.any { it.network == net } }
    }

  Column(
    modifier =
      modifier
        .fillMaxWidth()
        .background(
          Brush.verticalGradient(
            0.0f to canvasColor.copy(alpha = 0f),
            0.20f to canvasColor.copy(alpha = 0.92f),
            0.35f to canvasColor,
            1.0f to canvasColor,
          ),
        )
        .imePadding()
        .navigationBarsPadding()
        .padding(top = 18.dp, bottom = 14.dp),
    verticalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    // Single clean horizontal filter strip: Type (Credit / Savings) + Card Networks
    Row(
      modifier =
        Modifier
          .fillMaxWidth()
          .horizontalScroll(rememberScrollState())
          .padding(horizontal = 18.dp),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      SearchFilterChip(
        label = "Credit",
        selected = selectedKind == CardKind.CREDIT,
        onClick = {
          haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
          onKindChange(if (selectedKind == CardKind.CREDIT) null else CardKind.CREDIT)
        },
      )
      SearchFilterChip(
        label = "Savings",
        selected = selectedKind == CardKind.DEBIT,
        onClick = {
          haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
          onKindChange(if (selectedKind == CardKind.DEBIT) null else CardKind.DEBIT)
        },
      )
      if (availableNetworks.isNotEmpty()) {
        Box(
          modifier =
            Modifier
              .width(1.dp)
              .height(16.dp)
              .background(colors.hairline),
        )
        availableNetworks.forEach { net ->
          SearchFilterChip(
            label = net.label,
            selected = selectedNetwork == net,
            onClick = {
              haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
              onNetworkChange(if (selectedNetwork == net) null else net)
            },
          )
        }
      }
    }

    // Bottom Search input capsule + matching Close circle
    Row(
      modifier =
        Modifier
          .fillMaxWidth()
          .padding(horizontal = 18.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Row(
        modifier =
          Modifier
            .weight(1f)
            .height(48.dp)
            .shadow(10.dp, CircleShape, ambientColor = Color(0x18101624), spotColor = Color(0x240D1522))
            .clip(CircleShape)
            .liquidGlassCapsule(darkGlass = colors.isDark)
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Icon(
          imageVector = DeckIcons.Search,
          contentDescription = null,
          tint = colors.textMuted,
          modifier = Modifier.size(17.dp),
        )
        Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
          if (query.isEmpty()) {
            Text(
              text = "Search card, carrier, or last 4",
              fontSize = 14.sp,
              color = colors.textMuted,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
          BasicTextField(
            value = query,
            onValueChange = onQueryChange,
            singleLine = true,
            textStyle =
              TextStyle(
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                color = colors.textPrimary,
              ),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = { keyboardController?.hide() }),
            cursorBrush = SolidColor(colors.textPrimary),
            modifier = Modifier.fillMaxWidth(),
          )
        }
        if (query.isNotEmpty()) {
          Box(
            modifier =
              Modifier
                .size(22.dp)
                .clip(CircleShape)
                .background(colors.chipSurface)
                .clickable { onQueryChange("") },
            contentAlignment = Alignment.Center,
          ) {
            Icon(
              imageVector = DeckIcons.Close,
              contentDescription = "Clear search",
              tint = colors.textSecondary,
              modifier = Modifier.size(12.dp),
            )
          }
        }
      }

      CalmChromeCircleButton(
        icon = DeckIcons.Close,
        contentDescription = "Close search",
        onClick = {
          haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
          keyboardController?.hide()
          onDismiss()
        },
        sizeDp = 48.dp,
        iconSizeDp = 18.dp,
        elevationDp = 8.dp,
      )
    }
  }
}

@Composable
private fun SearchFilterChip(
  label: String,
  selected: Boolean,
  onClick: () -> Unit,
) {
  val colors = DeckPalette.colors
  val unselectedBg = if (colors.isDark) colors.raised else colors.surface.copy(alpha = 0.94f)
  val unselectedBorder = if (colors.isDark) colors.borderSubtle else Color.Black.copy(alpha = 0.08f)
  Box(
    modifier =
      Modifier
        .height(32.dp)
        .clip(CircleShape)
        .background(if (selected) colors.primaryAction else unselectedBg)
        .border(
          width = 1.dp,
          color = if (selected) colors.primaryAction else unselectedBorder,
          shape = CircleShape,
        )
        .clickable(onClick = onClick)
        .padding(horizontal = 12.dp),
    contentAlignment = Alignment.Center,
  ) {
    Text(
      text = label,
      fontSize = 12.sp,
      fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
      color = if (selected) colors.onPrimaryAction else colors.textSecondary,
      maxLines = 1,
    )
  }
}

/**
 * Compact 3-step interactive starter walkthrough card shown when sample cards are in the wallet,
 * guiding new users to explore cards, add their own (+), and remove samples anytime.
 */
@Composable
internal fun StarterSampleGuideBanner(
  sampleCount: Int,
  onRemoveSamples: () -> Unit,
  onDismiss: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val colors = DeckPalette.colors
  val haptics = LocalHapticFeedback.current
  Column(
    modifier =
      modifier
        .fillMaxWidth()
        .shadow(
          elevation = if (colors.isDark) 0.dp else 4.dp,
          shape = RoundedCornerShape(16.dp),
          ambientColor = Color(0x14000000),
        )
        .clip(RoundedCornerShape(16.dp))
        .background(colors.surface.copy(alpha = if (colors.isDark) 0.94f else 0.96f))
        .border(1.dp, colors.borderSubtle, RoundedCornerShape(16.dp))
        .padding(horizontal = 14.dp, vertical = 12.dp),
    verticalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Box(
          modifier =
            Modifier
              .size(8.dp)
              .clip(CircleShape)
              .background(colors.coral),
        )
        Text(
          text = if (sampleCount == 1) "1 sample card" else "$sampleCount sample cards",
          fontSize = 13.sp,
          fontWeight = FontWeight.SemiBold,
          color = colors.textPrimary,
        )
      }

      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        Box(
          modifier =
            Modifier
              .height(26.dp)
              .clip(CircleShape)
              .background(colors.coralTint)
              .border(1.dp, colors.coral.copy(alpha = 0.28f), CircleShape)
              .clickable {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onRemoveSamples()
              }
              .padding(horizontal = 10.dp),
          contentAlignment = Alignment.Center,
        ) {
          Text(
            text = "Remove samples",
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            color = colors.coral,
          )
        }
        Box(
          modifier =
            Modifier
              .size(26.dp)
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
            contentDescription = "Dismiss guide",
            tint = colors.textSecondary,
            modifier = Modifier.size(12.dp),
          )
        }
      }
    }

    Column(
      modifier = Modifier.fillMaxWidth(),
      verticalArrangement = Arrangement.spacedBy(5.dp),
    ) {
      StarterStepChip(
        step = "1",
        text = "Swipe & tap any card to flip or float",
        modifier = Modifier.fillMaxWidth(),
      )
      StarterStepChip(
        step = "2",
        text = "Tap + above to add your own cards",
        modifier = Modifier.fillMaxWidth(),
      )
      StarterStepChip(
        step = "3",
        text = "Flip → Edit → Trash deletes one card",
        modifier = Modifier.fillMaxWidth(),
      )
    }
  }
}

@Composable
private fun StarterStepChip(
  step: String,
  text: String,
  modifier: Modifier = Modifier,
) {
  val colors = DeckPalette.colors
  Row(
    modifier =
      modifier
        .clip(RoundedCornerShape(10.dp))
        .background(colors.raised)
        .padding(horizontal = 10.dp, vertical = 6.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    Box(
      modifier =
        Modifier
          .size(16.dp)
          .clip(CircleShape)
          .background(colors.chipSurface),
      contentAlignment = Alignment.Center,
    ) {
      Text(
        text = step,
        fontSize = 10.sp,
        fontWeight = FontWeight.SemiBold,
        color = colors.textPrimary,
      )
    }
    Text(
      text = text,
      fontSize = 12.sp,
      fontWeight = FontWeight.Medium,
      color = colors.textSecondary,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
    )
  }
}

internal fun compactBankLabel(issuer: String): String {
  val trimmed = issuer.trim()
  if (trimmed.isBlank()) return ""
  if (trimmed.equals("State Bank of India", ignoreCase = true)) return "SBI"
  return trimmed.removeSuffix(" Bank").trim()
}

internal fun filterWalletCards(
  cards: List<CardItem>,
  query: String,
  kind: CardKind?,
  network: CardNetwork?,
  bank: String? = null,
): List<CardItem> {
  val q = query.trim()
  return cards.filter { card ->
    val bankMatches =
      bank == null ||
        compactBankLabel(card.issuer).equals(bank, ignoreCase = true) ||
        card.issuer.contains(bank, ignoreCase = true) ||
        card.nickname.contains(bank, ignoreCase = true)
    val kindMatches = kind == null || card.kind == kind
    val networkMatches = network == null || card.network == network
    val queryMatches =
      q.isEmpty() ||
        card.nickname.contains(q, ignoreCase = true) ||
        card.issuer.contains(q, ignoreCase = true) ||
        card.network.label.contains(q, ignoreCase = true) ||
        card.kind.label.contains(q, ignoreCase = true) ||
        card.note.contains(q, ignoreCase = true) ||
        card.last4.contains(q) ||
        card.digitsOnly.contains(q)
    bankMatches && kindMatches && networkMatches && queryMatches
  }
}
