package com.deck.wallet.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.deck.wallet.R
import com.deck.wallet.model.WalletRegion
import com.deck.wallet.ui.components.EmvChip
import com.deck.wallet.ui.components.liquidGlassCapsule
import com.deck.wallet.ui.theme.DeckIcons
import com.deck.wallet.ui.theme.DeckPalette
import kotlinx.coroutines.launch

enum class WalletDeckProPlan {
  LIFETIME,
  YEARLY,
}

@Immutable
data class PaywallPricingDisplay(
  val lifetimeFormatted: String = "$7.99",
  val yearlyFormatted: String = "$3.99",
  val yearlyThreeYearComparison: String = "$11.97 over 3 yrs",
  val currencyHint: String = "Local currency set by Google Play",
) {
  companion object {
    fun forRegion(region: WalletRegion): PaywallPricingDisplay =
      when (region.resolveEffectiveRegion()) {
        WalletRegion.INDIA ->
          PaywallPricingDisplay(
            lifetimeFormatted = "₹399",
            yearlyFormatted = "₹199",
            yearlyThreeYearComparison = "₹597 over 3 yrs",
            currencyHint = "Price localized by Google Play",
          )
        WalletRegion.UK ->
          PaywallPricingDisplay(
            lifetimeFormatted = "£6.99",
            yearlyFormatted = "£3.49",
            yearlyThreeYearComparison = "£10.47 over 3 yrs",
            currencyHint = "Local currency set by Google Play",
          )
        WalletRegion.EUROPE ->
          PaywallPricingDisplay(
            lifetimeFormatted = "€7.99",
            yearlyFormatted = "€3.99",
            yearlyThreeYearComparison = "€11.97 over 3 yrs",
            currencyHint = "Local currency set by Google Play",
          )
        WalletRegion.US, WalletRegion.AUTO ->
          PaywallPricingDisplay()
      }
  }
}

private data class PaywallStoryChapter(
  val tabLabel: String,
  val headline: String,
  val subline: String,
)

private val PAYWALL_CHAPTERS =
  listOf(
    PaywallStoryChapter(
      tabLabel = "Float checkout",
      headline = "Float card details right over any checkout",
      subline = "Keep card number, expiry, and CVV pinned in Picture-in-Picture while paying in other apps",
    ),
    PaywallStoryChapter(
      tabLabel = "Unlimited deck",
      headline = "Hold every card and bank account in one stack",
      subline = "Go beyond 5 starter slots with regional debit, credit, and bank routing formats worldwide",
    ),
    PaywallStoryChapter(
      tabLabel = "Offline vault",
      headline = "Zero internet access, encrypted on your phone",
      subline = "Hardware-backed Keystore encryption plus portable .deck backups with no account required",
    ),
  )

@Composable
fun WalletDeckProSheet(
  freeFloatsRemaining: Int,
  freeFloatsTotal: Int = 5,
  initialPlan: WalletDeckProPlan = WalletDeckProPlan.LIFETIME,
  pricing: PaywallPricingDisplay = PaywallPricingDisplay(),
  onContinue: (WalletDeckProPlan) -> Unit,
  onRestorePurchase: () -> Unit,
  onDismiss: () -> Unit,
) {
  var selectedPlan by remember { mutableStateOf(initialPlan) }

  Dialog(
    onDismissRequest = onDismiss,
    properties =
      DialogProperties(
        usePlatformDefaultWidth = false,
        decorFitsSystemWindows = false,
      ),
  ) {
    val colors = DeckPalette.colors
    WalletDeckProPaywallContent(
      freeFloatsRemaining = freeFloatsRemaining,
      freeFloatsTotal = freeFloatsTotal,
      selectedPlan = selectedPlan,
      onSelectPlan = { selectedPlan = it },
      pricing = pricing,
      onContinue = { onContinue(selectedPlan) },
      onRestorePurchase = onRestorePurchase,
      onDismiss = onDismiss,
      modifier =
        Modifier
          .fillMaxSize()
          .background(colors.background)
          .statusBarsPadding()
          .navigationBarsPadding(),
    )
  }
}

