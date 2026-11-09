package com.orthodox.charity.settings

data class DonationSettings(
    val customDefaultAmount: String = "2000",
    val templeAmount: String = "500",
    val orphanageAmount: String = "1000",
    val customAmountEnabled: Boolean = true,
    val templeAmountEnabled: Boolean = true,
    val orphanageAmountEnabled: Boolean = true,
    val redCrossCards: List<RedCrossCard> = emptyList(),
    val carouselEnabled: Boolean = false
)

data class RedCrossCard(
    val id: String,
    val title: String,
    val amount: String,
    val usesDefaultTitle: Boolean = false
) {
    val isCustomAmount: Boolean get() = id == CUSTOM_ID

    companion object {
        const val CUSTOM_ID = "custom"
    }
}

fun moveRedCrossCard(cards: List<RedCrossCard>, from: Int, to: Int): List<RedCrossCard> {
    if (from !in cards.indices || to !in cards.indices || from == to) return cards
    return cards.toMutableList().apply { add(to, removeAt(from)) }
}
