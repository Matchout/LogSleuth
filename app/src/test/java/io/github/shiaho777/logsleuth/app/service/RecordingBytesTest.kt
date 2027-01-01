package io.github.shiaho777.logsleuth.app.service

import io.github.shiaho777.logsleuth.app.core.logcat.SessionLogMetadata
import java.io.BufferedWriter
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.io.Writer
import kotlin.random.Random
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.fail
import org.junit.Test

class RecordingBytesTest {
    @Test
    fun sizeMatchesPlatformEncoding() {
        val cases = listOf(
            "", "\u0000\u007f\u0080\u07ff\u0800\ud7ff\ue000\uffff",
            "中文\n🙂\r\n", "\ud800\udc00", "\udbff\udfff",
            "\ud800", "\udc00", "x\ud800\ud800\udfff", "\udfff\udc00",
            "x".repeat(65535) + "🚀",
        )
        for (s in cases) assertEquals(s.toByteArray(Charsets.UTF_8).size.toLong(), s.utf8Size())
        val random = Random(14)
        repeat(1000) {
            val s = buildString {
                repeat(random.nextInt(100)) { append(random.nextInt(65536).toChar()) }
            }
            assertEquals(s.toByteArray(Charsets.UTF_8).size.toLong(), s.utf8Size())
        }
    }

    @Test
    fun everyLimitKeepsTheSameCompleteLinesAndFileBytes() {
        val header = "# LogSleuth session\n# device: 设备\n"
        val lines = listOf(
            SessionLogMetadata.packageLine(10123, "example.app"),
            "01-01 00:00:00.000 1 2 E Tag: 崩溃🚀\n    at a.b.c",
            SessionLogMetadata.gap(3), "===== BOOKMARK =====", "", "tail",
        )
        val full = header + lines.joinToString("") { it + "\n" }
        for (limit in 0..full.toByteArray().size + 1) {
            val expected = StringBuilder(header)
            val out = ByteArrayOutputStream()
            var bytes = header.utf8Size()
            BufferedWriter(out.writer(Charsets.UTF_8), 5).use { writer ->
                writer.write(header)
                for (line in lines) {
                    if (expected.toString().toByteArray().size < limit) expected.appendLine(line)
                    if (bytes < limit) bytes += writer.appendRecordingLine(line)
                }
            }
            assertArrayEquals(expected.toString().toByteArray(), out.toByteArray())
            assertEquals(out.size().toLong(), bytes)
        }
    }

    @Test
    fun failedAppendPropagatesWithoutAdvancingTheCounter() {
        val sink = object : Writer() {
            override fun write(cbuf: CharArray, off: Int, len: Int) { throw IOException("full") }
            override fun flush() = Unit
            override fun close() = Unit
        }
        val writer = BufferedWriter(sink, 1)
        var bytes = 123L
        try {
            bytes += writer.appendRecordingLine("entry")
            fail("Expected a write failure")
        } catch (e: IOException) {
            assertEquals("full", e.message)
        }
        assertEquals(123L, bytes)
    }
}
