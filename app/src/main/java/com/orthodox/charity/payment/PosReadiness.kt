package com.orthodox.charity.payment

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first

/** Prefer state events; polling is only a fallback for missed vendor callbacks. */
internal suspend fun awaitPosReady(
    states: MutableStateFlow<Int?>,
    readState: () -> Int,
    readyStates: Set<Int>,
    timeoutMs: Long = 30_000L,
    fallbackMs: Long = 1_000L
) = withContext(Dispatchers.IO) {
    withTimeout(timeoutMs) {
        var current = states.value ?: readState()
        while (current !in readyStates) {
            val event = withTimeoutOrNull(fallbackMs) {
                states.first { it != null && it != current }
            }
            current = event ?: readState()
        }
    }
}
