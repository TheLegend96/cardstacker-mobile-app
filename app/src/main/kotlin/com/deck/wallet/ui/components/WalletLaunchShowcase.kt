package com.deck.wallet.ui.components

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.lerp
import androidx.compose.ui.zIndex
import com.deck.wallet.R
import com.deck.wallet.model.CardItem
import com.deck.wallet.model.DeckFilter
import com.deck.wallet.ui.theme.DeckIcons
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow

internal data class WalletMotionFrame(
  val dropT: Float,
  val fanT: Float,
  val dockUiT: Float,
  val walletTopDp: Float,
  val walletWidthDp: Float,
  val walletHeightDp: Float,
  val walletPitchX: Float,
  val centerWalletTopDp: Float,
  val centerWalletWidthDp: Float,
  val centerWalletHeightDp: Float,
  val dockWalletTopDp: Float,
  val dockWalletWidthDp: Float,
  val dockWalletHeightDp: Float,
  val plusSizeDp: Float,
  val plusCenterOffsetRatio: Float,
  val filterTopOffsetRatio: Float,
  val plusTopSettledDp: Float,
  val bottomDockReserveDp: Float,
)

internal object WalletHardwareMetrics {
  // Exact dimensions of deck_wallet_back.webp / deck_wallet_front.webp (880 x 519).
  // Trims just the outermost ~0.6% transparent edge per side (DOCK_VISIBLE_SPAN = 0.988f) so the
  // outer metallic bezel meets left and right edges cleanly with zero zoom or stretch distortion.
  const val WALLET_ASPECT = 880f / 519f
  private const val DOCK_VISIBLE_SPAN = 0.988f
  // Inside the centered U-notch, dark pocket interior spans y = 1.0%..32.2% of wallet height.
  const val PLUS_CENTER_RATIO = 0.163f
  const val PLUS_SIZE_DP = 44f
  const val FILTER_TOP_RATIO = 0.363f

  fun compute(
    viewportW: Float,
    viewportH: Float,
    navBarBottomDp: Float,
    launchProgress: Float,
  ): WalletMotionFrame {
    val p = launchProgress.coerceIn(0f, 1f)
    // Smooth architectural transition: hold cleanly at start, then glide wallet down & meet edges cleanly
    // while hero-proportioned cards rise smoothly out of the pocket in one fluid curve.
    val dropT = CubicBezierEasing(0.32f, 0.05f, 0.22f, 1.0f).transform(((p - 0.08f) / 0.72f).coerceIn(0f, 1f))
    val fanT = CubicBezierEasing(0.22f, 0.82f, 0.28f, 1.0f).transform(((p - 0.14f) / 0.78f).coerceIn(0f, 1f))
    val dockUiT = LinearOutSlowInEasing.transform(((p - 0.62f) / 0.34f).coerceIn(0f, 1f))

    // Settled docked wallet meets left/right screen edges flush without magnifying center contours
    val dockWalletWidthDp = viewportW / DOCK_VISIBLE_SPAN
    val dockWalletHeightDp = dockWalletWidthDp / WALLET_ASPECT
    val dockVisibleAboveNavDp = if (viewportH <= 540f) 124f else 138f
    val dockWalletTopDp = viewportH - navBarBottomDp - dockVisibleAboveNavDp

    // Starting centered wallet hugs hero-sized cards tightly with balanced 17dp titanium side rims
    val tentativeCardWidthDp = min(440f, viewportW * 0.87f)
    val centerWalletWidthDp = min(viewportW - 18f, tentativeCardWidthDp + 24f)
    val centerWalletHeightDp = centerWalletWidthDp / WALLET_ASPECT
    val centerWalletTopDp = (viewportH - navBarBottomDp - centerWalletHeightDp) * 0.50f

    val walletWidthDp = lerp(centerWalletWidthDp, dockWalletWidthDp, dropT)
    val walletHeightDp = walletWidthDp / WALLET_ASPECT
    val walletTopDp = lerp(centerWalletTopDp, dockWalletTopDp, dropT)
    val walletPitchX = lerp(3.5f, 0f, dropT)

    val plusTopSettledDp = dockWalletTopDp + dockWalletHeightDp * PLUS_CENTER_RATIO - PLUS_SIZE_DP / 2f
    val bottomDockReserveDp =
      if (viewportH <= 480f) navBarBottomDp + 120f
      else (viewportH - dockWalletTopDp) + 18f

    return WalletMotionFrame(
      dropT = dropT,
      fanT = fanT,
      dockUiT = dockUiT,
      walletTopDp = walletTopDp,
      walletWidthDp = walletWidthDp,
      walletHeightDp = walletHeightDp,
      walletPitchX = walletPitchX,
      centerWalletTopDp = centerWalletTopDp,
      centerWalletWidthDp = centerWalletWidthDp,
      centerWalletHeightDp = centerWalletHeightDp,
      dockWalletTopDp = dockWalletTopDp,
      dockWalletWidthDp = dockWalletWidthDp,
      dockWalletHeightDp = dockWalletHeightDp,
      plusSizeDp = PLUS_SIZE_DP,
      plusCenterOffsetRatio = PLUS_CENTER_RATIO,
      filterTopOffsetRatio = FILTER_TOP_RATIO,
      plusTopSettledDp = plusTopSettledDp,
      bottomDockReserveDp = bottomDockReserveDp,
    )
  }
}

