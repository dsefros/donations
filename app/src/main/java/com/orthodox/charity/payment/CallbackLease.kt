package com.orthodox.charity.payment

import java.util.concurrent.atomic.AtomicBoolean

/** Expiration is immediate; late registrations are released on their worker thread. */
internal class CallbackLease(private val unregister: () -> Unit) {
    private val active = AtomicBoolean(true)
    private val registered = AtomicBoolean(false)
    val isActive: Boolean get() = active.get()
    fun expire() { active.set(false) }

    fun register(action: () -> Unit): Boolean {
        if (!isActive) return false
        try { action() } catch (e: Exception) {
            // The remote process may have registered the callback before losing the reply.
            try { unregister() } catch (_: Exception) { }
            throw e
        }
        registered.set(true)
        if (!isActive) close()
        return isActive
    }

    /** Must be invoked by the IPC worker, never while holding the connection lock. */
    fun close() {
        expire()
        if (registered.compareAndSet(true, false)) unregister()
    }
}
