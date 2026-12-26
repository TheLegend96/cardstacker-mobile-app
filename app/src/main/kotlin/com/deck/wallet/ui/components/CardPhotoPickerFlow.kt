package com.deck.wallet.ui.components

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Matrix as AndroidMatrix
import android.net.Uri
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateOffsetAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.deck.wallet.R
import com.deck.wallet.data.CardImageVault
import com.deck.wallet.model.CardFinish
import com.deck.wallet.ui.theme.DeckIcons
import com.google.mlkit.vision.documentscanner.GmsDocumentScannerOptions
import com.google.mlkit.vision.documentscanner.GmsDocumentScanning
import com.google.mlkit.vision.documentscanner.GmsDocumentScanningResult
import java.util.concurrent.Executors
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private val DeckCanvasStone = Color(0xFFEAEAEF)
private val DeckSurfaceWhite = Color(0xFFFFFFFF)
private val DeckInkDark = Color(0xFF141518)
private val DeckMutedGrey = Color(0xFF6B6B72)

/**
 * Coordinates the optional custom front card photo flow:
 * 1. Source sheet (`Take photo`, `Choose from gallery`, optional `Remove photo`)
 * 2. Deck-styled CameraX live auto-frame viewfinder
 * 3. Deck-styled 4-pointer rounded cropper with automatic dominant back-color extraction
 */
@Composable
fun CardCustomPhotoCoordinator(
  showSourceSheet: Boolean,
  hasCustomPhoto: Boolean,
  onDismissSourceSheet: () -> Unit,
  onCustomPhotoSaved: (imageId: String, colorAnalysis: CapturedCardColorAnalysis) -> Unit,
  onRemoveCustomPhoto: () -> Unit,
) {
  val context = LocalContext.current
  val haptics = LocalHapticFeedback.current
  val scope = rememberCoroutineScope()

  var showCameraCapture by remember { mutableStateOf(false) }
  var pendingBitmap by remember { mutableStateOf<Bitmap?>(null) }
  var pendingCorners by remember { mutableStateOf<List<Offset>?>(null) }
  var isDecodingUri by remember { mutableStateOf(false) }

  val mlKitScannerLauncher =
    rememberLauncherForActivityResult(
      contract = ActivityResultContracts.StartIntentSenderForResult(),
    ) { result ->
      if (result.resultCode == Activity.RESULT_OK) {
        val scannedUri =
          runCatching {
            GmsDocumentScanningResult.fromActivityResultIntent(result.data)
              ?.pages
              ?.firstOrNull()
              ?.imageUri
          }.getOrNull()
        if (scannedUri != null) {
          isDecodingUri = true
          scope.launch {
            val savedResult =
              runCatching {
                withContext(Dispatchers.IO) {
                  val decoded = decodeOrientedBitmap(context, scannedUri) ?: return@withContext null
                  val framed = fitScannedCardToFrame(decoded)
                  if (framed !== decoded) {
                    decoded.recycle()
                  }
                  val analysis = analyzeCapturedCardColor(framed)
                  // Keep framed unrecycled: CardImageVault caches framed.asImageBitmap() in memoryCache.
                  val savedId = CardImageVault.saveCardFront(context, framed)
                  savedId to analysis
                }
              }.getOrNull()
            isDecodingUri = false
            if (savedResult != null) {
              haptics.performHapticFeedback(HapticFeedbackType.LongPress)
              onCustomPhotoSaved(savedResult.first, savedResult.second)
            } else {
              Toast.makeText(context, "Could not read scanned card", Toast.LENGTH_SHORT).show()
            }
          }
        }
      }
    }

  val launchDocumentScanner: () -> Unit = {
    val hostActivity = context.findActivity()
    if (hostActivity == null) {
      showCameraCapture = true
    } else {
      runCatching {
        val options =
          GmsDocumentScannerOptions.Builder()
            .setGalleryImportAllowed(true)
            .setPageLimit(1)
            .setResultFormats(GmsDocumentScannerOptions.RESULT_FORMAT_JPEG)
            .setScannerMode(GmsDocumentScannerOptions.SCANNER_MODE_BASE)
            .build()
        GmsDocumentScanning.getClient(options)
          .getStartScanIntent(hostActivity)
          .addOnSuccessListener { intentSender ->
            runCatching {
              mlKitScannerLauncher.launch(IntentSenderRequest.Builder(intentSender).build())
            }.onFailure {
              showCameraCapture = true
            }
          }
          .addOnFailureListener {
            // Graceful offline/Play-Services fallback to Deck's built-in CameraX edge capture
            showCameraCapture = true
          }
      }.onFailure {
        showCameraCapture = true
      }
    }
  }

  val galleryLauncher =
    rememberLauncherForActivityResult(
      contract = ActivityResultContracts.GetContent(),
    ) { uri: Uri? ->
      if (uri != null) {
        isDecodingUri = true
        scope.launch {
          val decoded = withContext(Dispatchers.IO) { decodeOrientedBitmap(context, uri) }
          isDecodingUri = false
          if (decoded != null) {
            pendingCorners = null
            pendingBitmap = decoded
          } else {
            Toast.makeText(context, "Could not open image", Toast.LENGTH_SHORT).show()
          }
        }
      }
    }

  if (showSourceSheet) {
    CardPhotoSourceSheet(
      hasCustomPhoto = hasCustomPhoto,
      onDismiss = onDismissSourceSheet,
      onTakePhoto = {
        onDismissSourceSheet()
        launchDocumentScanner()
      },
      onPickGallery = {
        onDismissSourceSheet()
        galleryLauncher.launch("image/*")
      },
      onRemove = {
        onDismissSourceSheet()
        onRemoveCustomPhoto()
      },
    )
  }

  if (isDecodingUri) {
    Dialog(
      onDismissRequest = {},
      properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
      Box(
        modifier = Modifier.fillMaxSize().background(Color(0x88101114)),
        contentAlignment = Alignment.Center,
      ) {
        CircularProgressIndicator(color = Color.White, strokeWidth = 2.5.dp)
      }
    }
  }

  if (showCameraCapture) {
    CardAutoSnapCameraDialog(
      onDismiss = { showCameraCapture = false },
      onSwitchToGallery = {
        showCameraCapture = false
        galleryLauncher.launch("image/*")
      },
      onCaptured = { capturedBitmap, detectedCorners ->
        showCameraCapture = false
        pendingCorners = detectedCorners
        pendingBitmap = capturedBitmap
      },
    )
  }

  val cropBitmap = pendingBitmap
  if (cropBitmap != null) {
    CardFourCornerCropDialog(
      bitmap = cropBitmap,
      initialCorners = pendingCorners,
      onRetake = {
        pendingBitmap = null
        pendingCorners = null
        showCameraCapture = true
      },
      onCancel = {
        pendingBitmap = null
        pendingCorners = null
      },
      onSaved = { savedId, colorAnalysis ->
        pendingBitmap = null
        pendingCorners = null
        onCustomPhotoSaved(savedId, colorAnalysis)
      },
    )
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CardPhotoSourceSheet(
  hasCustomPhoto: Boolean,
  onDismiss: () -> Unit,
  onTakePhoto: () -> Unit,
  onPickGallery: () -> Unit,
  onRemove: () -> Unit,
) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    containerColor = Color.White,
    shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
    dragHandle = null,
  ) {
    Column(
      modifier =
        Modifier
          .fillMaxWidth()
          .padding(horizontal = 20.dp, vertical = 20.dp)
          .navigationBarsPadding(),
      verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
          Text(
            text = "Card photo",
            fontSize = 18.sp,
            fontWeight = FontWeight.SemiBold,
            color = DeckInkDark,
          )
          Text(
            text = "Optional front photo, stored encrypted on device",
            fontSize = 12.sp,
            color = DeckMutedGrey,
          )
        }
        Box(
          modifier =
            Modifier
              .size(34.dp)
              .clip(CircleShape)
              .background(Color(0xFFF3F3F6))
              .clickable { onDismiss() },
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = DeckIcons.Close,
            contentDescription = "Close",
            tint = DeckInkDark,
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
        PhotoSourceActionRow(
          icon = DeckIcons.Camera,
          title = "Take photo",
          subtitle = "Auto-frames card edges",
          tint = DeckInkDark,
          onClick = onTakePhoto,
        )
        Box(
          modifier =
            Modifier
              .fillMaxWidth()
              .padding(horizontal = 16.dp)
              .height(1.dp)
              .background(Color(0xFFE5E5EA)),
        )
        PhotoSourceActionRow(
          icon = DeckIcons.Photo,
          title = "Choose from gallery",
          subtitle = "Pick photo and trim corners",
          tint = DeckInkDark,
          onClick = onPickGallery,
        )
        if (hasCustomPhoto) {
          Box(
            modifier =
              Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .height(1.dp)
                .background(Color(0xFFE5E5EA)),
          )
          PhotoSourceActionRow(
            icon = DeckIcons.Trash,
            title = "Remove photo",
            subtitle = "Use preset card finish",
            tint = Color(0xFFB42318),
            onClick = onRemove,
          )
        }
      }
    }
  }
}

