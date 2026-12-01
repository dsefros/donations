package com.orthodox.charity.settings

import android.content.Context
import android.content.res.Configuration
import com.orthodox.charity.R
import java.util.Locale
import org.json.JSONArray
import org.json.JSONObject

class AppSettingsStorage(
    private val context: Context,
    private val defaultAmount: String = "2000",
    preferenceName: String = PREFS_NAME
) {
    private val prefs = context.getSharedPreferences(preferenceName, Context.MODE_PRIVATE)
    private val redCross = preferenceName == "donation_settings_red_cross"
    private val titleResources by lazy {
        listOf("ru", "hy").map { language ->
            context.createConfigurationContext(Configuration(context.resources.configuration).apply {
                setLocale(Locale(language))
            }).resources
        }
    }

    fun load(): DonationSettings {
        val settings = DonationSettings(
            customDefaultAmount = sanitizeAmount(prefs.getString(KEY_CUSTOM_DEFAULT_AMOUNT, defaultAmount), defaultAmount),
            templeAmount = sanitizeAmount(prefs.getString(KEY_TEMPLE_AMOUNT,
                if (redCross) "15000" else "500"), if (redCross) "15000" else "500"),
            orphanageAmount = sanitizeAmount(prefs.getString(KEY_ORPHANAGE_AMOUNT,
                if (redCross) "5000" else "1000"), if (redCross) "5000" else "1000"),
            customAmountEnabled = prefs.getBoolean(KEY_CUSTOM_AMOUNT_ENABLED, true),
            templeAmountEnabled = prefs.getBoolean(KEY_TEMPLE_AMOUNT_ENABLED, true),
            orphanageAmountEnabled = prefs.getBoolean(KEY_ORPHANAGE_AMOUNT_ENABLED, true),
            carouselEnabled = prefs.getBoolean(KEY_CAROUSEL_ENABLED, !redCross && DEFAULT_CAROUSEL_ENABLED)
        )
        if (!redCross) {
            val feePercent = prefs.getInt(KEY_DONATION_FEE_PERCENT, DEFAULT_DONATION_FEE_PERCENT)
            return settings.copy(donationFeePercent = feePercent.takeIf { it in DONATION_FEE_PERCENT_RANGE }
                ?: DEFAULT_DONATION_FEE_PERCENT)
        }
        val legacyCards = buildList {
            if (settings.customAmountEnabled) add(RedCrossCard(RedCrossCard.CUSTOM_ID,
                context.getString(R.string.custom_title_red_cross), settings.customDefaultAmount,
                usesDefaultTitle = true))
            if (settings.orphanageAmountEnabled) add(RedCrossCard("orphanage",
                context.getString(R.string.children_title_red_cross), settings.orphanageAmount,
                usesDefaultTitle = true))
            if (settings.templeAmountEnabled) add(RedCrossCard("temple",
                context.getString(R.string.families_title_red_cross), settings.templeAmount,
                usesDefaultTitle = true))
        }
        val cards = prefs.getString(KEY_RED_CROSS_CARDS, null)?.let(::decodeCards) ?: legacyCards
        return settings.copy(redCrossCards = cards,
            customDefaultAmount = cards.firstOrNull { it.isCustomAmount }?.amount
                ?: settings.customDefaultAmount)
    }

    fun save(settings: DonationSettings) {
        val editor = prefs.edit()
            .putString(KEY_CUSTOM_DEFAULT_AMOUNT, sanitizeAmount(settings.customDefaultAmount, defaultAmount))
            .putString(KEY_TEMPLE_AMOUNT, sanitizeAmount(settings.templeAmount,
                if (redCross) "15000" else "500"))
            .putString(KEY_ORPHANAGE_AMOUNT, sanitizeAmount(settings.orphanageAmount,
                if (redCross) "5000" else "1000"))
            .putBoolean(KEY_CUSTOM_AMOUNT_ENABLED, settings.customAmountEnabled)
            .putBoolean(KEY_TEMPLE_AMOUNT_ENABLED, settings.templeAmountEnabled)
            .putBoolean(KEY_ORPHANAGE_AMOUNT_ENABLED, settings.orphanageAmountEnabled)
        if (!redCross) {
            editor.putBoolean(KEY_CAROUSEL_ENABLED, settings.carouselEnabled)
                .putInt(KEY_DONATION_FEE_PERCENT, settings.donationFeePercent)
        }
        if (redCross) {
            val cards = JSONArray()
            settings.redCrossCards.forEach { card ->
                cards.put(JSONObject().put("id", card.id).put("title", card.title)
                    .put("amount", card.amount).put("uses_default_title", card.usesDefaultTitle))
            }
            editor.putString(KEY_RED_CROSS_CARDS, cards.toString())
        }
        editor.apply()
    }

    private fun decodeCards(raw: String): List<RedCrossCard>? = runCatching {
        val array = JSONArray(raw)
        val cards = (0 until array.length()).map { index ->
            val item = array.getJSONObject(index)
            val id = item.getString("id")
            val title = item.getString("title")
            val usesDefaultTitle = if (item.has("uses_default_title")) {
                item.getBoolean("uses_default_title")
            } else defaultRedCrossTitleResource(id)?.let { resource ->
                titleResources.any { it.getString(resource) == title }
            } ?: false
            RedCrossCard(id, title, item.getString("amount"), usesDefaultTitle)
        }
        cards.takeIf { it.isNotEmpty() && it.map(RedCrossCard::id).distinct().size == it.size &&
            it.all { card -> card.id.isNotBlank() && card.title.isNotBlank() &&
                card.amount.toLongOrNull()?.let { it > 0 } == true } }
    }.getOrNull()

    private fun sanitizeAmount(raw: String?, fallback: String): String {
        val digits = raw.orEmpty().filter { it.isDigit() }
        val normalized = digits.trimStart('0')
        return normalized.takeIf { it.isNotBlank() && it != "0" } ?: fallback
    }

    companion object {
        private const val PREFS_NAME = "donation_settings"
        private const val KEY_CUSTOM_DEFAULT_AMOUNT = "custom_default_amount"
        private const val KEY_TEMPLE_AMOUNT = "temple_amount"
        private const val KEY_ORPHANAGE_AMOUNT = "orphanage_amount"
        private const val KEY_CUSTOM_AMOUNT_ENABLED = "custom_amount_enabled"
        private const val KEY_TEMPLE_AMOUNT_ENABLED = "temple_amount_enabled"
        private const val KEY_ORPHANAGE_AMOUNT_ENABLED = "orphanage_amount_enabled"
        private const val KEY_RED_CROSS_CARDS = "red_cross_cards"
        private const val KEY_CAROUSEL_ENABLED = "carousel_enabled"
        private const val KEY_DONATION_FEE_PERCENT = "donation_fee_percent"
    }
}
