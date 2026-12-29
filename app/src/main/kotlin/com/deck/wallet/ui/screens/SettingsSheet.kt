package com.deck.wallet.ui.screens

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.deck.wallet.data.DeckBackupHelper
import com.deck.wallet.model.AppSettings
import com.deck.wallet.model.CardItem
import com.deck.wallet.model.DeckViewMode
import com.deck.wallet.model.DemoSampleDeck
import com.deck.wallet.model.ThemePreference
import com.deck.wallet.model.WalletRegion
import com.deck.wallet.ui.theme.DeckHaptics
import com.deck.wallet.ui.theme.DeckIcons
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.TextButton
import com.deck.wallet.BuildConfig
import com.deck.wallet.R
import com.deck.wallet.ui.theme.DeckPalette
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class SettingsPage(val title: String) {
  ROOT("Settings"),
  REGION("Region"),
  CHECKOUT("Checkout & clipboard"),
  PRIVACY("Privacy & lock"),
  FEEDBACK("Haptics & audio"),
  BACKUP("Backup & data"),
  ABOUT("About & legal"),
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsSheet(
  settings: AppSettings,
  cards: List<CardItem>,
  biometricAvailable: Boolean,
  onUpdateSettings: (AppSettings) -> Unit,
  onImportCards: (List<CardItem>) -> Unit = {},
  onReplayOnboarding: () -> Unit,
  onLoadSampleDeck: () -> Unit = {},
  onClearSampleCards: () -> Unit = {},
  onClearAllCards: () -> Unit,
  onDismiss: () -> Unit,
  isProUnlocked: Boolean = false,
  proPlanType: WalletDeckProPlan? = null,
  userCardsCount: Int = 0,
  freeCardLimit: Int = 6,
  onOpenProPaywall: () -> Unit = {},
  onOpenViewModePaywall: () -> Unit = onOpenProPaywall,
  onResetProTrial: () -> Unit = {},
) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  val colors = DeckPalette.colors

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    containerColor = colors.surface,
    contentColor = colors.textPrimary,
    scrimColor = Color(0x6E090A0D),
    shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
    dragHandle = {
      Box(
        modifier =
          Modifier
            .padding(vertical = 10.dp)
            .width(36.dp)
            .height(4.dp)
            .clip(CircleShape)
            .background(colors.hairline),
      )
    },
  ) {
    SettingsSheetContent(
      settings = settings,
      cards = cards,
      biometricAvailable = biometricAvailable,
      onUpdateSettings = onUpdateSettings,
      onImportCards = onImportCards,
      onReplayOnboarding = onReplayOnboarding,
      onLoadSampleDeck = onLoadSampleDeck,
      onClearSampleCards = onClearSampleCards,
      onClearAllCards = onClearAllCards,
      onDismiss = onDismiss,
      isProUnlocked = isProUnlocked,
      proPlanType = proPlanType,
      userCardsCount = userCardsCount,
      freeCardLimit = freeCardLimit,
      onOpenProPaywall = onOpenProPaywall,
      onOpenViewModePaywall = onOpenViewModePaywall,
      onResetProTrial = onResetProTrial,
    )
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsSheetContent(
  settings: AppSettings,
  cards: List<CardItem>,
  biometricAvailable: Boolean,
  onUpdateSettings: (AppSettings) -> Unit,
  onImportCards: (List<CardItem>) -> Unit = {},
  onReplayOnboarding: () -> Unit,
  onLoadSampleDeck: () -> Unit = {},
  onClearSampleCards: () -> Unit = {},
  onClearAllCards: () -> Unit,
  onDismiss: () -> Unit,
  initialShowExportSheet: Boolean = false,
  isProUnlocked: Boolean = false,
  proPlanType: WalletDeckProPlan? = null,
  userCardsCount: Int = 0,
  freeCardLimit: Int = 6,
  onOpenProPaywall: () -> Unit = {},
  onOpenViewModePaywall: () -> Unit = onOpenProPaywall,
  onResetProTrial: () -> Unit = {},
  initialPage: SettingsPage = SettingsPage.ROOT,
) {
  val context = LocalContext.current
  val view = LocalView.current
  val haptics = LocalHapticFeedback.current
  val scope = rememberCoroutineScope()
  val colors = DeckPalette.colors

  var currentPage by remember { mutableStateOf(initialPage) }
  var confirmClear by remember { mutableStateOf(false) }
  var pendingExportPassphrase by remember { mutableStateOf<String?>(null) }
  var pendingImportUri by remember { mutableStateOf<Uri?>(null) }
  var showExportPrompt by remember { mutableStateOf(initialShowExportSheet) }
  var passphraseInput by remember { mutableStateOf("") }
  var revealPassphrase by remember { mutableStateOf(false) }
  var backupMessage by remember { mutableStateOf<String?>(null) }
  var backupError by remember { mutableStateOf<String?>(null) }
  val holdProgress = remember { Animatable(0f) }
  val demoHoldProgress = remember { Animatable(0f) }

  BackHandler(enabled = currentPage != SettingsPage.ROOT) {
    currentPage = SettingsPage.ROOT
  }

  val exportLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/octet-stream")) { uri ->
      val pass = pendingExportPassphrase
      pendingExportPassphrase = null
      if (uri != null && pass != null) {
        scope.launch {
          val result =
            withContext(Dispatchers.IO) {
              runCatching {
                val payload = DeckBackupHelper.encryptBackup(cards, pass)
                context.contentResolver.openOutputStream(uri)?.use { out ->
                  out.write(payload.toByteArray(Charsets.UTF_8))
                } ?: error("Couldn't write backup file")
              }
            }
          result
            .onSuccess {
              backupError = null
              backupMessage = "Exported ${cards.size} cards to encrypted .deck backup"
            }
            .onFailure { err ->
              backupMessage = null
              backupError = err.message ?: "Backup export failed"
            }
        }
      }
    }

  val importLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
      if (uri != null) {
        passphraseInput = ""
        revealPassphrase = false
        pendingImportUri = uri
      }
    }

  val maxSheetHeight = (LocalConfiguration.current.screenHeightDp * 0.86f).dp

  // Hug content height cleanly across root and sub-pages while capping at ~86% on short viewports.
  Column(
    modifier =
      Modifier
        .fillMaxWidth()
        .heightIn(max = maxSheetHeight)
        .animateContentSize(animationSpec = tween(200, easing = FastOutSlowInEasing))
        .padding(horizontal = 22.dp)
        .padding(bottom = 18.dp)
        .navigationBarsPadding(),
  ) {
    // Persistent Sheet Header: shows Settings title on root or Back <- Layer title inside sub-pages
    Row(
      modifier =
        Modifier
          .fillMaxWidth()
          .padding(bottom = 14.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      if (currentPage == SettingsPage.ROOT) {
        Text(
          text = "Settings",
          fontSize = 22.sp,
          fontWeight = FontWeight.SemiBold,
          color = colors.textPrimary,
        )
      } else {
        Row(
          modifier =
            Modifier
              .clip(CircleShape)
              .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
              ) {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                currentPage = SettingsPage.ROOT
              },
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
              contentDescription = "Back to settings",
              tint = colors.textPrimary,
              modifier = Modifier.size(16.dp),
            )
          }
          Text(
            text = currentPage.title,
            fontSize = 19.sp,
            fontWeight = FontWeight.SemiBold,
            color = colors.textPrimary,
          )
        }
      }

      Box(
        modifier =
          Modifier
            .size(34.dp)
            .clip(CircleShape)
            .background(colors.chipSurface)
            .clickable(onClick = onDismiss),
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

    AnimatedContent(
      targetState = currentPage,
      transitionSpec = {
        val goingDeeper = targetState != SettingsPage.ROOT
        val slideEnter =
          slideInHorizontally(tween(220, easing = FastOutSlowInEasing)) { w ->
            if (goingDeeper) w / 3 else -w / 3
          } + fadeIn(tween(180))
        val slideExit =
          slideOutHorizontally(tween(180, easing = FastOutSlowInEasing)) { w ->
            if (goingDeeper) -w / 4 else w / 4
          } + fadeOut(tween(140))
        (slideEnter togetherWith slideExit) using
          SizeTransform(clip = false) { _, _ -> tween(200, easing = FastOutSlowInEasing) }
      },
      modifier = Modifier.fillMaxWidth().weight(1f, fill = false),
      label = "settings_navigation_layer",
    ) { page ->
      when (page) {
        SettingsPage.ROOT -> {
          Column(
            modifier =
              Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(14.dp),
          ) {
            // Minimal visual card layout chooser (Grid / Stack / List)
            LayoutVisualPicker(
              selectedMode = settings.viewMode,
              isProUnlocked = isProUnlocked,
              onSelectMode = { mode ->
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                if (!isProUnlocked && mode != DeckViewMode.STACK) {
                  onOpenViewModePaywall()
                } else {
                  onUpdateSettings(settings.copy(viewMode = mode))
                }
              },
            )

            // Clean Appearance switcher (System / Light / Dark)
            AppearancePickerRow(
              selected = settings.themePreference,
              onSelect = { pref ->
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onUpdateSettings(settings.copy(themePreference = pref))
              },
            )

            if (!isProUnlocked) {
              SettingsProBannerCard(
                onClick = {
                  haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                  onOpenProPaywall()
                },
              )
            }

            // Clean layered navigation list with current state values & trailing chevrons
            SettingsCardContainer {
              if (isProUnlocked) {
                SettingsDrillRow(
                  title = "WalletDeck Pro",
                  value = "Lifetime active",
                  onClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onOpenProPaywall()
                  },
                )
                HairlineDivider()
              }

              val regionValue =
                if (settings.region == WalletRegion.AUTO) {
                  "Auto · ${settings.region.resolveEffectiveRegion().shortCode}"
                } else {
                  settings.region.label
                }
              SettingsDrillRow(
                title = "Region",
                value = regionValue,
                onClick = {
                  haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                  currentPage = SettingsPage.REGION
                },
              )
              HairlineDivider()

              val checkoutSummary =
                when {
                  settings.autoPipOnDetails && settings.autoClearClipboard -> "On"
                  settings.autoPipOnDetails -> "Float only"
                  settings.autoClearClipboard -> "Clipboard"
                  else -> "Off"
                }
              SettingsDrillRow(
                title = "Checkout & clipboard",
                value = checkoutSummary,
                onClick = {
                  haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                  currentPage = SettingsPage.CHECKOUT
                },
              )
              HairlineDivider()

              val privacySummary =
                when {
                  settings.requireBiometric && settings.blockScreenshots -> "Protected"
                  settings.requireBiometric -> "Locked"
                  settings.blockScreenshots -> "Hidden"
                  else -> "Off"
                }
              SettingsDrillRow(
                title = "Privacy & lock",
                value = privacySummary,
                onClick = {
                  haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                  currentPage = SettingsPage.PRIVACY
                },
              )
              HairlineDivider()

              val feedbackSummary =
                when {
                  settings.enableHaptics && settings.enableSoundEffects -> "Both"
                  settings.enableHaptics -> "Haptics"
                  settings.enableSoundEffects -> "Sound"
                  else -> "Off"
                }
              SettingsDrillRow(
                title = "Haptics & audio",
                value = feedbackSummary,
                onClick = {
                  haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                  currentPage = SettingsPage.FEEDBACK
                },
              )
              HairlineDivider()

              SettingsDrillRow(
                title = "Backup & data",
                value = if (cards.isEmpty()) "Empty" else "${cards.size} cards",
                onClick = {
                  haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                  currentPage = SettingsPage.BACKUP
                },
              )
              HairlineDivider()

              SettingsDrillRow(
                title = "About & legal",
                value = "v${BuildConfig.VERSION_NAME}",
                onClick = {
                  haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                  currentPage = SettingsPage.ABOUT
                },
              )
            }

            val rootSampleCount = cards.count { DemoSampleDeck.isSampleCard(it) }
            if (rootSampleCount > 0) {
              HoldToBurnActionBar(
                idleLabel = "Hold to delete $rootSampleCount sample cards",
                holdingLabel = "Keep holding...",
                holdProgress = demoHoldProgress,
                triggerKey = rootSampleCount,
                holdDurationMs = 1150,
                onTriggered = {
                  onClearSampleCards()
                  onDismiss()
                },
              )
            } else {
              SettingsCardContainer {
                SettingsActionRow(
                  title = "Load 14 sample cards",
                  subtitle = "Try 10 credit & 4 savings read-only sample cards",
                  enabled = true,
                  onClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onLoadSampleDeck()
                    onDismiss()
                  },
                )
              }
            }

            if (isProUnlocked && BuildConfig.IS_DEMO_BUILD) {
              Box(
                modifier =
                  Modifier
                    .fillMaxWidth()
                    .height(42.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(colors.chipSurface)
                    .clickable {
                      haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                      onResetProTrial()
                    },
                contentAlignment = Alignment.Center,
              ) {
                Text(
                  text = "Reset Pro state (demo)",
                  color = colors.textSecondary,
                  fontSize = 13.sp,
                  fontWeight = FontWeight.Medium,
                )
              }
            }
          }
        }

        SettingsPage.REGION -> {
          Column(
            modifier =
              Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp),
          ) {
            SettingsCardContainer {
              WalletRegion.entries.forEachIndexed { idx, option ->
                if (idx > 0) HairlineDivider()
                val selected = settings.region == option
                val titleText =
                  if (option == WalletRegion.AUTO) {
                    "Auto · ${option.resolveEffectiveRegion().shortCode}"
                  } else {
                    option.label
                  }
                Row(
                  modifier =
                    Modifier
                      .fillMaxWidth()
                      .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                      ) {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onUpdateSettings(settings.copy(region = option))
                      }
                      .padding(horizontal = 16.dp, vertical = 14.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                  Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                  ) {
                    Text(
                      text = titleText,
                      fontSize = 15.sp,
                      fontWeight = FontWeight.Medium,
                      color = colors.textPrimary,
                    )
                    Text(
                      text = option.subtitle,
                      fontSize = 12.sp,
                      color = colors.textSecondary,
                    )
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

        SettingsPage.CHECKOUT -> {
          Column(
            modifier =
              Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp),
          ) {
            SettingsCardContainer {
              SettingsToggleRow(
                title = "Float on app switch",
                subtitle = "Keep a floating card open when leaving card details",
                checked = settings.autoPipOnDetails,
                onCheckedChange = { onUpdateSettings(settings.copy(autoPipOnDetails = it)) },
              )
              HairlineDivider()
              SettingsToggleRow(
                title = "Auto-clear clipboard",
                subtitle = "Clear copied card numbers after 45 seconds",
                checked = settings.autoClearClipboard,
                onCheckedChange = { onUpdateSettings(settings.copy(autoClearClipboard = it)) },
              )
            }
          }
        }

        SettingsPage.PRIVACY -> {
          Column(
            modifier =
              Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp),
          ) {
            SettingsCardContainer {
              SettingsToggleRow(
                title = "Lock with biometrics or PIN",
                subtitle =
                  if (biometricAvailable) "Require device unlock to open wallet"
                  else "Set a screen lock in phone Settings first",
                checked = settings.requireBiometric,
                enabled = biometricAvailable,
                onCheckedChange = { onUpdateSettings(settings.copy(requireBiometric = it)) },
              )
              HairlineDivider()
              SettingsToggleRow(
                title = "Hide in screenshots",
                subtitle = "Block screenshots and recent previews",
                checked = settings.blockScreenshots,
                onCheckedChange = { onUpdateSettings(settings.copy(blockScreenshots = it)) },
              )
            }
          }
        }

        SettingsPage.FEEDBACK -> {
          Column(
            modifier =
              Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp),
          ) {
            SettingsCardContainer {
              SettingsToggleRow(
                title = "Haptic feedback",
                subtitle = "Light vibrations when scrolling or flipping cards",
                checked = settings.enableHaptics,
                onCheckedChange = { onUpdateSettings(settings.copy(enableHaptics = it)) },
              )
              HairlineDivider()
              SettingsToggleRow(
                title = "Sound effects",
                subtitle = "Soft clicks when scrolling or removing cards",
                checked = settings.enableSoundEffects,
                onCheckedChange = { onUpdateSettings(settings.copy(enableSoundEffects = it)) },
              )
            }
          }
        }

        SettingsPage.BACKUP -> {
          Column(
            modifier =
              Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp),
          ) {
            SettingsCardContainer {
              SettingsActionRow(
                title = "Export cards",
                subtitle =
                  if (cards.isEmpty()) "Add a card first"
                  else "Save passphrase-locked .deck file",
                enabled = cards.isNotEmpty(),
                onClick = {
                  passphraseInput = ""
                  revealPassphrase = false
                  backupError = null
                  backupMessage = null
                  showExportPrompt = true
                },
              )
              HairlineDivider()
              SettingsActionRow(
                title = "Restore from backup",
                subtitle = "Import cards from a .deck file",
                enabled = true,
                onClick = {
                  backupError = null
                  backupMessage = null
                  importLauncher.launch(arrayOf("*/*"))
                },
              )
            }

            if (backupMessage != null) {
              Text(
                text = backupMessage!!,
                color = colors.positive,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.padding(horizontal = 4.dp),
              )
            }
            if (backupError != null) {
              Text(
                text = backupError!!,
                color = colors.negative,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.padding(horizontal = 4.dp),
              )
            }

            Spacer(Modifier.height(4.dp))

            val sampleCount = cards.count { DemoSampleDeck.isSampleCard(it) }
            if (sampleCount > 0) {
              HoldToBurnActionBar(
                idleLabel = "Hold to delete $sampleCount sample cards",
                holdingLabel = "Keep holding...",
                holdProgress = demoHoldProgress,
                triggerKey = sampleCount,
                holdDurationMs = 1150,
                onTriggered = {
                  onClearSampleCards()
                  backupMessage = "Removed $sampleCount sample cards"
                  backupError = null
                },
              )
            } else {
              SettingsCardContainer {
                SettingsActionRow(
                  title = "Load 14 sample cards",
                  subtitle = "Add 10 credit & 4 savings read-only sample cards",
                  enabled = true,
                  onClick = {
                    onLoadSampleDeck()
                    onDismiss()
                  },
                )
              }
            }

            if (cards.isNotEmpty()) {
              HoldToBurnActionBar(
                idleLabel = "Hold to clear all cards",
                holdingLabel = "Keep holding...",
                holdProgress = holdProgress,
                triggerKey = cards.size,
                holdDurationMs = 1150,
                onTriggered = { confirmClear = true },
              )
            }
          }
        }

        SettingsPage.ABOUT -> {
          var activeLegalDoc by remember { mutableStateOf<String?>(null) }

          Column(
            modifier =
              Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp),
          ) {
            SettingsCardContainer {
              SettingsActionRow(
                title = "WalletDeck v${BuildConfig.VERSION_NAME}",
                subtitle = "Encrypted offline vault · Zero network permissions",
                enabled = false,
                onClick = {},
              )
              HairlineDivider()
              SettingsActionRow(
                title = "Privacy policy",
                subtitle = "Read offline privacy summary or open online",
                enabled = true,
                onClick = {
                  haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                  activeLegalDoc = "privacy"
                },
              )
              HairlineDivider()
              SettingsActionRow(
                title = "Terms of service",
                subtitle = "Offline storage & Google Play purchase terms",
                enabled = true,
                onClick = {
                  haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                  activeLegalDoc = "terms"
                },
              )
              HairlineDivider()
              SettingsActionRow(
                title = "Contact support",
                subtitle = BuildConfig.SUPPORT_EMAIL,
                enabled = true,
                onClick = {
                  haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                  val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                  clipboard.setPrimaryClip(ClipData.newPlainText("Support email", BuildConfig.SUPPORT_EMAIL))
                  val opened =
                    runCatching {
                      context.startActivity(
                        Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:${BuildConfig.SUPPORT_EMAIL}")),
                      )
                      true
                    }.getOrDefault(false)
                  if (!opened) {
                    Toast.makeText(
                      context,
                      "Copied ${BuildConfig.SUPPORT_EMAIL}",
                      Toast.LENGTH_SHORT,
                    ).show()
                  }
                },
              )
            }
          }

          activeLegalDoc?.let { doc ->
            val isPrivacy = doc == "privacy"
            val docUrl = if (isPrivacy) BuildConfig.PRIVACY_POLICY_URL else BuildConfig.TERMS_URL
            AlertDialog(
              onDismissRequest = { activeLegalDoc = null },
              containerColor = colors.surface,
              titleContentColor = colors.textPrimary,
              textContentColor = colors.textSecondary,
              title = {
                Text(
                  text = if (isPrivacy) "Privacy Policy" else "Terms of Service",
                  fontSize = 18.sp,
                  fontWeight = FontWeight.SemiBold,
                )
              },
              text = {
                Text(
                  text =
                    if (isPrivacy) {
                      "WalletDeck strips all network permissions at build time and collects zero analytics, card data, or personal identifiers. Card details and scanned cover images are encrypted on-device with the Android Keystore, and Pro purchases are processed natively by Google Play."
                    } else {
                      "WalletDeck is an offline card organizer for storing reference card details locally on your phone. Uninstalling clears local storage unless you export an encrypted .deck backup. WalletDeck Pro is a one-time Google Play purchase managed under Google Play Terms."
                    },
                  fontSize = 13.5.sp,
                  lineHeight = 20.sp,
                )
              },
              dismissButton = {
                TextButton(
                  onClick = {
                    runCatching {
                      context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(docUrl)))
                    }
                    activeLegalDoc = null
                  },
                ) {
                  Text("Open in browser", color = colors.textSecondary)
                }
              },
              confirmButton = {
                TextButton(onClick = { activeLegalDoc = null }) {
                  Text("Done", color = colors.coral)
                }
              },
            )
          }
        }
      }
    }
  }

  if (showExportPrompt) {
    BackupPassphraseSheet(
      title = "Export encrypted backup",
      subtitle = "Set a passphrase of at least 4 characters to restore on another device.",
      confirmLabel = "Save .deck file",
      passphrase = passphraseInput,
      revealPassphrase = revealPassphrase,
      confirmEnabled = passphraseInput.length >= 4,
      onPassphraseChange = { passphraseInput = it },
      onToggleReveal = { revealPassphrase = !revealPassphrase },
      onDismiss = { showExportPrompt = false },
      onConfirm = {
        pendingExportPassphrase = passphraseInput
        showExportPrompt = false
        exportLauncher.launch("deck_backup.deck")
      },
    )
  }

  if (pendingImportUri != null) {
    BackupPassphraseSheet(
      title = "Restore backup",
      subtitle = "Enter the passphrase used when creating this .deck file.",
      confirmLabel = "Restore cards",
      passphrase = passphraseInput,
      revealPassphrase = revealPassphrase,
      confirmEnabled = passphraseInput.isNotBlank(),
      onPassphraseChange = { passphraseInput = it },
      onToggleReveal = { revealPassphrase = !revealPassphrase },
      onDismiss = { pendingImportUri = null },
      onConfirm = {
        val uri = pendingImportUri ?: return@BackupPassphraseSheet
        val pass = passphraseInput
        pendingImportUri = null
        scope.launch {
          val decoded =
            withContext(Dispatchers.IO) {
              runCatching {
                val payload =
                  context.contentResolver.openInputStream(uri)?.use { it.readBytes().toString(Charsets.UTF_8) }
                    ?: error("Couldn't read backup file")
                DeckBackupHelper.decryptBackup(payload, pass).getOrThrow()
              }
            }
          decoded
            .onSuccess { restored ->
              onImportCards(restored)
              backupError = null
              backupMessage = "Restored ${restored.size} cards"
            }
            .onFailure {
              backupMessage = null
              backupError = "Wrong passphrase or invalid .deck file"
            }
        }
      },
    )
  }

  if (confirmClear) {
    ModalBottomSheet(
      onDismissRequest = {
        confirmClear = false
        scope.launch { holdProgress.snapTo(0f) }
      },
      containerColor = colors.surface,
      contentColor = colors.textPrimary,
      shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
    ) {
      Column(
        modifier =
          Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .padding(bottom = 28.dp)
            .navigationBarsPadding(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Text(
          text = "Are you sure?",
          fontSize = 20.sp,
          fontWeight = FontWeight.SemiBold,
          color = colors.textPrimary,
        )
        Text(
          text = "This will remove all ${cards.size} cards from your phone.",
          fontSize = 14.sp,
          color = colors.textSecondary,
        )
        Row(
          modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Box(
            modifier =
              Modifier
                .weight(1f)
                .height(50.dp)
                .clip(CircleShape)
                .background(colors.chipSurface)
                .clickable {
                  confirmClear = false
                  scope.launch { holdProgress.snapTo(0f) }
                },
            contentAlignment = Alignment.Center,
          ) {
            Text(
              text = "Cancel",
              color = colors.textPrimary,
              fontSize = 15.sp,
              fontWeight = FontWeight.Medium,
            )
          }
          Box(
            modifier =
              Modifier
                .weight(1f)
                .height(50.dp)
                .clip(CircleShape)
                .background(Color(0xFFDC2626))
                .clickable {
                  confirmClear = false
                  scope.launch { holdProgress.snapTo(0f) }
                  onClearAllCards()
                  onDismiss()
                },
            contentAlignment = Alignment.Center,
          ) {
            Text(
              text = "Clear all",
              color = Color.White,
              fontSize = 15.sp,
              fontWeight = FontWeight.SemiBold,
            )
          }
        }
      }
    }
  }
}

