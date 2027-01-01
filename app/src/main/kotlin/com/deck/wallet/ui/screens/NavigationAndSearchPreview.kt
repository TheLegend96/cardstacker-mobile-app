package com.deck.wallet.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.deck.wallet.R
import com.deck.wallet.model.AppSettings
import com.deck.wallet.model.CardFinish
import com.deck.wallet.model.CardItem
import com.deck.wallet.model.CardKind
import com.deck.wallet.model.CardNetwork
import com.deck.wallet.model.CardPattern
import com.deck.wallet.model.DeckFilter
import com.deck.wallet.model.DeckViewMode
import com.deck.wallet.model.DemoSampleDeck
import com.deck.wallet.model.EmvChipTone
import com.deck.wallet.model.ThemePreference
import com.deck.wallet.model.WalletRegion
import com.deck.wallet.ui.components.CardBackFace
import com.deck.wallet.ui.components.CardFrontFace
import com.deck.wallet.ui.components.EmvChip
import com.deck.wallet.ui.components.NetworkWordmark
import com.deck.wallet.ui.components.LiquidGlassPlusButton
import com.deck.wallet.ui.components.WalletDeckTopHeader
import com.deck.wallet.ui.theme.DarkSurfaceTone
import com.deck.wallet.ui.theme.DeckIcons
import com.deck.wallet.ui.theme.DeckPalette
import com.deck.wallet.ui.theme.DeckTheme
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt

/**
 * Shared 56dp header bar: compact emblem + WalletDeck wordmark on the left,
 * circular Add (+) and Cogwheel Settings buttons on the right across Stack, Grid, and List.
 */
@Composable
private fun PreviewUnifiedTopHeader(
  brandTitle: String = "WalletDeck",
  onAddCard: () -> Unit = {},
  onOpenSettings: () -> Unit = {},
  modifier: Modifier = Modifier,
) {
  Row(
    modifier =
      modifier
        .fillMaxWidth()
        .statusBarsPadding()
        .height(56.dp)
        .padding(horizontal = 18.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.SpaceBetween,
  ) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(9.dp),
    ) {
      Image(
        painter = painterResource(id = R.drawable.walletdeck_emblem),
        contentDescription = null,
        contentScale = ContentScale.Fit,
        modifier = Modifier.size(30.dp),
      )
      Text(
        text =
          buildAnnotatedString {
            withStyle(SpanStyle(fontWeight = FontWeight.Medium, color = Color(0xFF5A5A62))) {
              append("Wallet")
            }
            withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = Color(0xFF101012))) {
              append("Deck")
            }
          },
        fontSize = 19.sp,
        letterSpacing = (-0.3).sp,
      )
    }

    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Box(
        modifier =
          Modifier
            .size(38.dp)
            .shadow(4.dp, CircleShape, ambientColor = Color(0x14000000), spotColor = Color(0x1E000000))
            .clip(CircleShape)
            .background(Color.White.copy(alpha = 0.96f))
            .border(1.dp, Color.Black.copy(alpha = 0.08f), CircleShape)
            .clickable(onClick = onAddCard),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = DeckIcons.Plus,
          contentDescription = "Add card",
          tint = Color(0xFF101012),
          modifier = Modifier.size(17.dp),
        )
      }

      Box(
        modifier =
          Modifier
            .size(38.dp)
            .shadow(4.dp, CircleShape, ambientColor = Color(0x14000000), spotColor = Color(0x1E000000))
            .clip(CircleShape)
            .background(Color.White.copy(alpha = 0.96f))
            .border(1.dp, Color.Black.copy(alpha = 0.08f), CircleShape)
            .clickable(onClick = onOpenSettings),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = DeckIcons.SettingsCog,
          contentDescription = "Settings",
          tint = Color(0xFF101012),
          modifier = Modifier.size(18.dp),
        )
      }
    }
  }
}

/**
 * Floating bottom dock with segmented filter pill paired cleanly with the Search circle trigger.
 */
@Composable
private fun PreviewFilterAndSearchBottomDock(
  allCount: Int,
  creditCount: Int,
  debitCount: Int,
  selectedFilter: DeckFilter,
  onSelectFilter: (DeckFilter) -> Unit = {},
  onOpenSearch: () -> Unit = {},
  modifier: Modifier = Modifier,
) {
  val counts =
    mapOf(
      DeckFilter.ALL to allCount,
      DeckFilter.CREDIT to creditCount,
      DeckFilter.DEBIT to debitCount,
    )
  val segments = DeckFilter.entries

  Row(
    modifier =
      modifier
        .fillMaxWidth()
        .navigationBarsPadding()
        .padding(horizontal = 18.dp, vertical = 14.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
  ) {
    Box(
      modifier =
        Modifier
          .shadow(10.dp, CircleShape, ambientColor = Color(0x1A000000), spotColor = Color(0x28000000))
          .clip(CircleShape)
          .background(Color.White.copy(alpha = 0.96f))
          .border(1.dp, Color.Black.copy(alpha = 0.08f), CircleShape)
          .padding(4.dp),
    ) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        segments.forEach { item ->
          val selected = item == selectedFilter
          val count = counts[item] ?: 0
          Row(
            modifier =
              Modifier
                .width(76.dp)
                .height(40.dp)
                .clip(CircleShape)
                .background(if (selected) Color(0xFF171718) else Color.Transparent)
                .clickable { onSelectFilter(item) },
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally),
          ) {
            Text(
              text = item.label,
              color = if (selected) Color.White else Color(0xFF545455),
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

    Box(
      modifier =
        Modifier
          .size(48.dp)
          .shadow(10.dp, CircleShape, ambientColor = Color(0x1E000000), spotColor = Color(0x2E000000))
          .clip(CircleShape)
          .background(Color(0xFF171718))
          .clickable(onClick = onOpenSearch),
      contentAlignment = Alignment.Center,
    ) {
      Icon(
        imageVector = DeckIcons.Search,
        contentDescription = "Search cards",
        tint = Color.White,
        modifier = Modifier.size(19.dp),
      )
    }
  }
}

@Composable
private fun PreviewNavigationScaffold(
  viewMode: DeckViewMode,
  cards: List<CardItem>,
  filter: DeckFilter = DeckFilter.ALL,
  showSearchTrayOverStack: Boolean = false,
) {
  val creditCount = cards.count { it.kind == CardKind.CREDIT }
  val debitCount = cards.count { it.kind == CardKind.DEBIT }
  val canvasColor = DeckPalette.colors.background

  Box(
    modifier =
      Modifier
        .fillMaxSize()
        .background(canvasColor),
  ) {
    if (viewMode == DeckViewMode.STACK) {
      // Exact early CardStackStage layout: widens upward from slightly below vertical middle
      // into the thumb zone while showing readable cards across the entire stack.
      PreviewClassicDeckStack(
        cards = cards,
        modifier = Modifier.fillMaxSize(),
      )
      PreviewUnifiedTopHeader(
        modifier = Modifier.align(Alignment.TopCenter).zIndex(920f),
      )
    } else {
      Column(modifier = Modifier.fillMaxSize()) {
        PreviewUnifiedTopHeader()

        when (viewMode) {
          DeckViewMode.GRID -> {
            LazyVerticalGrid(
              columns = GridCells.Fixed(2),
              contentPadding =
                PaddingValues(
                  start = 18.dp,
                  end = 18.dp,
                  top = 8.dp,
                  bottom = 96.dp,
                ),
              horizontalArrangement = Arrangement.spacedBy(12.dp),
              verticalArrangement = Arrangement.spacedBy(16.dp),
              modifier =
                Modifier
                  .fillMaxWidth()
                  .weight(1f),
            ) {
              items(cards, key = { it.id }) { card ->
                PreviewGridTile(card = card)
              }
            }
          }
          DeckViewMode.LIST -> {
            LazyColumn(
              contentPadding =
                PaddingValues(
                  start = 18.dp,
                  end = 18.dp,
                  top = 8.dp,
                  bottom = 96.dp,
                ),
              verticalArrangement = Arrangement.spacedBy(10.dp),
              modifier =
                Modifier
                  .fillMaxWidth()
                  .weight(1f),
            ) {
              items(cards, key = { it.id }) { card ->
                PreviewSearchListRow(card = card)
              }
            }
          }
          DeckViewMode.STACK -> Unit
        }
      }
    }

    if (showSearchTrayOverStack) {
      PreviewBottomSearchDockOverlay(
        allCards = cards,
        query = "",
        selectedKind = null,
        selectedNetwork = null,
        selectedBank = null,
        canvasColor = canvasColor,
        modifier = Modifier.align(Alignment.BottomCenter).zIndex(960f),
      )
    } else {
      PreviewFilterAndSearchBottomDock(
        allCount = cards.size,
        creditCount = creditCount,
        debitCount = debitCount,
        selectedFilter = filter,
        modifier = Modifier.align(Alignment.BottomCenter).zIndex(960f),
      )
    }
  }
}

@Composable
private fun PreviewClassicDeckStack(
  cards: List<CardItem>,
  modifier: Modifier = Modifier,
) {
  BoxWithConstraints(
    modifier = modifier.fillMaxSize(),
    contentAlignment = Alignment.TopCenter,
  ) {
    val viewportW = maxWidth.value
    val viewportH = maxHeight.value
    val topSafeBottomDp = 82f
    val bottomDockReserveDp = 94f
    val available = max(160f, viewportH - topSafeBottomDp - bottomDockReserveDp)
    val cardWidthDp = min(440f, min(viewportW * 0.87f, available / 1.24f))
    val cardHeightDp = cardWidthDp * 3f / 5f
    val ratio = cardWidthDp / 440f
    val maxSpreadDp = max(76f, available - cardHeightDp - 8f)
    val stackHeightForLayout = cardHeightDp + min(maxSpreadDp, max(120f, cardHeightDp * 1.14f))

    val origin =
      (topSafeBottomDp + (available - stackHeightForLayout) * 0.48f)
        .coerceAtLeast(topSafeBottomDp)
    val frontTopTarget = origin + (stackHeightForLayout - cardHeightDp)
    val frontBaseY = (frontTopTarget - origin) / ratio
    val maxBackDepth = (cards.size - 1).toFloat().coerceAtLeast(1f)
    val perspectiveDecay = 0.76f
    val decayDenom = (1f - perspectiveDecay.pow(maxBackDepth)).coerceAtLeast(0.001f)

    // Render from farthest back (depth = size - 1) forward to frontmost (depth = 0)
    for (depthInt in (cards.size - 1) downTo 0) {
      val card = cards[cards.size - 1 - depthInt]
      val depth = depthInt.toFloat()
      val norm = (1f - perspectiveDecay.pow(depth)) / decayDenom
      val yDp = frontBaseY * (1f - norm) * ratio
      val absYDp = origin + yDp
      val scale = 0.52f + 0.48f * 0.86f.pow(depth)
      val cardZ = (820f - depth * 35f).coerceIn(300f, 880f)
      val shadowDp = (8f - depth * 1.1f).coerceIn(1.5f, 8f).dp

      Box(
        modifier =
          Modifier
            .offset(y = absYDp.dp)
            .width(cardWidthDp.dp)
            .aspectRatio(5f / 3f)
            .zIndex(cardZ)
            .graphicsLayer {
              scaleX = scale
              scaleY = scale
              transformOrigin = TransformOrigin(0.5f, 0f)
            }
            .shadow(
              elevation = shadowDp,
              shape = RoundedCornerShape(16.dp),
              ambientColor = Color(0x18101620),
              spotColor = Color(0x320D1522),
            )
            .clip(RoundedCornerShape(16.dp)),
      ) {
        CardFrontFace(
          card = card,
          receded = false,
          modifier = Modifier.fillMaxSize(),
        )
      }
    }
  }
}

@Composable
private fun PreviewGridTile(card: CardItem) {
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
    modifier = Modifier.fillMaxWidth(),
    verticalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    Box(
      modifier =
        Modifier
          .fillMaxWidth()
          .aspectRatio(5f / 3f)
          .shadow(4.dp, RoundedCornerShape(14.dp), ambientColor = Color(0x18101620), spotColor = Color(0x280D1522))
          .clip(RoundedCornerShape(14.dp)),
    ) {
      PreviewScaledThumbnail(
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
private fun PreviewSearchListRow(card: CardItem) {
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
      if (card.issuer.isNotBlank()) append(card.issuer)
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
        .shadow(2.dp, RoundedCornerShape(16.dp), ambientColor = Color(0x0E000000), spotColor = Color(0x16000000))
        .clip(RoundedCornerShape(16.dp))
        .background(Color.White)
        .border(1.dp, Color.Black.copy(alpha = 0.06f), RoundedCornerShape(16.dp))
        .padding(10.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    Box(
      modifier =
        Modifier
          .width(88.dp)
          .aspectRatio(5f / 3f)
          .clip(RoundedCornerShape(9.dp))
          .border(0.5.dp, Color.Black.copy(alpha = 0.08f), RoundedCornerShape(9.dp)),
    ) {
      PreviewScaledThumbnail(
        card = card,
        modifier = Modifier.fillMaxSize(),
      )
    }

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
        color = Color(0xFF5D5D64),
        style = TextStyle(fontFeatureSettings = "tnum"),
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
      if (tertiaryLine.isNotBlank()) {
        Text(
          text = tertiaryLine,
          fontSize = 11.sp,
          color = Color(0xFF8A8A92),
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
    }
  }
}

@Composable
private fun PreviewScaledThumbnail(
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
    val targetWidthPx = if (constraints.hasBoundedWidth) constraints.maxWidth else virtualWidthPx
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

@Composable
private fun PreviewBottomSearchDockOverlay(
  allCards: List<CardItem>,
  query: String,
  selectedKind: CardKind?,
  selectedNetwork: CardNetwork?,
  selectedBank: String?,
  canvasColor: Color,
  modifier: Modifier = Modifier,
) {
  val banks =
    allCards
      .map { it.issuer.trim().replace(" Bank", "").replace("State of India", "SBI") }
      .filter { it.isNotBlank() }
      .distinct()

  Column(
    modifier =
      modifier
        .fillMaxWidth()
        .background(
          Brush.verticalGradient(
            0.0f to canvasColor.copy(alpha = 0f),
            0.16f to canvasColor.copy(alpha = 0.96f),
            0.28f to canvasColor,
            1.0f to canvasColor,
          ),
        )
        .navigationBarsPadding()
        .padding(top = 18.dp, bottom = 14.dp),
    verticalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    Row(
      modifier =
        Modifier
          .fillMaxWidth()
          .horizontalScroll(rememberScrollState())
          .padding(horizontal = 18.dp),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      SearchFilterChip(label = "Credit", selected = selectedKind == CardKind.CREDIT)
      SearchFilterChip(label = "Savings", selected = selectedKind == CardKind.DEBIT)
      Box(
        modifier =
          Modifier
            .width(1.dp)
            .height(16.dp)
            .background(Color.Black.copy(alpha = 0.12f)),
      )
      CardNetwork.entries.forEach { net ->
        SearchFilterChip(label = net.label, selected = selectedNetwork == net)
      }
    }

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
        SearchFilterChip(label = bank, selected = selectedBank == bank)
      }
    }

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
            onValueChange = {},
            singleLine = true,
            textStyle =
              TextStyle(
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                color = Color(0xFF101012),
              ),
            cursorBrush = SolidColor(Color(0xFF101012)),
            modifier = Modifier.fillMaxWidth(),
          )
        }
      }

      Box(
        modifier =
          Modifier
            .size(48.dp)
            .shadow(10.dp, CircleShape, ambientColor = Color(0x1E000000), spotColor = Color(0x2E000000))
            .clip(CircleShape)
            .background(Color(0xFF171718)),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = DeckIcons.Close,
          contentDescription = "Close search",
          tint = Color.White,
          modifier = Modifier.size(18.dp),
        )
      }
    }
  }
}

@Composable
private fun PreviewQuickSearchMode(
  allCards: List<CardItem>,
  query: String,
  selectedKind: CardKind?,
  selectedNetwork: CardNetwork?,
  selectedBank: String?,
) {
  val canvasColor = DeckPalette.colors.background

  val filtered =
    allCards.filter { card ->
      val bankMatches =
        selectedBank == null ||
          card.issuer.contains(selectedBank, ignoreCase = true) ||
          (selectedBank == "SBI" && card.issuer.contains("State Bank", ignoreCase = true)) ||
          card.nickname.contains(selectedBank, ignoreCase = true)
      val kindMatches = selectedKind == null || card.kind == selectedKind
      val networkMatches = selectedNetwork == null || card.network == selectedNetwork
      val q = query.trim()
      val queryMatches =
        q.isEmpty() ||
          card.nickname.contains(q, ignoreCase = true) ||
          card.issuer.contains(q, ignoreCase = true) ||
          card.network.label.contains(q, ignoreCase = true) ||
          card.kind.label.contains(q, ignoreCase = true) ||
          card.note.contains(q, ignoreCase = true) ||
          card.last4.contains(q)
      bankMatches && kindMatches && networkMatches && queryMatches
    }

  Box(
    modifier =
      Modifier
        .fillMaxSize()
        .background(canvasColor),
  ) {
    Column(modifier = Modifier.fillMaxSize()) {
      PreviewUnifiedTopHeader()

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
            if (filtered.size == allCards.size && query.isBlank() && selectedKind == null && selectedNetwork == null && selectedBank == null) {
              "All ${filtered.size} cards"
            } else {
              "${filtered.size} ${if (filtered.size == 1) "match" else "matches"}"
            },
          fontSize = 13.sp,
          fontWeight = FontWeight.Medium,
          color = Color(0xFF6B6B72),
          style = TextStyle(fontFeatureSettings = "tnum"),
        )
        if (selectedKind != null || selectedNetwork != null || selectedBank != null || query.isNotBlank()) {
          Text(
            text = "Reset",
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
            color = Color(0xFF101012),
          )
        }
      }

      LazyColumn(
        contentPadding =
          PaddingValues(
            start = 18.dp,
            end = 18.dp,
            top = 6.dp,
            bottom = 176.dp,
          ),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier =
          Modifier
            .fillMaxWidth()
            .weight(1f),
      ) {
        items(filtered, key = { it.id }) { card ->
          PreviewSearchListRow(card = card)
        }
      }
    }

    PreviewBottomSearchDockOverlay(
      allCards = allCards,
      query = query,
      selectedKind = selectedKind,
      selectedNetwork = selectedNetwork,
      selectedBank = selectedBank,
      canvasColor = canvasColor,
      modifier = Modifier.align(Alignment.BottomCenter),
    )
  }
}

@Composable
private fun SearchFilterChip(
  label: String,
  selected: Boolean,
  onClick: () -> Unit = {},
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

private val navPreviewCards = DeckPreviewFixtures.sampleDeck()

@Preview(name = "27. Stack — Classic Off-Center Fan + WalletDeck Header", showBackground = true, widthDp = 390, heightDp = 844)
@Composable
fun StackMiddleHalfPreview() {
  DeckTheme(preference = ThemePreference.LIGHT) {
    PreviewNavigationScaffold(
      viewMode = DeckViewMode.STACK,
      cards = navPreviewCards,
      showSearchTrayOverStack = false,
    )
  }
}

@Preview(name = "28. Stack — Search Floating Below Stack", showBackground = true, widthDp = 390, heightDp = 844)
@Composable
fun StackWithSearchFloatingPreview() {
  DeckTheme(preference = ThemePreference.LIGHT) {
    PreviewNavigationScaffold(
      viewMode = DeckViewMode.STACK,
      cards = navPreviewCards,
      showSearchTrayOverStack = true,
    )
  }
}

@Preview(name = "29. Grid — Cogwheel & Bottom Search", showBackground = true, widthDp = 390, heightDp = 844)
@Composable
fun GridUnifiedHeaderPreview() {
  DeckTheme(preference = ThemePreference.LIGHT) {
    PreviewNavigationScaffold(
      viewMode = DeckViewMode.GRID,
      cards = navPreviewCards,
    )
  }
}

@Preview(name = "30. WalletDeck Orange Multi-Card Logo Variations", showBackground = true, widthDp = 420, heightDp = 220)
@Composable
fun WalletDeckOrangeLogoConceptsPreview() {
  DeckTheme(preference = ThemePreference.LIGHT) {
    Row(
      modifier =
        Modifier
          .fillMaxSize()
          .background(Color(0xFFF3F3F6))
          .padding(horizontal = 16.dp, vertical = 20.dp),
      horizontalArrangement = Arrangement.spacedBy(14.dp, Alignment.CenterHorizontally),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      OrangeLogoBadgeTile(variant = 1, label = "3A · Wide Sleeve")
      OrangeLogoBadgeTile(variant = 2, label = "3B · Stepped Lip")
      OrangeLogoBadgeTile(variant = 3, label = "3C · Dual Pocket")
    }
  }
}

@Composable
private fun OrangeLogoBadgeTile(
  variant: Int,
  label: String,
) {
  Column(
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    Box(
      modifier =
        Modifier
          .size(116.dp)
          .shadow(8.dp, RoundedCornerShape(28.dp), ambientColor = Color(0x14000000), spotColor = Color(0x22000000))
          .clip(RoundedCornerShape(28.dp))
          .background(
            Brush.verticalGradient(
              listOf(Color(0xFFFFFFFF), Color(0xFFF4F5F8)),
            ),
          )
          .border(1.5.dp, Color(0xFFE7E8ED), RoundedCornerShape(28.dp)),
      contentAlignment = Alignment.Center,
    ) {
      Canvas(modifier = Modifier.size(92.dp)) {
        val w = size.width
        val h = size.height

        // Soft warm coral drop shadow beneath the wide wallet body
        val bodyLeft = w * 0.06f
        val bodyW = w * 0.88f
        val bodyTop = h * 0.34f
        val bodyH = h * 0.56f
        val cr = CornerRadius(w * 0.11f, w * 0.11f)

        drawRoundRect(
          color = Color(0x30FF4E2A),
          topLeft = Offset(bodyLeft + w * 0.01f, bodyTop + h * 0.06f),
          size = Size(bodyW - w * 0.02f, bodyH),
          cornerRadius = cr,
        )

        // Back coral sleeve lip
        drawRoundRect(
          brush =
            Brush.verticalGradient(
              listOf(Color(0xFFFF6D48), Color(0xFFDF3E1B)),
            ),
          topLeft = Offset(bodyLeft, bodyTop - h * 0.08f),
          size = Size(bodyW, bodyH + h * 0.04f),
          cornerRadius = cr,
        )

        // Three staggered stacked card tops signaling multiple cards in a wallet
        val cardLeft = bodyLeft + w * 0.06f
        val cardW = bodyW - w * 0.12f
        val cardR = CornerRadius(w * 0.06f, w * 0.06f)

        // Card 3 (back - deep slate navy)
        drawRoundRect(
          brush = Brush.verticalGradient(listOf(Color(0xFF334155), Color(0xFF1E293B))),
          topLeft = Offset(cardLeft + w * 0.04f, h * 0.10f),
          size = Size(cardW - w * 0.08f, h * 0.38f),
          cornerRadius = cardR,
        )
        // Card 2 (middle - brushed warm champagne)
        drawRoundRect(
          brush = Brush.verticalGradient(listOf(Color(0xFFF3DEC0), Color(0xFFD9BC95))),
          topLeft = Offset(cardLeft + w * 0.02f, h * 0.17f),
          size = Size(cardW - w * 0.04f, h * 0.38f),
          cornerRadius = cardR,
        )
        // Card 1 (front - crisp pearl ivory with metallic gold EMV chip hint)
        drawRoundRect(
          brush = Brush.verticalGradient(listOf(Color(0xFFFFFFFF), Color(0xFFF2EFE9))),
          topLeft = Offset(cardLeft, h * 0.24f),
          size = Size(cardW, h * 0.38f),
          cornerRadius = cardR,
        )
        drawRoundRect(
          brush = Brush.linearGradient(listOf(Color(0xFFE7BD64), Color(0xFFC5912E))),
          topLeft = Offset(cardLeft + w * 0.07f, h * 0.285f),
          size = Size(w * 0.12f, h * 0.085f),
          cornerRadius = CornerRadius(w * 0.02f, w * 0.02f),
        )

        val frontPocketBrush =
          Brush.verticalGradient(
            listOf(Color(0xFFFF6842), Color(0xFFF44D27), Color(0xFFD93815)),
          )

        when (variant) {
          1 -> {
            // 3A: Wide horizontal card-wallet pocket with sculpted curved thumb notch + subtle stitch inset
            val p =
              Path().apply {
                val r = w * 0.10f
                val notchW = w * 0.24f
                val notchD = h * 0.10f
                val midX = w * 0.5f
                moveTo(bodyLeft, bodyTop + r)
                quadraticTo(bodyLeft, bodyTop, bodyLeft + r, bodyTop)
                lineTo(midX - notchW * 0.5f - w * 0.04f, bodyTop)
                cubicTo(
                  midX - notchW * 0.35f,
                  bodyTop,
                  midX - notchW * 0.32f,
                  bodyTop + notchD,
                  midX,
                  bodyTop + notchD,
                )
                cubicTo(
                  midX + notchW * 0.32f,
                  bodyTop + notchD,
                  midX + notchW * 0.35f,
                  bodyTop,
                  midX + notchW * 0.5f + w * 0.04f,
                  bodyTop,
                )
                lineTo(bodyLeft + bodyW - r, bodyTop)
                quadraticTo(bodyLeft + bodyW, bodyTop, bodyLeft + bodyW, bodyTop + r)
                lineTo(bodyLeft + bodyW, bodyTop + bodyH - r)
                quadraticTo(bodyLeft + bodyW, bodyTop + bodyH, bodyLeft + bodyW - r, bodyTop + bodyH)
                lineTo(bodyLeft + r, bodyTop + bodyH)
                quadraticTo(bodyLeft, bodyTop + bodyH, bodyLeft, bodyTop + bodyH - r)
                close()
              }
            drawPath(path = p, brush = frontPocketBrush)
            drawRoundRect(
              color = Color.White.copy(alpha = 0.24f),
              topLeft = Offset(bodyLeft + w * 0.035f, bodyTop + bodyH * 0.80f),
              size = Size(bodyW - w * 0.07f, 1.dp.toPx()),
              cornerRadius = CornerRadius(1f, 1f),
            )
          }
          2 -> {
            // 3B: Stepped left shoulder lip (honoring folder-tab geometry) + right card peek
            val p =
              Path().apply {
                val r = w * 0.10f
                val stepX = w * 0.44f
                val dropY = h * 0.09f
                moveTo(bodyLeft, bodyTop + r)
                quadraticTo(bodyLeft, bodyTop, bodyLeft + r, bodyTop)
                lineTo(stepX, bodyTop)
                cubicTo(
                  stepX + w * 0.08f,
                  bodyTop,
                  stepX + w * 0.08f,
                  bodyTop + dropY,
                  stepX + w * 0.16f,
                  bodyTop + dropY,
                )
                lineTo(bodyLeft + bodyW - r, bodyTop + dropY)
                quadraticTo(bodyLeft + bodyW, bodyTop + dropY, bodyLeft + bodyW, bodyTop + dropY + r)
                lineTo(bodyLeft + bodyW, bodyTop + bodyH - r)
                quadraticTo(bodyLeft + bodyW, bodyTop + bodyH, bodyLeft + bodyW - r, bodyTop + bodyH)
                lineTo(bodyLeft + r, bodyTop + bodyH)
                quadraticTo(bodyLeft, bodyTop + bodyH, bodyLeft, bodyTop + bodyH - r)
                close()
              }
            drawPath(path = p, brush = frontPocketBrush)
            drawLine(
              color = Color.White.copy(alpha = 0.28f),
              start = Offset(bodyLeft + w * 0.06f, bodyTop + bodyH - h * 0.07f),
              end = Offset(bodyLeft + bodyW - w * 0.06f, bodyTop + bodyH - h * 0.07f),
              strokeWidth = 1.2.dp.toPx(),
              cap = StrokeCap.Round,
              pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f), 0f),
            )
          }
          else -> {
            // 3C: Tiered Dual-Pocket leather wallet with diagonal front card-slot cut
            drawRoundRect(
              brush = Brush.verticalGradient(listOf(Color(0xFFFF7A52), Color(0xFFEF5029))),
              topLeft = Offset(bodyLeft, bodyTop),
              size = Size(bodyW, bodyH),
              cornerRadius = cr,
            )
            val frontTier =
              Path().apply {
                val r = w * 0.10f
                val tierTop = bodyTop + bodyH * 0.26f
                moveTo(bodyLeft, tierTop)
                cubicTo(
                  bodyLeft + bodyW * 0.35f,
                  tierTop,
                  bodyLeft + bodyW * 0.55f,
                  bodyTop + bodyH * 0.44f,
                  bodyLeft + bodyW,
                  bodyTop + bodyH * 0.22f,
                )
                lineTo(bodyLeft + bodyW, bodyTop + bodyH - r)
                quadraticTo(bodyLeft + bodyW, bodyTop + bodyH, bodyLeft + bodyW - r, bodyTop + bodyH)
                lineTo(bodyLeft + r, bodyTop + bodyH)
                quadraticTo(bodyLeft, bodyTop + bodyH, bodyLeft, bodyTop + bodyH - r)
                close()
              }
            drawPath(path = frontTier, brush = frontPocketBrush)
            drawPath(
              path = frontTier,
              color = Color.White.copy(alpha = 0.22f),
              style = Stroke(width = 1.dp.toPx()),
            )
          }
        }
      }
    }

        Text(
          text = label,
          fontSize = 11.sp,
          fontWeight = FontWeight.Medium,
          color = Color(0xFF5A5A62),
        )
      }
    }

