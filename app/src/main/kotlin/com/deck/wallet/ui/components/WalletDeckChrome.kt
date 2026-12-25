package com.deck.wallet.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.deck.wallet.R
import com.deck.wallet.model.CardItem
import com.deck.wallet.model.CardKind
import com.deck.wallet.model.CardNetwork
import com.deck.wallet.model.DeckFilter
import com.deck.wallet.ui.screens.CardListRowItem
import com.deck.wallet.ui.theme.DeckIcons
import com.deck.wallet.ui.theme.DeckPalette

/**
 * Unified 56dp WalletDeck top bar shared across Stack, Grid, List, and Search views:
 * H2 clean-sans WalletDeck wordmark on the left, Liquid Glass Add (+) and Cogwheel Settings on the right.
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
    Text(
      text = "WalletDeck",
      fontFamily = FontFamily.SansSerif,
      fontSize = 22.sp,
      fontWeight = FontWeight.SemiBold,
      letterSpacing = 0.4.sp,
      color = Color(0xFF101012),
    )

    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      LiquidGlassCircleButton(
        icon = DeckIcons.Plus,
        contentDescription = "Add card",
        onClick = {
          haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
          onAddCard()
        },
      )

      LiquidGlassCircleButton(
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
      )
    }
  }
}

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
          0.0f to Color.White.copy(alpha = 0.90f),
          0.48f to Color(0xFFEEF1F8).copy(alpha = 0.64f),
          1.0f to Color.White.copy(alpha = 0.82f),
        )
      },
    )
    .border(
      width = 1.25.dp,
      brush =
        if (darkGlass) {
          Brush.linearGradient(
            0.0f to Color.White.copy(alpha = 0.45f),
            0.38f to Color(0xFFAEC8FF).copy(alpha = 0.22f),
            0.72f to Color(0xFFFFC5B3).copy(alpha = 0.16f),
            1.0f to Color.White.copy(alpha = 0.30f),
          )
        } else {
          Brush.linearGradient(
            0.0f to Color.White.copy(alpha = 0.98f),
            0.32f to Color(0xFFD8E6FF).copy(alpha = 0.62f),
            0.68f to Color(0xFFFFDFD4).copy(alpha = 0.45f),
            1.0f to Color.White.copy(alpha = 0.90f),
          )
        },
      shape = CircleShape,
    )

@Composable
internal fun LiquidGlassPlusButton(
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  sizeDp: androidx.compose.ui.unit.Dp = 40.dp,
) {
  LiquidGlassCircleButton(
    icon = DeckIcons.Plus,
    contentDescription = "Add card",
    onClick = onClick,
    modifier = modifier,
    sizeDp = sizeDp,
  )
}

/**
 * Tactile circular Liquid Glass button with translucent depth, diagonal chromatic rim
 * refraction, and an upper meniscus specular reflection.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun LiquidGlassCircleButton(
  icon: ImageVector,
  contentDescription: String?,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  onLongClick: (() -> Unit)? = null,
  darkGlass: Boolean = false,
  sizeDp: androidx.compose.ui.unit.Dp = 40.dp,
  iconSizeDp: androidx.compose.ui.unit.Dp = 18.dp,
) {
  Box(
    modifier =
      modifier
        .size(sizeDp)
        .shadow(
          elevation = if (darkGlass) 8.dp else 5.dp,
          shape = CircleShape,
          ambientColor = Color(0x16101624),
          spotColor = Color(0x220D1522),
        )
        .clip(CircleShape)
        .liquidGlassCapsule(darkGlass = darkGlass)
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
    Canvas(modifier = Modifier.fillMaxSize()) {
      val w = size.width
      val h = size.height
      drawOval(
        brush =
          Brush.verticalGradient(
            0.0f to Color.White.copy(alpha = if (darkGlass) 0.26f else 0.85f),
            1.0f to Color.White.copy(alpha = 0.0f),
          ),
        topLeft = Offset(w * 0.16f, h * 0.07f),
        size = Size(w * 0.68f, h * 0.36f),
      )
      drawArc(
        brush =
          Brush.horizontalGradient(
            listOf(
              Color.Transparent,
              Color.White.copy(alpha = if (darkGlass) 0.24f else 0.72f),
              Color.Transparent,
            ),
          ),
        startAngle = 20f,
        sweepAngle = 140f,
        useCenter = false,
        topLeft = Offset(w * 0.08f, h * 0.08f),
        size = Size(w * 0.84f, h * 0.84f),
        style = Stroke(width = 1.3.dp.toPx()),
      )
    }
    Icon(
      imageVector = icon,
      contentDescription = contentDescription,
      tint = if (darkGlass) Color.White else Color(0xFF101012),
      modifier = Modifier.size(iconSizeDp),
    )
  }
}

/**
 * Floating bottom dock pairing the swipeable All / Credit / Savings filter capsule with
 * a thumb-reachable circular Search trigger.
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

      Box(
        modifier =
          Modifier
            .shadow(10.dp, CircleShape, ambientColor = Color(0x18101624), spotColor = Color(0x240D1522))
            .clip(CircleShape)
            .liquidGlassCapsule(darkGlass = false)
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
                  color = Color.White.copy(alpha = 0.78f),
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

    LiquidGlassCircleButton(
      icon = DeckIcons.Search,
      contentDescription = "Search cards",
      darkGlass = true,
      sizeDp = 48.dp,
      iconSizeDp = 19.dp,
      onClick = {
        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        onOpenSearch()
      },
    )
  }
}

/**
 * Full-screen thumb-first Quick Search mode filtering across banks, types, networks,
 * card names, notes, and last-4 digits without leaving local device memory.
 */
