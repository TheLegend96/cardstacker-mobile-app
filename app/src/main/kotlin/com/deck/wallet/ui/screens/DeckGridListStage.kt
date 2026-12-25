package com.deck.wallet.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredHeight
import androidx.compose.foundation.layout.requiredWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.deck.wallet.R
import com.deck.wallet.model.CardItem
import com.deck.wallet.model.DeckFilter
import com.deck.wallet.model.DeckViewMode
import com.deck.wallet.ui.components.CardFrontFace
import com.deck.wallet.ui.components.FlippableCard
import com.deck.wallet.ui.components.WalletHardwareMetrics
import com.deck.wallet.ui.theme.DeckIcons
import com.deck.wallet.ui.theme.DeckPalette
import kotlin.math.roundToInt

/**
 * Clean Grid and List wallet layouts sharing Deck's flame header, brushed titanium bottom dock,
 * and centered `FlippableCard` inspector overlay so every card action works identically across all
 * three layout modes.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun CardCatalogStage(
  viewMode: DeckViewMode,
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
  onSelectCardAndFlip: (String) -> Unit,
  onToggleFlip: () -> Unit,
  onClearFlip: () -> Unit,
  onToggleReveal: () -> Unit,
  onCopyNumber: (CardItem) -> Unit,
  onEdit: (CardItem) -> Unit,
  onOpenBankAccount: (CardItem) -> Unit,
  onOpenSettings: () -> Unit,
  onFloatPip: (CardItem) -> Unit,
  onActiveCardBoundsChanged: (android.graphics.Rect) -> Unit,
  hiddenCardId: String? = null,
  modifier: Modifier = Modifier,
) {
  val haptics = LocalHapticFeedback.current
  val density = LocalDensity.current

  val canvasColor = DeckPalette.colors.background

  BoxWithConstraints(
    modifier =
      modifier
        .fillMaxSize()
        .background(canvasColor),
  ) {
    val viewportW = maxWidth.value
    val viewportH = maxHeight.value
    val navBarBottomDp =
      with(density) { WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding().toPx() / density.density }
    val dockGeometry =
      remember(viewportW, viewportH, navBarBottomDp) {
        WalletHardwareMetrics.compute(
          viewportW = viewportW,
          viewportH = viewportH,
          navBarBottomDp = navBarBottomDp,
          launchProgress = 1f,
        )
      }
    val dockClearanceDp = (viewportH - dockGeometry.dockWalletTopDp + 16f).coerceAtLeast(148f)

    Column(
      modifier =
        Modifier
          .fillMaxSize()
          .statusBarsPadding(),
    ) {
      // Sacred Deck flame mark header (tap or long-press opens Settings)
      Box(
        modifier =
          Modifier
            .fillMaxWidth()
            .padding(top = 14.dp, bottom = 12.dp),
        contentAlignment = Alignment.Center,
      ) {
        Image(
          painter = painterResource(id = R.drawable.deck_flame),
          contentDescription = "Deck (tap or long-press for settings)",
          contentScale = ContentScale.Fit,
          modifier =
            Modifier
              .height(48.dp)
              .combinedClickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {
                  haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                  onOpenSettings()
                },
                onLongClick = {
                  haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                  onOpenSettings()
                },
              ),
        )
      }

      AnimatedContent(
        targetState = Triple(viewMode, filter, cards.map { it.id }),
        transitionSpec = {
          fadeIn(tween(180, easing = FastOutSlowInEasing)) togetherWith
            fadeOut(tween(120, easing = FastOutSlowInEasing))
        },
        modifier = Modifier.weight(1f),
        label = "grid_list_switch",
      ) { (currentMode, _, _) ->
        val displayedCards =
          remember(cards, hiddenCardId) {
            if (hiddenCardId == null) cards else cards.filterNot { it.id == hiddenCardId }
          }

        if (currentMode == DeckViewMode.GRID) {
          LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            modifier = Modifier.fillMaxSize(),
            contentPadding =
              PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = 4.dp,
                bottom = dockClearanceDp.dp,
              ),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
          ) {
            items(displayedCards, key = { it.id }) { card ->
              CardGridTile(
                card = card,
                onClick = {
                  haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                  onSelectCardAndFlip(card.id)
                },
              )
            }
          }
        } else {
          LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding =
              PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = 4.dp,
                bottom = dockClearanceDp.dp,
              ),
            verticalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            items(displayedCards, key = { it.id }) { card ->
              CardListRowItem(
                card = card,
                onClick = {
                  haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                  onSelectCardAndFlip(card.id)
                },
              )
            }
          }
        }
      }
    }

    // Soft bottom fade gradient right above titanium wallet dock so cards don't hard-clip
    Box(
      modifier =
        Modifier
          .fillMaxWidth()
          .height(52.dp)
          .offset(y = (dockGeometry.dockWalletTopDp - 32f).dp)
          .zIndex(180f)
          .background(
            Brush.verticalGradient(
              colors = listOf(Color.Transparent, canvasColor.copy(alpha = 0.92f)),
            ),
          ),
    )

    // Docked Metallic Wallet Back + Front Pocket + Controls (identical hardware dock across modes)
    Box(
      modifier =
        Modifier
          .fillMaxWidth()
          .offset(y = dockGeometry.walletTopDp.dp)
          .zIndex(200f),
      contentAlignment = Alignment.TopCenter,
    ) {
      Image(
        painter = painterResource(id = R.drawable.deck_wallet_back),
        contentDescription = null,
        contentScale = ContentScale.FillBounds,
        modifier =
          Modifier
            .requiredWidth(dockGeometry.walletWidthDp.dp)
            .requiredHeight(dockGeometry.walletHeightDp.dp),
      )
    }

    Box(
      modifier =
        Modifier
          .fillMaxWidth()
          .offset(y = dockGeometry.walletTopDp.dp)
          .zIndex(900f),
      contentAlignment = Alignment.TopCenter,
    ) {
      Image(
        painter = painterResource(id = R.drawable.deck_wallet_front),
        contentDescription = null,
        contentScale = ContentScale.FillBounds,
        modifier =
          Modifier
            .requiredWidth(dockGeometry.walletWidthDp.dp)
            .requiredHeight(dockGeometry.walletHeightDp.dp),
      )
    }

    MetallicWalletDockControls(
      walletTopDp = dockGeometry.walletTopDp,
      walletHeightDp = dockGeometry.walletHeightDp,
      viewportHeightDp = viewportH,
      navBarBottomDp = navBarBottomDp,
      dockUiT = 1f,
      allCount = allCards.size,
      creditCount = creditCount,
      debitCount = debitCount,
      showFilters = showFilters,
      selectedFilter = filter,
      onSelectFilter = onSelectFilter,
      onAddCard = onAddCard,
    )

    // Focused Flippable Card Inspector Overlay when user taps any card in Grid or List
    AnimatedVisibility(
      visible = isFlipped && activeCard.id != hiddenCardId,
      enter = fadeIn(tween(180)),
      exit = fadeOut(tween(150)),
      modifier = Modifier.fillMaxSize().zIndex(1100f),
    ) {
      FocusedCardInspectorOverlay(
        card = activeCard,
        cardWidthDp = (viewportW - 36f).coerceIn(280f, 360f),
        isNumberRevealed = isNumberRevealed,
        copiedField = copiedField,
        onDismiss = onClearFlip,
        onToggleFlip = onToggleFlip,
        onToggleReveal = onToggleReveal,
        onCopyNumber = { onCopyNumber(activeCard) },
        onEdit = { onEdit(activeCard) },
        onOpenBankAccount = { onOpenBankAccount(activeCard) },
        onFloatPip = { onFloatPip(activeCard) },
        onActiveCardBoundsChanged = onActiveCardBoundsChanged,
      )
    }
  }
}

@Composable
private fun CardGridTile(
  card: CardItem,
  onClick: () -> Unit,
) {
  val subtitle =
    buildString {
      append("•••• ")
      append(card.last4)
      val secondary = card.note.trim().ifBlank { card.kind.label }
      if (secondary.isNotBlank()) {
        append(" · ")
        append(secondary)
      }
    }

  Column(
    modifier =
      Modifier
        .fillMaxWidth()
        .clickable(
          interactionSource = remember { MutableInteractionSource() },
          indication = null,
          onClick = onClick,
        ),
    verticalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    Box(
      modifier =
        Modifier
          .fillMaxWidth()
          .aspectRatio(5f / 3f)
          .shadow(
            elevation = 4.dp,
            shape = RoundedCornerShape(14.dp),
            ambientColor = Color(0x18101620),
            spotColor = Color(0x280D1522),
          )
          .clip(RoundedCornerShape(14.dp)),
    ) {
      ScaledCardFrontThumbnail(
        card = card,
        modifier = Modifier.fillMaxSize(),
      )
    }

    Column(
      modifier = Modifier.padding(horizontal = 2.dp),
      verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
      Text(
        text = card.nickname.ifBlank { card.issuer.ifBlank { card.network.label } },
        fontSize = 13.sp,
        fontWeight = FontWeight.SemiBold,
        color = Color(0xFF121215),
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
      Text(
        text = subtitle,
        fontSize = 11.sp,
        fontWeight = FontWeight.Normal,
        color = Color(0xFF6B6B72),
        style = TextStyle(fontFeatureSettings = "tnum"),
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}

@Composable
private fun CardListRowItem(
  card: CardItem,
  onClick: () -> Unit,
) {
  val metaLine =
    buildString {
      append("•••• ")
      append(card.last4)
      append(" · ")
      append(card.network.label)
      append(" ")
      append(card.kind.label)
    }
  val tertiaryLine =
    buildString {
      if (card.expiry.isNotBlank()) {
        append("Exp ")
        append(card.expiry)
      }
      val tag = card.note.trim()
      if (tag.isNotBlank()) {
        if (isNotEmpty()) append(" · ")
        append(tag)
      }
    }

  Row(
    modifier =
      Modifier
        .fillMaxWidth()
        .shadow(
          elevation = 2.dp,
          shape = RoundedCornerShape(16.dp),
          ambientColor = Color(0x0E000000),
          spotColor = Color(0x16000000),
        )
        .clip(RoundedCornerShape(16.dp))
        .background(Color.White)
        .border(1.dp, Color.Black.copy(alpha = 0.06f), RoundedCornerShape(16.dp))
        .clickable(onClick = onClick)
        .padding(10.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    // Card front thumbnail on the left
    Box(
      modifier =
        Modifier
          .width(88.dp)
          .aspectRatio(5f / 3f)
          .clip(RoundedCornerShape(9.dp))
          .border(0.5.dp, Color.Black.copy(alpha = 0.08f), RoundedCornerShape(9.dp)),
    ) {
      ScaledCardFrontThumbnail(
        card = card,
        modifier = Modifier.fillMaxSize(),
      )
    }

    // Card name & crisp tabular details on the right
    Column(
      modifier = Modifier.weight(1f),
      verticalArrangement = Arrangement.spacedBy(3.dp),
    ) {
      Text(
        text = card.nickname.ifBlank { card.issuer.ifBlank { card.network.label } },
        fontSize = 14.sp,
        fontWeight = FontWeight.SemiBold,
        color = Color(0xFF121215),
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
      Text(
        text = metaLine,
        fontSize = 12.sp,
        fontWeight = FontWeight.Normal,
        color = Color(0xFF5D5D64),
        style = TextStyle(fontFeatureSettings = "tnum"),
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
      if (tertiaryLine.isNotBlank()) {
        Text(
          text = tertiaryLine,
          fontSize = 11.sp,
          fontWeight = FontWeight.Normal,
          color = Color(0xFF8A8A92),
          style = TextStyle(fontFeatureSettings = "tnum"),
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
    }
  }
}

@Composable
private fun FocusedCardInspectorOverlay(
  card: CardItem,
  cardWidthDp: Float,
  isNumberRevealed: Boolean,
  copiedField: String?,
  onDismiss: () -> Unit,
  onToggleFlip: () -> Unit,
  onToggleReveal: () -> Unit,
  onCopyNumber: () -> Unit,
  onEdit: () -> Unit,
  onOpenBankAccount: () -> Unit,
  onFloatPip: () -> Unit,
  onActiveCardBoundsChanged: (android.graphics.Rect) -> Unit,
) {
  val haptics = LocalHapticFeedback.current
  val entryScale = remember(card.id) { Animatable(0.92f) }
  LaunchedEffect(card.id) {
    entryScale.animateTo(
      1f,
      animationSpec = spring(dampingRatio = 0.78f, stiffness = 420f),
    )
  }

  Box(
    modifier =
      Modifier
        .fillMaxSize()
        .background(Color(0xCC0B0C10))
        .clickable(
          interactionSource = remember { MutableInteractionSource() },
          indication = null,
          onClick = onDismiss,
        ),
    contentAlignment = Alignment.Center,
  ) {
    Column(
      modifier =
        Modifier
          .padding(horizontal = 18.dp)
          .clickable(
            interactionSource = remember { MutableInteractionSource() },
            indication = null,
            onClick = {},
          ),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
      Box(
        modifier = Modifier.width(cardWidthDp.dp),
        contentAlignment = Alignment.CenterEnd,
      ) {
        Box(
          modifier =
            Modifier
              .size(34.dp)
              .clip(CircleShape)
              .background(Color(0xFF23242A))
              .border(1.dp, Color.White.copy(alpha = 0.24f), CircleShape)
              .clickable { onDismiss() },
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = DeckIcons.Close,
            contentDescription = "Close card",
            tint = Color.White,
            modifier = Modifier.size(15.dp),
          )
        }
      }

      FlippableCard(
        card = card,
        isFlipped = true,
        numberRevealed = isNumberRevealed,
        copiedField = copiedField,
        onToggleFlip = {
          haptics.performHapticFeedback(HapticFeedbackType.LongPress)
          onToggleFlip()
        },
        onToggleReveal = onToggleReveal,
        onCopyNumber = onCopyNumber,
        onEdit = onEdit,
        onOpenBankAccount = onOpenBankAccount,
        modifier =
          Modifier
            .width(cardWidthDp.dp)
            .graphicsLayer {
              val s = entryScale.value
              scaleX = s
              scaleY = s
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

      Row(
        modifier =
          Modifier
            .shadow(6.dp, CircleShape, ambientColor = Color(0x1E000000), spotColor = Color(0x28000000))
            .clip(CircleShape)
            .background(Color.White.copy(alpha = 0.96f))
            .clickable {
              haptics.performHapticFeedback(HapticFeedbackType.LongPress)
              onFloatPip()
            }
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Icon(
          imageVector = DeckIcons.PipWindow,
          contentDescription = "Float over apps",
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
}

/**
 * Renders [CardFrontFace] at full virtual card dimensions (`336 x 201.6 dp`) and scales it
 * uniformly into compact Grid or List containers so typography, EMV chip, and network badges stay
 * razor-sharp without truncation or collisions.
 */
@Composable
private fun ScaledCardFrontThumbnail(
  card: CardItem,
  modifier: Modifier = Modifier,
) {
  val density = LocalDensity.current
  val virtualWidthPx = with(density) { 336.dp.roundToPx() }
  val virtualHeightPx = (virtualWidthPx * 3f / 5f).roundToInt()

  Layout(
    modifier = modifier,
    content = {
      CardFrontFace(
        card = card,
        receded = false,
        modifier = Modifier.fillMaxSize(),
      )
    },
  ) { measurables, constraints ->
    val targetWidthPx =
      if (constraints.hasBoundedWidth) constraints.maxWidth else virtualWidthPx
    val targetHeightPx = (targetWidthPx * 3f / 5f).roundToInt()
    val scale = targetWidthPx.toFloat() / virtualWidthPx.toFloat()
    val placeable =
      measurables.first().measure(Constraints.fixed(virtualWidthPx, virtualHeightPx))

    layout(targetWidthPx, targetHeightPx) {
      placeable.placeWithLayer(0, 0) {
        scaleX = scale
        scaleY = scale
        transformOrigin = TransformOrigin(0f, 0f)
      }
    }
  }
}