@Preview(name = "31. WalletDeck Brand Sheet — Hybrid 3A+3C & Wordmarks", showBackground = true, widthDp = 400, heightDp = 620)
@Composable
fun WalletDeckBrandAndWordmarkPreview() {
  DeckTheme(preference = ThemePreference.LIGHT) {
    Column(
      modifier =
        Modifier
          .fillMaxSize()
          .background(Color(0xFFEAEAEF))
          .padding(20.dp),
      verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
      // Hero Hybrid 3A + 3C Dual-Pocket Coral Wallet Icon
      Row(
        modifier =
          Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(Color.White)
            .border(1.dp, Color.Black.copy(alpha = 0.06f), RoundedCornerShape(22.dp))
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
      ) {
        HybridDualPocketWalletIcon(sizeDp = 96.dp)
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
          Text(
            text = "Hybrid 3A + 3C Mark",
            fontSize = 15.sp,
            fontWeight = FontWeight.SemiBold,
            color = Color(0xFF101012),
          )
          Text(
            text = "Wide sleeve + curved thumb notch + tiered dual pocket with Cobalt, Gold, and Ceramic EMV card stack",
            fontSize = 12.sp,
            color = Color(0xFF5A5A62),
            lineHeight = 16.sp,
          )
        }
      }

      // Wordmark Explorations
      Column(
        modifier =
          Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(Color.White)
            .border(1.dp, Color.Black.copy(alpha = 0.06f), RoundedCornerShape(22.dp))
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
      ) {
        Text(
          text = "Wordmark lockups",
          fontSize = 12.sp,
          fontWeight = FontWeight.Medium,
          color = Color(0xFF6B6B72),
        )

        // W1: Dual-weight split
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            HybridDualPocketWalletIcon(sizeDp = 32.dp)
            Text(
              text =
                buildAnnotatedString {
                  withStyle(SpanStyle(fontWeight = FontWeight.Normal, color = Color(0xFF5A5A62))) {
                    append("Wallet")
                  }
                  withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = Color(0xFF101012))) {
                    append("Deck")
                  }
                },
              fontSize = 20.sp,
              letterSpacing = (-0.3).sp,
            )
          }
          Text(text = "W1 · Weight Split", fontSize = 11.sp, color = Color(0xFF8A8A93))
        }

        Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(Color.Black.copy(alpha = 0.06f)))

        // W2: Tight Sans + Coral Signal Dot
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            HybridDualPocketWalletIcon(sizeDp = 32.dp)
            Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
              Text(
                text = "WalletDeck",
                fontSize = 20.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = (-0.4).sp,
                color = Color(0xFF101012),
              )
              Box(
                modifier =
                  Modifier
                    .padding(bottom = 5.dp)
                    .size(5.dp)
                    .clip(CircleShape)
                    .background(Color(0xFFF44D27)),
              )
            }
          }
          Text(text = "W2 · Tight + Ember Dot", fontSize = 11.sp, color = Color(0xFF8A8A93))
        }

        Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(Color.Black.copy(alpha = 0.06f)))

        // W3: Clean Geometric Lockup
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            HybridDualPocketWalletIcon(sizeDp = 32.dp)
            Text(
              text = "WalletDeck",
              fontSize = 20.sp,
              fontWeight = FontWeight.Bold,
              letterSpacing = (-0.35).sp,
              color = Color(0xFF101012),
            )
          }
          Text(text = "W3 · Clean Bold", fontSize = 11.sp, color = Color(0xFF8A8A93))
        }
      }

      // Color Palette Strip
      Column(
        modifier =
          Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(Color.White)
            .border(1.dp, Color.Black.copy(alpha = 0.06f), RoundedCornerShape(22.dp))
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Text(
          text = "Brand palette tokens",
          fontSize = 12.sp,
          fontWeight = FontWeight.Medium,
          color = Color(0xFF6B6B72),
        )
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          listOf(
            Pair(Color(0xFFF44D27), "Coral"),
            Pair(Color(0xFF2563EB), "Cobalt"),
            Pair(Color(0xFFF59E0B), "Amber"),
            Pair(Color(0xFF171718), "Ink"),
            Pair(Color(0xFFEAEAEF), "Canvas"),
          ).forEach { (swatch, name) ->
            Column(
              modifier = Modifier.weight(1f),
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              Box(
                modifier =
                  Modifier
                    .fillMaxWidth()
                    .height(34.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(swatch)
                    .border(1.dp, Color.Black.copy(alpha = 0.08f), RoundedCornerShape(10.dp)),
              )
              Text(text = name, fontSize = 11.sp, color = Color(0xFF5A5A62))
            }
          }
        }
      }
    }
  }
}

@Composable
private fun HybridDualPocketWalletIcon(sizeDp: Dp) {
  Box(
    modifier =
      Modifier
        .size(sizeDp)
        .shadow(
          elevation = (sizeDp.value * 0.07f).dp,
          shape = RoundedCornerShape(sizeDp * 0.24f),
          ambientColor = Color(0x14000000),
          spotColor = Color(0x22000000),
        )
        .clip(RoundedCornerShape(sizeDp * 0.24f))
        .background(Brush.verticalGradient(listOf(Color(0xFFFFFFFF), Color(0xFFF4F5F8))))
        .border((sizeDp.value * 0.014f).coerceAtLeast(0.8f).dp, Color(0xFFE7E8ED), RoundedCornerShape(sizeDp * 0.24f)),
    contentAlignment = Alignment.Center,
  ) {
    Canvas(modifier = Modifier.size(sizeDp * 0.80f)) {
      val w = size.width
      val h = size.height
      val bodyLeft = w * 0.05f
      val bodyW = w * 0.90f
      val bodyTop = h * 0.36f
      val bodyH = h * 0.55f
      val cr = CornerRadius(w * 0.11f, w * 0.11f)

      // Ambient warm coral shadow
      drawRoundRect(
        color = Color(0x32F44D27),
        topLeft = Offset(bodyLeft + w * 0.01f, bodyTop + h * 0.06f),
        size = Size(bodyW - w * 0.02f, bodyH),
        cornerRadius = cr,
      )

      // Back coral pocket rim
      drawRoundRect(
        brush = Brush.verticalGradient(listOf(Color(0xFFFF7A52), Color(0xFFDF3E1B))),
        topLeft = Offset(bodyLeft, bodyTop - h * 0.07f),
        size = Size(bodyW, bodyH + h * 0.04f),
        cornerRadius = cr,
      )

      // 3 distinct colorful bank card tops clearly staggered inside
      val cardLeft = bodyLeft + w * 0.06f
      val cardW = bodyW - w * 0.12f
      val cardR = CornerRadius(w * 0.06f, w * 0.06f)

      // Back card: Royal Cobalt Blue
      drawRoundRect(
        brush = Brush.verticalGradient(listOf(Color(0xFF3B82F6), Color(0xFF1D4ED8))),
        topLeft = Offset(cardLeft + w * 0.04f, h * 0.08f),
        size = Size(cardW - w * 0.08f, h * 0.40f),
        cornerRadius = cardR,
      )
      // Middle card: Warm Gold-Amber
      drawRoundRect(
        brush = Brush.verticalGradient(listOf(Color(0xFFFBBF24), Color(0xFFD97706))),
        topLeft = Offset(cardLeft + w * 0.02f, h * 0.16f),
        size = Size(cardW - w * 0.04f, h * 0.40f),
        cornerRadius = cardR,
      )
      // Front card: Ceramic Pearl White + Gold EMV Chip
      drawRoundRect(
        brush = Brush.verticalGradient(listOf(Color(0xFFFFFFFF), Color(0xFFF3EFE8))),
        topLeft = Offset(cardLeft, h * 0.24f),
        size = Size(cardW, h * 0.40f),
        cornerRadius = cardR,
      )
      drawRoundRect(
        brush = Brush.linearGradient(listOf(Color(0xFFE7BD64), Color(0xFFC5912E))),
        topLeft = Offset(cardLeft + w * 0.07f, h * 0.285f),
        size = Size(w * 0.12f, h * 0.085f),
        cornerRadius = CornerRadius(w * 0.02f, w * 0.02f),
      )

      // Hybrid 3A + 3C: Upper sleeve with centered curved thumb notch + lower curved dual-pocket flap
      val upperSleeve =
        Path().apply {
          val r = w * 0.10f
          val notchW = w * 0.24f
          val notchD = h * 0.10f
          val midX = w * 0.5f
          moveTo(bodyLeft, bodyTop + r)
          quadraticTo(bodyLeft, bodyTop, bodyLeft + r, bodyTop)
          lineTo(midX - notchW * 0.5f - w * 0.04f, bodyTop)
          cubicTo(
            midX - notchW * 0.35f,
            bodyTop,
            midX - notchW * 0.32f,
            bodyTop + notchD,
            midX,
            bodyTop + notchD,
          )
          cubicTo(
            midX + notchW * 0.32f,
            bodyTop + notchD,
            midX + notchW * 0.35f,
            bodyTop,
            midX + notchW * 0.5f + w * 0.04f,
            bodyTop,
          )
          lineTo(bodyLeft + bodyW - r, bodyTop)
          quadraticTo(bodyLeft + bodyW, bodyTop, bodyLeft + bodyW, bodyTop + r)
          lineTo(bodyLeft + bodyW, bodyTop + bodyH - r)
          quadraticTo(bodyLeft + bodyW, bodyTop + bodyH, bodyLeft + bodyW - r, bodyTop + bodyH)
          lineTo(bodyLeft + r, bodyTop + bodyH)
          quadraticTo(bodyLeft, bodyTop + bodyH, bodyLeft, bodyTop + bodyH - r)
          close()
        }
      drawPath(
        path = upperSleeve,
        brush = Brush.verticalGradient(listOf(Color(0xFFFF7A52), Color(0xFFF44D27))),
      )

      // Lower tiered dual-pocket front flap
      val frontFlap =
        Path().apply {
          val r = w * 0.10f
          val tierTop = bodyTop + bodyH * 0.30f
          moveTo(bodyLeft, tierTop)
          cubicTo(
            bodyLeft + bodyW * 0.34f,
            tierTop + bodyH * 0.02f,
            bodyLeft + bodyW * 0.58f,
            bodyTop + bodyH * 0.48f,
            bodyLeft + bodyW,
            bodyTop + bodyH * 0.25f,
          )
          lineTo(bodyLeft + bodyW, bodyTop + bodyH - r)
          quadraticTo(bodyLeft + bodyW, bodyTop + bodyH, bodyLeft + bodyW - r, bodyTop + bodyH)
          lineTo(bodyLeft + r, bodyTop + bodyH)
          quadraticTo(bodyLeft, bodyTop + bodyH, bodyLeft, bodyTop + bodyH - r)
          close()
        }
      drawPath(
        path = frontFlap,
        brush = Brush.verticalGradient(listOf(Color(0xFFF65630), Color(0xFFD93815))),
      )
      drawPath(
        path = frontFlap,
        color = Color.White.copy(alpha = 0.28f),
        style = Stroke(width = 1.dp.toPx()),
      )
    }
  }
}

@Preview(name = "32. Header Variants — Text-Only Typography & Liquid Glass +", showBackground = true, widthDp = 390, heightDp = 410)
@Composable
fun HeaderTypographyVariantsPreview() {
  DeckTheme(preference = ThemePreference.LIGHT) {
    Column(
      modifier =
        Modifier
          .fillMaxSize()
          .background(Color(0xFFEAEAEF))
          .padding(vertical = 18.dp),
      verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
      // H1: Transparent orange wallet + breathable Sans
      HeaderPreviewRow(label = "H1 · Transparent Wallet + Open Sans") {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Image(
            painter = painterResource(id = R.drawable.walletdeck_emblem),
            contentDescription = null,
            contentScale = ContentScale.Fit,
            modifier = Modifier.size(32.dp),
          )
          Text(
            text =
              buildAnnotatedString {
                withStyle(SpanStyle(fontWeight = FontWeight.Normal, color = Color(0xFF4A4A52))) {
                  append("Wallet")
                }
                withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = Color(0xFF101012))) {
                  append("Deck")
                }
              },
            fontSize = 20.sp,
            letterSpacing = 0.25.sp,
          )
        }
      }

      // H2: Text-only clean wide Sans (no icon)
      HeaderPreviewRow(label = "H2 · Text-Only Clean Sans") {
        Text(
          text = "WalletDeck",
          fontFamily = FontFamily.SansSerif,
          fontSize = 22.sp,
          fontWeight = FontWeight.SemiBold,
          letterSpacing = 0.4.sp,
          color = Color(0xFF101012),
        )
      }

      // H3: Text-only Editorial Sans + Serif contrast (no icon)
      HeaderPreviewRow(label = "H3 · Text-Only Sans + Serif") {
        Text(
          text =
            buildAnnotatedString {
              withStyle(
                SpanStyle(
                  fontFamily = FontFamily.SansSerif,
                  fontWeight = FontWeight.Normal,
                  color = Color(0xFF54545C),
                ),
              ) {
                append("Wallet ")
              }
              withStyle(
                SpanStyle(
                  fontFamily = FontFamily.Serif,
                  fontWeight = FontWeight.Bold,
                  color = Color(0xFF101012),
                ),
              ) {
                append("Deck")
              }
            },
          fontSize = 22.sp,
          letterSpacing = 0.2.sp,
        )
      }

      // H4: Text-only Spaced Two-Word Bold (no icon)
      HeaderPreviewRow(label = "H4 · Text-Only Two-Word Bold") {
        Text(
          text = "Wallet Deck",
          fontFamily = FontFamily.SansSerif,
          fontSize = 21.sp,
          fontWeight = FontWeight.Bold,
          letterSpacing = 0.15.sp,
          color = Color(0xFF101012),
        )
      }
    }
  }
}

@Composable
private fun HeaderPreviewRow(
  label: String,
  leftTitle: @Composable () -> Unit,
) {
  Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
    Text(
      text = label,
      fontSize = 10.sp,
      fontWeight = FontWeight.Medium,
      color = Color(0xFF7A7A84),
      modifier = Modifier.padding(horizontal = 18.dp),
    )
    Row(
      modifier =
        Modifier
          .fillMaxWidth()
          .height(52.dp)
          .padding(horizontal = 18.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      leftTitle()
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        LiquidGlassPlusButton(onClick = {})
        Box(
          modifier =
            Modifier
              .size(38.dp)
              .shadow(4.dp, CircleShape, ambientColor = Color(0x14000000), spotColor = Color(0x1E000000))
              .clip(CircleShape)
              .background(Color.White.copy(alpha = 0.96f))
              .border(1.dp, Color.Black.copy(alpha = 0.08f), CircleShape),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = DeckIcons.SettingsCog,
            contentDescription = null,
            tint = Color(0xFF101012),
            modifier = Modifier.size(18.dp),
          )
        }
      }
    }
  }
}

@Composable
private fun LiquidGlassChromeButton(
  icon: androidx.compose.ui.graphics.vector.ImageVector,
  contentDescription: String?,
  modifier: Modifier = Modifier,
  darkGlass: Boolean = false,
  sizeDp: Dp = 40.dp,
  iconSizeDp: Dp = 18.dp,
) {
  Box(
    modifier =
      modifier
        .size(sizeDp)
        .shadow(
          elevation = if (darkGlass) 8.dp else 5.dp,
          shape = CircleShape,
          ambientColor = Color(0x18101624),
          spotColor = Color(0x260D1522),
        )
        .clip(CircleShape)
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

@Preview(name = "33. Full Liquid Glass Chrome — H2 Stack + Frosted Dock", showBackground = true, widthDp = 390, heightDp = 844)
@Composable
fun LiquidGlassChromeFullPreview() {
  DeckTheme(preference = ThemePreference.LIGHT) {
    val canvasColor = DeckPalette.colors.background
    Box(
      modifier =
        Modifier
          .fillMaxSize()
          .background(canvasColor),
    ) {
      PreviewClassicDeckStack(
        cards = navPreviewCards,
        modifier = Modifier.fillMaxSize(),
      )

      // Top bar: H2 clean sans WalletDeck + matching Liquid Glass '+' and Cogwheel
      Row(
        modifier =
          Modifier
            .align(Alignment.TopCenter)
            .fillMaxWidth()
            .statusBarsPadding()
            .height(56.dp)
            .padding(horizontal = 18.dp)
            .zIndex(920f),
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
          LiquidGlassChromeButton(icon = DeckIcons.Plus, contentDescription = "Add card")
          LiquidGlassChromeButton(icon = DeckIcons.SettingsCog, contentDescription = "Settings")
        }
      }

      // Bottom dock: Liquid Glass filter capsule + dark Liquid Glass Search lens
      Row(
        modifier =
          Modifier
            .align(Alignment.BottomCenter)
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 18.dp, vertical = 14.dp)
            .zIndex(960f),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
      ) {
        Box(
          modifier =
            Modifier
              .shadow(10.dp, CircleShape, ambientColor = Color(0x18101624), spotColor = Color(0x240D1522))
              .clip(CircleShape)
              .background(
                Brush.verticalGradient(
                  0.0f to Color.White.copy(alpha = 0.88f),
                  0.5f to Color(0xFFEEF1F8).copy(alpha = 0.64f),
                  1.0f to Color.White.copy(alpha = 0.80f),
                ),
              )
              .border(
                width = 1.25.dp,
                brush =
                  Brush.linearGradient(
                    0.0f to Color.White.copy(alpha = 0.96f),
                    0.4f to Color(0xFFD8E6FF).copy(alpha = 0.55f),
                    0.75f to Color(0xFFFFDFD4).copy(alpha = 0.40f),
                    1.0f to Color.White.copy(alpha = 0.88f),
                  ),
                shape = CircleShape,
              )
              .padding(4.dp),
        ) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            listOf(Triple("All", 8, true), Triple("Credit", 5, false), Triple("Savings", 3, false)).forEach { (lbl, cnt, selected) ->
              Row(
                modifier =
                  Modifier
                    .width(76.dp)
                    .height(40.dp)
                    .clip(CircleShape)
                    .background(if (selected) Color(0xFF171718) else Color.Transparent),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally),
              ) {
                Text(
                  text = lbl,
                  color = if (selected) Color.White else Color(0xFF3E3E44),
                  fontSize = 13.sp,
                  fontWeight = FontWeight.Medium,
                )
                if (selected) {
                  Text(
                    text = cnt.toString(),
                    color = Color.White.copy(alpha = 0.78f),
                    fontSize = 11.sp,
                    style = TextStyle(fontFeatureSettings = "tnum"),
                  )
                }
              }
            }
          }
        }

        LiquidGlassChromeButton(
          icon = DeckIcons.Search,
          contentDescription = "Search",
          darkGlass = true,
          sizeDp = 48.dp,
          iconSizeDp = 19.dp,
        )
      }
    }
  }
}

@Preview(name = "34. Coral-Accented Settings — Selected Tile & Toggle", showBackground = true, widthDp = 390, heightDp = 580)
@Composable
fun CoralAccentedSettingsPreview() {
  DeckTheme(preference = ThemePreference.LIGHT) {
    val coral = Color(0xFFF44D27)
    Column(
      modifier =
        Modifier
          .fillMaxSize()
          .background(Color.White)
          .padding(horizontal = 22.dp, vertical = 20.dp),
      verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Text(
          text = "Settings",
          fontSize = 22.sp,
          fontWeight = FontWeight.SemiBold,
          color = Color(0xFF101012),
        )
        LiquidGlassChromeButton(
          icon = DeckIcons.Close,
          contentDescription = "Close",
          sizeDp = 34.dp,
          iconSizeDp = 15.dp,
        )
      }

      // 3-Tile Layout Picker with surgical Coral Orange (#F44D27) active accent
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        listOf(
          Triple(DeckViewMode.STACK, "Stack", true),
          Triple(DeckViewMode.GRID, "Grid", false),
          Triple(DeckViewMode.LIST, "List", false),
        ).forEach { (mode, label, selected) ->
          val glyphInk = if (selected) coral else Color(0xFF8A8A93)
          Column(
            modifier =
              Modifier
                .weight(1f)
                .shadow(
                  elevation = if (selected) 4.dp else 0.dp,
                  shape = RoundedCornerShape(16.dp),
                  ambientColor = Color(0x1AF44D27),
                  spotColor = Color(0x20F44D27),
                )
                .clip(RoundedCornerShape(16.dp))
                .background(if (selected) Color(0xFFFFF8F6) else Color(0xFFF5F5F7))
                .border(
                  width = if (selected) 1.5.dp else 1.dp,
                  color = if (selected) coral else Color.Black.copy(alpha = 0.06f),
                  shape = RoundedCornerShape(16.dp),
                )
                .padding(vertical = 14.dp, horizontal = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Canvas(modifier = Modifier.size(width = 48.dp, height = 34.dp)) {
              val w = size.width
              val h = size.height
              val r = CornerRadius(3.dp.toPx(), 3.dp.toPx())
              when (mode) {
                DeckViewMode.STACK -> {
                  drawRoundRect(glyphInk.copy(alpha = 0.28f), Offset(w * 0.20f, 0f), Size(w * 0.60f, h * 0.34f), r)
                  drawRoundRect(glyphInk.copy(alpha = 0.56f), Offset(w * 0.14f, h * 0.20f), Size(w * 0.72f, h * 0.36f), r)
                  drawRoundRect(glyphInk, Offset(w * 0.08f, h * 0.42f), Size(w * 0.84f, h * 0.54f), CornerRadius(4.dp.toPx(), 4.dp.toPx()))
                }
                DeckViewMode.GRID -> {
                  val gap = 4.dp.toPx()
                  val cw = (w - gap) * 0.5f
                  val ch = (h - gap) * 0.5f
                  drawRoundRect(glyphInk, Offset(0f, 0f), Size(cw, ch), r)
                  drawRoundRect(glyphInk.copy(alpha = 0.68f), Offset(cw + gap, 0f), Size(cw, ch), r)
                  drawRoundRect(glyphInk.copy(alpha = 0.55f), Offset(0f, ch + gap), Size(cw, ch), r)
                  drawRoundRect(glyphInk.copy(alpha = 0.38f), Offset(cw + gap, ch + gap), Size(cw, ch), r)
                }
                DeckViewMode.LIST -> {
                  val rh = (h - 6.dp.toPx()) / 3f
                  listOf(1f, 0.72f, 0.48f).forEachIndexed { i, alpha ->
                    val y = i * (rh + 3.dp.toPx())
                    drawRoundRect(glyphInk.copy(alpha = alpha), Offset(0f, y), Size(rh * 1.45f, rh), CornerRadius(2.dp.toPx(), 2.dp.toPx()))
                    drawRoundRect(glyphInk.copy(alpha = alpha * 0.58f), Offset(rh * 1.45f + 5.dp.toPx(), y + rh * 0.25f), Size(w - rh * 1.45f - 5.dp.toPx(), rh * 0.50f), r)
                  }
                }
              }
            }
            Text(
              text = label,
              fontSize = 13.sp,
              fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
              color = if (selected) Color(0xFF101012) else Color(0xFF5A5A62),
            )
          }
        }
      }

      // Layered Settings Rows
      Column(
        modifier =
          Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(Color(0xFFF5F5F7)),
      ) {
        listOf(
          Pair("Checkout & clipboard", "On"),
          Pair("Privacy & lock", "Off"),
          Pair("Haptics & audio", "Haptics"),
          Pair("Backup & data", "8 cards"),
        ).forEachIndexed { idx, (title, value) ->
          if (idx > 0) {
            Box(
              modifier =
                Modifier
                  .fillMaxWidth()
                  .padding(horizontal = 16.dp)
                  .height(1.dp)
                  .background(Color.Black.copy(alpha = 0.06f)),
            )
          }
          Row(
            modifier =
              Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Text(text = title, fontSize = 15.sp, fontWeight = FontWeight.Medium, color = Color(0xFF101012))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
              Text(text = value, fontSize = 13.sp, color = Color(0xFF6B6B72))
              Icon(imageVector = DeckIcons.ArrowRight, contentDescription = null, tint = Color(0xFF9A9AA2), modifier = Modifier.size(14.dp))
            }
          }
        }
      }

      // Example Coral-Accented Active Switch Row
      Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
          text = "Sub-page switch accent preview",
          fontSize = 11.sp,
          fontWeight = FontWeight.Medium,
          color = Color(0xFF8A8A93),
        )
        Row(
          modifier =
            Modifier
              .fillMaxWidth()
              .clip(RoundedCornerShape(16.dp))
              .background(Color(0xFFF5F5F7))
              .padding(horizontal = 16.dp, vertical = 12.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(text = "Float on app switch", fontSize = 15.sp, fontWeight = FontWeight.Medium, color = Color(0xFF101012))
            Text(text = "Open floating card when leaving a card detail", fontSize = 12.sp, color = Color(0xFF6B6B72))
          }
          Switch(
            checked = true,
            onCheckedChange = {},
            colors =
              SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = coral,
                checkedBorderColor = coral,
              ),
          )
        }
      }
    }
  }
}