@Composable
fun WalletDeckProPaywallContent(
  freeFloatsRemaining: Int,
  freeFloatsTotal: Int = 5,
  selectedPlan: WalletDeckProPlan = WalletDeckProPlan.LIFETIME,
  onSelectPlan: (WalletDeckProPlan) -> Unit = {},
  pricing: PaywallPricingDisplay = PaywallPricingDisplay(),
  initialStoryPage: Int = 0,
  onContinue: () -> Unit = {},
  onRestorePurchase: () -> Unit = {},
  onDismiss: () -> Unit = {},
  modifier: Modifier = Modifier,
) {
  val colors = DeckPalette.colors
  val haptics = LocalHapticFeedback.current
  val scope = rememberCoroutineScope()
  val pagerState =
    rememberPagerState(
      initialPage = initialStoryPage.coerceIn(0, PAYWALL_CHAPTERS.lastIndex),
      pageCount = { PAYWALL_CHAPTERS.size },
    )
  val clampedRemaining = freeFloatsRemaining.coerceIn(0, freeFloatsTotal)
  val exhausted = clampedRemaining == 0
  val activeChapter = PAYWALL_CHAPTERS[pagerState.currentPage]

  Column(
    modifier =
      modifier
        .fillMaxSize()
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 20.dp, vertical = 12.dp),
  ) {
    // 1. Quiet utility bar: counter state on left, dismiss on right
    Row(
      modifier = Modifier.fillMaxWidth().height(40.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Row(
        modifier =
          Modifier
            .clip(CircleShape)
            .background(if (exhausted) colors.coralTint else colors.surface)
            .border(
              width = 0.8.dp,
              color = if (exhausted) colors.coral.copy(alpha = 0.35f) else colors.hairline,
              shape = CircleShape,
            )
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Box(
          modifier =
            Modifier
              .size(6.dp)
              .clip(CircleShape)
              .background(if (exhausted) colors.coral else colors.positive),
        )
        Text(
          text =
            if (exhausted) {
              "$freeFloatsTotal of $freeFloatsTotal free floats used"
            } else {
              "$clampedRemaining of $freeFloatsTotal free floats left"
            },
          style = TextStyle(fontFeatureSettings = "tnum"),
          fontSize = 12.sp,
          fontWeight = FontWeight.Medium,
          color = if (exhausted) colors.coral else colors.textSecondary,
        )
      }

      Box(
        modifier =
          Modifier
            .size(34.dp)
            .clip(CircleShape)
            .background(colors.surface)
            .border(0.8.dp, colors.hairline, CircleShape)
            .clickable { onDismiss() },
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = DeckIcons.Close,
          contentDescription = "Close",
          tint = colors.textSecondary,
          modifier = Modifier.size(16.dp),
        )
      }
    }

    Spacer(Modifier.height(12.dp))

    // 2. Hero Product Story Stage (3 swipeable or clickable product dioramas)
    val stageBgBrush =
      if (colors.isDark) {
        Brush.verticalGradient(listOf(Color(0xFF1A1C24), Color(0xFF121319)))
      } else {
        Brush.verticalGradient(listOf(Color(0xFFF9FAFC), Color(0xFFECEEF3)))
      }

    Box(
      modifier =
        Modifier
          .fillMaxWidth()
          .height(236.dp)
          .clip(RoundedCornerShape(24.dp))
          .background(stageBgBrush)
          .border(0.8.dp, colors.hairline, RoundedCornerShape(24.dp)),
    ) {
      HorizontalPager(
        state = pagerState,
        modifier = Modifier.fillMaxSize(),
      ) { page ->
        when (page) {
          0 -> FloatCheckoutDiorama(modifier = Modifier.fillMaxSize())
          1 -> UnlimitedLeatherPocketDiorama(modifier = Modifier.fillMaxSize())
          else -> OfflineVaultDiorama(modifier = Modifier.fillMaxSize())
        }
      }
    }

    Spacer(Modifier.height(12.dp))

    // 3. Chapter Switcher Track (grounded segmented control)
    Row(
      modifier =
        Modifier
          .fillMaxWidth()
          .clip(CircleShape)
          .background(if (colors.isDark) Color(0xFF15171F) else Color(0xFFDCDFE5))
          .border(0.8.dp, colors.hairline, CircleShape)
          .padding(3.dp),
      horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
      PAYWALL_CHAPTERS.forEachIndexed { index, chapter ->
        val isActive = pagerState.currentPage == index
        val bg by animateColorAsState(
          targetValue = if (isActive) colors.surface else Color.Transparent,
          animationSpec = tween(160),
          label = "chapterTabBg",
        )
        Box(
          modifier =
            Modifier
              .weight(1f)
              .height(30.dp)
              .clip(CircleShape)
              .background(bg)
              .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
              ) {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                scope.launch { pagerState.animateScrollToPage(index) }
              },
          contentAlignment = Alignment.Center,
        ) {
          Text(
            text = chapter.tabLabel,
            fontSize = 11.5.sp,
            fontWeight = if (isActive) FontWeight.SemiBold else FontWeight.Normal,
            color = if (isActive) colors.textPrimary else colors.textMuted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
      }
    }

    Spacer(Modifier.height(20.dp))

    // 4. Story Headline & Supporting Outcome Copy (smooth transition per beat)
    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Image(
        painter = painterResource(id = R.drawable.walletdeck_emblem),
        contentDescription = null,
        modifier = Modifier.size(18.dp),
      )
      Text(
        text = "WalletDeck Pro",
        fontSize = 13.sp,
        fontWeight = FontWeight.SemiBold,
        color = colors.coral,
      )
    }

    Spacer(Modifier.height(8.dp))

    AnimatedContent(
      targetState = activeChapter,
      transitionSpec = {
        fadeIn(tween(180)) togetherWith fadeOut(tween(120))
      },
      label = "paywallChapterCopy",
    ) { chapter ->
      Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
          text = chapter.headline,
          fontSize = 23.sp,
          lineHeight = 29.sp,
          letterSpacing = (-0.3).sp,
          fontWeight = FontWeight.SemiBold,
          color = colors.textPrimary,
        )
        Text(
          text = chapter.subline,
          fontSize = 13.sp,
          lineHeight = 19.sp,
          color = colors.textSecondary,
        )
      }
    }

    Spacer(Modifier.height(20.dp))

    // 5. Side-by-Side Value Contrast: Yearly (3-yr cumulative) vs Lifetime (pays off in 24 mo)
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      PlanComparisonTile(
        title = "Yearly",
        priceLabel = pricing.yearlyFormatted,
        periodSuffix = "/ yr",
        ribbonText = null,
        topAnchorCaption = "Flexible",
        mathHeadline = pricing.yearlyThreeYearComparison,
        mathFootnote = "Cancel anytime",
        highlightCoral = false,
        selected = selectedPlan == WalletDeckProPlan.YEARLY,
        onClick = {
          haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
          onSelectPlan(WalletDeckProPlan.YEARLY)
        },
        modifier = Modifier.weight(1f),
      )

      PlanComparisonTile(
        title = "Lifetime",
        priceLabel = pricing.lifetimeFormatted,
        periodSuffix = "once",
        ribbonText = "Pay once",
        topAnchorCaption = null,
        mathHeadline = "Breaks even in 24 mo",
        mathFootnote = "Every update included",
        highlightCoral = true,
        selected = selectedPlan == WalletDeckProPlan.LIFETIME,
        onClick = {
          haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
          onSelectPlan(WalletDeckProPlan.LIFETIME)
        },
        modifier = Modifier.weight(1f),
      )
    }

    Spacer(Modifier.height(16.dp))

    // 6. Primary Tactile Action Button
    val ctaText =
      when (selectedPlan) {
        WalletDeckProPlan.LIFETIME -> "Own Lifetime Pro · ${pricing.lifetimeFormatted}"
        WalletDeckProPlan.YEARLY -> "Continue Yearly · ${pricing.yearlyFormatted}/yr"
      }
    Box(
      modifier =
        Modifier
          .fillMaxWidth()
          .height(52.dp)
          .clip(CircleShape)
          .background(colors.primaryAction)
          .clickable {
            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
            onContinue()
          },
      contentAlignment = Alignment.Center,
    ) {
      Text(
        text = ctaText,
        style = TextStyle(fontFeatureSettings = "tnum"),
        fontSize = 15.sp,
        fontWeight = FontWeight.SemiBold,
        color = colors.onPrimaryAction,
      )
    }

    Spacer(Modifier.height(12.dp))

    // 7. Quiet Play Billing & Currency Transparency Footer
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.Center,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Text(
        text = "Restore purchase",
        fontSize = 12.sp,
        fontWeight = FontWeight.Medium,
        color = colors.textSecondary,
        modifier =
          Modifier
            .clip(RoundedCornerShape(6.dp))
            .clickable { onRestorePurchase() }
            .padding(horizontal = 8.dp, vertical = 4.dp),
      )
      Text(
        text = "·",
        fontSize = 12.sp,
        color = colors.textMuted,
      )
      Spacer(Modifier.width(8.dp))
      Text(
        text = pricing.currencyHint,
        fontSize = 12.sp,
        color = colors.textMuted,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }

    Spacer(Modifier.height(8.dp))
  }
}

