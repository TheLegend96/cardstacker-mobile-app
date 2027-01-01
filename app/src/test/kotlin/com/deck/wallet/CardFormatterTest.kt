package com.deck.wallet

import androidx.compose.ui.text.AnnotatedString
import com.deck.wallet.model.BankRoutingFormat
import com.deck.wallet.model.CardBankMatcher
import com.deck.wallet.model.CardFinish
import com.deck.wallet.model.CardFormatter
import com.deck.wallet.model.CardKind
import com.deck.wallet.model.CardNetwork
import com.deck.wallet.model.DeckViewMode
import com.deck.wallet.model.DemoSampleDeck
import com.deck.wallet.model.WalletRegion
import com.deck.wallet.model.resolveCardBackAppearance
import com.deck.wallet.ui.components.cardNumberVisualTransformation
import com.deck.wallet.ui.components.defaultCardCorners
import com.deck.wallet.ui.components.expiryVisualTransformation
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
  fun formatSingleLineGroupsForPip_keepsAll16DigitsInOneRow() {
    val groups = CardFormatter.formatSingleLineGroupsForPip("4532891044216995", CardNetwork.VISA)
    assertEquals(listOf("4532", "8910", "4421", "6995"), groups)
    val amex = CardFormatter.formatSingleLineGroupsForPip("378282246310005", CardNetwork.AMEX)
    assertEquals(listOf("3782", "822463", "10005"), amex)
  }

  @Test
  fun parseCardOcrText_extractsPanAndExpiryLeavingCvvEmptyWhenHidden() {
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
    assertEquals("", draft.cvv)
    assertEquals("", draft.holderName)
  }

  @Test
  fun parseCardOcrText_reconstructs2x2GridPanAndPicksExpiryOverValidFrom() {
    val raw =
      """
      HDFC BANK
      4532 8910
      PRUTHVIRAJ MANE
      4421 6993
      VALID FROM 08/24
      VALID THRU 08/29
      """.trimIndent()
    val draft = CardFormatter.parseCardOcrText(raw)
    assertEquals("4532891044216993", draft.number)
    assertEquals("08/29", draft.expiry)
    assertEquals("", draft.cvv)
    assertEquals("", draft.holderName)
  }

  @Test
  fun matchFinishFromRgbSamples_detectsCardColorsAndIndianBrands() {
    assertEquals(CardFinish.COPPER, CardFormatter.matchFinishFromRgbSamples(List(20) { 0xFFD85C27.toInt() }))
    assertEquals(CardFinish.EMERALD, CardFormatter.matchFinishFromRgbSamples(List(20) { 0xFF0E5A3E.toInt() }))
    assertEquals(CardFinish.NAVY_PRISM, CardFormatter.matchFinishFromRgbSamples(List(20) { 0xFF0B1F3A.toInt() }))
    assertEquals(CardFinish.SANDSTONE, CardFormatter.matchFinishFromRgbSamples(List(20) { 0xFFD9D2C7.toInt() }))
    assertEquals(CardFinish.GOLD, CardFormatter.matchFinishFromRgbSamples(List(20) { 0xFF141414.toInt() }, "HDFC REGALIA GOLD"))
    assertEquals("4111111111111111", CardFormatter.extractPanNumber("SWIGGY HDFC CREDIT CARD\n4111 1111 1111 1111"))
  }

  @Test
  fun cardNumberVisualTransformation_mapsOffsetsMonotonicallyWithoutCursorReversal() {
    for (len in 0..16) {
      val digits = "4532891044216995".take(len)
      val tx = cardNumberVisualTransformation(CardNetwork.VISA, digits.length)
      val result = tx.filter(AnnotatedString(digits))
      assertEquals(CardFormatter.formatInputGroups(digits, CardNetwork.VISA), result.text.text)

      var prevTransformed = -1
      for (origOffset in 0..digits.length) {
        val mapped = result.offsetMapping.originalToTransformed(origOffset)
        assertTrue(mapped in 0..result.text.length)
        assertTrue(mapped >= prevTransformed)
        prevTransformed = mapped
      }
      assertEquals(result.text.length, result.offsetMapping.originalToTransformed(digits.length))

      var prevOriginal = -1
      for (transOffset in 0..result.text.length) {
        val mapped = result.offsetMapping.transformedToOriginal(transOffset)
        assertTrue(mapped in 0..digits.length)
        assertTrue(mapped >= prevOriginal)
        prevOriginal = mapped
      }
    }
  }

  @Test
  fun expiryVisualTransformation_formats1027As10Slash27WithEndCursor() {
    val digits = "1027"
    val result = expiryVisualTransformation().filter(AnnotatedString(digits))
    assertEquals("10/27", result.text.text)
    assertEquals(5, result.offsetMapping.originalToTransformed(4))
    assertEquals(4, result.offsetMapping.transformedToOriginal(5))
    // Typing '2' after "10" places cursor after '2' ("10/2|"), not before!
    val partial = expiryVisualTransformation().filter(AnnotatedString("102"))
    assertEquals("10/2", partial.text.text)
    assertEquals(4, partial.offsetMapping.originalToTransformed(3))
  }

  @Test
  fun deckViewMode_containsStackGridListInOrder() {
    assertEquals(
      listOf(DeckViewMode.STACK, DeckViewMode.GRID, DeckViewMode.LIST),
      DeckViewMode.entries,
    )
    assertEquals(listOf("Stack", "Grid", "List"), DeckViewMode.entries.map { it.label })
  }

  @Test
  fun defaultCardCorners_returnsOrderedClockwiseQuadWithinUnitBounds() {
    listOf(0.56f, 0.75f, 1.33f, 1.78f).forEach { aspect ->
      val corners = defaultCardCorners(aspect)
      assertEquals(4, corners.size)
      corners.forEach { pt ->
        assertTrue(pt.x in 0.01f..0.99f)
        assertTrue(pt.y in 0.01f..0.99f)
      }
      // Top-left -> Top-right -> Bottom-right -> Bottom-left clockwise ordering
      assertTrue(corners[1].x > corners[0].x)
      assertEquals(corners[0].y, corners[1].y, 0.001f)
      assertTrue(corners[2].y > corners[1].y)
      assertEquals(corners[1].x, corners[2].x, 0.001f)
      assertEquals(corners[0].x, corners[3].x, 0.001f)
      assertEquals(corners[2].y, corners[3].y, 0.001f)
    }
  }

  @Test
  fun resolveCardBackAppearance_adaptsInkContrastForCustomDominantColors() {
    val darkBack = resolveCardBackAppearance(CardFinish.SANDSTONE, 0xFF102A43L)
    assertTrue(darkBack.isCustomColor)
    assertFalse(darkBack.darkInkOnCard)

    val lightBack = resolveCardBackAppearance(CardFinish.OBSIDIAN, 0xFFF3EFE6L)
    assertTrue(lightBack.isCustomColor)
    assertTrue(lightBack.darkInkOnCard)

    val fallback = resolveCardBackAppearance(CardFinish.EMERALD, null)
    assertFalse(fallback.isCustomColor)
    assertEquals(CardFinish.EMERALD.baseColor, fallback.baseColor)
  }

  @Test
  fun detectNetwork_supportsGlobalCardsAndResolvesRegionalBinOverlap() {
    assertEquals(CardNetwork.DISCOVER, CardFormatter.detectNetwork("6011000990139424", WalletRegion.US))
    assertEquals(CardNetwork.DISCOVER, CardFormatter.detectNetwork("6510000000000000", WalletRegion.US))
    assertEquals(CardNetwork.RUPAY, CardFormatter.detectNetwork("6070941288036148", WalletRegion.INDIA))
    assertEquals(CardNetwork.DINERS, CardFormatter.detectNetwork("36220011223344", WalletRegion.US))
    assertEquals(CardNetwork.JCB, CardFormatter.detectNetwork("3528000000000007", WalletRegion.US))
    assertEquals(CardNetwork.UNIONPAY, CardFormatter.detectNetwork("6200000000000005", WalletRegion.EUROPE))
  }

  @Test
  fun cleanAndValidateRoutingCode_supportsSortCodeRoutingIbanAndIfsc() {
    assertEquals("04-00-04", CardFormatter.cleanRoutingCode("040004", BankRoutingFormat.SORT_CODE))
    assertTrue(CardFormatter.isValidRoutingCode("04-00-04", BankRoutingFormat.SORT_CODE))
    assertFalse(CardFormatter.isValidRoutingCode("04-00", BankRoutingFormat.SORT_CODE))

    assertTrue(CardFormatter.isValidRoutingCode("026009593", BankRoutingFormat.ROUTING))
    assertFalse(CardFormatter.isValidRoutingCode("12345", BankRoutingFormat.ROUTING))

    assertTrue(CardFormatter.isValidRoutingCode("GB29NWBK60161331926819", BankRoutingFormat.IBAN))
    assertTrue(CardFormatter.isValidRoutingCode("HDFC0001234", BankRoutingFormat.IFSC))
  }

  @Test
  fun bankMatcherAndSampleDeck_coverMajorGlobalEconomies() {
    assertEquals("Chase", CardBankMatcher.match("Chase Sapphire")?.bankLabel)
    assertEquals("Monzo", CardBankMatcher.match("Monzo Max")?.bankLabel)
    assertEquals("Revolut", CardBankMatcher.match("Revolut Metal")?.bankLabel)
    assertEquals(CardNetwork.DISCOVER, CardBankMatcher.match("Discover it")?.suggestedNetwork)

    assertEquals(3, DemoSampleDeck.starterWalkthroughCards(WalletRegion.US).size)
    assertEquals(3, DemoSampleDeck.starterWalkthroughCards(WalletRegion.UK).size)
    assertEquals(3, DemoSampleDeck.starterWalkthroughCards(WalletRegion.EUROPE).size)
    assertEquals(3, DemoSampleDeck.starterWalkthroughCards(WalletRegion.INDIA).size)
    assertEquals("Debit", WalletRegion.UK.debitLabel)
    assertEquals("Savings", WalletRegion.INDIA.debitLabel)
  }

  @Test
  fun creditCardCatalog_suggestsBankVariantsAndFallbacksOffline() {
    val indiaBanks = com.deck.wallet.model.CreditCardCatalog.topBanks(WalletRegion.INDIA)
    assertTrue(indiaBanks.contains("HDFC"))
    assertTrue(indiaBanks.contains("SBI"))

    val hdfcVariants = com.deck.wallet.model.CreditCardCatalog.suggestionsFor("hdfc", WalletRegion.INDIA)
    assertTrue(hdfcVariants.any { it.displayName == "HDFC Infinia" })
    assertTrue(hdfcVariants.any { it.displayName == "Swiggy HDFC" && it.network == CardNetwork.MASTERCARD })

    val chaseVariants = com.deck.wallet.model.CreditCardCatalog.suggestionsFor("chase", WalletRegion.US)
    assertTrue(chaseVariants.any { it.displayName == "Chase Sapphire Preferred" })

    val livePlusMatch = CardBankMatcher.match("HSBC Live+")
    assertEquals(CardFinish.CRIMSON, livePlusMatch?.finish)
    val marqueeMatch = CardBankMatcher.match("YES Marquee")
    assertEquals("YES Bank", marqueeMatch?.bankLabel)
  }
}
