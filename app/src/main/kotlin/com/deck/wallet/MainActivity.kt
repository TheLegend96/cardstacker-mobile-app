package com.deck.wallet

import android.content.BroadcastReceiver
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.res.Configuration
import android.graphics.Color as AndroidColor
import android.graphics.Rect
import android.graphics.drawable.ColorDrawable
import android.os.Build
import android.os.Bundle
import android.os.PersistableBundle
import android.view.WindowManager
import android.widget.Toast
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import com.deck.wallet.BuildConfig
import com.deck.wallet.billing.DeckBillingManager
import com.deck.wallet.data.SettingsStore
import com.deck.wallet.model.CardItem
import com.deck.wallet.model.CardKind
import com.deck.wallet.model.DeckFilter
import com.deck.wallet.model.ThemePreference
import com.deck.wallet.pip.PipController
import com.deck.wallet.security.BiometricHelper
import com.deck.wallet.shortcuts.DeckIntents
import com.deck.wallet.ui.DeckViewModel
import com.deck.wallet.ui.components.CardAddedCelebrationOverlay
import com.deck.wallet.ui.components.CardBurnDisintegrationOverlay
import com.deck.wallet.ui.screens.AddEditCardSheet
import com.deck.wallet.ui.screens.BankAccountDetailsSheet
import com.deck.wallet.ui.screens.DeckMainScreen
import com.deck.wallet.ui.screens.PaywallPricingDisplay
import com.deck.wallet.ui.screens.PipReadingOverlay
import com.deck.wallet.ui.screens.ProPaywallTrigger
import com.deck.wallet.ui.screens.SettingsSheet
import com.deck.wallet.ui.screens.WalletBrandMedallion
import com.deck.wallet.ui.screens.WalletDeckProPlan
import com.deck.wallet.ui.screens.WalletDeckProSheet
import com.deck.wallet.ui.theme.DeckHaptics
import com.deck.wallet.ui.theme.DeckSoundEffects
import com.deck.wallet.ui.theme.DeckTheme
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private sealed interface ActiveSheet {
  data object Add : ActiveSheet
  data class Edit(val card: CardItem) : ActiveSheet
  data object Settings : ActiveSheet
}

private data class CardAddedTransition(
  val card: CardItem,
  val startRect: Rect?,
  val clubbedBackCards: List<CardItem> = emptyList(),
)

private sealed interface PendingShortcutAction {
  data class OpenPip(val cardId: String?) : PendingShortcutAction
  data object OpenAdd : PendingShortcutAction
}

class MainActivity : FragmentActivity() {
  private val viewModel: DeckViewModel by viewModels()
  private var isInPipMode by mutableStateOf(false)
  private var unlockedBankCard by mutableStateOf<CardItem?>(null)
  private var activeCardBounds: Rect? = null
  private var pendingShortcut by mutableStateOf<PendingShortcutAction?>(null)
  private var clipboardWipeJob: Job? = null
  private lateinit var billingManager: DeckBillingManager

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    isInPipMode = isInPictureInPictureMode
    pendingShortcut = parseShortcutIntent(intent)
    billingManager =
      DeckBillingManager(
        context = this,
        enabled = BuildConfig.ENABLE_PLAY_BILLING,
        onEntitlementChanged = { owned ->
          viewModel.syncPlayProEntitlement(owned)
        },
      )
    billingManager.start()

