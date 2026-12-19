package com.deck.wallet.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.deck.wallet.model.AppSettings
import com.deck.wallet.model.CardItem
import com.deck.wallet.ui.theme.DeckHaptics
import com.deck.wallet.ui.theme.DeckIcons
import kotlinx.coroutines.launch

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
  val context = LocalContext.current
  val view = LocalView.current
  val scope = rememberCoroutineScope()
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

  var confirmClear by remember { mutableStateOf(false) }
  val holdProgress = remember { Animatable(0f) }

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

      Column(
        modifier =
          Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(Color(0xFFF5F5F7)),
      ) {
        SettingsToggleRow(
          title = "Auto-clear clipboard",
          subtitle = "Clears copied card numbers after 45s",
          checked = settings.autoClearClipboard,
          onCheckedChange = { onUpdateSettings(settings.copy(autoClearClipboard = it)) },
        )
        HairlineDivider()
        SettingsToggleRow(
          title = "Float on app switch",
          subtitle = "Floats card over apps when you leave",
          checked = settings.autoPipOnDetails,
          onCheckedChange = { onUpdateSettings(settings.copy(autoPipOnDetails = it)) },
        )
        HairlineDivider()
        SettingsToggleRow(
          title = "Lock with fingerprint or PIN",
          subtitle =
            if (biometricAvailable) "Requires phone unlock to open"
            else "Set a phone lock in Settings first",
          checked = settings.requireBiometric,
          enabled = biometricAvailable,
          onCheckedChange = { onUpdateSettings(settings.copy(requireBiometric = it)) },
        )
        HairlineDivider()
        SettingsToggleRow(
          title = "Hide in screenshots",
          subtitle = "Keeps card hidden in screen captures",
          checked = settings.blockScreenshots,
          onCheckedChange = { onUpdateSettings(settings.copy(blockScreenshots = it)) },
        )
        HairlineDivider()
        SettingsToggleRow(
          title = "Haptic feedback",
          subtitle = "Feel subtle vibrations on scroll & actions",
          checked = settings.enableHaptics,
          onCheckedChange = { onUpdateSettings(settings.copy(enableHaptics = it)) },
        )
        HairlineDivider()
        SettingsToggleRow(
          title = "Sound effects",
          subtitle = "Play subtle audio on scroll & card burn",
          checked = settings.enableSoundEffects,
          onCheckedChange = { onUpdateSettings(settings.copy(enableSoundEffects = it)) },
        )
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
