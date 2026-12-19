package org.kobol_lang.compact.runtime

import java.util.concurrent.ThreadFactory
import java.util.concurrent.atomic.AtomicLong

/** Names pooled threads and keeps them from blocking JVM exit. */
internal class DaemonThreadFactory(private val prefix: String) : ThreadFactory {
    private val sequence = AtomicLong()

    override fun newThread(runnable: Runnable): Thread =
        Thread(runnable, "$prefix-${sequence.incrementAndGet()}").apply { isDaemon = true }
}
