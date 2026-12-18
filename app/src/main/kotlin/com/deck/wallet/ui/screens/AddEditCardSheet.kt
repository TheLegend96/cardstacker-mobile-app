package com.deck.wallet.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.deck.wallet.model.CardFinish
import com.deck.wallet.model.CardFormatter
import com.deck.wallet.model.CardItem
import com.deck.wallet.model.CardKind
import com.deck.wallet.model.CardNetwork
import com.deck.wallet.ocr.CardOcrHelper
import com.deck.wallet.ui.components.CardFrontFace
import com.deck.wallet.ui.theme.DeckIcons
import java.io.File
import java.util.UUID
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
  val scope = rememberCoroutineScope()

  var isScanMode by remember { mutableStateOf(startInScanMode && existingCard == null) }
  var nickname by remember { mutableStateOf(existingCard?.nickname.orEmpty()) }
  var kind by remember { mutableStateOf(existingCard?.kind ?: defaultKind) }
  var rawDigits by remember { mutableStateOf(existingCard?.digitsOnly.orEmpty()) }
  var holderName by remember { mutableStateOf(existingCard?.holderName.orEmpty()) }
  var expiry by remember { mutableStateOf(existingCard?.expiry.orEmpty()) }
  var cvv by remember { mutableStateOf(existingCard?.cvv.orEmpty()) }
  val finishId = existingCard?.finishId ?: CardFinish.OBSIDIAN.id

  var scanBusy by remember { mutableStateOf(false) }
  var scanMessage by remember { mutableStateOf<String?>(null) }
  var validationError by remember { mutableStateOf<String?>(null) }
  var confirmDelete by remember { mutableStateOf(false) }

  var pendingCameraFile by remember { mutableStateOf<File?>(null) }
  var pendingCameraUri by remember { mutableStateOf<Uri?>(null) }

  fun handleOcrUri(uri: Uri, cleanupFile: File? = null) {
    scanBusy = true
    scanMessage = "Reading card…"
    scope.launch {
      val result = CardOcrHelper.recognizeFromUri(context, uri, cleanupFile)
      scanBusy = false
      result
        .onSuccess { draft ->
          if (draft.number.isNotEmpty()) rawDigits = draft.number
          if (draft.expiry.isNotEmpty()) expiry = draft.expiry
          if (draft.holderName.isNotEmpty() && holderName.isBlank()) holderName = draft.holderName
          scanMessage = null
          isScanMode = false
        }
        .onFailure { err ->
          scanMessage = err.message ?: "Couldn't read card details. Try another photo or enter manually."
        }
    }
  }

  val galleryLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
      if (uri != null) handleOcrUri(uri)
    }

  val cameraLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { captured ->
      val uri = pendingCameraUri
      val file = pendingCameraFile
      pendingCameraUri = null
      pendingCameraFile = null
      if (captured && uri != null) {
        handleOcrUri(uri, file)
      } else {
        file?.delete()
      }
    }

  val detectedNetwork =
    if (rawDigits.length >= 4) CardFormatter.detectNetwork(rawDigits)
    else existingCard?.network ?: CardNetwork.OTHER

  val previewCard =
    CardItem(
      id = existingCard?.id ?: "preview",
      nickname = nickname.ifBlank { "Deck" },
      issuer = existingCard?.issuer.orEmpty(),
      kind = kind,
      network = detectedNetwork,
      number = rawDigits,
      holderName = holderName,
      expiry = expiry,
      cvv = cvv,
      finishId = finishId,
    )

  Column(
    modifier =
      Modifier
        .fillMaxWidth()
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 24.dp)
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
      Box(
        modifier =
          Modifier
            .size(40.dp)
            .clip(CircleShape)
            .background(Color(0xFFF1F1F2))
            .clickable(onClick = onDismiss),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = DeckIcons.Close,
          contentDescription = "Close",
          tint = Color(0xFF101012),
          modifier = Modifier.size(18.dp),
        )
      }
    }

    if (isScanMode) {
      Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Text(
          text = "Capture or choose a photo of your card.",
          fontSize = 14.sp,
          color = Color(0xFF656569),
        )
        Box(
          modifier =
            Modifier
              .fillMaxWidth()
              .aspectRatio(1.59f)
              .clip(RoundedCornerShape(20.dp))
              .background(Color(0xFF222426)),
          contentAlignment = Alignment.Center,
        ) {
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
              text = scanMessage ?: "Processed locally on this device",
              color = Color.White,
              fontSize = 14.sp,
              textAlign = TextAlign.Center,
            )
          }
        }
        Button(
          onClick = {
            val (uri, file) = CardOcrHelper.createTempScanUri(context)
            pendingCameraUri = uri
            pendingCameraFile = file
            cameraLauncher.launch(uri)
          },
          enabled = !scanBusy,
          shape = CircleShape,
          colors =
            ButtonDefaults.buttonColors(
              containerColor = Color.Black,
              contentColor = Color.White,
            ),
          modifier = Modifier.fillMaxWidth().height(50.dp),
        ) {
          Icon(DeckIcons.Camera, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(Modifier.width(8.dp))
          Text(if (scanBusy) "Scanning…" else "Capture card", fontWeight = FontWeight.SemiBold)
        }
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceEvenly,
        ) {
          TextButton(onClick = { isScanMode = false }) {
            Icon(DeckIcons.Edit, contentDescription = null, tint = Color(0xFF101012), modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text("Enter manually", color = Color(0xFF101012), fontWeight = FontWeight.SemiBold)
          }
          TextButton(
            enabled = !scanBusy,
            onClick = {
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

    // Mini card preview + Card name (matching editor-identity)
    Row(
      modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(18.dp),
    ) {
      CardFrontFace(
        card = previewCard,
        compact = true,
        modifier =
          Modifier
            .width(110.dp)
            .height(66.dp)
            .shadow(6.dp, RoundedCornerShape(7.dp)),
      )
      Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
          text = "Card name",
          color = Color(0xFF69696E),
          fontSize = 12.sp,
          fontWeight = FontWeight.Medium,
        )
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          InlineFieldInput(
            value = nickname,
            onValueChange = {
              nickname = it.take(38)
              validationError = null
            },
            placeholder = "My card",
            textStyle = TextStyle(color = Color(0xFF101012), fontSize = 19.sp, fontWeight = FontWeight.SemiBold),
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words, imeAction = ImeAction.Next),
            modifier = Modifier.weight(1f),
          )
          Icon(
            imageVector = DeckIcons.Edit,
            contentDescription = null,
            tint = Color(0xFF69696E),
            modifier = Modifier.size(16.dp),
          )
        }
      }
    }

    // Grouped #F6F6F7 container matching editor-fields
    Column(
      modifier =
        Modifier
          .fillMaxWidth()
          .clip(RoundedCornerShape(20.dp))
          .background(Color(0xFFF6F6F7))
          .padding(horizontal = 16.dp),
    ) {
      // Card type row
      Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Text(
          text = "Card type",
          color = Color(0xFF69696E),
          fontSize = 12.sp,
          fontWeight = FontWeight.Medium,
        )
        Row(
          modifier =
            Modifier
              .clip(CircleShape)
              .background(Color(0xFFE9E9EC))
              .padding(4.dp),
        ) {
          CardKind.entries.forEach { option ->
            val selected = kind == option
            Box(
              modifier =
                Modifier
                  .height(34.dp)
                  .width(74.dp)
                  .then(
                    if (selected) Modifier.shadow(2.dp, CircleShape).clip(CircleShape).background(Color.White)
                    else Modifier.clip(CircleShape),
                  )
                  .clickable { kind = option },
              contentAlignment = Alignment.Center,
            ) {
              Text(
                text = option.label,
                color = if (selected) Color(0xFF101012) else Color(0xFF656569),
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
              )
            }
          }
        }
      }

      SheetDivider()

      // Card number + scan icon
      Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
          Text(
            text = "Card number",
            color = Color(0xFF69696E),
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
          )
          InlineFieldInput(
            value = CardFormatter.formatInputGroups(rawDigits, detectedNetwork),
            onValueChange = {
              rawDigits = it.filter(Char::isDigit).take(19)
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
            modifier = Modifier.fillMaxWidth(),
          )
        }
        Box(
          modifier =
            Modifier
              .size(44.dp)
              .clip(CircleShape)
              .background(Color.White)
              .clickable { isScanMode = true },
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = DeckIcons.Camera,
            contentDescription = "Scan card number",
            tint = Color(0xFF222222),
            modifier = Modifier.size(18.dp),
          )
        }
      }

      SheetDivider()

      // Cardholder
      Column(
        modifier = Modifier.fillMaxWidth().padding(vertical = 11.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
      ) {
        Text(
          text = "Cardholder",
          color = Color(0xFF69696E),
          fontSize = 12.sp,
          fontWeight = FontWeight.Medium,
        )
        InlineFieldInput(
          value = holderName,
          onValueChange = {
            holderName = it.take(42)
            validationError = null
          },
          placeholder = "Name on card",
          textStyle = TextStyle(color = Color(0xFF101012), fontSize = 16.sp, fontWeight = FontWeight.Medium),
          keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words, imeAction = ImeAction.Next),
          modifier = Modifier.fillMaxWidth(),
        )
      }

      SheetDivider()

      // Expiry + CVV
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column(
          modifier = Modifier.weight(1f).padding(vertical = 11.dp),
          verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
          Text(
            text = "Expiry",
            color = Color(0xFF69696E),
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
          )
          InlineFieldInput(
            value = expiry,
            onValueChange = {
              expiry = CardFormatter.formatExpiryInput(it)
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
            modifier = Modifier.fillMaxWidth(),
          )
        }

        Box(modifier = Modifier.width(1.dp).height(46.dp).background(Color(0xFFE3E3E6)))

        Column(
          modifier = Modifier.weight(1f).padding(start = 16.dp, top = 11.dp, bottom = 11.dp),
          verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
          Text(
            text = "CVV",
            color = Color(0xFF69696E),
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
          )
          InlineFieldInput(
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
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
            modifier = Modifier.fillMaxWidth(),
          )
        }
      }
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
          when {
            cleanName.isEmpty() -> validationError = "Check the card name, cardholder, number and expiry format."
            rawDigits.length != 4 && rawDigits.length !in 13..19 ->
              validationError = "Enter 4 or 13–19 digits for the card number."
            cleanHolder.isEmpty() -> validationError = "Enter the cardholder name."
            !CardFormatter.isValidExpiry(expiry) -> validationError = "Use MM/YY format for expiry."
            cvv.isNotEmpty() && cvv.length !in 3..4 -> validationError = "CVV must be 3 or 4 digits."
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
                  expiry = expiry,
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
private fun InlineFieldInput(
  value: String,
  onValueChange: (String) -> Unit,
  placeholder: String,
  textStyle: TextStyle,
  keyboardOptions: KeyboardOptions,
  modifier: Modifier = Modifier,
) {
  BasicTextField(
    value = value,
    onValueChange = onValueChange,
    singleLine = true,
    textStyle = textStyle,
    cursorBrush = SolidColor(Color(0xFF2058B1)),
    keyboardOptions = keyboardOptions,
    modifier = modifier,
    decorationBox = { innerTextField ->
      Box(modifier = Modifier.fillMaxWidth()) {
        if (value.isEmpty()) {
          Text(
            text = placeholder,
            style = textStyle.copy(color = Color(0xFF818187), fontWeight = FontWeight.Normal),
          )
        }
        innerTextField()
      }
    },
  )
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
