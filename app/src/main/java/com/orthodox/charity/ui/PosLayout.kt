package com.orthodox.charity.ui

/** Layout decisions use available logical dimensions, independent of terminal model. */
internal data class PosLayout(val widthDp: Float, val heightDp: Float) {
    val compact: Boolean get() = heightDp <= 480f || widthDp <= 320f
    val tall: Boolean get() = heightDp >= 600f && heightDp / widthDp.coerceAtLeast(1f) >= 1.65f
    val headerOffsetPx: Int get() = if (tall) 50 else 0
    val horizontalMargin: Int get() = if (compact) 16 else 32
    val buttonFont: Int get() = if (compact) 24 else 20
    val buttonHeight: Int get() = if (compact) 80 else 108
}