@Composable
private fun PhotoSourceActionRow(
  icon: ImageVector,
  title: String,
  subtitle: String,
  tint: Color,
  onClick: () -> Unit,
) {
  Row(
    modifier =
      Modifier
        .fillMaxWidth()
        .clickable { onClick() }
        .padding(horizontal = 16.dp, vertical = 14.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    Box(
      modifier =
        Modifier
          .size(38.dp)
          .clip(CircleShape)
          .background(Color.White),
      contentAlignment = Alignment.Center,
    ) {
      Icon(
        imageVector = icon,
        contentDescription = null,
        tint = tint,
        modifier = Modifier.size(18.dp),
      )
    }
    Column(
      modifier = Modifier.weight(1f),
      verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
      Text(
        text = title,
        fontSize = 15.sp,
        fontWeight = FontWeight.Medium,
        color = tint,
      )
      Text(
        text = subtitle,
        fontSize = 12.sp,
        color = DeckMutedGrey,
      )
    }
  }
}

@Composable
fun CardAutoSnapCameraDialog(
  onDismiss: () -> Unit,
  onSwitchToGallery: () -> Unit,
  onCaptured: (Bitmap, List<Offset>?) -> Unit,
) {
  val context = LocalContext.current
  val lifecycleOwner = LocalLifecycleOwner.current
  val haptics = LocalHapticFeedback.current

  var hasPermission by remember {
    mutableStateOf(
      ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
        PackageManager.PERMISSION_GRANTED,
    )
  }
  var requestedOnce by remember { mutableStateOf(false) }
  var permanentlyDenied by remember { mutableStateOf(false) }

  val permissionLauncher =
    rememberLauncherForActivityResult(
      contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
      hasPermission = granted
      requestedOnce = true
      if (!granted) {
        val activity = context.findActivity()
        permanentlyDenied =
          activity != null &&
            !ActivityCompat.shouldShowRequestPermissionRationale(
              activity,
              Manifest.permission.CAMERA,
            )
      } else {
        permanentlyDenied = false
      }
    }

  LaunchedEffect(Unit) {
    if (!hasPermission && !requestedOnce) {
      requestedOnce = true
      permissionLauncher.launch(Manifest.permission.CAMERA)
    }
  }

  var torchEnabled by remember { mutableStateOf(false) }
  var autoSnapEnabled by remember { mutableStateOf(true) }
  var isCapturing by remember { mutableStateOf(false) }
  var detectedQuad by remember { mutableStateOf<DetectedCardQuad?>(null) }
  var steadyProgress by remember { mutableFloatStateOf(0f) }
  var autoCaptureTriggered by remember { mutableStateOf(false) }
  var lastAnalysisNs by remember { mutableLongStateOf(0L) }

  val detector = remember { CardQuadDetector() }
  val analysisExecutor = remember { Executors.newSingleThreadExecutor() }
  val mainExecutor = remember { ContextCompat.getMainExecutor(context) }

  var boundCamera by remember { mutableStateOf<Camera?>(null) }
  var imageCapture by remember { mutableStateOf<ImageCapture?>(null) }

  DisposableEffect(Unit) {
    onDispose {
      runCatching { ProcessCameraProvider.getInstance(context).get().unbindAll() }
      analysisExecutor.shutdown()
    }
  }

  LaunchedEffect(torchEnabled, boundCamera) {
    boundCamera?.cameraControl?.enableTorch(torchEnabled)
  }

  fun triggerCapture(lockedCorners: List<Offset>?) {
    val capture = imageCapture ?: return
    if (isCapturing) return
    isCapturing = true
    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
    capture.takePicture(
      mainExecutor,
      object : ImageCapture.OnImageCapturedCallback() {
        override fun onCaptureSuccess(image: ImageProxy) {
          val decoded =
            try {
              decodeCapturedImageProxy(image)
            } finally {
              image.close()
            }
          isCapturing = false
          if (decoded != null) {
            onCaptured(decoded, lockedCorners)
          } else {
            autoCaptureTriggered = false
            detector.reset()
          }
        }

        override fun onError(exception: ImageCaptureException) {
          isCapturing = false
          autoCaptureTriggered = false
          detector.reset()
        }
      },
    )
  }

  LaunchedEffect(steadyProgress, autoSnapEnabled, detectedQuad) {
    if (autoSnapEnabled &&
      !autoCaptureTriggered &&
      !isCapturing &&
      detectedQuad != null &&
      steadyProgress >= 1f
    ) {
      autoCaptureTriggered = true
      delay(80L)
      triggerCapture(detectedQuad?.corners)
    }
  }

  Dialog(
    onDismissRequest = onDismiss,
    properties =
      DialogProperties(
        usePlatformDefaultWidth = false,
        decorFitsSystemWindows = false,
      ),
  ) {
    Column(
      modifier =
        Modifier
          .fillMaxSize()
          .background(DeckCanvasStone)
          .statusBarsPadding()
          .navigationBarsPadding(),
    ) {
      // Deck-branded header bar
      Row(
        modifier =
          Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Box(
          modifier =
            Modifier
              .size(40.dp)
              .shadow(2.dp, CircleShape, ambientColor = Color(0x14000000))
              .clip(CircleShape)
              .background(DeckSurfaceWhite)
              .border(1.dp, Color.Black.copy(alpha = 0.08f), CircleShape)
              .clickable { onDismiss() },
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = DeckIcons.Close,
            contentDescription = "Close camera",
            tint = DeckInkDark,
            modifier = Modifier.size(16.dp),
          )
        }

        val statusLabel =
          when {
            !hasPermission -> "Camera permission"
            isCapturing -> "Snapping"
            detectedQuad != null && autoSnapEnabled && steadyProgress > 0.15f -> "Hold steady"
            detectedQuad != null -> "Card locked"
            else -> "Aim at card"
          }
        val statusDotColor by
          animateColorAsState(
            targetValue =
              when {
                detectedQuad != null && steadyProgress >= 0.45f -> Color(0xFF16803C)
                detectedQuad != null -> DeckInkDark
                else -> Color(0xFF9A9AA2)
              },
            label = "cam_status_dot",
          )

        Row(
          modifier =
            Modifier
              .shadow(2.dp, CircleShape, ambientColor = Color(0x12000000))
              .clip(CircleShape)
              .background(DeckSurfaceWhite)
              .border(1.dp, Color.Black.copy(alpha = 0.08f), CircleShape)
              .padding(horizontal = 12.dp, vertical = 8.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Image(
            painter = painterResource(id = R.drawable.walletdeck_emblem),
            contentDescription = null,
            contentScale = ContentScale.Fit,
            modifier = Modifier.size(18.dp),
          )
          Box(
            modifier =
              Modifier
                .size(6.dp)
                .clip(CircleShape)
                .background(statusDotColor),
          )
          Text(
            text = statusLabel,
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
            color = DeckInkDark,
          )
        }

        Box(
          modifier =
            Modifier
              .size(40.dp)
              .shadow(2.dp, CircleShape, ambientColor = Color(0x14000000))
              .clip(CircleShape)
              .background(if (torchEnabled) DeckInkDark else DeckSurfaceWhite)
              .border(1.dp, Color.Black.copy(alpha = 0.08f), CircleShape)
              .clickable(enabled = hasPermission) { torchEnabled = !torchEnabled },
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = DeckIcons.Torch,
            contentDescription = "Flash",
            tint = if (torchEnabled) Color.White else DeckInkDark,
            modifier = Modifier.size(17.dp),
          )
        }
      }

      // Framed rounded camera stage inside Deck's stone shell
      Box(
        modifier =
          Modifier
            .fillMaxWidth()
            .weight(1f)
            .padding(horizontal = 16.dp)
            .shadow(8.dp, RoundedCornerShape(24.dp), ambientColor = Color(0x1A000000))
            .clip(RoundedCornerShape(24.dp))
            .background(Color(0xFF15161A))
            .border(1.dp, Color.Black.copy(alpha = 0.10f), RoundedCornerShape(24.dp)),
      ) {
        if (!hasPermission) {
          Column(
            modifier =
              Modifier
                .fillMaxSize()
                .background(Color(0xFFF6F6F8))
                .padding(horizontal = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
          ) {
            Box(
              modifier =
                Modifier
                  .size(60.dp)
                  .clip(CircleShape)
                  .background(DeckCanvasStone),
              contentAlignment = Alignment.Center,
            ) {
              Icon(
                imageVector = DeckIcons.Camera,
                contentDescription = null,
                tint = DeckInkDark,
                modifier = Modifier.size(26.dp),
              )
            }
            Spacer(modifier = Modifier.height(14.dp))
            Text(
              text = "Camera access needed",
              fontSize = 17.sp,
              fontWeight = FontWeight.SemiBold,
              color = DeckInkDark,
              textAlign = TextAlign.Center,
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
              text = "Snap your card front or choose a photo from gallery.",
              fontSize = 13.sp,
              color = DeckMutedGrey,
              textAlign = TextAlign.Center,
            )
            Spacer(modifier = Modifier.height(22.dp))
            Button(
              onClick = {
                if (!permanentlyDenied) {
                  permissionLauncher.launch(Manifest.permission.CAMERA)
                } else {
                  val intent =
                    Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                      data = Uri.fromParts("package", context.packageName, null)
                    }
                  runCatching { context.startActivity(intent) }.onFailure {
                    permissionLauncher.launch(Manifest.permission.CAMERA)
                  }
                }
              },
              shape = CircleShape,
              colors =
                ButtonDefaults.buttonColors(
                  containerColor = DeckInkDark,
                  contentColor = Color.White,
                ),
              modifier = Modifier.fillMaxWidth().height(48.dp),
            ) {
              Text(
                text = if (permanentlyDenied) "Open settings" else "Allow camera",
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
              )
            }
            Spacer(modifier = Modifier.height(10.dp))
            Button(
              onClick = onSwitchToGallery,
              shape = CircleShape,
              colors =
                ButtonDefaults.buttonColors(
                  containerColor = Color.White,
                  contentColor = DeckInkDark,
                ),
              modifier =
                Modifier
                  .fillMaxWidth()
                  .height(48.dp)
                  .border(1.dp, Color.Black.copy(alpha = 0.08f), CircleShape),
            ) {
              Text(
                text = "Choose from gallery",
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
              )
            }
          }
        } else {
          val previewView =
            remember {
              PreviewView(context).apply {
                scaleType = PreviewView.ScaleType.FILL_CENTER
                implementationMode = PreviewView.ImplementationMode.COMPATIBLE
              }
            }

          LaunchedEffect(previewView, lifecycleOwner) {
            val cameraProviderFuture = ProcessCameraProvider.getInstance(context)
            cameraProviderFuture.addListener(
              {
                val cameraProvider = runCatching { cameraProviderFuture.get() }.getOrNull()
                  ?: return@addListener

                val preview =
                  Preview.Builder().build().also {
                    it.setSurfaceProvider(previewView.surfaceProvider)
                  }
                val capture =
                  ImageCapture.Builder()
                    .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
                    .build()
                val analysis =
                  ImageAnalysis.Builder()
                    .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                    .build()
                    .also { analyzerUseCase ->
                      analyzerUseCase.setAnalyzer(analysisExecutor) { imageProxy ->
                        try {
                          val nowNs = System.nanoTime()
                          if (nowNs - lastAnalysisNs >= 65_000_000L && !isCapturing) {
                            lastAnalysisNs = nowNs
                            val (quad, steady) =
                              detector.analyze(imageProxy, System.currentTimeMillis())
                            mainExecutor.execute {
                              detectedQuad = quad
                              steadyProgress = steady
                            }
                          }
                        } finally {
                          imageProxy.close()
                        }
                      }
                    }

                runCatching {
                  cameraProvider.unbindAll()
                  val camera =
                    cameraProvider.bindToLifecycle(
                      lifecycleOwner,
                      CameraSelector.DEFAULT_BACK_CAMERA,
                      preview,
                      capture,
                      analysis,
                    )
                  boundCamera = camera
                  imageCapture = capture
                }
              },
              mainExecutor,
            )
          }

          AndroidView(
            factory = { previewView },
            modifier = Modifier.fillMaxSize(),
          )

          CameraQuadOverlay(
            quad = detectedQuad,
            steadyProgress = steadyProgress,
            autoSnapEnabled = autoSnapEnabled,
            modifier = Modifier.fillMaxSize(),
          )
        }
      }

      // Deck tactile bottom control deck
      Row(
        modifier =
          Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 18.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Row(
          modifier =
            Modifier
              .shadow(2.dp, CircleShape, ambientColor = Color(0x14000000))
              .clip(CircleShape)
              .background(DeckSurfaceWhite)
              .border(1.dp, Color.Black.copy(alpha = 0.08f), CircleShape)
              .clickable { onSwitchToGallery() }
              .padding(horizontal = 14.dp, vertical = 10.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Icon(
            imageVector = DeckIcons.Photo,
            contentDescription = "Gallery",
            tint = DeckInkDark,
            modifier = Modifier.size(16.dp),
          )
          Text(
            text = "Gallery",
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
            color = DeckInkDark,
          )
        }

        // Tactile circular shutter clasp (mirrors Deck's signature clasp)
        Box(
          modifier =
            Modifier
              .size(68.dp)
              .shadow(6.dp, CircleShape, ambientColor = Color(0x22000000))
              .clip(CircleShape)
              .background(DeckSurfaceWhite)
              .border(3.dp, DeckInkDark, CircleShape)
              .padding(6.dp)
              .clip(CircleShape)
              .background(if (isCapturing || !hasPermission) Color(0xFFD0D0D6) else DeckInkDark)
              .clickable(enabled = !isCapturing && hasPermission) {
                triggerCapture(detectedQuad?.corners)
              },
        )

        Row(
          modifier =
            Modifier
              .shadow(2.dp, CircleShape, ambientColor = Color(0x14000000))
              .clip(CircleShape)
              .background(if (autoSnapEnabled) DeckInkDark else DeckSurfaceWhite)
              .border(1.dp, Color.Black.copy(alpha = 0.08f), CircleShape)
              .clickable(enabled = hasPermission) { autoSnapEnabled = !autoSnapEnabled }
              .padding(horizontal = 14.dp, vertical = 10.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = if (autoSnapEnabled) "Auto on" else "Manual",
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
            color = if (autoSnapEnabled) Color.White else DeckInkDark,
          )
        }
      }
    }
  }
}

@Composable
private fun CameraQuadOverlay(
  quad: DetectedCardQuad?,
  steadyProgress: Float,
  autoSnapEnabled: Boolean,
  modifier: Modifier = Modifier,
) {
  val corner0 by
    animateOffsetAsState(
      targetValue = quad?.corners?.getOrNull(0) ?: Offset(0.10f, 0.34f),
      animationSpec = tween(durationMillis = 90),
      label = "q0",
    )
  val corner1 by
    animateOffsetAsState(
      targetValue = quad?.corners?.getOrNull(1) ?: Offset(0.90f, 0.34f),
      animationSpec = tween(durationMillis = 90),
      label = "q1",
    )
  val corner2 by
    animateOffsetAsState(
      targetValue = quad?.corners?.getOrNull(2) ?: Offset(0.90f, 0.64f),
      animationSpec = tween(durationMillis = 90),
      label = "q2",
    )
  val corner3 by
    animateOffsetAsState(
      targetValue = quad?.corners?.getOrNull(3) ?: Offset(0.10f, 0.64f),
      animationSpec = tween(durationMillis = 90),
      label = "q3",
    )
  val strokeColor by
    animateColorAsState(
      targetValue =
        when {
          quad != null && autoSnapEnabled && steadyProgress >= 0.45f -> Color(0xFF34C759)
          quad != null -> Color.White
          else -> Color.White.copy(alpha = 0.56f)
        },
      label = "quad_stroke",
    )

  Canvas(modifier = modifier) {
    val boxW = size.width
    val boxH = size.height
    if (boxW <= 1f || boxH <= 1f) return@Canvas

    if (quad != null) {
      val srcAspect = quad.sourceAspectRatio.coerceAtLeast(0.1f)
      val boxAspect = boxW / boxH
      val drawW: Float
      val drawH: Float
      val offX: Float
      val offY: Float
      if (srcAspect > boxAspect) {
        drawH = boxH
        drawW = boxH * srcAspect
        offX = (boxW - drawW) * 0.5f
        offY = 0f
      } else {
        drawW = boxW
        drawH = boxW / srcAspect
        offX = 0f
        offY = (boxH - drawH) * 0.5f
      }
      val mapped =
        listOf(corner0, corner1, corner2, corner3).map { p ->
          Offset(offX + p.x * drawW, offY + p.y * drawH)
        }

      val roundedPath = buildRoundedQuadPath(mapped, cornerFraction = 0.08f)
      val outerAndHole =
        Path().apply {
          fillType = PathFillType.EvenOdd
          addRect(Rect(0f, 0f, boxW, boxH))
          addPath(roundedPath)
        }
      drawPath(outerAndHole, Color.Black.copy(alpha = 0.40f))
      drawPath(
        path = roundedPath,
        color = strokeColor.copy(alpha = 0.94f),
        style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
      )

      mapped.forEach { pt ->
        drawCircle(color = strokeColor, radius = 6.dp.toPx(), center = pt)
      }
    } else {
      val guideW = boxW * 0.86f
      val guideH = guideW / (5f / 3f)
      val left = (boxW - guideW) * 0.5f
      val top = (boxH - guideH) * 0.5f
      val r = 16.dp.toPx()

      val scrimPath =
        Path().apply {
          fillType = PathFillType.EvenOdd
          addRect(Rect(0f, 0f, boxW, boxH))
          addRoundRect(
            RoundRect(
              left = left,
              top = top,
              right = left + guideW,
              bottom = top + guideH,
              cornerRadius = CornerRadius(r, r),
            ),
          )
        }
      drawPath(scrimPath, Color.Black.copy(alpha = 0.42f))
      drawRoundRect(
        color = Color.White.copy(alpha = 0.62f),
        topLeft = Offset(left, top),
        size = Size(guideW, guideH),
        cornerRadius = CornerRadius(r, r),
        style =
          Stroke(
            width = 1.5.dp.toPx(),
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(18f, 14f), 0f),
          ),
      )
    }
  }
}

