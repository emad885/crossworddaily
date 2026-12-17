package com.emd.crossworddaily.core.billing

import com.android.billingclient.api.Purchase.PurchaseState
import com.google.common.truth.Truth.assertThat
import org.junit.Test

class PremiumRulesTest {
    @Test
    fun `only completed purchases unlock premium`() {
        assertThat(PremiumRules.isPremium(emptyList())).isFalse()
        assertThat(PremiumRules.isPremium(listOf(PurchaseState.PENDING))).isFalse()
        assertThat(PremiumRules.isPremium(listOf(PurchaseState.PENDING, PurchaseState.PURCHASED))).isTrue()
    }
}
