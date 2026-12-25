package com.deck.wallet.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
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
import com.deck.wallet.ui.theme.DeckHaptics
import com.deck.wallet.ui.theme.DeckIcons
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsSheet(
  settings: AppSettings,
  cards: List<CardItem>,
  biometricAvailable: Boolean,
  onUpdateSettings: (AppSettings) -> Unit,
  onImportCards: (List<CardItem>) -> Unit = {},
  onReplayOnboarding: () -> Unit,
  onClearAllCards: () -> Unit,
  onDismiss: () -> Unit,
) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    containerColor = Color.White,
    contentColor = Color(0xFF101012),
    shape = RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp),
    dragHandle = {
      Box(
        modifier =
          Modifier
            .padding(vertical = 12.dp)
            .width(38.dp)
            .height(4.dp)
            .clip(CircleShape)
            .background(Color(0xFFD6D6D6)),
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
      onClearAllCards = onClearAllCards,
      onDismiss = onDismiss,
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
  onClearAllCards: () -> Unit,
  onDismiss: () -> Unit,
  initialShowExportSheet: Boolean = false,
) {
  val context = LocalContext.current
  val view = LocalView.current
  val scope = rememberCoroutineScope()

  var confirmClear by remember { mutableStateOf(false) }
  var pendingExportPassphrase by remember { mutableStateOf<String?>(null) }
  var pendingImportUri by remember { mutableStateOf<Uri?>(null) }
  var showExportPrompt by remember { mutableStateOf(initialShowExportSheet) }
  var passphraseInput by remember { mutableStateOf("") }
  var revealPassphrase by remember { mutableStateOf(false) }
  var backupMessage by remember { mutableStateOf<String?>(null) }
  var backupError by remember { mutableStateOf<String?>(null) }
  val holdProgress = remember { Animatable(0f) }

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

  Column(
    modifier =
      Modifier
        .fillMaxWidth()
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 24.dp)
        .padding(bottom = 24.dp)
        .navigationBarsPadding(),
    verticalArrangement = Arrangement.spacedBy(16.dp),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Text(
        text = "Settings",
        fontSize = 24.sp,
        fontWeight = FontWeight.SemiBold,
        color = Color(0xFF101012),
      )
      Box(
        modifier =
          Modifier
            .size(38.dp)
            .clip(CircleShape)
            .background(Color(0xFFF1F1F4))
            .clickable(onClick = onDismiss),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = DeckIcons.Close,
          contentDescription = "Close",
          tint = Color(0xFF101012),
          modifier = Modifier.size(16.dp),
        )
      }
    }

    SettingsSectionGroup(title = "Appearance") {
      SettingsCardLayoutRow(
        selectedMode = settings.viewMode,
        onSelectMode = { mode ->
          onUpdateSettings(settings.copy(viewMode = mode))
        },
      )
    }

    SettingsSectionGroup(title = "Checkout & clipboard") {
      SettingsToggleRow(
        title = "Float on app switch",
        subtitle = "Opens floating card when switching apps",
        checked = settings.autoPipOnDetails,
        onCheckedChange = { onUpdateSettings(settings.copy(autoPipOnDetails = it)) },
      )
      HairlineDivider()
      SettingsToggleRow(
        title = "Auto-clear clipboard",
        subtitle = "Wipes copied card numbers after 45s",
        checked = settings.autoClearClipboard,
        onCheckedChange = { onUpdateSettings(settings.copy(autoClearClipboard = it)) },
      )
    }

    SettingsSectionGroup(title = "Security & privacy") {
      SettingsToggleRow(
        title = "Lock with fingerprint or PIN",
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
        subtitle = "Block screenshots and recent app previews",
        checked = settings.blockScreenshots,
        onCheckedChange = { onUpdateSettings(settings.copy(blockScreenshots = it)) },
      )
    }

    SettingsSectionGroup(title = "Touch & audio") {
      SettingsToggleRow(
        title = "Haptic feedback",
        subtitle = "Subtle vibrations on scroll and actions",
        checked = settings.enableHaptics,
        onCheckedChange = { onUpdateSettings(settings.copy(enableHaptics = it)) },
      )
      HairlineDivider()
      SettingsToggleRow(
        title = "Sound effects",
        subtitle = "Subtle audio cues on scroll and card delete",
        checked = settings.enableSoundEffects,
        onCheckedChange = { onUpdateSettings(settings.copy(enableSoundEffects = it)) },
      )
    }

    Column(
      modifier = Modifier.fillMaxWidth(),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      SettingsSectionGroup(title = "Backup & data") {
        SettingsActionRow(
          title = "Export cards",
          subtitle =
            if (cards.isEmpty()) "Add at least one card to export"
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
          color = Color(0xFF16A34A),
          fontSize = 13.sp,
          fontWeight = FontWeight.Medium,
          modifier = Modifier.padding(horizontal = 4.dp),
        )
      }
      if (backupError != null) {
        Text(
          text = backupError!!,
          color = Color(0xFFDC2626),
          fontSize = 13.sp,
          fontWeight = FontWeight.Medium,
          modifier = Modifier.padding(horizontal = 4.dp),
        )
      }
    }

      if (cards.isEmpty()) {
        Box(
          modifier =
            Modifier
              .fillMaxWidth()
              .height(48.dp)
              .clip(RoundedCornerShape(14.dp))
              .background(Color(0xFFF5F5F7))
              .clickable {
                onReplayOnboarding()
                onDismiss()
              },
          contentAlignment = Alignment.Center,
        ) {
          Text(
            text = "Replay welcome guide",
            color = Color(0xFF101012),
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
          )
        }
      } else {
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
              .background(Color(0xFFFEF2F2))
              .pointerInput(cards.size) {
                awaitEachGesture {
                  awaitFirstDown(requireUnconsumed = false)
                  val fillJob =
                    scope.launch {
                      holdProgress.animateTo(
                        targetValue = 1f,
                        animationSpec = tween(durationMillis = 1150, easing = LinearEasing),
                      )
                      DeckHaptics.playBurnIgnite(context, view)
                      confirmClear = true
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
            text =
              when {
                fill > 0.62f -> "Burning..."
                fill > 0.04f -> "Keep holding..."
                else -> "Hold to clear all cards"
              },
            color = if (fill > 0.42f) Color.White else Color(0xFFB91C1C),
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
          )
        }
      }
    }

  if (showExportPrompt) {
    BackupPassphraseSheet(
      title = "Export encrypted backup",
      subtitle = "Set a passphrase of at least 4 characters. You will need it to restore on another phone.",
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
      containerColor = Color.White,
      contentColor = Color(0xFF101012),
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
          color = Color(0xFF101012),
        )
        Text(
          text = "This will remove all ${cards.size} cards from your phone.",
          fontSize = 14.sp,
          color = Color(0xFF69696E),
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
                .background(Color(0xFFF1F1F4))
                .clickable {
                  confirmClear = false
                  scope.launch { holdProgress.snapTo(0f) }
                },
            contentAlignment = Alignment.Center,
          ) {
            Text(
              text = "Cancel",
              color = Color(0xFF101012),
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
private fun SettingsActionRow(
  title: String,
  subtitle: String,
  enabled: Boolean,
  onClick: () -> Unit,
) {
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
        color = if (enabled) Color(0xFF101012) else Color(0xFF9A9AA0),
      )
      Text(
        text = subtitle,
        fontSize = 12.sp,
        color = Color(0xFF69696E),
      )
    }
    Icon(
      imageVector = DeckIcons.ArrowRight,
      contentDescription = null,
      tint = if (enabled) Color(0xFF69696E) else Color(0xFFC4C4CA),
      modifier = Modifier.size(16.dp),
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

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    containerColor = Color.White,
    contentColor = Color(0xFF101012),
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
        color = Color(0xFF101012),
      )
      Text(
        text = subtitle,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        color = Color(0xFF69696E),
      )
      Row(
        modifier =
          Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(Color(0xFFF5F5F7))
            .border(1.dp, Color(0x12000000), RoundedCornerShape(14.dp))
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
          textStyle = TextStyle(color = Color(0xFF101012), fontSize = 16.sp, fontWeight = FontWeight.Medium),
          cursorBrush = SolidColor(Color(0xFF101012)),
          modifier = Modifier.weight(1f),
          decorationBox = { inner ->
            if (passphrase.isEmpty()) {
              Text("Passphrase", color = Color(0xFF919198), fontSize = 16.sp)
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
            tint = Color(0xFF69696E),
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
              .background(Color(0xFFF1F1F4))
              .clickable(onClick = onDismiss),
          contentAlignment = Alignment.Center,
        ) {
          Text(
            text = "Cancel",
            color = Color(0xFF101012),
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
              containerColor = Color(0xFF101012),
              contentColor = Color.White,
              disabledContainerColor = Color(0xFFE5E5EA),
              disabledContentColor = Color(0xFF919198),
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
private fun SettingsSectionGroup(
  title: String,
  content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit,
) {
  Column(
    modifier = Modifier.fillMaxWidth(),
    verticalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    Text(
      text = title,
      fontSize = 13.sp,
      fontWeight = FontWeight.Medium,
      color = Color(0xFF69696E),
      modifier = Modifier.padding(horizontal = 4.dp),
    )
    Column(
      modifier =
        Modifier
          .fillMaxWidth()
          .clip(RoundedCornerShape(16.dp))
          .background(Color(0xFFF5F5F7)),
      content = content,
    )
  }
}

@Composable
private fun SettingsCardLayoutRow(
  selectedMode: com.deck.wallet.model.DeckViewMode,
  onSelectMode: (com.deck.wallet.model.DeckViewMode) -> Unit,
) {
  val haptics = androidx.compose.ui.platform.LocalHapticFeedback.current
  Column(
    modifier =
      Modifier
        .fillMaxWidth()
        .padding(horizontal = 16.dp, vertical = 14.dp),
    verticalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
      Text(
        text = "Card layout",
        fontSize = 15.sp,
        fontWeight = FontWeight.Medium,
        color = Color(0xFF101012),
      )
      Text(
        text = "Choose how cards appear on your home screen",
        fontSize = 12.sp,
        color = Color(0xFF69696E),
      )
    }
    Row(
      modifier =
        Modifier
          .fillMaxWidth()
          .clip(RoundedCornerShape(12.dp))
          .background(Color(0xFFE7E7EC))
          .padding(4.dp),
      horizontalArrangement = Arrangement.spacedBy(4.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      com.deck.wallet.model.DeckViewMode.entries.forEach { mode ->
        val selected = mode == selectedMode
        val pillBg by
          androidx.compose.animation.animateColorAsState(
            targetValue = if (selected) Color.White else Color.Transparent,
            label = "layout_pill_bg",
          )
        val contentTint by
          androidx.compose.animation.animateColorAsState(
            targetValue = if (selected) Color(0xFF101012) else Color(0xFF69696E),
            label = "layout_pill_tint",
          )
        val icon =
          when (mode) {
            com.deck.wallet.model.DeckViewMode.STACK -> com.deck.wallet.ui.theme.DeckIcons.StackLayers
            com.deck.wallet.model.DeckViewMode.GRID -> com.deck.wallet.ui.theme.DeckIcons.GridTiles
            com.deck.wallet.model.DeckViewMode.LIST -> com.deck.wallet.ui.theme.DeckIcons.ListRows
          }
        Row(
          modifier =
            Modifier
              .weight(1f)
              .height(36.dp)
              .clip(RoundedCornerShape(8.dp))
              .background(pillBg)
              .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
              ) {
                if (!selected) {
                  haptics.performHapticFeedback(
                    androidx.compose.ui.hapticfeedback.HapticFeedbackType.TextHandleMove,
                  )
                  onSelectMode(mode)
                }
              },
          horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          androidx.compose.material3.Icon(
            imageVector = icon,
            contentDescription = null,
            tint = contentTint,
            modifier = Modifier.size(16.dp),
          )
          Text(
            text = mode.label,
            fontSize = 13.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            color = contentTint,
            maxLines = 1,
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
        color = if (enabled) Color(0xFF101012) else Color(0xFF9A9AA0),
      )
      Text(
        text = subtitle,
        fontSize = 12.sp,
        color = Color(0xFF69696E),
      )
    }
    Switch(
      checked = checked,
      onCheckedChange = if (enabled) onCheckedChange else null,
      enabled = enabled,
      colors =
        SwitchDefaults.colors(
          checkedThumbColor = Color.White,
          checkedTrackColor = Color(0xFF101012),
          uncheckedThumbColor = Color.White,
          uncheckedTrackColor = Color(0xFFD1D1D6),
        ),
    )
  }
}

@Composable
private fun HairlineDivider() {
  Box(
    modifier =
      Modifier
        .fillMaxWidth()
        .padding(horizontal = 16.dp)
        .height(1.dp)
        .background(Color(0xFFE5E5EA)),
  )
}