/**
 * Deck-styled 4-pointer rounded-corner cropper showing live front card preview and the
 * auto-detected card back background color before saving.
 */
@Composable
fun CardFourCornerCropDialog(
  bitmap: Bitmap,
  initialCorners: List<Offset>?,
  onRetake: () -> Unit,
  onCancel: () -> Unit,
  onSaved: (imageId: String, colorAnalysis: CapturedCardColorAnalysis) -> Unit,
) {
  val context = LocalContext.current
  val density = LocalDensity.current
  val haptics = LocalHapticFeedback.current
  val scope = rememberCoroutineScope()

  var workingBitmap by remember(bitmap) { mutableStateOf(bitmap) }
  val workingAspect =
    remember(workingBitmap) {
      workingBitmap.width.toFloat() / workingBitmap.height.coerceAtLeast(1).toFloat()
    }
  var corners by
    remember(workingBitmap) {
      mutableStateOf(
        if (initialCorners != null && initialCorners.size == 4 && workingBitmap == bitmap) {
          initialCorners
        } else {
          defaultCardCorners(workingAspect)
        },
      )
    }

  var activeCornerIndex by remember { mutableStateOf<Int?>(null) }
  var isSaving by remember { mutableStateOf(false) }
  var previewBitmap by remember { mutableStateOf<ImageBitmap?>(null) }
  var liveColorAnalysis by remember { mutableStateOf<CapturedCardColorAnalysis?>(null) }

  LaunchedEffect(workingBitmap, corners) {
    delay(if (activeCornerIndex != null) 55L else 0L)
    val (previewImg, analysis) =
      withContext(Dispatchers.Default) {
        val warped = warpCardQuad(workingBitmap, corners, 350, 210)
        warped.asImageBitmap() to analyzeCapturedCardColor(warped)
      }
    previewBitmap = previewImg
    liveColorAnalysis = analysis
  }

  Dialog(
    onDismissRequest = { if (!isSaving) onCancel() },
    properties =
      DialogProperties(
        usePlatformDefaultWidth = false,
        decorFitsSystemWindows = false,
      ),
  ) {
    Column(
      modifier =
        Modifier
          .fillMaxSize()
          .background(DeckCanvasStone)
          .statusBarsPadding()
          .navigationBarsPadding(),
    ) {
      // Deck light-stone top navigation bar
      Row(
        modifier =
          Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Box(
          modifier =
            Modifier
              .size(40.dp)
              .shadow(2.dp, CircleShape, ambientColor = Color(0x14000000))
              .clip(CircleShape)
              .background(DeckSurfaceWhite)
              .border(1.dp, Color.Black.copy(alpha = 0.08f), CircleShape)
              .clickable(enabled = !isSaving) { onCancel() },
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = DeckIcons.ArrowLeft,
            contentDescription = "Back",
            tint = DeckInkDark,
            modifier = Modifier.size(16.dp),
          )
        }

        Text(
          text = "Trim card corners",
          fontSize = 15.sp,
          fontWeight = FontWeight.SemiBold,
          color = DeckInkDark,
        )

        Row(
          modifier =
            Modifier
              .shadow(2.dp, CircleShape, ambientColor = Color(0x12000000))
              .clip(CircleShape)
              .background(DeckSurfaceWhite)
              .border(1.dp, Color.Black.copy(alpha = 0.08f), CircleShape)
              .clickable(enabled = !isSaving) {
                corners = defaultCardCorners(workingAspect)
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
              }
              .padding(horizontal = 14.dp, vertical = 9.dp),
        ) {
          Text(
            text = "Reset",
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
            color = DeckInkDark,
          )
        }
      }

      // Live card front preview + matched back color indicator + rotate pill
      Row(
        modifier =
          Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(DeckSurfaceWhite)
            .border(1.dp, Color.Black.copy(alpha = 0.06f), RoundedCornerShape(16.dp))
            .padding(10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Box(
          modifier =
            Modifier
              .width(104.dp)
              .aspectRatio(5f / 3f)
              .clip(RoundedCornerShape(10.dp))
              .background(Color(0xFFE7E7EC))
              .border(0.75.dp, Color.Black.copy(alpha = 0.10f), RoundedCornerShape(10.dp)),
          contentAlignment = Alignment.Center,
        ) {
          val preview = previewBitmap
          if (preview != null) {
            Image(
              bitmap = preview,
              contentDescription = "Rounded card preview",
              contentScale = ContentScale.Crop,
              modifier = Modifier.fillMaxSize(),
            )
          }
        }

        Column(
          modifier = Modifier.weight(1f),
          verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          Text(
            text = "Card front preview",
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            color = DeckInkDark,
            maxLines = 1,
          )
          val analysis = liveColorAnalysis
          val backColor =
            if (analysis?.dominantColorArgb != null) {
              Color(analysis.dominantColorArgb)
            } else {
              CardFinish.entries.firstOrNull { it.id == analysis?.matchedFinishId }?.baseColor
                ?: CardFinish.OBSIDIAN.baseColor
            }
          val backLabel =
            if (analysis?.dominantColorArgb != null) "Back auto-matched"
            else "Suggested card back"
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Box(
              modifier =
                Modifier
                  .size(12.dp)
                  .clip(CircleShape)
                  .background(backColor)
                  .border(0.75.dp, Color.Black.copy(alpha = 0.18f), CircleShape),
            )
            Text(
              text = backLabel,
              fontSize = 11.sp,
              color = DeckMutedGrey,
              maxLines = 1,
            )
          }
        }

        Row(
          modifier =
            Modifier
              .clip(CircleShape)
              .background(Color(0xFFF3F3F6))
              .clickable(enabled = !isSaving) {
                val rotMatrix = AndroidMatrix().apply { postRotate(90f) }
                workingBitmap =
                  Bitmap.createBitmap(
                    workingBitmap,
                    0,
                    0,
                    workingBitmap.width,
                    workingBitmap.height,
                    rotMatrix,
                    true,
                  )
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
              }
              .padding(horizontal = 12.dp, vertical = 8.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
          Icon(
            imageVector = RotateCwIcon,
            contentDescription = "Rotate 90 degrees",
            tint = DeckInkDark,
            modifier = Modifier.size(14.dp),
          )
          Text(
            text = "Rotate",
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            color = DeckInkDark,
            maxLines = 1,
            softWrap = false,
          )
        }
      }

      // Main 4-pointer crop workspace inside rounded matte tray
      val imageBitmap = remember(workingBitmap) { workingBitmap.asImageBitmap() }
      var canvasSize by remember { mutableStateOf(IntSize.Zero) }
      val touchRadiusPx = with(density) { 44.dp.toPx() }
      val loupeSizePx = with(density) { 96.dp.toPx() }

      Box(
        modifier =
          Modifier
            .fillMaxWidth()
            .weight(1f)
            .padding(horizontal = 16.dp, vertical = 10.dp)
            .shadow(6.dp, RoundedCornerShape(20.dp), ambientColor = Color(0x16000000))
            .clip(RoundedCornerShape(20.dp))
            .background(Color(0xFF15161A))
            .border(1.dp, Color.Black.copy(alpha = 0.08f), RoundedCornerShape(20.dp))
            .padding(10.dp)
            .onSizeChanged { canvasSize = it },
      ) {
        val drawRect =
          remember(canvasSize, workingAspect) {
            if (canvasSize.width <= 0 || canvasSize.height <= 0) {
              Rect.Zero
            } else {
              val cw = canvasSize.width.toFloat()
              val ch = canvasSize.height.toFloat()
              val canvasAspect = cw / ch
              val dw: Float
              val dh: Float
              if (workingAspect > canvasAspect) {
                dw = cw
                dh = cw / workingAspect
              } else {
                dh = ch
                dw = ch * workingAspect
              }
              val left = (cw - dw) * 0.5f
              val top = (ch - dh) * 0.5f
              Rect(left, top, left + dw, top + dh)
            }
          }

        Canvas(modifier = Modifier.fillMaxSize()) {
          if (drawRect.width <= 0f || drawRect.height <= 0f) return@Canvas

          drawImage(
            image = imageBitmap,
            srcOffset = IntOffset.Zero,
            srcSize = IntSize(imageBitmap.width, imageBitmap.height),
            dstOffset = IntOffset(drawRect.left.roundToInt(), drawRect.top.roundToInt()),
            dstSize = IntSize(drawRect.width.roundToInt(), drawRect.height.roundToInt()),
          )

          val pts =
            corners.map { c ->
              Offset(drawRect.left + c.x * drawRect.width, drawRect.top + c.y * drawRect.height)
            }
          val roundedQuadPath = buildRoundedQuadPath(pts, cornerFraction = 0.085f)

          val maskPath =
            Path().apply {
              fillType = PathFillType.EvenOdd
              addRect(drawRect)
              addPath(roundedQuadPath)
            }
          drawPath(maskPath, Color.Black.copy(alpha = 0.58f))

          clipPath(roundedQuadPath) {
            listOf(1f / 3f, 2f / 3f).forEach { t ->
              drawLine(
                color = Color.White.copy(alpha = 0.24f),
                start = lerpOffset(pts[0], pts[1], t),
                end = lerpOffset(pts[3], pts[2], t),
                strokeWidth = 1.dp.toPx(),
              )
              drawLine(
                color = Color.White.copy(alpha = 0.24f),
                start = lerpOffset(pts[0], pts[3], t),
                end = lerpOffset(pts[1], pts[2], t),
                strokeWidth = 1.dp.toPx(),
              )
            }
          }

          drawPath(
            path = roundedQuadPath,
            color = Color.White,
            style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
          )

          pts.forEachIndexed { index, pt ->
            val active = index == activeCornerIndex
            val ringRadius = if (active) 16.dp.toPx() else 12.dp.toPx()
            drawCircle(
              color = if (active) Color(0xFF34C759) else Color.White,
              radius = ringRadius,
              center = pt,
            )
            drawCircle(
              color = DeckInkDark,
              radius = ringRadius - 3.dp.toPx(),
              center = pt,
            )
            drawCircle(
              color = if (active) Color(0xFF34C759) else Color.White,
              radius = 3.dp.toPx(),
              center = pt,
            )
          }

          val activeIdx = activeCornerIndex
          if (activeIdx != null && activeIdx in 0..3) {
            val activeNorm = corners[activeIdx]
            val activePt = pts[activeIdx]
            val loupeRadius = loupeSizePx * 0.5f
            val loupeCenterX =
              if (activePt.x < size.width * 0.5f) {
                size.width - loupeRadius - 12.dp.toPx()
              } else {
                loupeRadius + 12.dp.toPx()
              }
            val loupeCenterY = loupeRadius + 12.dp.toPx()
            val loupeCenter = Offset(loupeCenterX, loupeCenterY)

            val loupeClip =
              Path().apply {
                addOval(
                  Rect(
                    loupeCenter.x - loupeRadius,
                    loupeCenter.y - loupeRadius,
                    loupeCenter.x + loupeRadius,
                    loupeCenter.y + loupeRadius,
                  ),
                )
              }

            val zoom = 2.3f
            val srcCenterX = (activeNorm.x * imageBitmap.width).roundToInt()
            val srcCenterY = (activeNorm.y * imageBitmap.height).roundToInt()
            val srcHalf = max(48f, min(imageBitmap.width, imageBitmap.height) / (2f * zoom)).roundToInt()
            val srcLeft = (srcCenterX - srcHalf).coerceIn(0, max(0, imageBitmap.width - srcHalf * 2))
            val srcTop = (srcCenterY - srcHalf).coerceIn(0, max(0, imageBitmap.height - srcHalf * 2))
            val srcW = min(srcHalf * 2, imageBitmap.width - srcLeft)
            val srcH = min(srcHalf * 2, imageBitmap.height - srcTop)

            drawCircle(color = DeckInkDark, radius = loupeRadius, center = loupeCenter)
            clipPath(loupeClip) {
              if (srcW > 4 && srcH > 4) {
                drawImage(
                  image = imageBitmap,
                  srcOffset = IntOffset(srcLeft, srcTop),
                  srcSize = IntSize(srcW, srcH),
                  dstOffset =
                    IntOffset(
                      (loupeCenter.x - loupeRadius).roundToInt(),
                      (loupeCenter.y - loupeRadius).roundToInt(),
                    ),
                  dstSize = IntSize(loupeSizePx.roundToInt(), loupeSizePx.roundToInt()),
                )
              }
              drawLine(
                color = Color(0xFF34C759),
                start = Offset(loupeCenter.x - 14.dp.toPx(), loupeCenter.y),
                end = Offset(loupeCenter.x + 14.dp.toPx(), loupeCenter.y),
                strokeWidth = 1.5.dp.toPx(),
              )
              drawLine(
                color = Color(0xFF34C759),
                start = Offset(loupeCenter.x, loupeCenter.y - 14.dp.toPx()),
                end = Offset(loupeCenter.x, loupeCenter.y + 14.dp.toPx()),
                strokeWidth = 1.5.dp.toPx(),
              )
            }
            drawCircle(
              color = Color.White,
              radius = loupeRadius,
              center = loupeCenter,
              style = Stroke(width = 2.dp.toPx()),
            )
          }
        }

        if (drawRect.width > 0f && drawRect.height > 0f && !isSaving) {
          Box(
            modifier =
              Modifier
                .fillMaxSize()
                .pointerDragCorners(
                  drawRect = drawRect,
                  corners = corners,
                  touchRadiusPx = touchRadiusPx,
                  onPickCorner = { idx ->
                    activeCornerIndex = idx
                    if (idx != null) {
                      haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    }
                  },
                  onMoveCorner = { idx, nextOffset ->
                    corners =
                      corners.toMutableList().apply {
                        this[idx] = nextOffset
                      }
                  },
                  onRelease = { activeCornerIndex = null },
                ),
          )
        }
      }

      // Deck modal footer CTAs
      Row(
        modifier =
          Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Button(
          onClick = onRetake,
          enabled = !isSaving,
          shape = CircleShape,
          colors =
            ButtonDefaults.buttonColors(
              containerColor = DeckSurfaceWhite,
              contentColor = DeckInkDark,
            ),
          modifier =
            Modifier
              .weight(1f)
              .height(48.dp)
              .border(1.dp, Color.Black.copy(alpha = 0.08f), CircleShape),
        ) {
          Text(text = "Retake", fontSize = 14.sp, fontWeight = FontWeight.Medium)
        }

        Button(
          onClick = {
            if (!isSaving) {
              isSaving = true
              scope.launch {
                val (warped, analysis) =
                  withContext(Dispatchers.Default) {
                    val out = warpCardQuad(workingBitmap, corners)
                    out to analyzeCapturedCardColor(out)
                  }
                val savedId = CardImageVault.saveCardFront(context, warped)
                isSaving = false
                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                onSaved(savedId, analysis)
              }
            }
          },
          enabled = !isSaving,
          shape = CircleShape,
          colors =
            ButtonDefaults.buttonColors(
              containerColor = DeckInkDark,
              contentColor = Color.White,
            ),
          modifier = Modifier.weight(1.45f).height(48.dp),
        ) {
          if (isSaving) {
            CircularProgressIndicator(
              color = Color.White,
              strokeWidth = 2.dp,
              modifier = Modifier.size(18.dp),
            )
          } else {
            Text(text = "Use photo", fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
          }
        }
      }
    }
  }
}

@Composable
private fun Modifier.pointerDragCorners(
  drawRect: Rect,
  corners: List<Offset>,
  touchRadiusPx: Float,
  onPickCorner: (Int?) -> Unit,
  onMoveCorner: (Int, Offset) -> Unit,
  onRelease: () -> Unit,
): Modifier {
  var draggingIndex by remember { mutableIntStateOf(-1) }
  val latestCorners by rememberUpdatedState(corners)
  return pointerInput(drawRect) {
    detectDragGestures(
      onDragStart = { start: Offset ->
        var bestIdx = -1
        var bestDist = touchRadiusPx
        latestCorners.forEachIndexed { idx, c ->
          val px = Offset(drawRect.left + c.x * drawRect.width, drawRect.top + c.y * drawRect.height)
          val dist = hypot(start.x - px.x, start.y - px.y)
          if (dist < bestDist) {
            bestDist = dist
            bestIdx = idx
          }
        }
        draggingIndex = bestIdx
        onPickCorner(if (bestIdx >= 0) bestIdx else null)
      },
      onDragEnd = {
        draggingIndex = -1
        onRelease()
      },
      onDragCancel = {
        draggingIndex = -1
        onRelease()
      },
      onDrag = { change: PointerInputChange, dragAmount: Offset ->
        val idx = draggingIndex
        if (idx in 0..3) {
          change.consume()
          val current = latestCorners[idx]
          val nx = (current.x + dragAmount.x / drawRect.width).coerceIn(0f, 1f)
          val ny = (current.y + dragAmount.y / drawRect.height).coerceIn(0f, 1f)
          onMoveCorner(idx, Offset(nx, ny))
        }
      },
    )
  }
}

private fun lerpOffset(a: Offset, b: Offset, t: Float): Offset =
  Offset(a.x + (b.x - a.x) * t, a.y + (b.y - a.y) * t)

private fun buildRoundedQuadPath(
  pts: List<Offset>,
  cornerFraction: Float,
): Path {
  val path = Path()
  if (pts.size != 4) return path
  for (i in 0..3) {
    val prev = pts[(i + 3) % 4]
    val curr = pts[i]
    val next = pts[(i + 1) % 4]
    val start = lerpOffset(curr, prev, cornerFraction)
    val end = lerpOffset(curr, next, cornerFraction)
    if (i == 0) {
      path.moveTo(start.x, start.y)
    } else {
      path.lineTo(start.x, start.y)
    }
    path.quadraticTo(curr.x, curr.y, end.x, end.y)
  }
  path.close()
  return path
}

private val RotateCwIcon: ImageVector by lazy {
  ImageVector.Builder(
    name = "RotateCw",
    defaultWidth = 24.dp,
    defaultHeight = 24.dp,
    viewportWidth = 24f,
    viewportHeight = 24f,
  ).apply {
    path(
      stroke = androidx.compose.ui.graphics.SolidColor(Color.Black),
      strokeLineWidth = 1.6f,
      strokeLineCap = StrokeCap.Round,
      strokeLineJoin = StrokeJoin.Round,
    ) {
      moveTo(21f, 12f)
      arcTo(9f, 9f, 0f, isMoreThanHalf = true, isPositiveArc = true, 18.36f, 5.64f)
      moveTo(21f, 4f)
      verticalLineTo(9f)
      horizontalLineTo(16f)
    }
  }.build()
}

private tailrec fun Context.findActivity(): Activity? =
  when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
  }

