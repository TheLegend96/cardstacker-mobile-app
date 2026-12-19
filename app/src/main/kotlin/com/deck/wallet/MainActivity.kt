package com.deck.wallet

import android.content.BroadcastReceiver
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.res.Configuration
import android.graphics.Rect
import android.os.Build
import android.os.Bundle
import android.os.PersistableBundle
import android.view.WindowManager
import android.widget.Toast
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import com.deck.wallet.model.CardFormatter
import com.deck.wallet.model.CardItem
import com.deck.wallet.model.CardKind
import com.deck.wallet.model.CardNetwork
import com.deck.wallet.model.DeckFilter
import com.deck.wallet.model.ScannedCardDraft
import com.deck.wallet.pip.PipController
import com.deck.wallet.security.BiometricHelper
import com.deck.wallet.shortcuts.DeckIntents
import com.deck.wallet.ui.DeckViewModel
import com.deck.wallet.ui.components.CardAddedCelebrationOverlay
import com.deck.wallet.ui.components.CardBurnDisintegrationOverlay
import com.deck.wallet.ui.screens.AddEditCardSheet
import com.deck.wallet.ui.screens.DeckMainScreen
import com.deck.wallet.ui.screens.FullFrameCardScannerScreen
import com.deck.wallet.ui.screens.PipReadingOverlay
import com.deck.wallet.ui.screens.SettingsSheet
import com.deck.wallet.ui.theme.DeckHaptics
import com.deck.wallet.ui.theme.DeckSoundEffects
import com.deck.wallet.ui.theme.DeckTheme
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private sealed interface ActiveSheet {
  data class Add(
    val scanFirst: Boolean,
    val initialDraft: ScannedCardDraft? = null,
  ) : ActiveSheet
  data class Edit(val card: CardItem) : ActiveSheet
  data object Settings : ActiveSheet
}

private sealed interface ScanTarget {
  data object Add : ScanTarget
  data class Edit(val card: CardItem) : ScanTarget
  data class Onboarding(
    val onCaptured: (ScannedCardDraft) -> Unit,
    val onManual: () -> Unit,
  ) : ScanTarget
}

private data class CardAddedTransition(
  val card: CardItem,
  val startRect: Rect?,
)

private sealed interface PendingShortcutAction {
  data class OpenPip(val cardId: String?) : PendingShortcutAction
  data object OpenScan : PendingShortcutAction
}

class MainActivity : FragmentActivity() {
  private val viewModel: DeckViewModel by viewModels()
  private var isInPipMode by mutableStateOf(false)
  private var activeCardBounds: Rect? = null
  private var pendingShortcut by mutableStateOf<PendingShortcutAction?>(null)
  private var clipboardWipeJob: Job? = null

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    isInPipMode = isInPictureInPictureMode
    pendingShortcut = parseShortcutIntent(intent)
    enableEdgeToEdge()

