package com.deck.wallet.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.net.Uri
import android.provider.Settings
import android.util.Size
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.core.resolutionselector.ResolutionSelector
import androidx.camera.core.resolutionselector.ResolutionStrategy
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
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
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.deck.wallet.model.CardFinish
import com.deck.wallet.model.CardFormatter
import com.deck.wallet.model.CardItem
import com.deck.wallet.model.CardKind
import com.deck.wallet.model.CardNetwork
import com.deck.wallet.model.ScannedCardDraft
import com.deck.wallet.ocr.CardOcrHelper
import com.deck.wallet.ui.components.FlippableCard
import com.deck.wallet.ui.components.cardNumberVisualTransformation
import com.deck.wallet.ui.components.expiryVisualTransformation
import com.deck.wallet.ui.theme.DeckIcons
import java.io.File
import java.util.UUID
import java.util.concurrent.Executors
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddEditCardSheet(
  existingCard: CardItem?,
  defaultKind: CardKind,
  startInScanMode: Boolean,
  onDismiss: () -> Unit,
  onSave: (CardItem) -> Unit,
  onDelete: ((CardItem) -> Unit)? = null,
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
    AddEditCardContent(
      existingCard = existingCard,
      defaultKind = defaultKind,
      startInScanMode = startInScanMode,
      onDismiss = onDismiss,
      onSave = onSave,
      onDelete = onDelete,
    )
  }
}

