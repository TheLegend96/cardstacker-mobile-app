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
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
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
import kotlin.math.PI
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin

/**
 * Interactive / previewable metallic Titanium Cardholder launch & fan-out choreography:
 *
 * - launchProgress = 0.0f  -> Stage 1 (0–350ms hold): Metallic holder sits in center with
 *                             compressed cards tucked cleanly inside its dark pocket cavity
 *                             (zero protrusion out the bottom).
 * - launchProgress = 0.42f -> Stage 2 (350–650ms descend & eject): Wallet glides downward while
 *                             cards slide UPWARD right out of the curved silver lip and begin
 *                             peeling apart into their 3D stack.
 * - launchProgress = 1.0f  -> Stage 3 (Settled): Cards fanned in asymmetric 3D perspective;
 *                             titanium sleeve docked at bottom with crisp '+' clasp button
 *                             seated in the top U-notch and 'All / Credit / Debit' inside.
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

  // Normalized timing curves:
  // Beat A: Wallet glides from center -> bottom dock smoothly across (0.10 -> 0.78)
  val dropT = CubicBezierEasing(0.38f, 0.0f, 0.22f, 1f).transform(((p - 0.10f) / 0.68f).coerceIn(0f, 1f))
  // Beat B: Cards emerge directly from the unsheathing sleeve and fan into full 3D perspective (0.20 -> 0.94)
  val fanT = CubicBezierEasing(0.22f, 0.85f, 0.30f, 1f).transform(((p - 0.20f) / 0.74f).coerceIn(0f, 1f))
  // Beat C: Subtle physical follow-through while the sleeve unsheathes off the deck (returns to 0 at start & end)
  val sheathFollowDp = 24f * sin(PI * dropT).toFloat()
  // Beat D: Dock controls (+ clasp button & All/Credit/Debit pills) appear once wallet locks into dock
  val dockUiT = LinearOutSlowInEasing.transform(((p - 0.64f) / 0.32f).coerceIn(0f, 1f))

  BoxWithConstraints(
    modifier =
      modifier
        .fillMaxSize()
        .background(Color(0xFFEAEAEC))
        .statusBarsPadding()
        .navigationBarsPadding(),
  ) {
    val viewportW = maxWidth.value
    val viewportH = maxHeight.value

    val logoHeightDp = 72f
    val logoTopBaseDp = 20f
    val logoSafeBottomDp = logoTopBaseDp + logoHeightDp + 14f

    // Sculpted titanium sleeve sizing: fits cleanly inside 390dp edges in BOTH center & docked states
    val walletAspect = 1.692f
    val centerWalletWidthDp = min(334f, viewportW * 0.855f)
    val dockWalletWidthDp = min(382f, viewportW * 0.975f)
    val walletWidthDp = lerp(centerWalletWidthDp, dockWalletWidthDp, dropT)
    val walletHeightDp = walletWidthDp / walletAspect

    val centerWalletTopDp = (viewportH - walletHeightDp) * 0.46f
    // Show top ~146dp of the docked metallic wallet so U-notch '+' and segmented pill sit cleanly
    val dockWalletTopDp = viewportH - 148f
    val currentWalletTopDp = lerp(centerWalletTopDp, dockWalletTopDp, dropT)

    val walletPitchX = lerp(4.0f, 0f, dropT)
    val walletLipCenterOffsetDp = walletHeightDp * 0.255f

    // Card stack geometry above the docked wallet
    val plusTopSettledDp = dockWalletTopDp + (dockWalletWidthDp / walletAspect) * 0.255f - 25f
    val bottomStackClearance = (viewportH - plusTopSettledDp) + 26f
    val available = max(160f, viewportH - logoSafeBottomDp - bottomStackClearance)
    val cardWidthDp = min(440f, min(viewportW * 0.87f, available / 1.24f))
    val cardHeightDp = cardWidthDp * 3f / 5f
    val ratio = cardWidthDp / 440f
    val maxSpreadDp = max(86f, available - cardHeightDp - 4f)
    val stackHeightForLayout = cardHeightDp + min(maxSpreadDp, max(136f, cardHeightDp * 1.18f))

    val settledOriginDp =
      (logoSafeBottomDp + (available - stackHeightForLayout) * 0.44f)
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
        painter = painterResource(id = R.drawable.deck_flame),
        contentDescription = "Deck",
        contentScale = ContentScale.Fit,
        modifier =
          Modifier
            .height(logoHeightDp.dp)
            .alpha(lerp(0.75f, 1f, dockUiT)),
      )
    }

    // 2. Metallic Wallet BACK SHELL (zIndex = 100): dark brushed upper cavity sits BEHIND tucked cards
    Box(
      modifier =
        Modifier
          .fillMaxWidth()
          .offset(y = currentWalletTopDp.dp)
          .zIndex(100f),
      contentAlignment = Alignment.TopCenter,
    ) {
      Image(
        painter = painterResource(id = R.drawable.deck_wallet_back),
        contentDescription = "Titanium Cardholder",
        contentScale = ContentScale.FillBounds,
        modifier =
          Modifier
            .width(walletWidthDp.dp)
            .height(walletHeightDp.dp)
            .graphicsLayer {
              rotationX = walletPitchX
              cameraDistance = 12f * density.density
            },
      )
    }

    // 3. Card Stack emerging from inside the wallet slot (zIndex = 200..320)
    // Order: cards[0] (HDFC Infinia) is FRONT-MOST; rear cards fan behind it upward.
    val ordered = cards.take(8).reversed() // reversed so back cards render first, cards[0] renders last (on top)
    val perspectiveDecay = 0.76f
    val maxBackDepth = (ordered.size - 1).toFloat().coerceAtLeast(1f)
    val decayDenom = (1f - perspectiveDecay.pow(maxBackDepth)).coerceAtLeast(0.001f)

    // Packed inside center wallet: card height (~144dp) stays strictly above the wallet's bottom rim (197dp)
    val packedWidthDp = centerWalletWidthDp * 0.74f
    val packedScale = packedWidthDp / cardWidthDp
    val centerWalletHeightDp = centerWalletWidthDp / walletAspect
    // Anchor packed origin to Stage 1 center wallet so cards interpolate monotonically without upward overshoot
    val packedOriginDp = centerWalletTopDp + centerWalletHeightDp * 0.14f

    Box(
      modifier =
        Modifier
          .fillMaxWidth()
          .zIndex(200f),
      contentAlignment = Alignment.TopCenter,
    ) {
      ordered.forEachIndexed { idxFromBack, card ->
        val depth = (ordered.size - 1 - idxFromBack).toFloat()
        val norm = (1f - perspectiveDecay.pow(depth)) / decayDenom
        val settledAbsYDp = settledOriginDp + frontBaseYDp * (1f - norm) * ratio
        val settledScale = 0.52f + 0.48f * 0.86f.pow(depth)

        // When inside wallet (fanT = 0): front card sits lowest inside pocket (+16dp),
        // behind cards peek cleanly upward in tight 3.6dp metallic strips inside the dark pocket slot!
        val packedAbsYDp = packedOriginDp + (16f - depth * 3.6f)
        val packedCardScale = packedScale - depth * 0.008f
        val yDp = lerp(packedAbsYDp, settledAbsYDp, fanT) + sheathFollowDp * (1f - depth * 0.09f).coerceAtLeast(0.25f)
        val scale = lerp(packedCardScale, settledScale, fanT)
        val cardZ = 200f + idxFromBack * 8f

        val isFront = idxFromBack == ordered.lastIndex
        val elev = if (p < 0.25f) 1.5.dp else (8f - depth * 0.9f).coerceIn(1.5f, 8f).dp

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
                  translationY = with(density) { (yDp - if (isFlipped) 12f else 0f).dp.toPx() }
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

    // 4. Metallic Wallet FRONT CURVED POCKET PLATE (zIndex = 400):
    // Overlaps the front of the lower stack while emerging (stages 1 & 2) so cards genuinely slide
    // UP out of the curved silver slot, then settles smoothly as the lower hardware dock.
    Box(
      modifier =
        Modifier
          .fillMaxWidth()
          .offset(y = currentWalletTopDp.dp)
          .zIndex(400f),
      contentAlignment = Alignment.TopCenter,
    ) {
      Image(
        painter = painterResource(id = R.drawable.deck_wallet_front),
        contentDescription = null,
        contentScale = ContentScale.FillBounds,
        modifier =
          Modifier
            .width(walletWidthDp.dp)
            .height(walletHeightDp.dp)
            .graphicsLayer {
              rotationX = walletPitchX
              cameraDistance = 12f * density.density
            },
      )
    }

    // 5. Contextual 'Float over apps' pill anchored cleanly above '+' when front card is flipped
    if (isFlipped && p > 0.85f) {
      val floatPillY =
        (plusTopSettledDp - 48f).coerceAtLeast(settledOriginDp + frontBaseYDp * ratio + cardHeightDp - 4f)
      Box(
        modifier =
          Modifier
            .fillMaxWidth()
            .offset(y = floatPillY.dp)
            .zIndex(520f),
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

    // 6. Tactile '+' release button nested right inside the curved titanium U-notch (zIndex = 600)
    if (dockUiT > 0.01f) {
      val plusSizeDp = 50f
      val plusTopDp = currentWalletTopDp + walletLipCenterOffsetDp - plusSizeDp / 2f
      Box(
        modifier =
          Modifier
            .fillMaxWidth()
            .offset(y = plusTopDp.dp)
            .zIndex(600f),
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
                elevation = 10.dp,
                shape = CircleShape,
                ambientColor = Color(0x26000000),
                spotColor = Color(0x42000000),
              )
              .clip(CircleShape)
              .background(Color.White)
              .border(1.dp, Color(0x1A000000), CircleShape),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = DeckIcons.Plus,
            contentDescription = "Add card",
            tint = Color(0xFF171718),
            modifier = Modifier.size(20.dp),
          )
        }
      }

      // 7. Frosted high-contrast 'All / Credit / Debit' segmented filter seated inside lower brushed face
      val filterTopDp = (currentWalletTopDp + walletLipCenterOffsetDp + 38f).coerceAtMost(viewportH - 58f)
      Box(
        modifier =
          Modifier
            .fillMaxWidth()
            .offset(y = filterTopDp.dp)
            .zIndex(600f),
        contentAlignment = Alignment.TopCenter,
      ) {
        Row(
          modifier =
            Modifier
              .graphicsLayer { alpha = dockUiT }
              .shadow(
                elevation = 8.dp,
                shape = CircleShape,
                ambientColor = Color(0x18000000),
                spotColor = Color(0x2C000000),
              )
              .clip(CircleShape)
              .background(Color(0xFFF6F6F8).copy(alpha = 0.94f))
              .border(1.dp, Color(0x22FFFFFF), CircleShape)
              .padding(4.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          listOf(DeckFilter.ALL to cards.size, DeckFilter.CREDIT to null, DeckFilter.DEBIT to null).forEach { (tab, badge) ->
            val selected = filter == tab
            Row(
              modifier =
                Modifier
                  .height(42.dp)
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
