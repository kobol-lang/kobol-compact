package org.kobol_lang.compact.runtime

import org.junit.jupiter.api.Test
import kotlin.test.assertFailsWith

class KobolCancellationTest {

    @Test fun `check is a no-op without a token`() {
        KobolCancellation.check()
    }

    @Test fun `check fails after token cancellation`() {
        val token = CancellationToken()
        KobolCancellation.install(token)
        try {
            KobolCancellation.check()
            token.cancel()
            assertFailsWith<KobolCancelledException> { KobolCancellation.check() }
        } finally {
            KobolCancellation.clear()
        }
    }
}
