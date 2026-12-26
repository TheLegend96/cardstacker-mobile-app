package com.deck.wallet.ui

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.deck.wallet.data.CardImageVault
import com.deck.wallet.data.EncryptedCardVault
import com.deck.wallet.data.SettingsStore
import com.deck.wallet.model.AppSettings
import com.deck.wallet.model.CardItem
import com.deck.wallet.model.CardKind
import com.deck.wallet.model.DeckFilter
import com.deck.wallet.model.DeckViewMode
import com.deck.wallet.model.DemoSampleDeck
import com.deck.wallet.shortcuts.DeckShortcutsHelper
import com.deck.wallet.ui.screens.WalletDeckProPlan
import com.deck.wallet.widget.DeckPipWidgetProvider
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class DeckUiState(
  val cards: List<CardItem> = emptyList(),
  val filter: DeckFilter = DeckFilter.ALL,
  val activeCardId: String? = null,
  val isFlipped: Boolean = false,
  val isNumberRevealed: Boolean = false,
  val pipCvvVisible: Boolean = true,
  val copiedField: String? = null,
  val settings: AppSettings = AppSettings(),
  val isLocked: Boolean = false,
  val lockError: String? = null,
  val isLoaded: Boolean = false,
  val sampleGuideDismissed: Boolean = false,
  val freePipFloatsRemaining: Int = FREE_PIP_FLOAT_ALLOWANCE,
  val isProUnlocked: Boolean = false,
  val proPlanType: WalletDeckProPlan? = null,
) {
  companion object {
    const val FREE_PIP_FLOAT_ALLOWANCE = 5
    const val FREE_CREDIT_CARD_LIMIT = 4
    const val FREE_SAVINGS_CARD_LIMIT = 2
  }

  val userCreditCount: Int
    get() = cards.count { it.kind == CardKind.CREDIT && !DemoSampleDeck.isSampleCard(it) }

  val userSavingsCount: Int
    get() = cards.count { it.kind == CardKind.DEBIT && !DemoSampleDeck.isSampleCard(it) }

  fun canAddCardKind(kind: CardKind): Boolean {
    if (isProUnlocked) return true
    return when (kind) {
      CardKind.CREDIT -> userCreditCount < FREE_CREDIT_CARD_LIMIT
      CardKind.DEBIT -> userSavingsCount < FREE_SAVINGS_CARD_LIMIT
    }
  }

  fun canSaveCard(card: CardItem): Boolean {
    if (isProUnlocked || DemoSampleDeck.isSampleCard(card)) return true
    val existing = cards.firstOrNull { it.id == card.id }
    if (existing != null && existing.kind == card.kind) return true
    return canAddCardKind(card.kind)
  }
  val sampleCardsCount: Int
    get() = cards.count { DemoSampleDeck.isSampleCard(it) }

  val showSampleGuide: Boolean
    get() = sampleCardsCount > 0 && !sampleGuideDismissed

  val visibleCards: List<CardItem>
    get() =
      when (filter) {
        DeckFilter.ALL -> cards
        DeckFilter.CREDIT -> cards.filter { it.kind == CardKind.CREDIT }
        DeckFilter.DEBIT -> cards.filter { it.kind == CardKind.DEBIT }
      }

  val activeCard: CardItem?
    get() = visibleCards.firstOrNull { it.id == activeCardId } ?: visibleCards.firstOrNull()
}

class DeckViewModel(application: Application) : AndroidViewModel(application) {
  private val vault = EncryptedCardVault(application)
  private val settingsStore = SettingsStore(application)
  private val demoPrefs = application.getSharedPreferences("deck_demo_state", Context.MODE_PRIVATE)

  private val _uiState = MutableStateFlow(DeckUiState())
  val uiState: StateFlow<DeckUiState> = _uiState.asStateFlow()

  private var autoHideJob: Job? = null
  private var copyClearJob: Job? = null

