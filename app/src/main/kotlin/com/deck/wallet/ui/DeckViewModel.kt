package com.deck.wallet.ui

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.deck.wallet.BuildConfig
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
  val firstRealCardNameAdded: String? = null,
  val isProUnlocked: Boolean = false,
  val proPlanType: WalletDeckProPlan? = null,
) {
  companion object {
    const val FREE_TOTAL_CARD_LIMIT = 6
    const val FREE_CUSTOM_COVER_LIMIT = 1
  }

  val userCardsCount: Int
    get() = cards.count { !DemoSampleDeck.isSampleCard(it) }

  val userCreditCount: Int
    get() = cards.count { it.kind == CardKind.CREDIT && !DemoSampleDeck.isSampleCard(it) }

  val userSavingsCount: Int
    get() = cards.count { it.kind == CardKind.DEBIT && !DemoSampleDeck.isSampleCard(it) }

  val userCustomCoverCount: Int
    get() = cards.count { !DemoSampleDeck.isSampleCard(it) && !it.customFrontImageId.isNullOrBlank() }

  /** Pinned card #1 (or top user card) can float over apps free; Pro unlocks any card. */
  val freePipCardId: String?
    get() = cards.firstOrNull { !DemoSampleDeck.isSampleCard(it) }?.id

  fun canAddUserCard(): Boolean = isProUnlocked || userCardsCount < FREE_TOTAL_CARD_LIMIT

  fun canSaveCard(card: CardItem): Boolean {
    if (DemoSampleDeck.isSampleCard(card)) return false
    if (isProUnlocked) return true
    val existing = cards.firstOrNull { it.id == card.id }
    if (existing != null) return true
    return userCardsCount < FREE_TOTAL_CARD_LIMIT
  }

  fun canFloatCard(card: CardItem): Boolean =
    isProUnlocked || DemoSampleDeck.isSampleCard(card) || card.id == freePipCardId

  fun canUseCustomCover(editingCardId: String?): Boolean {
    if (isProUnlocked) return true
    val existingHasCover =
      editingCardId != null &&
        cards.firstOrNull { it.id == editingCardId }?.customFrontImageId?.isNotBlank() == true
    return existingHasCover || userCustomCoverCount < FREE_CUSTOM_COVER_LIMIT
  }

  fun isViewModeUnlocked(mode: DeckViewMode): Boolean =
    isProUnlocked || mode == DeckViewMode.STACK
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
        if (!BuildConfig.IS_DEMO_BUILD) {
          storedCards
        } else if (storedCards.isEmpty() && !demoPrefs.getBoolean("demo_seeded", false)) {
          val sample = DemoSampleDeck.cards(initialSettings.region)
          demoPrefs.edit()
            .putBoolean("demo_seeded", true)
            .putBoolean("demo_v14_pack_seeded", true)
            .apply()
          vault.saveCards(sample)
          sample
        } else if (!demoPrefs.getBoolean("demo_v14_pack_seeded", false) &&
          storedCards.isNotEmpty() &&
          storedCards.all { DemoSampleDeck.isSampleCard(it) }
        ) {
          val fullPack = DemoSampleDeck.cards(initialSettings.region)
          demoPrefs.edit().putBoolean("demo_v14_pack_seeded", true).apply()
          vault.saveCards(fullPack)
          fullPack
        } else {
          demoPrefs.edit().putBoolean("demo_v14_pack_seeded", true).apply()
          storedCards
        }
      val isPro =
        if (BuildConfig.IS_DEMO_BUILD) {
          demoPrefs.getBoolean("pro_unlocked", false)
        } else {
          demoPrefs.getBoolean("play_pro_verified", false)
        }
      val baseSettings =
        if (!isPro && initialSettings.viewMode != DeckViewMode.STACK) {
          initialSettings.copy(viewMode = DeckViewMode.STACK).also { settingsStore.save(it) }
        } else {
          initialSettings
        }
      val upgradedSettings =
        if (savedCards.isNotEmpty() && !baseSettings.hasCompletedOnboarding) {
          baseSettings.copy(hasCompletedOnboarding = true).also { settingsStore.save(it) }
        } else {
          baseSettings
        }
      _uiState.update { state ->
        val savedPlan =
          if (isPro) {
            if (BuildConfig.IS_DEMO_BUILD) {
              demoPrefs.getString("pro_plan", null)?.let { name ->
                runCatching { WalletDeckProPlan.valueOf(name) }.getOrNull()
              } ?: WalletDeckProPlan.LIFETIME
            } else {
              WalletDeckProPlan.LIFETIME
            }
          } else {
            null
          }
        state.copy(
          cards = savedCards,
          settings = upgradedSettings,
          activeCardId = savedCards.firstOrNull()?.id,
          isLoaded = true,
          sampleGuideDismissed = demoPrefs.getBoolean("sample_guide_dismissed", false),
          isProUnlocked = isPro,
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
    val currentState = _uiState.value
    val current = currentState.settings
    if (!currentState.isProUnlocked) return
    val entries = DeckViewMode.entries
    val nextMode = entries[(entries.indexOf(current.viewMode) + 1) % entries.size]
    updateSettings(current.copy(viewMode = nextMode))
  }

  fun setViewMode(mode: DeckViewMode) {
    val currentState = _uiState.value
    val current = currentState.settings
    if (!currentState.isProUnlocked && mode != DeckViewMode.STACK) return
    if (current.viewMode == mode) return
    updateSettings(current.copy(viewMode = mode))
  }

  fun updateSettings(updated: AppSettings) {
    val previousRegion = _uiState.value.settings.region
    val sanitized =
      if (!_uiState.value.isProUnlocked && updated.viewMode != DeckViewMode.STACK) {
        updated.copy(viewMode = DeckViewMode.STACK)
      } else {
        updated
      }
    settingsStore.save(sanitized)
    val currentCards = _uiState.value.cards
    val onlySampleCardsLoaded =
      currentCards.isNotEmpty() && currentCards.all { DemoSampleDeck.isSampleCard(it) }
    if (previousRegion != sanitized.region && onlySampleCardsLoaded) {
      val refreshedSamples =
        if (currentCards.size <= 3) DemoSampleDeck.starterWalkthroughCards(sanitized.region)
        else DemoSampleDeck.cards(sanitized.region)
      _uiState.update {
        it.copy(
          settings = sanitized,
          cards = refreshedSamples,
          filter = DeckFilter.ALL,
          activeCardId = refreshedSamples.firstOrNull()?.id,
          isFlipped = false,
          isNumberRevealed = if (!sanitized.maskNumbersByDefault) true else it.isNumberRevealed,
        )
      }
      syncSystemIntegrations(refreshedSamples)
      viewModelScope.launch { vault.saveCards(refreshedSamples) }
      return
    }
    _uiState.update {
      it.copy(
        settings = sanitized,
        isNumberRevealed = if (!sanitized.maskNumbersByDefault) true else it.isNumberRevealed,
      )
    }
  }

  fun saveCard(card: CardItem) {
    if (DemoSampleDeck.isSampleCard(card)) return
    val current = _uiState.value.cards
    val previousUserCount = current.count { !DemoSampleDeck.isSampleCard(it) }
    val hasSamplesPresent = current.any { DemoSampleDeck.isSampleCard(it) }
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
    val shouldPromptClearDemo =
      !exists &&
        previousUserCount == 0 &&
        hasSamplesPresent &&
        !demoPrefs.getBoolean("first_real_card_demo_prompt_shown", false)
    if (shouldPromptClearDemo) {
      demoPrefs.edit().putBoolean("first_real_card_demo_prompt_shown", true).apply()
    }
    _uiState.update {
      it.copy(
        cards = updatedCards,
        filter = nextFilter,
        activeCardId = card.id,
        isFlipped = if (exists) it.isFlipped else false,
        settings = updatedSettings,
        firstRealCardNameAdded =
          if (shouldPromptClearDemo) card.nickname.ifBlank { card.issuer }.ifBlank { "card" }
          else it.firstRealCardNameAdded,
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

  fun loadSampleDeck(starterOnly: Boolean = false) {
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
        firstRealCardNameAdded = null,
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

  fun dismissFirstRealCardPrompt() {
    demoPrefs.edit().putBoolean("first_real_card_demo_prompt_shown", true).apply()
    _uiState.update { it.copy(firstRealCardNameAdded = null) }
  }

  fun dismissSampleGuide() {
    demoPrefs.edit().putBoolean("sample_guide_dismissed", true).apply()
    _uiState.update { it.copy(sampleGuideDismissed = true) }
  }

  fun syncPlayProEntitlement(owned: Boolean) {
    demoPrefs.edit()
      .putBoolean("play_pro_verified", owned)
      .apply()
    val currentSettings = _uiState.value.settings
    val safeSettings =
      if (!owned && currentSettings.viewMode != DeckViewMode.STACK) {
        currentSettings.copy(viewMode = DeckViewMode.STACK).also { settingsStore.save(it) }
      } else {
        currentSettings
      }
    _uiState.update {
      it.copy(
        isProUnlocked = owned,
        proPlanType = if (owned) WalletDeckProPlan.LIFETIME else null,
        settings = safeSettings,
      )
    }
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
      .apply()
    val currentSettings = _uiState.value.settings
    val resetSettings =
      if (currentSettings.viewMode != DeckViewMode.STACK) {
        currentSettings.copy(viewMode = DeckViewMode.STACK).also { settingsStore.save(it) }
      } else {
        currentSettings
      }
    _uiState.update {
      it.copy(
        isProUnlocked = false,
        proPlanType = null,
        settings = resetSettings,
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
