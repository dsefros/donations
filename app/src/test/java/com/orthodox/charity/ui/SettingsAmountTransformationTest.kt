package com.orthodox.charity.ui

import androidx.compose.ui.text.AnnotatedString
import org.junit.Assert.assertEquals
import org.junit.Test

class SettingsAmountTransformationTest {
    @Test fun currencyDisplayKeepsCursorBeforeSuffix() {
        val result = SettingsAmountTransformation.filter(AnnotatedString("10000"))

        assertEquals("10 000 ֏", result.text.text)
        assertEquals(6, result.offsetMapping.originalToTransformed(5))
        assertEquals(5, result.offsetMapping.transformedToOriginal(8))
    }
}
