package io.github.shiaho777.logsleuth.app.core.logcat

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Test

class LogHistoryTest {
    private fun entry(time: Long, endpoint: String? = null) = LogcatEntry(
        time, 1, 1, 10123, LogLevel.I, "Test", "message", "raw", remoteEndpoint = endpoint,
    )

    @Test
    fun `local and remote sources keep independent cursors and snapshots`() {
        val history = LogHistory()
        val remote = "remote:5555"
        history.append(entry(1_000), 5)
        history.append(entry(42_000, remote), 5)
        history.append(entry(12_000), 5)
        assertEquals(listOf(1L, 2L), history.snapshot(null).entries.map { it.seq })
        assertEquals(listOf(1L), history.snapshot(remote).entries.map { it.seq })
        assertEquals(UidNames.formatSince(12_000), history.stamp(null))
        assertEquals(UidNames.formatSince(42_000), history.stamp(remote))
        assertNotEquals(history.stamp(null), history.stamp(remote))
        assertNull(history.stamp("other:5555"))
    }

    @Test
    fun `eviction and clear keep the original per-source watermark`() {
        val history = LogHistory()
        val remote = "remote:5555"
        history.append(entry(1_000, remote), 2)
        history.append(entry(2_000), 2)
        history.append(entry(3_000, remote), 2)
        assertEquals(listOf(2L), history.retained(remote, 0L, 5L).map { it.seq })
        history.clear(remote)
        assertEquals(emptyList<LogcatEntry>(), history.snapshot(remote).entries)
        assertEquals(2L, history.watermark(remote))
        assertEquals(1L, history.snapshot(null).maxSeq)
        assertEquals(3L, history.append(entry(4_000, remote), 2).seq)
    }

    @Test
    fun `app clear affects only selected uids on one source even after reattach`() {
        val history = LogHistory()
        history.append(entry(1_000), 8)
        history.append(entry(2_000).copy(uid = null), 8)
        history.append(entry(3_000).copy(uid = 1000), 8)
        history.append(entry(4_000, "remote"), 8)
        val through = history.watermark(null)
        history.append(entry(5_000), 8)
        history.clear(null, setOf(null, 10123), through)
        assertEquals(listOf(1000, 10123), history.snapshot(null).entries.map { it.uid })
        assertEquals(listOf(10123), history.snapshot("remote").entries.map { it.uid })
        assertEquals(4L, history.watermark(null))
        assertEquals(listOf(3L, 4L), history.snapshot(null).entries.map { it.seq })
    }

    @Test
    fun `deferred stamp retains the zone of the original entry`() {
        val original = java.util.TimeZone.getDefault()
        try {
            java.util.TimeZone.setDefault(java.util.TimeZone.getTimeZone("GMT+08:00"))
            val history = LogHistory()
            history.append(entry(1234L), 2)
            java.util.TimeZone.setDefault(java.util.TimeZone.getTimeZone("GMT-05:00"))
            assertEquals("1970-01-01 08:00:01.234", history.stamp(null))
        } finally {
            java.util.TimeZone.setDefault(original)
        }
    }

    @Test
    fun `bounded reads match full snapshots across sources, gaps and eviction`() {
        val history = LogHistory()
        for (n in 1L..100L) {
            val endpoint = if (n % 3 == 0L) "other" else null
            history.append(entry(n, endpoint).copy(uid = (n % 5).toInt()), 70)
        }
        history.clear(null, setOf(2, 4), through = 50)
        for (source in listOf(null, "other", "absent")) {
            val full = history.snapshot(source)
            for (limit in listOf(1, 4, 51, 201)) {
                val page = history.recent(source, limit)
                assertEquals(full.entries.takeLast(limit), page.entries)
                assertEquals(full.maxSeq, page.maxSeq)
            }
            for (id in 1L..(full.maxSeq + 1)) {
                val anchor = full.entries.indexOfFirst { it.seq == id }
                for ((before, after) in listOf(0 to 0, 0 to 4, 3 to 0, 5 to 7, 99 to 99)) {
                    val actual = history.context(source, id, before, after)
                    if (anchor == -1) {
                        assertNull(actual)
                        continue
                    }
                    val start = (anchor - before).coerceAtLeast(0)
                    val end = (anchor + after + 1).coerceAtMost(full.entries.size)
                    assertEquals(full.entries.subList(start, end), checkNotNull(actual).entries)
                    assertEquals(anchor - start, actual.anchorIndex)
                }
            }
        }
    }

    @Test
    fun `bounded results stay detached after clearing history`() {
        val history = LogHistory()
        repeat(10) { history.append(entry(it.toLong()), 10) }
        val page = history.recent(null, 3)
        val window = checkNotNull(history.context(null, 6, 2, 1))
        history.clear(null)
        assertEquals(listOf(8L, 9L, 10L), page.entries.map { it.seq })
        assertEquals(listOf(4L, 5L, 6L, 7L), window.entries.map { it.seq })
    }
}
