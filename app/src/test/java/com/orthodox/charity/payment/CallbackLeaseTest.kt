package com.orthodox.charity.payment

import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger
import org.junit.Assert.*
import org.junit.Test

class CallbackLeaseTest {
    @Test fun callbackCompletedAfterCloseIsUnregisteredOnce() {
        val releases = AtomicInteger()
        val lease = CallbackLease { releases.incrementAndGet() }
        val entered = CountDownLatch(1)
        val resume = CountDownLatch(1)
        val worker = Thread {
            lease.register { entered.countDown(); check(resume.await(2, TimeUnit.SECONDS)) }
        }
        worker.start()
        assertTrue(entered.await(2, TimeUnit.SECONDS))
        lease.close()
        resume.countDown()
        worker.join(2_000)
        assertFalse(worker.isAlive)
        assertFalse(lease.isActive)
        lease.close()
        assertEquals(1, releases.get())
    }
    @Test fun registrationAfterExpirationDoesNotTouchRemoteService() {
        val registrations = AtomicInteger()
        val lease = CallbackLease { }
        lease.expire()
        assertFalse(lease.register { registrations.incrementAndGet() })
        assertEquals(0, registrations.get())
    }
    @Test fun duplicateCleanupDoesNotUnregisterTwice() {
        val releases = AtomicInteger()
        val lease = CallbackLease { releases.incrementAndGet() }
        assertTrue(lease.register { })
        repeat(5) { lease.close() }
        assertEquals(1, releases.get())
    }
    @Test fun lostRegistrationReplyStillAttemptsRemoteCleanup() {
        val releases = AtomicInteger()
        val lease = CallbackLease { releases.incrementAndGet() }
        try {
            lease.register { throw IllegalStateException("Reply lost") }
            fail("Expected registration error")
        } catch (_: IllegalStateException) {
            assertEquals(1, releases.get())
        }
    }
}
