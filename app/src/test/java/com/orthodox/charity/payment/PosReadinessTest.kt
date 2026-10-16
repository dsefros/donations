package com.orthodox.charity.payment

import java.util.concurrent.atomic.AtomicInteger
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test

class PosReadinessTest {
    @Test fun readyEventAvoidsRepeatedServiceCalls() = runBlocking {
        val calls = AtomicInteger()
        val states = MutableStateFlow<Int?>(0)
        val waiting = async {
            awaitPosReady(states, { calls.incrementAndGet(); 0 }, setOf(1), fallbackMs = 5_000)
        }
        delay(30)
        states.value = 1
        waiting.await()
        assertEquals(0, calls.get())
    }

    @Test fun missingCallbackUsesControlRead() = runBlocking {
        val calls = AtomicInteger()
        awaitPosReady(MutableStateFlow<Int?>(0),
            { calls.incrementAndGet(); 1 }, setOf(1), fallbackMs = 10)
        assertEquals(1, calls.get())
    }

    @Test fun readinessDeadlineStopsWaiting() = runBlocking {
        try {
            awaitPosReady(MutableStateFlow<Int?>(0), { 0 }, setOf(1),
                timeoutMs = 60, fallbackMs = 10)
            fail("Expected readiness timeout")
        } catch (_: TimeoutCancellationException) {
            // A preparation timeout does not initiate a payment.
        }
    }

    @Test fun callerCancellationRemainsCancellation() = runBlocking {
        val waiting = async {
            awaitPosReady(MutableStateFlow<Int?>(0), { 0 }, setOf(1))
        }
        delay(20)
        waiting.cancel()
        try {
            waiting.await()
            fail("Expected cancellation")
        } catch (_: CancellationException) {
            assertTrue(waiting.isCancelled)
        }
    }
}
