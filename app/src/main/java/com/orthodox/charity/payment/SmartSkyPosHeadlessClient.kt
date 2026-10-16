package com.orthodox.charity.payment

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.os.IBinder
import android.os.Build
import com.skytech.smartskyposlib.ISmartSkyPos
import com.skytech.smartskyposlib.State
import com.skytech.smartskyposlib.StateCallback
import com.skytech.smartskyposlib.TransactionCallback
import com.skytech.smartskyposlib.TransactionParams
import com.skytech.smartskyposlib.TransactionResult
import java.util.concurrent.atomic.AtomicBoolean
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

open class SmartSkyPosHeadlessException(message: String, cause: Throwable? = null) : Exception(message, cause)

internal class PaymentOutcomeUnknownException(cause: Exception) :
    SmartSkyPosHeadlessException("SmartSkyPos transaction reply lost", cause)

/** All vendor IPC runs on IO; every callback belongs to one expiring connection. */
class SmartSkyPosHeadlessClient(context: Context) {
    private val appContext = context.applicationContext
    private val lock = Any()
    private var current: Connection? = null
    private val latestState = MutableStateFlow<Int?>(null)
    private val submission = PaymentSubmission()

    private class Connection {
        val lease = CallbackLease { pos?.unregisterStateCallback(callback) }
        val unbound = AtomicBoolean(false)
        val delivered = AtomicBoolean(false)
        val bindCompleted = CompletableDeferred<Boolean>()
        @Volatile var pos: ISmartSkyPos? = null
        lateinit var service: ServiceConnection
        lateinit var callback: StateCallback
    }

    suspend fun payment(
        params: TransactionParams,
        onStateChanged: (Int, String?) -> Unit,
        onOperationNameChanged: (String?) -> Unit = {},
        onQrReading: (String?) -> Unit = {},
        onResponseDelayed: () -> Unit = {}
    ): TransactionResult {
        val reportState: (Int, String?) -> Unit = { state, message ->
            if (state in setOf(State.CARD_READING.code, State.QR_AND_CARD_READING.code,
                State.QR_READING.code, State.USE_CHIP_READER.code, State.PRESENT_CARD_AGAIN.code,
                State.USE_OTHER_INTERFACE.code, State.USE_MAG_READER.code)) {
                submission.onReadingStarted()
            }
            onStateChanged(state, message)
        }
        val pos = submission.prepare {
            val connected = try {
                withTimeout(15_000) { ensureConnected(reportState) }
            } catch (e: TimeoutCancellationException) {
                throw SmartSkyPosHeadlessException("SmartSkyPos service bind timeout", e)
            }
            try {
                awaitPosReady(latestState, { connected.getState() },
                    setOf(State.READY.code, State.UNFINISHED_OPERATION.code))
            } catch (e: TimeoutCancellationException) {
                throw SmartSkyPosHeadlessException("SmartSkyPos state wait timeout", e)
            }
            connected
        }
        val owner = synchronized(lock) { current }
        check(owner != null && owner.lease.isActive) { "Connection expired before payment" }
        val callback = object : TransactionCallback.Stub() {
            override fun onStateChanged(state: Int, message: String?) {
                if (owner?.lease?.isActive == true) reportState(state, message)
            }
            override fun onQrReading(qr: String?) {
                if (owner?.lease?.isActive == true) onQrReading(qr)
            }
            override fun onOperationNameChanged(name: String?) {
                if (owner?.lease?.isActive == true) onOperationNameChanged(name)
            }
            override fun onRequestPassword(message: String?): String = ""
        }
        // A coroutine deadline cannot terminate the synchronous Binder transaction.
        return coroutineScope {
            val watchdog = launch { delay(180_000); onResponseDelayed() }
            try {
                withContext(Dispatchers.IO) {
                    if (!submission.trySubmit()) throw PaymentCancelledBeforeStartException()
                    try { pos.payment(params, callback) } finally { submission.finish() }
                }
            } catch (e: PaymentCancelledBeforeStartException) {
                throw e
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                throw PaymentOutcomeUnknownException(e)
            } finally {
                watchdog.cancel()
            }
        }
    }

    suspend fun cancelCardReading() {
        if (submission.cancelBeforeSubmission()) return
        if (!submission.awaitReadingStarted()) return
        withContext(Dispatchers.IO) {
            val owner = synchronized(lock) { current }
            if (owner?.lease?.isActive == true && !submission.isFinished) {
                try { owner.pos?.cancelCardReading() } catch (_: Exception) { }
            }
        }
    }