@Composable
private fun HoldToBurnActionBar(
  idleLabel: String,
  holdingLabel: String,
  holdProgress: Animatable<Float, *>,
  triggerKey: Any?,
  holdDurationMs: Int = 1150,
  onTriggered: () -> Unit,
) {
  val colors = DeckPalette.colors
  val context = LocalContext.current
  val view = LocalView.current
  val scope = rememberCoroutineScope()
  val fill = holdProgress.value.coerceIn(0f, 1f)
  val fireBrush =
    if (fill > 0.58f) {
      Brush.horizontalGradient(
        colors = listOf(Color(0xFFB91C1C), Color(0xFFEA380A), Color(0xFFFF7A18), Color(0xFFFFC940)),
      )
    } else {
      Brush.horizontalGradient(
        colors = listOf(Color(0xFFB91C1C), Color(0xFFDC2626)),
      )
    }
  Box(
    modifier =
      Modifier
        .fillMaxWidth()
        .height(48.dp)
        .clip(RoundedCornerShape(14.dp))
        .background(colors.negativeSurface)
        .pointerInput(triggerKey) {
          awaitEachGesture {
            awaitFirstDown(requireUnconsumed = false)
            val fillJob =
              scope.launch {
                holdProgress.animateTo(
                  targetValue = 1f,
                  animationSpec = tween(durationMillis = holdDurationMs, easing = LinearEasing),
                )
                DeckHaptics.playBurnIgnite(context, view)
                onTriggered()
              }
            waitForUpOrCancellation()
            if (holdProgress.value < 0.99f) {
              fillJob.cancel()
              scope.launch {
                holdProgress.animateTo(0f, tween(200))
              }
            }
          }
        },
    contentAlignment = Alignment.Center,
  ) {
    if (fill > 0.005f) {
      Box(
        modifier =
          Modifier
            .align(Alignment.CenterStart)
            .fillMaxWidth(fill)
            .fillMaxHeight()
            .background(fireBrush),
      )
    }
    Text(
      text = if (fill > 0.1f) holdingLabel else idleLabel,
      color = if (fill > 0.45f) Color.White else colors.negative,
      fontSize = 14.sp,
      fontWeight = FontWeight.SemiBold,
    )
  }
}