    val bootSettings = SettingsStore(this).load()
    val systemDark =
      (resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES
    val bootDark =
      when (bootSettings.themePreference) {
        ThemePreference.DARK -> true
        ThemePreference.LIGHT -> false
        ThemePreference.SYSTEM -> systemDark
      }
    window.setBackgroundDrawable(
      ColorDrawable(if (bootDark) AndroidColor.parseColor("#09090B") else AndroidColor.parseColor("#F1F1F4")),
    )
    enableEdgeToEdge()
    WindowCompat.getInsetsController(window, window.decorView).apply {
      isAppearanceLightStatusBars = !bootDark
      isAppearanceLightNavigationBars = !bootDark
    }

    setContent {
      val state by viewModel.uiState.collectAsStateWithLifecycle()
      val billingState by billingManager.uiState.collectAsStateWithLifecycle()
      var activeSheet by remember { mutableStateOf<ActiveSheet?>(null) }
      var proPaywallTrigger by remember { mutableStateOf<ProPaywallTrigger?>(null) }
      var celebratingCard by remember { mutableStateOf<CardAddedTransition?>(null) }
      var burningCard by remember { mutableStateOf<CardAddedTransition?>(null) }
      var hiddenCardId by remember { mutableStateOf<String?>(null) }
      var stackCollapsed by remember { mutableStateOf(false) }
      var stackHidden by remember { mutableStateOf(false) }

      fun burnSampleCardsTogether() {
        val currentState = viewModel.uiState.value
        val sampleCards = currentState.cards.filter { com.deck.wallet.model.DemoSampleDeck.isSampleCard(it) }
        val leadCard = sampleCards.firstOrNull()
        if (leadCard != null) {
          burningCard =
            CardAddedTransition(
              card = leadCard,
              startRect = activeCardBounds,
              clubbedBackCards = sampleCards.drop(1).take(2),
            )
          stackCollapsed = true
          stackHidden = true
          activeSheet = null
        }
        viewModel.clearSampleCards()
      }

      val activeCard = state.activeCard
      val autoEnterPip =
        !state.isLocked &&
          activeSheet == null &&
          celebratingCard == null &&
          burningCard == null &&
          state.settings.autoPipOnDetails &&
          activeCard != null &&
          state.canFloatCard(activeCard) &&
          (state.isFlipped || state.isNumberRevealed)

      LaunchedEffect(state.settings.enableHaptics, state.settings.enableSoundEffects) {
        DeckHaptics.enabled = state.settings.enableHaptics
        DeckSoundEffects.enabled = state.settings.enableSoundEffects
      }

      // Keep FLAG_SECURE & Android 13+ Recents switcher screenshot policy synchronized
      LaunchedEffect(state.settings.blockScreenshots, state.isLocked, unlockedBankCard) {
        val secure = state.settings.blockScreenshots || state.isLocked || unlockedBankCard != null
        if (secure) {
          window.setFlags(
            WindowManager.LayoutParams.FLAG_SECURE,
            WindowManager.LayoutParams.FLAG_SECURE,
          )
        } else {
          window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
          setRecentsScreenshotEnabled(!secure)
        }
      }

      // Prompt biometric unlock automatically on initial locked launch
      LaunchedEffect(state.isLocked, state.isLoaded) {
        if (state.isLocked && state.isLoaded && !isInPipMode) {
          triggerUnlock()
        }
      }

      // Handle Quick Settings Tile / App Shortcut / Widget intents only after loaded & unlocked
      LaunchedEffect(pendingShortcut, state.isLocked, state.isLoaded) {
        val action = pendingShortcut ?: return@LaunchedEffect
        if (state.isLocked || !state.isLoaded) return@LaunchedEffect
        pendingShortcut = null
        when (action) {
          is PendingShortcutAction.OpenAdd -> {
            if (!state.canAddUserCard()) {
              proPaywallTrigger = ProPaywallTrigger.CARD_LIMIT
            } else {
              activeSheet = ActiveSheet.Add
            }
          }
          is PendingShortcutAction.OpenPip -> {
            val targetCard =
              action.cardId?.let { id -> state.cards.firstOrNull { it.id == id } }
                ?: state.activeCard
                ?: state.cards.firstOrNull()
            if (targetCard != null) {
              if (!state.canFloatCard(targetCard)) {
                proPaywallTrigger = ProPaywallTrigger.PIP_LIMIT
              } else {
                viewModel.prepareForPip(targetCard)
                if (targetCard.hasFullNumber) {
                  copySensitive(
                    targetCard.digitsOnly,
                    "Card number",
                    autoClear = state.settings.autoClearClipboard,
                  )
                }
                PipController.enterPip(
                  activity = this@MainActivity,
                  cvvVisible = true,
                  hasCopyableNumber = targetCard.hasFullNumber,
                  hasMultipleCards = state.visibleCards.size > 1,
                  autoEnterEnabled = state.settings.autoPipOnDetails,
                  sourceRect = activeCardBounds,
                )
              }
            }
          }
        }
      }

      // Keep PiP params up to date with active card, CVV state, and auto-enter eligibility
      LaunchedEffect(
        activeCard?.id,
        activeCard?.hasFullNumber,
        state.pipCvvVisible,
        state.visibleCards.size,
        autoEnterPip,
        isInPipMode,
      ) {
        if (activeCard != null) {
          PipController.updateParams(
            activity = this@MainActivity,
            cvvVisible = state.pipCvvVisible,
            hasCopyableNumber = activeCard.hasFullNumber,
            hasMultipleCards = state.visibleCards.size > 1,
            autoEnterEnabled = autoEnterPip,
            sourceRect = activeCardBounds,
          )
        }
      }

      // Register RemoteAction receiver while in PiP mode
      DisposableEffect(isInPipMode) {
        if (!isInPipMode) return@DisposableEffect onDispose {}
        val receiver =
          object : BroadcastReceiver() {
            override fun onReceive(context: Context?, intent: Intent?) {
              if (intent?.action != PipController.ACTION_PIP_CONTROL) return
              when (intent.getIntExtra(PipController.EXTRA_CONTROL_TYPE, 0)) {
                PipController.CONTROL_TOGGLE_CVV -> viewModel.togglePipCvv()
                PipController.CONTROL_COPY_NUMBER -> {
                  val current = viewModel.uiState.value
                  current.activeCard?.let { card ->
                    if (card.hasFullNumber) {
                      copySensitive(
                        card.digitsOnly,
                        "Card number",
                        autoClear = current.settings.autoClearClipboard,
                      )
                    }
                  }
                }
                PipController.CONTROL_NEXT_CARD -> viewModel.cycleNextCardInPip()
              }
            }
          }
        ContextCompat.registerReceiver(
          this@MainActivity,
          receiver,
          IntentFilter(PipController.ACTION_PIP_CONTROL),
          ContextCompat.RECEIVER_NOT_EXPORTED,
        )
        onDispose { unregisterReceiver(receiver) }
      }

      DeckTheme(
        preference = state.settings.themePreference,
        region = state.settings.region,
      ) {
        if (isInPipMode) {
          PipReadingOverlay(
            card = activeCard,
            cvvVisible = state.pipCvvVisible,
          )
        } else {
          var showBrandLaunch by rememberSaveable { mutableStateOf(true) }
          var nextEntranceEpoch by rememberSaveable { mutableIntStateOf(1) }
          LaunchedEffect(Unit) {
            if (showBrandLaunch) {
              delay(380L)
              showBrandLaunch = false
            }
          }
          LaunchedEffect(state.isLocked) {
            if (state.isLocked) {
              nextEntranceEpoch += 1
            }
          }

          Box(modifier = Modifier.fillMaxSize()) {
            DeckMainScreen(
            cards = state.cards,
            filter = state.filter,
            activeCardId = state.activeCardId,
            isFlipped = state.isFlipped,
            isNumberRevealed = state.isNumberRevealed,
            copiedField = state.copiedField,
            settings = state.settings,
            isLocked = state.isLocked,
            lockError = state.lockError,
            onUnlockClick = { triggerUnlock() },
            onSelectFilter = viewModel::selectFilter,
            onSelectCard = viewModel::selectCard,
            onSelectCardAndFlip = viewModel::selectCardAndFlip,
            onToggleFlip = viewModel::toggleFlip,
            onClearFlip = viewModel::clearFlip,
            onToggleReveal = viewModel::toggleReveal,
            onCopyNumber = { card ->
              if (card.hasFullNumber) {
                copySensitive(
                  card.digitsOnly,
                  "Card number",
                  autoClear = state.settings.autoClearClipboard,
                )
                viewModel.markCopied("number")
              }
            },
            onCopyExpiry = { card ->
              if (card.expiry.isNotBlank()) {
                copySensitive(
                  card.expiry,
                  "Expiry",
                  autoClear = state.settings.autoClearClipboard,
                )
                viewModel.markCopied("expiry")
              }
            },
            onCopyCvv = { card ->
              if (card.cvv.isNotBlank()) {
                copySensitive(
                  card.cvv,
                  "CVV",
                  autoClear = state.settings.autoClearClipboard,
                )
                viewModel.markCopied("cvv")
              }
            },
            onFloatPip = { card ->
              if (!state.canFloatCard(card)) {
                proPaywallTrigger = ProPaywallTrigger.PIP_LIMIT
                return@DeckMainScreen
              }
              viewModel.prepareForPip(card)
              if (card.hasFullNumber) {
                copySensitive(
                  card.digitsOnly,
                  "Card number",
                  autoClear = state.settings.autoClearClipboard,
                )
              }
              val entered =
                PipController.enterPip(
                  activity = this@MainActivity,
                  cvvVisible = true,
                  hasCopyableNumber = card.hasFullNumber,
                  hasMultipleCards = state.visibleCards.size > 1,
                  autoEnterEnabled = state.settings.autoPipOnDetails,
                  sourceRect = activeCardBounds,
                )
              if (!entered) {
                Toast.makeText(
                  this@MainActivity,
                  "Picture-in-Picture is disabled in system settings for Deck.",
                  Toast.LENGTH_SHORT,
                ).show()
              }
            },
            onOpenAdd = {
              if (!state.canAddUserCard()) {
                proPaywallTrigger = ProPaywallTrigger.CARD_LIMIT
              } else {
                activeSheet = ActiveSheet.Add
              }
            },
            onOpenEdit = { card ->
              if (com.deck.wallet.model.DemoSampleDeck.isSampleCard(card)) {
                Toast.makeText(
                  this@MainActivity,
                  "Demo cards can't be edited",
                  Toast.LENGTH_SHORT,
                ).show()
              } else {
                activeSheet = ActiveSheet.Edit(card)
              }
            },
            onOpenBankAccount = { card -> requestBankAccountUnlock(card) },
            onToggleViewMode = viewModel::toggleViewMode,
            onOpenSettings = { activeSheet = ActiveSheet.Settings },
            onSaveFirstCard = viewModel::saveCard,
            onTrySampleCards = { viewModel.loadSampleDeck(starterOnly = false) },
            onClearSampleCards = { burnSampleCardsTogether() },
            onDismissSampleGuide = viewModel::dismissSampleGuide,
            showSampleGuide = state.showSampleGuide,
            sampleCardsCount = state.sampleCardsCount,
            firstRealCardPromptName = state.firstRealCardNameAdded,
            onDismissFirstRealCardPrompt = viewModel::dismissFirstRealCardPrompt,
            onImportBackupCards = viewModel::importCards,
            biometricAvailable = BiometricHelper.isDeviceAuthAvailable(this@MainActivity),
            onEnableBiometricLock = { enabled ->
              viewModel.updateSettings(state.settings.copy(requireBiometric = enabled))
            },
            onActiveCardBoundsChanged = { rect -> activeCardBounds = rect },
            hiddenCardId = hiddenCardId,
            stackCollapsed = stackCollapsed,
            stackHidden = stackHidden,
            entranceEpoch = nextEntranceEpoch,
            holdCollapsedForReveal = showBrandLaunch || !state.isLoaded || state.isLocked,
            suppressEmptyOnboarding = burningCard != null,
            isCardPipLocked = { card -> !state.canFloatCard(card) },
          )

          when (val sheet = activeSheet) {
            is ActiveSheet.Add ->
              AddEditCardSheet(
                existingCard = null,
                defaultKind = if (state.filter == DeckFilter.DEBIT) CardKind.DEBIT else CardKind.CREDIT,
                customCoverLocked = !state.canUseCustomCover(editingCardId = null),
                onCustomCoverPaywall = { proPaywallTrigger = ProPaywallTrigger.CUSTOM_COVER_LIMIT },
                onDismiss = { activeSheet = null },
                onSave = { card ->
                  if (!state.canSaveCard(card)) {
                    proPaywallTrigger = ProPaywallTrigger.CARD_LIMIT
                  } else {
                    viewModel.saveCard(card)
                    activeSheet = null
                  }
                },
                onSaveNewWithCelebration = { card, startRect ->
                  if (!state.canSaveCard(card)) {
                    proPaywallTrigger = ProPaywallTrigger.CARD_LIMIT
                  } else {
                    if (state.settings.viewMode == com.deck.wallet.model.DeckViewMode.STACK) {
                      hiddenCardId = card.id
                      stackCollapsed = true
                      stackHidden = false
                      viewModel.saveCard(card)
                      celebratingCard = CardAddedTransition(card = card, startRect = startRect)
                    } else {
                      viewModel.saveCard(card)
                    }
                    activeSheet = null
                  }
                },
              )
            is ActiveSheet.Edit ->
              AddEditCardSheet(
                existingCard = sheet.card,
                defaultKind = sheet.card.kind,
                customCoverLocked = !state.canUseCustomCover(editingCardId = sheet.card.id),
                onCustomCoverPaywall = { proPaywallTrigger = ProPaywallTrigger.CUSTOM_COVER_LIMIT },
                onDismiss = { activeSheet = null },
                onSave = { card ->
                  if (!state.canSaveCard(card)) {
                    proPaywallTrigger = ProPaywallTrigger.CARD_LIMIT
                  } else {
                    viewModel.saveCard(card)
                    activeSheet = null
                  }
                },
                onDelete = { card ->
                  burningCard = CardAddedTransition(card = card, startRect = activeCardBounds)
                  stackCollapsed = true
                  stackHidden = true
                  activeSheet = null
                  viewModel.deleteCard(card)
                },
              )
            is ActiveSheet.Settings ->
              SettingsSheet(
                settings = state.settings,
                cards = state.cards,
                biometricAvailable = BiometricHelper.isDeviceAuthAvailable(this@MainActivity),
                onUpdateSettings = viewModel::updateSettings,
                onImportCards = viewModel::importCards,
                onReplayOnboarding = viewModel::replayWelcomeGuide,
                onLoadSampleDeck = { viewModel.loadSampleDeck(starterOnly = false) },
                onClearSampleCards = { burnSampleCardsTogether() },
                onClearAllCards = viewModel::clearAllCards,
                onDismiss = { activeSheet = null },
                isProUnlocked = state.isProUnlocked,
                proPlanType = state.proPlanType,
                userCardsCount = state.userCardsCount,
                freeCardLimit = com.deck.wallet.ui.DeckUiState.FREE_TOTAL_CARD_LIMIT,
                onOpenProPaywall = { proPaywallTrigger = ProPaywallTrigger.GENERAL },
                onOpenViewModePaywall = { proPaywallTrigger = ProPaywallTrigger.VIEW_MODE_LOCKED },
                onResetProTrial = {
                  viewModel.resetProDemoTrial()
                  Toast.makeText(
                    this@MainActivity,
                    "Pro state reset for demo testing",
                    Toast.LENGTH_SHORT,
                  ).show()
                },
              )
            null -> Unit
          }

          LaunchedEffect(state.isProUnlocked, proPaywallTrigger) {
            if (state.isProUnlocked && proPaywallTrigger != null) {
              proPaywallTrigger = null
            }
          }

          proPaywallTrigger?.let { trigger ->
            val basePricing = PaywallPricingDisplay.forRegion(state.settings.region)
            val resolvedPricing =
              billingState.formattedPrice?.let { livePrice ->
                basePricing.copy(
                  lifetimeFormatted = livePrice,
                  currencyHint = "Billed via Google Play",
                )
              } ?: basePricing
            WalletDeckProSheet(
              userCardsCount = state.userCardsCount,
              freeCardLimit = com.deck.wallet.ui.DeckUiState.FREE_TOTAL_CARD_LIMIT,
              trigger = trigger,
              initialPlan = state.proPlanType ?: WalletDeckProPlan.LIFETIME,
              pricing = resolvedPricing,
              isPurchasing = billingState.isPurchasing,
              statusNote = billingState.statusMessage,
              onContinue = { plan ->
                if (BuildConfig.ENABLE_PLAY_BILLING) {
                  billingManager.launchLifetimePurchase(this@MainActivity)
                } else {
                  viewModel.unlockProDemo(plan)
                  proPaywallTrigger = null
                  Toast.makeText(
                    this@MainActivity,
                    "WalletDeck Pro (${plan.name.lowercase()}) unlocked in demo mode",
                    Toast.LENGTH_SHORT,
                  ).show()
                }
              },
              onRestorePurchase = {
                if (BuildConfig.ENABLE_PLAY_BILLING) {
                  billingManager.restorePurchases()
                } else {
                  viewModel.unlockProDemo(WalletDeckProPlan.LIFETIME)
                  proPaywallTrigger = null
                  Toast.makeText(
                    this@MainActivity,
                    "Pro access restored in demo mode",
                    Toast.LENGTH_SHORT,
                  ).show()
                }
              },
              onDismiss = {
                billingManager.clearStatusMessage()
                proPaywallTrigger = null
              },
            )
          }

          unlockedBankCard?.let { bankCard ->
            BankAccountDetailsSheet(
              card = bankCard,
              onCopyAccount = { value ->
                copySensitive(value, "Account number", autoClear = state.settings.autoClearClipboard)
              },
              onCopyIfsc = { value ->
                copySensitive(value, "IFSC code", autoClear = state.settings.autoClearClipboard)
              },
              onCopyBoth = { value ->
                copySensitive(value, "Bank account details", autoClear = state.settings.autoClearClipboard)
              },
              onDismiss = { unlockedBankCard = null },
            )
          }

          celebratingCard?.let { transition ->
            CardAddedCelebrationOverlay(
              card = transition.card,
              startRect = transition.startRect,
              targetRect = activeCardBounds,
              totalCardsCount = state.visibleCards.size.coerceAtLeast(1),
              onTouchdownReveal = {
                hiddenCardId = null
                stackCollapsed = false
              },
              onFinished = {
                hiddenCardId = null
                stackCollapsed = false
                celebratingCard = null
              },
            )
          }

          burningCard?.let { transition ->
            CardBurnDisintegrationOverlay(
              card = transition.card,
              startRect = transition.startRect,
              clubbedBackCards = transition.clubbedBackCards,
              totalCardsCount = (state.visibleCards.size + 1 + transition.clubbedBackCards.size).coerceAtLeast(1),
              onRevealUnderlyingStack = {
                stackHidden = false
                stackCollapsed = false
              },
              onFinished = {
                burningCard = null
                stackHidden = false
                stackCollapsed = false
              },
            )
          }

          AnimatedVisibility(
            visible = showBrandLaunch,
            exit = fadeOut(tween(240)),
          ) {
            com.deck.wallet.ui.screens.WalletBrandLaunchSplash()
          }
        }
      }
    }
  }
}