@Preview(name = "35. Branded Cold-Launch Reveal (~400ms)", showBackground = true, widthDp = 390, heightDp = 844)
@Composable
fun BrandedLaunchRevealPreview() {
  DeckTheme(preference = ThemePreference.LIGHT) {
    Box(
      modifier =
        Modifier
          .fillMaxSize()
          .background(DeckPalette.colors.background),
      contentAlignment = Alignment.Center,
    ) {
      Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp),
      ) {
        Image(
          painter = painterResource(id = R.drawable.walletdeck_emblem),
          contentDescription = "WalletDeck",
          contentScale = ContentScale.Fit,
          modifier = Modifier.size(86.dp),
        )
        Column(
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          Text(
            text = "WalletDeck",
            fontFamily = FontFamily.SansSerif,
            fontSize = 26.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 0.4.sp,
            color = Color(0xFF101012),
          )
          Text(
            text = "Offline card wallet",
            fontSize = 13.sp,
            fontWeight = FontWeight.Normal,
            color = Color(0xFF6B6B72),
          )
        }
      }
    }
  }
}

@Preview(name = "36. Android Circular & Adaptive Launcher Shapes", showBackground = true, widthDp = 390, heightDp = 210)
@Composable
fun AndroidAdaptiveIconPreview() {
  DeckTheme(preference = ThemePreference.LIGHT) {
    Row(
      modifier =
        Modifier
          .fillMaxSize()
          .background(Color(0xFFEAEAEF))
          .padding(horizontal = 20.dp, vertical = 20.dp),
      horizontalArrangement = Arrangement.spacedBy(18.dp, Alignment.CenterHorizontally),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      listOf(
        Triple("Circle (Pixel)", CircleShape, 0.72f),
        Triple("Squircle", RoundedCornerShape(28.dp), 0.72f),
        Triple("Rounded Square", RoundedCornerShape(22.dp), 0.72f),
      ).forEach { (label, shape, artRatio) ->
        Column(
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Box(
            modifier =
              Modifier
                .size(96.dp)
                .shadow(6.dp, shape, ambientColor = Color(0x14000000), spotColor = Color(0x22000000))
                .clip(shape)
                .background(
                  Brush.verticalGradient(
                    listOf(Color(0xFFFFFFFF), Color(0xFFF3F4F8)),
                  ),
                )
                .border(1.dp, Color.Black.copy(alpha = 0.06f), shape),
            contentAlignment = Alignment.Center,
          ) {
            Image(
              painter = painterResource(id = R.drawable.walletdeck_emblem),
              contentDescription = null,
              contentScale = ContentScale.Fit,
              modifier = Modifier.size((96 * artRatio).dp),
            )
          }
          Text(
            text = label,
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
            color = Color(0xFF5A5A62),
          )
        }
      }
    }
  }
}

@Preview(name = "37. Lock Screen Concept — Locked Wallet + Liquid Glass Lock", showBackground = true, widthDp = 390, heightDp = 844)
@Composable
fun WalletDeckLockScreenConceptPreview() {
  DeckTheme(preference = ThemePreference.LIGHT) {
    Column(
      modifier =
        Modifier
          .fillMaxSize()
          .background(DeckPalette.colors.background)
          .padding(horizontal = 24.dp),
      verticalArrangement = Arrangement.Center,
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      Box(
        modifier = Modifier.size(116.dp),
        contentAlignment = Alignment.Center,
      ) {
        Image(
          painter = painterResource(id = R.drawable.walletdeck_emblem),
          contentDescription = "WalletDeck locked",
          contentScale = ContentScale.Fit,
          modifier = Modifier.size(96.dp),
        )
        LiquidGlassChromeButton(
          icon = DeckIcons.Lock,
          contentDescription = "Locked",
          sizeDp = 40.dp,
          iconSizeDp = 18.dp,
          modifier = Modifier.align(Alignment.BottomEnd),
        )
      }
      Spacer(Modifier.height(20.dp))
      Text(
        text = "WalletDeck is locked",
        fontFamily = FontFamily.SansSerif,
        fontSize = 22.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = 0.2.sp,
        color = Color(0xFF101012),
      )
      Spacer(Modifier.height(6.dp))
      Text(
        text = "Use fingerprint or device PIN to view cards",
        fontSize = 14.sp,
        color = Color(0xFF6B6B72),
      )
      Spacer(Modifier.height(24.dp))
      Box(
        modifier =
          Modifier
            .height(48.dp)
            .clip(CircleShape)
            .background(Color(0xFF171718))
            .padding(horizontal = 28.dp),
        contentAlignment = Alignment.Center,
      ) {
        Text(
          text = "Unlock wallet",
          color = Color.White,
          fontSize = 15.sp,
          fontWeight = FontWeight.SemiBold,
        )
      }
    }
  }
}

private data class IconVariantSpec(
  val title: String,
  val subtitle: String,
  val bgTop: Color,
  val bgBottom: Color,
  val border: Color,
)

@Preview(
  name = "38. Launcher Icon Contrast Variants — Play Store & Home Screen",
  showBackground = true,
  widthDp = 420,
  heightDp = 760,
)
@Composable
fun IconContrastVariantsPreview() {
  val variants =
    listOf(
      IconVariantSpec(
        title = "A. White Frost (Current)",
        subtitle = "Clean, but blends into white Play Store rows",
        bgTop = Color(0xFFFFFFFF),
        bgBottom = Color(0xFFF3F4F8),
        border = Color(0x14000000),
      ),
      IconVariantSpec(
        title = "B. Deep Ink Charcoal (Recommended)",
        subtitle = "Orange wallet + EMV card pop strongly everywhere",
        bgTop = Color(0xFF20222C),
        bgBottom = Color(0xFF121319),
        border = Color(0x28FFFFFF),
      ),
      IconVariantSpec(
        title = "C. Midnight Sapphire",
        subtitle = "High-trust fintech contrast with Coral wallet",
        bgTop = Color(0xFF1E3A78),
        bgBottom = Color(0xFF0E1D40),
        border = Color(0x28FFFFFF),
      ),
      IconVariantSpec(
        title = "D. Warm Clay Stone",
        subtitle = "Soft editorial sand neutral that avoids pure white",
        bgTop = Color(0xFFEDE7DE),
        bgBottom = Color(0xFFDFD6C9),
        border = Color(0x18000000),
      ),
    )

  Column(
    modifier =
      Modifier
        .fillMaxSize()
        .background(Color(0xFFF6F6F8))
        .padding(16.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    Text(
      text = "App Icon Background Comparison",
      fontSize = 18.sp,
      fontWeight = FontWeight.SemiBold,
      color = Color(0xFF101012),
    )
    Text(
      text = "Play Store circular crop (left) · Rounded Play Store listing (right)",
      fontSize = 12.sp,
      color = Color(0xFF6B6B72),
    )

    variants.forEach { variant ->
      Row(
        modifier =
          Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(Color.White)
            .border(1.dp, Color(0x10000000), RoundedCornerShape(18.dp))
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        // Android Circular Pack
        Box(
          modifier =
            Modifier
              .size(58.dp)
              .shadow(4.dp, CircleShape, ambientColor = Color(0x18000000))
              .clip(CircleShape)
              .background(Brush.verticalGradient(listOf(variant.bgTop, variant.bgBottom)))
              .border(1.dp, variant.border, CircleShape),
          contentAlignment = Alignment.Center,
        ) {
          Image(
            painter = painterResource(id = R.drawable.walletdeck_emblem),
            contentDescription = null,
            contentScale = ContentScale.Fit,
            modifier = Modifier.size(34.dp),
          )
        }

        // Play Store Squircle
        Box(
          modifier =
            Modifier
              .size(58.dp)
              .shadow(4.dp, RoundedCornerShape(14.dp), ambientColor = Color(0x18000000))
              .clip(RoundedCornerShape(14.dp))
              .background(Brush.verticalGradient(listOf(variant.bgTop, variant.bgBottom)))
              .border(1.dp, variant.border, RoundedCornerShape(14.dp)),
          contentAlignment = Alignment.Center,
        ) {
          Image(
            painter = painterResource(id = R.drawable.walletdeck_emblem),
            contentDescription = null,
            contentScale = ContentScale.Fit,
            modifier = Modifier.size(38.dp),
          )
        }

        Column(
          modifier = Modifier.weight(1f),
          verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
          Text(
            text = variant.title,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            color = Color(0xFF101012),
          )
          Text(
            text = variant.subtitle,
            fontSize = 11.sp,
            lineHeight = 15.sp,
            color = Color(0xFF6B6B72),
          )
        }
      }
    }
  }
}

@Preview(
  name = "39a. Light Mode — Main App Page (#F1F1F4)",
  showBackground = true,
  widthDp = 390,
  heightDp = 844,
)
@Composable
fun LightModeMainScreenPreview() {
  DeckTheme(
    preference = ThemePreference.LIGHT,
  ) {
    DeckMainScreen(
      cards = DemoSampleDeck.cards(),
      filter = DeckFilter.ALL,
      activeCardId = "preview-infinia",
      isFlipped = false,
      isNumberRevealed = false,
      copiedField = null,
      settings = AppSettings(viewMode = DeckViewMode.STACK, themePreference = ThemePreference.LIGHT),
      isLocked = false,
      lockError = null,
      onUnlockClick = {},
      onSelectFilter = {},
      onSelectCard = {},
      onToggleFlip = {},
      onToggleReveal = {},
      onCopyNumber = {},
      onCopyExpiry = {},
      onCopyCvv = {},
      onFloatPip = {},
      onOpenAdd = {},
      onOpenEdit = {},
      onToggleViewMode = {},
      onOpenSettings = {},
      onTrySampleCards = {},
      onActiveCardBoundsChanged = {},
    )
  }
}

@Preview(
  name = "39. Dark Mode — Deep Charcoal (#09090B)",
  showBackground = true,
  widthDp = 390,
  heightDp = 844,
)
@Composable
fun DarkModeNearDarkPreview() {
  DeckTheme(
    preference = ThemePreference.DARK,
    darkTone = DarkSurfaceTone.NEAR_DARK,
  ) {
    DeckMainScreen(
      cards = DemoSampleDeck.cards(),
      filter = DeckFilter.ALL,
      activeCardId = "preview-infinia",
      isFlipped = false,
      isNumberRevealed = false,
      copiedField = null,
      settings = AppSettings(viewMode = DeckViewMode.STACK, themePreference = ThemePreference.DARK),
      isLocked = false,
      lockError = null,
      onUnlockClick = {},
      onSelectFilter = {},
      onSelectCard = {},
      onToggleFlip = {},
      onToggleReveal = {},
      onCopyNumber = {},
      onCopyExpiry = {},
      onCopyCvv = {},
      onFloatPip = {},
      onOpenAdd = {},
      onOpenEdit = {},
      onToggleViewMode = {},
      onOpenSettings = {},
      onTrySampleCards = {},
      onActiveCardBoundsChanged = {},
    )
  }
}

@Preview(
  name = "40. Dark Mode — Medium Graphite (#171920)",
  showBackground = true,
  widthDp = 390,
  heightDp = 844,
)
@Composable
fun DarkModeMediumDarkPreview() {
  DeckTheme(
    preference = ThemePreference.DARK,
    darkTone = DarkSurfaceTone.MEDIUM_DARK,
  ) {
    DeckMainScreen(
      cards = DemoSampleDeck.cards(),
      filter = DeckFilter.ALL,
      activeCardId = "preview-infinia",
      isFlipped = false,
      isNumberRevealed = false,
      copiedField = null,
      settings = AppSettings(viewMode = DeckViewMode.STACK, themePreference = ThemePreference.DARK),
      isLocked = false,
      lockError = null,
      onUnlockClick = {},
      onSelectFilter = {},
      onSelectCard = {},
      onToggleFlip = {},
      onToggleReveal = {},
      onCopyNumber = {},
      onCopyExpiry = {},
      onCopyCvv = {},
      onFloatPip = {},
      onOpenAdd = {},
      onOpenEdit = {},
      onToggleViewMode = {},
      onOpenSettings = {},
      onTrySampleCards = {},
      onActiveCardBoundsChanged = {},
    )
  }
}

@Preview(
  name = "41. Dark Mode — Unified Settings & Appearance",
  showBackground = true,
  widthDp = 390,
  heightDp = 700,
)
@Composable
fun DarkModeSettingsPreview() {
  DeckTheme(
    preference = ThemePreference.DARK,
    darkTone = DarkSurfaceTone.NEAR_DARK,
  ) {
    Box(
      modifier =
        Modifier
          .fillMaxSize()
          .background(DeckPalette.colors.surface)
          .padding(top = 18.dp),
    ) {
      SettingsSheetContent(
        settings = AppSettings(viewMode = DeckViewMode.STACK, themePreference = ThemePreference.DARK),
        cards = DemoSampleDeck.starterWalkthroughCards(),
        biometricAvailable = true,
        onUpdateSettings = {},
        onReplayOnboarding = {},
        onClearAllCards = {},
        onDismiss = {},
      )
    }
  }
}

@Preview(
  name = "42A. Coachmark Step 1 — Swipe & Flip Front Card (Blur Spotlight)",
  showBackground = true,
  widthDp = 390,
  heightDp = 844,
)
@Composable
fun CoachmarkStep1CardPreview() {
  CoachmarkStepPreviewHost(stepIndex = 0)
}

@Preview(
  name = "42B. Coachmark Step 2 — Bottom Dock Filter & Search",
  showBackground = true,
  widthDp = 390,
  heightDp = 844,
)
@Composable
fun CoachmarkStep2DockPreview() {
  CoachmarkStepPreviewHost(stepIndex = 1)
}

@Preview(
  name = "42C. Coachmark Step 3 — Top-Right + Add Card",
  showBackground = true,
  widthDp = 390,
  heightDp = 844,
)
@Composable
fun CoachmarkStep3AddPreview() {
  CoachmarkStepPreviewHost(stepIndex = 2)
}

@Preview(
  name = "42D. Coachmark Step 4 — Flipped Card Edit & Remove Samples",
  showBackground = true,
  widthDp = 390,
  heightDp = 844,
)
@Composable
fun CoachmarkStep4CleanupPreview() {
  CoachmarkStepPreviewHost(stepIndex = 3)
}

@Composable
private fun CoachmarkStepPreviewHost(stepIndex: Int) {
  DeckTheme(
    preference = ThemePreference.DARK,
    darkTone = DarkSurfaceTone.NEAR_DARK,
  ) {
    DeckMainScreen(
      cards = DemoSampleDeck.starterWalkthroughCards(),
      filter = DeckFilter.ALL,
      activeCardId = "preview-infinia",
      isFlipped = false,
      isNumberRevealed = false,
      copiedField = null,
      settings = AppSettings(viewMode = DeckViewMode.STACK, themePreference = ThemePreference.DARK),
      isLocked = false,
      lockError = null,
      onUnlockClick = {},
      onSelectFilter = {},
      onSelectCard = {},
      onToggleFlip = {},
      onToggleReveal = {},
      onCopyNumber = {},
      onCopyExpiry = {},
      onCopyCvv = {},
      onFloatPip = {},
      onOpenAdd = {},
      onOpenEdit = {},
      onToggleViewMode = {},
      onOpenSettings = {},
      onTrySampleCards = {},
      onActiveCardBoundsChanged = {},
      showSampleGuide = true,
      sampleCardsCount = 3,
      initialWalkthroughStep = stepIndex,
    )
  }
}

@Preview(
  name = "43. White Frost Gradient & Wallet Polish Variations",
  showBackground = true,
  widthDp = 420,
  heightDp = 760,
)
@Composable
fun WhiteFrostGradientVariationsPreview() {
  Column(
    modifier =
      Modifier
        .fillMaxSize()
        .background(Color(0xFFF6F6F8))
        .padding(16.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    Text(
      text = "White Frost Gradient + Wallet Variations",
      fontSize = 18.sp,
      fontWeight = FontWeight.SemiBold,
      color = Color(0xFF101012),
    )
    Text(
      text = "Stays unmistakably white while lifting off Play Store search cards",
      fontSize = 12.sp,
      color = Color(0xFF6B6B72),
    )

    val specs =
      listOf(
        Triple("1. Cool Silver Frost (v0.2.23-demo.14)", "315° #FFFFFF -> #FAFBFD -> #EAEEF5", listOf(Color(0xFFFFFFFF), Color(0xFFFAFBFD), Color(0xFFEAEEF5))),
        Triple("2. Warm Peach-Mist White", "Subtle warm coral whisper (#FFFFFF -> #FFF5F0 -> #F1ECE9)", listOf(Color(0xFFFFFFFF), Color(0xFFFFF5F0), Color(0xFFF1ECE9))),
        Triple("3. Crisp Platinum Halo", "Studio white rim -> cool slate-pearl bottom (#FFFFFF -> #F4F6FA -> #E1E7F0)", listOf(Color(0xFFFFFFFF), Color(0xFFF4F6FA), Color(0xFFE1E7F0))),
      )

    specs.forEach { (title, subtitle, stops) ->
      Row(
        modifier =
          Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(Color.White)
            .border(1.dp, Color(0x10000000), RoundedCornerShape(18.dp))
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Box(
          modifier =
            Modifier
              .size(60.dp)
              .shadow(4.dp, CircleShape, ambientColor = Color(0x16000000))
              .clip(CircleShape)
              .background(Brush.linearGradient(stops))
              .border(1.dp, Color(0x12000000), CircleShape),
          contentAlignment = Alignment.Center,
        ) {
          Image(
            painter = painterResource(id = R.drawable.walletdeck_emblem),
            contentDescription = null,
            contentScale = ContentScale.Fit,
            modifier = Modifier.size(35.dp),
          )
        }
        Box(
          modifier =
            Modifier
              .size(60.dp)
              .shadow(4.dp, RoundedCornerShape(14.dp), ambientColor = Color(0x16000000))
              .clip(RoundedCornerShape(14.dp))
              .background(Brush.linearGradient(stops))
              .border(1.dp, Color(0x12000000), RoundedCornerShape(14.dp)),
          contentAlignment = Alignment.Center,
        ) {
          Image(
            painter = painterResource(id = R.drawable.walletdeck_emblem),
            contentDescription = null,
            contentScale = ContentScale.Fit,
            modifier = Modifier.size(39.dp),
          )
        }
        Column(
          modifier = Modifier.weight(1f),
          verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
          Text(
            text = title,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            color = Color(0xFF101012),
          )
          Text(
            text = subtitle,
            fontSize = 11.sp,
            lineHeight = 15.sp,
            color = Color(0xFF6B6B72),
          )
        }
      }
    }

    // Vector-crafted Geometric Dual-Pocket Wallet Concept (sharp beveled sleeve on White Frost)
    Row(
      modifier =
        Modifier
          .fillMaxWidth()
          .clip(RoundedCornerShape(18.dp))
          .background(Color.White)
          .border(1.dp, Color(0x10000000), RoundedCornerShape(18.dp))
          .padding(14.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Box(
        modifier =
          Modifier
            .size(60.dp)
            .shadow(4.dp, CircleShape, ambientColor = Color(0x16000000))
            .clip(CircleShape)
            .background(Brush.linearGradient(listOf(Color(0xFFFFFFFF), Color(0xFFEDF1F8))))
            .border(1.dp, Color(0x12000000), CircleShape),
        contentAlignment = Alignment.Center,
      ) {
        Canvas(modifier = Modifier.size(34.dp)) {
          val w = size.width
          val h = size.height
          // Back cobalt card
          drawRoundRect(
            color = Color(0xFF1D4ED8),
            topLeft = Offset(w * 0.14f, h * 0.08f),
            size = Size(w * 0.72f, h * 0.50f),
            cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx()),
          )
          // Middle champagne amber card
          drawRoundRect(
            color = Color(0xFFE59E23),
            topLeft = Offset(w * 0.10f, h * 0.18f),
            size = Size(w * 0.80f, h * 0.52f),
            cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx()),
          )
          // Front white card + chip
          drawRoundRect(
            color = Color(0xFFFDFDFE),
            topLeft = Offset(w * 0.07f, h * 0.27f),
            size = Size(w * 0.86f, h * 0.52f),
            cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx()),
          )
          drawRoundRect(
            color = Color(0xFFD6A84E),
            topLeft = Offset(w * 0.16f, h * 0.35f),
            size = Size(w * 0.16f, h * 0.12f),
            cornerRadius = CornerRadius(1.5.dp.toPx(), 1.5.dp.toPx()),
          )
          // Sculpted coral pocket with clean U-cutout silhouette
          val pocketPath =
            Path().apply {
              moveTo(w * 0.05f, h * 0.40f)
              lineTo(w * 0.31f, h * 0.40f)
              cubicTo(w * 0.37f, h * 0.40f, w * 0.39f, h * 0.50f, w * 0.50f, h * 0.50f)
              cubicTo(w * 0.61f, h * 0.50f, w * 0.63f, h * 0.40f, w * 0.69f, h * 0.40f)
              lineTo(w * 0.95f, h * 0.40f)
              lineTo(w * 0.95f, h * 0.85f)
              cubicTo(w * 0.95f, h * 0.91f, w * 0.90f, h * 0.94f, w * 0.84f, h * 0.94f)
              lineTo(w * 0.16f, h * 0.94f)
              cubicTo(w * 0.10f, h * 0.94f, w * 0.05f, h * 0.91f, w * 0.05f, h * 0.85f)
              close()
            }
          drawPath(
            path = pocketPath,
            brush = Brush.verticalGradient(listOf(Color(0xFFFF6138), Color(0xFFE3411C))),
          )
          drawPath(
            path = pocketPath,
            color = Color.White.copy(alpha = 0.28f),
            style = Stroke(width = 0.8.dp.toPx()),
          )
        }
      }
      Column(
        modifier = Modifier.weight(1f),
        verticalArrangement = Arrangement.spacedBy(2.dp),
      ) {
        Text(
          text = "4. Vector Flat-Bevel Wallet Concept",
          fontSize = 13.sp,
          fontWeight = FontWeight.SemiBold,
          color = Color(0xFF101012),
        )
        Text(
          text = "Ultra-sharp vector U-notch sleeve + crisp metallic chip rim",
          fontSize = 11.sp,
          lineHeight = 15.sp,
          color = Color(0xFF6B6B72),
        )
      }
    }
  }
}

@Preview(
  name = "44. Empty Wallet — Direct Dotted Card (+ to Sheet)",
  showBackground = true,
  widthDp = 390,
  heightDp = 844,
)
@Composable
fun EmptyWalletDottedCardPreview() {
  DeckTheme(
    preference = ThemePreference.DARK,
    darkTone = DarkSurfaceTone.NEAR_DARK,
  ) {
    DeckMainScreen(
      cards = emptyList(),
      filter = DeckFilter.ALL,
      activeCardId = null,
      isFlipped = false,
      isNumberRevealed = false,
      copiedField = null,
      settings = AppSettings(viewMode = DeckViewMode.STACK, themePreference = ThemePreference.DARK),
      isLocked = false,
      lockError = null,
      onUnlockClick = {},
      onSelectFilter = {},
      onSelectCard = {},
      onToggleFlip = {},
      onToggleReveal = {},
      onCopyNumber = {},
      onCopyExpiry = {},
      onCopyCvv = {},
      onFloatPip = {},
      onOpenAdd = {},
      onOpenEdit = {},
      onToggleViewMode = {},
      onOpenSettings = {},
      onTrySampleCards = {},
      onActiveCardBoundsChanged = {},
    )
  }
}

@Preview(
  name = "45. Search Open + Simulated IME Keyboard Clearance",
  showBackground = true,
  widthDp = 390,
  heightDp = 844,
)
@Composable
fun SearchStackWithKeyboardPreview() {
  DeckTheme(
    preference = ThemePreference.DARK,
    darkTone = DarkSurfaceTone.NEAR_DARK,
  ) {
    Box(modifier = Modifier.fillMaxSize()) {
      DeckMainScreen(
        cards = DemoSampleDeck.cards(),
        filter = DeckFilter.ALL,
        activeCardId = "preview-infinia",
        isFlipped = false,
        isNumberRevealed = false,
        copiedField = null,
        settings = AppSettings(viewMode = DeckViewMode.STACK, themePreference = ThemePreference.DARK),
        isLocked = false,
        lockError = null,
        onUnlockClick = {},
        onSelectFilter = {},
        onSelectCard = {},
        onToggleFlip = {},
        onToggleReveal = {},
        onCopyNumber = {},
        onCopyExpiry = {},
        onCopyCvv = {},
        onFloatPip = {},
        onOpenAdd = {},
        onOpenEdit = {},
        onToggleViewMode = {},
        onOpenSettings = {},
        onActiveCardBoundsChanged = {},
        initialSearchOpen = true,
        initialSearchNetwork = CardNetwork.VISA,
        previewSearchDockReserveDp = 285f,
      )
      // Visual ruler representing a 285dp open Android IME keyboard region
      Box(
        modifier =
          Modifier
            .align(Alignment.BottomCenter)
            .fillMaxWidth()
            .height(285.dp)
            .background(Color(0x5522242C))
            .border(1.dp, Color(0x44FFFFFF)),
        contentAlignment = Alignment.Center,
      ) {
        Text(
          text = "Simulated Android IME (285dp)",
          color = Color(0xAAFFFFFF),
          fontSize = 12.sp,
          fontWeight = FontWeight.Medium,
        )
      }
    }
  }
}

@Preview(
  name = "46. Global Support — Settings Region Row & Picker",
  showBackground = true,
  widthDp = 390,
  heightDp = 844,
)
@Composable
fun GlobalRegionSettingsPreview() {
  DeckTheme(
    preference = ThemePreference.DARK,
    darkTone = DarkSurfaceTone.NEAR_DARK,
  ) {
    val colors = DeckPalette.colors
    Column(
      modifier =
        Modifier
          .fillMaxSize()
          .background(colors.surface)
          .padding(horizontal = 22.dp, vertical = 20.dp),
      verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Text(
          text = "Settings",
          fontSize = 22.sp,
          fontWeight = FontWeight.SemiBold,
          color = colors.textPrimary,
        )
        Box(
          modifier =
            Modifier
              .size(34.dp)
              .clip(CircleShape)
              .background(colors.chipSurface),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = DeckIcons.Close,
            contentDescription = null,
            tint = colors.textPrimary,
            modifier = Modifier.size(15.dp),
          )
        }
      }

      // Root Settings nav group showing the single new Region drill row
      Column(
        modifier =
          Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(colors.raised),
      ) {
        listOf(
          "Region" to "Auto · UK",
          "Checkout & clipboard" to "On",
          "Privacy & lock" to "Protected",
          "Haptics & audio" to "Haptics",
          "Backup & data" to "4 cards",
        ).forEachIndexed { idx, (title, value) ->
          if (idx > 0) {
            Box(
              modifier =
                Modifier
                  .fillMaxWidth()
                  .padding(horizontal = 16.dp)
                  .height(1.dp)
                  .background(colors.hairline),
            )
          }
          Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Text(title, fontSize = 15.sp, fontWeight = FontWeight.Medium, color = colors.textPrimary)
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              Text(value, fontSize = 13.sp, color = colors.textSecondary)
              Icon(
                imageVector = DeckIcons.ArrowRight,
                contentDescription = null,
                tint = colors.textMuted,
                modifier = Modifier.size(13.dp),
              )
            }
          }
        }
      }

      // Sub-layer preview when tapping Region -> Auto / UK / US / India / Global
      Text(
        text = "Region sub-page preview",
        fontSize = 12.sp,
        fontWeight = FontWeight.Medium,
        color = colors.textMuted,
      )
      Column(
        modifier =
          Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(colors.raised),
      ) {
        listOf(
          Triple("Auto (from phone)", "Uses device region for Debit & bank codes", true),
          Triple("United Kingdom", "Debit · Sort code · Monzo / HSBC samples", false),
          Triple("United States", "Debit · Routing number · Chase / Amex samples", false),
          Triple("India", "Savings · IFSC code · HDFC / ICICI samples", false),
          Triple("Europe & Global", "Debit · IBAN / BIC · Revolut / Wise samples", false),
        ).forEachIndexed { idx, (title, subtitle, selected) ->
          if (idx > 0) {
            Box(
              modifier =
                Modifier
                  .fillMaxWidth()
                  .padding(horizontal = 16.dp)
                  .height(1.dp)
                  .background(colors.hairline),
            )
          }
          Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 13.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
              Text(title, fontSize = 14.5.sp, fontWeight = FontWeight.Medium, color = colors.textPrimary)
              Text(subtitle, fontSize = 12.sp, color = colors.textSecondary)
            }
            if (selected) {
              Box(
                modifier =
                  Modifier
                    .size(20.dp)
                    .clip(CircleShape)
                    .background(colors.coral),
                contentAlignment = Alignment.Center,
              ) {
                Icon(
                  imageVector = DeckIcons.Check,
                  contentDescription = null,
                  tint = Color.White,
                  modifier = Modifier.size(12.dp),
                )
              }
            }
          }
        }
      }
    }
  }
}

