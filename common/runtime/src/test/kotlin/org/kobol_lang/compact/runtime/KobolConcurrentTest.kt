package org.kobol_lang.compact.runtime

import org.junit.jupiter.api.Test
import java.util.Collections.newSetFromMap
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicInteger
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class KobolConcurrentTest {

    @Test fun `runAll executes one thousand branches`() {
        val executions = AtomicInteger()
        val tasks = Array(1_000) { Runnable { executions.incrementAndGet() } }

        KobolConcurrent.runAll(tasks)

        assertEquals(1_000, executions.get())
    }

    @Test fun `runAll rethrows first branch error after all branches finish`() {
        val finished = AtomicInteger()
        val tasks = arrayOf(
            Runnable { throw IllegalStateException("boom") },
            Runnable { finished.incrementAndGet() },
        )

        val error = assertFailsWith<RuntimeException> { KobolConcurrent.runAll(tasks) }

        assertEquals(1, finished.get())
        assertTrue(error.cause is IllegalStateException)
    }

    @Test fun `runAllFailFast cancels outstanding branches`() {
        val tasks = arrayOf(
            Runnable { throw IllegalStateException("boom") },
            Runnable {
                while (true) {
                    KobolCancellation.check()
                    Thread.yield()
                }
            },
        )

        val error = assertFailsWith<RuntimeException> { KobolConcurrent.runAllFailFast(tasks) }

        assertTrue(error.cause is IllegalStateException)
    }

    @Test fun `runAllFailFast interrupts branch sleeping past failure`() {
        val sleeping = CountDownLatch(1)
        val wasInterrupted = CountDownLatch(1)
        val interrupted = AtomicBoolean(false)
        val tasks = arrayOf(
            Runnable {
                sleeping.await(5, TimeUnit.SECONDS)
                Thread.sleep(50)
                throw IllegalStateException("boom")
            },
            Runnable {
                sleeping.countDown()
                try {
                    Thread.sleep(30_000)
                } catch (e: InterruptedException) {
                    interrupted.set(true)
                    wasInterrupted.countDown()
                    Thread.currentThread().interrupt()
                    throw KobolCancelledException()
                }
            },
        )

        val error = assertFailsWith<RuntimeException> { KobolConcurrent.runAllFailFast(tasks) }

        assertTrue(error.cause is IllegalStateException)
        assertTrue(wasInterrupted.await(5, TimeUnit.SECONDS), "sleeping branch should receive interrupt")
        assertTrue(interrupted.get())
    }

    @Test fun `branches use bounded pool threads`() {
        val threadNames = newSetFromMap(ConcurrentHashMap<String, Boolean>())
        val tasks = Array(200) {
            Runnable { threadNames.add(Thread.currentThread().name) }
        }

        KobolConcurrent.runAll(tasks)

        assertTrue(threadNames.size <= 32, "expected at most 32 pooled threads, got ${threadNames.size}")
    }
}
