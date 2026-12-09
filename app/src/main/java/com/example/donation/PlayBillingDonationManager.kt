package com.example.donation

import android.app.Activity
import android.content.Context
import android.util.Log
import com.android.billingclient.api.BillingClient
import com.android.billingclient.api.BillingClientStateListener
import com.android.billingclient.api.BillingFlowParams
import com.android.billingclient.api.BillingResult
import com.android.billingclient.api.ConsumeParams
import com.android.billingclient.api.PendingPurchasesParams
import com.android.billingclient.api.ProductDetails
import com.android.billingclient.api.Purchase
import com.android.billingclient.api.PurchasesUpdatedListener
import com.android.billingclient.api.QueryProductDetailsParams
import com.android.billingclient.api.QueryPurchasesParams
import java.lang.ref.WeakReference
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

private const val TAG = "PlayBillingDonation"

sealed interface PlayBillingUiState {
    data object Idle : PlayBillingUiState
    data object Connecting : PlayBillingUiState
    data object LaunchingFlow : PlayBillingUiState
    data class Success(val message: String) : PlayBillingUiState
    data class UnavailableOrInfo(val message: String) : PlayBillingUiState
}

/**
 * Google Play Billing Library 8.0.0 one-time tip manager.
 * Guarantees a live foreground Activity session (passed directly from MainActivity or unwrapped via
 * [Context.findActivity]) before calling [BillingClient.launchBillingFlow], eliminating the
 * "Billing Activity requires an Activity session" error inside Compose ModalBottomSheet windows.
 */