    setContent {
      val state by viewModel.uiState.collectAsStateWithLifecycle()
      var activeSheet by remember { mutableStateOf<ActiveSheet?>(null) }
      var scanTarget by remember { mutableStateOf<ScanTarget?>(null) }
      var celebratingCard by remember { mutableStateOf<CardAddedTransition?>(null) }
      var burningCard by remember { mutableStateOf<CardAddedTransition?>(null) }
      var hiddenCardId by remember { mutableStateOf<String?>(null) }
      var stackCollapsed by remember { mutableStateOf(false) }
      var stackHidden by remember { mutableStateOf(false) }

      val activeCard = state.activeCard
      val autoEnterPip =
        !state.isLocked &&
          scanTarget == null &&
          activeSheet == null &&
          celebratingCard == null &&
          burningCard == null &&
          state.settings.autoPipOnDetails &&
          activeCard != null &&
          (state.isFlipped || state.isNumberRevealed)

      LaunchedEffect(state.settings.enableHaptics, state.settings.enableSoundEffects) {
        DeckHaptics.enabled = state.settings.enableHaptics
        DeckSoundEffects.enabled = state.settings.enableSoundEffects
      }

      // Keep FLAG_SECURE & Android 13+ Recents switcher screenshot policy synchronized
      LaunchedEffect(state.settings.blockScreenshots, state.isLocked) {
        val secure = state.settings.blockScreenshots || state.isLocked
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
          is PendingShortcutAction.OpenScan -> {
            scanTarget = ScanTarget.Add
          }
          is PendingShortcutAction.OpenPip -> {
            val targetCard =
              action.cardId?.let { id -> state.cards.firstOrNull { it.id == id } }
                ?: state.activeCard
                ?: state.cards.firstOrNull()
            if (targetCard != null) {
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

      DeckTheme(preference = state.settings.themePreference) {
        if (isInPipMode) {
          PipReadingOverlay(
            card = activeCard,
            cvvVisible = state.pipCvvVisible,
          )
        } else {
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
            onOpenAdd = { _ -> activeSheet = ActiveSheet.Add(scanFirst = false, initialDraft = null) },
            onOpenEdit = { card -> activeSheet = ActiveSheet.Edit(card) },
            onToggleViewMode = viewModel::toggleViewMode,
            onOpenSettings = { activeSheet = ActiveSheet.Settings },
            onSaveFirstCard = viewModel::saveCard,
            onImportBackupCards = viewModel::importCards,
            onActiveCardBoundsChanged = { rect -> activeCardBounds = rect },
            onLaunchOnboardingScanner = { onCaptured, onManual ->
              scanTarget = ScanTarget.Onboarding(onCaptured = onCaptured, onManual = onManual)
            },
            hiddenCardId = hiddenCardId,
            stackCollapsed = stackCollapsed,
            stackHidden = stackHidden,
            suppressEmptyOnboarding = burningCard != null,
          )

          when (val sheet = activeSheet) {
            is ActiveSheet.Add ->
              AddEditCardSheet(
                existingCard = null,
                defaultKind = if (state.filter == DeckFilter.DEBIT) CardKind.DEBIT else CardKind.CREDIT,
                startInScanMode = false,
                initialDraft = sheet.initialDraft,
                onLaunchScanner = {
                  activeSheet = null
                  scanTarget = ScanTarget.Add
                },
                onDismiss = { activeSheet = null },
                onSave = { card ->
                  viewModel.saveCard(card)
                  activeSheet = null
                },
                onSaveNewWithCelebration = { card, startRect ->
                  hiddenCardId = card.id
                  stackCollapsed = true
                  stackHidden = false
                  viewModel.saveCard(card)
                  celebratingCard = CardAddedTransition(card = card, startRect = startRect)
                  activeSheet = null
                },
              )
            is ActiveSheet.Edit ->
              AddEditCardSheet(
                existingCard = sheet.card,
                defaultKind = sheet.card.kind,
                startInScanMode = false,
                onLaunchScanner = {
                  activeSheet = null
                  scanTarget = ScanTarget.Edit(sheet.card)
                },
                onDismiss = { activeSheet = null },
                onSave = { card ->
                  viewModel.saveCard(card)
                  activeSheet = null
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
                onClearAllCards = viewModel::clearAllCards,
                onDismiss = { activeSheet = null },
              )
            null -> Unit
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
              totalCardsCount = (state.visibleCards.size + 1).coerceAtLeast(1),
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

          scanTarget?.let { target ->
            FullFrameCardScannerScreen(
              onCaptured = { draft ->
                scanTarget = null
                when (target) {
                  is ScanTarget.Add ->
                    activeSheet = ActiveSheet.Add(scanFirst = false, initialDraft = draft)
                  is ScanTarget.Edit -> {
                    val editTarget = target.card
                    val digits = draft.number.filter(Char::isDigit).take(16)
                    val detected =
                      if (digits.length >= 4) CardFormatter.detectNetwork(digits)
                      else CardNetwork.OTHER
                    activeSheet =
                      ActiveSheet.Edit(
                        editTarget.copy(
                          number = digits.ifEmpty { editTarget.number },
                          expiry = draft.expiry.ifEmpty { editTarget.expiry },
                          cvv = draft.cvv.ifEmpty { editTarget.cvv },
                          network = detected.takeIf { it != CardNetwork.OTHER } ?: editTarget.network,
                        ),
                      )
                  }
                  is ScanTarget.Onboarding -> target.onCaptured(draft)
                }
              },
              onManualEntry = {
                scanTarget = null
                when (target) {
                  is ScanTarget.Add ->
                    activeSheet = ActiveSheet.Add(scanFirst = false, initialDraft = null)
                  is ScanTarget.Edit -> activeSheet = ActiveSheet.Edit(target.card)
                  is ScanTarget.Onboarding -> target.onManual()
                }
              },
              onDismiss = {
                scanTarget = null
                if (target is ScanTarget.Edit) {
                  activeSheet = ActiveSheet.Edit(target.card)
                }
              },
            )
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
      DeckIntents.ACTION_OPEN_SCAN -> PendingShortcutAction.OpenScan
      else -> null
    }

  private fun triggerUnlock() {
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