@Preview(
  name = "47. Global Support — UK & US Add Card Sheet",
  showBackground = true,
  widthDp = 390,
  heightDp = 844,
)
@Composable
fun GlobalUkAddCardPreview() {
  DeckTheme(
    preference = ThemePreference.DARK,
    darkTone = DarkSurfaceTone.NEAR_DARK,
    region = WalletRegion.UK,
  ) {
    val colors = DeckPalette.colors
    val monzoCard =
      CardItem(
        id = "uk-monzo",
        nickname = "Monzo Max",
        issuer = "Monzo",
        kind = CardKind.DEBIT,
        network = CardNetwork.MASTERCARD,
        number = "5355221044819204",
        holderName = "Alex Morgan",
        expiry = "09/29",
        cvv = "412",
        finishId = CardFinish.COPPER.id,
        patternId = CardPattern.DIAGONAL.id,
        accountNumber = "48291034",
        ifscCode = "04-00-04",
      )

    Column(
      modifier =
        Modifier
          .fillMaxSize()
          .background(colors.surface)
          .padding(horizontal = 20.dp, vertical = 18.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      CardFrontFace(
        card = monzoCard,
        modifier =
          Modifier
            .fillMaxWidth()
            .aspectRatio(5f / 3f)
            .clip(RoundedCornerShape(18.dp)),
      )

      // Kind selector showing Credit vs Debit (auto-adapted from Savings outside India)
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        listOf("Credit" to false, "Debit" to true).forEach { (label, active) ->
          Box(
            modifier =
              Modifier
                .weight(1f)
                .height(38.dp)
                .clip(CircleShape)
                .background(if (active) colors.coralTint else colors.raised)
                .border(
                  width = if (active) 1.5.dp else 1.dp,
                  color = if (active) colors.coral else colors.borderSubtle,
                  shape = CircleShape,
                ),
            contentAlignment = Alignment.Center,
          ) {
            Text(
              text = label,
              fontSize = 13.sp,
              fontWeight = FontWeight.SemiBold,
              color = if (active) colors.coral else colors.textSecondary,
            )
          }
        }
      }

      // Clean grouped card details with adaptive UK/US/Global bank routing row
      Column(
        modifier =
          Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(colors.raised)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
          Text("Card name", fontSize = 11.5.sp, color = colors.textSecondary)
          Text("Monzo Max", fontSize = 16.sp, fontWeight = FontWeight.Medium, color = colors.textPrimary)
          Text("Matched · Monzo (Coral Dusk)", fontSize = 11.5.sp, color = colors.coral)
        }
        Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(colors.hairline))
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(12.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text("Account number", fontSize = 11.5.sp, color = colors.textSecondary)
            Text("48291034", fontSize = 16.sp, fontWeight = FontWeight.Medium, color = colors.textPrimary)
          }
          Box(modifier = Modifier.width(1.dp).height(34.dp).background(colors.hairline))
          Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
              Text("Sort code", fontSize = 11.5.sp, color = colors.coral, fontWeight = FontWeight.Medium)
              Text("▾", fontSize = 11.sp, color = colors.coral)
            }
            Text("04-00-04", fontSize = 16.sp, fontWeight = FontWeight.Medium, color = colors.textPrimary)
          }
        }
        Text(
          text = "Tap Sort code to switch per card: Sort code · Routing no. · IBAN · IFSC",
          fontSize = 11.5.sp,
          color = colors.textMuted,
        )
      }

      Spacer(Modifier.weight(1f))
      Box(
        modifier =
          Modifier
            .fillMaxWidth()
            .height(52.dp)
            .clip(CircleShape)
            .background(colors.primaryAction),
        contentAlignment = Alignment.Center,
      ) {
        Text(
          text = "Add to wallet",
          fontSize = 15.sp,
          fontWeight = FontWeight.SemiBold,
          color = colors.onPrimaryAction,
        )
      }
    }
  }
}

@Preview(
  name = "48. Global Support — US & UK Card Stack + Adaptive Search Chips",
  showBackground = true,
  widthDp = 390,
  heightDp = 844,
)
@Composable
fun GlobalUsUkWalletStackPreview() {
  val globalCards =
    listOf(
      CardItem(
        id = "g-chase",
        nickname = "Chase Sapphire",
        issuer = "Chase",
        kind = CardKind.CREDIT,
        network = CardNetwork.VISA,
        number = "4147202188904312",
        holderName = "Alex Morgan",
        expiry = "08/29",
        cvv = "418",
        finishId = CardFinish.COBALT.id,
        patternId = CardPattern.PRISM.id,
        note = "Travel & dining",
      ),
      CardItem(
        id = "g-amex",
        nickname = "Amex Gold",
        issuer = "American Express",
        kind = CardKind.CREDIT,
        network = CardNetwork.AMEX,
        number = "378282246310005",
        holderName = "Alex Morgan",
        expiry = "11/28",
        cvv = "7621",
        finishId = CardFinish.GOLD.id,
        patternId = CardPattern.PINSTRIPE.id,
        note = "Groceries",
      ),
      CardItem(
        id = "g-monzo",
        nickname = "Monzo Max",
        issuer = "Monzo",
        kind = CardKind.DEBIT,
        network = CardNetwork.MASTERCARD,
        number = "5355221044819204",
        holderName = "Alex Morgan",
        expiry = "04/30",
        cvv = "905",
        finishId = CardFinish.COPPER.id,
        patternId = CardPattern.DIAGONAL.id,
        note = "Current account",
        accountNumber = "48291034",
        ifscCode = "04-00-04",
      ),
      CardItem(
        id = "g-hsbc",
        nickname = "HSBC Premier",
        issuer = "HSBC",
        kind = CardKind.CREDIT,
        network = CardNetwork.MASTERCARD,
        number = "5291340081144216",
        holderName = "Alex Morgan",
        expiry = "06/29",
        cvv = "234",
        finishId = CardFinish.SLATE.id,
        patternId = CardPattern.DIAGONAL.id,
        note = "Zero FX travel",
      ),
    )

  DeckTheme(
    preference = ThemePreference.DARK,
    darkTone = DarkSurfaceTone.NEAR_DARK,
    region = WalletRegion.US,
  ) {
    val colors = DeckPalette.colors
    Box(
      modifier =
        Modifier
          .fillMaxSize()
          .background(colors.background)
          .statusBarsPadding(),
    ) {
      WalletDeckTopHeader(
        onAddCard = {},
        onOpenSettings = {},
        modifier = Modifier.align(Alignment.TopCenter),
      )

      // Clean global stacked deck (Chase Sapphire, Amex Gold, Monzo Max, HSBC Premier)
      Box(
        modifier =
          Modifier
            .align(Alignment.Center)
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 20.dp),
        contentAlignment = Alignment.TopCenter,
      ) {
        for (idx in globalCards.lastIndex downTo 0) {
          val card = globalCards[idx]
          val offsetDp = (globalCards.lastIndex - idx) * 38
          val scale = 1f - idx * 0.045f
          Box(
            modifier =
              Modifier
                .padding(top = offsetDp.dp)
                .fillMaxWidth()
                .aspectRatio(5f / 3f)
                .graphicsLayer {
                  scaleX = scale
                  scaleY = scale
                  transformOrigin = TransformOrigin(0.5f, 0f)
                }
                .shadow(16.dp, RoundedCornerShape(18.dp))
                .clip(RoundedCornerShape(18.dp)),
          ) {
            CardFrontFace(card = card, receded = idx != 0, modifier = Modifier.fillMaxSize())
          }
        }
      }

      // Bottom adaptive global search & filter chips preview (Credit | Debit | Visa | Mastercard | Amex)
      Column(
        modifier =
          Modifier
            .align(Alignment.BottomCenter)
            .fillMaxWidth()
            .padding(horizontal = 18.dp, vertical = 18.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          listOf("Credit", "Debit", "Visa", "Mastercard", "Amex").forEachIndexed { idx, chip ->
            Box(
              modifier =
                Modifier
                  .height(34.dp)
                  .clip(CircleShape)
                  .background(if (idx == 0) colors.primaryAction else colors.raised)
                  .padding(horizontal = 14.dp),
              contentAlignment = Alignment.Center,
            ) {
              Text(
                text = chip,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Medium,
                color = if (idx == 0) colors.onPrimaryAction else colors.textPrimary,
              )
            }
          }
        }

        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Box(
            modifier =
              Modifier
                .weight(1f)
                .height(48.dp)
                .clip(CircleShape)
                .background(colors.raised)
                .padding(horizontal = 16.dp),
            contentAlignment = Alignment.CenterStart,
          ) {
            Text(
              text = "Search bank, network, or last 4",
              fontSize = 14.sp,
              color = colors.textMuted,
            )
          }
          Box(
            modifier =
              Modifier
                .size(48.dp)
                .clip(CircleShape)
                .background(colors.raised),
            contentAlignment = Alignment.Center,
          ) {
            Icon(
              imageVector = DeckIcons.Close,
              contentDescription = null,
              tint = colors.textPrimary,
              modifier = Modifier.size(16.dp),
            )
          }
        }
      }
    }
  }
}

@Preview(
  name = "49. Launcher Icon — Light / Dark / Monochrome / Header Sizes",
  showBackground = true,
  widthDp = 390,
  heightDp = 780,
)
@Composable
fun AppIconLightAndDarkShowcasePreview() {
  val lightBg = Color(0xFFFFFFFF)
  val darkGrad =
    Brush.radialGradient(
      colors = listOf(Color(0xFF242936), Color(0xFF161922), Color(0xFF0D0E13)),
    )

  Column(
    modifier =
      Modifier
        .fillMaxSize()
        .background(Color(0xFF0E0F13))
        .padding(20.dp),
    verticalArrangement = Arrangement.spacedBy(18.dp),
  ) {
    Text(
      text = "WalletDeck App Icon — Real Sizes",
      fontSize = 18.sp,
      fontWeight = FontWeight.SemiBold,
      color = Color.White,
    )

    // Light vs Dark Play Store / Adaptive Showcase (120dp)
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
      Column(
        modifier = Modifier.weight(1f),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Box(
          modifier =
            Modifier
              .size(120.dp)
              .shadow(10.dp, RoundedCornerShape(28.dp))
              .clip(RoundedCornerShape(28.dp))
              .background(lightBg),
          contentAlignment = Alignment.Center,
        ) {
          Image(
            painter = painterResource(id = R.drawable.ic_launcher_foreground_img),
            contentDescription = "Light icon",
            contentScale = ContentScale.Fit,
            modifier = Modifier.size(180.dp),
          )
        }
        Text("Plain White Launcher", fontSize = 12.sp, color = Color(0xFF9EA2AF))
      }

      Column(
        modifier = Modifier.weight(1f),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        DeckTheme(preference = ThemePreference.DARK, darkTone = DarkSurfaceTone.NEAR_DARK) {
          WalletBrandMedallion(sizeDp = 120.dp)
        }
        Text("Dark Splash / Lock", fontSize = 12.sp, color = Color(0xFF9EA2AF))
      }
    }

    // Android Home Screen 48dp / 56dp Circle & Material You Monochrome
    Column(
      modifier =
        Modifier
          .fillMaxWidth()
          .clip(RoundedCornerShape(18.dp))
          .background(Color(0xFF17181E))
          .padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      Text(
        text = "Android Launcher Masks (48dp – 56dp)",
        fontSize = 13.sp,
        fontWeight = FontWeight.Medium,
        color = Color(0xFF9EA2AF),
      )
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceAround,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
          Box(
            modifier = Modifier.size(52.dp).clip(CircleShape).background(lightBg),
            contentAlignment = Alignment.Center,
          ) {
            Image(
              painter = painterResource(id = R.drawable.ic_launcher_foreground_img),
              contentDescription = null,
              modifier = Modifier.size(78.dp),
            )
          }
          Text("Circle White", fontSize = 11.sp, color = Color(0xFF9EA2AF))
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
          Box(
            modifier = Modifier.size(52.dp).clip(CircleShape).background(darkGrad).border(0.8.dp, Color(0x1EFFFFFF), CircleShape),
            contentAlignment = Alignment.Center,
          ) {
            Image(
              painter = painterResource(id = R.drawable.ic_launcher_foreground_img),
              contentDescription = null,
              modifier = Modifier.size(58.dp),
            )
          }
          Text("Circle Dark", fontSize = 11.sp, color = Color(0xFF9EA2AF))
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
          Box(
            modifier = Modifier.size(52.dp).clip(CircleShape).background(Color(0xFF2B2E38)),
            contentAlignment = Alignment.Center,
          ) {
            Image(
              painter = painterResource(id = R.drawable.ic_launcher_monochrome),
              contentDescription = "Monochrome icon",
              colorFilter = androidx.compose.ui.graphics.ColorFilter.tint(Color(0xFFE0E5F2)),
              modifier = Modifier.size(58.dp),
            )
          }
          Text("Monochrome", fontSize = 11.sp, color = Color(0xFF9EA2AF))
        }
      }
    }

    // In-App 24dp Header Check (Dark vs Light)
    DeckTheme(preference = ThemePreference.DARK) {
      Box(
        modifier =
          Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(DeckPalette.colors.background),
      ) {
        WalletDeckTopHeader(onAddCard = {}, onOpenSettings = {})
      }
    }
    DeckTheme(preference = ThemePreference.LIGHT) {
      Box(
        modifier =
          Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(DeckPalette.colors.background),
      ) {
        WalletDeckTopHeader(onAddCard = {}, onOpenSettings = {})
      }
    }
  }
}

@Preview(
  name = "50. WalletDeck Pro — Dark Sheet (Clean v1)",
  showBackground = true,
  widthDp = 390,
  heightDp = 844,
)
@Composable
fun WalletDeckProSheetDarkPreview() {
  DeckTheme(
    preference = ThemePreference.DARK,
    darkTone = DarkSurfaceTone.NEAR_DARK,
  ) {
    Box(
      modifier =
        Modifier
          .fillMaxSize()
          .background(DeckPalette.colors.background),
      contentAlignment = Alignment.BottomCenter,
    ) {
      Box(
        modifier =
          Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
            .background(DeckPalette.colors.surface)
            .border(
              width = 0.8.dp,
              color = DeckPalette.colors.hairline,
              shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
            ),
      ) {
        WalletDeckProSheetContent(
          userCardsCount = 6,
          freeCardLimit = 6,
          trigger = ProPaywallTrigger.CARD_LIMIT,
          selectedPlan = WalletDeckProPlan.LIFETIME,
          lifetimePriceLabel = "$9.99",
          footerProviderText = "Billed via Google Play",
        )
      }
    }
  }
}

@Preview(
  name = "51. WalletDeck Pro — Light Sheet (Clean v1 + INR)",
  showBackground = true,
  widthDp = 390,
  heightDp = 844,
)
@Composable
fun WalletDeckProSheetLightPreview() {
  DeckTheme(
    preference = ThemePreference.LIGHT,
  ) {
    Box(
      modifier =
        Modifier
          .fillMaxSize()
          .background(DeckPalette.colors.background),
      contentAlignment = Alignment.BottomCenter,
    ) {
      Box(
        modifier =
          Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
            .background(DeckPalette.colors.surface)
            .border(
              width = 0.8.dp,
              color = DeckPalette.colors.hairline,
              shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
            ),
      ) {
        WalletDeckProSheetContent(
          userCardsCount = 3,
          freeCardLimit = 6,
          trigger = ProPaywallTrigger.GENERAL,
          selectedPlan = WalletDeckProPlan.LIFETIME,
          lifetimePriceLabel = "₹499",
          footerProviderText = "Localized via Google Play",
        )
      }
    }
  }
}

@Preview(
  name = "52. EMV Chip Variations — Gold, Platinum & Titanium",
  showBackground = true,
  widthDp = 390,
  heightDp = 880,
)
@Composable
fun EmvChipVariationsPreview() {
  val sampleShowcase =
    listOf(
      CardItem(
        id = "chip-gold",
        nickname = "Amex Gold",
        issuer = "American Express",
        kind = CardKind.CREDIT,
        network = CardNetwork.AMEX,
        number = "378282246310005",
        holderName = "",
        expiry = "11/28",
        cvv = "",
        finishId = CardFinish.GOLD.id,
        patternId = CardPattern.PINSTRIPE.id,
      ),
      CardItem(
        id = "chip-platinum-metal",
        nickname = "Apple Platinum",
        issuer = "Goldman",
        kind = CardKind.CREDIT,
        network = CardNetwork.MASTERCARD,
        number = "5412780422194210",
        holderName = "",
        expiry = "09/29",
        cvv = "",
        finishId = CardFinish.SANDSTONE.id,
        patternId = CardPattern.PINSTRIPE.id,
      ),
      CardItem(
        id = "chip-navy",
        nickname = "Chase Sapphire",
        issuer = "Chase",
        kind = CardKind.CREDIT,
        network = CardNetwork.VISA,
        number = "4147202188904312",
        holderName = "",
        expiry = "08/29",
        cvv = "",
        finishId = CardFinish.NAVY_PRISM.id,
        patternId = CardPattern.PRISM.id,
      ),
      CardItem(
        id = "chip-emerald",
        nickname = "ICICI Emeralde",
        issuer = "ICICI",
        kind = CardKind.CREDIT,
        network = CardNetwork.VISA,
        number = "4315829011221560",
        holderName = "",
        expiry = "07/29",
        cvv = "",
        finishId = CardFinish.EMERALD.id,
        patternId = CardPattern.SMOOTH.id,
      ),
      CardItem(
        id = "chip-obsidian",
        nickname = "Black Obsidian",
        issuer = "HSBC",
        kind = CardKind.CREDIT,
        network = CardNetwork.MASTERCARD,
        number = "5244120089014216",
        holderName = "",
        expiry = "05/30",
        cvv = "",
        finishId = CardFinish.OBSIDIAN.id,
        patternId = CardPattern.SLASH.id,
      ),
      CardItem(
        id = "chip-rose",
        nickname = "Rose Titanium",
        issuer = "Monzo",
        kind = CardKind.DEBIT,
        network = CardNetwork.MASTERCARD,
        number = "5355221100997024",
        holderName = "",
        expiry = "03/29",
        cvv = "",
        finishId = CardFinish.ROSE_QUARTZ.id,
        patternId = CardPattern.WAVES.id,
      ),
    )

  DeckTheme(preference = ThemePreference.DARK, darkTone = DarkSurfaceTone.NEAR_DARK) {
    Column(
      modifier =
        Modifier
          .fillMaxSize()
          .background(DeckPalette.colors.background)
          .padding(horizontal = 16.dp, vertical = 16.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      Text(
        text = "Machined EMV Chip Finishes (Macro)",
        fontSize = 13.sp,
        fontWeight = FontWeight.SemiBold,
        color = DeckPalette.colors.textPrimary,
      )
      Row(
        modifier =
          Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(DeckPalette.colors.surface)
            .border(0.8.dp, DeckPalette.colors.hairline, RoundedCornerShape(16.dp))
            .padding(vertical = 14.dp, horizontal = 12.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        listOf(
          EmvChipTone.GOLD to "18k Gold",
          EmvChipTone.PLATINUM to "Platinum",
          EmvChipTone.TITANIUM to "Titanium",
        ).forEach { (tone, label) ->
          Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            EmvChip(tone = tone, width = 58.dp, height = 41.dp)
            Text(label, fontSize = 11.sp, color = DeckPalette.colors.textSecondary)
          }
        }
      }

      Text(
        text = "Matched Across Card Finishes",
        fontSize = 13.sp,
        fontWeight = FontWeight.SemiBold,
        color = DeckPalette.colors.textPrimary,
      )
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        sampleShowcase.chunked(2).forEach { pair ->
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            pair.forEach { card ->
              CardFrontFace(
                card = card,
                modifier =
                  Modifier
                    .weight(1f)
                    .aspectRatio(1.586f),
              )
            }
          }
        }
      }
    }
  }
}

@Preview(
  name = "53. Float over apps — 5-Float Counter States",
  showBackground = true,
  widthDp = 390,
  heightDp = 820,
)
@Composable
fun FloatCounterDockPreview() {
  val sampleCard = DemoSampleDeck.cards(WalletRegion.US).first()
  Column(
    modifier =
      Modifier
        .fillMaxSize()
        .background(Color(0xFF0E0F13))
        .padding(horizontal = 20.dp, vertical = 24.dp),
    verticalArrangement = Arrangement.spacedBy(20.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    DeckTheme(preference = ThemePreference.DARK, darkTone = DarkSurfaceTone.NEAR_DARK) {
      Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Text(
          text = "In-context flipped card · 3 free floats remaining",
          fontSize = 12.sp,
          color = DeckPalette.colors.textMuted,
        )
        CardBackFace(
          card = sampleCard,
          numberRevealed = true,
          copiedField = null,
          onToggleReveal = {},
          onCopyNumber = {},
          onEdit = {},
          onFlipFront = {},
          modifier =
            Modifier
              .fillMaxWidth()
              .aspectRatio(1.586f),
        )
        FloatOverAppsActionPill(
          isProLocked = false,
          onClick = {},
        )
      }
    }

    // Pro lock states (Dark & Light)
    DeckTheme(preference = ThemePreference.DARK, darkTone = DarkSurfaceTone.NEAR_DARK) {
      Column(
        modifier =
          Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(DeckPalette.colors.surface)
            .border(0.8.dp, DeckPalette.colors.hairline, RoundedCornerShape(16.dp))
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Text(
          text = "Dark · Pinned free vs Pro locked",
          fontSize = 12.sp,
          color = DeckPalette.colors.textSecondary,
        )
        FloatOverAppsActionPill(isProLocked = false, onClick = {})
        FloatOverAppsActionPill(isProLocked = true, onClick = {})
      }
    }

    DeckTheme(preference = ThemePreference.LIGHT) {
      Column(
        modifier =
          Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(DeckPalette.colors.background)
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Text(
          text = "Light · Pinned free vs Pro locked",
          fontSize = 12.sp,
          color = DeckPalette.colors.textSecondary,
        )
        FloatOverAppsActionPill(isProLocked = false, onClick = {})
        FloatOverAppsActionPill(isProLocked = true, onClick = {})
      }
    }
  }
}

@Preview(
  name = "55. Current Splash Screen — Light",
  showBackground = true,
  widthDp = 390,
  heightDp = 844,
)
@Composable
fun CurrentBrandSplashLightPreview() {
  DeckTheme(preference = ThemePreference.LIGHT) {
    WalletBrandLaunchSplash()
  }
}

@Preview(
  name = "56. Current Splash Screen — Dark",
  showBackground = true,
  widthDp = 390,
  heightDp = 844,
)
@Composable
fun CurrentBrandSplashDarkPreview() {
  DeckTheme(preference = ThemePreference.DARK, darkTone = DarkSurfaceTone.NEAR_DARK) {
    WalletBrandLaunchSplash()
  }
}

@Preview(
  name = "57. Current Lock Screen — Light",
  showBackground = true,
  widthDp = 390,
  heightDp = 844,
)
@Composable
fun CurrentLockScreenLightPreview() {
  DeckTheme(preference = ThemePreference.LIGHT) {
    LockScreen(error = null, onUnlock = {})
  }
}

@Preview(
  name = "58. Current Lock Screen — Dark",
  showBackground = true,
  widthDp = 390,
  heightDp = 844,
)
@Composable
fun CurrentLockScreenDarkPreview() {
  DeckTheme(preference = ThemePreference.DARK, darkTone = DarkSurfaceTone.NEAR_DARK) {
    LockScreen(error = null, onUnlock = {})
  }
}

@Preview(
  name = "59. Light Background Diff — Before (#E6E6E9) vs After (#F1F1F4)",
  showBackground = true,
  widthDp = 780,
  heightDp = 844,
)
@Composable
fun LightBackgroundComparisonPreview() {
  DeckTheme(preference = ThemePreference.LIGHT) {
    Row(modifier = Modifier.fillMaxSize()) {
      Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
        androidx.compose.runtime.CompositionLocalProvider(
          com.deck.wallet.ui.theme.LocalDeckColors provides
            com.deck.wallet.ui.theme.LightDeckColors.copy(background = Color(0xFFE6E6E9)),
        ) {
          LockScreen(error = null, onUnlock = {})
        }
        Text(
          text = "Before · #E6E6E9",
          fontSize = 12.sp,
          fontWeight = FontWeight.SemiBold,
          color = Color(0xFF545458),
          modifier =
            Modifier
              .align(Alignment.TopCenter)
              .padding(top = 24.dp),
        )
      }
      Box(
        modifier =
          Modifier
            .width(1.dp)
            .fillMaxHeight()
            .background(Color(0x22000000)),
      )
      Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
        LockScreen(error = null, onUnlock = {})
        Text(
          text = "After · #F1F1F4",
          fontSize = 12.sp,
          fontWeight = FontWeight.SemiBold,
          color = Color(0xFF545458),
          modifier =
            Modifier
              .align(Alignment.TopCenter)
              .padding(top = 24.dp),
        )
      }
    }
  }
}

@Preview(
  name = "60. Dark Background Diff — Before (#0E0F13) vs After (#09090B)",
  showBackground = true,
  widthDp = 780,
  heightDp = 844,
)
@Composable
fun DarkBackgroundComparisonPreview() {
  DeckTheme(preference = ThemePreference.DARK, darkTone = DarkSurfaceTone.NEAR_DARK) {
    Row(modifier = Modifier.fillMaxSize()) {
      Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
        androidx.compose.runtime.CompositionLocalProvider(
          com.deck.wallet.ui.theme.LocalDeckColors provides
            com.deck.wallet.ui.theme.NearDarkDeckColors.copy(background = Color(0xFF0E0F13)),
        ) {
          LockScreen(error = null, onUnlock = {})
        }
        Text(
          text = "Before · #0E0F13",
          fontSize = 12.sp,
          fontWeight = FontWeight.SemiBold,
          color = Color(0xFFA0A3AE),
          modifier =
            Modifier
              .align(Alignment.TopCenter)
              .padding(top = 24.dp),
        )
      }
      Box(
        modifier =
          Modifier
            .width(1.dp)
            .fillMaxHeight()
            .background(Color(0x26FFFFFF)),
      )
      Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
        LockScreen(error = null, onUnlock = {})
        Text(
          text = "After · #09090B",
          fontSize = 12.sp,
          fontWeight = FontWeight.SemiBold,
          color = Color(0xFFA0A3AE),
          modifier =
            Modifier
              .align(Alignment.TopCenter)
              .padding(top = 24.dp),
        )
      }
    }
  }
}