@Composable
private fun SettingsCardContainer(
  content: @Composable ColumnScope.() -> Unit,
) {
  val colors = DeckPalette.colors
  Column(
    modifier =
      Modifier
        .fillMaxWidth()
        .clip(RoundedCornerShape(16.dp))
        .background(colors.raised),
    content = content,
  )
}

@Composable
private fun AppearancePickerRow(
  selected: ThemePreference,
  onSelect: (ThemePreference) -> Unit,
) {
  val colors = DeckPalette.colors
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    ThemePreference.entries.forEach { option ->
      val isSelected = option == selected
      val label =
        when (option) {
          ThemePreference.SYSTEM -> "System"
          ThemePreference.LIGHT -> "Light"
          ThemePreference.DARK -> "Dark"
        }
      val bg by
        animateColorAsState(
          targetValue = if (isSelected) colors.coralTint else colors.raised,
          label = "appearance_tile_bg",
        )
      val borderColor by
        animateColorAsState(
          targetValue = if (isSelected) colors.coral else colors.borderSubtle,
          label = "appearance_tile_border",
        )
      val glyphInk = if (isSelected) colors.coral else colors.textMuted

      Row(
        modifier =
          Modifier
            .weight(1f)
            .height(44.dp)
            .shadow(
              elevation = if (isSelected) 8.dp else 5.dp,
              shape = RoundedCornerShape(14.dp),
              ambientColor = if (isSelected) Color(0x2CF44D27) else Color(0x14000000),
              spotColor = if (isSelected) Color(0x38F44D27) else Color(0x1C000000),
            )
            .clip(RoundedCornerShape(14.dp))
            .background(bg)
            .clickable(
              interactionSource = remember { MutableInteractionSource() },
              indication = null,
            ) { onSelect(option) }
            .padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(7.dp, Alignment.CenterHorizontally),
      ) {
        AppearanceToneGlyph(
          option = option,
          tint = glyphInk,
          modifier = Modifier.size(16.dp),
        )
        Text(
          text = label,
          fontSize = 13.sp,
          fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
          color = if (isSelected) colors.textPrimary else colors.textSecondary,
        )
      }
    }
  }
}