@Composable
fun AddEditCardContent(
  existingCard: CardItem?,
  defaultKind: CardKind,
  startInScanMode: Boolean,
  onDismiss: () -> Unit,
  onSave: (CardItem) -> Unit,
  onDelete: ((CardItem) -> Unit)? = null,
) {
  val context = LocalContext.current
  val haptics = LocalHapticFeedback.current
  val scope = rememberCoroutineScope()

  var isScanMode by remember { mutableStateOf(startInScanMode && existingCard == null) }
  var isPostScanReview by remember { mutableStateOf(false) }
  var cardFlipped by remember { mutableStateOf(false) }

  var nickname by remember { mutableStateOf(existingCard?.nickname.orEmpty()) }
  var kind by remember { mutableStateOf(existingCard?.kind ?: defaultKind) }
  var rawDigits by remember { mutableStateOf(existingCard?.digitsOnly.orEmpty()) }
  var holderName by remember { mutableStateOf(existingCard?.holderName.orEmpty()) }
  var expiryDigits by remember { mutableStateOf(existingCard?.expiry.orEmpty().filter(Char::isDigit).take(4)) }
  var cvv by remember { mutableStateOf(existingCard?.cvv.orEmpty()) }
  var finishId by remember { mutableStateOf(existingCard?.finishId ?: CardFinish.NAVY_PRISM.id) }

  var scanBusy by remember { mutableStateOf(false) }
  var scanStatusText by remember { mutableStateOf("Reading card…") }
  var scanErrorText by remember { mutableStateOf<String?>(null) }
  var liveHintText by remember { mutableStateOf("Point camera at your card") }
  var validationError by remember { mutableStateOf<String?>(null) }
  var confirmDelete by remember { mutableStateOf(false) }

  var hasCameraPermission by remember {
    mutableStateOf(
      ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED,
    )
  }
  var requestedCameraOnce by remember { mutableStateOf(false) }
  var previewViewRef by remember { mutableStateOf<PreviewView?>(null) }

  var pendingCameraFile by remember { mutableStateOf<File?>(null) }
  var pendingCameraUri by remember { mutableStateOf<Uri?>(null) }

  val nameFocus = remember { FocusRequester() }
  val holderFocus = remember { FocusRequester() }
  val numberFocus = remember { FocusRequester() }
  val expiryFocus = remember { FocusRequester() }
  val cvvFocus = remember { FocusRequester() }

  // When flipping to the back for Expiry & CVV, smoothly focus Expiry if not yet filled
  LaunchedEffect(cardFlipped) {
    if (cardFlipped && !isPostScanReview && !isScanMode) {
      delay(220)
      if (expiryDigits.length < 4) {
        runCatching { expiryFocus.requestFocus() }
      } else if (cvv.length < 3) {
        runCatching { cvvFocus.requestFocus() }
      }
    }
  }

  fun applyScannedDraft(draft: ScannedCardDraft) {
    if (draft.number.isNotEmpty()) rawDigits = draft.number.filter(Char::isDigit).take(19)
    if (draft.expiry.isNotEmpty()) expiryDigits = draft.expiry.filter(Char::isDigit).take(4)
    if (draft.holderName.isNotEmpty() && holderName.isBlank()) holderName = draft.holderName
    if (draft.nickname.isNotEmpty() && nickname.isBlank()) nickname = draft.nickname
    if (draft.detectedKind != null) kind = draft.detectedKind
    if (draft.finishId != null) finishId = draft.finishId

    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
    scanErrorText = null
    validationError = null
    cardFlipped = false
    isScanMode = false
    isPostScanReview = true
  }

  fun handleOcrUri(uri: Uri, cleanupFile: File? = null, label: String = "Reading card & matching color…") {
    scanBusy = true
    scanStatusText = label
    scanErrorText = null
    scope.launch {
      val result = CardOcrHelper.recognizeFromUri(context, uri, cleanupFile)
      scanBusy = false
      result
        .onSuccess { draft -> applyScannedDraft(draft) }
        .onFailure { err ->
          scanErrorText = err.message ?: "Couldn't read card details. Try another photo or enter manually."
        }
    }
  }

  fun captureCurrentLiveFrame(bmp: Bitmap) {
    scanBusy = true
    scanStatusText = "Reading card frame…"
    scanErrorText = null
    scope.launch {
      val result =
        try {
          CardOcrHelper.recognizeFromBitmap(bmp)
        } finally {
          bmp.recycle()
        }
      scanBusy = false
      result
        .onSuccess { draft -> applyScannedDraft(draft) }
        .onFailure { err ->
          scanErrorText = err.message ?: "Couldn't spot card details. Hold steady or use a photo."
        }
    }
  }

  val cameraPermissionLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
      hasCameraPermission = granted
      requestedCameraOnce = true
    }

  val galleryLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
      if (uri != null) {
        handleOcrUri(uri, label = "Reading card & matching color…")
      }
    }

  val cameraLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { captured ->
      val uri = pendingCameraUri
      val file = pendingCameraFile
      pendingCameraUri = null
      pendingCameraFile = null
      if (captured && uri != null) {
        handleOcrUri(uri, file, label = "Reading card & matching color…")
      } else {
        file?.delete()
      }
    }

  LaunchedEffect(isScanMode) {
    if (isScanMode) {
      hasCameraPermission =
        ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
      if (!hasCameraPermission && !requestedCameraOnce) {
        requestedCameraOnce = true
        cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
      }
    }
  }

  val formattedExpiry = remember(expiryDigits) { CardFormatter.formatExpiryInput(expiryDigits) }
  val detectedNetwork =
    if (rawDigits.length >= 4) CardFormatter.detectNetwork(rawDigits)
    else existingCard?.network ?: CardNetwork.OTHER
  val selectedFinish =
    CardFinish.entries.firstOrNull { it.id == finishId } ?: CardFinish.NAVY_PRISM

  val effectiveNickname =
    nickname.trim().ifBlank {
      if (detectedNetwork != CardNetwork.OTHER) "${detectedNetwork.label} ${kind.label}"
      else "${kind.label} Card"
    }

  val previewCard =
    CardItem(
      id = existingCard?.id ?: "preview",
      nickname = nickname.ifBlank { if (isPostScanReview) effectiveNickname else "My card" },
      issuer = existingCard?.issuer.orEmpty(),
      kind = kind,
      network = detectedNetwork,
      number = rawDigits,
      holderName = holderName.ifBlank { "Cardholder" },
      expiry = formattedExpiry,
      cvv = cvv,
      finishId = finishId,
    )

  val readyToSavePrompt =
    existingCard == null &&
      !isPostScanReview &&
      cardFlipped &&
      (rawDigits.length == 4 || rawDigits.length in 13..19) &&
      expiryDigits.length == 4 &&
      cvv.length in 3..4 &&
      holderName.isNotBlank() &&
      nickname.isNotBlank()

  fun attemptSave(allowAutoNickname: Boolean) {
    val cleanHolder = holderName.trim()
    val cleanName =
      if (allowAutoNickname) effectiveNickname
      else nickname.trim()
    val expiryToSave = if (expiryDigits.isEmpty()) "" else formattedExpiry

    when {
      rawDigits.length != 4 && rawDigits.length !in 13..19 -> {
        isPostScanReview = false
        cardFlipped = false
        validationError = "Enter 4 or 13–19 digits for the card number."
      }
      cleanHolder.isEmpty() -> {
        isPostScanReview = false
        cardFlipped = false
        validationError = "Enter the cardholder name."
      }
      cleanName.isEmpty() -> {
        isPostScanReview = false
        cardFlipped = false
        validationError = "Give this card a name (e.g. HDFC Infinia)."
      }
      !CardFormatter.isValidExpiry(expiryToSave) -> {
        isPostScanReview = false
        cardFlipped = true
        validationError = "Use MM/YY format for expiry."
      }
      cvv.isNotEmpty() && cvv.length !in 3..4 -> {
        isPostScanReview = false
        cardFlipped = true
        validationError = "CVV must be 3 or 4 digits."
      }
      else -> {
        onSave(
          CardItem(
            id = existingCard?.id ?: UUID.randomUUID().toString(),
            nickname = cleanName,
            issuer = existingCard?.issuer ?: cleanName,
            kind = kind,
            network = detectedNetwork,
            number = rawDigits,
            holderName = cleanHolder,
            expiry = expiryToSave,
            cvv = cvv,
            finishId = finishId,
            updatedAt = System.currentTimeMillis(),
          ),
        )
      }
    }
  }

  Column(
    modifier =
      Modifier
        .fillMaxWidth()
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 20.dp)
        .padding(bottom = 24.dp)
        .imePadding()
        .navigationBarsPadding(),
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    // Header
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Text(
        text =
          when {
            isScanMode -> "Scan card"
            isPostScanReview -> "Card scanned"
            existingCard != null -> "Edit card"
            else -> "Add card"
          },
        fontSize = 23.sp,
        fontWeight = FontWeight.SemiBold,
        color = Color(0xFF101012),
      )
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        if (!isScanMode) {
          Row(
            modifier =
              Modifier
                .height(36.dp)
                .clip(CircleShape)
                .background(Color(0xFFF1F1F4))
                .clickable {
                  scanErrorText = null
                  isPostScanReview = false
                  cardFlipped = false
                  isScanMode = true
                }
                .padding(horizontal = 13.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Icon(
              imageVector = DeckIcons.Camera,
              contentDescription = null,
              tint = Color(0xFF101012),
              modifier = Modifier.size(15.dp),
            )
            Text(
              text = if (isPostScanReview) "Rescan" else "Scan",
              color = Color(0xFF101012),
              fontSize = 13.sp,
              fontWeight = FontWeight.Medium,
            )
          }
        }
        Box(
          modifier =
            Modifier
              .size(36.dp)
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
    }

    if (isScanMode) {
      Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Text(
          text = "Point at your card — details and color match automatically.",
          fontSize = 14.sp,
          color = Color(0xFF656569),
        )

        Box(
          modifier =
            Modifier
              .fillMaxWidth()
              .aspectRatio(1.59f)
              .clip(RoundedCornerShape(20.dp))
              .background(Color(0xFF16181B)),
          contentAlignment = Alignment.Center,
        ) {
          if (hasCameraPermission) {
            LiveCardScannerView(
              scanningEnabled = !scanBusy,
              onPreviewReady = { previewViewRef = it },
              onLiveProgress = { draft, mergedExpiry ->
                liveHintText =
                  when {
                    mergedExpiry.isNotEmpty() && draft.number.length == 4 ->
                      "Found $mergedExpiry & •••• ${draft.number} — align full number"
                    mergedExpiry.isNotEmpty() ->
                      "Found expiry $mergedExpiry — align card number"
                    draft.number.length >= 4 ->
                      "Spotted •••• ${draft.number.takeLast(4)} — hold steady"
                    else -> "Point camera at your card"
                  }
              },
              onDetectedComplete = { completeDraft ->
                if (!scanBusy) {
                  applyScannedDraft(completeDraft)
                }
              },
              modifier = Modifier.fillMaxSize(),
            )

            Box(
              modifier =
                Modifier
                  .fillMaxSize()
                  .padding(14.dp)
                  .border(1.5.dp, Color.White.copy(alpha = 0.48f), RoundedCornerShape(12.dp)),
            )

            if (!scanBusy) {
              Box(
                modifier =
                  Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 12.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.62f))
                    .padding(horizontal = 12.dp, vertical = 6.dp),
              ) {
                Text(
                  text = liveHintText,
                  color = Color.White,
                  fontSize = 12.sp,
                  fontWeight = FontWeight.Medium,
                )
              }
            }
          } else {
            Column(
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.spacedBy(10.dp),
              modifier = Modifier.padding(24.dp),
            ) {
              Icon(
                imageVector = DeckIcons.Camera,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(30.dp),
              )
              Text(
                text = "Camera permission is required for live card scanning",
                color = Color.White,
                fontSize = 14.sp,
                textAlign = TextAlign.Center,
              )
              TextButton(
                onClick = {
                  val shouldOpenSettings =
                    requestedCameraOnce &&
                      ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) !=
                      PackageManager.PERMISSION_GRANTED
                  if (shouldOpenSettings) {
                    val intent =
                      Intent(
                        Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                        Uri.fromParts("package", context.packageName, null),
                      )
                    runCatching { context.startActivity(intent) }
                  } else {
                    cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                  }
                },
              ) {
                Text("Enable camera", color = Color(0xFF93C5FD), fontWeight = FontWeight.SemiBold)
              }
            }
          }

          if (scanBusy) {
            Box(
              modifier =
                Modifier
                  .fillMaxSize()
                  .background(Color.Black.copy(alpha = 0.72f)),
              contentAlignment = Alignment.Center,
            ) {
              Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.padding(24.dp),
              ) {
                CircularProgressIndicator(
                  color = Color.White,
                  strokeWidth = 3.dp,
                  modifier = Modifier.size(34.dp),
                )
                Text(
                  text = scanStatusText,
                  color = Color.White,
                  fontSize = 14.sp,
                  fontWeight = FontWeight.Medium,
                  textAlign = TextAlign.Center,
                )
              }
            }
          }
        }

        if (scanErrorText != null) {
          Text(
            text = scanErrorText!!,
            color = Color(0xFFA42C3C),
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
          )
        }

        Button(
          onClick = {
            val frameBmp = if (hasCameraPermission) previewViewRef?.bitmap else null
            if (frameBmp != null) {
              captureCurrentLiveFrame(frameBmp)
            } else {
              val (uri, file) = CardOcrHelper.createTempScanUri(context)
              pendingCameraUri = uri
              pendingCameraFile = file
              scanErrorText = null
              cameraLauncher.launch(uri)
            }
          },
          enabled = !scanBusy,
          shape = CircleShape,
          colors =
            ButtonDefaults.buttonColors(
              containerColor = Color.Black,
              contentColor = Color.White,
              disabledContainerColor = Color(0xFF3A3A3D),
              disabledContentColor = Color.White.copy(alpha = 0.85f),
            ),
          modifier = Modifier.fillMaxWidth().height(50.dp),
        ) {
          if (scanBusy) {
            CircularProgressIndicator(
              color = Color.White,
              strokeWidth = 2.dp,
              modifier = Modifier.size(16.dp),
            )
            Spacer(Modifier.width(10.dp))
            Text("Scanning…", fontWeight = FontWeight.SemiBold)
          } else {
            Icon(DeckIcons.Camera, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(if (hasCameraPermission) "Capture frame" else "Capture card", fontWeight = FontWeight.SemiBold)
          }
        }

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceEvenly,
        ) {
          TextButton(
            enabled = !scanBusy,
            onClick = {
              scanErrorText = null
              isScanMode = false
            },
          ) {
            Icon(DeckIcons.Edit, contentDescription = null, tint = Color(0xFF101012), modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text("Enter manually", color = Color(0xFF101012), fontWeight = FontWeight.SemiBold)
          }
          TextButton(
            enabled = !scanBusy,
            onClick = {
              scanErrorText = null
              galleryLauncher.launch(
                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
              )
            },
          ) {
            Icon(DeckIcons.Photo, contentDescription = null, tint = Color(0xFF101012), modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text("Use a photo", color = Color(0xFF101012), fontWeight = FontWeight.SemiBold)
          }
        }
      }
      return
    }

    // Live 3D Flippable Card Preview (pure visual — tap card anytime to flip manually between front and back)
    Column(
      modifier = Modifier.fillMaxWidth(),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      FlippableCard(
        card = previewCard,
        isFlipped = cardFlipped,
        numberRevealed = true,
        copiedField = null,
        onToggleFlip = {
          haptics.performHapticFeedback(HapticFeedbackType.LongPress)
          cardFlipped = !cardFlipped
        },
        onToggleReveal = {},
        onCopyNumber = {},
        onEdit = {
          haptics.performHapticFeedback(HapticFeedbackType.LongPress)
          cardFlipped = !cardFlipped
        },
        modifier = Modifier.width(256.dp),
      )

      FinishSwatchRail(
        selectedFinishId = finishId,
        onSelectFinish = { id ->
          finishId = id
          haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        },
      )
    }

    if (isPostScanReview) {
      // Snappy post-scan confirmation: matched color & filled details, only Credit vs Debit left
      Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Row(
          modifier =
            Modifier
              .clip(CircleShape)
              .background(Color(0xFFF3F3F6))
              .padding(horizontal = 12.dp, vertical = 6.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(7.dp),
        ) {
          FinishSwatchDot(finish = selectedFinish, sizeDp = 12)
          Text(
            text = "${selectedFinish.label} chosen · details filled",
            color = Color(0xFF101012),
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
          )
        }

        val summaryParts = buildList {
          if (rawDigits.length >= 4) add("•••• ${rawDigits.takeLast(4)}")
          if (formattedExpiry.isNotEmpty()) add("Exp $formattedExpiry")
          if (holderName.isNotBlank()) add(holderName.trim())
        }
        if (summaryParts.isNotEmpty()) {
          Text(
            text = summaryParts.joinToString("  ·  "),
            color = Color(0xFF545458),
            fontSize = 13.sp,
            fontFamily = FontFamily.Monospace,
            textAlign = TextAlign.Center,
          )
        }

        Column(
          modifier = Modifier.fillMaxWidth(),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Text(
            text = "Credit or debit card?",
            color = Color(0xFF101012),
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium,
          )
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            CardKind.entries.forEach { option ->
              val selected = kind == option
              Box(
                modifier =
                  Modifier
                    .weight(1f)
                    .height(46.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(if (selected) Color(0xFF101012) else Color(0xFFF3F3F6))
                    .clickable {
                      kind = option
                      haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    },
                contentAlignment = Alignment.Center,
              ) {
                Text(
                  text = option.label,
                  color = if (selected) Color.White else Color(0xFF545458),
                  fontSize = 14.sp,
                  fontWeight = FontWeight.SemiBold,
                )
              }
            }
          }
        }

        Button(
          onClick = { attemptSave(allowAutoNickname = true) },
          shape = CircleShape,
          colors =
            ButtonDefaults.buttonColors(
              containerColor = Color.Black,
              contentColor = Color.White,
            ),
          modifier = Modifier.fillMaxWidth().height(52.dp),
        ) {
          Text("Save card to wallet", fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
        }

        TextButton(onClick = { isPostScanReview = false }) {
          Text(
            text = "Edit details or add CVV",
            color = Color(0xFF656569),
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
          )
        }
      }
      return
    }

    // Type selector + Flip toggle row (clean manual flip between Front and Back fields)
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Row(
        modifier =
          Modifier
            .clip(CircleShape)
            .background(Color(0xFFF1F1F4))
            .padding(3.dp),
      ) {
        CardKind.entries.forEach { option ->
          val selected = kind == option
          Box(
            modifier =
              Modifier
                .height(32.dp)
                .clip(CircleShape)
                .then(
                  if (selected) Modifier.shadow(1.dp, CircleShape).background(Color.White)
                  else Modifier,
                )
                .clickable {
                  kind = option
                  haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                }
                .padding(horizontal = 14.dp),
            contentAlignment = Alignment.Center,
          ) {
            Text(
              text = option.label,
              color = if (selected) Color(0xFF101012) else Color(0xFF69696E),
              fontSize = 12.sp,
              fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            )
          }
        }
      }

      Text(
        text = if (cardFlipped) "← Flip to edit front" else "Tap card to add Expiry & CVV →",
        color = Color(0xFF656569),
        fontSize = 12.sp,
        fontWeight = FontWeight.Medium,
        modifier =
          Modifier
            .clip(CircleShape)
            .clickable {
              haptics.performHapticFeedback(HapticFeedbackType.LongPress)
              cardFlipped = !cardFlipped
            }
            .padding(horizontal = 8.dp, vertical = 6.dp),
      )
    }

    // Grouped Form Container synchronized with Card Front (Name, Holder, 16-digit Number) vs Card Back (Expiry, CVV)
    AnimatedContent(
      targetState = cardFlipped,
      transitionSpec = { fadeIn() togetherWith fadeOut() },
      label = "form_side_transition",
    ) { showingBack ->
      if (!showingBack) {
        Column(
          modifier =
            Modifier
              .fillMaxWidth()
              .clip(RoundedCornerShape(18.dp))
              .background(Color(0xFFF5F5F7))
              .padding(horizontal = 16.dp),
        ) {
          CleanRowInput(
            label = "Card name",
            value = nickname,
            onValueChange = {
              nickname = it.take(38)
              validationError = null
            },
            placeholder = "e.g. HDFC Infinia",
            fieldDescription = "Card name",
            textStyle = TextStyle(color = Color(0xFF101012), fontSize = 16.sp, fontWeight = FontWeight.SemiBold),
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words, imeAction = ImeAction.Next),
            keyboardActions = KeyboardActions(onNext = { runCatching { holderFocus.requestFocus() } }),
            modifier = Modifier.focusRequester(nameFocus),
          )

          SheetDivider()

          CleanRowInput(
            label = "Cardholder",
            value = holderName,
            onValueChange = {
              holderName = it.take(42)
              validationError = null
            },
            placeholder = "Pruthviraj Mane",
            fieldDescription = "Cardholder name",
            textStyle = TextStyle(color = Color(0xFF101012), fontSize = 16.sp, fontWeight = FontWeight.Medium),
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words, imeAction = ImeAction.Next),
            keyboardActions = KeyboardActions(onNext = { runCatching { numberFocus.requestFocus() } }),
            modifier = Modifier.focusRequester(holderFocus),
          )

          SheetDivider()

          CleanRowInput(
            label = "Card number",
            value = rawDigits,
            onValueChange = { next ->
              val clean = next.filter(Char::isDigit).take(19)
              val prevLen = rawDigits.length
              rawDigits = clean
              validationError = null

              val targetLen =
                if (CardFormatter.detectNetwork(clean) == CardNetwork.AMEX) 15
                else 16
              // Auto-flip card to the back once full 16 (or 15 Amex) digits are entered
              if (prevLen < targetLen && clean.length == targetLen && !cardFlipped) {
                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                cardFlipped = true
              }
            },
            placeholder = "Full 16 digits or last 4",
            fieldDescription = "Card number",
            textStyle =
              TextStyle(
                color = Color(0xFF101012),
                fontSize = 16.sp,
                fontWeight = FontWeight.Medium,
                fontFamily = FontFamily.Monospace,
              ),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Next),
            keyboardActions = KeyboardActions(onNext = { cardFlipped = true }),
            visualTransformation =
              remember(detectedNetwork, rawDigits.length) {
                cardNumberVisualTransformation(detectedNetwork, rawDigits.length)
              },
            trailingText = if (rawDigits.length >= 4 && detectedNetwork != CardNetwork.OTHER) detectedNetwork.label else null,
            modifier = Modifier.focusRequester(numberFocus),
          )
        }
      } else {
        Row(
          modifier =
            Modifier
              .fillMaxWidth()
              .clip(RoundedCornerShape(18.dp))
              .background(Color(0xFFF5F5F7))
              .padding(horizontal = 16.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          CleanRowInput(
            label = "Expiry",
            value = expiryDigits,
            onValueChange = { next ->
              val clean = next.filter(Char::isDigit).take(4)
              val prevLen = expiryDigits.length
              expiryDigits = clean
              validationError = null
              if (prevLen < 4 && clean.length == 4) {
                runCatching { cvvFocus.requestFocus() }
              }
            },
            placeholder = "MM/YY",
            fieldDescription = "Expiry",
            textStyle =
              TextStyle(
                color = Color(0xFF101012),
                fontSize = 17.sp,
                fontWeight = FontWeight.Medium,
                fontFamily = FontFamily.Monospace,
              ),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Next),
            keyboardActions = KeyboardActions(onNext = { runCatching { cvvFocus.requestFocus() } }),
            visualTransformation = remember { expiryVisualTransformation() },
            modifier = Modifier.weight(1f).focusRequester(expiryFocus),
          )

          Box(modifier = Modifier.width(1.dp).height(44.dp).background(Color(0xFFE3E3E6)))

          CleanRowInput(
            label = "CVV",
            value = cvv,
            onValueChange = {
              cvv = it.filter(Char::isDigit).take(4)
              validationError = null
            },
            placeholder = "Optional",
            fieldDescription = "CVV",
            textStyle =
              TextStyle(
                color = Color(0xFF101012),
                fontSize = 17.sp,
                fontWeight = FontWeight.Medium,
                fontFamily = FontFamily.Monospace,
              ),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { attemptSave(allowAutoNickname = false) }),
            modifier = Modifier.weight(1f).padding(start = 16.dp).focusRequester(cvvFocus),
          )
        }
      }
    }

    AnimatedVisibility(visible = readyToSavePrompt && validationError == null) {
      Text(
        text = "Would you like to save this card?",
        color = Color(0xFF1F6B3A),
        fontSize = 13.sp,
        fontWeight = FontWeight.Medium,
        textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth(),
      )
    }

    if (validationError != null) {
      Text(
        text = validationError!!,
        color = Color(0xFFA42C3C),
        fontSize = 13.sp,
        fontWeight = FontWeight.Medium,
      )
    }

    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(12.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      if (existingCard != null && onDelete != null) {
        Box(
          modifier =
            Modifier
              .size(52.dp)
              .clip(CircleShape)
              .background(Color(0xFFFEF2F2))
              .clickable { confirmDelete = true },
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = DeckIcons.Trash,
            contentDescription = "Delete card",
            tint = Color(0xFFB91C1C),
            modifier = Modifier.size(18.dp),
          )
        }
      }

      Button(
        onClick = { attemptSave(allowAutoNickname = false) },
        shape = CircleShape,
        colors =
          ButtonDefaults.buttonColors(
            containerColor = Color.Black,
            contentColor = Color.White,
          ),
        modifier = Modifier.weight(1f).height(52.dp),
      ) {
        Text(
          text =
            when {
              existingCard != null -> "Save changes"
              readyToSavePrompt -> "Yes, save card"
              else -> "Add to wallet"
            },
          fontSize = 15.sp,
          fontWeight = FontWeight.SemiBold,
        )
      }
    }
  }

  if (confirmDelete && existingCard != null && onDelete != null) {
    AlertDialog(
      onDismissRequest = { confirmDelete = false },
      containerColor = Color.White,
      title = { Text("Delete card?") },
      text = { Text("Remove ${existingCard.nickname} ending in ${existingCard.last4} from your deck?") },
      confirmButton = {
        TextButton(onClick = {
          confirmDelete = false
          onDelete(existingCard)
        }) {
          Text("Delete card", color = Color(0xFFDC2626))
        }
      },
      dismissButton = {
        TextButton(onClick = { confirmDelete = false }) {
          Text("Cancel", color = Color(0xFF545455))
        }
      },
    )
  }
}

