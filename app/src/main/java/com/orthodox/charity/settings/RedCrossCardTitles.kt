package com.orthodox.charity.settings

import android.content.Context
import com.orthodox.charity.R

internal fun defaultRedCrossTitleResource(id: String): Int? = when (id) {
    RedCrossCard.CUSTOM_ID -> R.string.custom_title_red_cross
    "orphanage" -> R.string.children_title_red_cross
    "temple" -> R.string.families_title_red_cross
    else -> null
}

internal fun RedCrossCard.displayTitle(context: Context): String =
    if (usesDefaultTitle) defaultRedCrossTitleResource(id)?.let { context.getString(it) } ?: title
    else title