/**
 * Interactive / previewable metallic Titanium Cardholder launch & fan-out choreography:
 *
 * - launchProgress = 0.0f  -> Stage 1 (Hold): Hero-sized 90%-width cards sit snugly inside the sleek
 *                             titanium holder with HDFC Infinia readable inside the U-notch.
 * - launchProgress = 0.42f -> Stage 2 (Eject & Stretch): Wallet glides downward and expands full-bleed
 *                             edge-to-end while cards peel smoothly upward out of the pocket.
 * - launchProgress = 1.0f  -> Stage 3 (Docked Shelf): Wallet spans end-to-end along the screen bottom,
 *                             '+' white clasp sits 100% inside the dark upper pocket interior, and
 *                             the frosted 'All / Credit / Debit' pill rests on the brushed silver shelf.
 */
@Composable
fun WalletLaunchShowcase(
  cards: List<CardItem>,
  launchProgress: Float,
  isFlipped: Boolean = false,
  filter: DeckFilter = DeckFilter.ALL,
  modifier: Modifier = Modifier,
) {
  val density = LocalDensity.current
  val p = launchProgress.coerceIn(0f, 1f)
  val navBarBottomDp = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding().value

  BoxWithConstraints(
    modifier =
      modifier
        .fillMaxSize()
        .background(Color(0xFFEAEAEC))
        .statusBarsPadding()
        .clipToBounds(),
  ) {
    val viewportW = maxWidth.value
    val viewportH = maxHeight.value

    val logoHeightDp = 72f
    val logoTopBaseDp = 22f
    val logoSafeBottomDp = logoTopBaseDp + logoHeightDp + 16f

    val frame =
      WalletHardwareMetrics.compute(
        viewportW = viewportW,
        viewportH = viewportH,
        navBarBottomDp = navBarBottomDp,
        launchProgress = p,
      )

    val available = max(160f, viewportH - logoSafeBottomDp - frame.bottomDockReserveDp)
    val cardWidthDp = min(440f, min(viewportW * 0.87f, available / 1.24f))
    val cardHeightDp = cardWidthDp * 3f / 5f
    val ratio = cardWidthDp / 440f
    val maxSpreadDp = max(86f, available - cardHeightDp - 4f)
    val stackHeightForLayout = cardHeightDp + min(maxSpreadDp, max(124f, cardHeightDp * 1.14f))

    val settledOriginDp =
      (logoSafeBottomDp + (available - stackHeightForLayout) * 0.48f)
        .coerceAtLeast(logoSafeBottomDp)
    val frontTopTargetDp = settledOriginDp + (stackHeightForLayout - cardHeightDp)
    val frontBaseYDp = (frontTopTargetDp - settledOriginDp) / ratio

    // 1. Sacred Deck flame logo at top
    Box(
      modifier =
        Modifier
          .fillMaxWidth()
          .padding(top = logoTopBaseDp.dp)
          .zIndex(20f),
      contentAlignment = Alignment.Center,
    ) {
      Image(
        painter = painterResource(id = R.drawable.walletdeck_emblem),
        contentDescription = "WalletDeck",
        contentScale = ContentScale.Fit,
        modifier =
          Modifier
            .height(logoHeightDp.dp)
            .alpha(lerp(0.82f, 1f, frame.dockUiT)),
      )
    }

    // 2. Metallic Wallet BACK SHELL (zIndex = 200): dark brushed upper cavity sits BEHIND tucked cards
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
        contentDescription = "Titanium Cardholder",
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

    // 3. Card Stack emerging from inside the wallet slot (zIndex = 300..880)
    val ordered = cards.take(8).reversed()
    val perspectiveDecay = 0.76f
    val maxBackDepth = (ordered.size - 1).toFloat().coerceAtLeast(1f)
    val decayDenom = (1f - perspectiveDecay.pow(maxBackDepth)).coerceAtLeast(0.001f)

    // Hero-sized 90% card width at start so cards never look miniature or oversized later
    val packedScaleBase = 0.90f
    // Front card sits at +4dp inside the top slot so 'HDFC Infinia •••• 6995' sits crisply inside U-notch
    // while its bottom stays safely above the bottom wallet rim (zero bottom bleed)
    val packedFrontTopDp = frame.centerWalletTopDp + 4f

    Box(
      modifier =
        Modifier
          .fillMaxSize()
          .zIndex(300f),
      contentAlignment = Alignment.TopCenter,
    ) {
      ordered.forEachIndexed { idxFromBack, card ->
        val depth = (ordered.size - 1 - idxFromBack).toFloat()
        val norm = (1f - perspectiveDecay.pow(depth)) / decayDenom
        val settledAbsYDp = settledOriginDp + frontBaseYDp * (1f - norm) * ratio
        val settledScale = 0.52f + 0.48f * 0.86f.pow(depth)

        val packedAbsYDp = packedFrontTopDp - depth * 5.2f
        val packedCardScale = (packedScaleBase - depth * 0.012f).coerceAtLeast(0.65f)
        val yDp = lerp(packedAbsYDp, settledAbsYDp, frame.fanT)
        val scale = lerp(packedCardScale, settledScale, frame.fanT)
        val cardZ = (820f - depth * 35f).coerceIn(300f, 880f)

        val isFront = idxFromBack == ordered.lastIndex
        val elev = lerp(2.0f, (8f - depth * 0.9f).coerceIn(1.5f, 8f), frame.fanT).dp

        if (isFront) {
          FlippableCard(
            card = card,
            isFlipped = isFlipped,
            numberRevealed = false,
            copiedField = null,
            onToggleFlip = {},
            onToggleReveal = {},
            onCopyNumber = {},
            onEdit = {},
            modifier =
              Modifier
                .width(cardWidthDp.dp)
                .zIndex(cardZ)
                .graphicsLayer {
                  translationY = with(density) { (yDp - if (isFlipped) 8f else 0f).dp.toPx() }
                  scaleX = scale
                  scaleY = scale
                  transformOrigin = TransformOrigin(0.5f, 0f)
                }
                .shadow(
                  elevation = elev,
                  shape = RoundedCornerShape(16.dp),
                  ambientColor = Color(0x18101620),
                  spotColor = Color(0x2E0D1522),
                ),
          )
        } else {
          Box(
            modifier =
              Modifier
                .width(cardWidthDp.dp)
                .aspectRatio(5f / 3f)
                .zIndex(cardZ)
                .graphicsLayer {
                  translationY = with(density) { yDp.dp.toPx() }
                  scaleX = scale
                  scaleY = scale
                  transformOrigin = TransformOrigin(0.5f, 0f)
                }
                .shadow(
                  elevation = elev,
                  shape = RoundedCornerShape(16.dp),
                  ambientColor = Color(0x14101620),
                  spotColor = Color(0x240D1522),
                )
                .clip(RoundedCornerShape(16.dp)),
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

    // 4. Metallic Wallet FRONT CURVED POCKET PLATE (zIndex = 900): stretches edge-to-end as bottom dock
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

    // 5. Contextual 'Float over apps' pill cleanly above the docked titanium shelf
    if (isFlipped && p > 0.85f) {
      val floatPillY =
        (frontTopTargetDp + cardHeightDp + 10f).coerceAtMost(frame.dockWalletTopDp - 44f)
      Box(
        modifier =
          Modifier
            .fillMaxWidth()
            .offset(y = floatPillY.dp)
            .zIndex(950f),
        contentAlignment = Alignment.TopCenter,
      ) {
        Row(
          modifier =
            Modifier
              .height(38.dp)
              .shadow(
                elevation = 8.dp,
                shape = CircleShape,
                ambientColor = Color(0x16000000),
                spotColor = Color(0x28000000),
              )
              .clip(CircleShape)
              .background(Color.White.copy(alpha = 0.96f))
              .border(1.dp, Color(0x14000000), CircleShape)
              .padding(horizontal = 16.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Icon(
            imageVector = DeckIcons.PipWindow,
            contentDescription = null,
            tint = Color(0xFF171718),
            modifier = Modifier.size(16.dp),
          )
          Text(
            text = "Float over apps",
            color = Color(0xFF171718),
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
          )
        }
      }
    }

    // 6. White circular '+' clasp nested 100% INSIDE the dark pocket cavity above the silver U-lip
    if (frame.dockUiT > 0.01f) {
      val plusTopDp =
        frame.walletTopDp + frame.walletHeightDp * frame.plusCenterOffsetRatio - frame.plusSizeDp / 2f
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
              .size(frame.plusSizeDp.dp)
              .graphicsLayer {
                val s = lerp(0.68f, 1f, frame.dockUiT)
                scaleX = s
                scaleY = s
                alpha = frame.dockUiT
              }
              .shadow(
                elevation = 8.dp,
                shape = CircleShape,
                ambientColor = Color(0x2A000000),
                spotColor = Color(0x44000000),
              )
              .clip(CircleShape)
              .background(Color.White)
              .border(1.dp, Color(0x18FFFFFF), CircleShape),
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

      // 7. Frosted high-contrast 'All / Credit / Debit' pill centered on the brushed silver shelf
      val filterTopDp =
        (frame.walletTopDp + frame.walletHeightDp * frame.filterTopOffsetRatio)
          .coerceAtMost(viewportH - navBarBottomDp - 52f)
      Box(
        modifier =
          Modifier
            .fillMaxWidth()
            .offset(y = filterTopDp.dp)
            .zIndex(960f),
        contentAlignment = Alignment.TopCenter,
      ) {
        Row(
          modifier =
            Modifier
              .graphicsLayer { alpha = frame.dockUiT }
              .shadow(
                elevation = 8.dp,
                shape = CircleShape,
                ambientColor = Color(0x18000000),
                spotColor = Color(0x2C000000),
              )
              .clip(CircleShape)
              .background(Color(0xFFF6F6F8).copy(alpha = 0.94f))
              .border(1.dp, Color(0x22FFFFFF), CircleShape)
              .padding(3.5.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          listOf(DeckFilter.ALL to cards.size, DeckFilter.CREDIT to null, DeckFilter.DEBIT to null).forEach { (tab, badge) ->
            val selected = filter == tab
            Row(
              modifier =
                Modifier
                  .height(38.dp)
                  .clip(CircleShape)
                  .background(if (selected) Color(0xFF171718) else Color.Transparent)
                  .padding(horizontal = 20.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
              Text(
                text = tab.label,
                color = if (selected) Color.White else Color(0xFF424348),
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
              )
              if (badge != null && selected) {
                Text(
                  text = "$badge",
                  color = Color.White.copy(alpha = 0.72f),
                  fontSize = 11.sp,
                  fontWeight = FontWeight.Medium,
                )
              }
            }
          }
        }
      }
    }
  }
}
