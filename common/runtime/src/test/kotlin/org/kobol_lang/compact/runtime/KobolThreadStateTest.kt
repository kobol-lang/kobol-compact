package org.kobol_lang.compact.runtime

import org.junit.jupiter.api.Test
import kotlin.test.assertNull

class KobolThreadStateTest {

    @Test fun `clear removes registered thread-local value`() {
        val slot = ThreadLocal<String>()
        slot.set("dirty")
        KobolThreadState.register(slot)

        KobolThreadState.clear()

        assertNull(slot.get())
    }
}