class PlayBillingDonationManager(
    context: Context,
    private val onVerifiedDonation: () -> Unit
) {
    private val appContext = context.applicationContext

    private val _state = MutableStateFlow<PlayBillingUiState>(PlayBillingUiState.Idle)
    val state: StateFlow<PlayBillingUiState> = _state.asStateFlow()

    private val _localizedPrices = MutableStateFlow<Map<String, String>>(emptyMap())
    val localizedPrices: StateFlow<Map<String, String>> = _localizedPrices.asStateFlow()

    @Volatile
    private var cachedProducts: Map<String, ProductDetails> = emptyMap()

    @Volatile
    private var isConnecting: Boolean = false

    private val pendingConnectionActions = mutableListOf<(Boolean, BillingResult?) -> Unit>()

    private val purchasesUpdatedListener = PurchasesUpdatedListener { billingResult, purchases ->
        when (billingResult.responseCode) {
            BillingClient.BillingResponseCode.OK -> {
                if (purchases.isNullOrEmpty()) {
                    _state.value = PlayBillingUiState.Idle
                } else {
                    purchases.forEach { handlePurchase(it) }
                }
            }
            BillingClient.BillingResponseCode.USER_CANCELED -> {
                _state.value = PlayBillingUiState.UnavailableOrInfo(
                    "Google Play tip cancelled. Thank you for using Menu Lens!"
                )
            }
            BillingClient.BillingResponseCode.ITEM_ALREADY_OWNED -> {
                queryAndConsumeExistingPurchases()
            }
            else -> {
                _state.value = PlayBillingUiState.UnavailableOrInfo(
                    "Google Play Billing unavailable (${billingResult.debugMessage.ifBlank { "code ${billingResult.responseCode}" }}). You can support instantly via PayPal QR or Ko-fi."
                )
            }
        }
    }

    private val billingClient: BillingClient = BillingClient.newBuilder(appContext)
        .setListener(purchasesUpdatedListener)
        .enablePendingPurchases(
            PendingPurchasesParams.newBuilder()
                .enableOneTimeProducts()
                .build()
        )
        .enableAutoServiceReconnection()
        .build()

    fun resetNotice() {
        _state.value = PlayBillingUiState.Idle
    }

    /**
     * Pre-warms BillingClient connection, restores any unconsumed purchases,
     * and fetches localized Play Store pricing so checkout launches synchronously on tap.
     */
    fun warmUp() {
        ensureConnected { connected, _ ->
            if (connected) {
                queryAndConsumeExistingPurchases()
                prefetchAllTierProductDetails()
            }
        }
    }

    /**
     * Launches Google Play Billing using a verified foreground [Activity] reference.
     * Prefer passing the host [MainActivity] directly; falls back to [Context.findActivity].
     */
    fun launchDonation(
        hostActivity: Activity?,
        fallbackContext: Context,
        tier: DonationTier
    ) {
        val resolvedActivity = hostActivity?.takeIf { !it.isFinishing && !it.isDestroyed }
            ?: fallbackContext.findActivity()?.takeIf { !it.isFinishing && !it.isDestroyed }

        if (resolvedActivity == null) {
            Log.e(TAG, "Cannot launch Play Billing: no live Activity window available")
            _state.value = PlayBillingUiState.UnavailableOrInfo(
                "Google Play checkout needs an active app window. Please reopen the support menu or use PayPal QR / Ko-fi below."
            )
            return
        }

        val activityRef = WeakReference(resolvedActivity)
        _state.value = PlayBillingUiState.Connecting

        ensureConnected { connected, setupResult ->
            if (!connected) {
                val detail = setupResult?.let {
                    it.debugMessage.ifBlank { "code ${it.responseCode}" }
                } ?: "store unavailable"
                _state.value = PlayBillingUiState.UnavailableOrInfo(
                    "Google Play Billing isn't active on this device ($detail). PayPal QR & Ko-fi work right away!"
                )
                return@ensureConnected
            }

            val cachedDetails = cachedProducts[tier.playProductId]
            if (cachedDetails != null) {
                launchBillingFlowOnUiThread(activityRef, cachedDetails)
                return@ensureConnected
            }

            val productList = listOf(
                QueryProductDetailsParams.Product.newBuilder()
                    .setProductId(tier.playProductId)
                    .setProductType(BillingClient.ProductType.INAPP)
                    .build()
            )
            val params = QueryProductDetailsParams.newBuilder()
                .setProductList(productList)
                .build()

            billingClient.queryProductDetailsAsync(params) { queryResult, resultContainer ->
                if (queryResult.responseCode != BillingClient.BillingResponseCode.OK) {
                    _state.value = PlayBillingUiState.UnavailableOrInfo(
                        "Google Play Store isn't active on this device (${queryResult.debugMessage.ifBlank { "code ${queryResult.responseCode}" }}). PayPal QR & Ko-fi work right away!"
                    )
                    return@queryProductDetailsAsync
                }

                val productDetails = resultContainer.productDetailsList.firstOrNull()
                if (productDetails == null) {
                    _state.value = PlayBillingUiState.UnavailableOrInfo(
                        "In-app tip '${tier.playProductId}' requires a Google Play Store install. You can support immediately via PayPal QR or Ko-fi!"
                    )
                    return@queryProductDetailsAsync
                }

                cachedProducts = cachedProducts + (productDetails.productId to productDetails)
                launchBillingFlowOnUiThread(activityRef, productDetails)
            }
        }
    }

    private fun launchBillingFlowOnUiThread(
        activityRef: WeakReference<Activity>,
        productDetails: ProductDetails
    ) {
        val activity = activityRef.get()
        if (activity == null || activity.isFinishing || activity.isDestroyed) {
            _state.value = PlayBillingUiState.UnavailableOrInfo(
                "Window closed before Google Play checkout opened. Please try again."
            )
            return
        }

        val productDetailsParams = BillingFlowParams.ProductDetailsParams.newBuilder()
            .setProductDetails(productDetails)
            .build()
        val flowParams = BillingFlowParams.newBuilder()
            .setProductDetailsParamsList(listOf(productDetailsParams))
            .build()

        activity.runOnUiThread {
            val liveActivity = activityRef.get()
            if (liveActivity == null || liveActivity.isFinishing || liveActivity.isDestroyed) {
                _state.value = PlayBillingUiState.UnavailableOrInfo(
                    "Window closed before Google Play checkout opened. Please try again."
                )
                return@runOnUiThread
            }
            if (!billingClient.isReady) {
                _state.value = PlayBillingUiState.UnavailableOrInfo(
                    "Google Play connection interrupted. Please tap again or use PayPal QR / Ko-fi."
                )
                return@runOnUiThread
            }
            _state.value = PlayBillingUiState.LaunchingFlow
            val launchResult = billingClient.launchBillingFlow(liveActivity, flowParams)
            if (launchResult.responseCode != BillingClient.BillingResponseCode.OK) {
                val msg = launchResult.debugMessage.ifBlank { "code ${launchResult.responseCode}" }
                _state.value = PlayBillingUiState.UnavailableOrInfo(
                    "Unable to open Google Play checkout ($msg). Try PayPal QR or Ko-fi!"
                )
            }
        }
    }

    private fun ensureConnected(onReady: (Boolean, BillingResult?) -> Unit) {
        if (billingClient.isReady) {
            onReady(true, null)
            return
        }
        synchronized(pendingConnectionActions) {
            pendingConnectionActions.add(onReady)
            if (isConnecting) return
            isConnecting = true
        }
        try {
            billingClient.startConnection(object : BillingClientStateListener {
                override fun onBillingSetupFinished(billingResult: BillingResult) {
                    val ok = billingResult.responseCode == BillingClient.BillingResponseCode.OK
                    val callbacks = synchronized(pendingConnectionActions) {
                        isConnecting = false
                        val copy = pendingConnectionActions.toList()
                        pendingConnectionActions.clear()
                        copy
                    }
                    callbacks.forEach { it(ok, billingResult) }
                }

                override fun onBillingServiceDisconnected() {
                    synchronized(pendingConnectionActions) {
                        isConnecting = false
                    }
                }
            })
        } catch (e: Exception) {
            Log.e(TAG, "BillingClient.startConnection failed", e)
            val callbacks = synchronized(pendingConnectionActions) {
                isConnecting = false
                val copy = pendingConnectionActions.toList()
                pendingConnectionActions.clear()
                copy
            }
            callbacks.forEach { it(false, null) }
        }
    }

    private fun prefetchAllTierProductDetails() {
        val uniqueIds = listOf(
            DonationTier.COFFEE_3.playProductId,
            DonationTier.MEAL_5.playProductId,
            DonationTier.PATRON_10.playProductId
        ).distinct()
        val products = uniqueIds.map { id ->
            QueryProductDetailsParams.Product.newBuilder()
                .setProductId(id)
                .setProductType(BillingClient.ProductType.INAPP)
                .build()
        }
        val params = QueryProductDetailsParams.newBuilder()
            .setProductList(products)
            .build()
        billingClient.queryProductDetailsAsync(params) { queryResult, container ->
            if (queryResult.responseCode != BillingClient.BillingResponseCode.OK) return@queryProductDetailsAsync
            val detailsMap = container.productDetailsList.associateBy { it.productId }
            if (detailsMap.isNotEmpty()) {
                cachedProducts = cachedProducts + detailsMap
                val prices = detailsMap.mapNotNull { (id, details) ->
                    details.oneTimePurchaseOfferDetails?.formattedPrice?.let { id to it }
                }.toMap()
                if (prices.isNotEmpty()) {
                    _localizedPrices.value = prices
                }
            }
        }
    }

    private fun queryAndConsumeExistingPurchases() {
        val params = QueryPurchasesParams.newBuilder()
            .setProductType(BillingClient.ProductType.INAPP)
            .build()
        billingClient.queryPurchasesAsync(params) { billingResult, purchases ->
            if (billingResult.responseCode == BillingClient.BillingResponseCode.OK) {
                purchases.forEach { handlePurchase(it) }
            }
        }
    }

    private fun handlePurchase(purchase: Purchase) {
        if (purchase.purchaseState == Purchase.PurchaseState.PURCHASED) {
            val consumeParams = ConsumeParams.newBuilder()
                .setPurchaseToken(purchase.purchaseToken)
                .build()
            billingClient.consumeAsync(consumeParams) { result, _ ->
                if (result.responseCode == BillingClient.BillingResponseCode.OK) {
                    onVerifiedDonation()
                    _state.value = PlayBillingUiState.Success(
                        "Thank you! Your Active Supporter badge is now unlocked and prompts are silenced."
                    )
                } else {
                    _state.value = PlayBillingUiState.UnavailableOrInfo(
                        "Purchase received, finishing confirmation (${result.debugMessage})."
                    )
                }
            }
        } else if (purchase.purchaseState == Purchase.PurchaseState.PENDING) {
            _state.value = PlayBillingUiState.UnavailableOrInfo(
                "Your Google Play tip is pending confirmation."
            )
        }
    }

    fun destroy() {
        if (billingClient.isReady) {
            billingClient.endConnection()
        }
    }
}
