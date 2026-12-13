package com.wordforge.billing

data class TipTierSpec(
    val productId: String,
    val title: String,
    val subtitle: String,
    val sortOrder: Int,
)

object TipJarCatalog {
    const val PRODUCT_SMALL = "tip_coffee_small"
    const val PRODUCT_MEDIUM = "tip_coffee_medium"
    const val PRODUCT_LARGE = "tip_coffee_large"

    val tiers: List<TipTierSpec> = listOf(
        TipTierSpec(
            productId = PRODUCT_SMALL,
            title = "Espresso",
            subtitle = "A quick pick-me-up",
            sortOrder = 0,
        ),
        TipTierSpec(
            productId = PRODUCT_MEDIUM,
            title = "Coffee",
            subtitle = "Fuel a coding session",
            sortOrder = 1,
        ),
        TipTierSpec(
            productId = PRODUCT_LARGE,
            title = "Coffee & pastry",
            subtitle = "Extra generous support",
            sortOrder = 2,
        ),
    )

    val productIds: List<String> = tiers.map { it.productId }

    private val tiersById: Map<String, TipTierSpec> = tiers.associateBy { it.productId }

    fun specFor(productId: String): TipTierSpec? = tiersById[productId]
}
