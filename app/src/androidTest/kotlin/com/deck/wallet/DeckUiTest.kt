package com.deck.wallet

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import com.deck.wallet.model.CardItem
import com.deck.wallet.model.CardKind
import com.deck.wallet.ocr.CardOcrHelper
import com.deck.wallet.ui.screens.AddEditCardContent
import com.deck.wallet.ui.screens.EmptyWalletPreview
import com.deck.wallet.ui.screens.PipWindowPreview
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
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
  fun addCardForm_preservesForwardTypingOrderForNumberAndExpiry() {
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

    // Step 0: Card number
    val step0Inputs = composeTestRule.onAllNodes(hasSetTextAction())
    step0Inputs[0].performScrollTo().performClick()
    "4532891044216995".forEach { ch ->
      step0Inputs[0].performTextInput(ch.toString())
    }
    composeTestRule.onNodeWithText("Next").performScrollTo().performClick()

    // Step 1: Expiry & CVV
    val step1Inputs = composeTestRule.onAllNodes(hasSetTextAction())
    step1Inputs[0].performScrollTo().performClick()
    "1027".forEach { ch ->
      step1Inputs[0].performTextInput(ch.toString())
    }
    composeTestRule.onNodeWithText("Next").performScrollTo().performClick()

    // Step 2: Cardholder & Card name
    val step2Inputs = composeTestRule.onAllNodes(hasSetTextAction())
    step2Inputs[0].performScrollTo().performClick()
    step2Inputs[0].performTextInput("Pruthviraj Mane")
    step2Inputs[1].performScrollTo().performClick()
    step2Inputs[1].performTextInput("HDFC Test")

    composeTestRule.onNodeWithText("Add to wallet").performScrollTo().performClick()

    assertEquals("4532891044216995", savedCard?.number)
    assertEquals("10/27", savedCard?.expiry)
    assertEquals("Pruthviraj Mane", savedCard?.holderName)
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
