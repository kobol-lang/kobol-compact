package org.kobol_lang.compact.runtime

import java.util.concurrent.atomic.AtomicBoolean

/** Cancellation state shared by branches of one CONCURRENT scope. */
class CancellationToken {
    private val cancelled = AtomicBoolean(false)

    val isCancelled: Boolean get() = cancelled.get()

    fun cancel() {
        cancelled.set(true)
    }

    fun check() {
        if (isCancelled) throw KobolCancelledException()
    }
}

/** Thrown when generated code observes a cancelled branch. */
class KobolCancelledException : RuntimeException("Kobol branch cancelled")

/** Thread-bound cancellation token used by generated branch code. */
object KobolCancellation {
    private val current = ThreadLocal<CancellationToken>()

    internal fun install(token: CancellationToken) {
        current.set(token)
    }

    internal fun clear() {
        current.remove()
    }

    /** Fail the current branch when its scope has been cancelled. */
    @JvmStatic
    fun check() {
        current.get()?.check()
    }
}