@Composable
private fun PlanComparisonTile(
  title: String,
  priceLabel: String,
  periodSuffix: String,
  ribbonText: String?,
  topAnchorCaption: String?,
  mathHeadline: String,
  mathFootnote: String,
  highlightCoral: Boolean,
  selected: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val colors = DeckPalette.colors
  val activeAccent = if (highlightCoral) colors.coral else colors.textPrimary
  val borderColor by animateColorAsState(
    targetValue = if (selected) activeAccent else colors.hairline,
    animationSpec = tween(160),
    label = "planTileBorder",
  )
  val bgColor by animateColorAsState(
    targetValue =
      when {
        selected && highlightCoral -> colors.coralTint
        selected -> colors.raised
        else -> colors.surface
      },
    animationSpec = tween(160),
    label = "planTileBg",
  )

  Column(
    modifier =
      modifier
        .clip(RoundedCornerShape(20.dp))
        .background(bgColor)
        .border(
          width = if (selected) 1.5.dp else 0.8.dp,
          color = borderColor,
          shape = RoundedCornerShape(20.dp),
        )
        .clickable(
          interactionSource = remember { MutableInteractionSource() },
          indication = null,
          onClick = onClick,
        )
        .padding(16.dp),
  ) {
    // Fixed 24dp header slot so both plan cards keep horizontal price baseline alignment
    Row(
      modifier = Modifier.fillMaxWidth().height(24.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      if (ribbonText != null) {
        Text(
          text = ribbonText,
          fontSize = 11.sp,
          fontWeight = FontWeight.SemiBold,
          color = Color.White,
          modifier =
            Modifier
              .clip(CircleShape)
              .background(colors.coral)
              .padding(horizontal = 8.dp, vertical = 3.dp),
        )
      } else {
        Text(
          text = topAnchorCaption.orEmpty(),
          fontSize = 11.sp,
          fontWeight = FontWeight.Medium,
          color = colors.textMuted,
        )
      }

      Box(
        modifier =
          Modifier
            .size(18.dp)
            .clip(CircleShape)
            .background(
              when {
                selected && highlightCoral -> colors.coral
                selected -> colors.primaryAction
                else -> Color.Transparent
              },
            )
            .border(
              width = if (selected) 0.dp else 1.4.dp,
              color = if (selected) Color.Transparent else colors.textMuted,
              shape = CircleShape,
            ),
        contentAlignment = Alignment.Center,
      ) {
        if (selected) {
          Icon(
            imageVector = DeckIcons.Check,
            contentDescription = null,
            tint = if (highlightCoral) Color.White else colors.onPrimaryAction,
            modifier = Modifier.size(11.dp),
          )
        }
      }
    }

    Spacer(Modifier.height(10.dp))

    Text(
      text = title,
      fontSize = 14.sp,
      fontWeight = FontWeight.Medium,
      color = if (selected) colors.textPrimary else colors.textSecondary,
    )

    Spacer(Modifier.height(4.dp))

    Row(
      verticalAlignment = Alignment.Bottom,
      horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
      Text(
        text = priceLabel,
        style = TextStyle(fontFeatureSettings = "tnum"),
        fontSize = 24.sp,
        fontWeight = FontWeight.SemiBold,
        color = colors.textPrimary,
      )
      Text(
        text = periodSuffix,
        fontSize = 12.sp,
        color = colors.textMuted,
        modifier = Modifier.padding(bottom = 3.dp),
      )
    }

    Spacer(Modifier.height(12.dp))

    Box(
      modifier =
        Modifier
          .fillMaxWidth()
          .height(0.8.dp)
          .background(colors.hairline),
    )

    Spacer(Modifier.height(10.dp))

    Text(
      text = mathHeadline,
      style = TextStyle(fontFeatureSettings = "tnum"),
      fontSize = 12.sp,
      fontWeight = FontWeight.Medium,
      color = if (highlightCoral) colors.coral else colors.textSecondary,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
    )
    Spacer(Modifier.height(2.dp))
    Text(
      text = mathFootnote,
      fontSize = 11.sp,
      color = colors.textMuted,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
    )
  }
}

/**
 * Hero Story Beat 1: Realistic browser checkout sheet underneath a floating PiP card window.
 * Visually conveys "zero app-switching at checkout" without needing a word of explanation.
 */
@Composable
private fun FloatCheckoutDiorama(modifier: Modifier = Modifier) {
  val colors = DeckPalette.colors
  val browserSurface = if (colors.isDark) Color(0xFF222531) else Color.White
  val fieldSurface = if (colors.isDark) Color(0xFF181A22) else Color(0xFFF3F4F8)

  BoxWithConstraints(
    modifier = modifier.padding(horizontal = 16.dp, vertical = 14.dp),
  ) {
    // 1. Recessed browser checkout card on top-left
    Column(
      modifier =
        Modifier
          .width(214.dp)
          .align(Alignment.TopStart)
          .graphicsLayer {
            rotationZ = -2.2f
          }
          .shadow(
            elevation = if (colors.isDark) 10.dp else 6.dp,
            shape = RoundedCornerShape(16.dp),
            ambientColor = Color(0x24000000),
            spotColor = Color(0x36000000),
          )
          .clip(RoundedCornerShape(16.dp))
          .background(browserSurface)
          .border(0.8.dp, colors.hairline, RoundedCornerShape(16.dp))
          .padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Icon(
            imageVector = DeckIcons.Lock,
            contentDescription = null,
            tint = colors.textMuted,
            modifier = Modifier.size(11.dp),
          )
          Text(
            text = "store checkout",
            fontSize = 11.sp,
            color = colors.textSecondary,
          )
        }
        Text(
          text = "$48.00",
          style = TextStyle(fontFeatureSettings = "tnum"),
          fontSize = 12.sp,
          fontWeight = FontWeight.SemiBold,
          color = colors.textPrimary,
        )
      }

      // Active target field
      Column(
        modifier =
          Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(fieldSurface)
            .border(1.dp, colors.coral.copy(alpha = 0.65f), RoundedCornerShape(8.dp))
            .padding(horizontal = 10.dp, vertical = 7.dp),
      ) {
        Text(
          text = "Card number",
          fontSize = 9.sp,
          color = colors.textMuted,
        )
        Text(
          text = "4147 2021 ••••",
          style = TextStyle(fontFeatureSettings = "tnum"),
          fontSize = 12.sp,
          fontWeight = FontWeight.Medium,
          color = colors.textPrimary,
        )
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Box(
          modifier =
            Modifier
              .weight(1f)
              .clip(RoundedCornerShape(8.dp))
              .background(fieldSurface)
              .padding(horizontal = 10.dp, vertical = 6.dp),
        ) {
          Text(
            text = "08/29",
            style = TextStyle(fontFeatureSettings = "tnum"),
            fontSize = 11.sp,
            color = colors.textSecondary,
          )
        }
        Box(
          modifier =
            Modifier
              .weight(0.75f)
              .clip(RoundedCornerShape(8.dp))
              .background(fieldSurface)
              .padding(horizontal = 10.dp, vertical = 6.dp),
        ) {
          Text(
            text = "418",
            style = TextStyle(fontFeatureSettings = "tnum"),
            fontSize = 11.sp,
            color = colors.textSecondary,
          )
        }
      }
    }

    // 2. Elevated WalletDeck Floating PiP Window hovering at bottom-right
    Column(
      modifier =
        Modifier
          .width(210.dp)
          .align(Alignment.BottomEnd)
          .offset(y = (-4).dp)
          .graphicsLayer {
            rotationZ = 1.6f
          }
          .shadow(
            elevation = 16.dp,
            shape = RoundedCornerShape(16.dp),
            ambientColor = Color(0x40000000),
            spotColor = Color(0x50000000),
          )
          .clip(RoundedCornerShape(16.dp))
          .background(
            Brush.linearGradient(
              listOf(Color(0xFF1A2B4C), Color(0xFF0E172A)),
            ),
          )
          .border(1.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(16.dp))
          .padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          EmvChip(gold = true, width = 20.dp, height = 14.dp)
          Text(
            text = "Chase Sapphire",
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
            color = Color.White.copy(alpha = 0.90f),
          )
        }
        Text(
          text = "PiP",
          fontSize = 10.sp,
          fontWeight = FontWeight.SemiBold,
          color = Color.White,
          modifier =
            Modifier
              .clip(CircleShape)
              .background(Color(0xFFF44D27))
              .padding(horizontal = 7.dp, vertical = 2.dp),
        )
      }

      Text(
        text = "4147 2021 8890 4312",
        style = TextStyle(fontFeatureSettings = "tnum", fontFamily = FontFamily.Monospace),
        fontSize = 13.sp,
        fontWeight = FontWeight.SemiBold,
        color = Color.White,
      )

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
          Text(
            text = "Exp 08/29",
            style = TextStyle(fontFeatureSettings = "tnum"),
            fontSize = 11.sp,
            color = Color.White.copy(alpha = 0.72f),
          )
          Text(
            text = "CVV 418",
            style = TextStyle(fontFeatureSettings = "tnum"),
            fontSize = 11.sp,
            color = Color.White.copy(alpha = 0.72f),
          )
        }
        Row(
          modifier =
            Modifier
              .clip(CircleShape)
              .background(Color.White.copy(alpha = 0.14f))
              .padding(horizontal = 8.dp, vertical = 3.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          Icon(
            imageVector = DeckIcons.Copy,
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier.size(10.dp),
          )
          Text(
            text = "Copy",
            fontSize = 10.sp,
            fontWeight = FontWeight.Medium,
            color = Color.White,
          )
        }
      }
    }
  }
}

