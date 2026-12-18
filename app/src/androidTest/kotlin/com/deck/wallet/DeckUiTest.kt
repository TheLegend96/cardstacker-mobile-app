package com.deck.wallet

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import com.deck.wallet.ui.screens.EmptyWalletPreview
import com.deck.wallet.ui.screens.PipWindowPreview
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
}
