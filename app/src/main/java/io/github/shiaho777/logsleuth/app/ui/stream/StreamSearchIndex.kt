package io.github.shiaho777.logsleuth.app.ui.stream

/**
 * Immutable for the lifetime of one query and list generation. Between
 * replacements the only edits are prefix eviction and ordered appends.
 * Keep IDs only, so an old result cannot pin an evicted log or its text.
 */
internal class StreamSearchIndex(
    private val through: Long = -1L,
    val hits: List<Long> = emptyList(),
) {
    fun update(rows: List<UiLogEntry>, matches: (UiLogEntry) -> Boolean): StreamSearchIndex {
        if (rows.isEmpty()) return StreamSearchIndex()
        val first = rows.first().seq
        val start = hits.binarySearch(first).let { if (it >= 0) it else it.inv() }
        val next = rows.binarySearchBy(through) { it.seq }.let { if (it >= 0) it + 1 else it.inv() }
        var changed: ArrayList<Long>? = null
        for (i in next until rows.size) {
            val row = rows[i]
            if (!matches(row)) continue
            if (changed == null) changed = retained(start, minOf(rows.size - i, 1024))
            changed.add(row.seq)
        }
        val result = changed ?: if (start == 0) hits else retained(start)
        return StreamSearchIndex(rows.last().seq, result)
    }

    private fun retained(start: Int, extra: Int = 0): ArrayList<Long> {
        // Reserve room for new hits so the first append does not copy every surviving ID twice.
        val result = ArrayList<Long>(hits.size - start + extra)
        for (i in start until hits.size) result.add(hits[i])
        return result
    }
}