@Composable
private fun AppearanceToneGlyph(
  option: ThemePreference,
  tint: Color,
  modifier: Modifier = Modifier,
) {
  Canvas(modifier = modifier) {
    val cx = size.width * 0.5f
    val cy = size.height * 0.5f
    val strokeW = 1.6.dp.toPx()
    when (option) {
      ThemePreference.SYSTEM -> {
        val r = size.minDimension * 0.40f
        drawCircle(
          color = tint,
          radius = r,
          center = Offset(cx, cy),
          style = androidx.compose.ui.graphics.drawscope.Stroke(width = strokeW),
        )
        drawArc(
          color = tint,
          startAngle = -90f,
          sweepAngle = 180f,
          useCenter = true,
          topLeft = Offset(cx - r, cy - r),
          size = Size(r * 2f, r * 2f),
        )
      }
      ThemePreference.LIGHT -> {
        val r = size.minDimension * 0.22f
        drawCircle(
          color = tint,
          radius = r,
          center = Offset(cx, cy),
        )
        val rayInner = size.minDimension * 0.34f
        val rayOuter = size.minDimension * 0.46f
        for (i in 0 until 8) {
          val rad = i * (Math.PI / 4.0)
          val cosA = kotlin.math.cos(rad).toFloat()
          val sinA = kotlin.math.sin(rad).toFloat()
          drawLine(
            color = tint,
            start = Offset(cx + cosA * rayInner, cy + sinA * rayInner),
            end = Offset(cx + cosA * rayOuter, cy + sinA * rayOuter),
            strokeWidth = 1.4.dp.toPx(),
            cap = StrokeCap.Round,
          )
        }
      }
      ThemePreference.DARK -> {
        val r = size.minDimension * 0.38f
        val moon =
          androidx.compose.ui.graphics.Path().apply {
            addOval(androidx.compose.ui.geometry.Rect(cx - r, cy - r, cx + r, cy + r))
          }
        val cutout =
          androidx.compose.ui.graphics.Path().apply {
            val cutR = r * 0.82f
            val cutX = cx + r * 0.45f
            val cutY = cy - r * 0.35f
            addOval(androidx.compose.ui.geometry.Rect(cutX - cutR, cutY - cutR, cutX + cutR, cutY + cutR))
          }
        val crescent =
          androidx.compose.ui.graphics.Path.combine(
            androidx.compose.ui.graphics.PathOperation.Difference,
            moon,
            cutout,
          )
        drawPath(path = crescent, color = tint)
      }
    }
  }
}

