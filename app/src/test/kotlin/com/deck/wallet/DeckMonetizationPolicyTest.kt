package com.deck.wallet

import com.deck.wallet.model.CardItem
import com.deck.wallet.model.CardKind
import com.deck.wallet.model.CardNetwork
import com.deck.wallet.model.DeckViewMode
import com.deck.wallet.model.DemoSampleDeck
import com.deck.wallet.model.WalletRegion
import com.deck.wallet.ui.DeckUiState
import com.deck.wallet.ui.screens.PaywallPricingDisplay
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DeckMonetizationPolicyTest {
  private fun userCard(
    id: String,
    kind: CardKind = CardKind.CREDIT,
    pinned: Boolean = false,
    coverId: String? = null,
  ): CardItem =
    CardItem(
      id = id,
      nickname = "Card $id",
      issuer = "Bank",
      kind = kind,
      network = CardNetwork.VISA,
      number = "4147202188904312",
      holderName = "Alex Morgan",
      expiry = "08/29",
      cvv = "418",
      finishId = "navy_prism",
      pinned = pinned,
      customFrontImageId = coverId,
    )

  @Test
  fun demoSampleDeckHas10CreditAnd4SavingsInEveryRegion() {
    WalletRegion.entries.forEach { region ->
      val cards = DemoSampleDeck.cards(region)
      val creditCount = cards.count { it.kind == CardKind.CREDIT }
      val debitCount = cards.count { it.kind == CardKind.DEBIT }
      assertEquals("Credit count mismatch for $region", 10, creditCount)
      assertEquals("Savings/Debit count mismatch for $region", 4, debitCount)
      assertTrue(cards.all { DemoSampleDeck.isSampleCard(it) })
      assertEquals(cards.size, cards.map { it.id }.toSet().size)
    }
  }

  @Test
  fun demoCardsCannotBeSavedOrEdited() {
    val sample = DemoSampleDeck.cards(WalletRegion.US).first()
    val state = DeckUiState(cards = listOf(sample), isProUnlocked = true)
    assertFalse(state.canSaveCard(sample))
    assertFalse(state.canSaveCard(sample.copy(nickname = "Renamed")))
  }

  @Test
  fun freeTierAllowsSixUserCardsAcrossBothKindsAndIgnoresDemoCards() {
    val demoCards = DemoSampleDeck.cards(WalletRegion.INDIA)
    val sixUserCards = (1..6).map { idx -> userCard("u-$idx", kind = if (idx % 2 == 0) CardKind.DEBIT else CardKind.CREDIT) }

    val fiveUserState = DeckUiState(cards = demoCards + sixUserCards.take(5), isProUnlocked = false)
    assertTrue(fiveUserState.canAddUserCard())
    assertTrue(fiveUserState.canSaveCard(userCard("u-6")))

    val sixUserState = DeckUiState(cards = demoCards + sixUserCards, isProUnlocked = false)
    assertEquals(6, sixUserState.userCardsCount)
    assertFalse(sixUserState.canAddUserCard())
    assertFalse(sixUserState.canSaveCard(userCard("u-7")))
    // Updating an existing user card stays allowed at the cap
    assertTrue(sixUserState.canSaveCard(sixUserCards.first().copy(nickname = "Edited")))

    val proState = sixUserState.copy(isProUnlocked = true)
    assertTrue(proState.canAddUserCard())
    assertTrue(proState.canSaveCard(userCard("u-7")))
  }

  @Test
  fun freeTierFloatsFirstCardAndRequiresProForOthers() {
    val demo = DemoSampleDeck.cards(WalletRegion.US).first()
    val firstUser = userCard("u-1", pinned = true)
    val secondUser = userCard("u-2", pinned = false)
    val state = DeckUiState(cards = listOf(firstUser, demo, secondUser), isProUnlocked = false)

    assertTrue(state.canFloatCard(demo))
    assertTrue(state.canFloatCard(firstUser))
    assertFalse(state.canFloatCard(secondUser))

    val pro = state.copy(isProUnlocked = true)
    assertTrue(pro.canFloatCard(secondUser))
  }

  @Test
  fun freeTierAllowsOneCustomCoverAndLocksSecond() {
    val c1 = userCard("u-1", coverId = "img-1")
    val c2 = userCard("u-2", coverId = null)
    val state = DeckUiState(cards = listOf(c1, c2), isProUnlocked = false)

    // Updating c1's own existing cover stays allowed
    assertTrue(state.canUseCustomCover(editingCardId = "u-1"))
    // Adding a custom cover on a second card or brand new card requires Pro
    assertFalse(state.canUseCustomCover(editingCardId = "u-2"))
    assertFalse(state.canUseCustomCover(editingCardId = null))

    val noCoverState = DeckUiState(cards = listOf(c2), isProUnlocked = false)
    assertTrue(noCoverState.canUseCustomCover(editingCardId = "u-2"))
    assertTrue(noCoverState.canUseCustomCover(editingCardId = null))
  }

  @Test
  fun freeTierAllowsOnlyStackViewAndLifetimePricingIsHero() {
    val free = DeckUiState(isProUnlocked = false)
    assertTrue(free.isViewModeUnlocked(DeckViewMode.STACK))
    assertFalse(free.isViewModeUnlocked(DeckViewMode.GRID))
    assertFalse(free.isViewModeUnlocked(DeckViewMode.LIST))

    val pro = DeckUiState(isProUnlocked = true)
    assertTrue(pro.isViewModeUnlocked(DeckViewMode.GRID))
    assertTrue(pro.isViewModeUnlocked(DeckViewMode.LIST))

    assertEquals("$9.99", PaywallPricingDisplay.forRegion(WalletRegion.US).lifetimeFormatted)
    assertEquals("₹499", PaywallPricingDisplay.forRegion(WalletRegion.INDIA).lifetimeFormatted)
  }
}