/**
 * Hero Story Beat 2: Multi-card stack emerging from the signature terracotta pocket.
 */
@Composable
private fun UnlimitedLeatherPocketDiorama(modifier: Modifier = Modifier) {
  val colors = DeckPalette.colors
  val cards =
    listOf(
      Triple("Amex Gold", "•••• 1004", Color(0xFFB4873E)),
      Triple("HSBC Premier", "•••• 4216", Color(0xFF282B36)),
      Triple("HDFC Infinia", "•••• 6995", Color(0xFF1A2D50)),
    )

  Box(
    modifier = modifier.padding(horizontal = 24.dp, vertical = 14.dp),
    contentAlignment = Alignment.BottomCenter,
  ) {
    // 3 cascading fanned cards peeking above the pocket
    cards.forEachIndexed { idx, (name, digits, tint) ->
      val topOffset = (idx * 28).dp
      val cardWidthFraction = 0.74f + idx * 0.06f
      Box(
        modifier =
          Modifier
            .fillMaxWidth(cardWidthFraction)
            .height(92.dp)
            .align(Alignment.TopCenter)
            .offset(y = topOffset)
            .shadow(8.dp, RoundedCornerShape(14.dp))
            .clip(RoundedCornerShape(14.dp))
            .background(
              Brush.linearGradient(
                listOf(tint, tint.copy(alpha = 0.84f)),
              ),
            )
            .border(0.8.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(14.dp))
            .padding(horizontal = 14.dp, vertical = 10.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = name,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            color = Color.White,
          )
          Text(
            text = digits,
            style = TextStyle(fontFeatureSettings = "tnum"),
            fontSize = 11.sp,
            color = Color.White.copy(alpha = 0.78f),
          )
        }
      }
    }

    // Terracotta leather sleeve base with subtle stitched border & count badge
    Box(
      modifier =
        Modifier
          .fillMaxWidth(0.88f)
          .height(90.dp)
          .align(Alignment.BottomCenter)
          .shadow(14.dp, RoundedCornerShape(18.dp))
          .clip(RoundedCornerShape(18.dp))
          .background(
            Brush.verticalGradient(
              listOf(Color(0xFFE65C39), Color(0xFFD14826)),
            ),
          )
          .border(1.dp, Color.White.copy(alpha = 0.20f), RoundedCornerShape(18.dp)),
    ) {
      Canvas(modifier = Modifier.fillMaxSize().padding(6.dp)) {
        drawRoundRect(
          color = Color(0x55FFFFFF),
          cornerRadius = CornerRadius(12.dp.toPx(), 12.dp.toPx()),
          style =
            Stroke(
              width = 1.dp.toPx(),
              pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f), 0f),
            ),
        )
      }

      Row(
        modifier =
          Modifier
            .fillMaxSize()
            .padding(horizontal = 18.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Bottom,
      ) {
        Column {
          Text(
            text = "12 cards · 4 regions",
            style = TextStyle(fontFeatureSettings = "tnum"),
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            color = Color.White,
          )
          Text(
            text = "Credit, debit & bank details",
            fontSize = 11.sp,
            color = Color.White.copy(alpha = 0.80f),
          )
        }
        Text(
          text = "WD",
          fontSize = 16.sp,
          fontWeight = FontWeight.SemiBold,
          color = Color(0x661E0A04),
        )
      }
    }
  }
}