/**
 * Compact 3-tile visual wireframe picker (`Stack`, `Grid`, `List`) with zero unnecessary text.
 */
@Composable
private fun LayoutVisualPicker(
  selectedMode: DeckViewMode,
  isProUnlocked: Boolean,
  onSelectMode: (DeckViewMode) -> Unit,
) {
  val colors = DeckPalette.colors
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    listOf(DeckViewMode.GRID, DeckViewMode.STACK, DeckViewMode.LIST).forEach { mode ->
      val lockedForPro = !isProUnlocked && mode != DeckViewMode.STACK
      val selected = mode == selectedMode && !lockedForPro
      val bg by
        animateColorAsState(
          targetValue = if (selected) colors.coralTint else colors.raised,
          label = "layout_card_bg",
        )
      val borderColor by
        animateColorAsState(
          targetValue = if (selected) colors.coral else colors.borderSubtle,
          label = "layout_card_border",
        )
      val glyphInk = if (selected) colors.coral else colors.textMuted

      Box(
        modifier =
          Modifier
            .weight(1f)
            .shadow(
              elevation = if (selected) 9.dp else 6.dp,
              shape = RoundedCornerShape(16.dp),
              ambientColor = if (selected) Color(0x24F44D27) else Color(0x14000000),
              spotColor = if (selected) Color(0x32F44D27) else Color(0x1E000000),
            )
            .clip(RoundedCornerShape(16.dp))
            .background(bg)
            .clickable(
              interactionSource = remember { MutableInteractionSource() },
              indication = null,
            ) { onSelectMode(mode) },
      ) {
        Column(
          modifier = Modifier.fillMaxWidth().padding(vertical = 14.dp, horizontal = 10.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          LayoutSchematicGlyph(
            mode = mode,
            tint = glyphInk,
            modifier = Modifier.size(width = 48.dp, height = 34.dp),
          )
          Text(
            text = mode.label,
            fontSize = 13.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            color = if (selected) colors.textPrimary else colors.textSecondary,
          )
        }
        if (lockedForPro) {
          Text(
            text = "Pro",
            fontSize = 10.sp,
            fontWeight = FontWeight.SemiBold,
            color = colors.coral,
            modifier =
              Modifier
                .align(Alignment.TopEnd)
                .padding(top = 6.dp, end = 6.dp)
                .clip(CircleShape)
                .background(colors.coralTint)
                .padding(horizontal = 6.dp, vertical = 2.dp),
          )
        }
      }
    }
  }
}

