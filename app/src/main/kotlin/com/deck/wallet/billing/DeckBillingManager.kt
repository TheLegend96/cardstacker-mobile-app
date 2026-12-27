package com.deck.wallet.billing

import android.app.Activity
import android.content.Context
import com.android.billingclient.api.AcknowledgePurchaseParams
import com.android.billingclient.api.BillingClient
import com.android.billingclient.api.BillingClientStateListener
import com.android.billingclient.api.BillingFlowParams
import com.android.billingclient.api.BillingResult
import com.android.billingclient.api.PendingPurchasesParams
import com.android.billingclient.api.ProductDetails
import com.android.billingclient.api.Purchase
import com.android.billingclient.api.PurchasesUpdatedListener
import com.android.billingclient.api.QueryProductDetailsParams
import com.android.billingclient.api.QueryPurchasesParams
import com.android.billingclient.api.acknowledgePurchase
import com.android.billingclient.api.queryProductDetails
import com.android.billingclient.api.queryPurchasesAsync
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

const val WALLETDECK_PRO_LIFETIME_PRODUCT_ID = "walletdeck_pro_lifetime"

data class BillingUiState(
  val isReady: Boolean = false,
  val formattedPrice: String? = null,
  val isPurchasing: Boolean = false,
  val isPurchasePending: Boolean = false,
  val statusMessage: String? = null,
)

/**
 * Google Play Billing wrapper for WalletDeck Pro (one-time non-consumable SKU).
 * Talks to the Google Play Store app over Binder IPC; keeps offline entitlement caching intact
 * whenever the Play Store cannot be reached.
 */
