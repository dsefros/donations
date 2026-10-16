package com.orthodox.charity.payment

import android.content.SharedPreferences
import java.math.BigDecimal
import org.junit.Assert.*
import org.junit.Test

class PaymentRecoveryStoreTest {
    @Test fun pendingOperationSurvivesStoreRecreationUntilExplicitlyCleared() {
        val prefs = MemoryPreferences()
        val original = PaymentRecoveryStore(prefs)
        assertNull(original.pending())
        assertTrue(original.begin(BigDecimal("10000")))

        val restored = PaymentRecoveryStore(prefs)
        assertEquals("10000", restored.pending()?.amount)
        assertTrue(restored.pending()!!.startedAt > 0L)
        assertTrue(restored.clear())
        assertNull(PaymentRecoveryStore(prefs).pending())
    }

    @Test fun failedClearRestoresTheLockInMemoryAsWell() {
        val prefs = MemoryPreferences()
        val store = PaymentRecoveryStore(prefs)
        assertTrue(store.begin(BigDecimal("5000")))
        val original = store.pending()
        prefs.commitSucceeds = false

        assertFalse(store.clear())
        assertEquals(original, PaymentRecoveryStore(prefs).pending())

        prefs.commitSucceeds = true
        assertTrue(store.clear())
        assertNull(store.pending())
    }

    @Test fun failedBeginReportsFailureBeforePaymentCanBeLaunched() {
        val prefs = MemoryPreferences().apply { commitSucceeds = false }
        assertFalse(PaymentRecoveryStore(prefs).begin(BigDecimal("10000")))
    }

    /** commit() applies memory edits even when the disk write fails, just like Android. */
    private class MemoryPreferences : SharedPreferences {
        private val values = mutableMapOf<String?, Any?>()
        var commitSucceeds = true
        override fun getBoolean(key: String?, defValue: Boolean) = values[key] as? Boolean ?: defValue
        override fun getString(key: String?, defValue: String?) = values[key] as? String ?: defValue
        override fun getLong(key: String?, defValue: Long) = values[key] as? Long ?: defValue
        override fun edit(): SharedPreferences.Editor = object : SharedPreferences.Editor {
            private val edits = values.toMutableMap()
            override fun putBoolean(key: String?, value: Boolean) = apply { edits[key] = value }
            override fun putString(key: String?, value: String?) = apply { edits[key] = value }
            override fun putLong(key: String?, value: Long) = apply { edits[key] = value }
            override fun remove(key: String?) = apply { edits.remove(key) }
            override fun clear() = apply { edits.clear() }
            override fun commit(): Boolean {
                values.clear()
                values.putAll(edits)
                return commitSucceeds
            }
            override fun apply() { commit() }
            override fun putInt(key: String?, value: Int): SharedPreferences.Editor = error("Unused")
            override fun putFloat(key: String?, value: Float): SharedPreferences.Editor = error("Unused")
            override fun putStringSet(key: String?, values: MutableSet<String>?): SharedPreferences.Editor = error("Unused")
        }
        override fun getAll(): MutableMap<String, *> = error("Unused")
        override fun contains(key: String?) = values.containsKey(key)
        override fun getInt(key: String?, defValue: Int): Int = error("Unused")
        override fun getFloat(key: String?, defValue: Float): Float = error("Unused")
        override fun getStringSet(key: String?, defValues: MutableSet<String>?): MutableSet<String>? = error("Unused")
        override fun registerOnSharedPreferenceChangeListener(listener: SharedPreferences.OnSharedPreferenceChangeListener?) = Unit
        override fun unregisterOnSharedPreferenceChangeListener(listener: SharedPreferences.OnSharedPreferenceChangeListener?) = Unit
    }
}