@Composable
private fun LayoutSchematicGlyph(
  mode: DeckViewMode,
  tint: Color,
  modifier: Modifier = Modifier,
) {
  Canvas(modifier = modifier) {
    val w = size.width
    val h = size.height
    val r = CornerRadius(3.dp.toPx(), 3.dp.toPx())
    when (mode) {
      DeckViewMode.STACK -> {
        drawRoundRect(
          color = tint.copy(alpha = 0.24f),
          topLeft = Offset(w * 0.20f, 0f),
          size = Size(w * 0.60f, h * 0.34f),
          cornerRadius = r,
        )
        drawRoundRect(
          color = tint.copy(alpha = 0.48f),
          topLeft = Offset(w * 0.14f, h * 0.20f),
          size = Size(w * 0.72f, h * 0.36f),
          cornerRadius = r,
        )
        drawRoundRect(
          color = tint,
          topLeft = Offset(w * 0.08f, h * 0.42f),
          size = Size(w * 0.84f, h * 0.54f),
          cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx()),
        )
      }
      DeckViewMode.GRID -> {
        val gap = 4.dp.toPx()
        val cellW = (w - gap) * 0.5f
        val cellH = (h - gap) * 0.5f
        drawRoundRect(color = tint, topLeft = Offset(0f, 0f), size = Size(cellW, cellH), cornerRadius = r)
        drawRoundRect(color = tint.copy(alpha = 0.68f), topLeft = Offset(cellW + gap, 0f), size = Size(cellW, cellH), cornerRadius = r)
        drawRoundRect(color = tint.copy(alpha = 0.55f), topLeft = Offset(0f, cellH + gap), size = Size(cellW, cellH), cornerRadius = r)
        drawRoundRect(color = tint.copy(alpha = 0.38f), topLeft = Offset(cellW + gap, cellH + gap), size = Size(cellW, cellH), cornerRadius = r)
      }
      DeckViewMode.LIST -> {
        val rowH = (h - 6.dp.toPx()) / 3f
        listOf(1f, 0.72f, 0.48f).forEachIndexed { i, alpha ->
          val y = i * (rowH + 3.dp.toPx())
          drawRoundRect(
            color = tint.copy(alpha = alpha),
            topLeft = Offset(0f, y),
            size = Size(rowH * 1.45f, rowH),
            cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx()),
          )
          drawRoundRect(
            color = tint.copy(alpha = alpha * 0.58f),
            topLeft = Offset(rowH * 1.45f + 5.dp.toPx(), y + rowH * 0.25f),
            size = Size(w - rowH * 1.45f - 5.dp.toPx(), rowH * 0.50f),
            cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx()),
          )
        }
      }
    }
  }
}

