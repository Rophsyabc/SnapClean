package com.Biyisam.snapclean.billing

import android.app.Activity
import android.content.Context
import android.util.Log
import com.revenuecat.purchases.*
import com.revenuecat.purchases.interfaces.PurchaseCallback
import com.revenuecat.purchases.interfaces.ReceiveCustomerInfoCallback
import com.revenuecat.purchases.interfaces.ReceiveOfferingsCallback
import com.revenuecat.purchases.interfaces.UpdatedCustomerInfoListener
import com.revenuecat.purchases.models.StoreTransaction
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import java.time.LocalDate

object BillingManager {
    private const val TAG = "SnapClean_Billing"
    private const val ENTITLEMENT_ID = "pro"
    private const val PREFS_NAME = "snapclean_prefs"
    private const val FREE_DAILY_LIMIT = 15

    private val _isPro = MutableStateFlow(false)
    val isPro: StateFlow<Boolean> = _isPro

    private val _packages = MutableStateFlow<List<Package>>(emptyList())
    val packages: StateFlow<List<Package>> = _packages

    private val _isLoadingOfferings = MutableStateFlow(false)
    val isLoadingOfferings: StateFlow<Boolean> = _isLoadingOfferings

    private val _offeringsError = MutableStateFlow<String?>(null)
    val offeringsError: StateFlow<String?> = _offeringsError

    private val _remainingFreeDeletes = MutableStateFlow(FREE_DAILY_LIMIT)
    val remainingFreeDeletes: StateFlow<Int> = _remainingFreeDeletes

    fun initialize(context: Context, apiKey: String) {
        val appContext = context.applicationContext
        syncRemainingFreeDeletes(appContext)

        try {
            if (!Purchases.isConfigured) {
                Purchases.configure(PurchasesConfiguration.Builder(appContext, apiKey).build())
            }

            // Listen for real-time subscription/lifetime updates
            Purchases.sharedInstance.updatedCustomerInfoListener = UpdatedCustomerInfoListener { info ->
                _isPro.value = info.entitlements[ENTITLEMENT_ID]?.isActive == true
                syncRemainingFreeDeletes(appContext)
            }

            refreshCustomerInfo(appContext)
            fetchOfferings()
        } catch (e: Exception) {
            Log.e(TAG, "RevenueCat initialization failed: ${e.message}", e)
            _offeringsError.value = e.message ?: "Billing initialization failed."
        }
    }

    fun refreshCustomerInfo(context: Context? = null) {
        if (!Purchases.isConfigured) return
        Purchases.sharedInstance.getCustomerInfo(object : ReceiveCustomerInfoCallback {
            override fun onReceived(customerInfo: CustomerInfo) {
                _isPro.value = customerInfo.entitlements[ENTITLEMENT_ID]?.isActive == true
                context?.let { syncRemainingFreeDeletes(it) }
            }

            override fun onError(error: PurchasesError) {
                Log.w(TAG, "Failed to refresh customer info: ${error.message}")
            }
        })
    }

    fun fetchOfferings(onComplete: ((Boolean) -> Unit)? = null) {
        if (!Purchases.isConfigured) {
            _isLoadingOfferings.value = false
            _offeringsError.value = "Billing SDK is not configured. Check your RevenueCat Google Play API key."
            onComplete?.invoke(false)
            return
        }

        _isLoadingOfferings.value = true
        _offeringsError.value = null

        Purchases.sharedInstance.getOfferings(object : ReceiveOfferingsCallback {
            override fun onReceived(offerings: Offerings) {
                val available = offerings.current?.availablePackages ?: emptyList()
                _packages.value = available
                _isLoadingOfferings.value = false
                if (available.isEmpty()) {
                    _offeringsError.value = "No active subscription packages returned. Verify your RevenueCat 'default' offering and Google Play products."
                    Log.w(TAG, "Offerings received but current.availablePackages is empty")
                    onComplete?.invoke(false)
                } else {
                    _offeringsError.value = null
                    Log.d(TAG, "Loaded ${available.size} subscription/product packages from RevenueCat")
                    onComplete?.invoke(true)
                }
            }

            override fun onError(error: PurchasesError) {
                _isLoadingOfferings.value = false
                _offeringsError.value = error.message
                Log.e(TAG, "Error fetching offerings: ${error.code} - ${error.message}")
                onComplete?.invoke(false)
            }
        })
    }