/**
 * Hero Story Beat 3: Local Keystore encryption + portable .deck file + zero internet permission.
 */
@Composable
private fun OfflineVaultDiorama(modifier: Modifier = Modifier) {
  val colors = DeckPalette.colors
  Column(
    modifier = modifier.padding(horizontal = 24.dp, vertical = 18.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.Center,
  ) {
    // Vault Dossier Card
    Row(
      modifier =
        Modifier
          .fillMaxWidth()
          .clip(RoundedCornerShape(18.dp))
          .background(colors.surface)
          .border(0.8.dp, colors.hairline, RoundedCornerShape(18.dp))
          .padding(16.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      Box(
        modifier =
          Modifier
            .size(44.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(colors.coralTint)
            .border(0.8.dp, colors.coral.copy(alpha = 0.35f), RoundedCornerShape(12.dp)),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = DeckIcons.ShieldCheck,
          contentDescription = null,
          tint = colors.coral,
          modifier = Modifier.size(20.dp),
        )
      }
      Column(
        modifier = Modifier.weight(1f),
        verticalArrangement = Arrangement.spacedBy(2.dp),
      ) {
        Text(
          text = "wallet-backup.deck",
          style = TextStyle(fontFamily = FontFamily.Monospace),
          fontSize = 13.sp,
          fontWeight = FontWeight.SemiBold,
          color = colors.textPrimary,
        )
        Text(
          text = "AES-256 encrypted · stays on your device",
          fontSize = 11.5.sp,
          color = colors.textSecondary,
        )
      }
    }

    Spacer(Modifier.height(12.dp))

    // Zero network specs row
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      VaultSpecChip(
        label = "Internet permission",
        value = "None",
        modifier = Modifier.weight(1f),
      )
      VaultSpecChip(
        label = "Cloud telemetry",
        value = "0 bytes",
        modifier = Modifier.weight(1f),
      )
    }
  }
}

@Composable
private fun VaultSpecChip(
  label: String,
  value: String,
  modifier: Modifier = Modifier,
) {
  val colors = DeckPalette.colors
  Column(
    modifier =
      modifier
        .clip(RoundedCornerShape(14.dp))
        .background(colors.surface)
        .border(0.8.dp, colors.hairline, RoundedCornerShape(14.dp))
        .padding(horizontal = 14.dp, vertical = 12.dp),
    verticalArrangement = Arrangement.spacedBy(2.dp),
  ) {
    Text(
      text = label,
      fontSize = 11.sp,
      color = colors.textMuted,
    )
    Text(
      text = value,
      style = TextStyle(fontFeatureSettings = "tnum"),
      fontSize = 14.sp,
      fontWeight = FontWeight.SemiBold,
      color = colors.textPrimary,
    )
  }
}

/**
 * Contextual floating PiP dock pill showing the remaining free floats counter.
 */
@Composable
fun FloatOverAppsActionPill(
  freeFloatsRemaining: Int?,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val colors = DeckPalette.colors
  val haptics = LocalHapticFeedback.current
  val exhausted = freeFloatsRemaining == 0

  Row(
    modifier =
      modifier
        .shadow(6.dp, CircleShape, ambientColor = Color(0x18101624), spotColor = Color(0x220D1522))
        .clip(CircleShape)
        .liquidGlassCapsule(darkGlass = colors.isDark)
        .clickable {
          haptics.performHapticFeedback(HapticFeedbackType.LongPress)
          onClick()
        }
        .padding(start = 16.dp, end = if (freeFloatsRemaining != null) 10.dp else 18.dp, top = 9.dp, bottom = 9.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    Icon(
      imageVector = DeckIcons.PipWindow,
      contentDescription = "Minimize card to float over other apps",
      tint = colors.textPrimary,
      modifier = Modifier.size(16.dp),
    )
    Text(
      text = "Float over apps",
      fontSize = 13.sp,
      fontWeight = FontWeight.SemiBold,
      color = colors.textPrimary,
    )
    if (freeFloatsRemaining != null) {
      Box(
        modifier =
          Modifier
            .clip(CircleShape)
            .background(if (exhausted) colors.coralTint else colors.chipSurface)
            .border(
              width = 0.8.dp,
              color = if (exhausted) colors.coral.copy(alpha = 0.4f) else colors.hairline,
              shape = CircleShape,
            )
            .padding(horizontal = 8.dp, vertical = 3.dp),
      ) {
        Text(
          text = if (exhausted) "Pro" else "$freeFloatsRemaining left",
          style = TextStyle(fontFeatureSettings = "tnum"),
          fontSize = 11.sp,
          fontWeight = FontWeight.Medium,
          color = if (exhausted) colors.coral else colors.textSecondary,
        )
      }
    }
  }
}
