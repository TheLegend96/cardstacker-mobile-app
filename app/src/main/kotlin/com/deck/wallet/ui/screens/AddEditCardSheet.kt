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
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalInspectionMode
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
import com.deck.wallet.ui.components.CardFrontFace
import com.deck.wallet.ui.components.cardNumberVisualTransformation
import com.deck.wallet.ui.components.expiryVisualTransformation
import com.deck.wallet.ui.theme.DeckIcons
import java.io.File
import java.util.UUID
import java.util.concurrent.Executors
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
  var scanNotice by remember { mutableStateOf<String?>(null) }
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

  fun applyScannedDraft(draft: ScannedCardDraft) {
    if (draft.number.isNotEmpty()) rawDigits = draft.number.filter(Char::isDigit).take(19)
    if (draft.expiry.isNotEmpty()) expiryDigits = draft.expiry.filter(Char::isDigit).take(4)
    if (draft.holderName.isNotEmpty() && holderName.isBlank()) holderName = draft.holderName
    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
    scanErrorText = null
    scanNotice = "Scanned card details — confirm below"
    isScanMode = false
  }

  fun handleOcrUri(uri: Uri, cleanupFile: File? = null, label: String = "Reading photo…") {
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
        handleOcrUri(uri, label = "Reading card from photo…")
      }
    }

  val cameraLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { captured ->
      val uri = pendingCameraUri
      val file = pendingCameraFile
      pendingCameraUri = null
      pendingCameraFile = null
      if (captured && uri != null) {
        handleOcrUri(uri, file, label = "Reading captured photo…")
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

  val previewCard =
    CardItem(
      id = existingCard?.id ?: "preview",
      nickname = nickname.ifBlank { "My card" },
      issuer = existingCard?.issuer.orEmpty(),
      kind = kind,
      network = detectedNetwork,
      number = rawDigits,
      holderName = holderName,
      expiry = formattedExpiry,
      cvv = cvv,
      finishId = finishId,
    )

  Column(
    modifier =
      Modifier
        .fillMaxWidth()
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 20.dp)
        .padding(bottom = 24.dp)
        .imePadding()
        .navigationBarsPadding(),
    verticalArrangement = Arrangement.spacedBy(16.dp),
  ) {
    // Header
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Text(
        text = if (isScanMode) "Scan card" else if (existingCard != null) "Edit card" else "Add card",
        fontSize = 24.sp,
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
                .height(38.dp)
                .clip(CircleShape)
                .background(Color(0xFFF1F1F4))
                .clickable {
                  scanErrorText = null
                  isScanMode = true
                }
                .padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Icon(
              imageVector = DeckIcons.Camera,
              contentDescription = null,
              tint = Color(0xFF101012),
              modifier = Modifier.size(16.dp),
            )
            Text(
              text = "Scan",
              color = Color(0xFF101012),
              fontSize = 13.sp,
              fontWeight = FontWeight.Medium,
            )
          }
        }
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
            modifier = Modifier.size(17.dp),
          )
        }
      }
    }

    if (isScanMode) {
      Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Text(
          text = "Hold your card in the frame for automatic detection, or choose a photo.",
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

    // Live interactive card hero + tactile finish color picker
    Column(
      modifier = Modifier.fillMaxWidth(),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      CardFrontFace(
        card = previewCard,
        compact = false,
        modifier =
          Modifier
            .width(244.dp)
            .aspectRatio(5f / 3f)
            .shadow(12.dp, RoundedCornerShape(16.dp)),
      )

      Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Text(
          text = "Card color · ${selectedFinish.label}",
          color = Color(0xFF69696E),
          fontSize = 12.sp,
          fontWeight = FontWeight.Medium,
        )

        Row(
          modifier =
            Modifier
              .fillMaxWidth()
              .horizontalScroll(rememberScrollState())
              .padding(horizontal = 4.dp),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          CardFinish.entries.forEach { finish ->
            val selected = finish.id == finishId
            val swatchBrush =
              if (finish == CardFinish.COPPER) {
                Brush.linearGradient(listOf(Color(0xFFE05724), Color(0xFFB83E4C), Color(0xFF283593)))
              } else {
                Brush.linearGradient(listOf(finish.secondaryColor, finish.baseColor))
              }
            Box(
              modifier =
                Modifier
                  .size(36.dp)
                  .clip(CircleShape)
                  .then(
                    if (selected) Modifier.border(2.dp, Color(0xFF101012), CircleShape)
                    else Modifier,
                  )
                  .clickable {
                    finishId = finish.id
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                  }
                  .padding(if (selected) 4.dp else 2.dp),
              contentAlignment = Alignment.Center,
            ) {
              Box(
                modifier =
                  Modifier
                    .fillMaxSize()
                    .clip(CircleShape)
                    .background(swatchBrush)
                    .border(1.dp, Color.Black.copy(alpha = 0.14f), CircleShape),
              )
            }
          }
        }
      }
    }

    if (scanNotice != null) {
      Text(
        text = scanNotice!!,
        color = Color(0xFF1F6B3A),
        fontSize = 13.sp,
        fontWeight = FontWeight.Medium,
      )
    }

    // Card type segmented pill
    Row(
      modifier =
        Modifier
          .fillMaxWidth()
          .clip(CircleShape)
          .background(Color(0xFFF0F0F3))
          .padding(4.dp),
    ) {
      CardKind.entries.forEach { option ->
        val selected = kind == option
        Box(
          modifier =
            Modifier
              .weight(1f)
              .height(38.dp)
              .then(
                if (selected) Modifier.shadow(2.dp, CircleShape).clip(CircleShape).background(Color.White)
                else Modifier.clip(CircleShape),
              )
              .clickable { kind = option },
          contentAlignment = Alignment.Center,
        ) {
          Text(
            text = "${option.label} card",
            color = if (selected) Color(0xFF101012) else Color(0xFF656569),
            fontSize = 13.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
          )
        }
      }
    }

    // Checkout-order form fields in dedicated focus-highlighted containers
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
      CardFormFieldBox(
        label = "Card number",
        value = rawDigits,
        onValueChange = { next ->
          rawDigits = next.filter(Char::isDigit).take(19)
          validationError = null
        },
        placeholder = "Full 16 digits or last 4",
        textStyle =
          TextStyle(
            color = Color(0xFF101012),
            fontSize = 16.sp,
            fontWeight = FontWeight.Medium,
            fontFamily = FontFamily.Monospace,
          ),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Next),
        visualTransformation =
          remember(detectedNetwork, rawDigits.length) {
            cardNumberVisualTransformation(detectedNetwork, rawDigits.length)
          },
        trailingBadge = if (rawDigits.length >= 4 && detectedNetwork != CardNetwork.OTHER) detectedNetwork.label else null,
      )

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        CardFormFieldBox(
          label = "Expiry",
          value = expiryDigits,
          onValueChange = { next ->
            expiryDigits = next.filter(Char::isDigit).take(4)
            validationError = null
          },
          placeholder = "MM/YY",
          textStyle =
            TextStyle(
              color = Color(0xFF101012),
              fontSize = 16.sp,
              fontWeight = FontWeight.Medium,
              fontFamily = FontFamily.Monospace,
            ),
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Next),
          visualTransformation = remember { expiryVisualTransformation() },
          modifier = Modifier.weight(1f),
        )

        CardFormFieldBox(
          label = "CVV",
          value = cvv,
          onValueChange = {
            cvv = it.filter(Char::isDigit).take(4)
            validationError = null
          },
          placeholder = "Optional",
          textStyle =
            TextStyle(
              color = Color(0xFF101012),
              fontSize = 16.sp,
              fontWeight = FontWeight.Medium,
              fontFamily = FontFamily.Monospace,
            ),
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Next),
          modifier = Modifier.weight(1f),
        )
      }

      CardFormFieldBox(
        label = "Cardholder name",
        value = holderName,
        onValueChange = {
          holderName = it.take(42)
          validationError = null
        },
        placeholder = "Name on card",
        textStyle = TextStyle(color = Color(0xFF101012), fontSize = 16.sp, fontWeight = FontWeight.Medium),
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words, imeAction = ImeAction.Next),
      )

      CardFormFieldBox(
        label = "Card name",
        value = nickname,
        onValueChange = {
          nickname = it.take(38)
          validationError = null
        },
        placeholder = "e.g. HDFC Infinia",
        textStyle = TextStyle(color = Color(0xFF101012), fontSize = 16.sp, fontWeight = FontWeight.Medium),
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words, imeAction = ImeAction.Done),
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
        onClick = {
          val cleanName = nickname.trim()
          val cleanHolder = holderName.trim()
          val expiryToSave = if (expiryDigits.isEmpty()) "" else formattedExpiry
          when {
            rawDigits.length != 4 && rawDigits.length !in 13..19 ->
              validationError = "Enter 4 or 13–19 digits for the card number."
            !CardFormatter.isValidExpiry(expiryToSave) ->
              validationError = "Use MM/YY format for expiry."
            cvv.isNotEmpty() && cvv.length !in 3..4 ->
              validationError = "CVV must be 3 or 4 digits."
            cleanHolder.isEmpty() ->
              validationError = "Enter the cardholder name."
            cleanName.isEmpty() ->
              validationError = "Give this card a name (e.g. HDFC Infinia)."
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
        },
        shape = CircleShape,
        colors =
          ButtonDefaults.buttonColors(
            containerColor = Color.Black,
            contentColor = Color.White,
          ),
        modifier = Modifier.weight(1f).height(52.dp),
      ) {
        Text(
          text = if (existingCard != null) "Save changes" else "Add to wallet",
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
private fun CardFormFieldBox(
  label: String,
  value: String,
  onValueChange: (String) -> Unit,
  placeholder: String,
  textStyle: TextStyle,
  keyboardOptions: KeyboardOptions,
  modifier: Modifier = Modifier,
  visualTransformation: VisualTransformation = VisualTransformation.None,
  trailingBadge: String? = null,
) {
  var isFocused by remember { mutableStateOf(false) }
  val shape = RoundedCornerShape(14.dp)

  Column(
    modifier =
      modifier
        .fillMaxWidth()
        .clip(shape)
        .background(if (isFocused) Color.White else Color(0xFFF5F5F7))
        .border(
          width = if (isFocused) 1.5.dp else 1.dp,
          color = if (isFocused) Color(0xFF101012) else Color(0xFFE7E7EB),
          shape = shape,
        )
        .padding(horizontal = 14.dp, vertical = 10.dp),
    verticalArrangement = Arrangement.spacedBy(4.dp),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Text(
        text = label,
        color = if (isFocused) Color(0xFF101012) else Color(0xFF69696E),
        fontSize = 12.sp,
        fontWeight = FontWeight.Medium,
      )
      if (trailingBadge != null) {
        Text(
          text = trailingBadge,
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
      visualTransformation = visualTransformation,
      modifier =
        Modifier
          .fillMaxWidth()
          .onFocusChanged { isFocused = it.isFocused },
      decorationBox = { innerTextField ->
        Box(modifier = Modifier.fillMaxWidth()) {
          if (value.isEmpty()) {
            Text(
              text = placeholder,
              style = textStyle.copy(color = Color(0xFF8C8C92), fontWeight = FontWeight.Normal),
            )
          }
          innerTextField()
        }
      },
    )
  }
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

              val merged =
                ScannedCardDraft(
                  number = draft.number,
                  expiry = draft.expiry.ifEmpty { accumulatedExpiry },
                  holderName = draft.holderName.ifEmpty { accumulatedHolder },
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
