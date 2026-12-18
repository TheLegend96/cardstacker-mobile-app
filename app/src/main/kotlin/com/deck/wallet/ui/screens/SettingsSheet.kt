package com.deck.wallet.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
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
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.deck.wallet.data.DeckBackupHelper
import com.deck.wallet.model.AppSettings
import com.deck.wallet.model.CardItem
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
  onImportCards: (List<CardItem>) -> Unit,
  onLoadSampleDeck: () -> Unit,
  onClearAllCards: () -> Unit,
  onDismiss: () -> Unit,
) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

  var confirmClear by remember { mutableStateOf(false) }
  var pendingExportPassphrase by remember { mutableStateOf<String?>(null) }
  var pendingImportUri by remember { mutableStateOf<Uri?>(null) }
  var showExportPrompt by remember { mutableStateOf(false) }
  var passphraseInput by remember { mutableStateOf("") }
  var backupMessage by remember { mutableStateOf<String?>(null) }
  var backupError by remember { mutableStateOf<String?>(null) }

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
            .onFailure {
              backupMessage = null
              backupError = it.message ?: "Backup export failed"
            }
        }
      }
    }

  val importLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
      if (uri != null) {
        passphraseInput = ""
        pendingImportUri = uri
      }
    }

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

      Text(
        text = "Picture-in-Picture & security",
        fontSize = 12.sp,
        fontWeight = FontWeight.Medium,
        color = Color(0xFF69696E),
      )

      Column(
        modifier =
          Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(Color(0xFFF5F5F7)),
      ) {
        SettingsToggleRow(
          title = "Auto-clear clipboard (45s)",
          subtitle = "Wipes copied 16-digit card numbers from Android clipboard after 45 seconds",
          checked = settings.autoClearClipboard,
          onCheckedChange = { onUpdateSettings(settings.copy(autoClearClipboard = it)) },
        )
        HairlineDivider()
        SettingsToggleRow(
          title = "Auto-enter PiP on switch",
          subtitle = "Float into Picture-in-Picture automatically if you leave while card details are open",
          checked = settings.autoPipOnDetails,
          onCheckedChange = { onUpdateSettings(settings.copy(autoPipOnDetails = it)) },
        )
        HairlineDivider()
        SettingsToggleRow(
          title = "Require biometric / PIN on open",
          subtitle =
            if (biometricAvailable) "Lock Deck behind fingerprint, face, or device PIN"
            else "Set a screen lock in Android Settings to enable",
          checked = settings.requireBiometric,
          enabled = biometricAvailable,
          onCheckedChange = { onUpdateSettings(settings.copy(requireBiometric = it)) },
        )
        HairlineDivider()
        SettingsToggleRow(
          title = "Block screenshots & recents preview",
          subtitle = "Enable FLAG_SECURE so screen recorders and app switcher previews stay blank",
          checked = settings.blockScreenshots,
          onCheckedChange = { onUpdateSettings(settings.copy(blockScreenshots = it)) },
        )
      }

      Text(
        text = "Encrypted backup (.deck)",
        fontSize = 12.sp,
        fontWeight = FontWeight.Medium,
        color = Color(0xFF69696E),
      )

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Box(
          modifier =
            Modifier
              .weight(1f)
              .height(44.dp)
              .clip(RoundedCornerShape(12.dp))
              .background(Color(0xFFF5F5F7))
              .border(1.dp, Color(0xFFE5E5E8), RoundedCornerShape(12.dp))
              .clickable(enabled = cards.isNotEmpty()) {
                passphraseInput = ""
                backupError = null
                backupMessage = null
                showExportPrompt = true
              },
          contentAlignment = Alignment.Center,
        ) {
          Text(
            text = "Export .deck",
            color = if (cards.isNotEmpty()) Color(0xFF101012) else Color(0xFF9A9AA0),
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
          )
        }

        Box(
          modifier =
            Modifier
              .weight(1f)
              .height(44.dp)
              .clip(RoundedCornerShape(12.dp))
              .background(Color(0xFFF5F5F7))
              .border(1.dp, Color(0xFFE5E5E8), RoundedCornerShape(12.dp))
              .clickable {
                backupError = null
                backupMessage = null
                importLauncher.launch(arrayOf("*/*"))
              },
          contentAlignment = Alignment.Center,
        ) {
          Text(
            text = "Import .deck",
            color = Color(0xFF101012),
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
          )
        }
      }

      if (backupMessage != null) {
        Text(text = backupMessage!!, color = Color(0xFF1F6B3A), fontSize = 13.sp, fontWeight = FontWeight.Medium)
      }
      if (backupError != null) {
        Text(text = backupError!!, color = Color(0xFFA42C3C), fontSize = 13.sp, fontWeight = FontWeight.Medium)
      }

      Text(
        text = "Deck data",
        fontSize = 12.sp,
        fontWeight = FontWeight.Medium,
        color = Color(0xFF69696E),
      )

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Box(
          modifier =
            Modifier
              .weight(1f)
              .height(44.dp)
              .clip(RoundedCornerShape(12.dp))
              .background(Color(0xFFF5F5F7))
              .clickable {
                onLoadSampleDeck()
                onDismiss()
              },
          contentAlignment = Alignment.Center,
        ) {
          Text(
            text = "Load demo cards",
            color = Color(0xFF101012),
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
          )
        }

        if (cards.isNotEmpty()) {
          Box(
            modifier =
              Modifier
                .weight(1f)
                .height(44.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(Color(0xFFFEF2F2))
                .clickable { confirmClear = true },
            contentAlignment = Alignment.Center,
          ) {
            Text(
              text = "Clear all",
              color = Color(0xFFB91C1C),
              fontSize = 13.sp,
              fontWeight = FontWeight.SemiBold,
            )
          }
        }
      }
    }
  }

  if (showExportPrompt) {
    AlertDialog(
      onDismissRequest = { showExportPrompt = false },
      containerColor = Color.White,
      title = { Text("Encrypt backup") },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Text("Choose a passphrase (min 4 characters) to protect your cards.")
          OutlinedTextField(
            value = passphraseInput,
            onValueChange = { passphraseInput = it },
            singleLine = true,
            visualTransformation = PasswordVisualTransformation(),
            placeholder = { Text("Passphrase") },
          )
        }
      },
      confirmButton = {
        TextButton(
          enabled = passphraseInput.length >= 4,
          onClick = {
            pendingExportPassphrase = passphraseInput
            showExportPrompt = false
            exportLauncher.launch("cardstacker_backup.deck")
          },
        ) {
          Text("Save file", color = Color(0xFF101012))
        }
      },
      dismissButton = {
        TextButton(onClick = { showExportPrompt = false }) {
          Text("Cancel", color = Color(0xFF69696E))
        }
      },
    )
  }

  if (pendingImportUri != null) {
    AlertDialog(
      onDismissRequest = { pendingImportUri = null },
      containerColor = Color.White,
      title = { Text("Decrypt backup") },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Text("Enter the passphrase used when exporting this .deck file.")
          OutlinedTextField(
            value = passphraseInput,
            onValueChange = { passphraseInput = it },
            singleLine = true,
            visualTransformation = PasswordVisualTransformation(),
            placeholder = { Text("Passphrase") },
          )
        }
      },
      confirmButton = {
        TextButton(
          enabled = passphraseInput.isNotEmpty(),
          onClick = {
            val uri = pendingImportUri ?: return@TextButton
            val pass = passphraseInput
            pendingImportUri = null
            scope.launch {
              val res =
                withContext(Dispatchers.IO) {
                  runCatching {
                    val text =
                      context.contentResolver.openInputStream(uri)?.use { it.readBytes().toString(Charsets.UTF_8) }
                        ?: error("Could not read backup file")
                    DeckBackupHelper.decryptBackup(text, pass).getOrThrow()
                  }
                }
              res
                .onSuccess { restored ->
                  onImportCards(restored)
                  backupError = null
                  backupMessage = "Restored ${restored.size} cards"
                }
                .onFailure {
                  backupMessage = null
                  backupError = "Wrong passphrase or invalid .deck backup"
                }
            }
          },
        ) {
          Text("Restore", color = Color(0xFF101012))
        }
      },
      dismissButton = {
        TextButton(onClick = { pendingImportUri = null }) {
          Text("Cancel", color = Color(0xFF69696E))
        }
      },
    )
  }

  if (confirmClear) {
    AlertDialog(
      onDismissRequest = { confirmClear = false },
      containerColor = Color.White,
      title = { Text("Clear all saved cards?") },
      text = { Text("This wipes every card from your local encrypted vault.") },
      confirmButton = {
        TextButton(onClick = {
          confirmClear = false
          onClearAllCards()
          onDismiss()
        }) {
          Text("Clear all", color = Color(0xFFDC2626))
        }
      },
      dismissButton = {
        TextButton(onClick = { confirmClear = false }) {
          Text("Cancel", color = Color(0xFF545455))
        }
      },
    )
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
        .clickable(enabled = enabled) { onCheckedChange(!checked) }
        .padding(horizontal = 16.dp, vertical = 12.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
      Text(
        text = title,
        color = if (enabled) Color(0xFF101012) else Color(0xFF9A9AA0),
        fontSize = 14.sp,
        fontWeight = FontWeight.Medium,
      )
      Text(
        text = subtitle,
        color = Color(0xFF69696E),
        fontSize = 12.sp,
      )
    }
    Switch(
      checked = checked,
      onCheckedChange = onCheckedChange,
      enabled = enabled,
      colors =
        SwitchDefaults.colors(
          checkedThumbColor = Color.White,
          checkedTrackColor = Color(0xFF101012),
          uncheckedThumbColor = Color(0xFF69696E),
          uncheckedTrackColor = Color.White,
          uncheckedBorderColor = Color(0xFFD6D6DC),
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
        .background(Color(0xFFE5E5E8)),
  )
}