class DeckBillingManager(
  context: Context,
  private val enabled: Boolean,
  private val onEntitlementChanged: (Boolean) -> Unit,
) {
  private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
  private val _uiState = MutableStateFlow(BillingUiState())
  val uiState: StateFlow<BillingUiState> = _uiState.asStateFlow()

  private var lifetimeProductDetails: ProductDetails? = null
  private var isConnecting = false

  private val purchasesUpdatedListener =
    PurchasesUpdatedListener { billingResult, purchases ->
      when (billingResult.responseCode) {
        BillingClient.BillingResponseCode.OK -> {
          scope.launch {
            handlePurchases(purchases.orEmpty(), authoritativeEmptyRevokes = false)
          }
        }
        BillingClient.BillingResponseCode.USER_CANCELED -> {
          _uiState.update { it.copy(isPurchasing = false, statusMessage = null) }
        }
        BillingClient.BillingResponseCode.ITEM_ALREADY_OWNED -> {
          _uiState.update { it.copy(isPurchasing = false) }
          queryOwnedPurchases(userTriggeredRestore = true)
        }
        else -> {
          _uiState.update {
            it.copy(
              isPurchasing = false,
              statusMessage = readableBillingError(billingResult),
            )
          }
        }
      }
    }

  private val billingClient: BillingClient? =
    if (!enabled) {
      null
    } else {
      BillingClient.newBuilder(context.applicationContext)
        .setListener(purchasesUpdatedListener)
        .enablePendingPurchases(
          PendingPurchasesParams.newBuilder()
            .enableOneTimeProducts()
            .build(),
        )
        .enableAutoServiceReconnection()
        .build()
    }

  fun start() {
    if (!enabled || billingClient == null) return
    ensureConnected {
      scope.launch {
        queryProductDetailsInternal()
        queryOwnedPurchasesInternal(userTriggeredRestore = false)
      }
    }
  }

  fun refreshPurchases() {
    if (!enabled || billingClient == null) return
    ensureConnected {
      scope.launch {
        if (lifetimeProductDetails == null) {
          queryProductDetailsInternal()
        }
        queryOwnedPurchasesInternal(userTriggeredRestore = false)
      }
    }
  }

  fun restorePurchases() {
    if (!enabled || billingClient == null) return
    _uiState.update { it.copy(statusMessage = null) }
    ensureConnected(
      onFailure = {
        _uiState.update {
          it.copy(statusMessage = "Unable to reach Google Play. Try again when online.")
        }
      },
    ) {
      scope.launch {
        queryOwnedPurchasesInternal(userTriggeredRestore = true)
      }
    }
  }

  fun launchLifetimePurchase(activity: Activity) {
    val client = billingClient ?: return
    _uiState.update { it.copy(isPurchasing = true, statusMessage = null) }
    ensureConnected(
      onFailure = {
        _uiState.update {
          it.copy(
            isPurchasing = false,
            statusMessage = "Unable to reach Google Play right now. Check connection and retry.",
          )
        }
      },
    ) {
      scope.launch {
        val details = lifetimeProductDetails ?: queryProductDetailsInternal()
        if (details == null) {
          _uiState.update {
            it.copy(
              isPurchasing = false,
              statusMessage = "Lifetime Pass is not ready on Google Play yet.",
            )
          }
          return@launch
        }
        val productParams =
          BillingFlowParams.ProductDetailsParams.newBuilder()
            .setProductDetails(details)
            .build()
        val flowParams =
          BillingFlowParams.newBuilder()
            .setProductDetailsParamsList(listOf(productParams))
            .build()
        val result = client.launchBillingFlow(activity, flowParams)
        if (result.responseCode != BillingClient.BillingResponseCode.OK) {
          _uiState.update {
            it.copy(
              isPurchasing = false,
              statusMessage = readableBillingError(result),
            )
          }
        }
      }
    }
  }

  fun clearStatusMessage() {
    _uiState.update { it.copy(statusMessage = null) }
  }

  fun destroy() {
    billingClient?.endConnection()
    scope.cancel()
  }

  private fun queryOwnedPurchases(userTriggeredRestore: Boolean) {
    scope.launch {
      queryOwnedPurchasesInternal(userTriggeredRestore = userTriggeredRestore)
    }
  }

  private fun ensureConnected(
    onFailure: () -> Unit = {},
    onConnected: () -> Unit,
  ) {
    val client = billingClient ?: return
    if (client.isReady) {
      onConnected()
      return
    }
    if (isConnecting) return
    isConnecting = true
    client.startConnection(
      object : BillingClientStateListener {
        override fun onBillingSetupFinished(billingResult: BillingResult) {
          isConnecting = false
          if (billingResult.responseCode == BillingClient.BillingResponseCode.OK) {
            _uiState.update { it.copy(isReady = true) }
            onConnected()
          } else {
            _uiState.update { it.copy(isReady = false) }
            onFailure()
          }
        }

        override fun onBillingServiceDisconnected() {
          isConnecting = false
          _uiState.update { it.copy(isReady = false) }
        }
      },
    )
  }

  private suspend fun queryProductDetailsInternal(): ProductDetails? {
    val client = billingClient ?: return null
    val product =
      QueryProductDetailsParams.Product.newBuilder()
        .setProductId(WALLETDECK_PRO_LIFETIME_PRODUCT_ID)
        .setProductType(BillingClient.ProductType.INAPP)
        .build()
    val params =
      QueryProductDetailsParams.newBuilder()
        .setProductList(listOf(product))
        .build()
    val result = client.queryProductDetails(params)
    if (result.billingResult.responseCode != BillingClient.BillingResponseCode.OK) {
      return null
    }
    val matched =
      result.productDetailsList
        ?.firstOrNull { it.productId == WALLETDECK_PRO_LIFETIME_PRODUCT_ID }
    if (matched != null) {
      lifetimeProductDetails = matched
      val localizedPrice = matched.oneTimePurchaseOfferDetails?.formattedPrice
      _uiState.update {
        it.copy(
          isReady = true,
          formattedPrice = localizedPrice ?: it.formattedPrice,
        )
      }
    }
    return matched
  }

  private suspend fun queryOwnedPurchasesInternal(userTriggeredRestore: Boolean) {
    val client = billingClient ?: return
    val params =
      QueryPurchasesParams.newBuilder()
        .setProductType(BillingClient.ProductType.INAPP)
        .build()
    val result = client.queryPurchasesAsync(params)
    if (result.billingResult.responseCode != BillingClient.BillingResponseCode.OK) {
      if (userTriggeredRestore) {
        _uiState.update {
          it.copy(statusMessage = readableBillingError(result.billingResult))
        }
      }
      return
    }
    val granted = handlePurchases(result.purchasesList, authoritativeEmptyRevokes = true)
    if (userTriggeredRestore && !granted) {
      _uiState.update {
        it.copy(statusMessage = "No prior WalletDeck Pro purchase found on this Google account.")
      }
    }
  }

  private suspend fun handlePurchases(
    purchases: List<Purchase>,
    authoritativeEmptyRevokes: Boolean,
  ): Boolean {
    val matching = purchases.filter { WALLETDECK_PRO_LIFETIME_PRODUCT_ID in it.products }
    val purchased = matching.firstOrNull { it.purchaseState == Purchase.PurchaseState.PURCHASED }
    if (purchased != null) {
      if (!purchased.isAcknowledged) {
        val ackParams =
          AcknowledgePurchaseParams.newBuilder()
            .setPurchaseToken(purchased.purchaseToken)
            .build()
        billingClient?.acknowledgePurchase(ackParams)
      }
      _uiState.update {
        it.copy(
          isPurchasing = false,
          isPurchasePending = false,
          statusMessage = null,
        )
      }
      onEntitlementChanged(true)
      return true
    }

    val pending = matching.firstOrNull { it.purchaseState == Purchase.PurchaseState.PENDING }
    if (pending != null) {
      _uiState.update {
        it.copy(
          isPurchasing = false,
          isPurchasePending = true,
          statusMessage = "Payment pending confirmation from Google Play.",
        )
      }
      return false
    }

    if (authoritativeEmptyRevokes) {
      _uiState.update { it.copy(isPurchasing = false, isPurchasePending = false) }
      onEntitlementChanged(false)
    } else {
      _uiState.update { it.copy(isPurchasing = false) }
    }
    return false
  }

  private fun readableBillingError(result: BillingResult): String =
    when (result.responseCode) {
      BillingClient.BillingResponseCode.SERVICE_UNAVAILABLE,
      BillingClient.BillingResponseCode.NETWORK_ERROR ->
        "Unable to reach Google Play. Check your internet connection."
      BillingClient.BillingResponseCode.BILLING_UNAVAILABLE ->
        "Google Play Billing is unavailable on this device."
      BillingClient.BillingResponseCode.ITEM_UNAVAILABLE ->
        "Lifetime Pass is not yet published on Google Play."
      else ->
        "Purchase could not be completed. Please try again."
    }
}
