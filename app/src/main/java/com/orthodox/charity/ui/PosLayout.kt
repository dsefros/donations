package com.orthodox.charity.ui

/** Layout decisions use available logical dimensions, independent of terminal model. */
internal data class PosLayout(val widthDp: Float, val heightDp: Float) {
    val compact: Boolean get() = heightDp <= 480f || widthDp <= 320f
    val tall: Boolean get() = heightDp >= 600f && heightDp / widthDp.coerceAtLeast(1f) >= 1.65f
    val headerOffsetPx: Int get() = if (tall) 50 else 0
    val horizontalMargin: Int get() = if (compact) 16 else 32
    val headerFont: Int get() = if (compact) 16 else 20
    val cardTitleFont: Int get() = if (compact) 20 else 24
    val cardDescriptionFont: Int get() = if (compact) 16 else 20
    val amountFont: Int get() = if (compact) 34 else 40
    val buttonFont: Int get() = if (compact) 18 else 20
    val buttonHeight: Int get() = if (compact) 56 else 108
    val footerFont: Int get() = if (compact) 12 else 16
}
