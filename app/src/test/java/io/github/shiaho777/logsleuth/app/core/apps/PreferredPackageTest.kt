package io.github.shiaho777.logsleuth.app.core.apps

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PreferredPackageTest {
    @Test
    fun `launcher names rank current packages but never restore a removed app`() {
        val launcher = setOf("removed", "viewer", "editor")
        assertEquals("viewer", preferredPackage(listOf("service", "viewer", "editor"), launcher))
        assertEquals("service", preferredPackage(listOf("service", "helper"), launcher))
        assertEquals("service", preferredPackage(listOf("service", "viewer"), null))
        assertEquals("new", preferredPackage(listOf("new"), launcher))
        assertNull(preferredPackage(emptyList(), launcher))
    }
}
