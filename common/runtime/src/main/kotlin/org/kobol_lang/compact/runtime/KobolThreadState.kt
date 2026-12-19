package org.kobol_lang.compact.runtime

import java.util.concurrent.CopyOnWriteArrayList

/**
 * Registry of Kobol-owned [ThreadLocal] values.
 *
 * Pooled threads outlive one branch. Every branch must leave the thread as it
 * found it, so the runtime clears registered values after each task.
 */
object KobolThreadState {
    private val registry = CopyOnWriteArrayList<ThreadLocal<*>>()

    fun register(threadLocal: ThreadLocal<*>) {
        if (!registry.contains(threadLocal)) registry.add(threadLocal)
    }

    fun clear() {
        registry.forEach { it.remove() }
    }
}