/**
 * Center-crops and scales an already perspective-rectified ML Kit Document Scanner bitmap into
 * Deck's standard `1000 x 600` (`5:3`) front card frame without stretching.
 */
private fun fitScannedCardToFrame(
  source: Bitmap,
  targetWidth: Int = WARPED_CARD_WIDTH,
  targetHeight: Int = WARPED_CARD_HEIGHT,
): Bitmap {
  if (source.width == targetWidth && source.height == targetHeight) {
    return source
  }
  val srcW = source.width.toFloat().coerceAtLeast(1f)
  val srcH = source.height.toFloat().coerceAtLeast(1f)
  val targetAspect = targetWidth.toFloat() / targetHeight.toFloat()
  val srcAspect = srcW / srcH
  val (cropW, cropH) =
    if (srcAspect > targetAspect) {
      (srcH * targetAspect) to srcH
    } else {
      srcW to (srcW / targetAspect)
    }
  val left = ((srcW - cropW) / 2f).roundToInt().coerceAtLeast(0)
  val top = ((srcH - cropH) / 2f).roundToInt().coerceAtLeast(0)
  val right = (left + cropW.roundToInt()).coerceAtMost(source.width)
  val bottom = (top + cropH.roundToInt()).coerceAtMost(source.height)
  val srcRect = android.graphics.Rect(left, top, right, bottom)
  val dstRect = android.graphics.Rect(0, 0, targetWidth, targetHeight)
  val out = Bitmap.createBitmap(targetWidth, targetHeight, Bitmap.Config.ARGB_8888)
  val canvas = android.graphics.Canvas(out)
  val paint =
    android.graphics.Paint(
      android.graphics.Paint.ANTI_ALIAS_FLAG or
        android.graphics.Paint.FILTER_BITMAP_FLAG or
        android.graphics.Paint.DITHER_FLAG,
    )
  canvas.drawBitmap(source, srcRect, dstRect, paint)
  return out
}
