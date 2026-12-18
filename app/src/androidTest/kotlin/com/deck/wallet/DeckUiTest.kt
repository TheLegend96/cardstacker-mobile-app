package com.deck.wallet

import android.Manifest
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.runtime.getValue
import androidx.test.platform.app.InstrumentationRegistry
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.click
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipe
import com.deck.wallet.model.AppSettings
import com.deck.wallet.model.CardItem
import com.deck.wallet.model.CardKind
import com.deck.wallet.model.CardNetwork
import com.deck.wallet.model.DeckFilter
import com.deck.wallet.ocr.CardOcrHelper
import com.deck.wallet.ui.screens.AddEditCardContent
import com.deck.wallet.ui.screens.DeckMainScreen
import com.deck.wallet.ui.screens.DeckPreviewFixtures
import com.deck.wallet.ui.screens.OnboardingExperience
import com.deck.wallet.ui.screens.OnboardingIntroPreview
import com.deck.wallet.ui.screens.PipWindowPreview
import com.deck.wallet.ui.screens.ScanCardFormPreview
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class DeckUiTest {
  @get:Rule val composeTestRule = createComposeRule()

  @Test
  fun onboarding_hasNoDemoOptionAndAdvancesStorySlides() {
    composeTestRule.setContent { OnboardingIntroPreview() }

    composeTestRule.onNodeWithText("Every card.\nOne stack.").assertIsDisplayed()
    composeTestRule.onNodeWithText("Skip").assertIsDisplayed()
    composeTestRule.onNodeWithText("Restore .deck backup").assertIsDisplayed()
    composeTestRule.onNodeWithText("Try the demo deck →").assertDoesNotExist()
    composeTestRule.onNodeWithText("Load demo cards").assertDoesNotExist()

    composeTestRule.onNodeWithText("Next").performClick()
    composeTestRule.onNodeWithText("Float over\ncheckout.").assertIsDisplayed()
    composeTestRule.onNodeWithText("Next").performClick()
    composeTestRule.onNodeWithText("Locked on\nyour phone.").assertIsDisplayed()
    composeTestRule.onNodeWithText("Add your first card").assertIsDisplayed()
  }

  @Test
  fun onboarding_guidedMultiStepWalkthroughSavesFirstCard() {
    var savedCard: CardItem? = null
    composeTestRule.setContent {
      OnboardingExperience(
        hasCompletedOnboardingBefore = false,
        onSaveFirstCard = { savedCard = it },
        onImportBackupCards = {},
        onOpenSettings = {},
      )
    }

    // Story -> Step 1
    composeTestRule.onNodeWithText("Skip").performClick()
    composeTestRule.onNodeWithText("Add your first card").assertIsDisplayed()
    composeTestRule.onNodeWithText("Scan card").assertIsDisplayed()
    composeTestRule.onNodeWithText("Enter manually").performClick()

    // Step 2: Style & Identity
    composeTestRule.onNodeWithText("Make it yours").assertIsDisplayed()
    composeTestRule.onNodeWithText("RuPay").performClick()
    composeTestRule.onNodeWithContentDescription("Onboarding card name").performScrollTo().performClick()
    composeTestRule.onNodeWithContentDescription("Onboarding card name").performTextInput("HDFC Tata Neu")
    composeTestRule.onNodeWithContentDescription("Onboarding cardholder").performScrollTo().performClick()
    composeTestRule.onNodeWithContentDescription("Onboarding cardholder").performTextInput("Pruthviraj Mane")
    composeTestRule.onNodeWithText("Continue").performScrollTo().performClick()

    // Step 3: Card digits -> automatic 16-digit 3D flip -> Expiry & CVV -> Save
    composeTestRule.onNodeWithText("Card digits").assertIsDisplayed()
    val numField = composeTestRule.onNodeWithContentDescription("Onboarding card number")
    numField.performScrollTo().performClick()
    "6521440012345678".forEach { ch -> numField.performTextInput(ch.toString()) }
    composeTestRule.waitForIdle()

    val expiryField = composeTestRule.onNodeWithContentDescription("Onboarding expiry")
    expiryField.assertIsDisplayed()
    expiryField.performScrollTo().performClick()
    "0929".forEach { ch -> expiryField.performTextInput(ch.toString()) }

    val cvvField = composeTestRule.onNodeWithContentDescription("Onboarding CVV")
    cvvField.performScrollTo().performClick()
    "314".forEach { ch -> cvvField.performTextInput(ch.toString()) }

    composeTestRule.onNodeWithText("Save card").performScrollTo().performClick()
    composeTestRule.waitUntil(timeoutMillis = 3_000) { savedCard != null }

    assertEquals("HDFC Tata Neu", savedCard?.nickname)
    assertEquals("6521440012345678", savedCard?.number)
    assertEquals(CardNetwork.RUPAY, savedCard?.network)
    assertEquals("09/29", savedCard?.expiry)
    assertEquals("314", savedCard?.cvv)
  }

  @Test
  fun pipOverlay_showsChunkedDigits() {
    composeTestRule.setContent { PipWindowPreview() }
    composeTestRule.onNodeWithText("4532").assertIsDisplayed()
    composeTestRule.onNodeWithText("8910").assertIsDisplayed()
    composeTestRule.onNodeWithText("4421").assertIsDisplayed()
    composeTestRule.onNodeWithText("6995").assertIsDisplayed()
  }

  @Test
  fun addCardForm_autoFlipsAfter16DigitsAndAsksToSaveAfterCvv() {
    var savedCard: CardItem? = null
    composeTestRule.setContent {
      AddEditCardContent(
        existingCard = null,
        defaultKind = CardKind.CREDIT,
        startInScanMode = false,
        onDismiss = {},
        onSave = { savedCard = it },
      )
    }

    val nameField = composeTestRule.onNodeWithContentDescription("Card name")
    nameField.performClick()
    nameField.performTextInput("HDFC Test")

    val holderField = composeTestRule.onNodeWithContentDescription("Cardholder name")
    holderField.performClick()
    holderField.performTextInput("Pruthviraj Mane")

    val numberField = composeTestRule.onNodeWithContentDescription("Card number")
    numberField.performClick()
    "4532891044216995".forEach { ch ->
      numberField.performTextInput(ch.toString())
    }
    composeTestRule.waitForIdle()

    val expiryField = composeTestRule.onNodeWithContentDescription("Expiry")
    expiryField.assertIsDisplayed()
    expiryField.performClick()
    "1027".forEach { ch ->
      expiryField.performTextInput(ch.toString())
    }

    val cvvField = composeTestRule.onNodeWithContentDescription("CVV")
    cvvField.assertIsDisplayed()
    cvvField.performClick()
    "418".forEach { ch ->
      cvvField.performTextInput(ch.toString())
    }
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithText("Would you like to save this card?").assertIsDisplayed()
    composeTestRule.onNodeWithText("Yes, save card").performScrollTo().performClick()

    assertEquals("4532891044216995", savedCard?.number)
    assertEquals("10/27", savedCard?.expiry)
    assertEquals("418", savedCard?.cvv)
    assertEquals("Pruthviraj Mane", savedCard?.holderName)
    assertEquals("HDFC Test", savedCard?.nickname)
  }

  @Test
  fun addCardForm_allowsManualCarrierSelectionAndBackupRoundTrip() {
    var savedCard: CardItem? = null
    composeTestRule.setContent {
      AddEditCardContent(
        existingCard = null,
        defaultKind = CardKind.CREDIT,
        startInScanMode = false,
        onDismiss = {},
        onSave = { savedCard = it },
      )
    }

    composeTestRule.onNodeWithContentDescription("Card name").performScrollTo().performClick()
    composeTestRule.onNodeWithContentDescription("Card name").performTextInput("Coral RuPay")
    composeTestRule.onNodeWithContentDescription("Cardholder name").performScrollTo().performClick()
    composeTestRule.onNodeWithContentDescription("Cardholder name").performTextInput("Pruthviraj Mane")
    composeTestRule.onNodeWithContentDescription("Card number").performScrollTo().performClick()
    composeTestRule.onNodeWithContentDescription("Card number").performTextInput("9012")
    composeTestRule.onNodeWithText("RuPay").performScrollTo().performClick()
    composeTestRule.onNodeWithText("Add to wallet").performScrollTo().performClick()

    assertEquals(CardNetwork.RUPAY, savedCard?.network)

    val encrypted = com.deck.wallet.data.DeckBackupHelper.encryptBackup(listOf(savedCard!!), "test1234")
    val decrypted = com.deck.wallet.data.DeckBackupHelper.decryptBackup(encrypted, "test1234")
    assertTrue(decrypted.isSuccess)
    assertEquals("Coral RuPay", decrypted.getOrThrow().first().nickname)
    assertTrue(com.deck.wallet.data.DeckBackupHelper.decryptBackup(encrypted, "wrong").isFailure)
  }

  @Test
  fun scanPanel_showsCleanLayoutWithoutClutterOrNfc() {
    InstrumentationRegistry.getInstrumentation().uiAutomation.grantRuntimePermission(
      InstrumentationRegistry.getInstrumentation().targetContext.packageName,
      Manifest.permission.CAMERA,
    )
    composeTestRule.setContent { ScanCardFormPreview() }

    composeTestRule.onNodeWithContentDescription("Choose photo").assertIsDisplayed()
    composeTestRule.onNodeWithText("Enter manually").assertIsDisplayed()
    composeTestRule.onNodeWithText("Hold card steady inside the frame — or tap an NFC card / photo.").assertDoesNotExist()
    composeTestRule.onNodeWithText("Align card inside the frame").assertDoesNotExist()
    composeTestRule.onNodeWithText("Tap NFC").assertDoesNotExist()
  }

  @Test
  fun cardStack_diagonalThumbSwipeAdvancesCardWithoutAccidentalTapFlip() {
    val cards = DeckPreviewFixtures.sampleDeck()
    var activeId by mutableStateOf(cards.first().id)
    var isFlipped by mutableStateOf(false)

    composeTestRule.setContent {
      DeckMainScreen(
        cards = cards,
        filter = DeckFilter.ALL,
        activeCardId = activeId,
        isFlipped = isFlipped,
        isNumberRevealed = false,
        copiedField = null,
        settings = AppSettings(),
        isLocked = false,
        lockError = null,
        onUnlockClick = {},
        onSelectFilter = {},
        onSelectCard = { activeId = it },
        onSelectCardAndFlip = {
          activeId = it
          isFlipped = true
        },
        onToggleFlip = { isFlipped = !isFlipped },
        onToggleReveal = {},
        onCopyNumber = {},
        onCopyExpiry = {},
        onCopyCvv = {},
        onFloatPip = {},
        onOpenAdd = {},
        onOpenEdit = {},
        onToggleViewMode = {},
        onOpenSettings = {},
        onActiveCardBoundsChanged = {},
      )
    }

    composeTestRule.onRoot().performTouchInput {
      val start = Offset(centerX + 35f, bottom * 0.65f)
      val end = Offset(centerX - 45f, bottom * 0.35f)
      swipe(start = start, end = end, durationMillis = 160)
    }
    composeTestRule.waitForIdle()

    assertFalse("Diagonal thumb swipe must never accidentally flip the card open", isFlipped)
    assertTrue("Swipe should move active card off the initial card", activeId != cards.first().id)

    Thread.sleep(320)

    // Also test a very rapid 35ms vertical flick (worst case for 1-frame UP accidental flip)
    composeTestRule.onRoot().performTouchInput {
      swipe(
        start = Offset(centerX, centerY + 90f),
        end = Offset(centerX, centerY - 70f),
        durationMillis = 35,
      )
    }
    composeTestRule.waitForIdle()
    assertFalse("Fast 35ms flick must never accidentally flip the card open", isFlipped)

    Thread.sleep(280)

    composeTestRule.onRoot().performTouchInput {
      click(Offset(centerX, centerY + 120f))
    }
    composeTestRule.waitForIdle()

    assertTrue("Stationary tap on active card should flip it open", isFlipped)
  }

  @Test
  fun cardOcrHelper_recognizesRenderedCardDigitsOffline() {
    val bmp = Bitmap.createBitmap(1000, 620, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bmp)
    canvas.drawColor(Color.parseColor("#182030"))
    val paint =
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        textSize = 54f
        typeface = Typeface.MONOSPACE
      }
    canvas.drawText("4111 1111 1111 1111", 90f, 300f, paint)
    paint.textSize = 36f
    canvas.drawText("VALID THRU 10/27", 90f, 400f, paint)
    canvas.drawText("PRUTHVIRAJ MANE", 90f, 500f, paint)

    val result = runBlocking { CardOcrHelper.recognizeFromBitmap(bmp) }
    bmp.recycle()

    assertTrue("Expected OCR success but got: ${result.exceptionOrNull()}", result.isSuccess)
    val draft = result.getOrThrow()
    assertEquals("4111111111111111", draft.number)
    assertEquals("", draft.expiry)

    // Vertical 4x4 metallic low-contrast embossed card test
    val verticalBmp = Bitmap.createBitmap(620, 1000, Bitmap.Config.ARGB_8888)
    val vCanvas = Canvas(verticalBmp)
    vCanvas.drawColor(Color.parseColor("#0D1C36"))
    val silverPaint =
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#B8C4D4")
        textSize = 48f
        typeface = Typeface.MONOSPACE
      }
    vCanvas.drawText("4532", 80f, 480f, silverPaint)
    vCanvas.drawText("8910", 80f, 540f, silverPaint)
    vCanvas.drawText("4421", 80f, 600f, silverPaint)
    vCanvas.drawText("6993", 80f, 660f, silverPaint)

    val verticalRes = runBlocking { CardOcrHelper.recognizeFromBitmap(verticalBmp) }
    verticalBmp.recycle()
    assertTrue("Expected vertical 4x4 OCR success", verticalRes.isSuccess)
    assertEquals("4532891044216993", verticalRes.getOrThrow().number)
  }
}
