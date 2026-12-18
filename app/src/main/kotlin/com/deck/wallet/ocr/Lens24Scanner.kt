package com.deck.wallet.ocr

import android.content.Context
import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import com.deck.wallet.model.ScannedCardDraft
import lens24.intent.ScanCardCallback
import lens24.intent.ScanCardIntent

/**
 * Wrapper around the open-source MIT-licensed Lens24 offline card scanner
 * (native OpenCV + Caffe PAN localization/digit recognition models).
 * Configured strictly for fast, on-device card-number capture with manual fallback.
 */
object Lens24Scanner {
  fun buildScanIntent(context: Context): Intent =
    ScanCardIntent.Builder(context)
      .setScanExpirationDate(false)
      .setScanCardHolder(false)
      .setVibrationEnabled(true)
      .setSaveCard(false)
      .setWatermarkEnabled(false)
      .setToolbarTitle("Scan card")
      .setHint("")
      .setBottomHint("")
      .setManualInputButtonText("Enter manually")
      .setMainColorArgb(0xFF111216.toInt())
      .build()
}

@Composable
fun rememberLens24CardScannerLauncher(
  onScanned: (ScannedCardDraft) -> Unit,
  onManualInput: () -> Unit,
  onCancel: () -> Unit = {},
  onError: () -> Unit = onManualInput,
): ActivityResultLauncher<Intent> {
  val latestOnScanned by rememberUpdatedState(onScanned)
  val latestOnManualInput by rememberUpdatedState(onManualInput)
  val latestOnCancel by rememberUpdatedState(onCancel)
  val latestOnError by rememberUpdatedState(onError)

  val callback =
    remember {
      ScanCardCallback.Builder()
        .setOnSuccess { card, _ ->
          val digits = card.cardNumber.orEmpty().filter(Char::isDigit).take(16)
          if (digits.length >= 13) {
            latestOnScanned(ScannedCardDraft(number = digits))
          } else {
            latestOnError()
          }
        }
        .setOnManualInput { latestOnManualInput() }
        .setOnBackPressed { latestOnCancel() }
        .setOnError { latestOnError() }
        .build()
    }

  return rememberLauncherForActivityResult(
    contract = ActivityResultContracts.StartActivityForResult(),
    onResult = { result -> callback.onActivityResult(result) },
  )
}