  init {
    val initialSettings = settingsStore.load()
    _uiState.update {
      it.copy(
        settings = initialSettings,
        isLocked = initialSettings.requireBiometric,
        isNumberRevealed = !initialSettings.maskNumbersByDefault,
      )
    }
    viewModelScope.launch {
      val storedCards = vault.loadCards().sortedWith(compareByDescending { it.pinned })
      val savedCards =
        if (storedCards.isEmpty() && !demoPrefs.getBoolean("demo_seeded", false)) {
          val sample = DemoSampleDeck.cards(initialSettings.region)
          demoPrefs.edit()
            .putBoolean("demo_seeded", true)
            .putBoolean("demo_v5_bank_patterns_seeded", true)
            .apply()
          vault.saveCards(sample)
          sample
        } else if (!demoPrefs.getBoolean("demo_v5_bank_patterns_seeded", false) && storedCards.isNotEmpty()) {
          val samplesById = DemoSampleDeck.cards(initialSettings.region).associateBy { it.id }
          val enriched =
            storedCards.map { card ->
              val sample = samplesById[card.id] ?: return@map card
              card.copy(
                patternId = card.patternId ?: sample.patternId,
                accountNumber = card.accountNumber.ifEmpty { sample.accountNumber },
                ifscCode = card.ifscCode.ifEmpty { sample.ifscCode },
              )
            }
          demoPrefs.edit().putBoolean("demo_v5_bank_patterns_seeded", true).apply()
          if (enriched != storedCards) {
            vault.saveCards(enriched)
          }
          enriched
        } else {
          storedCards
        }
      val upgradedSettings =
        if (savedCards.isNotEmpty() && !initialSettings.hasCompletedOnboarding) {
          initialSettings.copy(hasCompletedOnboarding = true).also { settingsStore.save(it) }
        } else {
          initialSettings
        }
      _uiState.update { state ->
        val savedPlan =
          demoPrefs.getString("pro_plan", null)?.let { name ->
            runCatching { WalletDeckProPlan.valueOf(name) }.getOrNull()
          }
        state.copy(
          cards = savedCards,
          settings = upgradedSettings,
          activeCardId = savedCards.firstOrNull()?.id,
          isLoaded = true,
          sampleGuideDismissed = demoPrefs.getBoolean("sample_guide_dismissed", false),
          freePipFloatsRemaining =
            demoPrefs.getInt("free_pip_floats_remaining", DeckUiState.FREE_PIP_FLOAT_ALLOWANCE)
              .coerceIn(0, DeckUiState.FREE_PIP_FLOAT_ALLOWANCE),
          isProUnlocked = demoPrefs.getBoolean("pro_unlocked", false),
          proPlanType = savedPlan,
        )
      }
      syncSystemIntegrations(savedCards)
    }
  }

  private fun syncSystemIntegrations(cards: List<CardItem>) {
    val app = getApplication<Application>()
    DeckShortcutsHelper.syncShortcuts(app, cards)
    DeckPipWidgetProvider.refreshAll(app)
  }

  fun unlockSucceeded() {
    _uiState.update { it.copy(isLocked = false, lockError = null) }
  }

  fun unlockFailed(message: String) {
    _uiState.update { it.copy(lockError = message) }
  }

  fun lockIfRequired() {
    if (_uiState.value.settings.requireBiometric) {
      _uiState.update {
        it.copy(
          isLocked = true,
          isNumberRevealed = !it.settings.maskNumbersByDefault,
          isFlipped = false,
        )
      }
    }
  }

  fun selectFilter(filter: DeckFilter) {
    _uiState.update { state ->
      val nextVisible =
        when (filter) {
          DeckFilter.ALL -> state.cards
          DeckFilter.CREDIT -> state.cards.filter { it.kind == CardKind.CREDIT }
          DeckFilter.DEBIT -> state.cards.filter { it.kind == CardKind.DEBIT }
        }
      val nextActive =
        if (nextVisible.any { it.id == state.activeCardId }) state.activeCardId
        else nextVisible.firstOrNull()?.id
      state.copy(
        filter = filter,
        activeCardId = nextActive,
        isFlipped = false,
        isNumberRevealed = !state.settings.maskNumbersByDefault,
      )
    }
  }

  fun selectCard(cardId: String) {
    if (_uiState.value.activeCardId == cardId) return
    autoHideJob?.cancel()
    _uiState.update {
      it.copy(
        activeCardId = cardId,
        isFlipped = false,
        isNumberRevealed = !it.settings.maskNumbersByDefault,
      )
    }
  }

  fun selectCardAndFlip(cardId: String) {
    autoHideJob?.cancel()
    _uiState.update {
      it.copy(
        activeCardId = cardId,
        isFlipped = true,
        isNumberRevealed = !it.settings.maskNumbersByDefault,
      )
    }
  }

  fun cycleNextCardInPip() {
    val visible = _uiState.value.visibleCards
    if (visible.size < 2) return
    val currentIndex = visible.indexOfFirst { it.id == _uiState.value.activeCard?.id }.coerceAtLeast(0)
    val next = visible[(currentIndex + 1) % visible.size]
    _uiState.update { it.copy(activeCardId = next.id) }
  }

  fun toggleFlip() {
    autoHideJob?.cancel()
    _uiState.update {
      val nextFlipped = !it.isFlipped
      it.copy(
        isFlipped = nextFlipped,
        isNumberRevealed = if (!nextFlipped) !it.settings.maskNumbersByDefault else it.isNumberRevealed,
      )
    }
  }

