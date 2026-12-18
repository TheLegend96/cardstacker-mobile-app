package com.deck.wallet

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.runtime.getValue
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
import com.deck.wallet.model.DeckFilter
import com.deck.wallet.model.SampleCards
import com.deck.wallet.ocr.CardOcrHelper
import com.deck.wallet.ui.screens.AddEditCardContent
import com.deck.wallet.ui.screens.DeckMainScreen
import com.deck.wallet.ui.screens.EmptyWalletPreview
import com.deck.wallet.ui.screens.PipWindowPreview
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class DeckUiTest {
  @get:Rule val composeTestRule = createComposeRule()

  @Test
  fun emptyWallet_showsPrimaryActions() {
    composeTestRule.setContent { EmptyWalletPreview() }
    composeTestRule.onNodeWithText("Start your deck").assertIsDisplayed()
    composeTestRule.onNodeWithText("Scan a card").assertIsDisplayed()
    composeTestRule.onNodeWithText("Enter manually").assertIsDisplayed()
    composeTestRule.onNodeWithText("Try the demo deck →").assertIsDisplayed()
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

    // Reaching 16 digits auto-flips the card to reveal Expiry & CVV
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

    composeTestRule.onNodeWithContentDescription("Card name").performClick()
    composeTestRule.onNodeWithContentDescription("Card name").performTextInput("Coral RuPay")
    composeTestRule.onNodeWithContentDescription("Cardholder name").performClick()
    composeTestRule.onNodeWithContentDescription("Cardholder name").performTextInput("Pruthviraj Mane")
    composeTestRule.onNodeWithContentDescription("Card number").performClick()
    composeTestRule.onNodeWithContentDescription("Card number").performTextInput("9012")
    composeTestRule.onNodeWithText("RuPay").performClick()
    composeTestRule.onNodeWithText("Add to wallet").performScrollTo().performClick()

    assertEquals(com.deck.wallet.model.CardNetwork.RUPAY, savedCard?.network)

    val encrypted = com.deck.wallet.data.DeckBackupHelper.encryptBackup(listOf(savedCard!!), "test1234")
    val decrypted = com.deck.wallet.data.DeckBackupHelper.decryptBackup(encrypted, "test1234")
    assertTrue(decrypted.isSuccess)
    assertEquals("Coral RuPay", decrypted.getOrThrow().first().nickname)
    assertTrue(com.deck.wallet.data.DeckBackupHelper.decryptBackup(encrypted, "wrong").isFailure)
  }

  @Test
  fun cardStack_diagonalThumbSwipeAdvancesCardWithoutAccidentalTapFlip() {
    val cards = SampleCards.createStarterDeck()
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
        onLoadSampleDeck = {},
        onActiveCardBoundsChanged = {},
      )
    }

    // Perform a realistic diagonal thumb swipe (common cause of false tap-flips)
    composeTestRule.onRoot().performTouchInput {
      val start = Offset(centerX + 35f, bottom * 0.65f)
      val end = Offset(centerX - 45f, bottom * 0.35f)
      swipe(start = start, end = end, durationMillis = 160)
    }
    composeTestRule.waitForIdle()

    assertFalse("Diagonal thumb swipe must never accidentally flip the card open", isFlipped)
    assertTrue("Swipe should move active card off the initial card", activeId != cards.first().id)

    // Allow the 260ms post-drag tap protection window to settle before tapping
    Thread.sleep(320)

    // Clean stationary tap on the active card should flip it open
    composeTestRule.onRoot().performTouchInput {
      click(Offset(centerX, centerY + 120f))
    }
    composeTestRule.waitForIdle()

    assertTrue("Stationary tap on active card should flip it open", isFlipped)
  }

  @Test
  fun cardOcrHelper_recognizesRenderedCardBitmapOffline() {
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
    assertEquals("10/27", draft.expiry)
  }
}