private data class GuidePreviewEntry(
  val icon: androidx.compose.ui.graphics.vector.ImageVector,
  val title: String,
  val body: String,
)

@Composable
private fun SettingsGuidePreviewScaffold(
  sheetTitle: String,
  intro: String?,
  items: List<GuidePreviewEntry>,
  footerActionLabel: String? = "Replay card guide",
) {
  DeckTheme(
    preference = ThemePreference.DARK,
    darkTone = DarkSurfaceTone.NEAR_DARK,
  ) {
    val colors = DeckPalette.colors
    Box(
      modifier =
        Modifier
          .fillMaxSize()
          .background(colors.background),
      contentAlignment = Alignment.BottomCenter,
    ) {
      Column(
        modifier =
          Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
            .background(colors.surface)
            .border(0.8.dp, colors.hairline, RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
            .padding(horizontal = 22.dp, vertical = 18.dp),
      ) {
        // Sheet header matching Settings sub-pages
        Row(
          modifier =
            Modifier
              .fillMaxWidth()
              .padding(bottom = 14.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Box(
              modifier =
                Modifier
                  .size(34.dp)
                  .clip(CircleShape)
                  .background(colors.chipSurface),
              contentAlignment = Alignment.Center,
            ) {
              Icon(
                imageVector = DeckIcons.ArrowLeft,
                contentDescription = "Back",
                tint = colors.textPrimary,
                modifier = Modifier.size(16.dp),
              )
            }
            Text(
              text = sheetTitle,
              fontSize = 19.sp,
              fontWeight = FontWeight.SemiBold,
              color = colors.textPrimary,
            )
          }

          Box(
            modifier =
              Modifier
                .size(34.dp)
                .clip(CircleShape)
                .background(colors.chipSurface),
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

        Column(
          modifier =
            Modifier
              .fillMaxWidth()
              .verticalScroll(rememberScrollState()),
          verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
          if (!intro.isNullOrBlank()) {
            Text(
              text = intro,
              fontSize = 13.sp,
              lineHeight = 18.sp,
              color = colors.textSecondary,
            )
          }

          Column(
            modifier =
              Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(colors.raised),
          ) {
            items.forEachIndexed { idx, entry ->
              if (idx > 0) {
                Box(
                  modifier =
                    Modifier
                      .fillMaxWidth()
                      .padding(start = 52.dp, end = 16.dp)
                      .height(0.7.dp)
                      .background(colors.hairline),
                )
              }
              Row(
                modifier =
                  Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Box(
                  modifier =
                    Modifier
                      .size(28.dp)
                      .clip(RoundedCornerShape(8.dp))
                      .background(colors.chipSurface),
                  contentAlignment = Alignment.Center,
                ) {
                  Icon(
                    imageVector = entry.icon,
                    contentDescription = null,
                    tint = colors.coral,
                    modifier = Modifier.size(15.dp),
                  )
                }
                Column(
                  modifier = Modifier.weight(1f),
                  verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                  Text(
                    text = entry.title,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                  Text(
                    text = entry.body,
                    fontSize = 12.sp,
                    color = colors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                }
              }
            }
          }

          if (!footerActionLabel.isNullOrBlank()) {
            Row(
              modifier =
                Modifier
                  .fillMaxWidth()
                  .clip(RoundedCornerShape(14.dp))
                  .background(colors.chipSurface)
                  .padding(horizontal = 16.dp, vertical = 12.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Text(
                text = footerActionLabel,
                fontSize = 13.5.sp,
                fontWeight = FontWeight.Medium,
                color = colors.textPrimary,
              )
              Icon(
                imageVector = DeckIcons.ArrowRight,
                contentDescription = null,
                tint = colors.textMuted,
                modifier = Modifier.size(15.dp),
              )
            }
          }
        }
      }
    }
  }
}

@Preview(
  name = "61A. Single Card · 1-Line Copy (6 Rows)",
  showBackground = true,
  widthDp = 390,
  heightDp = 844,
)
@Composable
fun SettingsGuideVariationAPreview() {
  SettingsGuidePreviewScaffold(
    sheetTitle = "How to use WalletDeck",
    intro = null,
    items =
      listOf(
        GuidePreviewEntry(
          icon = DeckIcons.Flip,
          title = "Tap to flip",
          body = "View card number, expiry, and CVV",
        ),
        GuidePreviewEntry(
          icon = DeckIcons.Copy,
          title = "Tap detail to copy",
          body = "Auto-clears clipboard after 45s",
        ),
        GuidePreviewEntry(
          icon = DeckIcons.PipWindow,
          title = "Float at checkout",
          body = "Keep details over other apps",
        ),
        GuidePreviewEntry(
          icon = DeckIcons.Search,
          title = "Search & filter",
          body = "Find by bank, card type, or network",
        ),
        GuidePreviewEntry(
          icon = DeckIcons.Camera,
          title = "Scan card cover",
          body = "Add real card photo offline",
        ),
        GuidePreviewEntry(
          icon = DeckIcons.Lock,
          title = "Private bank & backups",
          body = "PIN-locked Savings & .deck export",
        ),
      ),
    footerActionLabel = "Replay card guide",
  )
}

@Preview(
  name = "61B. Single Card · Ultra-Minimal (5 Rows)",
  showBackground = true,
  widthDp = 390,
  heightDp = 844,
)
@Composable
fun SettingsGuideVariationBPreview() {
  SettingsGuidePreviewScaffold(
    sheetTitle = "How to use",
    intro = null,
    items =
      listOf(
        GuidePreviewEntry(
          icon = DeckIcons.Flip,
          title = "Flip any card",
          body = "Tap once for number, CVV, or bank",
        ),
        GuidePreviewEntry(
          icon = DeckIcons.PipWindow,
          title = "Float over checkout",
          body = "Keep card visible while paying",
        ),
        GuidePreviewEntry(
          icon = DeckIcons.Copy,
          title = "One-tap copy",
          body = "Copies cleanly, clears in 45s",
        ),
        GuidePreviewEntry(
          icon = DeckIcons.Search,
          title = "Search your deck",
          body = "Filter bank, Credit, or Savings",
        ),
        GuidePreviewEntry(
          icon = DeckIcons.Camera,
          title = "Match physical cards",
          body = "Scan front cover art offline",
        ),
      ),
    footerActionLabel = "Replay walkthrough",
  )
}

@Composable
private fun SettingsSubpagePreviewHost(page: SettingsPage) {
  DeckTheme(
    preference = ThemePreference.DARK,
    darkTone = DarkSurfaceTone.NEAR_DARK,
  ) {
    Box(
      modifier =
        Modifier
          .fillMaxSize()
          .background(DeckPalette.colors.background),
      contentAlignment = Alignment.BottomCenter,
    ) {
      Box(
        modifier =
          Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
            .background(DeckPalette.colors.surface)
            .border(
              width = 0.8.dp,
              color = DeckPalette.colors.hairline,
              shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
            )
            .padding(top = 18.dp),
      ) {
        SettingsSheetContent(
          settings = AppSettings(viewMode = DeckViewMode.STACK, themePreference = ThemePreference.DARK),
          cards = DemoSampleDeck.cards(),
          biometricAvailable = true,
          onUpdateSettings = {},
          onReplayOnboarding = {},
          onClearAllCards = {},
          onDismiss = {},
          initialPage = page,
        )
      }
    }
  }
}

@Preview(name = "62. Settings · Region", showBackground = true, widthDp = 390, heightDp = 844)
@Composable
fun SettingsRegionSubpagePreview() = SettingsSubpagePreviewHost(SettingsPage.REGION)

@Preview(name = "63. Settings · Checkout & clipboard", showBackground = true, widthDp = 390, heightDp = 844)
@Composable
fun SettingsCheckoutSubpagePreview() = SettingsSubpagePreviewHost(SettingsPage.CHECKOUT)

@Preview(name = "64. Settings · Privacy & lock", showBackground = true, widthDp = 390, heightDp = 844)
@Composable
fun SettingsPrivacySubpagePreview() = SettingsSubpagePreviewHost(SettingsPage.PRIVACY)

@Preview(name = "65. Settings · Haptics & audio", showBackground = true, widthDp = 390, heightDp = 844)
@Composable
fun SettingsFeedbackSubpagePreview() = SettingsSubpagePreviewHost(SettingsPage.FEEDBACK)

@Preview(name = "66. Settings · Backup & data", showBackground = true, widthDp = 390, heightDp = 844)
@Composable
fun SettingsBackupSubpagePreview() = SettingsSubpagePreviewHost(SettingsPage.BACKUP)

@Preview(
  name = "67. Paywall Concept — Dark (Lifetime Hero)",
  showBackground = true,
  widthDp = 390,
  heightDp = 844,
)
@Composable
fun WalletDeckProInspiredDarkPreview() {
  DeckTheme(
    preference = ThemePreference.DARK,
    darkTone = DarkSurfaceTone.NEAR_DARK,
  ) {
    WalletDeckProSheetContent(
      userCardsCount = 6,
      freeCardLimit = 6,
      trigger = ProPaywallTrigger.GENERAL,
      lifetimePriceLabel = "$9.99",
      footerProviderText = "Billed via Google Play",
      modifier = Modifier.fillMaxSize(),
    )
  }
}

@Preview(
  name = "68. Paywall Concept — Light (Lifetime Hero INR)",
  showBackground = true,
  widthDp = 390,
  heightDp = 844,
)
@Composable
fun WalletDeckProInspiredLightPreview() {
  DeckTheme(preference = ThemePreference.LIGHT) {
    WalletDeckProSheetContent(
      userCardsCount = 6,
      freeCardLimit = 6,
      trigger = ProPaywallTrigger.GENERAL,
      lifetimePriceLabel = "₹499",
      footerProviderText = "Localized via Google Play",
      modifier = Modifier.fillMaxSize(),
    )
  }
}

@Preview(
  name = "69. Settings · About & Legal",
  showBackground = true,
  widthDp = 390,
  heightDp = 844,
)
@Composable
fun SettingsAboutLegalSubpagePreview() {
  SettingsGuidePreviewScaffold(
    sheetTitle = "About & legal",
    intro = "WalletDeck runs 100% offline with zero network access or third-party tracking.",
    items =
      listOf(
        GuidePreviewEntry(
          icon = DeckIcons.ShieldCheck,
          title = "Privacy Policy",
          body = "Zero internet permission · cards stay on device",
        ),
        GuidePreviewEntry(
          icon = DeckIcons.DeckMark,
          title = "Terms of Service",
          body = "License, offline backups & Google Play billing",
        ),
        GuidePreviewEntry(
          icon = DeckIcons.Edit,
          title = "Contact & support",
          body = "pruthvirajmane96@gmail.com",
        ),
        GuidePreviewEntry(
          icon = DeckIcons.SettingsCog,
          title = "App version",
          body = "WalletDeck v1.0.0 · Build 59",
        ),
      ),
    footerActionLabel = null,
  )
}

@Composable
private fun PaywallTrustStrip(
  pillars: List<Pair<String, String>>,
  dividerColor: Color,
) {
  val colors = DeckPalette.colors
  Row(
    modifier =
      Modifier
        .fillMaxWidth()
        .height(androidx.compose.foundation.layout.IntrinsicSize.Min)
        .padding(horizontal = 6.dp, vertical = 8.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    pillars.forEachIndexed { idx, (head, sub) ->
      if (idx > 0) {
        Box(
          modifier =
            Modifier
              .width(0.6.dp)
              .fillMaxHeight()
              .padding(vertical = 3.dp)
              .background(dividerColor),
        )
      }
      Column(
        modifier = Modifier.weight(1f),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp),
      ) {
        Text(
          text = head,
          fontSize = 12.5.sp,
          fontWeight = FontWeight.SemiBold,
          color = colors.textPrimary,
        )
        Text(
          text = sub,
          fontSize = 11.sp,
          color = colors.textMuted,
        )
      }
    }
  }
}

@Composable
private fun PaywallGoogleLegalFooter(providerHint: String) {
  val colors = DeckPalette.colors
  Column(
    modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.spacedBy(4.dp),
  ) {
    Text(
      text =
        buildAnnotatedString {
          append("One-time purchase will be charged to your Google Play account. By purchasing, you agree to our ")
          withStyle(
            SpanStyle(
              color = colors.textSecondary,
              fontWeight = FontWeight.Medium,
              textDecoration = TextDecoration.Underline,
            ),
          ) {
            append("Terms of Service")
          }
        },
      fontSize = 11.sp,
      lineHeight = 16.sp,
      color = colors.textMuted,
      textAlign = TextAlign.Center,
    )
    Text(
      text = "Restore purchase · $providerHint",
      fontSize = 11.sp,
      fontWeight = FontWeight.Medium,
      color = colors.textSecondary,
    )
  }
}

// Iteration 1: Sleek Dark-Steel / Metal Pass Cap + Bold Highlighted Feature Rows
@Composable
private fun PaywallIteration1MetalPass(
  dark: Boolean,
  priceLabel: String,
  providerHint: String,
) {
  DeckTheme(
    preference = if (dark) ThemePreference.DARK else ThemePreference.LIGHT,
    darkTone = DarkSurfaceTone.NEAR_DARK,
  ) {
    val colors = DeckPalette.colors
    val canvasBrush =
      if (dark) {
        Brush.verticalGradient(0f to Color(0xFF09090B), 1f to Color(0xFF121216))
      } else {
        Brush.verticalGradient(0f to Color(0xFFFFFFFF), 0.35f to Color(0xFFFFFFFF), 1f to Color(0xFFF5F5F7))
      }
    val accent = if (dark) colors.coral else Color(0xFFE04F22)
    val subColor = if (dark) Color(0xFFC5B4AC) else Color(0xFF5D534F)
    val dividerColor = if (dark) colors.hairline else Color(0xFFE1DDD9)
    val capBg = if (dark) Color(0xFF1D1E25) else Color(0xFF181920)
    val bodyBg = if (dark) colors.surface else Color.White

    Column(
      modifier =
        Modifier
          .fillMaxSize()
          .background(canvasBrush)
          .padding(start = 24.dp, end = 24.dp, top = 18.dp, bottom = 20.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
        Box(modifier = Modifier.size(34.dp), contentAlignment = Alignment.Center) {
          Icon(DeckIcons.Close, contentDescription = "Close", tint = colors.textSecondary, modifier = Modifier.size(15.dp))
        }
      }

      Image(
        painter = painterResource(id = R.drawable.walletdeck_emblem),
        contentDescription = null,
        contentScale = ContentScale.Fit,
        modifier = Modifier.padding(top = 4.dp, bottom = 10.dp).size(164.dp),
      )

      Text(
        text =
          buildAnnotatedString {
            withStyle(SpanStyle(fontWeight = FontWeight.Medium, color = colors.textPrimary)) {
              append("Your entire wallet, ")
            }
            withStyle(SpanStyle(fontWeight = FontWeight.SemiBold, color = accent)) {
              append("unlocked")
            }
          },
        fontSize = 27.sp,
        lineHeight = 31.sp,
        textAlign = TextAlign.Center,
      )

      Spacer(Modifier.height(8.dp))

      Text(
        text =
          buildAnnotatedString {
            append("Stop leaving cards behind. Keep ")
            withStyle(SpanStyle(fontWeight = FontWeight.SemiBold, color = colors.textPrimary)) {
              append("every bank, credit & debit card")
            }
            append(" ready offline.")
          },
        fontSize = 13.sp,
        lineHeight = 18.sp,
        color = subColor,
        textAlign = TextAlign.Center,
        modifier = Modifier.padding(horizontal = 8.dp),
      )

      Spacer(Modifier.height(14.dp))

      PaywallTrustStrip(
        pillars =
          listOf(
            "No Subscriptions" to "Pay once",
            "100% Offline" to "Zero network",
            "Device Lock" to "Biometric & PIN",
          ),
        dividerColor = dividerColor,
      )

      Spacer(Modifier.height(16.dp))

      // Metal Pass Card with sleek charcoal pass cap + crisp bolded rows
      Column(
        modifier =
          Modifier
            .fillMaxWidth()
            .shadow(if (dark) 0.dp else 6.dp, RoundedCornerShape(16.dp), ambientColor = Color(0x10000000), spotColor = Color(0x18000000))
            .clip(RoundedCornerShape(16.dp))
            .background(bodyBg)
            .border(0.8.dp, if (dark) colors.hairline else Color(0xFFE6E6EA), RoundedCornerShape(16.dp)),
      ) {
        Row(
          modifier =
            Modifier
              .fillMaxWidth()
              .background(capBg)
              .padding(horizontal = 16.dp, vertical = 13.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text("WalletDeck Pro", fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = Color.White)
            Text("One payment · All future updates", fontSize = 11.5.sp, color = Color(0xFFB3B6C2))
          }
          Box(
            modifier =
              Modifier
                .clip(CircleShape)
                .background(Color(0x28FF683B))
                .border(0.8.dp, Color(0x66FF683B), CircleShape)
                .padding(horizontal = 10.dp, vertical = 4.dp),
          ) {
            Text("Lifetime · No renewal", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFFFF855E))
          }
        }

        Column(
          modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 16.dp),
          verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
          listOf(
            Triple(DeckIcons.DeckMark, "Unlimited cards", " — add every Credit, Debit & Savings card"),
            Triple(DeckIcons.PipWindow, "Float any card", " — pin numbers over shopping & travel apps"),
            Triple(DeckIcons.Camera, "Scan physical covers", " — capture crisp front art offline"),
            Triple(DeckIcons.GridTiles, "Grid & List views", " — browse large wallets in one tap"),
          ).forEach { (icon, lead, rest) ->
            Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
              Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.padding(top = 2.dp).size(16.dp))
              Text(
                text =
                  buildAnnotatedString {
                    withStyle(SpanStyle(fontWeight = FontWeight.SemiBold, color = colors.textPrimary)) { append(lead) }
                    withStyle(SpanStyle(color = colors.textSecondary)) { append(rest) }
                  },
                fontSize = 13.5.sp,
                lineHeight = 18.5.sp,
              )
            }
          }
        }
      }

      Spacer(Modifier.weight(1f))

      Box(
        modifier =
          Modifier
            .fillMaxWidth()
            .height(52.dp)
            .clip(CircleShape)
            .background(colors.primaryAction),
        contentAlignment = Alignment.Center,
      ) {
        Text(
          text = "Unlock Lifetime · $priceLabel",
          style = TextStyle(fontFeatureSettings = "tnum"),
          fontSize = 15.5.sp,
          fontWeight = FontWeight.Bold,
          color = colors.onPrimaryAction,
        )
      }

      Spacer(Modifier.height(10.dp))
      PaywallGoogleLegalFooter(providerHint)
    }
  }
}

// Iteration 2: Unified Clean Card + Highlighted Inline Badges (Zero heavy banner strip)
@Preview(name = "70B. Paywall Iter 2 · Clean Card + Coral Price Pill", showBackground = true, widthDp = 390, heightDp = 844)
@Composable
fun PaywallIteration2CleanPillPreview() {
  DeckTheme(preference = ThemePreference.LIGHT) {
    val colors = DeckPalette.colors
    val accent = Color(0xFFE04F22)
    Column(
      modifier =
        Modifier
          .fillMaxSize()
          .background(Brush.verticalGradient(0f to Color.White, 0.35f to Color.White, 1f to Color(0xFFF4F4F7)))
          .padding(start = 24.dp, end = 24.dp, top = 18.dp, bottom = 20.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
        Box(modifier = Modifier.size(34.dp), contentAlignment = Alignment.Center) {
          Icon(DeckIcons.Close, contentDescription = "Close", tint = colors.textSecondary, modifier = Modifier.size(15.dp))
        }
      }

      Image(
        painter = painterResource(id = R.drawable.walletdeck_emblem),
        contentDescription = null,
        contentScale = ContentScale.Fit,
        modifier = Modifier.padding(top = 4.dp, bottom = 10.dp).size(164.dp),
      )

      Text(
        text =
          buildAnnotatedString {
            withStyle(SpanStyle(fontWeight = FontWeight.Medium, color = colors.textPrimary)) {
              append("Keep every card ")
            }
            withStyle(SpanStyle(fontWeight = FontWeight.SemiBold, color = accent)) {
              append("ready offline")
            }
          },
        fontSize = 27.sp,
        lineHeight = 31.sp,
        textAlign = TextAlign.Center,
      )

      Spacer(Modifier.height(8.dp))

      Text(
        text =
          buildAnnotatedString {
            append("Pay once on Google Play to unlock ")
            withStyle(SpanStyle(fontWeight = FontWeight.SemiBold, color = colors.textPrimary)) {
              append("all Pro features")
            }
            append(" with zero recurring fees")
          },
        fontSize = 13.sp,
        lineHeight = 18.sp,
        color = colors.textSecondary,
        textAlign = TextAlign.Center,
        modifier = Modifier.padding(horizontal = 8.dp),
      )

      Spacer(Modifier.height(14.dp))

      PaywallTrustStrip(
        pillars =
          listOf(
            "Zero Network" to "No cloud sync",
            "Fingerprint" to "Private vault",
            "One Payment" to "Never expires",
          ),
        dividerColor = Color(0xFFE0DDE3),
      )

      Spacer(Modifier.height(16.dp))

      // Clean white card with header row + coral price badge + highlighted benefits
      Column(
        modifier =
          Modifier
            .fillMaxWidth()
            .shadow(4.dp, RoundedCornerShape(16.dp), ambientColor = Color(0x0C000000), spotColor = Color(0x14000000))
            .clip(RoundedCornerShape(16.dp))
            .background(Color.White)
            .border(0.8.dp, Color(0xFFE8E8EE), RoundedCornerShape(16.dp))
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text("WalletDeck Pro · Lifetime", fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = colors.textPrimary)
            Text("Everything included forever", fontSize = 12.sp, color = colors.textMuted)
          }
          Box(
            modifier =
              Modifier
                .clip(CircleShape)
                .background(colors.coralTint)
                .border(0.8.dp, accent.copy(alpha = 0.35f), CircleShape)
                .padding(horizontal = 12.dp, vertical = 5.dp),
          ) {
            Text(
              text = "₹499 once",
              style = TextStyle(fontFeatureSettings = "tnum"),
              fontSize = 13.sp,
              fontWeight = FontWeight.SemiBold,
              color = accent,
            )
          }
        }

        Box(modifier = Modifier.fillMaxWidth().height(0.8.dp).background(colors.hairline))

        listOf(
          Triple(DeckIcons.DeckMark, "Unlimited cards", " — beyond 6 free Credit & Savings slots"),
          Triple(DeckIcons.PipWindow, "Float any card", " — overlay numbers while paying anywhere"),
          Triple(DeckIcons.Camera, "Scan card covers", " — crop physical card photos on-device"),
          Triple(DeckIcons.GridTiles, "Grid & List views", " — organize large decks effortlessly"),
        ).forEach { (icon, lead, rest) ->
          Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.padding(top = 2.dp).size(16.dp))
            Text(
              text =
                buildAnnotatedString {
                  withStyle(SpanStyle(fontWeight = FontWeight.SemiBold, color = accent)) { append(lead) }
                  withStyle(SpanStyle(color = colors.textPrimary)) { append(rest) }
                },
              fontSize = 13.5.sp,
              lineHeight = 18.5.sp,
            )
          }
        }
      }

      Spacer(Modifier.weight(1f))

      Box(
        modifier =
          Modifier
            .fillMaxWidth()
            .height(52.dp)
            .clip(CircleShape)
            .background(colors.primaryAction),
        contentAlignment = Alignment.Center,
      ) {
        Text(
          text = "Get WalletDeck Pro · ₹499",
          style = TextStyle(fontFeatureSettings = "tnum"),
          fontSize = 15.5.sp,
          fontWeight = FontWeight.Bold,
          color = colors.onPrimaryAction,
        )
      }

      Spacer(Modifier.height(10.dp))
      PaywallGoogleLegalFooter("Localized via Google Play")
    }
  }
}

// Iteration 3: Warm Tonal Coral Split Card + High-Contrast Editorial Highlights
@Preview(name = "70C. Paywall Iter 3 · Tonal Coral Split Card", showBackground = true, widthDp = 390, heightDp = 844)
@Composable
fun PaywallIteration3TonalSplitPreview() {
  DeckTheme(preference = ThemePreference.LIGHT) {
    val colors = DeckPalette.colors
    val accent = Color(0xFFE04F22)
    Column(
      modifier =
        Modifier
          .fillMaxSize()
          .background(Brush.verticalGradient(0f to Color.White, 0.35f to Color.White, 1f to Color(0xFFF6F5F3)))
          .padding(start = 24.dp, end = 24.dp, top = 18.dp, bottom = 20.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
        Box(modifier = Modifier.size(34.dp), contentAlignment = Alignment.Center) {
          Icon(DeckIcons.Close, contentDescription = "Close", tint = colors.textSecondary, modifier = Modifier.size(15.dp))
        }
      }

      Image(
        painter = painterResource(id = R.drawable.walletdeck_emblem),
        contentDescription = null,
        contentScale = ContentScale.Fit,
        modifier = Modifier.padding(top = 4.dp, bottom = 10.dp).size(164.dp),
      )

      Text(
        text =
          buildAnnotatedString {
            withStyle(SpanStyle(fontWeight = FontWeight.Medium, color = colors.textPrimary)) {
              append("All your cards,\n")
            }
            withStyle(SpanStyle(fontWeight = FontWeight.SemiBold, color = accent)) {
              append("one offline pass")
            }
          },
        fontSize = 27.sp,
        lineHeight = 32.sp,
        textAlign = TextAlign.Center,
      )

      Spacer(Modifier.height(8.dp))

      Text(
        text =
          buildAnnotatedString {
            append("Built for ")
            withStyle(SpanStyle(fontWeight = FontWeight.SemiBold, color = colors.textPrimary)) {
              append("fast checkout & zero cloud tracking")
            }
            append(". Unlock everything with a single purchase.")
          },
        fontSize = 13.sp,
        lineHeight = 18.sp,
        color = Color(0xFF6B4C40),
        textAlign = TextAlign.Center,
        modifier = Modifier.padding(horizontal = 8.dp),
      )

      Spacer(Modifier.height(14.dp))

      PaywallTrustStrip(
        pillars =
          listOf(
            "Pay Once" to "Lifetime access",
            "0 Trackers" to "No internet",
            "Pin & Float" to "Any checkout app",
          ),
        dividerColor = Color(0xFFE4DAD4),
      )

      Spacer(Modifier.height(14.dp))

      // Warm tonal coral-tinted header card (soft, modern alternative to flat solid orange block)
      Column(
        modifier =
          Modifier
            .fillMaxWidth()
            .shadow(5.dp, RoundedCornerShape(16.dp), ambientColor = Color(0x10CC5518), spotColor = Color(0x14000000))
            .clip(RoundedCornerShape(16.dp))
            .background(Color.White)
            .border(1.dp, Color(0x38E04F22), RoundedCornerShape(16.dp)),
      ) {
        Row(
          modifier =
            Modifier
              .fillMaxWidth()
              .background(Color(0xFFFFF1EC))
              .padding(horizontal = 16.dp, vertical = 12.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
              text = "Everything Pro Unlocks",
              fontSize = 14.5.sp,
              fontWeight = FontWeight.SemiBold,
              color = Color(0xFF7D270C),
            )
            Text(
              text = "One-time purchase · Keeps every future update",
              fontSize = 11.5.sp,
              color = Color(0xFF9C4B30),
            )
          }
          Text(
            text = "₹499",
            style = TextStyle(fontFeatureSettings = "tnum"),
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            color = accent,
          )
        }

        Box(modifier = Modifier.fillMaxWidth().height(0.8.dp).background(Color(0x22E04F22)))

        Column(
          modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 15.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          listOf(
            Triple(DeckIcons.DeckMark, "Unlimited Credit & Savings cards", " in your deck"),
            Triple(DeckIcons.PipWindow, "Float any card", " at checkout over food, cab & shopping apps"),
            Triple(DeckIcons.Camera, "Scan physical card covers", " privately with your phone camera"),
            Triple(DeckIcons.GridTiles, "Grid & List views", " for instant large-deck browsing"),
          ).forEach { (icon, boldPart, normalPart) ->
            Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
              Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.padding(top = 2.dp).size(16.dp))
              Text(
                text =
                  buildAnnotatedString {
                    withStyle(SpanStyle(fontWeight = FontWeight.SemiBold, color = colors.textPrimary)) { append(boldPart) }
                    withStyle(SpanStyle(color = colors.textSecondary)) { append(normalPart) }
                  },
                fontSize = 13.5.sp,
                lineHeight = 18.sp,
              )
            }
          }
        }
      }

      Spacer(Modifier.weight(1f))

      Box(
        modifier =
          Modifier
            .fillMaxWidth()
            .height(52.dp)
            .clip(CircleShape)
            .background(colors.primaryAction),
        contentAlignment = Alignment.Center,
      ) {
        Text(
          text = "Unlock Lifetime Access · ₹499",
          style = TextStyle(fontFeatureSettings = "tnum"),
          fontSize = 15.5.sp,
          fontWeight = FontWeight.Bold,
          color = colors.onPrimaryAction,
        )
      }

      Spacer(Modifier.height(10.dp))
      PaywallGoogleLegalFooter("Localized via Google Play")
    }
  }
}