@Composable
private fun SettingsDrillRow(
  title: String,
  value: String,
  onClick: () -> Unit,
) {
  val colors = DeckPalette.colors
  Row(
    modifier =
      Modifier
        .fillMaxWidth()
        .clickable(
          interactionSource = remember { MutableInteractionSource() },
          indication = null,
          onClick = onClick,
        )
        .padding(horizontal = 16.dp, vertical = 13.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    Text(
      text = title,
      fontSize = 15.sp,
      fontWeight = FontWeight.Medium,
      color = colors.textPrimary,
      modifier = Modifier.weight(1f),
    )
    Text(
      text = value,
      fontSize = 13.sp,
      color = colors.textMuted,
    )
    Icon(
      imageVector = SettingsChevronRightIcon,
      contentDescription = null,
      tint = colors.textMuted,
      modifier = Modifier.size(15.dp),
    )
  }
}

@Composable
private fun SettingsActionRow(
  title: String,
  subtitle: String,
  enabled: Boolean,
  onClick: () -> Unit,
) {
  val colors = DeckPalette.colors
  Row(
    modifier =
      Modifier
        .fillMaxWidth()
        .clickable(
          interactionSource = remember { MutableInteractionSource() },
          indication = null,
          enabled = enabled,
          onClick = onClick,
        )
        .padding(horizontal = 16.dp, vertical = 14.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    Column(
      modifier = Modifier.weight(1f),
      verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
      Text(
        text = title,
        fontSize = 15.sp,
        fontWeight = FontWeight.Medium,
        color = if (enabled) colors.textPrimary else colors.textMuted,
      )
      Text(
        text = subtitle,
        fontSize = 12.sp,
        color = colors.textSecondary,
      )
    }
    Icon(
      imageVector = SettingsChevronRightIcon,
      contentDescription = null,
      tint = if (enabled) colors.textMuted else colors.hairline,
      modifier = Modifier.size(15.dp),
    )
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BackupPassphraseSheet(
  title: String,
  subtitle: String,
  confirmLabel: String,
  passphrase: String,
  revealPassphrase: Boolean,
  confirmEnabled: Boolean,
  onPassphraseChange: (String) -> Unit,
  onToggleReveal: () -> Unit,
  onDismiss: () -> Unit,
  onConfirm: () -> Unit,
) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  val colors = DeckPalette.colors

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    containerColor = colors.surface,
    contentColor = colors.textPrimary,
    shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
  ) {
    Column(
      modifier =
        Modifier
          .fillMaxWidth()
          .padding(horizontal = 20.dp)
          .padding(bottom = 28.dp)
          .navigationBarsPadding(),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      Text(
        text = title,
        fontSize = 20.sp,
        fontWeight = FontWeight.SemiBold,
        color = colors.textPrimary,
      )
      Text(
        text = subtitle,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        color = colors.textSecondary,
      )
      Row(
        modifier =
          Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(colors.raised)
            .border(1.dp, colors.borderSubtle, RoundedCornerShape(14.dp))
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        BasicTextField(
          value = passphrase,
          onValueChange = onPassphraseChange,
          singleLine = true,
          visualTransformation =
            if (revealPassphrase) VisualTransformation.None
            else PasswordVisualTransformation(),
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Done),
          keyboardActions = KeyboardActions(onDone = { if (confirmEnabled) onConfirm() }),
          textStyle = TextStyle(color = colors.textPrimary, fontSize = 16.sp, fontWeight = FontWeight.Medium),
          cursorBrush = SolidColor(colors.textPrimary),
          modifier = Modifier.weight(1f),
          decorationBox = { inner ->
            if (passphrase.isEmpty()) {
              Text("Passphrase", color = colors.textMuted, fontSize = 16.sp)
            }
            inner()
          },
        )
        Box(
          modifier =
            Modifier
              .size(28.dp)
              .clip(CircleShape)
              .clickable(onClick = onToggleReveal),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = if (revealPassphrase) DeckIcons.EyeOff else DeckIcons.Eye,
            contentDescription = if (revealPassphrase) "Hide passphrase" else "Show passphrase",
            tint = colors.textSecondary,
            modifier = Modifier.size(16.dp),
          )
        }
      }
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Box(
          modifier =
            Modifier
              .weight(1f)
              .height(50.dp)
              .clip(CircleShape)
              .background(colors.chipSurface)
              .clickable(onClick = onDismiss),
          contentAlignment = Alignment.Center,
        ) {
          Text(
            text = "Cancel",
            color = colors.textPrimary,
            fontSize = 15.sp,
            fontWeight = FontWeight.Medium,
          )
        }
        Button(
          onClick = onConfirm,
          enabled = confirmEnabled,
          shape = CircleShape,
          colors =
            ButtonDefaults.buttonColors(
              containerColor = colors.primaryAction,
              contentColor = colors.onPrimaryAction,
              disabledContainerColor = colors.hairline,
              disabledContentColor = colors.textMuted,
            ),
          modifier = Modifier.weight(1.25f).height(50.dp),
        ) {
          Text(
            text = confirmLabel,
            fontSize = 15.sp,
            fontWeight = FontWeight.SemiBold,
          )
        }
      }
    }
  }
}