@Composable
internal fun WalletDeckQuickSearchOverlay(
  allCards: List<CardItem>,
  onAddCard: () -> Unit,
  onOpenSettings: () -> Unit,
  onSelectCard: (CardItem) -> Unit,
  onDismiss: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val haptics = LocalHapticFeedback.current
  val keyboardController = LocalSoftwareKeyboardController.current
  val canvasColor = DeckPalette.colors.background

  var query by remember { mutableStateOf("") }
  var selectedKind by remember { mutableStateOf<CardKind?>(null) }
  var selectedNetwork by remember { mutableStateOf<CardNetwork?>(null) }
  var selectedBank by remember { mutableStateOf<String?>(null) }

  BackHandler(enabled = true) {
    keyboardController?.hide()
    onDismiss()
  }

  val banks =
    remember(allCards) {
      allCards
        .map { compactBankLabel(it.issuer) }
        .filter { it.isNotBlank() }
        .distinct()
    }

  val availableNetworks =
    remember(allCards) {
      CardNetwork.entries.filter { net -> allCards.any { it.network == net } }
    }

  val filtered =
    remember(allCards, query, selectedKind, selectedNetwork, selectedBank) {
      filterWalletCards(
        cards = allCards,
        query = query,
        kind = selectedKind,
        network = selectedNetwork,
        bank = selectedBank,
      )
    }

  val hasActiveFilter =
    query.isNotBlank() || selectedKind != null || selectedNetwork != null || selectedBank != null

  Box(
    modifier =
      modifier
        .fillMaxSize()
        .background(canvasColor),
  ) {
    Column(modifier = Modifier.fillMaxSize()) {
      WalletDeckTopHeader(
        onAddCard = onAddCard,
        onOpenSettings = onOpenSettings,
      )

      Row(
        modifier =
          Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text =
            if (!hasActiveFilter) {
              "All ${filtered.size} ${if (filtered.size == 1) "card" else "cards"}"
            } else {
              "${filtered.size} ${if (filtered.size == 1) "match" else "matches"}"
            },
          fontSize = 13.sp,
          fontWeight = FontWeight.Medium,
          color = Color(0xFF6B6B72),
          style = TextStyle(fontFeatureSettings = "tnum"),
        )
        if (hasActiveFilter) {
          Text(
            text = "Reset",
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
            color = Color(0xFF101012),
            modifier =
              Modifier
                .clip(CircleShape)
                .clickable {
                  haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                  query = ""
                  selectedKind = null
                  selectedNetwork = null
                  selectedBank = null
                }
                .padding(horizontal = 6.dp, vertical = 2.dp),
          )
        }
      }

      if (filtered.isEmpty()) {
        Column(
          modifier =
            Modifier
              .fillMaxWidth()
              .weight(1f)
              .padding(horizontal = 24.dp),
          verticalArrangement = Arrangement.Center,
          horizontalAlignment = Alignment.CenterHorizontally,
        ) {
          Text(
            text = "No matching cards",
            fontSize = 16.sp,
            fontWeight = FontWeight.SemiBold,
            color = Color(0xFF141418),
          )
          Spacer(Modifier.height(6.dp))
          Text(
            text = "Try another bank, network, or card name",
            fontSize = 13.sp,
            color = Color(0xFF6B6B72),
          )
          Spacer(Modifier.height(14.dp))
          Box(
            modifier =
              Modifier
                .clip(CircleShape)
                .background(Color.White)
                .border(1.dp, Color.Black.copy(alpha = 0.08f), CircleShape)
                .clickable {
                  query = ""
                  selectedKind = null
                  selectedNetwork = null
                  selectedBank = null
                }
                .padding(horizontal = 16.dp, vertical = 9.dp),
          ) {
            Text(
              text = "Clear filters",
              fontSize = 13.sp,
              fontWeight = FontWeight.Medium,
              color = Color(0xFF101012),
            )
          }
          Spacer(Modifier.height(140.dp))
        }
      } else {
        LazyColumn(
          contentPadding =
            PaddingValues(
              start = 18.dp,
              end = 18.dp,
              top = 6.dp,
              bottom = 196.dp,
            ),
          verticalArrangement = Arrangement.spacedBy(10.dp),
          modifier =
            Modifier
              .fillMaxWidth()
              .weight(1f),
        ) {
          items(filtered, key = { it.id }) { card ->
            CardListRowItem(
              card = card,
              isHiddenDuringHero = false,
              onClick = {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                keyboardController?.hide()
                onSelectCard(card)
              },
            )
          }
        }
      }
    }

    // Bottom thumb-first Search Dock anchored above keyboard and navigation bar
    Column(
      modifier =
        Modifier
          .align(Alignment.BottomCenter)
          .fillMaxWidth()
          .background(
            Brush.verticalGradient(
              0.0f to canvasColor.copy(alpha = 0f),
              0.16f to canvasColor.copy(alpha = 0.96f),
              0.28f to canvasColor,
              1.0f to canvasColor,
            ),
          )
          .imePadding()
          .navigationBarsPadding()
          .padding(top = 18.dp, bottom = 14.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      // Row 1: Type & Network filter pills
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
            selectedKind = if (selectedKind == CardKind.CREDIT) null else CardKind.CREDIT
          },
        )
        SearchFilterChip(
          label = "Savings",
          selected = selectedKind == CardKind.DEBIT,
          onClick = {
            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            selectedKind = if (selectedKind == CardKind.DEBIT) null else CardKind.DEBIT
          },
        )
        if (availableNetworks.isNotEmpty()) {
          Box(
            modifier =
              Modifier
                .width(1.dp)
                .height(16.dp)
                .background(Color.Black.copy(alpha = 0.12f)),
          )
          availableNetworks.forEach { net ->
            SearchFilterChip(
              label = net.label,
              selected = selectedNetwork == net,
              onClick = {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                selectedNetwork = if (selectedNetwork == net) null else net
              },
            )
          }
        }
      }

      // Row 2: Bank quick pills derived dynamically from cards in the wallet
      if (banks.isNotEmpty()) {
        Row(
          modifier =
            Modifier
              .fillMaxWidth()
              .horizontalScroll(rememberScrollState())
              .padding(horizontal = 18.dp),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          banks.forEach { bank ->
            SearchFilterChip(
              label = bank,
              selected = selectedBank == bank,
              onClick = {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                selectedBank = if (selectedBank == bank) null else bank
              },
            )
          }
        }
      }

      // Row 3: Live bottom Search input + Close circle aligned cleanly with bottom dock
      Row(
        modifier =
          Modifier
            .fillMaxWidth()
            .padding(horizontal = 18.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Row(
          modifier =
            Modifier
              .weight(1f)
              .height(48.dp)
              .shadow(10.dp, CircleShape, ambientColor = Color(0x1A000000), spotColor = Color(0x28000000))
              .clip(CircleShape)
              .background(Color.White)
              .border(1.dp, Color(0xFF171718).copy(alpha = 0.18f), CircleShape)
              .padding(horizontal = 16.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Icon(
            imageVector = DeckIcons.Search,
            contentDescription = null,
            tint = Color(0xFF6B6B72),
            modifier = Modifier.size(17.dp),
          )
          Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
            if (query.isEmpty()) {
              Text(
                text = "Search bank, card, last 4, or tag",
                fontSize = 14.sp,
                color = Color(0xFF8A8A93),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
            BasicTextField(
              value = query,
              onValueChange = { query = it },
              singleLine = true,
              textStyle =
                TextStyle(
                  fontSize = 14.sp,
                  fontWeight = FontWeight.Medium,
                  color = Color(0xFF101012),
                ),
              keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
              keyboardActions = KeyboardActions(onSearch = { keyboardController?.hide() }),
              cursorBrush = SolidColor(Color(0xFF101012)),
              modifier = Modifier.fillMaxWidth(),
            )
          }
          if (query.isNotEmpty()) {
            Box(
              modifier =
                Modifier
                  .size(22.dp)
                  .clip(CircleShape)
                  .background(Color(0xFFF0F0F4))
                  .clickable { query = "" },
              contentAlignment = Alignment.Center,
            ) {
              Icon(
                imageVector = DeckIcons.Close,
                contentDescription = "Clear search",
                tint = Color(0xFF5A5A62),
                modifier = Modifier.size(12.dp),
              )
            }
          }
        }

        LiquidGlassCircleButton(
          icon = DeckIcons.Close,
          contentDescription = "Close search",
          darkGlass = true,
          sizeDp = 48.dp,
          iconSizeDp = 18.dp,
          onClick = {
            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            keyboardController?.hide()
            onDismiss()
          },
        )
      }
    }
  }
}

@Composable
private fun SearchFilterChip(
  label: String,
  selected: Boolean,
  onClick: () -> Unit,
) {
  Box(
    modifier =
      Modifier
        .height(32.dp)
        .clip(CircleShape)
        .background(if (selected) Color(0xFF171718) else Color.White.copy(alpha = 0.94f))
        .border(
          width = 1.dp,
          color = if (selected) Color(0xFF171718) else Color.Black.copy(alpha = 0.08f),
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
      color = if (selected) Color.White else Color(0xFF3E3E44),
      maxLines = 1,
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
  bank: String?,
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
