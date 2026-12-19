package com.deck.wallet.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.RectF
import android.net.Uri
import android.provider.Settings
import android.util.Size
import androidx.activity.compose.BackHandler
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
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size as ComposeSize
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.Observer
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.deck.wallet.model.CardFormatter
import com.deck.wallet.model.ScannedCardDraft
import com.deck.wallet.ocr.CardOcrHelper
import com.deck.wallet.ocr.LiveScanObservation
import com.deck.wallet.ui.theme.DeckIcons
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private val ScannerGreen = Color(0xFF16A34A)
private val ScannerGreenBright = Color(0xFF22C55E)
private val ScannerSurface = Color(0xE6111216)
private val ScannerPillDark = Color(0xBD111216)

/**
 * Full-frame, zero-box live card scanner powered by CameraX + ML Kit.
 * Reads 13-16 digit card numbers anywhere in frame, highlights detected digits/expiry/CVV
 * in green directly on the live feed, captures expiry/CVV automatically if visible,
 * and never blocks completion when CVV isn't on the same side.
 */
@Composable
fun FullFrameCardScannerScreen(
  onCaptured: (ScannedCardDraft) -> Unit,
  onManualEntry: () -> Unit,
  onDismiss: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val lifecycleOwner = LocalLifecycleOwner.current
  val haptics = LocalHapticFeedback.current
  val mainExecutor = remember(context) { ContextCompat.getMainExecutor(context) }
  val scope = rememberCoroutineScope()

  val latestOnCaptured by rememberUpdatedState(onCaptured)
  val latestOnDismiss by rememberUpdatedState(onDismiss)

  var hasCameraPermission by remember {
    mutableStateOf(
      ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
        PackageManager.PERMISSION_GRANTED,
    )
  }
  var requestedCameraOnce by remember { mutableStateOf(false) }
  var torchEnabled by remember { mutableStateOf(false) }
  var hasTorchUnit by remember { mutableStateOf(false) }
  var scanBusy by remember { mutableStateOf(false) }
  var errorHint by remember { mutableStateOf<String?>(null) }

  // Progressive captured fields
  var lockedPan by remember { mutableStateOf("") }
  var lockedExpiry by remember { mutableStateOf("") }
  var lockedCvv by remember { mutableStateOf("") }
  var lockedFinishId by remember { mutableStateOf<String?>(null) }
  var finishedOnce by remember { mutableStateOf(false) }

  // Live highlight bounding boxes from the latest OCR frame
  var liveObs by remember { mutableStateOf(LiveScanObservation()) }
  var lastBoxTimestamp by remember { mutableLongStateOf(0L) }
  var lastCandidatePan by remember { mutableStateOf("") }
  var panConsensus by remember { mutableStateOf(0) }
  var lastCandidateCvv by remember { mutableStateOf("") }
  var cvvConsensus by remember { mutableStateOf(0) }
  var steadyDigitFrames by remember { mutableStateOf(0) }
  var emptyDigitFrames by remember { mutableStateOf(0) }
  var lastAutoSnapMs by remember { mutableLongStateOf(0L) }

  var cameraRef by remember { mutableStateOf<Camera?>(null) }
  var imageCaptureRef by remember { mutableStateOf<ImageCapture?>(null) }

  // Clear stale bounding boxes when the card leaves the frame
  LaunchedEffect(lastBoxTimestamp) {
    if (lastBoxTimestamp == 0L) return@LaunchedEffect
    delay(750L)
    if (System.currentTimeMillis() - lastBoxTimestamp >= 720L) {
      liveObs = LiveScanObservation()
    }
  }

  fun finishWithCurrentDraft(overrideDraft: ScannedCardDraft? = null) {
    if (finishedOnce) return
    finishedOnce = true
    torchEnabled = false
    runCatching { cameraRef?.cameraControl?.enableTorch(false) }
    val draft =
      overrideDraft
        ?: ScannedCardDraft(
          number = lockedPan,
          expiry = lockedExpiry,
          cvv = lockedCvv,
          finishId = lockedFinishId,
        )
    latestOnCaptured(draft)
  }

  fun resetCaptured() {
    lockedPan = ""
    lockedExpiry = ""
    lockedCvv = ""
    lockedFinishId = null
    lastCandidatePan = ""
    panConsensus = 0
    lastCandidateCvv = ""
    cvvConsensus = 0
    liveObs = LiveScanObservation()
    errorHint = null
    finishedOnce = false
  }

  // Auto-finish immediately once a valid card number is locked (brief 280ms green flash
  // so the user sees the green lock on screen, then puts the digits directly into the sheet).
  val autoFinishProgress = remember { Animatable(0f) }
  val allCaptured = lockedPan.isNotEmpty() && lockedExpiry.isNotEmpty() && lockedCvv.isNotEmpty()
  LaunchedEffect(lockedPan, scanBusy, finishedOnce) {
    if (lockedPan.isEmpty() || scanBusy || finishedOnce) {
      autoFinishProgress.snapTo(0f)
      return@LaunchedEffect
    }
    autoFinishProgress.snapTo(0f)
    autoFinishProgress.animateTo(
      targetValue = 1f,
      animationSpec = tween(durationMillis = 280, easing = LinearEasing),
    )
    finishWithCurrentDraft()
  }

  // Periodic macro auto-focus while searching so card digits stay sharp without tapping
  LaunchedEffect(cameraRef, hasCameraPermission, lockedPan, scanBusy, finishedOnce) {
    val cam = cameraRef ?: return@LaunchedEffect
    if (!hasCameraPermission || lockedPan.isNotEmpty() || scanBusy || finishedOnce) return@LaunchedEffect
    while (lockedPan.isEmpty() && !scanBusy && !finishedOnce) {
      runCatching {
        val factory = SurfaceOrientedMeteringPointFactory(1f, 1f)
        val point = factory.createPoint(0.5f, 0.5f)
        val action =
          FocusMeteringAction.Builder(point, FocusMeteringAction.FLAG_AF or FocusMeteringAction.FLAG_AE)
            .setAutoCancelDuration(2, TimeUnit.SECONDS)
            .build()
        cam.cameraControl.startFocusAndMetering(action)
      }
      delay(2200L)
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
        scanBusy = true
        errorHint = null
        scope.launch {
          val result = CardOcrHelper.recognizeFromUri(context, uri)
          scanBusy = false
          result
            .onSuccess { draft ->
              haptics.performHapticFeedback(HapticFeedbackType.LongPress)
              finishWithCurrentDraft(
                draft.copy(
                  expiry = draft.expiry.ifEmpty { lockedExpiry },
                  cvv = draft.cvv.ifEmpty { lockedCvv },
                ),
              )
            }
            .onFailure {
              errorHint = "Couldn't read card digits from photo"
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

  DisposableEffect(cameraRef, lifecycleOwner) {
    val cam = cameraRef ?: return@DisposableEffect onDispose {}
    hasTorchUnit = cam.cameraInfo.hasFlashUnit()
    val observer = Observer<Int> { state -> torchEnabled = (state == TorchState.ON) }
    cam.cameraInfo.torchState.observe(lifecycleOwner, observer)
    onDispose { cam.cameraInfo.torchState.removeObserver(observer) }
  }

  BackHandler {
    torchEnabled = false
    runCatching { cameraRef?.cameraControl?.enableTorch(false) }
    latestOnDismiss()
  }

  val hasPan = lockedPan.isNotEmpty()
  val seeingDigits = liveObs.panBoxes.isNotEmpty() || liveObs.candidateBoxes.isNotEmpty()
  val statusBg by
    animateColorAsState(
      targetValue =
        when {
          hasPan -> ScannerGreen
          seeingDigits -> Color(0xD9154728)
          else -> ScannerPillDark
        },
      animationSpec = tween(durationMillis = 180),
      label = "scanner_status_bg",
    )
  val statusText =
    when {
      scanBusy -> "Capturing sharp shot"
      allCaptured -> "Card captured"
      hasPan && lockedExpiry.isNotEmpty() -> "Got number & expiry"
      hasPan && lockedCvv.isNotEmpty() -> "Got number & CVV"
      hasPan -> "Number found"
      liveObs.panBoxes.isNotEmpty() -> "Locking card"
      liveObs.candidateBoxes.isNotEmpty() -> "Reading digits"
      else -> "Scanning"
    }

  Box(
    modifier =
      modifier
        .fillMaxSize()
        .background(Color(0xFF0B0C0E)),
  ) {
    if (hasCameraPermission) {
      FullFrameCameraFeed(
        scanningEnabled = !scanBusy && !finishedOnce,
        torchRequested = torchEnabled,
        needsFinishSample = hasPan && lockedFinishId == null,
        onCameraBound = { cam, capture ->
          cameraRef = cam
          imageCaptureRef = capture
          hasTorchUnit = cam.cameraInfo.hasFlashUnit()
        },
        onObservation = { obs ->
          if (finishedOnce || scanBusy) return@FullFrameCameraFeed
          if (
            obs.panBoxes.isNotEmpty() ||
            obs.expiryBox != null ||
            obs.cvvBox != null ||
            obs.candidateBoxes.isNotEmpty()
          ) {
            liveObs = obs
            lastBoxTimestamp = System.currentTimeMillis()
          }

          val candidatePan = obs.draft.number
          val isPlausiblePan = candidatePan.length in 15..16 && CardFormatter.isValidLuhn(candidatePan)
          if (lockedPan.isEmpty() && isPlausiblePan) {
            lockedPan = candidatePan
            if (obs.draft.finishId != null && lockedFinishId == null) {
              lockedFinishId = obs.draft.finishId
            }
            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
            errorHint = null
          } else if (lockedPan.isNotEmpty() && obs.draft.finishId != null && lockedFinishId == null) {
            lockedFinishId = obs.draft.finishId
          }

          // Auto-snap a sharp full-res ImageCapture frame when digit clusters stay steady (~400ms)
          val seeingAnyDigits = obs.candidateBoxes.isNotEmpty() || obs.panBoxes.isNotEmpty()
          if (lockedPan.isEmpty() && !isPlausiblePan) {
            if (seeingAnyDigits) {
              steadyDigitFrames += 1
              emptyDigitFrames = 0
              val nowMs = System.currentTimeMillis()
              val capture = imageCaptureRef
              if (steadyDigitFrames >= 3 && capture != null && nowMs - lastAutoSnapMs > 1500L) {
                lastAutoSnapMs = nowMs
                steadyDigitFrames = 0
                scanBusy = true
                errorHint = null
                capture.takePicture(
                  mainExecutor,
                  object : ImageCapture.OnImageCapturedCallback() {
                    override fun onCaptureSuccess(image: ImageProxy) {
                      scope.launch {
                        val res = CardOcrHelper.recognizeFromCapturedImage(image)
                        scanBusy = false
                        res
                          .onSuccess { draft ->
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            finishWithCurrentDraft(
                              draft.copy(
                                expiry = draft.expiry.ifEmpty { lockedExpiry },
                                cvv = draft.cvv.ifEmpty { lockedCvv },
                              ),
                            )
                          }
                          .onFailure {
                            lastAutoSnapMs = System.currentTimeMillis()
                          }
                      }
                    }

                    override fun onError(exception: ImageCaptureException) {
                      scanBusy = false
                    }
                  },
                )
              }
            } else {
              emptyDigitFrames += 1
              if (emptyDigitFrames >= 2) {
                steadyDigitFrames = 0
              }
            }
          }

          val candidateExpiry = obs.draft.expiry
          if (lockedExpiry.isEmpty() && candidateExpiry.isNotEmpty() && CardFormatter.isValidExpiry(candidateExpiry)) {
            lockedExpiry = candidateExpiry
            if (lockedPan.isNotEmpty()) {
              haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            }
          }

          val candidateCvv = obs.draft.cvv
          if (lockedCvv.isEmpty() && candidateCvv.isNotEmpty()) {
            val activePan = lockedPan.ifEmpty { lastCandidatePan }
            val matchesPanSlice = activePan.length >= 13 && activePan.contains(candidateCvv)
            if (obs.isCvvLabeled) {
              lockedCvv = candidateCvv
              if (lockedPan.isNotEmpty()) {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
              }
            } else if (!matchesPanSlice) {
              if (candidateCvv == lastCandidateCvv) {
                cvvConsensus += 1
              } else {
                lastCandidateCvv = candidateCvv
                cvvConsensus = 1
              }
              if (cvvConsensus >= 2) {
                lockedCvv = candidateCvv
                if (lockedPan.isNotEmpty()) {
                  haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                }
              }
            }
          }
        },
        modifier = Modifier.fillMaxSize(),
      )

      // Full-frame live green bounding highlight overlay (no center box!)
      LiveHighlightOverlay(
        observation = liveObs,
        panLocked = hasPan,
        modifier = Modifier.fillMaxSize(),
      )
    } else {
      Column(
        modifier =
          Modifier
            .align(Alignment.Center)
            .padding(horizontal = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Icon(
          imageVector = DeckIcons.Camera,
          contentDescription = null,
          tint = Color.White,
          modifier = Modifier.size(34.dp),
        )
        Text(
          text = "Camera access needed to scan cards",
          color = Color.White,
          fontSize = 15.sp,
          textAlign = TextAlign.Center,
        )
        TextButton(
          onClick = {
            val openSettings =
              requestedCameraOnce &&
                ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) !=
                PackageManager.PERMISSION_GRANTED
            if (openSettings) {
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
          Text("Enable camera", color = ScannerGreenBright, fontWeight = FontWeight.SemiBold)
        }
      }
    }

    // Top bar: close, live color-changing status pill, torch & photo stack
    Row(
      modifier =
        Modifier
          .fillMaxWidth()
          .statusBarsPadding()
          .padding(horizontal = 16.dp, vertical = 12.dp)
          .align(Alignment.TopCenter),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.Top,
    ) {
      Box(
        modifier =
          Modifier
            .size(40.dp)
            .clip(CircleShape)
            .background(ScannerPillDark)
            .border(1.dp, Color.White.copy(alpha = 0.14f), CircleShape)
            .clickable {
              torchEnabled = false
              runCatching { cameraRef?.cameraControl?.enableTorch(false) }
              latestOnDismiss()
            },
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = DeckIcons.Close,
          contentDescription = "Close scanner",
          tint = Color.White,
          modifier = Modifier.size(18.dp),
        )
      }

      Row(
        modifier =
          Modifier
            .height(40.dp)
            .clip(CircleShape)
            .background(statusBg)
            .border(
              1.dp,
              if (hasPan || seeingDigits) ScannerGreenBright.copy(alpha = 0.55f)
              else Color.White.copy(alpha = 0.14f),
              CircleShape,
            )
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        if (hasPan) {
          Icon(
            imageVector = DeckIcons.Check,
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier.size(15.dp),
          )
        } else {
          Box(
            modifier =
              Modifier
                .size(7.dp)
                .clip(CircleShape)
                .background(if (seeingDigits) ScannerGreenBright else Color.White.copy(alpha = 0.65f)),
          )
        }
        Text(
          text = statusText,
          color = Color.White,
          fontSize = 13.sp,
          fontWeight = FontWeight.Medium,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }

      Column(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
      ) {
        if (hasCameraPermission && hasTorchUnit) {
          Box(
            modifier =
              Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(if (torchEnabled) Color.White else ScannerPillDark)
                .border(1.dp, Color.White.copy(alpha = 0.14f), CircleShape)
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
              .background(ScannerPillDark)
              .border(1.dp, Color.White.copy(alpha = 0.14f), CircleShape)
              .clickable(enabled = !scanBusy) {
                errorHint = null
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

    // Bottom floating status & action panel
    Column(
      modifier =
        Modifier
          .align(Alignment.BottomCenter)
          .fillMaxWidth()
          .navigationBarsPadding()
          .padding(horizontal = 16.dp, vertical = 16.dp)
          .clip(RoundedCornerShape(24.dp))
          .background(ScannerSurface)
          .border(1.dp, Color.White.copy(alpha = 0.10f), RoundedCornerShape(24.dp))
          .padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      if (hasPan) {
        Text(
          text = CardFormatter.formatInputGroups(lockedPan),
          color = Color.White,
          fontSize = 18.sp,
          fontWeight = FontWeight.SemiBold,
          style = TextStyle(fontFeatureSettings = "tnum"),
          maxLines = 1,
          modifier = Modifier.fillMaxWidth(),
          textAlign = TextAlign.Center,
        )
      } else {
        Text(
          text = errorHint ?: "Point anywhere at the card",
          color = if (errorHint != null) Color(0xFFFCA5A5) else Color.White.copy(alpha = 0.78f),
          fontSize = 13.sp,
          fontWeight = FontWeight.Normal,
          textAlign = TextAlign.Center,
          modifier = Modifier.fillMaxWidth(),
        )
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        FieldStatusChip(
          label = "Number",
          value = if (hasPan) "•••• ${lockedPan.takeLast(4)}" else "—",
          captured = hasPan,
          modifier = Modifier.weight(1f),
        )
        FieldStatusChip(
          label = "Expiry",
          value = lockedExpiry.ifEmpty { "Optional" },
          captured = lockedExpiry.isNotEmpty(),
          modifier = Modifier.weight(1f),
        )
        FieldStatusChip(
          label = "CVV",
          value = lockedCvv.ifEmpty { "Optional" },
          captured = lockedCvv.isNotEmpty(),
          modifier = Modifier.weight(1f),
        )
      }

      if (hasPan) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          OutlinedButton(
            onClick = { resetCaptured() },
            shape = CircleShape,
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.18f)),
            colors =
              ButtonDefaults.outlinedButtonColors(
                containerColor = Color.Transparent,
                contentColor = Color.White,
              ),
            modifier = Modifier.height(48.dp),
          ) {
            Text("Rescan", fontSize = 14.sp, fontWeight = FontWeight.Medium)
          }

          Box(
            modifier =
              Modifier
                .weight(1f)
                .height(48.dp)
                .clip(CircleShape)
                .background(ScannerGreen)
                .clickable { finishWithCurrentDraft() },
          ) {
            // Subtle progress fill showing exact auto-finish countdown
            Box(
              modifier =
                Modifier
                  .fillMaxWidth(autoFinishProgress.value.coerceIn(0f, 1f))
                  .height(48.dp)
                  .background(Color.White.copy(alpha = 0.16f)),
            )
            Row(
              modifier = Modifier.fillMaxSize(),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.Center,
            ) {
              Icon(
                imageVector = DeckIcons.Check,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(16.dp),
              )
              Spacer(Modifier.width(6.dp))
              Text(
                text = "Use card",
                color = Color.White,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
              )
            }
          }
        }
      } else {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Box(
            modifier =
              Modifier
                .weight(1f)
                .height(48.dp)
                .clip(CircleShape)
                .background(Color(0xFF23252A))
                .border(1.dp, Color.White.copy(alpha = 0.10f), CircleShape)
                .clickable(enabled = !scanBusy) {
                  torchEnabled = false
                  runCatching { cameraRef?.cameraControl?.enableTorch(false) }
                  onManualEntry()
                },
            contentAlignment = Alignment.Center,
          ) {
            Text(
              text = "Enter manually",
              color = Color.White,
              fontSize = 15.sp,
              fontWeight = FontWeight.Medium,
            )
          }

          if (hasCameraPermission) {
            Row(
              modifier =
                Modifier
                  .height(48.dp)
                  .clip(CircleShape)
                  .background(Color.White)
                  .clickable(enabled = !scanBusy && imageCaptureRef != null) {
                    val capture = imageCaptureRef ?: return@clickable
                    scanBusy = true
                    errorHint = null
                    capture.takePicture(
                      mainExecutor,
                      object : ImageCapture.OnImageCapturedCallback() {
                        override fun onCaptureSuccess(image: ImageProxy) {
                          scope.launch {
                            val res = CardOcrHelper.recognizeFromCapturedImage(image)
                            scanBusy = false
                            res
                              .onSuccess { draft ->
                                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                finishWithCurrentDraft(
                                  draft.copy(
                                    expiry = draft.expiry.ifEmpty { lockedExpiry },
                                    cvv = draft.cvv.ifEmpty { lockedCvv },
                                  ),
                                )
                              }
                              .onFailure {
                                errorHint = "No card number spotted — try brighter light"
                              }
                          }
                        }

                        override fun onError(exception: ImageCaptureException) {
                          scanBusy = false
                          errorHint = "Couldn't capture frame"
                        }
                      },
                    )
                  }
                  .padding(horizontal = 18.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(7.dp),
            ) {
              if (scanBusy) {
                CircularProgressIndicator(
                  color = Color(0xFF101012),
                  strokeWidth = 2.dp,
                  modifier = Modifier.size(16.dp),
                )
              } else {
                Icon(
                  imageVector = DeckIcons.Camera,
                  contentDescription = "Snap full-resolution frame",
                  tint = Color(0xFF101012),
                  modifier = Modifier.size(18.dp),
                )
                Text(
                  text = "Snap",
                  color = Color(0xFF101012),
                  fontSize = 14.sp,
                  fontWeight = FontWeight.SemiBold,
                )
              }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun FieldStatusChip(
  label: String,
  value: String,
  captured: Boolean,
  modifier: Modifier = Modifier,
) {
  val bg by
    animateColorAsState(
      targetValue = if (captured) ScannerGreen.copy(alpha = 0.22f) else Color(0xFF1B1D22),
      animationSpec = tween(durationMillis = 160),
      label = "field_chip_bg",
    )
  val borderColor by
    animateColorAsState(
      targetValue = if (captured) ScannerGreenBright.copy(alpha = 0.65f) else Color.White.copy(alpha = 0.08f),
      animationSpec = tween(durationMillis = 160),
      label = "field_chip_border",
    )

  Column(
    modifier =
      modifier
        .clip(RoundedCornerShape(14.dp))
        .background(bg)
        .border(1.dp, borderColor, RoundedCornerShape(14.dp))
        .padding(horizontal = 10.dp, vertical = 8.dp),
    verticalArrangement = Arrangement.spacedBy(2.dp),
  ) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
      if (captured) {
        Icon(
          imageVector = DeckIcons.Check,
          contentDescription = null,
          tint = ScannerGreenBright,
          modifier = Modifier.size(11.dp),
        )
      }
      Text(
        text = label,
        color = if (captured) ScannerGreenBright else Color.White.copy(alpha = 0.54f),
        fontSize = 11.sp,
        fontWeight = FontWeight.Medium,
        maxLines = 1,
      )
    }
    Text(
      text = value,
      color = if (captured) Color.White else Color.White.copy(alpha = 0.42f),
      fontSize = 12.sp,
      fontWeight = FontWeight.Medium,
      style = TextStyle(fontFeatureSettings = "tnum"),
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
    )
  }
}

@Composable
private fun LiveHighlightOverlay(
  observation: LiveScanObservation,
  panLocked: Boolean,
  modifier: Modifier = Modifier,
) {
  Canvas(modifier = modifier) {
    val imgW = observation.imageWidth.toFloat()
    val imgH = observation.imageHeight.toFloat()
    if (imgW <= 1f || imgH <= 1f) return@Canvas

    // Exact FILL_CENTER mapping matching PreviewView
    val scale = maxOf(size.width / imgW, size.height / imgH)
    val offsetX = (size.width - imgW * scale) / 2f
    val offsetY = (size.height - imgH * scale) / 2f

    fun mapRect(src: RectF, padDp: Float): Pair<Offset, ComposeSize> {
      val pad = padDp.dp.toPx()
      val left = (src.left * scale + offsetX - pad).coerceAtLeast(0f)
      val top = (src.top * scale + offsetY - pad).coerceAtLeast(0f)
      val right = (src.right * scale + offsetX + pad).coerceAtMost(size.width)
      val bottom = (src.bottom * scale + offsetY + pad).coerceAtMost(size.height)
      return Offset(left, top) to ComposeSize((right - left).coerceAtLeast(0f), (bottom - top).coerceAtLeast(0f))
    }

    // Subtle white outlines over 4+ digit clusters while searching
    if (!panLocked && observation.panBoxes.isEmpty()) {
      val strokePx = 1.5.dp.toPx()
      val radius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
      for (rect in observation.candidateBoxes) {
        val (topLeft, boxSize) = mapRect(rect, padDp = 4f)
        drawRoundRect(
          color = Color.White.copy(alpha = 0.55f),
          topLeft = topLeft,
          size = boxSize,
          cornerRadius = radius,
          style = Stroke(width = strokePx),
        )
      }
    }

    // Crisp green highlights directly on detected PAN groups
    val panStroke = Stroke(width = 2.5.dp.toPx())
    val greenRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx())
    for (rect in observation.panBoxes) {
      val (topLeft, boxSize) = mapRect(rect, padDp = 5f)
      drawRoundRect(
        color = ScannerGreenBright.copy(alpha = 0.22f),
        topLeft = topLeft,
        size = boxSize,
        cornerRadius = greenRadius,
      )
      drawRoundRect(
        color = ScannerGreenBright,
        topLeft = topLeft,
        size = boxSize,
        cornerRadius = greenRadius,
        style = panStroke,
      )
    }

    // Expiry & CVV green highlights
    val secondaryStroke = Stroke(width = 2.dp.toPx())
    val secondaryRadius = CornerRadius(7.dp.toPx(), 7.dp.toPx())
    listOfNotNull(observation.expiryBox, observation.cvvBox).forEach { rect ->
      val (topLeft, boxSize) = mapRect(rect, padDp = 4f)
      drawRoundRect(
        color = ScannerGreenBright.copy(alpha = 0.18f),
        topLeft = topLeft,
        size = boxSize,
        cornerRadius = secondaryRadius,
      )
      drawRoundRect(
        color = ScannerGreenBright,
        topLeft = topLeft,
        size = boxSize,
        cornerRadius = secondaryRadius,
        style = secondaryStroke,
      )
    }
  }
}

@Composable
private fun FullFrameCameraFeed(
  scanningEnabled: Boolean,
  torchRequested: Boolean,
  needsFinishSample: Boolean,
  onCameraBound: (Camera, ImageCapture) -> Unit,
  onObservation: (LiveScanObservation) -> Unit,
  modifier: Modifier = Modifier,
) {
  if (LocalInspectionMode.current) {
    Box(modifier = modifier.background(Color(0xFF1A1C20)))
    return
  }

  val context = LocalContext.current
  val lifecycleOwner = LocalLifecycleOwner.current
  val mainExecutor = remember(context) { ContextCompat.getMainExecutor(context) }
  val analysisExecutor = remember { Executors.newSingleThreadExecutor() }

  val enabledState by rememberUpdatedState(scanningEnabled)
  val torchState by rememberUpdatedState(torchRequested)
  val finishSampleState by rememberUpdatedState(needsFinishSample)
  val onObservationState by rememberUpdatedState(onObservation)

  var previewView by remember { mutableStateOf<PreviewView?>(null) }
  var boundCamera by remember { mutableStateOf<Camera?>(null) }

  LaunchedEffect(torchRequested, boundCamera) {
    runCatching { boundCamera?.cameraControl?.enableTorch(torchRequested) }
  }

  DisposableEffect(Unit) {
    onDispose { analysisExecutor.shutdownNow() }
  }

  DisposableEffect(lifecycleOwner, previewView) {
    val view = previewView ?: return@DisposableEffect onDispose {}
    val cameraProviderFuture = ProcessCameraProvider.getInstance(context)
    var boundProvider: ProcessCameraProvider? = null
    var isProcessingFrame = false
    var frameCounter = 0

    val listener =
      Runnable {
        val provider = runCatching { cameraProviderFuture.get() }.getOrNull() ?: return@Runnable
        boundProvider = provider

        // 4:3 matches native camera sensor width for minimal left/right cropping
        val sharedAspect =
          AspectRatioStrategy(AspectRatio.RATIO_4_3, AspectRatioStrategy.FALLBACK_RULE_AUTO)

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
                Size(1600, 1200),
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
          if (!enabledState || isProcessingFrame) {
            imageProxy.close()
            return@setAnalyzer
          }
          isProcessingFrame = true
          val idx = frameCounter++
          CardOcrHelper.analyzeLiveFrameFast(
            imageProxy = imageProxy,
            frameIndex = idx,
            sampleCardFinish = finishSampleState,
            onResult = { obs -> mainExecutor.execute { onObservationState(obs) } },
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
          if (torchState) camera.cameraControl.enableTorch(true)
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
