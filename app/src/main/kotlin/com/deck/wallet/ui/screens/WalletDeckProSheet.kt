package com.deck.wallet.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.deck.wallet.R
import com.deck.wallet.model.WalletRegion
import com.deck.wallet.ui.components.liquidGlassCapsule
import com.deck.wallet.ui.theme.DeckIcons
import com.deck.wallet.ui.theme.DeckPalette

enum class WalletDeckProPlan {
  LIFETIME,
  YEARLY,
}

enum class ProPaywallTrigger {
  GENERAL,
  PIP_LIMIT,
  CREDIT_LIMIT,
  SAVINGS_LIMIT,
}

@Immutable
data class PaywallPricingDisplay(
  val lifetimeFormatted: String = "$7.99",
  val yearlyFormatted: String = "$3.99",
  val currencyHint: String = "Billed via Google Play",
) {
  companion object {
    fun forRegion(region: WalletRegion): PaywallPricingDisplay =
      when (region.resolveEffectiveRegion()) {
        WalletRegion.INDIA ->
          PaywallPricingDisplay(
            lifetimeFormatted = "₹399",
            yearlyFormatted = "₹199",
            currencyHint = "Localized via Google Play",
          )
        WalletRegion.UK ->
          PaywallPricingDisplay(
            lifetimeFormatted = "£6.99",
            yearlyFormatted = "£3.49",
            currencyHint = "Billed via Google Play",
          )
        WalletRegion.EUROPE ->
          PaywallPricingDisplay(
            lifetimeFormatted = "€7.99",
            yearlyFormatted = "€3.99",
            currencyHint = "Billed via Google Play",
          )
        WalletRegion.US, WalletRegion.AUTO ->
          PaywallPricingDisplay()
      }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WalletDeckProSheet(
  freeFloatsRemaining: Int,
  freeFloatsTotal: Int = 5,
  trigger: ProPaywallTrigger = ProPaywallTrigger.GENERAL,
  initialPlan: WalletDeckProPlan = WalletDeckProPlan.LIFETIME,
  pricing: PaywallPricingDisplay = PaywallPricingDisplay(),
  onContinue: (WalletDeckProPlan) -> Unit,
  onRestorePurchase: () -> Unit,
  onDismiss: () -> Unit,
) {
  val colors = DeckPalette.colors
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  var selectedPlan by remember { mutableStateOf(initialPlan) }

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    containerColor = colors.surface,
    contentColor = colors.textPrimary,
    shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
    dragHandle = null,
  ) {
    WalletDeckProSheetContent(
      freeFloatsRemaining = freeFloatsRemaining,
      freeFloatsTotal = freeFloatsTotal,
      trigger = trigger,
      selectedPlan = selectedPlan,
      onSelectPlan = { selectedPlan = it },
      lifetimePriceLabel = pricing.lifetimeFormatted,
      yearlyPriceLabel = pricing.yearlyFormatted,
      footerProviderText = pricing.currencyHint,
      onContinue = { onContinue(selectedPlan) },
      onRestorePurchase = onRestorePurchase,
      onDismiss = onDismiss,
      modifier = Modifier.navigationBarsPadding(),
    )
  }
}

@Composable
fun WalletDeckProSheetContent(
  freeFloatsRemaining: Int,
  freeFloatsTotal: Int = 5,
  trigger: ProPaywallTrigger = ProPaywallTrigger.GENERAL,
  selectedPlan: WalletDeckProPlan = WalletDeckProPlan.LIFETIME,
  onSelectPlan: (WalletDeckProPlan) -> Unit = {},
  lifetimePriceLabel: String = "$7.99",
  yearlyPriceLabel: String = "$3.99",
  footerProviderText: String = "Billed via Google Play",
  onContinue: () -> Unit = {},
  onRestorePurchase: () -> Unit = {},
  onDismiss: () -> Unit = {},
  modifier: Modifier = Modifier,
) {
  val colors = DeckPalette.colors
  val haptics = LocalHapticFeedback.current
  val clampedRemaining = freeFloatsRemaining.coerceIn(0, freeFloatsTotal)
  val exhausted = clampedRemaining == 0 ||
    trigger == ProPaywallTrigger.CREDIT_LIMIT ||
    trigger == ProPaywallTrigger.SAVINGS_LIMIT ||
    trigger == ProPaywallTrigger.PIP_LIMIT

  val statusText =
    when (trigger) {
      ProPaywallTrigger.CREDIT_LIMIT -> "5 of 5 free credit slots used"
      ProPaywallTrigger.SAVINGS_LIMIT -> "2 of 2 free savings slots used"
      ProPaywallTrigger.PIP_LIMIT -> "0 of $freeFloatsTotal free floats left"
      ProPaywallTrigger.GENERAL ->
        if (clampedRemaining == 0) {
          "0 of $freeFloatsTotal free floats left"
        } else {
          "$clampedRemaining of $freeFloatsTotal free floats left"
        }
    }

  val headlineText =
    when (trigger) {
      ProPaywallTrigger.CREDIT_LIMIT -> "Add unlimited credit cards to your deck"
      ProPaywallTrigger.SAVINGS_LIMIT -> "Keep every savings account ready offline"
      ProPaywallTrigger.PIP_LIMIT -> "Keep floating cards above any app"
      ProPaywallTrigger.GENERAL ->
        if (clampedRemaining == 0) {
          "Keep floating cards above any app"
        } else {
          "Hold your entire wallet on device"
        }
    }

  Column(
    modifier =
      modifier
        .fillMaxWidth()
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 24.dp, vertical = 20.dp),
  ) {
    // Top header: emblem + product label + quiet close button
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Box(
          modifier =
            Modifier
              .size(40.dp)
              .clip(RoundedCornerShape(12.dp))
              .background(colors.raised)
              .border(0.8.dp, colors.hairline, RoundedCornerShape(12.dp)),
          contentAlignment = Alignment.Center,
        ) {
          Image(
            painter = painterResource(id = R.drawable.walletdeck_emblem),
            contentDescription = null,
            modifier = Modifier.size(28.dp),
          )
        }
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
          Text(
            text = "WalletDeck Pro",
            fontSize = 16.sp,
            fontWeight = FontWeight.SemiBold,
            color = colors.textPrimary,
          )
          Text(
            text = "Offline pass",
            fontSize = 12.sp,
            fontWeight = FontWeight.Normal,
            color = colors.textMuted,
          )
        }
      }

      Box(
        modifier =
          Modifier
            .size(32.dp)
            .clip(CircleShape)
            .background(colors.raised)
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

    Spacer(Modifier.height(20.dp))

    // Limit / trial status pill
    Row(
      modifier =
        Modifier
          .clip(CircleShape)
          .background(if (exhausted) colors.coralTint else colors.raised)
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
        text = statusText,
        style = TextStyle(fontFeatureSettings = "tnum"),
        fontSize = 12.sp,
        fontWeight = FontWeight.Medium,
        color = if (exhausted) colors.coral else colors.textSecondary,
      )
    }

    Spacer(Modifier.height(12.dp))

    Text(
      text = headlineText,
      fontSize = 22.sp,
      lineHeight = 28.sp,
      fontWeight = FontWeight.SemiBold,
      color = colors.textPrimary,
    )

    Spacer(Modifier.height(8.dp))

    Text(
      text = "Float card details at checkout, store unlimited cards, and back up your encrypted deck offline",
      fontSize = 14.sp,
      lineHeight = 20.sp,
      color = colors.textSecondary,
    )

    Spacer(Modifier.height(20.dp))

    // Clean benefits container
    Column(
      modifier =
        Modifier
          .fillMaxWidth()
          .clip(RoundedCornerShape(16.dp))
          .background(colors.raised)
          .border(0.8.dp, colors.hairline, RoundedCornerShape(16.dp))
          .padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      ProBenefitRow(
        icon = DeckIcons.DeckMark,
        title = "Unlimited Credit & Savings cards",
      )
      ProBenefitRow(
        icon = DeckIcons.PipWindow,
        title = "Unlimited Picture-in-Picture floats",
      )
      ProBenefitRow(
        icon = DeckIcons.ShieldCheck,
        title = "Encrypted .deck backup & restore",
      )
      ProBenefitRow(
        icon = DeckIcons.Lock,
        title = "Zero internet permission, ever",
      )
    }

    Spacer(Modifier.height(20.dp))

    // Dual-anchor plan cards: Lifetime anchored against Yearly
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
      ProPlanOptionCard(
        title = "Lifetime",
        subtitle = "Pay once, keep every future update",
        priceLabel = lifetimePriceLabel,
        periodLabel = "once",
        badgeText = "Best value",
        selected = selectedPlan == WalletDeckProPlan.LIFETIME,
        onClick = {
          haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
          onSelectPlan(WalletDeckProPlan.LIFETIME)
        },
      )

      ProPlanOptionCard(
        title = "Yearly",
        subtitle = "Renews each year, cancel anytime",
        priceLabel = yearlyPriceLabel,
        periodLabel = "/ year",
        badgeText = null,
        selected = selectedPlan == WalletDeckProPlan.YEARLY,
        onClick = {
          haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
          onSelectPlan(WalletDeckProPlan.YEARLY)
        },
      )
    }

    Spacer(Modifier.height(20.dp))

    val ctaLabel =
      when (selectedPlan) {
        WalletDeckProPlan.LIFETIME -> "Continue with Lifetime · $lifetimePriceLabel"
        WalletDeckProPlan.YEARLY -> "Continue Yearly · $yearlyPriceLabel/yr"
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
        text = ctaLabel,
        style = TextStyle(fontFeatureSettings = "tnum"),
        fontSize = 15.sp,
        fontWeight = FontWeight.SemiBold,
        color = colors.onPrimaryAction,
      )
    }

    Spacer(Modifier.height(12.dp))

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
        text = footerProviderText,
        fontSize = 12.sp,
        color = colors.textMuted,
      )
    }
  }
}