  fun clearFlip() {
    if (!_uiState.value.isFlipped) return
    autoHideJob?.cancel()
    _uiState.update {
      it.copy(
        isFlipped = false,
        isNumberRevealed = !it.settings.maskNumbersByDefault,
      )
    }
  }

  fun toggleReveal() {
    autoHideJob?.cancel()
    val next = !_uiState.value.isNumberRevealed
    _uiState.update { it.copy(isNumberRevealed = next) }
    if (next && _uiState.value.settings.maskNumbersByDefault) {
      autoHideJob =
        viewModelScope.launch {
          delay(25_000L)
          _uiState.update { it.copy(isNumberRevealed = false) }
        }
    }
  }

  fun prepareForPip(card: CardItem) {
    autoHideJob?.cancel()
    _uiState.update {
      it.copy(
        activeCardId = card.id,
        pipCvvVisible = true,
      )
    }
  }

  fun togglePipCvv() {
    _uiState.update { it.copy(pipCvvVisible = !it.pipCvvVisible) }
  }

  fun markCopied(field: String) {
    copyClearJob?.cancel()
    _uiState.update { it.copy(copiedField = field) }
    copyClearJob =
      viewModelScope.launch {
        delay(1_800L)
        _uiState.update { if (it.copiedField == field) it.copy(copiedField = null) else it }
      }
  }

  fun toggleViewMode() {
    val current = _uiState.value.settings
    val entries = DeckViewMode.entries
    val nextMode = entries[(entries.indexOf(current.viewMode) + 1) % entries.size]
    updateSettings(current.copy(viewMode = nextMode))
  }

  fun setViewMode(mode: DeckViewMode) {
    val current = _uiState.value.settings
    if (current.viewMode == mode) return
    updateSettings(current.copy(viewMode = mode))
  }

  fun updateSettings(updated: AppSettings) {
    val previousRegion = _uiState.value.settings.region
    settingsStore.save(updated)
    val currentCards = _uiState.value.cards
    val onlySampleCardsLoaded =
      currentCards.isNotEmpty() && currentCards.all { DemoSampleDeck.isSampleCard(it) }
    if (previousRegion != updated.region && onlySampleCardsLoaded) {
      val refreshedSamples =
        if (currentCards.size <= 3) DemoSampleDeck.starterWalkthroughCards(updated.region)
        else DemoSampleDeck.cards(updated.region)
      _uiState.update {
        it.copy(
          settings = updated,
          cards = refreshedSamples,
          filter = DeckFilter.ALL,
          activeCardId = refreshedSamples.firstOrNull()?.id,
          isFlipped = false,
          isNumberRevealed = if (!updated.maskNumbersByDefault) true else it.isNumberRevealed,
        )
      }
      syncSystemIntegrations(refreshedSamples)
      viewModelScope.launch { vault.saveCards(refreshedSamples) }
      return
    }
    _uiState.update {
      it.copy(
        settings = updated,
        isNumberRevealed = if (!updated.maskNumbersByDefault) true else it.isNumberRevealed,
      )
    }
  }

  fun saveCard(card: CardItem) {
    val current = _uiState.value.cards
    val exists = current.any { it.id == card.id }
    val rawUpdated =
      if (exists) current.map { if (it.id == card.id) card else it }
      else listOf(card) + current
    val updatedCards = rawUpdated.sortedWith(compareByDescending { it.pinned })
    val nextFilter =
      if (_uiState.value.filter != DeckFilter.ALL &&
        _uiState.value.filter.name != card.kind.name
      ) {
        DeckFilter.ALL
      } else {
        _uiState.value.filter
      }
    val updatedSettings = _uiState.value.settings.copy(hasCompletedOnboarding = true)
    settingsStore.save(updatedSettings)
    _uiState.update {
      it.copy(
        cards = updatedCards,
        filter = nextFilter,
        activeCardId = card.id,
        isFlipped = if (exists) it.isFlipped else false,
        settings = updatedSettings,
      )
    }
    syncSystemIntegrations(updatedCards)
    val app = getApplication<Application>()
    viewModelScope.launch {
      vault.saveCards(updatedCards)
      CardImageVault.pruneUnused(
        app,
        updatedCards.mapNotNull { it.customFrontImageId }.toSet(),
      )
    }
  }

  fun deleteCard(card: CardItem) {
    val updatedCards = _uiState.value.cards.filterNot { it.id == card.id }
    _uiState.update {
      it.copy(
        cards = updatedCards,
        activeCardId = updatedCards.firstOrNull()?.id,
        isFlipped = false,
      )
    }
    syncSystemIntegrations(updatedCards)
    val app = getApplication<Application>()
    viewModelScope.launch {
      vault.saveCards(updatedCards)
      CardImageVault.pruneUnused(
        app,
        updatedCards.mapNotNull { it.customFrontImageId }.toSet(),
      )
    }
  }