  override fun onNewIntent(intent: Intent) {
    super.onNewIntent(intent)
    setIntent(intent)
    parseShortcutIntent(intent)?.let { pendingShortcut = it }
  }

  override fun onPictureInPictureModeChanged(
    isInPictureInPictureMode: Boolean,
    newConfig: Configuration,
  ) {
    super.onPictureInPictureModeChanged(isInPictureInPictureMode, newConfig)
    isInPipMode = isInPictureInPictureMode
    if (isInPictureInPictureMode && hasWindowFocus()) {
      val current = viewModel.uiState.value
      current.activeCard?.let { card ->
        if (card.hasFullNumber) {
          copySensitive(
            card.digitsOnly,
            "Card number",
            autoClear = current.settings.autoClearClipboard,
          )
        }
      }
    }
  }

  override fun onUserLeaveHint() {
    super.onUserLeaveHint()
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) {
      val state = viewModel.uiState.value
      val card = state.activeCard ?: return
      val shouldAutoPip =
        !state.isLocked &&
          state.settings.autoPipOnDetails &&
          (state.isFlipped || state.isNumberRevealed)
      if (shouldAutoPip) {
        viewModel.prepareForPip(card)
        if (card.hasFullNumber) {
          copySensitive(
            card.digitsOnly,
            "Card number",
            autoClear = state.settings.autoClearClipboard,
          )
        }
        PipController.enterPip(
          activity = this,
          cvvVisible = true,
          hasCopyableNumber = card.hasFullNumber,
          hasMultipleCards = state.visibleCards.size > 1,
          autoEnterEnabled = false,
          sourceRect = activeCardBounds,
        )
      }
    }
  }

  private fun parseShortcutIntent(intent: Intent?): PendingShortcutAction? =
    when (intent?.action) {
      DeckIntents.ACTION_OPEN_PIP ->
        PendingShortcutAction.OpenPip(intent.getStringExtra(DeckIntents.EXTRA_CARD_ID))
      DeckIntents.ACTION_OPEN_ADD -> PendingShortcutAction.OpenAdd
      else -> null
    }

  override fun onResume() {
    super.onResume()
    billingManager.refreshPurchases()
  }

  override fun onDestroy() {
    billingManager.destroy()
    super.onDestroy()
  }

  override fun onStop() {
    super.onStop()
    unlockedBankCard = null
  }

  private fun requestBankAccountUnlock(card: CardItem) {
    if (!card.hasBankDetails) return
    BiometricHelper.promptUnlock(
      activity = this,
      title = "Verify to view account",
      subtitle = "Confirm biometrics or device lock to view account details",
      onSuccess = { unlockedBankCard = card },
      onFailure = { message ->
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
      },
    )
  }

  private fun triggerUnlock() {
    if (!BiometricHelper.isDeviceAuthAvailable(this)) {
      viewModel.unlockSucceeded()
      return
    }
    BiometricHelper.promptUnlock(
      activity = this,
      onSuccess = { viewModel.unlockSucceeded() },
      onFailure = { message -> viewModel.unlockFailed(message) },
    )
  }

  private fun copySensitive(value: String, label: String, autoClear: Boolean = true) {
    val clipboard = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    val clip = ClipData.newPlainText(label, value)
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
      clip.description.extras =
        PersistableBundle().apply {
          putBoolean("android.content.extra.IS_SENSITIVE", true)
        }
    }
    clipboard.setPrimaryClip(clip)

    clipboardWipeJob?.cancel()
    if (autoClear) {
      clipboardWipeJob =
        lifecycleScope.launch {
          delay(45_000L)
          val current = clipboard.primaryClip?.getItemAt(0)?.text?.toString()
          if (current == value) {
            clipboard.clearPrimaryClip()
          }
        }
    }
  }
}
