package io.github.shiaho777.logsleuth.app.ui.stream

import io.github.shiaho777.logsleuth.app.core.logcat.LogLevel
import io.github.shiaho777.logsleuth.app.core.logcat.LogcatEntry
import io.github.shiaho777.logsleuth.app.core.logcat.matchesLogSearch
import org.junit.Assert.assertEquals
import org.junit.Test

class StreamSearchIndexTest {
    private fun row(seq: Long) = UiLogEntry(
        seq, LogcatEntry(0, 1, 1, null, LogLevel.I, "T", if (seq % 2L == 0L) "Hit" else "other", ""),
    )

    @Test
    fun `only fresh rows need string matching after a prefix eviction`() {
        val initial = (0L until 20_000L).map(::row)
        val index = StreamSearchIndex().update(initial) { it.entry.matchesLogSearch("hit", true) }
        val rows = initial.drop(250) + (20_000L until 20_250L).map(::row)
        var comparisons = 0
        val next = index.update(rows) {
            comparisons++
            it.entry.matchesLogSearch("hit", true)
        }
        assertEquals(250, comparisons)
        assertEquals((250L until 20_250L step 2).toList(), next.hits)
        assertEquals(0L, index.hits.first())
        assertEquals(next.hits, next.update(rows) { error("unchanged row") }.hits)
    }

    @Test
    fun `sparse ids, empty windows and replacement scans agree with a fresh search`() {
        val random = kotlin.random.Random(37)
        var rows = emptyList<UiLogEntry>()
        var nextId = 0L
        var index = StreamSearchIndex()
        var ignoreCase = true
        repeat(400) { pass ->
            rows = (rows + List(random.nextInt(25)) {
                nextId += random.nextLong(1, 6)
                row(nextId)
            }).takeLast(random.nextInt(90))
            if (pass % 11 == 0) {
                ignoreCase = !ignoreCase
                index = StreamSearchIndex()
            }
            index = index.update(rows) { it.entry.matchesLogSearch("hit", ignoreCase) }
            assertEquals(rows.filter { it.entry.matchesLogSearch("hit", ignoreCase) }.map { it.seq }, index.hits)
        }
    }
}
