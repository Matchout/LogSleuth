package io.github.shiaho777.logsleuth.app.core.logcat

import java.util.TimeZone

internal class LogHistory {
    private data class Cursor(val sequence: Long, val time: Long, val zone: TimeZone)

    private val entries = ArrayDeque<LogcatEntry>()
    private val cursors = HashMap<String?, Cursor>()

    @Synchronized
    fun append(entry: LogcatEntry, capacity: Int): LogcatEntry {
        val origin = entry.remoteEndpoint
        val seq = (cursors[origin]?.sequence ?: 0L) + 1
        val stamped = entry.copy(seq = seq)
        entries.addLast(stamped)
        while (entries.size > capacity) entries.removeFirst()
        cursors[origin] = Cursor(seq, entry.timestampMillis, TimeZone.getDefault())
        return stamped
    }

    fun stamp(remoteEndpoint: String?): String? {
        // Capture a consistent cursor, then format outside the history lock.
        val cursor = synchronized(this) { cursors[remoteEndpoint] } ?: return null
        return UidNames.formatSince(cursor.time, cursor.zone)
    }

    @Synchronized
    fun snapshot(remoteEndpoint: String?): LogcatEngine.Snapshot =
        LogcatEngine.Snapshot(
            entries.filter { it.remoteEndpoint == remoteEndpoint },
            cursors[remoteEndpoint]?.sequence ?: 0L,
        )

    /** Unfiltered first page, including the caller's one-row lookahead. */
    @Synchronized
    fun recent(remoteEndpoint: String?, limit: Int): LogcatEngine.Snapshot {
        val rows = ArrayList<LogcatEntry>()
        for (i in entries.lastIndex downTo 0) {
            val entry = entries[i]
            if (entry.remoteEndpoint != remoteEndpoint) continue
            rows.add(entry)
            if (rows.size == limit) break
        }
        rows.reverse()
        return LogcatEngine.Snapshot(rows, cursors[remoteEndpoint]?.sequence ?: 0L)
    }

    /**
     * Sequence numbers are ordered within a source only. Walk from the newest
     * end, then copy just the requested neighbors under the same lock. Gaps
     * from scoped clears do not consume the before/after allowance.
     */
    @Synchronized
    fun context(remoteEndpoint: String?, anchor: Long, before: Int, after: Int): LogWindow? {
        var at = entries.lastIndex
        while (at >= 0) {
            val entry = entries[at]
            if (entry.remoteEndpoint == remoteEndpoint && entry.seq <= anchor) break
            at--
        }
        if (at < 0 || entries[at].seq != anchor) return null
        val rows = ArrayList<LogcatEntry>()
        var i = at - 1
        while (i >= 0 && rows.size < before) {
            val entry = entries[i--]
            if (entry.remoteEndpoint == remoteEndpoint) rows.add(entry)
        }
        rows.reverse()
        val index = rows.size
        rows.add(entries[at])
        i = at + 1
        while (i < entries.size && rows.size - index - 1 < after) {
            val entry = entries[i++]
            if (entry.remoteEndpoint == remoteEndpoint) rows.add(entry)
        }
        return LogWindow(rows, index)
    }

    @Synchronized
    fun watermark(remoteEndpoint: String?): Long = cursors[remoteEndpoint]?.sequence ?: 0L

    @Synchronized
    fun retained(remoteEndpoint: String?, after: Long, through: Long): List<LogcatEntry> =
        entries.filter { it.remoteEndpoint == remoteEndpoint && it.seq > after && it.seq <= through }

    @Synchronized
    fun clear(remoteEndpoint: String?, uids: Set<Int?>? = null, through: Long = Long.MAX_VALUE) {
        entries.removeAll {
            it.remoteEndpoint == remoteEndpoint && it.seq <= through && (uids == null || it.uid in uids)
        }
    }
}

internal class LogWindow(val entries: List<LogcatEntry>, val anchorIndex: Int)
