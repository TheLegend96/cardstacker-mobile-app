package com.deck.wallet

import com.deck.wallet.model.CardFormatter
import com.deck.wallet.model.CardNetwork
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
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
    assertEquals("", CardFormatter.parseCardOcrText("4532 8910 4421 6993\n08/29\nCVV 418").expiry)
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
}
