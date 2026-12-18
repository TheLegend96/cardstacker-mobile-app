package com.deck.wallet.ui.screens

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.deck.wallet.model.AppSettings
import com.deck.wallet.model.ThemePreference
import com.deck.wallet.ui.theme.DeckIcons
import com.deck.wallet.ui.theme.DeckPalette

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsSheet(
  settings: AppSettings,
  hasCards: Boolean,
  biometricAvailable: Boolean,
  onUpdateSettings: (AppSettings) -> Unit,
  onLoadSampleDeck: () -> Unit,
  onClearAllCards: () -> Unit,
  onDismiss: () -> Unit,
) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  val colors = DeckPalette.colors
  var confirmClear by remember { mutableStateOf(false) }

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    containerColor = colors.surface,
    contentColor = colors.textPrimary,
    dragHandle = {
      Box(
        modifier =
          Modifier
            .padding(vertical = 12.dp)
            .width(36.dp)
            .height(4.dp)
            .clip(RoundedCornerShape(4.dp))
            .background(colors.hairline.copy(alpha = 0.24f)),
      )
    },
  ) {
    Column(
      modifier =
        Modifier
          .fillMaxWidth()
          .verticalScroll(rememberScrollState())
          .padding(horizontal = 20.dp)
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
          style = MaterialTheme.typography.headlineMedium,
          color = colors.textPrimary,
        )
        Box(
          modifier =
            Modifier
              .size(36.dp)
              .clip(RoundedCornerShape(10.dp))
              .background(colors.raised)
              .clickable(onClick = onDismiss),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = DeckIcons.Close,
            contentDescription = "Close",
            tint = colors.textPrimary,
            modifier = Modifier.size(18.dp),
          )
        }
      }

      Text(
        text = "Picture-in-Picture & security",
        style = MaterialTheme.typography.labelMedium,
        color = colors.textSecondary,
      )

      Column(
        modifier =
          Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(colors.raised)
            .border(1.dp, colors.hairline, RoundedCornerShape(14.dp)),
      ) {
        SettingsToggleRow(
          title = "Auto-enter PiP on switch",
          subtitle = "Float into Picture-in-Picture automatically if you leave while card details are open",
          checked = settings.autoPipOnDetails,
          onCheckedChange = { onUpdateSettings(settings.copy(autoPipOnDetails = it)) },
        )
        HairlineDivider()
        SettingsToggleRow(
          title = "Mask numbers in deck",
          subtitle = "Keep full numbers hidden until you tap Show or open PiP",
          checked = settings.maskNumbersByDefault,
          onCheckedChange = { onUpdateSettings(settings.copy(maskNumbersByDefault = it)) },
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
          title = "Block screenshots",
          subtitle = "Enable FLAG_SECURE so screen recorders and snapshots capture blank",
          checked = settings.blockScreenshots,
          onCheckedChange = { onUpdateSettings(settings.copy(blockScreenshots = it)) },
        )
      }

      Text(
        text = "Appearance",
        style = MaterialTheme.typography.labelMedium,
        color = colors.textSecondary,
      )

      Row(
        modifier =
          Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(colors.raised)
            .padding(4.dp),
      ) {
        ThemePreference.entries.forEach { option ->
          val selected = settings.themePreference == option
          Box(
            modifier =
              Modifier
                .weight(1f)
                .height(36.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(if (selected) colors.surface else Color.Transparent)
                .clickable { onUpdateSettings(settings.copy(themePreference = option)) },
            contentAlignment = Alignment.Center,
          ) {
            Text(
              text = option.label,
              color = if (selected) colors.textPrimary else colors.textMuted,
              style = MaterialTheme.typography.labelLarge,
            )
          }
        }
      }

      Text(
        text = "Data",
        style = MaterialTheme.typography.labelMedium,
        color = colors.textSecondary,
      )

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Box(
          modifier =
            Modifier
              .weight(1f)
              .height(44.dp)
              .clip(RoundedCornerShape(12.dp))
              .background(colors.raised)
              .border(1.dp, colors.hairline, RoundedCornerShape(12.dp))
              .clickable {
                onLoadSampleDeck()
                onDismiss()
              },
          contentAlignment = Alignment.Center,
        ) {
          Text(
            text = "Load sample cards",
            color = colors.textPrimary,
            style = MaterialTheme.typography.labelLarge,
          )
        }

        if (hasCards) {
          Box(
            modifier =
              Modifier
                .weight(1f)
                .height(44.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(colors.negative.copy(alpha = 0.10f))
                .clickable { confirmClear = true },
            contentAlignment = Alignment.Center,
          ) {
            Text(
              text = "Clear all",
              color = colors.negative,
              style = MaterialTheme.typography.labelLarge,
            )
          }
        }
      }
    }
  }

  if (confirmClear) {
    AlertDialog(
      onDismissRequest = { confirmClear = false },
      containerColor = colors.surface,
      titleContentColor = colors.textPrimary,
      textContentColor = colors.textSecondary,
      title = { Text("Clear all saved cards?") },
      text = { Text("This wipes every card from your local encrypted vault.") },
      confirmButton = {
        TextButton(onClick = {
          confirmClear = false
          onClearAllCards()
          onDismiss()
        }) {
          Text("Clear all", color = colors.negative)
        }
      },
      dismissButton = {
        TextButton(onClick = { confirmClear = false }) {
          Text("Cancel", color = colors.textSecondary)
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
  val colors = DeckPalette.colors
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
        color = if (enabled) colors.textPrimary else colors.textMuted,
        style = MaterialTheme.typography.titleMedium,
      )
      Text(
        text = subtitle,
        color = colors.textMuted,
        style = MaterialTheme.typography.labelSmall,
      )
    }
    Switch(
      checked = checked,
      onCheckedChange = onCheckedChange,
      enabled = enabled,
      colors =
        SwitchDefaults.colors(
          checkedThumbColor = colors.onAccent,
          checkedTrackColor = colors.accent,
          uncheckedThumbColor = colors.textSecondary,
          uncheckedTrackColor = colors.surface,
          uncheckedBorderColor = colors.hairline,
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
        .height(1.dp)
        .background(DeckPalette.colors.hairline),
  )
}