@Composable
private fun CleanRowInput(
  label: String,
  value: String,
  onValueChange: (String) -> Unit,
  placeholder: String,
  fieldDescription: String,
  textStyle: TextStyle,
  keyboardOptions: KeyboardOptions,
  modifier: Modifier = Modifier,
  keyboardActions: KeyboardActions = KeyboardActions.Default,
  visualTransformation: VisualTransformation = VisualTransformation.None,
  trailingText: String? = null,
) {
  Column(
    modifier = modifier.fillMaxWidth().padding(vertical = 11.dp),
    verticalArrangement = Arrangement.spacedBy(2.dp),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Text(
        text = label,
        color = Color(0xFF69696E),
        fontSize = 12.sp,
        fontWeight = FontWeight.Medium,
      )
      if (trailingText != null) {
        Text(
          text = trailingText,
          color = Color(0xFF101012),
          fontSize = 11.sp,
          fontWeight = FontWeight.SemiBold,
        )
      }
    }

    BasicTextField(
      value = value,
      onValueChange = onValueChange,
      singleLine = true,
      textStyle = textStyle,
      cursorBrush = SolidColor(Color(0xFF101012)),
      keyboardOptions = keyboardOptions,
      keyboardActions = keyboardActions,
      visualTransformation = visualTransformation,
      modifier = Modifier.fillMaxWidth().semantics { contentDescription = fieldDescription },
      decorationBox = { innerTextField ->
        Box(modifier = Modifier.fillMaxWidth()) {
          if (value.isEmpty()) {
            Text(
              text = placeholder,
              style = textStyle.copy(color = Color(0xFF919198), fontWeight = FontWeight.Normal),
            )
          }
          innerTextField()
        }
      },
    )
  }
}

