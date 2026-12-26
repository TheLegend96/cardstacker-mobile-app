package com.deck.wallet

import com.deck.wallet.model.CardBankMatcher
import com.deck.wallet.model.CardFinish
import com.deck.wallet.model.CardFormatter
import com.deck.wallet.model.CardKind
import com.deck.wallet.model.CardNetwork
import com.deck.wallet.model.CardPattern
import com.deck.wallet.model.DemoSampleDeck
import com.deck.wallet.ui.components.compactBankLabel
import com.deck.wallet.ui.components.filterWalletCards
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CardOcrAndFormattingTest {
  @Test
  fun extractPanNumber_handlesInlineVerticalGridAndOcrConfusions() {
    assertEquals("4532891044216993", CardFormatter.extractPanNumber("4532 8910 4421 6993"))
    assertEquals(
      "4532891044216993",
      CardFormatter.extractPanNumber("4532\n8910\nVALID 08/29\n4421\n6993"),
    )
    assertEquals(
      "4532891044216993",
      CardFormatter.extractPanNumber("4S32 891O 4421 G993"),
    )
    assertEquals(
      "4532891044216993",
      CardFormatter.extractPanNumber("4532\n8 910\n4421\n6993"),
    )
    val draft = CardFormatter.parseCardOcrText("4532 8910 4421 6993\n08/29\nCVV 418")
    assertEquals("4532891044216993", draft.number)
    assertEquals("08/29", draft.expiry)
    assertEquals("418", draft.cvv)

    // When CVV is not visible, capture number + expiry cleanly and leave CVV empty
    val frontOnly = CardFormatter.parseCardOcrText("4532 8910 4421 6993\nVALID FROM 08/24\nVALID THRU 08/29")
    assertEquals("4532891044216993", frontOnly.number)
    assertEquals("08/29", frontOnly.expiry)
    assertEquals("", frontOnly.cvv)

    // Two-column stacked back-of-card layout: labels row followed by values row
    val stackedBack = CardFormatter.parseCardOcrText("4532 8910 4421 6993\nVALID THRU CVV\n09/30 726")
    assertEquals("4532891044216993", stackedBack.number)
    assertEquals("09/30", stackedBack.expiry)
    assertEquals("726", stackedBack.cvv)

    // Amex 4-digit CID
    val amex = CardFormatter.parseCardOcrText("3782 822463 10005\nEXP 11/28\nCID 8342")
    assertEquals("378282246310005", amex.number)
    assertEquals("11/28", amex.expiry)
    assertEquals("8342", amex.cvv)

    // Standalone 3-digit line on signature strip is captured; toll-free noise is ignored
    val standaloneBack = CardFormatter.parseCardOcrText("4532 8910 4421 6993\nTOLL FREE 1800 202 6161\n609")
    assertEquals("4532891044216993", standaloneBack.number)
    assertEquals("609", standaloneBack.cvv)
  }

  @Test
  fun detectNetwork_handlesExtendedRupayBins() {
    assertEquals(CardNetwork.RUPAY, CardFormatter.detectNetwork("6521501234567890"))
    assertEquals(CardNetwork.VISA, CardFormatter.detectNetwork("4532891044216995"))
  }

  @Test
  fun isExpiringSoon_identifiesCardsWithinTwoMonths() {
    val dec2026Cal =
      java.util.Calendar.getInstance().apply {
        set(2026, java.util.Calendar.DECEMBER, 18)
      }.timeInMillis
    assertTrue(CardFormatter.isExpiringSoon("01/27", dec2026Cal))
    assertFalse(CardFormatter.isExpiringSoon("08/29", dec2026Cal))
  }

  @Test
  fun compactBankLabel_normalizesCommonIssuers() {
    assertEquals("HDFC", compactBankLabel("HDFC Bank"))
    assertEquals("SBI", compactBankLabel("State Bank of India"))
    assertEquals("IDFC FIRST", compactBankLabel("IDFC FIRST Bank"))
    assertEquals("HSBC", compactBankLabel("HSBC"))
  }

  @Test
  fun filterWalletCards_filtersByBankTypeNetworkAndQuery() {
    val deck = DemoSampleDeck.cards(com.deck.wallet.model.WalletRegion.INDIA)

    val hdfcCredit =
      filterWalletCards(
        cards = deck,
        query = "",
        kind = CardKind.CREDIT,
        network = null,
        bank = "HDFC",
      )
    assertEquals(listOf("preview-infinia", "preview-swiggy", "preview-tata-neu"), hdfcCredit.map { it.id })

    val sbiChip =
      filterWalletCards(
        cards = deck,
        query = "",
        kind = null,
        network = null,
        bank = "SBI",
      )
    assertEquals(listOf("preview-cashback"), sbiChip.map { it.id })

    val forexQuery =
      filterWalletCards(
        cards = deck,
        query = "forex",
        kind = null,
        network = null,
        bank = null,
      )
    assertEquals(listOf("preview-hsbc"), forexQuery.map { it.id })

    val last4AndSavings =
      filterWalletCards(
        cards = deck,
        query = "6148",
        kind = CardKind.DEBIT,
        network = CardNetwork.RUPAY,
        bank = null,
      )
    assertEquals(listOf("preview-federal"), last4AndSavings.map { it.id })
  }

  @Test
  fun smartBankMatcher_detectsPopularIssuersAndCardProductsOffline() {
    val swiggy = CardBankMatcher.match("Swiggy HDFC")
    assertNotNull(swiggy)
    assertEquals("HDFC Bank", swiggy!!.bankLabel)
    assertEquals(CardFinish.COPPER, swiggy.finish)
    assertEquals(CardPattern.DIAGONAL, swiggy.pattern)
    assertEquals(CardKind.CREDIT, swiggy.suggestedKind)
    assertEquals(CardNetwork.MASTERCARD, swiggy.suggestedNetwork)

    val infinia = CardBankMatcher.match("hdfc infinia reserve")
    assertNotNull(infinia)
    assertEquals(CardFinish.NAVY_PRISM, infinia!!.finish)
    assertEquals(CardPattern.PRISM, infinia.pattern)

    val cashback = CardBankMatcher.match("SBI Cashback")
    assertNotNull(cashback)
    assertEquals("State Bank of India", cashback!!.bankLabel)
    assertEquals(CardFinish.VIOLET_INK, cashback.finish)

    val amex = CardBankMatcher.match("Amex Platinum Travel")
    assertNotNull(amex)
    assertEquals(CardNetwork.AMEX, amex!!.suggestedNetwork)
    assertEquals(CardFinish.SANDSTONE, amex.finish)

    val idfc = CardBankMatcher.match("IDFC Salary")
    assertNotNull(idfc)
    assertEquals("IDFC FIRST Bank", idfc!!.bankLabel)
    assertEquals(CardFinish.BURGUNDY, idfc.finish)

    assertNull(CardBankMatcher.match("A"))
    assertNull(CardBankMatcher.match("My Personal Card"))
  }

  @Test
  fun starterWalkthroughDeck_identifiesSampleCardsForSelectiveRemoval() {
    val starter = DemoSampleDeck.starterWalkthroughCards()
    assertEquals(3, starter.size)
    assertTrue(starter.all { DemoSampleDeck.isSampleCard(it) })
    assertTrue(starter.any { it.kind == CardKind.CREDIT })
    assertTrue(starter.any { it.kind == CardKind.DEBIT })
  }
}