@Preview(name = "70A. Paywall Iter 1 · Leather Metal Pass (Light)", showBackground = true, widthDp = 390, heightDp = 844)
@Composable
fun PaywallIteration1LightPreview() =
  PaywallIteration1MetalPass(dark = false, priceLabel = "₹499", providerHint = "Localized via Google Play")

@Preview(name = "70D. Paywall Iter 1 · Leather Metal Pass (Dark)", showBackground = true, widthDp = 390, heightDp = 844)
@Composable
fun PaywallIteration1DarkPreview() =
  PaywallIteration1MetalPass(dark = true, priceLabel = "$9.99", providerHint = "Billed via Google Play")

@Preview(name = "71. Paywall · Surgical Polish on Your Draft (Light)", showBackground = true, widthDp = 390, heightDp = 844)
@Composable
fun PaywallSurgicalPolishPreview() {
  DeckTheme(preference = ThemePreference.LIGHT) {
    val colors = DeckPalette.colors
    val accent = Color(0xFFE04F22)
    val bannerOrange = Color(0xFFCC5518)
    Column(
      modifier =
        Modifier
          .fillMaxSize()
          .background(Brush.verticalGradient(0.0f to Color.White, 0.33f to Color.White, 1.0f to Color(0xFFF6F6F6)))
          .padding(start = 24.dp, end = 24.dp, top = 18.dp, bottom = 22.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
        Box(modifier = Modifier.size(34.dp), contentAlignment = Alignment.Center) {
          Icon(DeckIcons.Close, contentDescription = "Close", tint = colors.textSecondary, modifier = Modifier.size(15.dp))
        }
      }

      Box(modifier = Modifier.padding(top = 12.dp, bottom = 16.dp).size(188.dp), contentAlignment = Alignment.Center) {
        Image(
          painter = painterResource(id = R.drawable.walletdeck_emblem),
          contentDescription = null,
          contentScale = ContentScale.Fit,
          modifier = Modifier.size(188.dp),
        )
      }

      Text(
        text =
          buildAnnotatedString {
            withStyle(SpanStyle(fontWeight = FontWeight.Medium, color = colors.textPrimary)) {
              append("Own your wallet ")
            }
            withStyle(SpanStyle(fontWeight = FontWeight.SemiBold, color = accent)) {
              append("forever")
            }
          },
        fontSize = 28.sp,
        lineHeight = 32.sp,
        textAlign = TextAlign.Center,
      )

      Spacer(Modifier.height(8.dp))

      Text(
        text =
          buildAnnotatedString {
            append("One-time upgrade for ")
            withStyle(SpanStyle(fontWeight = FontWeight.SemiBold, color = Color(0xFF4F1703))) {
              append("unlimited cards")
            }
            append(", checkout float, and custom scanned covers")
          },
        fontSize = 13.sp,
        lineHeight = 18.sp,
        color = Color(0xFF752205),
        textAlign = TextAlign.Center,
        modifier = Modifier.padding(horizontal = 8.dp),
      )

      Spacer(Modifier.height(22.dp))

      PaywallTrustStrip(
        pillars =
          listOf(
            "100% Offline" to "Zero network",
            "Device Lock" to "Biometric & PIN",
            "Pay Once" to "Keep forever",
          ),
        dividerColor = Color(0xFFDFD6CD),
      )

      Spacer(Modifier.height(22.dp))

      // Exact clean 12dp split card — refined banner copy without price duplication + crisp bolded single-line rows
      Column(
        modifier =
          Modifier
            .fillMaxWidth()
            .shadow(4.dp, RoundedCornerShape(12.dp), ambientColor = Color(0x0D000000), spotColor = Color(0x14000000))
            .clip(RoundedCornerShape(12.dp))
            .background(Color.White),
      ) {
        Row(
          modifier =
            Modifier
              .fillMaxWidth()
              .background(bannerOrange)
              .padding(horizontal = 16.dp, vertical = 12.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
              text = "WalletDeck Pro",
              fontSize = 14.5.sp,
              fontWeight = FontWeight.SemiBold,
              color = Color.White,
            )
            Text(
              text = "Pay once · Keep every future update",
              fontSize = 11.5.sp,
              color = Color.White.copy(alpha = 0.88f),
            )
          }
          Box(
            modifier =
              Modifier
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.20f))
                .padding(horizontal = 10.dp, vertical = 4.dp),
          ) {
            Text(
              text = "Lifetime",
              fontSize = 11.sp,
              fontWeight = FontWeight.SemiBold,
              color = Color.White,
            )
          }
        }

        Column(
          modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 20.dp),
          verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
          listOf(
            Triple(DeckIcons.DeckMark, "Unlimited ", "Credit & Savings cards"),
            Triple(DeckIcons.PipWindow, "Float any card ", "over checkout apps"),
            Triple(DeckIcons.Camera, "Scan unlimited ", "physical card covers"),
          ).forEach { (icon, boldPart, normalPart) ->
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
              Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(16.dp))
              Text(
                text =
                  buildAnnotatedString {
                    withStyle(SpanStyle(fontWeight = FontWeight.SemiBold, color = colors.textPrimary)) { append(boldPart) }
                    withStyle(SpanStyle(color = colors.textPrimary)) { append(normalPart) }
                  },
                fontSize = 14.5.sp,
              )
            }
          }
        }
      }

      Spacer(Modifier.weight(1f))

      Box(
        modifier =
          Modifier
            .fillMaxWidth()
            .height(52.dp)
            .clip(CircleShape)
            .background(colors.primaryAction),
        contentAlignment = Alignment.Center,
      ) {
        Text(
          text = "Unlock Lifetime · ₹499",
          style = TextStyle(fontFeatureSettings = "tnum"),
          fontSize = 15.5.sp,
          fontWeight = FontWeight.Bold,
          color = colors.onPrimaryAction,
        )
      }

      Spacer(Modifier.height(12.dp))
      PaywallGoogleLegalFooter("Localized via Google Play")
    }
  }
}

@Composable
private fun PaywallCvpRow(
  icon: androidx.compose.ui.graphics.vector.ImageVector,
  accent: Color,
  boldText: String,
  restText: String,
) {
  val colors = DeckPalette.colors
  Row(
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    Icon(
      imageVector = icon,
      contentDescription = null,
      tint = accent,
      modifier = Modifier.size(16.dp),
    )
    Text(
      text =
        buildAnnotatedString {
          withStyle(SpanStyle(fontWeight = FontWeight.SemiBold, color = colors.textPrimary)) {
            append(boldText)
          }
          withStyle(SpanStyle(color = colors.textSecondary)) {
            append(restText)
          }
        },
      fontSize = 13.5.sp,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
    )
  }
}

@Composable
private fun PaywallBoldTrustStrip(
  pillars: List<Pair<String, String>>,
  dividerColor: Color,
) {
  val colors = DeckPalette.colors
  Row(
    modifier =
      Modifier
        .fillMaxWidth()
        .height(androidx.compose.foundation.layout.IntrinsicSize.Min)
        .padding(horizontal = 4.dp, vertical = 6.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    pillars.forEachIndexed { idx, (head, sub) ->
      if (idx > 0) {
        Box(
          modifier =
            Modifier
              .width(0.7.dp)
              .fillMaxHeight()
              .padding(vertical = 3.dp)
              .background(dividerColor),
        )
      }
      Column(
        modifier = Modifier.weight(1f),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp),
      ) {
        Text(
          text = head,
          fontSize = 14.sp,
          fontWeight = FontWeight.Bold,
          color = colors.textPrimary,
        )
        Text(
          text = sub,
          fontSize = 11.sp,
          color = colors.textMuted,
        )
      }
    }
  }
}

// Variation A: Pure CVP Card (No orange header at all) + Bold 14sp Trust Strip
@Composable
private fun PaywallPureCvpShowcase(
  dark: Boolean,
  priceLabel: String,
  providerHint: String,
) {
  DeckTheme(
    preference = if (dark) ThemePreference.DARK else ThemePreference.LIGHT,
    darkTone = DarkSurfaceTone.NEAR_DARK,
  ) {
    val colors = DeckPalette.colors
    val accent = if (dark) colors.coral else Color(0xFFE04F22)
    val canvasBrush =
      if (dark) {
        Brush.verticalGradient(0f to Color(0xFF09090B), 1f to Color(0xFF121216))
      } else {
        Brush.verticalGradient(0f to Color.White, 0.35f to Color.White, 1f to Color(0xFFF6F6F6))
      }
    val subColor = if (dark) Color(0xFFC8B4AC) else Color(0xFF6B321C)
    val dividerColor = if (dark) colors.hairline else Color(0xFFDFD6CD)
    val cardBg = if (dark) colors.surface else Color.White

    Column(
      modifier =
        Modifier
          .fillMaxSize()
          .background(canvasBrush)
          .padding(start = 24.dp, end = 24.dp, top = 16.dp, bottom = 20.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
        Box(modifier = Modifier.size(32.dp), contentAlignment = Alignment.Center) {
          Icon(DeckIcons.Close, contentDescription = "Close", tint = colors.textSecondary, modifier = Modifier.size(15.dp))
        }
      }

      Image(
        painter = painterResource(id = R.drawable.walletdeck_emblem),
        contentDescription = null,
        contentScale = ContentScale.Fit,
        modifier = Modifier.padding(top = 4.dp, bottom = 12.dp).size(182.dp),
      )

      Text(
        text =
          buildAnnotatedString {
            withStyle(SpanStyle(fontWeight = FontWeight.Medium, color = colors.textPrimary)) {
              append("Your whole wallet, ")
            }
            withStyle(SpanStyle(fontWeight = FontWeight.SemiBold, color = accent)) {
              append("unlocked")
            }
          },
        fontSize = 27.sp,
        lineHeight = 31.sp,
        textAlign = TextAlign.Center,
      )

      Spacer(Modifier.height(6.dp))

      Text(
        text =
          buildAnnotatedString {
            withStyle(SpanStyle(fontWeight = FontWeight.SemiBold, color = colors.textPrimary)) {
              append("Pay once")
            }
            append(" to remove card limits, float any card at checkout, and scan physical covers.")
          },
        fontSize = 13.sp,
        lineHeight = 18.sp,
        color = subColor,
        textAlign = TextAlign.Center,
        modifier = Modifier.padding(horizontal = 6.dp),
      )

      Spacer(Modifier.height(18.dp))

      PaywallBoldTrustStrip(
        pillars =
          listOf(
            "100% Offline" to "Zero network",
            "Device Lock" to "Biometric & PIN",
            "Pay Once" to "Keep forever",
          ),
        dividerColor = dividerColor,
      )

      Spacer(Modifier.height(18.dp))

      // Pure compact CVP card — zero orange banner box
      Column(
        modifier =
          Modifier
            .fillMaxWidth()
            .shadow(if (dark) 0.dp else 5.dp, RoundedCornerShape(14.dp), ambientColor = Color(0x0D000000), spotColor = Color(0x14000000))
            .clip(RoundedCornerShape(14.dp))
            .background(cardBg)
            .border(0.8.dp, if (dark) colors.hairline else Color(0xFFE7E5E4), RoundedCornerShape(14.dp))
            .padding(horizontal = 18.dp, vertical = 18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
      ) {
        PaywallCvpRow(DeckIcons.DeckMark, accent, "Unlimited cards ", "— Credit, Debit & Savings")
        PaywallCvpRow(DeckIcons.PipWindow, accent, "Float at checkout ", "— pin details over any app")
        PaywallCvpRow(DeckIcons.Camera, accent, "Real card scans ", "— match your physical cards")
        PaywallCvpRow(DeckIcons.GridTiles, accent, "Grid & List views ", "— switch layouts anytime")
      }

      Spacer(Modifier.weight(1f))

      Box(
        modifier =
          Modifier
            .fillMaxWidth()
            .height(52.dp)
            .clip(CircleShape)
            .background(colors.primaryAction),
        contentAlignment = Alignment.Center,
      ) {
        Text(
          text = "Unlock Lifetime · $priceLabel",
          style = TextStyle(fontFeatureSettings = "tnum"),
          fontSize = 15.5.sp,
          fontWeight = FontWeight.Bold,
          color = colors.onPrimaryAction,
        )
      }

      Spacer(Modifier.height(10.dp))
      PaywallGoogleLegalFooter(providerHint)
    }
  }
}

@Preview(name = "72A. Pure CVP Card · No Orange Box (Light)", showBackground = true, widthDp = 390, heightDp = 844)
@Composable
fun PaywallPureCvpLightPreview() =
  PaywallPureCvpShowcase(dark = false, priceLabel = "₹499", providerHint = "Localized via Google Play")

@Preview(name = "72D. Pure CVP Card · No Orange Box (Dark)", showBackground = true, widthDp = 390, heightDp = 844)
@Composable
fun PaywallPureCvpDarkPreview() =
  PaywallPureCvpShowcase(dark = true, priceLabel = "$9.99", providerHint = "Billed via Google Play")

// Variation B: Compact Pro Pill Tab + Crisp 3-Row CVP + Checkout-Focused Copy
@Preview(name = "72B. Compact Coral Pill + Tight 3-Row CVP", showBackground = true, widthDp = 390, heightDp = 844)
@Composable
fun PaywallCompactPillCvpPreview() {
  DeckTheme(preference = ThemePreference.LIGHT) {
    val colors = DeckPalette.colors
    val accent = Color(0xFFE04F22)
    Column(
      modifier =
        Modifier
          .fillMaxSize()
          .background(Brush.verticalGradient(0f to Color.White, 0.35f to Color.White, 1f to Color(0xFFF6F6F6)))
          .padding(start = 24.dp, end = 24.dp, top = 16.dp, bottom = 20.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
        Box(modifier = Modifier.size(32.dp), contentAlignment = Alignment.Center) {
          Icon(DeckIcons.Close, contentDescription = "Close", tint = colors.textSecondary, modifier = Modifier.size(15.dp))
        }
      }

      Image(
        painter = painterResource(id = R.drawable.walletdeck_emblem),
        contentDescription = null,
        contentScale = ContentScale.Fit,
        modifier = Modifier.padding(top = 4.dp, bottom = 12.dp).size(182.dp),
      )

      Text(
        text =
          buildAnnotatedString {
            withStyle(SpanStyle(fontWeight = FontWeight.Medium, color = colors.textPrimary)) {
              append("Checkout faster, ")
            }
            withStyle(SpanStyle(fontWeight = FontWeight.SemiBold, color = accent)) {
              append("zero limits")
            }
          },
        fontSize = 27.sp,
        lineHeight = 31.sp,
        textAlign = TextAlign.Center,
      )

      Spacer(Modifier.height(6.dp))

      Text(
        text =
          buildAnnotatedString {
            append("Keep every card ")
            withStyle(SpanStyle(fontWeight = FontWeight.SemiBold, color = colors.textPrimary)) {
              append("one tap away")
            }
            append(" with floating checkout windows and offline cover scans.")
          },
        fontSize = 13.sp,
        lineHeight = 18.sp,
        color = Color(0xFF6B321C),
        textAlign = TextAlign.Center,
        modifier = Modifier.padding(horizontal = 6.dp),
      )

      Spacer(Modifier.height(18.dp))

      PaywallBoldTrustStrip(
        pillars =
          listOf(
            "100% Offline" to "Zero network",
            "Device Lock" to "Biometric & PIN",
            "Pay Once" to "No renewals",
          ),
        dividerColor = Color(0xFFDFD6CD),
      )

      Spacer(Modifier.height(18.dp))

      // Compact inset card with small coral tag inside top-left
      Column(
        modifier =
          Modifier
            .fillMaxWidth()
            .shadow(4.dp, RoundedCornerShape(14.dp), ambientColor = Color(0x0D000000), spotColor = Color(0x14000000))
            .clip(RoundedCornerShape(14.dp))
            .background(Color.White)
            .border(0.8.dp, Color(0xFFEAE7E4), RoundedCornerShape(14.dp))
            .padding(horizontal = 18.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(13.dp),
      ) {
        Box(
          modifier =
            Modifier
              .clip(CircleShape)
              .background(Color(0xFFCC5518))
              .padding(horizontal = 10.dp, vertical = 4.dp),
        ) {
          Text(
            text = "Included with Pro",
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            color = Color.White,
          )
        }

        PaywallCvpRow(DeckIcons.DeckMark, accent, "Unlimited cards ", "past the 6-card cap")
        PaywallCvpRow(DeckIcons.PipWindow, accent, "Float any card ", "over shopping & travel apps")
        PaywallCvpRow(DeckIcons.Camera, accent, "Scan real card art ", "+ Grid & List layouts")
      }

      Spacer(Modifier.weight(1f))

      Box(
        modifier =
          Modifier
            .fillMaxWidth()
            .height(52.dp)
            .clip(CircleShape)
            .background(colors.primaryAction),
        contentAlignment = Alignment.Center,
      ) {
        Text(
          text = "Unlock Lifetime for ₹499",
          style = TextStyle(fontFeatureSettings = "tnum"),
          fontSize = 15.5.sp,
          fontWeight = FontWeight.Bold,
          color = colors.onPrimaryAction,
        )
      }

      Spacer(Modifier.height(10.dp))
      PaywallGoogleLegalFooter("Localized via Google Play")
    }
  }
}

// Variation C: Slimmer Centered Coral Banner ("What Pro Unlocks") + Tighter Spacing
@Preview(name = "72C. Slim Compact Header + Tight CVP", showBackground = true, widthDp = 390, heightDp = 844)
@Composable
fun PaywallSlimHeaderCvpPreview() {
  DeckTheme(preference = ThemePreference.LIGHT) {
    val colors = DeckPalette.colors
    val accent = Color(0xFFE04F22)
    Column(
      modifier =
        Modifier
          .fillMaxSize()
          .background(Brush.verticalGradient(0f to Color.White, 0.35f to Color.White, 1f to Color(0xFFF6F6F6)))
          .padding(start = 24.dp, end = 24.dp, top = 16.dp, bottom = 20.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
        Box(modifier = Modifier.size(32.dp), contentAlignment = Alignment.Center) {
          Icon(DeckIcons.Close, contentDescription = "Close", tint = colors.textSecondary, modifier = Modifier.size(15.dp))
        }
      }

      Image(
        painter = painterResource(id = R.drawable.walletdeck_emblem),
        contentDescription = null,
        contentScale = ContentScale.Fit,
        modifier = Modifier.padding(top = 4.dp, bottom = 12.dp).size(182.dp),
      )

      Text(
        text =
          buildAnnotatedString {
            withStyle(SpanStyle(fontWeight = FontWeight.Medium, color = colors.textPrimary)) {
              append("Own your wallet ")
            }
            withStyle(SpanStyle(fontWeight = FontWeight.SemiBold, color = accent)) {
              append("forever")
            }
          },
        fontSize = 27.sp,
        lineHeight = 31.sp,
        textAlign = TextAlign.Center,
      )

      Spacer(Modifier.height(6.dp))

      Text(
        text =
          buildAnnotatedString {
            append("One upgrade opens ")
            withStyle(SpanStyle(fontWeight = FontWeight.SemiBold, color = colors.textPrimary)) {
              append("unlimited cards, PiP float & cover scans")
            }
            append("—all stored offline.")
          },
        fontSize = 13.sp,
        lineHeight = 18.sp,
        color = Color(0xFF6B321C),
        textAlign = TextAlign.Center,
        modifier = Modifier.padding(horizontal = 6.dp),
      )

      Spacer(Modifier.height(18.dp))

      PaywallBoldTrustStrip(
        pillars =
          listOf(
            "100% Offline" to "Zero network",
            "Device Lock" to "Biometric & PIN",
            "Pay Once" to "Keep forever",
          ),
        dividerColor = Color(0xFFDFD6CD),
      )

      Spacer(Modifier.height(18.dp))

      // Slightly narrower inset CVP card with slim coral header (no duplicate price)
      Column(
        modifier =
          Modifier
            .fillMaxWidth()
            .padding(horizontal = 6.dp)
            .shadow(4.dp, RoundedCornerShape(14.dp), ambientColor = Color(0x0D000000), spotColor = Color(0x14000000))
            .clip(RoundedCornerShape(14.dp))
            .background(Color.White),
      ) {
        Row(
          modifier =
            Modifier
              .fillMaxWidth()
              .background(Color(0xFFCC5518))
              .padding(horizontal = 16.dp, vertical = 9.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = "What Pro unlocks",
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            color = Color.White,
          )
          Text(
            text = "One-time pass",
            fontSize = 11.5.sp,
            color = Color.White.copy(alpha = 0.88f),
          )
        }

        Column(
          modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 15.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          PaywallCvpRow(DeckIcons.DeckMark, accent, "All your cards ", "— Credit, Debit & Savings")
          PaywallCvpRow(DeckIcons.PipWindow, accent, "Float anywhere ", "— pay without switching apps")
          PaywallCvpRow(DeckIcons.Camera, accent, "Scanned covers ", "— match every physical card")
        }
      }

      Spacer(Modifier.weight(1f))

      Box(
        modifier =
          Modifier
            .fillMaxWidth()
            .height(52.dp)
            .clip(CircleShape)
            .background(colors.primaryAction),
        contentAlignment = Alignment.Center,
      ) {
        Text(
          text = "Unlock Lifetime for ₹499",
          style = TextStyle(fontFeatureSettings = "tnum"),
          fontSize = 15.5.sp,
          fontWeight = FontWeight.Bold,
          color = colors.onPrimaryAction,
        )
      }

      Spacer(Modifier.height(10.dp))
      PaywallGoogleLegalFooter("Localized via Google Play")
    }
  }
}

@OptIn(ExperimentalTextApi::class)
private val AnekLatinWideFont =
  FontFamily(
    Font(
      resId = R.font.anek_latin_variable,
      weight = FontWeight.ExtraBold,
      variationSettings =
        FontVariation.Settings(
          FontVariation.width(125f),
          FontVariation.weight(800),
        ),
    ),
  )

private enum class ProWalletStickerStyle {
  HOLO_PRISM,
  OBSIDIAN_FOIL,
  CHROME_GLOSS,
}

@Composable
private fun WalletWithProSticker(
  stickerStyle: ProWalletStickerStyle?,
  emblemRes: Int = R.drawable.walletdeck_emblem,
  walletSizeDp: Dp = 176.dp,
) {
  Box(
    modifier = Modifier.size(walletSizeDp),
    contentAlignment = Alignment.Center,
  ) {
    Image(
      painter = painterResource(id = emblemRes),
      contentDescription = "WalletDeck Pro",
      contentScale = ContentScale.Fit,
      modifier = Modifier.fillMaxSize(),
    )
    if (stickerStyle == null) return@Box

    val stickerShape = RoundedCornerShape(10.dp)
    val outerShape = RoundedCornerShape(12.dp)

    // Foil / vinyl substrate gradient + crisp specular diagonal glare streak
    val baseBrush =
      when (stickerStyle) {
        ProWalletStickerStyle.HOLO_PRISM ->
          Brush.linearGradient(
            colors =
              listOf(
                Color(0xFFAAF6FF),
                Color(0xFFE7C5FF),
                Color(0xFFFFF4B8),
                Color(0xFFB3FBE3),
                Color(0xFFC8D4FF),
              ),
            start = Offset(0f, 0f),
            end = Offset(180f, 110f),
          )
        ProWalletStickerStyle.OBSIDIAN_FOIL ->
          Brush.linearGradient(
            colors =
              listOf(
                Color(0xFF2B2E3B),
                Color(0xFF14151B),
                Color(0xFF232632),
                Color(0xFF0E0F13),
              ),
            start = Offset(0f, 0f),
            end = Offset(160f, 100f),
          )
        ProWalletStickerStyle.CHROME_GLOSS ->
          Brush.linearGradient(
            colors =
              listOf(
                Color(0xFFFFFFFF),
                Color(0xFFCFD8E6),
                Color(0xFFFDFEFF),
                Color(0xFFA2AFBF),
                Color(0xFFE3EAF2),
              ),
            start = Offset(0f, 0f),
            end = Offset(170f, 110f),
          )
      }

    val rimBrush =
      when (stickerStyle) {
        ProWalletStickerStyle.OBSIDIAN_FOIL ->
          Brush.linearGradient(
            listOf(Color(0xFF9DF2FF), Color(0xFFE5B8FF), Color(0xFFFFEE9F), Color(0xFF9DF2FF)),
          )
        ProWalletStickerStyle.HOLO_PRISM ->
          Brush.linearGradient(
            listOf(Color(0x99FFFFFF), Color(0x44FFFFFF)),
          )
        ProWalletStickerStyle.CHROME_GLOSS ->
          Brush.linearGradient(
            listOf(Color(0xFFFFFFFF), Color(0xFF8C99AB)),
          )
      }

    val inkColor =
      when (stickerStyle) {
        ProWalletStickerStyle.OBSIDIAN_FOIL -> Color(0xFFF6F7FB)
        ProWalletStickerStyle.HOLO_PRISM -> Color(0xFF0D0E16)
        ProWalletStickerStyle.CHROME_GLOSS -> Color(0xFF11131A)
      }
    val starColor =
      when (stickerStyle) {
        ProWalletStickerStyle.OBSIDIAN_FOIL -> Color(0xFFFF7A52)
        ProWalletStickerStyle.HOLO_PRISM -> Color(0xFF0D0E16)
        ProWalletStickerStyle.CHROME_GLOSS -> Color(0xFFE04F22)
      }

    // Thick crisp white die-cut vinyl backing lifted slightly off the orange leather
    Box(
      modifier =
        Modifier
          .align(Alignment.BottomEnd)
          .offset(x = (-10).dp, y = (-18).dp)
          .graphicsLayer { rotationZ = -7f }
          .shadow(
            elevation = 8.dp,
            shape = outerShape,
            ambientColor = Color(0x48000000),
            spotColor = Color(0x66000000),
          )
          .clip(outerShape)
          .background(Color(0xFFFCFCFE))
          .padding(2.4.dp),
    ) {
      Box(
        modifier =
          Modifier
            .clip(stickerShape)
            .background(baseBrush)
            .border(0.9.dp, rimBrush, stickerShape),
      ) {
        // 45° diagonal glossy glare slash + domed top specular rim
        Canvas(modifier = Modifier.matchParentSize()) {
          val w = size.width
          val h = size.height
          val slash =
            Path().apply {
              moveTo(w * 0.16f, 0f)
              lineTo(w * 0.42f, 0f)
              lineTo(w * 0.18f, h)
              lineTo(-w * 0.04f, h)
              close()
            }
          drawPath(
            path = slash,
            brush =
              Brush.linearGradient(
                colors =
                  listOf(
                    Color.White.copy(alpha = if (stickerStyle == ProWalletStickerStyle.OBSIDIAN_FOIL) 0.16f else 0.62f),
                    Color.White.copy(alpha = 0.04f),
                  ),
                start = Offset(0f, 0f),
                end = Offset(w * 0.4f, h),
              ),
          )

          // Secondary thin micro-sheen streak
          val thinStreak =
            Path().apply {
              moveTo(w * 0.54f, 0f)
              lineTo(w * 0.63f, 0f)
              lineTo(w * 0.39f, h)
              lineTo(w * 0.31f, h)
              close()
            }
          drawPath(
            path = thinStreak,
            color = Color.White.copy(alpha = if (stickerStyle == ProWalletStickerStyle.OBSIDIAN_FOIL) 0.12f else 0.45f),
          )

          // Glossy curved dome highlight along the top edge
          drawLine(
            color = Color.White.copy(alpha = if (stickerStyle == ProWalletStickerStyle.OBSIDIAN_FOIL) 0.28f else 0.85f),
            start = Offset(4f, 1.5f),
            end = Offset(w - 4f, 1.5f),
            strokeWidth = 2.2f,
            cap = StrokeCap.Round,
          )
        }

        Row(
          modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          Canvas(modifier = Modifier.size(10.dp)) {
            val w = size.width
            val h = size.height
            val cx = w / 2f
            val cy = h / 2f
            val star =
              Path().apply {
                moveTo(cx, 0f)
                quadraticTo(cx, cy, w, cy)
                quadraticTo(cx, cy, cx, h)
                quadraticTo(cx, cy, 0f, cy)
                quadraticTo(cx, cy, cx, 0f)
                close()
              }
            drawPath(star, color = starColor)
          }
          Text(
            text = "PRO",
            fontFamily = AnekLatinWideFont,
            fontSize = 13.5.sp,
            fontWeight = FontWeight.ExtraBold,
            letterSpacing = 1.1.sp,
            color = inkColor,
          )
        }
      }
    }
  }
}

@Composable
private fun PaywallTightStickerShowcase(
  dark: Boolean,
  stickerStyle: ProWalletStickerStyle?,
  emblemRes: Int = R.drawable.walletdeck_emblem,
  walletSizeDp: Dp = 174.dp,
  priceLabel: String,
  providerHint: String,
) {
  DeckTheme(
    preference = if (dark) ThemePreference.DARK else ThemePreference.LIGHT,
    darkTone = DarkSurfaceTone.NEAR_DARK,
  ) {
    val colors = DeckPalette.colors
    val accent = if (dark) colors.coral else Color(0xFFE04F22)
    val canvasBrush =
      if (dark) {
        Brush.verticalGradient(0f to Color(0xFF09090B), 1f to Color(0xFF121216))
      } else {
        Brush.verticalGradient(0f to Color.White, 0.35f to Color.White, 1f to Color(0xFFF6F6F6))
      }
    val subColor = if (dark) Color(0xFFB7A69F) else Color(0xFF6B321C)
    val dividerColor = if (dark) colors.hairline else Color(0xFFDFD6CD)
    val cardBg = if (dark) colors.surface else Color.White

    Box(
      modifier =
        Modifier
          .fillMaxSize()
          .background(canvasBrush)
          .padding(start = 24.dp, end = 24.dp, top = 16.dp, bottom = 18.dp),
    ) {
      // Top-right close icon pinned cleanly at top
      Box(
        modifier = Modifier.align(Alignment.TopEnd).size(32.dp),
        contentAlignment = Alignment.Center,
      ) {
        Icon(DeckIcons.Close, contentDescription = "Close", tint = colors.textSecondary, modifier = Modifier.size(15.dp))
      }

      // Centered compact composition — zero dead whitespace gap above the CTA
      Column(
        modifier =
          Modifier
            .fillMaxWidth()
            .align(Alignment.Center)
            .padding(top = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
      ) {
        WalletWithProSticker(
          stickerStyle = stickerStyle,
          emblemRes = emblemRes,
          walletSizeDp = walletSizeDp,
        )

        Spacer(Modifier.height(8.dp))

        Text(
          text =
            buildAnnotatedString {
              withStyle(SpanStyle(fontWeight = FontWeight.Medium, color = colors.textPrimary)) {
                append("Your whole wallet, ")
              }
              withStyle(SpanStyle(fontWeight = FontWeight.SemiBold, color = accent)) {
                append("unlocked")
              }
            },
          fontSize = 27.sp,
          lineHeight = 31.sp,
          textAlign = TextAlign.Center,
        )

        Spacer(Modifier.height(6.dp))

        // Uniform color across entire subtitle (no jarring black word in warm brown copy)
        Text(
          text = "Pay once to remove card limits, float any card at checkout, and scan physical covers.",
          fontSize = 13.sp,
          lineHeight = 18.sp,
          fontWeight = FontWeight.Normal,
          color = subColor,
          textAlign = TextAlign.Center,
          modifier = Modifier.padding(horizontal = 6.dp),
        )

        Spacer(Modifier.height(14.dp))

        PaywallBoldTrustStrip(
          pillars =
            listOf(
              "100% Offline" to "Zero network",
              "Device Lock" to "Biometric & PIN",
              "Pay Once" to "Keep forever",
            ),
          dividerColor = dividerColor,
        )

        Spacer(Modifier.height(14.dp))

        // Tight pure CVP card
        Column(
          modifier =
            Modifier
              .fillMaxWidth()
              .shadow(if (dark) 0.dp else 5.dp, RoundedCornerShape(14.dp), ambientColor = Color(0x0D000000), spotColor = Color(0x14000000))
              .clip(RoundedCornerShape(14.dp))
              .background(cardBg)
              .border(0.8.dp, if (dark) colors.hairline else Color(0xFFE7E5E4), RoundedCornerShape(14.dp))
              .padding(horizontal = 16.dp, vertical = 15.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          PaywallCvpRow(DeckIcons.DeckMark, accent, "Unlimited cards ", "— Credit, Debit & Savings")
          PaywallCvpRow(DeckIcons.PipWindow, accent, "Float at checkout ", "— pin details over any app")
          PaywallCvpRow(DeckIcons.Camera, accent, "Real card scans ", "— match your physical cards")
          PaywallCvpRow(DeckIcons.GridTiles, accent, "Grid & List views ", "— switch layouts anytime")
        }

        Spacer(Modifier.height(18.dp))

        Box(
          modifier =
            Modifier
              .fillMaxWidth()
              .height(50.dp)
              .clip(CircleShape)
              .background(colors.primaryAction),
          contentAlignment = Alignment.Center,
        ) {
          Text(
            text = "Unlock Lifetime · $priceLabel",
            style = TextStyle(fontFeatureSettings = "tnum"),
            fontSize = 15.5.sp,
            fontWeight = FontWeight.Bold,
            color = colors.onPrimaryAction,
          )
        }

        Spacer(Modifier.height(10.dp))
        PaywallGoogleLegalFooter(providerHint)
      }
    }
  }
}

@Preview(name = "74A. Wide Anek PRO + Holo Prism Sticker", showBackground = true, widthDp = 390, heightDp = 844)
@Composable
fun PaywallChromeStickerLightPreview() =
  PaywallTightStickerShowcase(
    dark = false,
    stickerStyle = ProWalletStickerStyle.HOLO_PRISM,
    priceLabel = "₹499",
    providerHint = "Localized via Google Play",
  )

@Preview(name = "74B. Wide Anek PRO + Obsidian Holo-Rim Sticker", showBackground = true, widthDp = 390, heightDp = 844)
@Composable
fun PaywallHoloStickerLightPreview() =
  PaywallTightStickerShowcase(
    dark = false,
    stickerStyle = ProWalletStickerStyle.OBSIDIAN_FOIL,
    priceLabel = "₹499",
    providerHint = "Localized via Google Play",
  )

@Preview(name = "74C. Wide Anek PRO + Mirror Chrome Sticker", showBackground = true, widthDp = 390, heightDp = 844)
@Composable
fun PaywallGoldStickerLightPreview() =
  PaywallTightStickerShowcase(
    dark = false,
    stickerStyle = ProWalletStickerStyle.CHROME_GLOSS,
    priceLabel = "₹499",
    providerHint = "Localized via Google Play",
  )

@Preview(name = "74D. Wide Anek PRO + Holo Prism Sticker (Dark)", showBackground = true, widthDp = 390, heightDp = 844)
@Composable
fun PaywallHoloStickerDarkPreview() =
  PaywallTightStickerShowcase(
    dark = true,
    stickerStyle = ProWalletStickerStyle.HOLO_PRISM,
    priceLabel = "$9.99",
    providerHint = "Billed via Google Play",
  )

@Preview(name = "75A. Final Paywall · Light (Live Sheet Content)", showBackground = true, widthDp = 390, heightDp = 844)
@Composable
fun PaywallNewProWalletCleanLightPreview() =
  DeckTheme(preference = ThemePreference.LIGHT) {
    Box(modifier = Modifier.fillMaxSize().background(Color.White)) {
      WalletDeckProSheetContent(
        userCardsCount = 6,
        freeCardLimit = 6,
        trigger = ProPaywallTrigger.GENERAL,
        lifetimePriceLabel = "₹499",
        footerProviderText = "Localized via Google Play",
        modifier = Modifier.fillMaxSize(),
      )
    }
  }

@Preview(name = "75B. Final Paywall · Dark (Live Sheet Content)", showBackground = true, widthDp = 390, heightDp = 844)
@Composable
fun PaywallNewProWalletStickerLightPreview() =
  DeckTheme(preference = ThemePreference.DARK, darkTone = DarkSurfaceTone.NEAR_DARK) {
    Box(modifier = Modifier.fillMaxSize().background(Color(0xFF09090B))) {
      WalletDeckProSheetContent(
        userCardsCount = 6,
        freeCardLimit = 6,
        trigger = ProPaywallTrigger.GENERAL,
        lifetimePriceLabel = "$9.99",
        footerProviderText = "Billed via Google Play",
        modifier = Modifier.fillMaxSize(),
      )
    }
  }

@Preview(name = "75C. New Pro Wallet Graphic · Dark", showBackground = true, widthDp = 390, heightDp = 844)
@Composable
fun PaywallNewProWalletCleanDarkPreview() =
  PaywallTightStickerShowcase(
    dark = true,
    stickerStyle = null,
    emblemRes = R.drawable.walletdeck_pro_emblem,
    walletSizeDp = 186.dp,
    priceLabel = "$9.99",
    providerHint = "Billed via Google Play",
  )

@Preview(name = "75D. New Wallet Graphic · App Icon & Splash Check", showBackground = true, widthDp = 390, heightDp = 520)
@Composable
fun NewWalletIconComparisonPreview() {
  Column(
    modifier =
      Modifier
        .fillMaxSize()
        .background(Color(0xFF09090B))
        .padding(24.dp),
    verticalArrangement = Arrangement.spacedBy(22.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    Text(
      text = "New Wallet Art — Launcher & Splash Check",
      fontSize = 16.sp,
      fontWeight = FontWeight.SemiBold,
      color = Color.White,
    )

    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceEvenly,
    ) {
      Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Box(
          modifier = Modifier.size(116.dp).clip(RoundedCornerShape(28.dp)).background(Color.White),
          contentAlignment = Alignment.Center,
        ) {
          Image(
            painter = painterResource(id = R.drawable.walletdeck_pro_emblem),
            contentDescription = null,
            modifier = Modifier.size(86.dp),
          )
        }
        Text("Squircle Light (116dp)", fontSize = 11.5.sp, color = Color(0xFF9EA2AF))
      }

      Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Box(
          modifier = Modifier.size(116.dp).clip(CircleShape).background(Color.White),
          contentAlignment = Alignment.Center,
        ) {
          Image(
            painter = painterResource(id = R.drawable.walletdeck_pro_emblem),
            contentDescription = null,
            modifier = Modifier.size(84.dp),
          )
        }
        Text("Circle Light (116dp)", fontSize = 11.5.sp, color = Color(0xFF9EA2AF))
      }
    }

    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceEvenly,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Box(
          modifier = Modifier.size(52.dp).clip(CircleShape).background(Color.White),
          contentAlignment = Alignment.Center,
        ) {
          Image(
            painter = painterResource(id = R.drawable.walletdeck_pro_emblem),
            contentDescription = null,
            modifier = Modifier.size(38.dp),
          )
        }
        Text("Home 52dp", fontSize = 11.sp, color = Color(0xFF9EA2AF))
      }

      Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Box(
          modifier =
            Modifier
              .size(140.dp)
              .clip(RoundedCornerShape(22.dp))
              .background(Color(0xFF09090B))
              .border(0.8.dp, Color(0xFF292930), RoundedCornerShape(22.dp)),
          contentAlignment = Alignment.Center,
        ) {
          Image(
            painter = painterResource(id = R.drawable.walletdeck_pro_emblem),
            contentDescription = null,
            modifier = Modifier.size(106.dp),
          )
        }
        Text("Dark Splash Edge Check", fontSize = 11.sp, color = Color(0xFF9EA2AF))
      }
    }
  }
}