    fun purchasePackage(
        activity: Activity,
        pkg: Package,
        onSuccess: () -> Unit,
        onCancelled: () -> Unit = {},
        onError: (String) -> Unit
    ) {
        if (!Purchases.isConfigured) {
            onError("Billing is not configured yet.")
            return
        }

        Purchases.sharedInstance.purchase(
            PurchaseParams.Builder(activity, pkg).build(),
            object : PurchaseCallback {
                override fun onCompleted(storeTransaction: StoreTransaction, customerInfo: CustomerInfo) {
                    val active = customerInfo.entitlements[ENTITLEMENT_ID]?.isActive == true
                    if (active) {
                        _isPro.value = true
                        syncRemainingFreeDeletes(activity.applicationContext)
                        onSuccess()
                    } else {
                        onError("Purchase completed, but the '$ENTITLEMENT_ID' entitlement is not active yet. Tap 'Restore Purchases' in a moment.")
                    }
                }

                override fun onError(error: PurchasesError, userCancelled: Boolean) {
                    if (userCancelled) {
                        onCancelled()
                    } else {
                        onError(error.message)
                    }
                }
            }
        )
    }

    fun restorePurchases(context: Context? = null, onResult: (Boolean, String?) -> Unit) {
        if (!Purchases.isConfigured) {
            onResult(false, "Billing is not configured yet.")
            return
        }

        Purchases.sharedInstance.restorePurchases(object : ReceiveCustomerInfoCallback {
            override fun onReceived(customerInfo: CustomerInfo) {
                val active = customerInfo.entitlements[ENTITLEMENT_ID]?.isActive == true
                _isPro.value = active
                context?.let { syncRemainingFreeDeletes(it) }
                onResult(active, null)
            }

            override fun onError(error: PurchasesError) {
                onResult(false, error.message)
            }
        })
    }

    fun syncRemainingFreeDeletes(context: Context): Int {
        val remaining = getRemainingFreeDeletes(context)
        _remainingFreeDeletes.value = remaining
        return remaining
    }

    // Free Tier Quota Tracker (15 cleanups per day for non-Pro users)
    fun getRemainingFreeDeletes(context: Context): Int {
        if (_isPro.value) return Int.MAX_VALUE
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val today = LocalDate.now().toString()
        val savedDate = prefs.getString("quota_date", "")
        val usedToday = if (savedDate == today) prefs.getInt("deleted_count", 0) else 0
        return (FREE_DAILY_LIMIT - usedToday).coerceAtLeast(0)
    }

    fun recordFreeDeletes(context: Context, count: Int) {
        if (_isPro.value) return
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val today = LocalDate.now().toString()
        val savedDate = prefs.getString("quota_date", "")
        val current = if (savedDate == today) prefs.getInt("deleted_count", 0) else 0
        prefs.edit()
            .putString("quota_date", today)
            .putInt("deleted_count", current + count)
            .apply()
        syncRemainingFreeDeletes(context)
    }

    // Bonus Quota for watching Rewarded Ads (+25 free cleanups)
    fun grantBonusFreeDeletes(context: Context, bonusCount: Int = 25) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val today = LocalDate.now().toString()
        val savedDate = prefs.getString("quota_date", "")
        val currentUsed = if (savedDate == today) prefs.getInt("deleted_count", 0) else 0

        val updatedUsed = (currentUsed - bonusCount).coerceAtLeast(-bonusCount)
        prefs.edit()
            .putString("quota_date", today)
            .putInt("deleted_count", updatedUsed)
            .apply()
        syncRemainingFreeDeletes(context)
    }
}