  fun replayWelcomeGuide() {
    val updated = _uiState.value.settings.copy(hasCompletedOnboarding = false)
    updateSettings(updated)
  }

  fun loadSampleDeck(starterOnly: Boolean = true) {
    val region = _uiState.value.settings.region
    val samples =
      if (starterOnly) DemoSampleDeck.starterWalkthroughCards(region)
      else DemoSampleDeck.cards(region)
    val existingIds = _uiState.value.cards.map { it.id }.toSet()
    val merged = (_uiState.value.cards + samples.filterNot { it.id in existingIds })
      .sortedWith(compareByDescending { it.pinned })
    val updatedSettings = _uiState.value.settings.copy(hasCompletedOnboarding = true)
    settingsStore.save(updatedSettings)
    demoPrefs.edit()
      .putBoolean("demo_seeded", true)
      .putBoolean("sample_guide_dismissed", false)
      .apply()
    _uiState.update {
      it.copy(
        cards = merged,
        filter = DeckFilter.ALL,
        activeCardId = merged.firstOrNull()?.id,
        isFlipped = false,
        settings = updatedSettings,
        sampleGuideDismissed = false,
      )
    }
    syncSystemIntegrations(merged)
    viewModelScope.launch { vault.saveCards(merged) }
  }

  fun clearSampleCards() {
    val remaining = _uiState.value.cards.filterNot { DemoSampleDeck.isSampleCard(it) }
    demoPrefs.edit().putBoolean("sample_guide_dismissed", true).apply()
    _uiState.update {
      it.copy(
        cards = remaining,
        filter = DeckFilter.ALL,
        activeCardId = remaining.firstOrNull()?.id,
        isFlipped = false,
        sampleGuideDismissed = true,
      )
    }
    syncSystemIntegrations(remaining)
    val app = getApplication<Application>()
    viewModelScope.launch {
      vault.saveCards(remaining)
      CardImageVault.pruneUnused(
        app,
        remaining.mapNotNull { it.customFrontImageId }.toSet(),
      )
    }
  }

  fun dismissSampleGuide() {
    demoPrefs.edit().putBoolean("sample_guide_dismissed", true).apply()
    _uiState.update { it.copy(sampleGuideDismissed = true) }
  }

  /** Returns true if Picture-in-Picture launch is allowed; decrements free trial floats cleanly. */
  fun consumeFreePipFloat(): Boolean {
    val current = _uiState.value
    if (current.isProUnlocked) return true
    val remaining = current.freePipFloatsRemaining
    if (remaining <= 0) return false
    val updated = (remaining - 1).coerceAtLeast(0)
    demoPrefs.edit().putInt("free_pip_floats_remaining", updated).apply()
    _uiState.update { it.copy(freePipFloatsRemaining = updated) }
    return true
  }

  fun unlockProDemo(plan: WalletDeckProPlan) {
    demoPrefs.edit()
      .putBoolean("pro_unlocked", true)
      .putString("pro_plan", plan.name)
      .apply()
    _uiState.update { it.copy(isProUnlocked = true, proPlanType = plan) }
  }

  fun resetProDemoTrial() {
    demoPrefs.edit()
      .putBoolean("pro_unlocked", false)
      .remove("pro_plan")
      .putInt("free_pip_floats_remaining", DeckUiState.FREE_PIP_FLOAT_ALLOWANCE)
      .apply()
    _uiState.update {
      it.copy(
        isProUnlocked = false,
        proPlanType = null,
        freePipFloatsRemaining = DeckUiState.FREE_PIP_FLOAT_ALLOWANCE,
      )
    }
  }

  fun importCards(imported: List<CardItem>) {
    val mergedById = (_uiState.value.cards + imported).associateBy { it.id }
    val merged = mergedById.values.toList().sortedWith(compareByDescending { it.pinned })
    val updatedSettings =
      if (merged.isNotEmpty()) {
        _uiState.value.settings.copy(hasCompletedOnboarding = true).also { settingsStore.save(it) }
      } else {
        _uiState.value.settings
      }
    _uiState.update {
      it.copy(
        cards = merged,
        filter = DeckFilter.ALL,
        activeCardId = merged.firstOrNull()?.id,
        isFlipped = false,
        settings = updatedSettings,
      )
    }
    syncSystemIntegrations(merged)
    viewModelScope.launch { vault.saveCards(merged) }
  }

  fun clearAllCards() {
    _uiState.update {
      it.copy(
        cards = emptyList(),
        filter = DeckFilter.ALL,
        activeCardId = null,
        isFlipped = false,
      )
    }
    syncSystemIntegrations(emptyList())
    val app = getApplication<Application>()
    viewModelScope.launch {
      vault.saveCards(emptyList())
      CardImageVault.clearAll(app)
    }
  }
}