@Composable
private fun FloatingEmptyStagePreviewHost(dark: Boolean) {
  DeckTheme(
    preference = if (dark) ThemePreference.DARK else ThemePreference.LIGHT,
    darkTone = DarkSurfaceTone.NEAR_DARK,
  ) {
    val colors = DeckPalette.colors
    val stageBg =
      if (dark) {
        Brush.verticalGradient(listOf(colors.background, colors.backgroundBottom))
      } else {
        Brush.verticalGradient(listOf(Color(0xFFF3F3F6), Color(0xFFEAEAEE)))
      }

    Box(
      modifier =
        Modifier
          .fillMaxSize()
          .background(stageBg),
    ) {
      WalletDeckTopHeader(
        onAddCard = {},
        onOpenSettings = {},
        modifier = Modifier.align(Alignment.TopCenter).statusBarsPadding().zIndex(10f),
      )

      // Calm translucent floating card wings inspired by fluid empty-state entrance choreography
      Column(
        modifier =
          Modifier
            .align(Alignment.Center)
            .fillMaxWidth()
            .padding(horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
      ) {
        Box(
          modifier =
            Modifier
              .fillMaxWidth()
              .height(236.dp),
          contentAlignment = Alignment.Center,
        ) {
          // Left translucent drifting ghost card — lifted by soft shadow, zero border stroke
          GhostFloatingCardSilhouette(
            tint = if (dark) Color(0xFF1A1C23) else Color(0xFFE7E8EE),
            chipTint = if (dark) Color(0x28FFFFFF) else Color(0x18000000),
            networkMark = CardNetwork.MASTERCARD,
            networkInk = if (dark) Color(0xFF8C92A4) else Color(0xFF6B7280),
            dark = dark,
            modifier =
              Modifier
                .width(188.dp)
                .aspectRatio(5f / 3f)
                .offset(x = (-78).dp, y = (-26).dp)
                .graphicsLayer {
                  rotationZ = -11f
                  alpha = if (dark) 0.90f else 0.96f
                },
          )

          // Right translucent drifting ghost card — lifted by soft shadow, zero border stroke
          GhostFloatingCardSilhouette(
            tint = if (dark) Color(0xFF231C1C) else Color(0xFFF2E6E2),
            chipTint = if (dark) Color(0x3AF44D27) else Color(0x2CF44D27),
            networkMark = CardNetwork.AMEX,
            networkInk = if (dark) Color(0xFFC88777) else Color(0xFFB45B44),
            dark = dark,
            modifier =
              Modifier
                .width(188.dp)
                .aspectRatio(5f / 3f)
                .offset(x = 92.dp, y = (-12).dp)
                .graphicsLayer {
                  rotationZ = 10f
                  alpha = if (dark) 0.92f else 0.96f
                },
          )

          // Center sculptural foreground focal card — VISA mark + metallic chip + "+ Add first card" CTA
          Box(
            modifier =
              Modifier
                .width(276.dp)
                .aspectRatio(5f / 3f)
                .offset(y = 18.dp)
                .shadow(
                  elevation = if (dark) 28.dp else 24.dp,
                  shape = RoundedCornerShape(20.dp),
                  ambientColor = if (dark) Color(0x80000000) else Color(0x20000000),
                  spotColor = if (dark) Color(0x98000000) else Color(0x2C000000),
                )
                .shadow(
                  elevation = if (dark) 10.dp else 6.dp,
                  shape = RoundedCornerShape(20.dp),
                  ambientColor = if (dark) Color(0x55000000) else Color(0x14000000),
                  spotColor = if (dark) Color(0x70000000) else Color(0x1C000000),
                )
                .clip(RoundedCornerShape(20.dp))
                .background(if (dark) Color(0xFF17171C) else Color.White)
                .padding(18.dp),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth().align(Alignment.TopStart),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              NetworkWordmark(
                network = CardNetwork.VISA,
                ink = if (dark) Color(0xFFDCE2F0) else Color(0xFF17275D),
              )
              Text(
                text = "••••",
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                letterSpacing = 2.sp,
                color = colors.textMuted.copy(alpha = 0.55f),
              )
            }

            Row(
              modifier =
                Modifier
                  .align(Alignment.Center)
                  .padding(top = 12.dp)
                  .height(42.dp)
                  .shadow(
                    elevation = 8.dp,
                    shape = CircleShape,
                    ambientColor = Color(0x20000000),
                    spotColor = Color(0x2E000000),
                  )
                  .clip(CircleShape)
                  .background(colors.primaryAction)
                  .padding(horizontal = 20.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Icon(
                imageVector = DeckIcons.Plus,
                contentDescription = null,
                tint = colors.onPrimaryAction,
                modifier = Modifier.size(15.dp),
              )
              Text(
                text = "Add first card",
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                color = colors.onPrimaryAction,
              )
            }
          }
        }

        Spacer(Modifier.height(22.dp))

        Text(
          text = "Encrypted on-device, locked by fingerprint or PIN",
          fontSize = 13.5.sp,
          lineHeight = 19.sp,
          color = colors.textSecondary,
          textAlign = TextAlign.Center,
          modifier = Modifier.padding(horizontal = 24.dp),
        )

        Spacer(Modifier.height(24.dp))

        Row(
          horizontalArrangement = Arrangement.spacedBy(12.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Box(
            modifier =
              Modifier
                .shadow(
                  elevation = if (dark) 12.dp else 8.dp,
                  shape = CircleShape,
                  ambientColor = if (dark) Color(0x66000000) else Color(0x16000000),
                  spotColor = if (dark) Color(0x88000000) else Color(0x20000000),
                )
                .clip(CircleShape)
                .background(if (dark) Color(0xFF1A1A20) else Color.White)
                .padding(horizontal = 18.dp, vertical = 11.dp),
          ) {
            Text(
              text = "Try sample deck",
              fontSize = 13.sp,
              fontWeight = FontWeight.Medium,
              color = colors.textPrimary,
            )
          }

          Box(
            modifier =
              Modifier
                .shadow(
                  elevation = if (dark) 12.dp else 8.dp,
                  shape = CircleShape,
                  ambientColor = if (dark) Color(0x66000000) else Color(0x16000000),
                  spotColor = if (dark) Color(0x88000000) else Color(0x20000000),
                )
                .clip(CircleShape)
                .background(if (dark) Color(0xFF1A1A20) else Color.White)
                .padding(horizontal = 18.dp, vertical = 11.dp),
          ) {
            Text(
              text = "Restore .deck",
              fontSize = 13.sp,
              fontWeight = FontWeight.Medium,
              color = colors.textPrimary,
            )
          }
        }
      }
    }
  }
}

@Composable
private fun GhostFloatingCardSilhouette(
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
        .padding(14.dp),
  ) {
    Box(
      modifier =
        Modifier
          .align(Alignment.TopStart)
          .size(width = 26.dp, height = 18.dp)
          .clip(RoundedCornerShape(4.dp))
          .background(chipTint),
    )
    Box(
      modifier =
        Modifier
          .align(Alignment.TopEnd)
          .graphicsLayer { alpha = 0.65f },
    ) {
      NetworkWordmark(network = networkMark, ink = networkInk)
    }
    Box(
      modifier =
        Modifier
          .align(Alignment.BottomStart)
          .width(74.dp)
          .height(6.dp)
          .clip(CircleShape)
          .background(chipTint),
    )
  }
}

@Preview(name = "76A. Calm First-Time / Empty Intro · Light", showBackground = true, widthDp = 390, heightDp = 844)
@Composable
fun FirstTimeFloatingEmptyLightPreview() = FloatingEmptyStagePreviewHost(dark = false)

@Preview(name = "76B. Calm First-Time / Empty Intro · Dark", showBackground = true, widthDp = 390, heightDp = 844)
@Composable
fun FirstTimeFloatingEmptyDarkPreview() = FloatingEmptyStagePreviewHost(dark = true)

@Preview(name = "77. Step 2 Coachmark Fixed (No Extra Chip)", showBackground = true, widthDp = 390, heightDp = 844)
@Composable
fun CoachmarkStep2CleanFixedPreview() {
  DeckTheme(
    preference = ThemePreference.DARK,
    darkTone = DarkSurfaceTone.NEAR_DARK,
  ) {
    val sampleCards = DemoSampleDeck.cards()
    DeckMainScreen(
      cards = sampleCards,
      filter = DeckFilter.ALL,
      activeCardId = sampleCards.firstOrNull()?.id,
      isFlipped = false,
      isNumberRevealed = false,
      copiedField = null,
      settings = AppSettings(viewMode = DeckViewMode.STACK, themePreference = ThemePreference.DARK),
      isLocked = false,
      lockError = null,
      onUnlockClick = {},
      onSelectFilter = {},
      onSelectCard = {},
      onToggleFlip = {},
      onClearFlip = {},
      onToggleReveal = {},
      onCopyNumber = {},
      onCopyExpiry = {},
      onCopyCvv = {},
      onFloatPip = {},
      onOpenAdd = {},
      onOpenEdit = {},
      onOpenBankAccount = {},
      onToggleViewMode = {},
      onOpenSettings = {},
      onActiveCardBoundsChanged = {},
      showSampleGuide = true,
      sampleCardsCount = sampleCards.size,
      initialWalkthroughStep = 1,
    )
  }
}

@Composable
private fun SettingsProBannerPreviewHost(dark: Boolean) {
  DeckTheme(
    preference = if (dark) ThemePreference.DARK else ThemePreference.LIGHT,
    darkTone = DarkSurfaceTone.NEAR_DARK,
  ) {
    val colors = DeckPalette.colors
    Box(
      modifier =
        Modifier
          .fillMaxSize()
          .background(colors.background),
      contentAlignment = Alignment.BottomCenter,
    ) {
      Box(
        modifier =
          Modifier
            .fillMaxWidth()
            .shadow(
              elevation = 28.dp,
              shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
              ambientColor = if (dark) Color(0x88000000) else Color(0x26000000),
              spotColor = if (dark) Color(0xAA000000) else Color(0x36000000),
            )
            .clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
            .background(colors.surface)
            .padding(top = 18.dp),
      ) {
        SettingsSheetContent(
          settings =
            AppSettings(
              viewMode = DeckViewMode.STACK,
              themePreference = if (dark) ThemePreference.DARK else ThemePreference.LIGHT,
            ),
          cards = DemoSampleDeck.cards(),
          biometricAvailable = true,
          onUpdateSettings = {},
          onReplayOnboarding = {},
          onClearAllCards = {},
          onDismiss = {},
          isProUnlocked = false,
        )
      }
    }
  }
}

@Preview(name = "78A. Settings Sheet + Pro Banner · Light", showBackground = true, widthDp = 390, heightDp = 844)
@Composable
fun SettingsProBannerLightPreview() = SettingsProBannerPreviewHost(dark = false)

@Preview(name = "78B. Settings Sheet + Pro Banner · Dark", showBackground = true, widthDp = 390, heightDp = 844)
@Composable
fun SettingsProBannerDarkPreview() = SettingsProBannerPreviewHost(dark = true)

@OptIn(ExperimentalTextApi::class)
private val PreviewHeadlineWideFont =
  FontFamily(
    Font(
      resId = R.font.anek_latin_variable,
      weight = FontWeight.SemiBold,
      variationSettings =
        FontVariation.Settings(
          FontVariation.width(120f),
          FontVariation.weight(660),
        ),
    ),
  )

private enum class GenZStickerFinish {
  LIQUID_CHROME,
  CORAL_VINYL,
  IRIDESCENT_FOIL,
  CHALK_MONOLITH,
  CARBON_TICKET,
}

@Composable
private fun GenZStickerPill(
  finish: GenZStickerFinish,
  tiltDeg: Float = -5f,
  showSparkle: Boolean = true,
) {
  val bgBrush =
    when (finish) {
      GenZStickerFinish.LIQUID_CHROME ->
        Brush.linearGradient(
          listOf(Color(0xFFFFFFFF), Color(0xFFD5DAE4), Color(0xFFF3F5F8), Color(0xFFAEB6C4)),
          start = Offset(0f, 0f),
          end = Offset(110f, 54f),
        )
      GenZStickerFinish.CORAL_VINYL ->
        Brush.linearGradient(
          listOf(Color(0xFFFF6943), Color(0xFFF44D27), Color(0xFFD73A17)),
          start = Offset(0f, 0f),
          end = Offset(100f, 48f),
        )
      GenZStickerFinish.IRIDESCENT_FOIL ->
        Brush.linearGradient(
          listOf(Color(0xFFFFFFFF), Color(0xFFD4E6FF), Color(0xFFF5D0FF), Color(0xFFFFECC2), Color(0xFFD0FAE9)),
          start = Offset(0f, 0f),
          end = Offset(120f, 56f),
        )
      GenZStickerFinish.CHALK_MONOLITH ->
        SolidColor(Color(0xFFF5F5F7))
      GenZStickerFinish.CARBON_TICKET ->
        Brush.linearGradient(
          listOf(Color(0xFF33353E), Color(0xFF1F2026)),
          start = Offset(0f, 0f),
          end = Offset(90f, 40f),
        )
    }
  val ink =
    when (finish) {
      GenZStickerFinish.CORAL_VINYL,
      GenZStickerFinish.CARBON_TICKET -> Color.White
      else -> Color(0xFF0E0E12)
    }

  Box(
    modifier =
      Modifier
        .graphicsLayer { rotationZ = tiltDeg }
        .shadow(
          elevation = 8.dp,
          shape = RoundedCornerShape(8.dp),
          ambientColor = Color(0x55000000),
          spotColor = Color(0x88000000),
        )
        .clip(RoundedCornerShape(8.dp))
        .background(bgBrush),
    contentAlignment = Alignment.Center,
  ) {
    Canvas(modifier = Modifier.matchParentSize()) {
      val w = size.width
      val h = size.height
      if (finish != GenZStickerFinish.CHALK_MONOLITH) {
        val streak =
          Path().apply {
            moveTo(w * 0.24f, 0f)
            lineTo(w * 0.44f, 0f)
            lineTo(w * 0.18f, h)
            lineTo(-w * 0.02f, h)
            close()
          }
        drawPath(
          path = streak,
          color = Color.White.copy(alpha = if (finish == GenZStickerFinish.CARBON_TICKET) 0.12f else 0.42f),
        )
      }
      drawLine(
        color = Color.White.copy(alpha = if (finish == GenZStickerFinish.CARBON_TICKET) 0.22f else 0.85f),
        start = Offset(4f, 1.4f),
        end = Offset(w - 4f, 1.4f),
        strokeWidth = 1.6f,
        cap = StrokeCap.Round,
      )
    }
    Row(
      modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.5.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
      if (showSparkle) {
        Canvas(modifier = Modifier.size(8.dp)) {
          val w = size.width
          val h = size.height
          val cx = w / 2f
          val cy = h / 2f
          val star =
            Path().apply {
              moveTo(cx, 0f)
              quadraticTo(cx, cy, w, cy)
              quadraticTo(cx, cy, cx, h)
              quadraticTo(cx, cy, 0f, cy)
              quadraticTo(cx, cy, cx, 0f)
              close()
            }
          drawPath(star, color = ink)
        }
      }
      Text(
        text = "PRO",
        fontFamily = AnekLatinWideFont,
        fontSize = 10.5.sp,
        fontWeight = FontWeight.ExtraBold,
        letterSpacing = 0.8.sp,
        color = ink,
      )
    }
  }
}

@Composable
private fun GenZProDirectionCard(
  label: String,
  dark: Boolean,
  content: @Composable androidx.compose.foundation.layout.RowScope.() -> Unit,
) {
  val colors = DeckPalette.colors
  val bannerBrush =
    if (dark) {
      Brush.verticalGradient(listOf(Color(0xFF212128), Color(0xFF16161C)))
    } else {
      Brush.verticalGradient(listOf(Color(0xFF15151A), Color(0xFF0B0B0E)))
    }

  Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
    Text(
      text = label,
      fontSize = 11.5.sp,
      fontWeight = FontWeight.Medium,
      color = colors.textMuted,
    )
    Box(
      modifier =
        Modifier
          .fillMaxWidth()
          .shadow(
            elevation = if (dark) 16.dp else 14.dp,
            shape = RoundedCornerShape(18.dp),
            ambientColor = if (dark) Color(0x66000000) else Color(0x26000000),
            spotColor = if (dark) Color(0x88000000) else Color(0x3C000000),
          )
          .clip(RoundedCornerShape(18.dp))
          .background(bannerBrush),
    ) {
      Canvas(modifier = Modifier.matchParentSize()) {
        val w = size.width
        val h = size.height
        val sheen =
          Path().apply {
            moveTo(w * 0.56f, 0f)
            lineTo(w * 0.78f, 0f)
            lineTo(w * 0.54f, h)
            lineTo(w * 0.32f, h)
            close()
          }
        drawPath(path = sheen, color = Color.White.copy(alpha = 0.032f))
      }
      Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 15.dp),
        verticalAlignment = Alignment.CenterVertically,
        content = content,
      )
    }
  }
}

