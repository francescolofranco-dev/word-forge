package com.wordforge.billing

import com.android.billingclient.api.BillingClient.BillingResponseCode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TipJarStateTest {

    @Test
    fun catalogHasExpectedProductIdsInOrder() {
        assertEquals(
            listOf(
                TipJarCatalog.PRODUCT_SMALL,
                TipJarCatalog.PRODUCT_MEDIUM,
                TipJarCatalog.PRODUCT_LARGE,
            ),
            TipJarCatalog.productIds,
        )
    }

    @Test
    fun mapTipOptionsSortsByCatalogOrderAndSkipsInvalidEntries() {
        val raw = listOf(
            RawTipProduct("unknown_sku", "$9.99"),
            RawTipProduct(TipJarCatalog.PRODUCT_LARGE, "$9.99"),
            RawTipProduct(TipJarCatalog.PRODUCT_SMALL, "$1.99"),
            RawTipProduct(TipJarCatalog.PRODUCT_MEDIUM, " "),
        )

        val options = mapTipOptions(raw)

        assertEquals(2, options.size)
        assertEquals(TipJarCatalog.PRODUCT_SMALL, options[0].productId)
        assertEquals("Espresso", options[0].title)
        assertEquals("$1.99", options[0].formattedPrice)
        assertEquals(TipJarCatalog.PRODUCT_LARGE, options[1].productId)
        assertEquals("Coffee & pastry", options[1].title)
        assertEquals("$9.99", options[1].formattedPrice)
    }

    @Test
    fun mapTipOptionsSkipsNullPrice() {
        val options = mapTipOptions(listOf(RawTipProduct(TipJarCatalog.PRODUCT_MEDIUM, null)))
        assertTrue(options.isEmpty())
    }

    @Test
    fun billingErrorMessageReturnsNullForOkAndUserCanceled() {
        assertNull(billingErrorMessage(BillingResponseCode.OK))
        assertNull(billingErrorMessage(BillingResponseCode.USER_CANCELED))
    }

    @Test
    fun billingErrorMessageReturnsUserFriendlyMessagesForErrors() {
        listOf(
            BillingResponseCode.BILLING_UNAVAILABLE,
            BillingResponseCode.SERVICE_UNAVAILABLE,
            BillingResponseCode.NETWORK_ERROR,
            BillingResponseCode.ITEM_UNAVAILABLE,
            BillingResponseCode.ERROR,
        ).forEach { code ->
            val msg = billingErrorMessage(code)
            assertNotNull("Expected message for code $code", msg)
            assertTrue("Expected non-blank message for code $code", msg!!.isNotBlank())
        }
    }
}
