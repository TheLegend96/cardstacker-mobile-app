package com.deck.wallet.ui.components

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import android.util.Size
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.AspectRatio
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.FocusMeteringAction
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.core.SurfaceOrientedMeteringPointFactory
import androidx.camera.core.TorchState
import androidx.camera.core.resolutionselector.AspectRatioStrategy
import androidx.camera.core.resolutionselector.ResolutionSelector
import androidx.camera.core.resolutionselector.ResolutionStrategy
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.deck.wallet.model.CardFinish
import com.deck.wallet.model.CardFormatter
import com.deck.wallet.model.CardNetwork
import com.deck.wallet.model.ScannedCardDraft
import com.deck.wallet.ocr.CardOcrHelper
import com.deck.wallet.ui.theme.DeckIcons
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.launch

val CARD_CARRIER_CHOICES =
  listOf(
    CardNetwork.VISA,
    CardNetwork.MASTERCARD,
    CardNetwork.RUPAY,
    CardNetwork.AMEX,
  )

/**
 * Clean CameraX card number scanner with top-right Torch & Photo controls,
 * hardware ImageCapture shutter, continuous AF + tap-to-focus, and big manual entry CTA.
 */
@Composable
fun CardScanCapturePanel(
  onDraftCaptured: (ScannedCardDraft) -> Unit,
  onSwitchToManual: () -> Unit,
  manualLabel: String = "Enter manually",
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val lifecycleOwner = LocalLifecycleOwner.current
  val mainExecutor = remember(context) { ContextCompat.getMainExecutor(context) }
  val scope = rememberCoroutineScope()

  var torchEnabled by remember { mutableStateOf(false) }
  var hasTorchUnit by remember { mutableStateOf(true) }
  var scanBusy by remember { mutableStateOf(false) }
  var scanErrorText by remember { mutableStateOf<String?>(null) }

  var hasCameraPermission by remember {
    mutableStateOf(
      ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
        PackageManager.PERMISSION_GRANTED,
    )
  }
  var requestedCameraOnce by remember { mutableStateOf(false) }
  var cameraRef by remember { mutableStateOf<Camera?>(null) }
  var imageCaptureRef by remember { mutableStateOf<ImageCapture?>(null) }

  val cameraPermissionLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
      hasCameraPermission = granted
      requestedCameraOnce = true
    }

  val galleryLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
      if (uri != null) {
        scanBusy = true
        scanErrorText = null
        scope.launch {
          val result = CardOcrHelper.recognizeFromUri(context, uri)
          scanBusy = false
          result
            .onSuccess { draft ->
              torchEnabled = false
              onDraftCaptured(draft)
            }
            .onFailure {
              scanErrorText = "Couldn't read card digits"
            }
        }
      }
    }

  LaunchedEffect(Unit) {
    hasCameraPermission =
      ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
        PackageManager.PERMISSION_GRANTED
    if (!hasCameraPermission && !requestedCameraOnce) {
      requestedCameraOnce = true
      cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
    }
  }

  // Observe actual hardware torch state so UI always reflects device flash truthfully
  DisposableEffect(cameraRef, lifecycleOwner) {
    val cam = cameraRef ?: return@DisposableEffect onDispose {}
    hasTorchUnit = cam.cameraInfo.hasFlashUnit()
    val observer = androidx.lifecycle.Observer<Int> { state ->
      torchEnabled = (state == TorchState.ON)
    }
    cam.cameraInfo.torchState.observe(lifecycleOwner, observer)
    onDispose {
      cam.cameraInfo.torchState.removeObserver(observer)
    }
  }

  Column(
    modifier = modifier.fillMaxWidth(),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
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
          torchRequested = torchEnabled,
          onCameraBound = { cam, capture ->
            cameraRef = cam
            imageCaptureRef = capture
            hasTorchUnit = cam.cameraInfo.hasFlashUnit()
          },
          onDetectedComplete = { completeDraft ->
            if (!scanBusy) {
              torchEnabled = false
              onDraftCaptured(completeDraft)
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
            text = "Camera access needed",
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

      // Top-right vertical utility stack: Torch on top, Photo directly below Torch
      if (!scanBusy) {
        Column(
          modifier =
            Modifier
              .align(Alignment.TopEnd)
              .padding(22.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
        ) {
          if (hasCameraPermission && hasTorchUnit) {
            Box(
              modifier =
                Modifier
                  .size(40.dp)
                  .clip(CircleShape)
                  .background(if (torchEnabled) Color.White else Color.Black.copy(alpha = 0.58f))
                  .clickable {
                    val next = !torchEnabled
                    torchEnabled = next
                    cameraRef?.cameraControl?.enableTorch(next)
                  },
              contentAlignment = Alignment.Center,
            ) {
              Icon(
                imageVector = DeckIcons.Torch,
                contentDescription = if (torchEnabled) "Turn off torch" else "Turn on torch",
                tint = if (torchEnabled) Color(0xFF101012) else Color.White,
                modifier = Modifier.size(18.dp),
              )
            }
          }

          Box(
            modifier =
              Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(Color.Black.copy(alpha = 0.58f))
                .clickable {
                  scanErrorText = null
                  galleryLauncher.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                  )
                },
            contentAlignment = Alignment.Center,
          ) {
            Icon(
              imageVector = DeckIcons.Photo,
              contentDescription = "Choose photo",
              tint = Color.White,
              modifier = Modifier.size(18.dp),
            )
          }
        }
      }

      if (scanBusy) {
        Box(
          modifier =
            Modifier
              .fillMaxSize()
              .background(Color.Black.copy(alpha = 0.68f)),
          contentAlignment = Alignment.Center,
        ) {
          CircularProgressIndicator(
            color = Color.White,
            strokeWidth = 3.dp,
            modifier = Modifier.size(34.dp),
          )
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
        val capture = imageCaptureRef
        if (hasCameraPermission && capture != null) {
          scanBusy = true
          scanErrorText = null
          capture.takePicture(
            mainExecutor,
            object : ImageCapture.OnImageCapturedCallback() {
              override fun onCaptureSuccess(image: ImageProxy) {
                scope.launch {
                  val res = CardOcrHelper.recognizeFromCapturedImage(image)
                  scanBusy = false
                  res
                    .onSuccess { draft ->
                      torchEnabled = false
                      onDraftCaptured(draft)
                    }
                    .onFailure {
                      scanErrorText = "Couldn't read card digits"
                    }
                }
              }

              override fun onError(exception: ImageCaptureException) {
                scanBusy = false
                scanErrorText = "Couldn't capture photo"
              }
            },
          )
        } else {
          scanErrorText = null
          galleryLauncher.launch(
            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
          )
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
      } else {
        Icon(DeckIcons.Camera, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.size(8.dp))
        Text(if (hasCameraPermission) "Scan" else "Choose photo", fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
      }
    }

    OutlinedButton(
      onClick = {
        scanErrorText = null
        torchEnabled = false
        onSwitchToManual()
      },
      enabled = !scanBusy,
      shape = CircleShape,
      border = BorderStroke(1.dp, Color(0x1E000000)),
      colors =
        ButtonDefaults.outlinedButtonColors(
          containerColor = Color(0xFFF6F6F8),
          contentColor = Color(0xFF101012),
        ),
      modifier = Modifier.fillMaxWidth().height(50.dp),
    ) {
      Text(manualLabel, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
    }
  }
}

@Composable
fun CarrierSelectorRow(
  selected: CardNetwork,
  onSelect: (CardNetwork) -> Unit,
  unselectedBg: Color = Color(0xFFF1F1F4),
) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    CARD_CARRIER_CHOICES.forEach { net ->
      val active = selected == net
      Box(
        modifier =
          Modifier
            .weight(1f)
            .height(36.dp)
            .clip(CircleShape)
            .background(if (active) Color(0xFF101012) else unselectedBg)
            .clickable { onSelect(net) },
        contentAlignment = Alignment.Center,
      ) {
        Text(
          text = net.label,
          color = if (active) Color.White else Color(0xFF5A5A60),
          fontSize = 12.sp,
          fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
          maxLines = 1,
        )
      }
    }
  }
}

@Composable
fun CleanRowInput(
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
) {
  Column(
    modifier = modifier.fillMaxWidth().padding(vertical = 11.dp),
    verticalArrangement = Arrangement.spacedBy(2.dp),
  ) {
    Text(
      text = label,
      color = Color(0xFF69696E),
      fontSize = 12.sp,
      fontWeight = FontWeight.Medium,
    )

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

private val BEST_FOR_CATEGORIES =
  listOf(
    "Travel & lounges",
    "Dining & food",
    "Online shopping",
    "Groceries",
    "Fuel & commute",
    "Bills & utilities",
    "Movies & events",
    "Everyday UPI",
    "Zero forex",
    "Cashback & rewards",
  )

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun BestForPickerRow(
  value: String,
  onValueChange: (String) -> Unit,
  fieldDescription: String = "Best for note",
  modifier: Modifier = Modifier,
) {
  var showSheet by remember { mutableStateOf(false) }
  val focusManager = LocalFocusManager.current
  val keyboardController = LocalSoftwareKeyboardController.current

  fun hideKeyboard() {
    focusManager.clearFocus(force = true)
    keyboardController?.hide()
  }

  Row(
    modifier =
      modifier
        .fillMaxWidth()
        .clickable {
          hideKeyboard()
          showSheet = true
        }
        .padding(vertical = 11.dp)
        .semantics { contentDescription = fieldDescription },
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.SpaceBetween,
  ) {
    Column(
      modifier = Modifier.weight(1f),
      verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
      Text(
        text = "Best for (optional)",
        color = Color(0xFF69696E),
        fontSize = 12.sp,
        fontWeight = FontWeight.Medium,
      )
      Text(
        text = value.ifBlank { "Choose a category" },
        color = if (value.isBlank()) Color(0xFF919198) else Color(0xFF101012),
        fontSize = 15.sp,
        fontWeight = if (value.isBlank()) FontWeight.Normal else FontWeight.Medium,
      )
    }
    Box(
      modifier =
        Modifier
          .padding(start = 8.dp)
          .size(30.dp)
          .clip(CircleShape)
          .background(Color(0xFFF0F0F4)),
      contentAlignment = Alignment.Center,
    ) {
      Icon(
        imageVector = DeckIcons.ChevronDown,
        contentDescription = "Choose category",
        tint = Color(0xFF171718),
        modifier = Modifier.size(16.dp),
      )
    }
  }

  if (showSheet) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var showCustomInput by remember(value) {
      mutableStateOf(value.isNotBlank() && value !in BEST_FOR_CATEGORIES)
    }
    var customDraft by remember(value) { mutableStateOf(value) }

    ModalBottomSheet(
      onDismissRequest = {
        hideKeyboard()
        showSheet = false
      },
      sheetState = sheetState,
      containerColor = Color(0xFFF6F6F8),
      shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
    ) {
      Column(
        modifier =
          Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp)
            .padding(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = "Best for",
            color = Color(0xFF111216),
            fontSize = 19.sp,
            fontWeight = FontWeight.SemiBold,
          )
          if (value.isNotBlank()) {
            TextButton(
              onClick = {
                hideKeyboard()
                onValueChange("")
                showSheet = false
              },
            ) {
              Text("Clear", color = Color(0xFF646873), fontSize = 14.sp, fontWeight = FontWeight.Medium)
            }
          }
        }

        FlowRow(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          BEST_FOR_CATEGORIES.forEach { category ->
            val selected = value == category
            Box(
              modifier =
                Modifier
                  .clip(CircleShape)
                  .background(if (selected) Color(0xFF111216) else Color.White)
                  .border(1.dp, if (selected) Color(0xFF111216) else Color(0x14000000), CircleShape)
                  .clickable {
                    hideKeyboard()
                    onValueChange(category)
                    showSheet = false
                  }
                  .padding(horizontal = 14.dp, vertical = 9.dp),
            ) {
              Text(
                text = category,
                color = if (selected) Color.White else Color(0xFF171718),
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
              )
            }
          }
        }

        if (!showCustomInput) {
          Row(
            modifier =
              Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(Color.White)
                .border(1.dp, Color(0x12000000), RoundedCornerShape(14.dp))
                .clickable { showCustomInput = true }
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Text(
              text = "Write a custom note…",
              color = Color(0xFF646873),
              fontSize = 14.sp,
              fontWeight = FontWeight.Medium,
            )
            Text(
              text = "+",
              color = Color(0xFF111216),
              fontSize = 16.sp,
              fontWeight = FontWeight.Medium,
            )
          }
        } else {
          Row(
            modifier =
              Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(Color.White)
                .border(1.dp, Color(0x1A000000), RoundedCornerShape(14.dp))
                .padding(start = 14.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            BasicTextField(
              value = customDraft,
              onValueChange = { customDraft = it.take(36) },
              singleLine = true,
              textStyle = TextStyle(color = Color(0xFF101012), fontSize = 15.sp, fontWeight = FontWeight.Medium),
              cursorBrush = SolidColor(Color(0xFF101012)),
              modifier = Modifier.weight(1f),
              decorationBox = { inner ->
                if (customDraft.isEmpty()) {
                  Text("e.g. Airport lounge, Forex", color = Color(0xFF919198), fontSize = 15.sp)
                }
                inner()
              },
            )
            Box(
              modifier =
                Modifier
                  .clip(CircleShape)
                  .background(Color(0xFF111216))
                  .clickable {
                    hideKeyboard()
                    onValueChange(customDraft.trim())
                    showSheet = false
                  }
                  .padding(horizontal = 14.dp, vertical = 8.dp),
            ) {
              Text("Save", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            }
          }
        }
      }
    }
  }
}

@Composable
fun SheetDivider() {
  Box(
    modifier =
      Modifier
        .fillMaxWidth()
        .height(1.dp)
        .background(Color(0xFFE3E3E6)),
  )
}

@Composable
fun FinishSwatchRail(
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
fun FinishSwatchDot(finish: CardFinish, sizeDp: Int) {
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
  torchRequested: Boolean,
  onCameraBound: (Camera, ImageCapture) -> Unit,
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
  val torchState by rememberUpdatedState(torchRequested)
  val onDetectedState by rememberUpdatedState(onDetectedComplete)

  var previewView by remember { mutableStateOf<PreviewView?>(null) }
  var boundCamera by remember { mutableStateOf<Camera?>(null) }

  LaunchedEffect(torchRequested, boundCamera) {
    runCatching { boundCamera?.cameraControl?.enableTorch(torchRequested) }
  }

  DisposableEffect(Unit) {
    onDispose {
      analysisExecutor.shutdownNow()
    }
  }

  DisposableEffect(lifecycleOwner, previewView) {
    val view = previewView ?: return@DisposableEffect onDispose {}
    val cameraProviderFuture = ProcessCameraProvider.getInstance(context)
    var boundProvider: ProcessCameraProvider? = null
    var lastCandidateNumber = ""
    var consensusCount = 0
    var passCounter = 0
    var detectedAlready = false
    var isProcessingFrame = false

    val listener =
      Runnable {
        val provider = runCatching { cameraProviderFuture.get() }.getOrNull() ?: return@Runnable
        boundProvider = provider

        val sharedAspect =
          AspectRatioStrategy(AspectRatio.RATIO_16_9, AspectRatioStrategy.FALLBACK_RULE_AUTO)

        val previewSelector =
          ResolutionSelector.Builder()
            .setAspectRatioStrategy(sharedAspect)
            .build()

        val preview =
          Preview.Builder()
            .setResolutionSelector(previewSelector)
            .build()
            .also { it.surfaceProvider = view.surfaceProvider }

        val imageCapture =
          ImageCapture.Builder()
            .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
            .setResolutionSelector(previewSelector)
            .build()

        val analysisSelector =
          ResolutionSelector.Builder()
            .setAspectRatioStrategy(sharedAspect)
            .setResolutionStrategy(
              ResolutionStrategy(
                Size(1920, 1080),
                ResolutionStrategy.FALLBACK_RULE_CLOSEST_HIGHER_THEN_LOWER,
              ),
            )
            .build()

        val analysis =
          ImageAnalysis.Builder()
            .setResolutionSelector(analysisSelector)
            .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
            .build()

        analysis.setAnalyzer(analysisExecutor) { imageProxy ->
          if (!enabledState || detectedAlready || isProcessingFrame) {
            imageProxy.close()
            return@setAnalyzer
          }
          isProcessingFrame = true
          val passIdx = passCounter++
          CardOcrHelper.analyzeLiveFrame(
            imageProxy = imageProxy,
            passIndex = passIdx,
            onResult = { draft ->
              val num = draft.number
              if (CardFormatter.isValidLuhn(num) && num.length in 15..16 && !detectedAlready) {
                if (num == lastCandidateNumber) {
                  consensusCount += 1
                } else {
                  lastCandidateNumber = num
                  consensusCount = 1
                }
                if (consensusCount >= 2) {
                  detectedAlready = true
                  mainExecutor.execute { onDetectedState(draft) }
                }
              }
            },
            onError = {},
            onComplete = { isProcessingFrame = false },
          )
        }

        runCatching {
          provider.unbindAll()
          val camera =
            provider.bindToLifecycle(
              lifecycleOwner,
              CameraSelector.DEFAULT_BACK_CAMERA,
              preview,
              imageCapture,
              analysis,
            )
          boundCamera = camera
          if (torchState) {
            camera.cameraControl.enableTorch(true)
          }
          onCameraBound(camera, imageCapture)
        }
      }

    cameraProviderFuture.addListener(listener, mainExecutor)

    onDispose {
      runCatching { boundCamera?.cameraControl?.enableTorch(false) }
      boundProvider?.unbindAll()
    }
  }

  AndroidView(
    factory = { ctx ->
      PreviewView(ctx).apply {
        implementationMode = PreviewView.ImplementationMode.COMPATIBLE
        scaleType = PreviewView.ScaleType.FILL_CENTER
        previewView = this
      }
    },
    modifier =
      modifier.pointerInput(boundCamera) {
        detectTapGestures { offset ->
          val cam = boundCamera ?: return@detectTapGestures
          val factory = SurfaceOrientedMeteringPointFactory(size.width.toFloat(), size.height.toFloat())
          val point = factory.createPoint(offset.x, offset.y)
          val action =
            FocusMeteringAction.Builder(point, FocusMeteringAction.FLAG_AF or FocusMeteringAction.FLAG_AE)
              .setAutoCancelDuration(4, TimeUnit.SECONDS)
              .build()
          runCatching { cam.cameraControl.startFocusAndMetering(action) }
        }
      },
  )
}