@Composable
private fun GenZProIterationsShowcase(dark: Boolean) {
  DeckTheme(
    preference = if (dark) ThemePreference.DARK else ThemePreference.LIGHT,
    darkTone = DarkSurfaceTone.NEAR_DARK,
  ) {
    val colors = DeckPalette.colors
    Column(
      modifier =
        Modifier
          .fillMaxSize()
          .background(colors.surface)
          .padding(horizontal = 20.dp, vertical = 22.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      Text(
        text = "Settings Pro Sticker Directions",
        fontSize = 18.sp,
        fontWeight = FontWeight.SemiBold,
        color = colors.textPrimary,
      )

      // 1. Inline Brushed Titanium — "Upgrade to [PRO]" (zero word duplication!)
      GenZProDirectionCard(label = "1 · Liquid Chrome Inline — Upgrade to [PRO]", dark = dark) {
        Row(
          modifier = Modifier.weight(1f),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Text(
            text = "Upgrade to",
            fontFamily = PreviewHeadlineWideFont,
            fontSize = 16.5.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 0.2.sp,
            color = Color(0xFFF9F9FB),
          )
          GenZStickerPill(finish = GenZStickerFinish.LIQUID_CHROME, tiltDeg = -4f, showSparkle = false)
        }
        Icon(DeckIcons.ArrowRight, contentDescription = null, tint = Color.White.copy(alpha = 0.72f), modifier = Modifier.size(16.dp))
      }

      // 2. Coral Vinyl Hardware Sticker Inline — WalletDeck brand coral + obsidian
      GenZProDirectionCard(label = "2 · Coral Vinyl Die-Cut — Brand Signature", dark = dark) {
        Row(
          modifier = Modifier.weight(1f),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Text(
            text = "Upgrade to",
            fontFamily = PreviewHeadlineWideFont,
            fontSize = 16.5.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 0.2.sp,
            color = Color(0xFFF9F9FB),
          )
          GenZStickerPill(finish = GenZStickerFinish.CORAL_VINYL, tiltDeg = -6f, showSparkle = true)
        }
        Icon(DeckIcons.ArrowRight, contentDescription = null, tint = Color.White.copy(alpha = 0.72f), modifier = Modifier.size(16.dp))
      }

      // 3. Nothing-style Coral Key Dot + Crisp Chalk Vinyl PRO Sticker
      GenZProDirectionCard(label = "3 · Chalk Peel Sticker + Coral Status Dot", dark = dark) {
        Row(
          modifier = Modifier.weight(1f),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Box(
            modifier =
              Modifier
                .size(7.dp)
                .clip(CircleShape)
                .background(Color(0xFFF44D27)),
          )
          Text(
            text = "Upgrade to",
            fontFamily = PreviewHeadlineWideFont,
            fontSize = 16.5.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 0.2.sp,
            color = Color(0xFFF9F9FB),
          )
          GenZStickerPill(finish = GenZStickerFinish.CHALK_MONOLITH, tiltDeg = 4f, showSparkle = false)
        }
        Icon(DeckIcons.ArrowRight, contentDescription = null, tint = Color.White.copy(alpha = 0.72f), modifier = Modifier.size(16.dp))
      }

      // 4. Iridescent Holo Foil Sticker Inline — "Upgrade to [✦ PRO]"
      GenZProDirectionCard(label = "4 · Iridescent Foil Inline — Collectible Gloss", dark = dark) {
        Row(
          modifier = Modifier.weight(1f),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Text(
            text = "Upgrade to",
            fontFamily = PreviewHeadlineWideFont,
            fontSize = 16.5.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 0.2.sp,
            color = Color(0xFFF9F9FB),
          )
          GenZStickerPill(finish = GenZStickerFinish.IRIDESCENT_FOIL, tiltDeg = -5f, showSparkle = true)
        }
        Icon(DeckIcons.ArrowRight, contentDescription = null, tint = Color.White.copy(alpha = 0.72f), modifier = Modifier.size(16.dp))
      }

      // 5. Minimal Card-Stack Spark + Wide "Upgrade to Pro" + Trailing Foil Tag
      GenZProDirectionCard(label = "5 · Full Text + Right-Pinned Vinyl Sticker", dark = dark) {
        Text(
          text = "Upgrade to Pro",
          fontFamily = PreviewHeadlineWideFont,
          fontSize = 16.5.sp,
          fontWeight = FontWeight.SemiBold,
          letterSpacing = 0.2.sp,
          color = Color(0xFFF9F9FB),
          modifier = Modifier.weight(1f),
        )
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          GenZStickerPill(finish = GenZStickerFinish.CORAL_VINYL, tiltDeg = -4f, showSparkle = true)
          Icon(DeckIcons.ArrowRight, contentDescription = null, tint = Color.White.copy(alpha = 0.72f), modifier = Modifier.size(16.dp))
        }
      }
    }
  }
}

@Preview(name = "79A. Gen Z Pro Banner Directions · Light", showBackground = true, widthDp = 390, heightDp = 640)
@Composable
fun GenZProBannerIterationsLightPreview() = GenZProIterationsShowcase(dark = false)

@Preview(name = "79B. Gen Z Pro Banner Directions · Dark", showBackground = true, widthDp = 390, heightDp = 640)
@Composable
fun GenZProBannerIterationsDarkPreview() = GenZProIterationsShowcase(dark = true)

private enum class EmptyCtaPlacement {
  CENTER_CARD_WITH_QUIET_LINKS,
  BOTTOM_FLOATING_PILL_PURE_CARD,
  BOTTOM_FLOATING_PILL_DARK_HYBRID,
  BOTTOM_DOCK_SPLIT_CONTROLS,
}

@Composable
private fun EmptyCardTrioVisual(
  dark: Boolean,
  centerContent: @Composable androidx.compose.foundation.layout.BoxScope.() -> Unit,
) {
  val colors = DeckPalette.colors
  Box(
    modifier =
      Modifier
        .fillMaxWidth()
        .height(236.dp),
    contentAlignment = Alignment.Center,
  ) {
    GhostFloatingCardSilhouette(
      tint = if (dark) Color(0xFF1A1C23) else Color(0xFFE7E8EE),
      chipTint = if (dark) Color(0x28FFFFFF) else Color(0x18000000),
      networkMark = CardNetwork.MASTERCARD,
      networkInk = if (dark) Color(0xFF8C92A4) else Color(0xFF6B7280),
      dark = dark,
      modifier =
        Modifier
          .width(188.dp)
          .aspectRatio(5f / 3f)
          .offset(x = (-78).dp, y = (-26).dp)
          .graphicsLayer {
            rotationZ = -11f
            alpha = if (dark) 0.90f else 0.96f
          },
    )

    GhostFloatingCardSilhouette(
      tint = if (dark) Color(0xFF231C1C) else Color(0xFFF2E6E2),
      chipTint = if (dark) Color(0x3AF44D27) else Color(0x2CF44D27),
      networkMark = CardNetwork.AMEX,
      networkInk = if (dark) Color(0xFFC88777) else Color(0xFFB45B44),
      dark = dark,
      modifier =
        Modifier
          .width(188.dp)
          .aspectRatio(5f / 3f)
          .offset(x = 92.dp, y = (-12).dp)
          .graphicsLayer {
            rotationZ = 10f
            alpha = if (dark) 0.92f else 0.96f
          },
    )

    Box(
      modifier =
        Modifier
          .width(276.dp)
          .aspectRatio(5f / 3f)
          .offset(y = 18.dp)
          .shadow(
            elevation = if (dark) 28.dp else 24.dp,
            shape = RoundedCornerShape(20.dp),
            ambientColor = if (dark) Color(0x80000000) else Color(0x20000000),
            spotColor = if (dark) Color(0x98000000) else Color(0x2C000000),
          )
          .shadow(
            elevation = if (dark) 10.dp else 6.dp,
            shape = RoundedCornerShape(20.dp),
            ambientColor = if (dark) Color(0x55000000) else Color(0x14000000),
            spotColor = if (dark) Color(0x70000000) else Color(0x1C000000),
          )
          .clip(RoundedCornerShape(20.dp))
          .background(if (dark) Color(0xFF17171C) else Color.White)
          .padding(18.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth().align(Alignment.TopStart),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        NetworkWordmark(
          network = CardNetwork.VISA,
          ink = if (dark) Color(0xFFDCE2F0) else Color(0xFF17275D),
        )
        Text(
          text = "••••",
          fontSize = 13.sp,
          fontWeight = FontWeight.Medium,
          letterSpacing = 2.sp,
          color = colors.textMuted.copy(alpha = 0.55f),
        )
      }
      centerContent()
    }
  }
}

@Composable
private fun EmptyCtaPlacementPreviewHost(
  placement: EmptyCtaPlacement,
  dark: Boolean,
) {
  DeckTheme(
    preference = if (dark) ThemePreference.DARK else ThemePreference.LIGHT,
    darkTone = DarkSurfaceTone.NEAR_DARK,
  ) {
    val colors = DeckPalette.colors
    val stageBg =
      if (dark) {
        Brush.verticalGradient(listOf(colors.background, colors.backgroundBottom))
      } else {
        Brush.verticalGradient(listOf(Color(0xFFF3F3F6), Color(0xFFEAEAEE)))
      }

    Box(
      modifier =
        Modifier
          .fillMaxSize()
          .background(stageBg),
    ) {
      WalletDeckTopHeader(
        onAddCard = {},
        onOpenSettings = {},
        modifier = Modifier.align(Alignment.TopCenter).statusBarsPadding().zIndex(10f),
      )

      Column(
        modifier =
          Modifier
            .align(Alignment.Center)
            .fillMaxWidth()
            .padding(horizontal = 24.dp)
            .padding(bottom = if (placement == EmptyCtaPlacement.CENTER_CARD_WITH_QUIET_LINKS) 0.dp else 56.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
      ) {
        EmptyCardTrioVisual(dark = dark) {
          when (placement) {
            EmptyCtaPlacement.CENTER_CARD_WITH_QUIET_LINKS -> {
              Row(
                modifier =
                  Modifier
                    .align(Alignment.Center)
                    .padding(top = 12.dp)
                    .height(42.dp)
                    .shadow(8.dp, CircleShape, ambientColor = Color(0x20000000), spotColor = Color(0x2E000000))
                    .clip(CircleShape)
                    .background(colors.primaryAction)
                    .padding(horizontal = 20.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                Icon(DeckIcons.Plus, contentDescription = null, tint = colors.onPrimaryAction, modifier = Modifier.size(15.dp))
                Text("Add first card", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = colors.onPrimaryAction)
              }
            }
            EmptyCtaPlacement.BOTTOM_FLOATING_PILL_PURE_CARD,
            EmptyCtaPlacement.BOTTOM_FLOATING_PILL_DARK_HYBRID -> {
              // Subtle centered hardware "+" circle on the blank card so both card & bottom pill invite tapping
              Box(
                modifier =
                  Modifier
                    .align(Alignment.Center)
                    .padding(top = 12.dp)
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(if (dark) Color(0xFF23232A) else Color(0xFFF2F3F6)),
                contentAlignment = Alignment.Center,
              ) {
                Icon(DeckIcons.Plus, contentDescription = null, tint = colors.textSecondary, modifier = Modifier.size(17.dp))
              }
              Text(
                text = "••••  ••••  ••••",
                fontSize = 11.5.sp,
                letterSpacing = 2.sp,
                color = colors.textMuted.copy(alpha = 0.45f),
                modifier = Modifier.align(Alignment.BottomStart),
              )
            }
            EmptyCtaPlacement.BOTTOM_DOCK_SPLIT_CONTROLS -> {
              Text(
                text = "••••  ••••  ••••  4821",
                fontSize = 12.5.sp,
                letterSpacing = 1.6.sp,
                color = colors.textMuted.copy(alpha = 0.45f),
                modifier = Modifier.align(Alignment.BottomStart),
              )
            }
          }
        }

        Spacer(Modifier.height(22.dp))

        Text(
          text = "Encrypted on-device, locked by fingerprint or PIN",
          fontSize = 13.5.sp,
          lineHeight = 19.sp,
          color = colors.textSecondary,
          textAlign = TextAlign.Center,
          modifier = Modifier.padding(horizontal = 24.dp),
        )

        if (placement == EmptyCtaPlacement.CENTER_CARD_WITH_QUIET_LINKS) {
          Spacer(Modifier.height(20.dp))
          Row(
            horizontalArrangement = Arrangement.spacedBy(20.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = "Try sample deck",
              fontSize = 13.5.sp,
              fontWeight = FontWeight.Medium,
              color = colors.textPrimary,
            )
            Box(
              modifier =
                Modifier
                  .size(3.5.dp)
                  .clip(CircleShape)
                  .background(colors.textMuted.copy(alpha = 0.5f)),
            )
            Text(
              text = "Restore .deck",
              fontSize = 13.5.sp,
              fontWeight = FontWeight.Medium,
              color = colors.textPrimary,
            )
          }
        }
      }

      // Bottom thumb-zone anchors for Variants B, C, D
      when (placement) {
        EmptyCtaPlacement.CENTER_CARD_WITH_QUIET_LINKS -> Unit
        EmptyCtaPlacement.BOTTOM_FLOATING_PILL_PURE_CARD,
        EmptyCtaPlacement.BOTTOM_FLOATING_PILL_DARK_HYBRID -> {
          Column(
            modifier =
              Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp),
          ) {
            Row(
              modifier =
                Modifier
                  .fillMaxWidth()
                  .height(52.dp)
                  .shadow(
                    elevation = if (dark) 18.dp else 16.dp,
                    shape = CircleShape,
                    ambientColor = Color(0x28000000),
                    spotColor = Color(0x38000000),
                  )
                  .clip(CircleShape)
                  .background(colors.primaryAction),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
            ) {
              Icon(DeckIcons.Plus, contentDescription = null, tint = colors.onPrimaryAction, modifier = Modifier.size(16.dp))
              Text(
                text = "Add first card",
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                color = colors.onPrimaryAction,
              )
            }

            Row(
              horizontalArrangement = Arrangement.spacedBy(18.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text(
                text = "Try sample deck",
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                color = colors.textSecondary,
              )
              Box(
                modifier =
                  Modifier
                    .size(3.dp)
                    .clip(CircleShape)
                    .background(colors.textMuted.copy(alpha = 0.5f)),
              )
              Text(
                text = "Restore .deck",
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                color = colors.textSecondary,
              )
            }
          }
        }
        EmptyCtaPlacement.BOTTOM_DOCK_SPLIT_CONTROLS -> {
          Row(
            modifier =
              Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 20.dp)
                .shadow(
                  elevation = 16.dp,
                  shape = CircleShape,
                  ambientColor = Color(0x24000000),
                  spotColor = Color(0x30000000),
                )
                .clip(CircleShape)
                .background(if (dark) Color(0xFF1A1A20) else Color.White)
                .padding(6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Row(
              modifier =
                Modifier
                  .height(42.dp)
                  .clip(CircleShape)
                  .background(colors.primaryAction)
                  .padding(horizontal = 18.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              Icon(DeckIcons.Plus, contentDescription = null, tint = colors.onPrimaryAction, modifier = Modifier.size(14.dp))
              Text("Add card", fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold, color = colors.onPrimaryAction)
            }
            Box(
              modifier =
                Modifier
                  .height(42.dp)
                  .clip(CircleShape)
                  .padding(horizontal = 14.dp),
              contentAlignment = Alignment.Center,
            ) {
              Text("Sample deck", fontSize = 13.sp, fontWeight = FontWeight.Medium, color = colors.textPrimary)
            }
            Box(
              modifier =
                Modifier
                  .height(42.dp)
                  .clip(CircleShape)
                  .padding(horizontal = 12.dp),
              contentAlignment = Alignment.Center,
            ) {
              Text(".deck", fontSize = 13.sp, fontWeight = FontWeight.Medium, color = colors.textSecondary)
            }
          }
        }
      }
    }
  }
}

@Preview(name = "80A. CTA on Center Card + Quiet Links · Light", showBackground = true, widthDp = 390, heightDp = 844)
@Composable
fun EmptyCtaCenterCleanLinksPreview() =
  EmptyCtaPlacementPreviewHost(placement = EmptyCtaPlacement.CENTER_CARD_WITH_QUIET_LINKS, dark = false)

@Preview(name = "80B. Bottom Floating Pill + Blank Card Slot · Light", showBackground = true, widthDp = 390, heightDp = 844)
@Composable
fun EmptyCtaBottomPillLightPreview() =
  EmptyCtaPlacementPreviewHost(placement = EmptyCtaPlacement.BOTTOM_FLOATING_PILL_PURE_CARD, dark = false)

@Preview(name = "80C. Bottom Floating Pill + Blank Card Slot · Dark", showBackground = true, widthDp = 390, heightDp = 844)
@Composable
fun EmptyCtaBottomPillDarkPreview() =
  EmptyCtaPlacementPreviewHost(placement = EmptyCtaPlacement.BOTTOM_FLOATING_PILL_DARK_HYBRID, dark = true)

@Preview(name = "80D. Bottom Split Thumb Dock · Light", showBackground = true, widthDp = 390, heightDp = 844)
@Composable
fun EmptyCtaBottomDockSplitPreview() =
  EmptyCtaPlacementPreviewHost(placement = EmptyCtaPlacement.BOTTOM_DOCK_SPLIT_CONTROLS, dark = false)

@Composable
private fun RestoreDeckIntroPreviewHost(dark: Boolean) {
  DeckTheme(
    preference = if (dark) ThemePreference.DARK else ThemePreference.LIGHT,
    darkTone = DarkSurfaceTone.NEAR_DARK,
  ) {
    val colors = DeckPalette.colors
    Box(modifier = Modifier.fillMaxSize()) {
      DeckMainScreen(
        cards = emptyList(),
        filter = DeckFilter.ALL,
        activeCardId = null,
        isFlipped = false,
        isNumberRevealed = false,
        copiedField = null,
        settings = AppSettings(themePreference = if (dark) ThemePreference.DARK else ThemePreference.LIGHT),
        isLocked = false,
        lockError = null,
        onUnlockClick = {},
        onSelectFilter = {},
        onSelectCard = {},
        onToggleFlip = {},
        onToggleReveal = {},
        onCopyNumber = {},
        onCopyExpiry = {},
        onCopyCvv = {},
        onFloatPip = {},
        onOpenAdd = {},
        onOpenEdit = {},
        onToggleViewMode = {},
        onOpenSettings = {},
        onActiveCardBoundsChanged = {},
        onTrySampleCards = {},
      )

      Box(
        modifier =
          Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = if (dark) 0.62f else 0.36f)),
      )

      Column(
        modifier =
          Modifier
            .align(Alignment.BottomCenter)
            .fillMaxWidth()
            .clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
            .background(colors.surface)
            .padding(horizontal = 24.dp)
            .padding(top = 12.dp, bottom = 28.dp)
            .navigationBarsPadding(),
        horizontalAlignment = Alignment.CenterHorizontally,
      ) {
        Box(
          modifier =
            Modifier
              .width(34.dp)
              .height(4.dp)
              .clip(CircleShape)
              .background(colors.textMuted.copy(alpha = 0.36f)),
        )
        Spacer(Modifier.height(16.dp))
        RestoreBackupIntroContent(
          onDismiss = {},
          onContinue = {},
          modifier = Modifier.fillMaxWidth(),
        )
      }
    }
  }
}

@Preview(name = "81A. Restore Saved Cards Sheet · Light", showBackground = true, widthDp = 390, heightDp = 844)
@Composable
fun RestoreDeckIntroLightPreview() = RestoreDeckIntroPreviewHost(dark = false)

@Preview(name = "81B. Restore Saved Cards Sheet · Dark", showBackground = true, widthDp = 390, heightDp = 844)
@Composable
fun RestoreDeckIntroDarkPreview() = RestoreDeckIntroPreviewHost(dark = true)

@Preview(name = "81C. First-Time Sample Deck (India 14 Cards) · Light", showBackground = true, widthDp = 390, heightDp = 844)
@Composable
fun FirstTimeSampleDeckIndiaPreview() {
  DeckTheme(preference = ThemePreference.LIGHT, region = WalletRegion.INDIA) {
    val sampleCards = DemoSampleDeck.cards(WalletRegion.INDIA)
    DeckMainScreen(
      cards = sampleCards,
      filter = DeckFilter.ALL,
      activeCardId = sampleCards.first().id,
      isFlipped = false,
      isNumberRevealed = false,
      copiedField = null,
      settings = AppSettings(viewMode = DeckViewMode.STACK, region = WalletRegion.INDIA),
      isLocked = false,
      lockError = null,
      onUnlockClick = {},
      onSelectFilter = {},
      onSelectCard = {},
      onToggleFlip = {},
      onToggleReveal = {},
      onCopyNumber = {},
      onCopyExpiry = {},
      onCopyCvv = {},
      onFloatPip = {},
      onOpenAdd = {},
      onOpenEdit = {},
      onToggleViewMode = {},
      onOpenSettings = {},
      onActiveCardBoundsChanged = {},
      onTrySampleCards = {},
    )
  }
}

@Composable
private fun EmptyStatePrimaryBelowHost(dark: Boolean) {
  DeckTheme(
    preference = if (dark) ThemePreference.DARK else ThemePreference.LIGHT,
    darkTone = DarkSurfaceTone.NEAR_DARK,
  ) {
    DeckMainScreen(
      cards = emptyList(),
      filter = DeckFilter.ALL,
      activeCardId = null,
      isFlipped = false,
      isNumberRevealed = false,
      copiedField = null,
      settings = AppSettings(themePreference = if (dark) ThemePreference.DARK else ThemePreference.LIGHT),
      isLocked = false,
      lockError = null,
      onUnlockClick = {},
      onSelectFilter = {},
      onSelectCard = {},
      onToggleFlip = {},
      onToggleReveal = {},
      onCopyNumber = {},
      onCopyExpiry = {},
      onCopyCvv = {},
      onFloatPip = {},
      onOpenAdd = {},
      onOpenEdit = {},
      onToggleViewMode = {},
      onOpenSettings = {},
      onActiveCardBoundsChanged = {},
      onTrySampleCards = {},
    )
  }
}

@Preview(name = "82A. Empty State (CTA Below + Bottom Restore) · Light", showBackground = true, widthDp = 390, heightDp = 844)
@Composable
fun EmptyStatePrimaryBelowLightPreview() = EmptyStatePrimaryBelowHost(dark = false)

@Preview(name = "82B. Empty State (CTA Below + Bottom Restore) · Dark", showBackground = true, widthDp = 390, heightDp = 844)
@Composable
fun EmptyStatePrimaryBelowDarkPreview() = EmptyStatePrimaryBelowHost(dark = true)

@Preview(name = "84A. Add Card Smart Picker (Bank Chips) · Light", showBackground = true, widthDp = 390, heightDp = 844)
@Composable
fun AddCardSmartPickerBanksLightPreview() {
  DeckTheme(preference = ThemePreference.LIGHT, region = WalletRegion.INDIA) {
    Box(
      modifier =
        Modifier
          .fillMaxSize()
          .background(DeckPalette.colors.surface)
          .padding(top = 18.dp),
    ) {
      AddEditCardContent(
        existingCard = null,
        defaultKind = CardKind.CREDIT,
        onDismiss = {},
        onSave = {},
      )
    }
  }
}

@Preview(name = "84B. Add Card Smart Picker (HDFC Variants) · Dark", showBackground = true, widthDp = 390, heightDp = 844)
@Composable
fun AddCardSmartPickerVariantsDarkPreview() {
  DeckTheme(
    preference = ThemePreference.DARK,
    darkTone = DarkSurfaceTone.NEAR_DARK,
    region = WalletRegion.INDIA,
  ) {
    Box(
      modifier =
        Modifier
          .fillMaxSize()
          .background(DeckPalette.colors.surface)
          .padding(top = 18.dp),
    ) {
      AddEditCardContent(
        existingCard = null,
        defaultKind = CardKind.CREDIT,
        initialNickname = "HDFC ",
        onDismiss = {},
        onSave = {},
      )
    }
  }
}