    suspend fun close() = withContext(NonCancellable + Dispatchers.IO) {
        val owner = synchronized(lock) { current }
        if (owner != null) {
            expire(owner)
            release(owner)
        }
    }

    private fun expire(owner: Connection) {
        synchronized(lock) {
            owner.lease.expire()
            if (current === owner) {
                current = null
                latestState.value = null
            }
        }
    }

    private suspend fun release(owner: Connection) {
        unregister(owner)
        if (owner.bindCompleted.await() && owner.unbound.compareAndSet(false, true)) {
            try { appContext.unbindService(owner.service) } catch (_: Exception) { }
        }
    }

    private fun unregister(owner: Connection) {
        try { owner.lease.close() } catch (_: Exception) { }
    }

    private suspend fun ensureConnected(onState: (Int, String?) -> Unit): ISmartSkyPos =
        withContext(Dispatchers.IO) {
            suspendCancellableCoroutine { continuation ->
                val owner = Connection()
                synchronized(lock) {
                    check(current == null) { "Connection already in use" }
                    current = owner
                }
                owner.callback = object : StateCallback.Stub() {
                    override fun onStateChanged(state: Int, message: String?) {
                        synchronized(lock) {
                            if (current !== owner || !owner.lease.isActive) return
                            latestState.value = state
                        }
                        if (owner.lease.isActive) onState(state, message)
                    }
                }
                owner.service = object : ServiceConnection {
                    override fun onServiceConnected(name: ComponentName?, service: IBinder?) {
                        PaymentCleanup.scope.launch {
                            if (!owner.lease.isActive || !continuation.isActive) return@launch
                            val pos = ISmartSkyPos.Stub.asInterface(service)
                            if (pos == null) {
                                expire(owner)
                                if (continuation.isActive && owner.delivered.compareAndSet(false, true)) continuation.resumeWithException(
                                    SmartSkyPosHeadlessException("Null SmartSkyPos binder"))
                                release(owner)
                                return@launch
                            }
                            owner.pos = pos
                            try {
                                val registered = owner.lease.register { pos.registerStateCallback(owner.callback) }
                                if (registered && continuation.isActive && owner.delivered.compareAndSet(false, true)) {
                                    continuation.resume(pos)
                                } else {
                                    expire(owner)
                                    release(owner) // registration completed after cancellation
                                }
                            } catch (e: Exception) {
                                expire(owner)
                                if (continuation.isActive && owner.delivered.compareAndSet(false, true)) continuation.resumeWithException(
                                    SmartSkyPosHeadlessException("Callback registration failed", e))
                                release(owner)
                            }
                        }
                    }
                    override fun onServiceDisconnected(name: ComponentName?) { owner.pos = null }
                    override fun onNullBinding(name: ComponentName?) {
                        expire(owner)
                        if (continuation.isActive && owner.delivered.compareAndSet(false, true)) continuation.resumeWithException(
                            SmartSkyPosHeadlessException("SmartSkyPos returned null binding"))
                        PaymentCleanup.scope.launch { release(owner) }
                    }
                    override fun onBindingDied(name: ComponentName?) {
                        expire(owner)
                        if (continuation.isActive && owner.delivered.compareAndSet(false, true)) continuation.resumeWithException(
                            SmartSkyPosHeadlessException("SmartSkyPos binding died"))
                        PaymentCleanup.scope.launch { release(owner) }
                    }
                }
                continuation.invokeOnCancellation {
                    expire(owner)
                    PaymentCleanup.scope.launch { release(owner) }
                }
                try {
                    // Android 14+: the payment service must be allowed to open its secure PIN Activity.
                    val flags = Context.BIND_AUTO_CREATE or if (Build.VERSION.SDK_INT >= 34)
                        Context.BIND_ALLOW_ACTIVITY_STARTS else 0
                    val bound = appContext.bindService(Intent("com.skytech.smartskypos.ISmartSkyPos")
                        .setPackage("com.skytech.smartskypos"), owner.service, flags)
                    owner.bindCompleted.complete(bound)
                    if (!bound) {
                        expire(owner)
                        if (continuation.isActive && owner.delivered.compareAndSet(false, true)) continuation.resumeWithException(
                            SmartSkyPosHeadlessException("SmartSkyPos bind failed"))
                    }
                } catch (e: Exception) {
                    owner.bindCompleted.complete(false)
                    expire(owner)
                    if (continuation.isActive && owner.delivered.compareAndSet(false, true)) continuation.resumeWithException(e)
                }
            }
        }
}
