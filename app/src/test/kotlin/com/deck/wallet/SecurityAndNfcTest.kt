package com.deck.wallet

import com.deck.wallet.model.CardFormatter
import com.deck.wallet.model.CardKind
import com.deck.wallet.model.CardNetwork
import com.deck.wallet.nfc.EmvNfcCardReader
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SecurityAndNfcTest {
  @Test
  fun parseDraftFromPayloads_extractsPanExpiryHolderAndCarrierFromEmvTrack2() {
    // BER-TLV constructed tag 70 containing:
    // 57 (Track2: 4532891044216995 D 2908 ...), 5F20 (PRUTHVIRAJ/MANE), 50 (HDFC VISA CREDIT)
    val track2Hex = "4532891044216995D290810100000000F"
    val track2Bytes = hexToBytes(track2Hex)
    val holderBytes = "PRUTHVIRAJ/MANE".toByteArray(Charsets.US_ASCII)
    val labelBytes = "VISA CREDIT".toByteArray(Charsets.US_ASCII)

    val payload =
      byteArrayOf(0x57, track2Bytes.size.toByte()) +
        track2Bytes +
        byteArrayOf(0x5F, 0x20, holderBytes.size.toByte()) +
        holderBytes +
        byteArrayOf(0x50, labelBytes.size.toByte()) +
        labelBytes

    val draft = EmvNfcCardReader.parseDraftFromPayloads(listOf(payload))
    assertNotNull(draft)
    assertEquals("4532891044216995", draft?.number)
    assertEquals("08/29", draft?.expiry)
    assertEquals("PRUTHVIRAJ MANE", draft?.holderName)
    assertEquals(CardKind.CREDIT, draft?.detectedKind)
  }

  @Test
  fun buildGpoApdu_populatesPdolWithTtqAndInrCurrency() {
    // PDOL requesting 9F66 (4 bytes), 5F2A (2 bytes), 9F37 (4 bytes)
    val pdol = hexToBytes("9F66045F2A029F3704")
    val gpo = EmvNfcCardReader.buildGpoApdu(pdol)
    assertEquals(0x80.toByte(), gpo[0])
    assertEquals(0xA8.toByte(), gpo[1])
    // Value bytes length inside 83 0A ...: TTQ starts with 0x36, currency has 03 56
    assertEquals(0x36.toByte(), gpo[7])
    assertEquals(0x03.toByte(), gpo[11])
    assertEquals(0x56.toByte(), gpo[12])
  }

  @Test
  fun detectNetwork_handlesExtendedRupayBinsAndCvvOcr() {
    assertEquals(CardNetwork.RUPAY, CardFormatter.detectNetwork("6521501234567890"))
    val ocr = CardFormatter.parseCardOcrText("4111 1111 1111 1111\nVALID THRU 08/29\nCVV 418")
    assertEquals("418", ocr.cvv)
    assertEquals("08/29", ocr.expiry)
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

  private fun hexToBytes(hex: String): ByteArray =
    ByteArray(hex.length / 2) { idx ->
      hex.substring(idx * 2, idx * 2 + 2).toInt(16).toByte()
    }
}
