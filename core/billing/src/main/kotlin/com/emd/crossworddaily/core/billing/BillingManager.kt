package com.emd.crossworddaily.core.billing

import android.app.Activity
import android.content.Context
import android.util.Log
import com.android.billingclient.api.AcknowledgePurchaseParams
import com.android.billingclient.api.BillingClient
import com.android.billingclient.api.BillingClient.BillingResponseCode
import com.android.billingclient.api.BillingClientStateListener
import com.android.billingclient.api.BillingFlowParams
import com.android.billingclient.api.BillingResult
import com.android.billingclient.api.PendingPurchasesParams
import com.android.billingclient.api.ProductDetails
import com.android.billingclient.api.Purchase
import com.android.billingclient.api.QueryProductDetailsParams
import com.android.billingclient.api.QueryPurchasesParams
import com.android.billingclient.api.acknowledgePurchase
import com.android.billingclient.api.queryProductDetails
import com.android.billingclient.api.queryPurchasesAsync
import com.emd.crossworddaily.core.data.PremiumRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.resume
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * The Premium purchase. Google Play is the source of truth: on every launch (and on
 * "Restore") we ask Play which purchases the player owns and update [PremiumRepository],
 * which the rest of the app reads. That also handles refunds and purchases made on
 * another device with the same Google account.
 *
 * Purchases must be acknowledged within 3 days or Google refunds them automatically;
 * that happens in [handle].
 */
@Singleton
class BillingManager @Inject constructor(
    @ApplicationContext context: Context,
    private val premium: PremiumRepository,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val connectMutex = Mutex()

    private val _price = MutableStateFlow<String?>(null)
    /** Localised price, e.g. "£2.99", once Play has answered. Null = can't buy right now. */
    val price: StateFlow<String?> = _price.asStateFlow()

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 4)
    /** Short messages for the player (thank you, pending, errors). */
    val messages: SharedFlow<String> = _messages

    private var details: ProductDetails? = null

    private val client: BillingClient = BillingClient.newBuilder(context)
        .setListener { result, purchases -> onPurchasesUpdated(result, purchases) }
        .enablePendingPurchases(PendingPurchasesParams.newBuilder().enableOneTimeProducts().build())
        .enableAutoServiceReconnection()
        .build()

    /** Call on launch: loads the price and refreshes ownership. */
    fun refresh() {
        scope.launch {
            if (!connect()) return@launch
            loadProductDetails()
            syncOwnedPurchases(userInitiated = false)
        }
    }

    fun restore() {
        scope.launch {
            if (!connect()) {
                _messages.tryEmit("Couldn't reach Google Play. Please try again later.")
                return@launch
            }
            syncOwnedPurchases(userInitiated = true)
        }
    }

    fun buy(activity: Activity) {
        val product = details ?: run {
            _messages.tryEmit("The purchase isn't available right now. Please try again later.")
            refresh()
            return
        }
        val params = BillingFlowParams.newBuilder()
            .setProductDetailsParamsList(
                listOf(BillingFlowParams.ProductDetailsParams.newBuilder().setProductDetails(product).build()),
            )
            .build()
        client.launchBillingFlow(activity, params)
    }

    private suspend fun connect(): Boolean = connectMutex.withLock {
        if (client.isReady) return true
        suspendCancellableCoroutine { cont ->
            client.startConnection(object : BillingClientStateListener {
                override fun onBillingSetupFinished(result: BillingResult) {
                    if (cont.isActive) cont.resume(result.responseCode == BillingResponseCode.OK)
                }

                override fun onBillingServiceDisconnected() {
                    if (cont.isActive) cont.resume(false)
                }
            })
        }
    }

    private suspend fun loadProductDetails() {
        val params = QueryProductDetailsParams.newBuilder()
            .setProductList(
                listOf(
                    QueryProductDetailsParams.Product.newBuilder()
                        .setProductId(PRODUCT_ID)
                        .setProductType(BillingClient.ProductType.INAPP)
                        .build(),
                ),
            )
            .build()
        val result = client.queryProductDetails(params)
        details = result.productDetailsList?.firstOrNull { it.productId == PRODUCT_ID }
        _price.value = details?.oneTimePurchaseOfferDetails?.formattedPrice
        if (details == null) Log.i(TAG, "Product $PRODUCT_ID not found: ${result.billingResult.debugMessage}")
    }

    private suspend fun syncOwnedPurchases(userInitiated: Boolean) {
        val result = client.queryPurchasesAsync(
            QueryPurchasesParams.newBuilder().setProductType(BillingClient.ProductType.INAPP).build(),
        )
        if (result.billingResult.responseCode != BillingResponseCode.OK) return // keep the cached answer
        val owned = result.purchasesList.filter { PRODUCT_ID in it.products }
        owned.forEach { handle(it) }
        val isPremium = PremiumRules.isPremium(owned.map { it.purchaseState })
        premium.setPremium(isPremium)
        if (userInitiated) {
            _messages.tryEmit(if (isPremium) "Premium restored. Thank you!" else "No previous purchase found for this Google account.")
        }
    }

    private fun onPurchasesUpdated(result: BillingResult, purchases: List<Purchase>?) {
        when (result.responseCode) {
            BillingResponseCode.OK -> scope.launch {
                purchases.orEmpty().filter { PRODUCT_ID in it.products }.forEach { handle(it, announce = true) }
            }
            BillingResponseCode.ITEM_ALREADY_OWNED -> restore()
            BillingResponseCode.USER_CANCELED -> Unit
            else -> _messages.tryEmit("The purchase didn't go through (${result.debugMessage.ifBlank { "code ${result.responseCode}" }}).")
        }
    }

    private suspend fun handle(purchase: Purchase, announce: Boolean = false) {
        when (purchase.purchaseState) {
            Purchase.PurchaseState.PURCHASED -> {
                if (!purchase.isAcknowledged) {
                    val ack = client.acknowledgePurchase(
                        AcknowledgePurchaseParams.newBuilder().setPurchaseToken(purchase.purchaseToken).build(),
                    )
                    if (ack.responseCode != BillingResponseCode.OK) Log.w(TAG, "Acknowledge failed: ${ack.debugMessage}")
                }
                premium.setPremium(true)
                if (announce) _messages.tryEmit("Thank you! Ads are gone and hints are unlimited.")
            }
            Purchase.PurchaseState.PENDING ->
                if (announce) _messages.tryEmit("Your purchase is pending. Premium unlocks as soon as it completes.")
            else -> Unit
        }
    }

    companion object {
        /** Must match the in-app product created in Play Console (Monetize › Products › In-app products). */
        const val PRODUCT_ID = "remove_ads"
        private const val TAG = "BillingManager"
    }
}

/** Pure rules, unit-tested. */
object PremiumRules {
    /** Premium only for a completed purchase; pending (e.g. cash payment) doesn't count yet. */
    fun isPremium(purchaseStates: List<Int>): Boolean = purchaseStates.any { it == Purchase.PurchaseState.PURCHASED }
}