@Composable
private fun SettingsToggleRow(
  title: String,
  subtitle: String,
  checked: Boolean,
  enabled: Boolean = true,
  onCheckedChange: (Boolean) -> Unit,
) {
  val colors = DeckPalette.colors
  Row(
    modifier =
      Modifier
        .fillMaxWidth()
        .clickable(
          interactionSource = remember { MutableInteractionSource() },
          indication = null,
          enabled = enabled,
        ) { onCheckedChange(!checked) }
        .padding(horizontal = 16.dp, vertical = 14.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    Column(
      modifier = Modifier.weight(1f),
      verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
      Text(
        text = title,
        fontSize = 15.sp,
        fontWeight = FontWeight.Medium,
        color = if (enabled) colors.textPrimary else colors.textMuted,
      )
      Text(
        text = subtitle,
        fontSize = 12.sp,
        color = colors.textSecondary,
      )
    }
    Switch(
      checked = checked,
      onCheckedChange = if (enabled) onCheckedChange else null,
      enabled = enabled,
      colors =
        SwitchDefaults.colors(
          checkedThumbColor = Color.White,
          checkedTrackColor = colors.coral,
          checkedBorderColor = colors.coral,
          uncheckedThumbColor = Color.White,
          uncheckedTrackColor = colors.hairline,
        ),
    )
  }
}

@Composable
private fun HairlineDivider() {
  val colors = DeckPalette.colors
  Box(
    modifier =
      Modifier
        .fillMaxWidth()
        .padding(horizontal = 16.dp)
        .height(1.dp)
        .background(colors.hairline),
  )
}

private val SettingsChevronRightIcon: ImageVector by lazy {
  ImageVector.Builder(
    name = "SettingsChevronRight",
    defaultWidth = 24.dp,
    defaultHeight = 24.dp,
    viewportWidth = 24f,
    viewportHeight = 24f,
  ).apply {
    path(
      stroke = SolidColor(Color.Black),
      strokeLineWidth = 1.8f,
      strokeLineCap = StrokeCap.Round,
      strokeLineJoin = StrokeJoin.Round,
    ) {
      moveTo(9f, 6f)
      lineTo(15f, 12f)
      lineTo(9f, 18f)
    }
  }.build()
}

@OptIn(ExperimentalTextApi::class)
private val SettingsProWideFont =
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

@OptIn(ExperimentalTextApi::class)
private val SettingsProHeadlineWideFont =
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

@Composable
private fun SettingsProBannerCard(onClick: () -> Unit) {
  val colors = DeckPalette.colors
  val isPreview = LocalInspectionMode.current
  val shimmerTransition = rememberInfiniteTransition(label = "pro_banner_shimmer")
  val animatedSweep by
    shimmerTransition.animateFloat(
      initialValue = 0f,
      targetValue = 1f,
      animationSpec =
        infiniteRepeatable(
          animation =
            keyframes {
              durationMillis = 3600
              0f at 0 using FastOutSlowInEasing
              1f at 1350
              1f at 3600
            },
          repeatMode = RepeatMode.Restart,
        ),
      label = "pro_sheen_sweep",
    )
  // Pin mid-sweep in previews so the static snapshot shows the metallic sheen
  val sweepProgress = if (isPreview) 0.44f else animatedSweep
  val isSweeping = sweepProgress in 0.01f..0.99f

  val bannerBrush =
    if (colors.isDark) {
      Brush.verticalGradient(listOf(Color(0xFF212128), Color(0xFF16161C)))
    } else {
      Brush.verticalGradient(listOf(Color(0xFF151519), Color(0xFF0B0B0E)))
    }
  val stickerBrush =
    Brush.linearGradient(
      colors =
        listOf(
          Color(0xFFFFFFFF),
          Color(0xFFD8E6FF),
          Color(0xFFF6D4FF),
          Color(0xFFFFEDC2),
          Color(0xFFD6FAEE),
        ),
      start = Offset(0f, 0f),
      end = Offset(130f, 65f),
    )

  Box(
    modifier =
      Modifier
        .fillMaxWidth()
        .shadow(
          elevation = if (colors.isDark) 18.dp else 16.dp,
          shape = RoundedCornerShape(18.dp),
          ambientColor = if (colors.isDark) Color(0x66000000) else Color(0x28000000),
          spotColor = if (colors.isDark) Color(0x88000000) else Color(0x40000000),
        )
        .clip(RoundedCornerShape(18.dp))
        .background(bannerBrush)
        .clickable(
          interactionSource = remember { MutableInteractionSource() },
          indication = null,
          onClick = onClick,
        ),
  ) {
    // Smooth feathered metallic shimmer sweep across dark hardware surface (calm 3.6s rhythm)
    Canvas(modifier = Modifier.matchParentSize()) {
      val w = size.width
      val h = size.height

      if (isSweeping) {
        val bandW = w * 0.44f
        val slantX = h * 0.52f
        val centerX = -bandW + (w + bandW * 2f + slantX) * sweepProgress
        val sheenBrush =
          Brush.linearGradient(
            colorStops =
              arrayOf(
                0f to Color.Transparent,
                0.30f to Color.White.copy(alpha = 0.045f),
                0.50f to Color.White.copy(alpha = 0.16f),
                0.70f to Color.White.copy(alpha = 0.045f),
                1f to Color.Transparent,
              ),
            start = Offset(centerX - bandW * 0.5f, 0f),
            end = Offset(centerX + bandW * 0.5f - slantX, h),
          )
        drawRect(brush = sheenBrush)

        // Subtle specular glint along the top edge as light crosses
        val glintAlpha = kotlin.math.sin(sweepProgress * Math.PI).toFloat().coerceIn(0f, 1f) * 0.22f
        drawLine(
          brush =
            Brush.horizontalGradient(
              colorStops =
                arrayOf(
                  0f to Color.Transparent,
                  0.5f to Color.White.copy(alpha = glintAlpha),
                  1f to Color.Transparent,
                ),
              startX = centerX - bandW * 0.6f,
              endX = centerX + bandW * 0.6f,
            ),
          start = Offset(0f, 1.dp.toPx()),
          end = Offset(w, 1.dp.toPx()),
          strokeWidth = 1.dp.toPx(),
        )
      }
    }

    Row(
      modifier =
        Modifier
          .fillMaxWidth()
          .padding(horizontal = 16.dp, vertical = 14.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      // Compact die-cut mirror-chrome PRO sticker (no background card or wallet artwork)
      Box(
        modifier =
          Modifier
            .graphicsLayer { rotationZ = -6f }
            .shadow(
              elevation = 7.dp,
              shape = RoundedCornerShape(7.dp),
              ambientColor = Color(0x55000000),
              spotColor = Color(0x80000000),
            )
            .clip(RoundedCornerShape(7.dp))
            .background(stickerBrush),
        contentAlignment = Alignment.Center,
      ) {
        Canvas(modifier = Modifier.matchParentSize()) {
          val w = size.width
          val h = size.height
          val stickerSweepT = ((sweepProgress - 0.05f) / 0.42f).coerceIn(0f, 1f)
          val xLead = if (isSweeping && sweepProgress < 0.55f) -w * 0.35f + w * 1.7f * stickerSweepT else w * 0.24f
          val streakW = w * 0.28f
          val streak =
            Path().apply {
              moveTo(xLead, 0f)
              lineTo(xLead + streakW, 0f)
              lineTo(xLead + streakW - w * 0.24f, h)
              lineTo(xLead - w * 0.24f, h)
              close()
            }
          drawPath(
            path = streak,
            color = Color.White.copy(alpha = if (isSweeping && sweepProgress < 0.55f) 0.72f else 0.55f),
          )
          drawLine(
            color = Color.White.copy(alpha = 0.90f),
            start = Offset(4f, 1.4f),
            end = Offset(w - 4f, 1.4f),
            strokeWidth = 1.6f,
            cap = StrokeCap.Round,
          )
        }
        Row(
          modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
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
            drawPath(star, color = Color(0xFF0E0E12))
          }
          Text(
            text = "PRO",
            fontFamily = SettingsProWideFont,
            fontSize = 10.5.sp,
            fontWeight = FontWeight.ExtraBold,
            letterSpacing = 0.8.sp,
            color = Color(0xFF0E0E12),
          )
        }
      }

      Text(
        text = "Upgrade to Pro",
        fontFamily = SettingsProHeadlineWideFont,
        fontSize = 16.5.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = 0.2.sp,
        color = Color(0xFFF9F9FB),
        modifier = Modifier.weight(1f),
      )

      Icon(
        imageVector = DeckIcons.ArrowRight,
        contentDescription = null,
        tint = Color.White.copy(alpha = 0.72f),
        modifier = Modifier.size(16.dp),
      )
    }
  }
}
