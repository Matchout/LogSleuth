package io.github.shiaho777.logsleuth.app.mcp

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class RequestPackagesTest {
    @Test
    fun `cache positive and missing results only within a page`() {
        var calls = 0
        val names = mutableMapOf(10 to "first")
        val resolve: (Int) -> String? = { calls++; names[it] }
        val page = RequestPackages(resolve)
        repeat(5) {
            assertEquals("first", page.lookup(10))
            assertNull(page.lookup(11))
        }
        assertEquals(2, calls)
        names[10] = "second"
        names[11] = "added"
        val next = RequestPackages(resolve)
        assertEquals("second", next.lookup(10))
        assertEquals("added", next.lookup(11))
        assertEquals(4, calls)
    }
}
