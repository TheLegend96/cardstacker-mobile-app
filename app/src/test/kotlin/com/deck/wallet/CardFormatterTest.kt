package com.deck.wallet

import com.deck.wallet.model.CardFormatter
import com.deck.wallet.model.CardNetwork
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CardFormatterTest {
  @Test
  fun detectNetwork_identifiesCommonPrefixes() {
    assertEquals(CardNetwork.VISA, CardFormatter.detectNetwork("4532891044216995"))
    assertEquals(CardNetwork.MASTERCARD, CardFormatter.detectNetwork("5412780422190832"))
    assertEquals(CardNetwork.MASTERCARD, CardFormatter.detectNetwork("2225123456789012"))
    assertEquals(CardNetwork.AMEX, CardFormatter.detectNetwork("378282246310005"))
    assertEquals(CardNetwork.RUPAY, CardFormatter.detectNetwork("6070941288036148"))
  }

  @Test
  fun isValidLuhn_validatesStandardTestPan() {
    assertTrue(CardFormatter.isValidLuhn("4111111111111111"))
    assertTrue(CardFormatter.isValidLuhn("378282246310005"))
    assertFalse(CardFormatter.isValidLuhn("4111111111111112"))
    assertFalse(CardFormatter.isValidLuhn("0000000000000000"))
  }

  @Test
  fun formatChunksForPip_groups16DigitsIntoTwoBalancedRows() {
    val rows = CardFormatter.formatChunksForPip("4532891044216995", CardNetwork.VISA)
    assertEquals(
      listOf(
        listOf("4532", "8910"),
        listOf("4421", "6995"),
      ),
      rows,
    )
  }

  @Test
  fun parseCardOcrText_extractsPanExpiryAndHolder() {
    val raw =
      """
      HDFC BANK
      4111 1111 1111 1111
      VALID THRU 08/29
      SANJAY MEENA
      """.trimIndent()
    val draft = CardFormatter.parseCardOcrText(raw)
    assertEquals("4111111111111111", draft.number)
    assertEquals("08/29", draft.expiry)
    assertEquals("SANJAY MEENA", draft.holderName)
  }
}