@Composable
private fun ProBenefitRow(
  icon: ImageVector,
  title: String,
) {
  val colors = DeckPalette.colors
  Row(
    modifier = Modifier.fillMaxWidth(),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    Box(
      modifier = Modifier.size(20.dp),
      contentAlignment = Alignment.Center,
    ) {
      Icon(
        imageVector = icon,
        contentDescription = null,
        tint = colors.textSecondary,
        modifier = Modifier.size(16.dp),
      )
    }
    Text(
      text = title,
      fontSize = 14.sp,
      fontWeight = FontWeight.Normal,
      color = colors.textPrimary,
    )
  }
}

@Composable
private fun ProPlanOptionCard(
  title: String,
  subtitle: String,
  priceLabel: String,
  periodLabel: String,
  badgeText: String?,
  selected: Boolean,
  onClick: () -> Unit,
) {
  val colors = DeckPalette.colors
  val borderColor by animateColorAsState(
    targetValue = if (selected) colors.coral else colors.hairline,
    animationSpec = tween(160),
    label = "proPlanBorder",
  )
  val containerColor by animateColorAsState(
    targetValue = if (selected) colors.coralTint else colors.raised,
    animationSpec = tween(160),
    label = "proPlanBg",
  )

  Row(
    modifier =
      Modifier
        .fillMaxWidth()
        .clip(RoundedCornerShape(16.dp))
        .background(containerColor)
        .border(
          width = if (selected) 1.5.dp else 0.8.dp,
          color = borderColor,
          shape = RoundedCornerShape(16.dp),
        )
        .clickable(
          interactionSource = remember { MutableInteractionSource() },
          indication = null,
          onClick = onClick,
        )
        .padding(horizontal = 16.dp, vertical = 14.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    Box(
      modifier =
        Modifier
          .size(20.dp)
          .clip(CircleShape)
          .background(if (selected) colors.coral else Color.Transparent)
          .border(
            width = if (selected) 0.dp else 1.5.dp,
            color = if (selected) Color.Transparent else colors.textMuted,
            shape = CircleShape,
          ),
      contentAlignment = Alignment.Center,
    ) {
      if (selected) {
        Icon(
          imageVector = DeckIcons.Check,
          contentDescription = null,
          tint = Color.White,
          modifier = Modifier.size(12.dp),
        )
      }
    }

    Column(
      modifier = Modifier.weight(1f),
      verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Text(
          text = title,
          fontSize = 15.sp,
          fontWeight = FontWeight.SemiBold,
          color = colors.textPrimary,
        )
        if (badgeText != null) {
          Text(
            text = badgeText,
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
            color = colors.coral,
            modifier =
              Modifier
                .clip(CircleShape)
                .background(colors.surface)
                .border(0.8.dp, colors.coral.copy(alpha = 0.35f), CircleShape)
                .padding(horizontal = 8.dp, vertical = 2.dp),
          )
        }
      }
      Text(
        text = subtitle,
        fontSize = 12.sp,
        color = colors.textSecondary,
      )
    }

    Column(
      horizontalAlignment = Alignment.End,
      verticalArrangement = Arrangement.spacedBy(1.dp),
    ) {
      Text(
        text = priceLabel,
        style = TextStyle(fontFeatureSettings = "tnum"),
        fontSize = 17.sp,
        fontWeight = FontWeight.SemiBold,
        color = colors.textPrimary,
      )
      Text(
        text = periodLabel,
        fontSize = 11.sp,
        color = colors.textMuted,
      )
    }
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