@Composable
private fun SheetDivider() {
  Box(
    modifier =
      Modifier
        .fillMaxWidth()
        .height(1.dp)
        .background(Color(0xFFE3E3E6)),
  )
}

@Composable
private fun FinishSwatchRail(
  selectedFinishId: String,
  onSelectFinish: (String) -> Unit,
) {
  Row(
    modifier =
      Modifier
        .fillMaxWidth()
        .horizontalScroll(rememberScrollState())
        .padding(horizontal = 2.dp),
    horizontalArrangement = Arrangement.spacedBy(10.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    CardFinish.entries.forEach { finish ->
      val selected = finish.id == selectedFinishId
      Box(
        modifier =
          Modifier
            .size(30.dp)
            .clip(CircleShape)
            .then(
              if (selected) Modifier.border(2.dp, Color(0xFF101012), CircleShape)
              else Modifier,
            )
            .clickable { onSelectFinish(finish.id) }
            .padding(if (selected) 3.dp else 2.dp),
        contentAlignment = Alignment.Center,
      ) {
        FinishSwatchDot(finish = finish, sizeDp = 24)
      }
    }
  }
}

@Composable
private fun FinishSwatchDot(finish: CardFinish, sizeDp: Int) {
  val swatchBrush =
    if (finish == CardFinish.COPPER) {
      Brush.linearGradient(listOf(Color(0xFFE05724), Color(0xFFB83E4C), Color(0xFF283593)))
    } else {
      Brush.linearGradient(listOf(finish.secondaryColor, finish.baseColor))
    }
  Box(
    modifier =
      Modifier
        .size(sizeDp.dp)
        .clip(CircleShape)
        .background(swatchBrush)
        .border(1.dp, Color.Black.copy(alpha = 0.14f), CircleShape),
  )
}

@Composable
private fun LiveCardScannerView(
  scanningEnabled: Boolean,
  onPreviewReady: (PreviewView) -> Unit,
  onLiveProgress: (ScannedCardDraft, String) -> Unit,
  onDetectedComplete: (ScannedCardDraft) -> Unit,
  modifier: Modifier = Modifier,
) {
  if (LocalInspectionMode.current) {
    Box(modifier = modifier.background(Color(0xFF1E2024)))
    return
  }

  val context = LocalContext.current
  val lifecycleOwner = LocalLifecycleOwner.current
  val mainExecutor = remember(context) { ContextCompat.getMainExecutor(context) }
  val analysisExecutor = remember { Executors.newSingleThreadExecutor() }

  val enabledState by rememberUpdatedState(scanningEnabled)
  val onProgressState by rememberUpdatedState(onLiveProgress)
  val onDetectedState by rememberUpdatedState(onDetectedComplete)

  var previewView by remember { mutableStateOf<PreviewView?>(null) }

  DisposableEffect(Unit) {
    onDispose {
      analysisExecutor.shutdownNow()
    }
  }

  DisposableEffect(lifecycleOwner, previewView) {
    val view = previewView ?: return@DisposableEffect onDispose {}
    val cameraProviderFuture = ProcessCameraProvider.getInstance(context)
    var boundProvider: ProcessCameraProvider? = null
    var accumulatedExpiry = ""
    var accumulatedHolder = ""
    var accumulatedNickname = ""
    var accumulatedKind: CardKind? = null
    var detectedAlready = false
    var isProcessingFrame = false

    val listener =
      Runnable {
        val provider = runCatching { cameraProviderFuture.get() }.getOrNull() ?: return@Runnable
        boundProvider = provider

        val preview =
          Preview.Builder().build().also {
            it.surfaceProvider = view.surfaceProvider
          }

        val resolutionSelector =
          ResolutionSelector.Builder()
            .setResolutionStrategy(
              ResolutionStrategy(
                Size(1280, 720),
                ResolutionStrategy.FALLBACK_RULE_CLOSEST_HIGHER_THEN_LOWER,
              ),
            )
            .build()

        val analysis =
          ImageAnalysis.Builder()
            .setResolutionSelector(resolutionSelector)
            .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
            .build()

        analysis.setAnalyzer(analysisExecutor) { imageProxy ->
          if (!enabledState || detectedAlready || isProcessingFrame) {
            imageProxy.close()
            return@setAnalyzer
          }
          isProcessingFrame = true
          CardOcrHelper.analyzeLiveFrame(
            imageProxy = imageProxy,
            onResult = { draft ->
              if (draft.expiry.isNotEmpty()) accumulatedExpiry = draft.expiry
              if (draft.holderName.isNotEmpty()) accumulatedHolder = draft.holderName
              if (draft.nickname.isNotEmpty()) accumulatedNickname = draft.nickname
              if (draft.detectedKind != null) accumulatedKind = draft.detectedKind

              val merged =
                ScannedCardDraft(
                  number = draft.number,
                  expiry = draft.expiry.ifEmpty { accumulatedExpiry },
                  holderName = draft.holderName.ifEmpty { accumulatedHolder },
                  nickname = draft.nickname.ifEmpty { accumulatedNickname },
                  detectedKind = draft.detectedKind ?: accumulatedKind,
                  finishId = draft.finishId,
                )

              if (CardFormatter.isValidLuhn(merged.number) && !detectedAlready) {
                detectedAlready = true
                mainExecutor.execute { onDetectedState(merged) }
              } else {
                mainExecutor.execute { onProgressState(merged, merged.expiry) }
              }
            },
            onError = {},
            onComplete = { isProcessingFrame = false },
          )
        }

        runCatching {
          provider.unbindAll()
          provider.bindToLifecycle(
            lifecycleOwner,
            CameraSelector.DEFAULT_BACK_CAMERA,
            preview,
            analysis,
          )
        }
      }

    cameraProviderFuture.addListener(listener, mainExecutor)

    onDispose {
      boundProvider?.unbindAll()
    }
  }

  AndroidView(
    factory = { ctx ->
      PreviewView(ctx).apply {
        implementationMode = PreviewView.ImplementationMode.COMPATIBLE
        scaleType = PreviewView.ScaleType.FILL_CENTER
        previewView = this
        onPreviewReady(this)
      }
    },
    modifier = modifier,
  )
}
