package com.deck.wallet.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.deck.wallet.R
import com.deck.wallet.model.WalletRegion
import com.deck.wallet.ui.components.liquidGlassCapsule
import com.deck.wallet.ui.theme.DeckIcons
import com.deck.wallet.ui.theme.DeckPalette

enum class WalletDeckProPlan {
  LIFETIME,
}

enum class ProPaywallTrigger {
  GENERAL,
  CARD_LIMIT,
  PIP_LIMIT,
  CUSTOM_COVER_LIMIT,
  VIEW_MODE_LOCKED,
}

@Immutable
data class PaywallPricingDisplay(
  val lifetimeFormatted: String = "$9.99",
  val currencyHint: String = "Billed via Google Play",
) {
  companion object {
    fun forRegion(region: WalletRegion): PaywallPricingDisplay =
      when (region.resolveEffectiveRegion()) {
        WalletRegion.INDIA ->
          PaywallPricingDisplay(
            lifetimeFormatted = "₹499",
            currencyHint = "Localized via Google Play",
          )
        WalletRegion.UK ->
          PaywallPricingDisplay(
            lifetimeFormatted = "£8.99",
            currencyHint = "Billed via Google Play",
          )
        WalletRegion.EUROPE ->
          PaywallPricingDisplay(
            lifetimeFormatted = "€9.99",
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
  userCardsCount: Int = 0,
  freeCardLimit: Int = 6,
  trigger: ProPaywallTrigger = ProPaywallTrigger.GENERAL,
  initialPlan: WalletDeckProPlan = WalletDeckProPlan.LIFETIME,
  pricing: PaywallPricingDisplay = PaywallPricingDisplay(),
  isPurchasing: Boolean = false,
  statusNote: String? = null,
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
    containerColor = if (colors.isDark) Color(0xFF09090B) else Color.White,
    contentColor = colors.textPrimary,
    shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
    dragHandle = null,
  ) {
    WalletDeckProSheetContent(
      userCardsCount = userCardsCount,
      freeCardLimit = freeCardLimit,
      trigger = trigger,
      selectedPlan = selectedPlan,
      onSelectPlan = { selectedPlan = it },
      lifetimePriceLabel = pricing.lifetimeFormatted,
      footerProviderText = pricing.currencyHint,
      isPurchasing = isPurchasing,
      statusNote = statusNote,
      onContinue = { onContinue(selectedPlan) },
      onRestorePurchase = onRestorePurchase,
      onDismiss = onDismiss,
      modifier = Modifier.navigationBarsPadding(),
    )
  }
}

@OptIn(ExperimentalTextApi::class)
private val ProStickerWideFont =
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

@Composable
fun WalletDeckProSheetContent(
  userCardsCount: Int = 0,
  freeCardLimit: Int = 6,
  trigger: ProPaywallTrigger = ProPaywallTrigger.GENERAL,
  selectedPlan: WalletDeckProPlan = WalletDeckProPlan.LIFETIME,
  onSelectPlan: (WalletDeckProPlan) -> Unit = {},
  lifetimePriceLabel: String = "$9.99",
  footerProviderText: String = "Billed via Google Play",
  isPurchasing: Boolean = false,
  statusNote: String? = null,
  onContinue: () -> Unit = {},
  onRestorePurchase: () -> Unit = {},
  onTermsClick: (() -> Unit)? = null,
  onDismiss: () -> Unit = {},
  modifier: Modifier = Modifier,
) {
  val colors = DeckPalette.colors
  val haptics = LocalHapticFeedback.current
  var showTermsDialog by remember { mutableStateOf(false) }

  val canvasBrush =
    if (colors.isDark) {
      Brush.verticalGradient(
        0.0f to Color(0xFF09090B),
        0.35f to Color(0xFF09090B),
        1.0f to Color(0xFF121216),
      )
    } else {
      Brush.verticalGradient(
        0.0f to Color(0xFFFFFFFF),
        0.35f to Color(0xFFFFFFFF),
        1.0f to Color(0xFFF6F6F6),
      )
    }
  val accentColor = if (colors.isDark) colors.coral else Color(0xFFE04F22)
  val subtitleColor = if (colors.isDark) Color(0xFFB7A69F) else Color(0xFF6B321C)
  val trustDividerColor = if (colors.isDark) colors.hairline else Color(0xFFDFD6CD)
  val cardSurfaceColor = if (colors.isDark) colors.surface else Color.White

  val subheadlineText =
    when (trigger) {
      ProPaywallTrigger.CARD_LIMIT ->
        "All $freeCardLimit free slots are used. Pay once to remove card limits, float any card, and scan covers."
      ProPaywallTrigger.PIP_LIMIT ->
        "Your top pinned card floats free. Pay once to float any card at checkout and remove card limits."
      ProPaywallTrigger.CUSTOM_COVER_LIMIT ->
        "Your free custom cover is used. Pay once to scan every card cover, float any card, and unlock unlimited cards."
      ProPaywallTrigger.VIEW_MODE_LOCKED ->
        "Pay once to unlock Grid and List layouts, unlimited cards, checkout float, and cover scans."
      ProPaywallTrigger.GENERAL ->
        "Pay once to remove card limits, float any card at checkout, and scan physical covers."
    }

  Column(
    modifier =
      modifier
        .fillMaxWidth()
        .background(canvasBrush)
        .verticalScroll(rememberScrollState())
        .padding(start = 24.dp, end = 24.dp, top = 16.dp, bottom = 20.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    // Minimal top-right close glyph
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.End,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Box(
        modifier =
          Modifier
            .size(32.dp)
            .clip(CircleShape)
            .clickable(
              interactionSource = remember { MutableInteractionSource() },
              indication = null,
            ) { onDismiss() },
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = DeckIcons.Close,
          contentDescription = "Close",
          tint = colors.textSecondary,
          modifier = Modifier.size(15.dp),
        )
      }
    }

    Spacer(Modifier.height(22.dp))

    // Large Pro wallet illustration with tilted glossy holographic PRO sticker
    Box(
      modifier = Modifier.size(206.dp),
      contentAlignment = Alignment.Center,
    ) {
      Image(
        painter = painterResource(id = R.drawable.walletdeck_pro_emblem),
        contentDescription = "WalletDeck Pro",
        contentScale = ContentScale.Fit,
        modifier = Modifier.fillMaxSize(),
      )

      val stickerShape = RoundedCornerShape(10.dp)
      val outerShape = RoundedCornerShape(12.dp)
      val holoBrush =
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
      val stickerInk = Color(0xFF0D0E16)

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
              .background(holoBrush)
              .border(0.9.dp, Color(0x99FFFFFF), stickerShape),
        ) {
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
                  colors = listOf(Color.White.copy(alpha = 0.62f), Color.White.copy(alpha = 0.04f)),
                  start = Offset(0f, 0f),
                  end = Offset(w * 0.4f, h),
                ),
            )
            val thinStreak =
              Path().apply {
                moveTo(w * 0.54f, 0f)
                lineTo(w * 0.63f, 0f)
                lineTo(w * 0.39f, h)
                lineTo(w * 0.31f, h)
                close()
              }
            drawPath(path = thinStreak, color = Color.White.copy(alpha = 0.45f))
            drawLine(
              color = Color.White.copy(alpha = 0.85f),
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
              drawPath(star, color = stickerInk)
            }
            Text(
              text = "PRO",
              fontFamily = ProStickerWideFont,
              fontSize = 13.5.sp,
              fontWeight = FontWeight.ExtraBold,
              letterSpacing = 1.1.sp,
              color = stickerInk,
            )
          }
        }
      }
    }

    Spacer(Modifier.height(14.dp))

    // Editorial headline
    Text(
      text =
        buildAnnotatedString {
          withStyle(SpanStyle(fontWeight = FontWeight.Medium, color = colors.textPrimary)) {
            append("Your whole wallet, ")
          }
          withStyle(SpanStyle(fontWeight = FontWeight.SemiBold, color = accentColor)) {
            append("unlocked")
          }
        },
      fontSize = 27.sp,
      lineHeight = 31.sp,
      textAlign = TextAlign.Center,
      modifier = Modifier.fillMaxWidth(),
    )

    Spacer(Modifier.height(6.dp))

    Text(
      text = subheadlineText,
      fontSize = 13.sp,
      lineHeight = 18.sp,
      color = subtitleColor,
      textAlign = TextAlign.Center,
      modifier = Modifier.padding(horizontal = 6.dp),
    )

    Spacer(Modifier.height(16.dp))

    // Bold 3-column verifiable trust strip
    Row(
      modifier =
        Modifier
          .fillMaxWidth()
          .height(IntrinsicSize.Min)
          .padding(horizontal = 4.dp, vertical = 6.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      listOf(
        "100% Offline" to "Zero network",
        "Device Lock" to "Biometric & PIN",
        "Pay Once" to "Keep forever",
      ).forEachIndexed { idx, (head, sub) ->
        if (idx > 0) {
          Box(
            modifier =
              Modifier
                .width(0.7.dp)
                .fillMaxHeight()
                .padding(vertical = 3.dp)
                .background(trustDividerColor),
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

    Spacer(Modifier.height(16.dp))

    // Compact pure CVP card
    Column(
      modifier =
        Modifier
          .fillMaxWidth()
          .shadow(
            elevation = if (colors.isDark) 0.dp else 5.dp,
            shape = RoundedCornerShape(14.dp),
            ambientColor = Color(0x0D000000),
            spotColor = Color(0x14000000),
          )
          .clip(RoundedCornerShape(14.dp))
          .background(cardSurfaceColor)
          .border(
            width = 0.8.dp,
            color = if (colors.isDark) colors.hairline else Color(0xFFE7E5E4),
            shape = RoundedCornerShape(14.dp),
          )
          .padding(horizontal = 16.dp, vertical = 15.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      ProBenefitRow(
        icon = DeckIcons.DeckMark,
        iconTint = accentColor,
        boldText = "Unlimited cards ",
        restText = "— Credit, Debit & Savings",
      )
      ProBenefitRow(
        icon = DeckIcons.PipWindow,
        iconTint = accentColor,
        boldText = "Float at checkout ",
        restText = "— pin details over any app",
      )
      ProBenefitRow(
        icon = DeckIcons.Camera,
        iconTint = accentColor,
        boldText = "Real card scans ",
        restText = "— match your physical cards",
      )
      ProBenefitRow(
        icon = DeckIcons.GridTiles,
        iconTint = accentColor,
        boldText = "Grid & List views ",
        restText = "— switch layouts anytime",
      )
    }

    Spacer(Modifier.height(20.dp))

    // Bold primary CTA pill
    Box(
      modifier =
        Modifier
          .fillMaxWidth()
          .height(50.dp)
          .clip(CircleShape)
          .background(colors.primaryAction.copy(alpha = if (isPurchasing) 0.72f else 1f))
          .clickable(enabled = !isPurchasing) {
            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
            onContinue()
          },
      contentAlignment = Alignment.Center,
    ) {
      Text(
        text = if (isPurchasing) "Opening Google Play..." else "Unlock Lifetime · $lifetimePriceLabel",
        style = TextStyle(fontFeatureSettings = "tnum"),
        fontSize = 15.5.sp,
        fontWeight = FontWeight.Bold,
        color = colors.onPrimaryAction,
      )
    }

    if (!statusNote.isNullOrBlank()) {
      Spacer(Modifier.height(10.dp))
      Text(
        text = statusNote,
        fontSize = 12.sp,
        color = colors.coral,
        textAlign = TextAlign.Center,
        modifier = Modifier.padding(horizontal = 8.dp),
      )
    }

    Spacer(Modifier.height(10.dp))

    // Google Play billing & Terms disclosure + Restore action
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
        modifier =
          Modifier.clickable(
            interactionSource = remember { MutableInteractionSource() },
            indication = null,
          ) {
            if (onTermsClick != null) {
              onTermsClick()
            } else {
              showTermsDialog = true
            }
          },
      )

      Text(
        text = "Restore purchase · $footerProviderText",
        fontSize = 11.sp,
        fontWeight = FontWeight.Medium,
        color = colors.textSecondary,
        modifier =
          Modifier
            .clip(RoundedCornerShape(6.dp))
            .clickable { onRestorePurchase() }
            .padding(horizontal = 8.dp, vertical = 2.dp),
      )
    }
  }

  if (showTermsDialog) {
    AlertDialog(
      onDismissRequest = { showTermsDialog = false },
      containerColor = colors.surface,
      titleContentColor = colors.textPrimary,
      textContentColor = colors.textSecondary,
      title = { Text("Terms of Service", fontSize = 17.sp, fontWeight = FontWeight.SemiBold) },
      text = {
        Text(
          "WalletDeck Pro is a one-time non-consumable purchase billed through Google Play. Cards stay encrypted locally on your device with zero network access.",
          fontSize = 13.sp,
          lineHeight = 19.sp,
        )
      },
      confirmButton = {
        TextButton(onClick = { showTermsDialog = false }) {
          Text("Done", color = colors.coral)
        }
      },
    )
  }
}

@Composable
private fun ProBenefitRow(
  icon: ImageVector,
  iconTint: Color,
  boldText: String,
  restText: String,
) {
  val colors = DeckPalette.colors
  Row(
    modifier = Modifier.fillMaxWidth(),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    Icon(
      imageVector = icon,
      contentDescription = null,
      tint = iconTint,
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

/**
 * Contextual floating PiP dock pill. Shows a crisp "Pro" tag when the current card requires Pro.
 */
@Composable
fun FloatOverAppsActionPill(
  isProLocked: Boolean = false,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val colors = DeckPalette.colors
  val haptics = LocalHapticFeedback.current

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
        .padding(start = 16.dp, end = if (isProLocked) 10.dp else 18.dp, top = 9.dp, bottom = 9.dp),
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
    if (isProLocked) {
      Box(
        modifier =
          Modifier
            .clip(CircleShape)
            .background(colors.coralTint)
            .border(
              width = 0.8.dp,
              color = colors.coral.copy(alpha = 0.4f),
              shape = CircleShape,
            )
            .padding(horizontal = 8.dp, vertical = 3.dp),
      ) {
        Text(
          text = "Pro",
          fontSize = 11.sp,
          fontWeight = FontWeight.Medium,
          color = colors.coral,
        )
      }
    }
  }
}
