package io.github.shiaho777.logsleuth.app.ui.stream

import io.github.shiaho777.logsleuth.app.core.filter.FilterStack
import io.github.shiaho777.logsleuth.app.core.filter.LogFilter
import io.github.shiaho777.logsleuth.app.core.logcat.LogLevel
import io.github.shiaho777.logsleuth.app.core.logcat.LogcatEntry
import io.github.shiaho777.logsleuth.app.core.logcat.matchesLogSearch
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The pipeline owns ordering, trimming and the paused backlog. The harness
 * below applies its [ListEdit]s to a plain list the way the screen applies them
 * to the Compose list, so the assertions see exactly what the user would.
 */
class LogListPipelineTest {

    private class Harness(cap: Int = 20_000) {
        val shown = mutableListOf<UiLogEntry>()
        var pausedIncoming = 0
        var filteredOut = false
        var regexInvalid: Boolean? = null
        var edits = 0
        var lastEdit: ListEdit? = null

        val pipeline = LogListPipeline(
            emit = { edit ->
                lastEdit = edit
                edits++
                when (edit) {
                    is ListEdit.Replace -> {
                        shown.clear()
                        shown.addAll(edit.items)
                    }
                    is ListEdit.Append -> {
                        val drop = edit.dropPrefix.coerceAtMost(shown.size)
                        if (drop > 0) shown.subList(0, drop).clear()
                        shown.addAll(edit.items)
                    }
                }
                filteredOut = edit.filteredOut
            },
            onPausedIncoming = { pausedIncoming = it },
            onRegexInvalid = { regexInvalid = it },
        ).also { it.setCap(cap) }

        /** Timestamps of the rows on screen — each fixture line has a unique one. */
        fun stamps(): List<Long> = shown.map { it.entry.timestampMillis }
    }

    private fun line(
        stamp: Long,
        tag: String = "Tag",
        message: String = "message $stamp",
        uid: Int? = 1000,
    ) = LogcatEntry(
        timestampMillis = stamp,
        pid = 1,
        tid = 1,
        uid = uid,
        level = LogLevel.I,
        tag = tag,
        message = message,
        raw = "raw $stamp",
        seq = stamp,
    )

    private fun rules(filter: LogFilter = LogFilter.DEFAULT) =
        FilterRules(filter, FilterStack.PASS)

    @Test
    fun `snapshot keeps matching rows and assigns increasing ids`() = runTest {
        val harness = Harness()
        val entries = (1L..4L).map { line(it) }

        harness.pipeline.snapshot(entries, { rules() })

        assertEquals(entries.map { it.timestampMillis }, harness.stamps())
        assertEquals(listOf(0L, 1L, 2L, 3L), harness.shown.map { it.seq })
    }

    @Test
    fun `append publishes only the rows the filter admits`() = runTest {
        val harness = Harness()
        val filter = LogFilter(query = "keep")

        val published = harness.pipeline.append(
            listOf(line(1, message = "keep one"), line(2, message = "drop"), line(3, message = "keep two")),
        ) { rules(filter) }

        assertTrue(published)
        assertEquals(listOf(1L, 3L), harness.stamps())
        assertFalse(harness.filteredOut)
    }

    @Test
    fun `overflow publishes the prefix the screen has to drop`() = runTest {
        val harness = Harness(cap = 3)
        harness.pipeline.snapshot((1L..3L).map { line(it) }, { rules() })

        val published = harness.pipeline.append(listOf(line(4), line(5))) { rules() }

        assertTrue(published)
        assertEquals(listOf(3L, 4L, 5L), harness.stamps())
    }

    @Test
    fun `a later cap applies on the next eviction`() = runTest {
        val harness = Harness(cap = 10)
        harness.pipeline.snapshot((1L..5L).map { line(it) }, { rules() })

        harness.pipeline.setCap(3)
        harness.pipeline.append(listOf(line(6))) { rules() }

        assertEquals(listOf(4L, 5L, 6L), harness.stamps())
    }

    @Test
    fun `paused rows wait in the backlog and only admitted ones are counted`() = runTest {
        val harness = Harness()
        val filter = LogFilter(query = "keep")
        harness.pipeline.pause()

        val published = harness.pipeline.append(
            listOf(line(1, message = "keep"), line(2, message = "drop"), line(3, message = "keep")),
        ) { rules(filter) }

        assertFalse(published)
        assertEquals(emptyList<Long>(), harness.stamps())
        assertEquals(2, harness.pausedIncoming)
    }

    @Test
    fun `resume publishes the backlog before a newer batch`() = runTest {
        val harness = Harness()
        harness.pipeline.pause()
        harness.pipeline.append(listOf(line(1))) { rules() }

        harness.pipeline.markRunning()
        // The drain can beat the scheduled flush. The older backlog must not
        // be overtaken by this batch.
        harness.pipeline.append(listOf(line(2))) { rules() }

        assertEquals(listOf(1L, 2L), harness.stamps())
        assertFalse(harness.pipeline.flushPending { rules() })
    }

    @Test
    fun `flush publishes the backlog when the stream already ran`() = runTest {
        val harness = Harness()
        harness.pipeline.pause()
        harness.pipeline.append(listOf(line(1), line(2))) { rules() }

        harness.pipeline.markRunning()
        assertTrue(harness.pipeline.flushPending { rules() })

        assertEquals(listOf(1L, 2L), harness.stamps())
        assertEquals(0, harness.pausedIncoming)
    }

    @Test
    fun `pausing again keeps the backlog for the next resume`() = runTest {
        val harness = Harness()
        harness.pipeline.pause()
        harness.pipeline.append(listOf(line(1))) { rules() }

        harness.pipeline.markRunning()
        harness.pipeline.pause()
        assertFalse(harness.pipeline.flushPending { rules() })
        assertEquals(emptyList<Long>(), harness.stamps())
        assertEquals(0, harness.pausedIncoming)

        harness.pipeline.markRunning()
        assertTrue(harness.pipeline.flushPending { rules() })
        assertEquals(listOf(1L), harness.stamps())
    }

    @Test
    fun `pausing again restarts the banner count`() = runTest {
        val harness = Harness()
        harness.pipeline.pause()
        harness.pipeline.append(listOf(line(1))) { rules() }
        assertEquals(1, harness.pausedIncoming)

        harness.pipeline.pause()
        assertEquals(0, harness.pausedIncoming)

        harness.pipeline.append(listOf(line(2))) { rules() }
        assertEquals(1, harness.pausedIncoming)
    }

    @Test
    fun `clear drops rows and the paused backlog`() = runTest {
        val harness = Harness()
        harness.pipeline.snapshot(listOf(line(1)), { rules() })
        harness.pipeline.pause()
        harness.pipeline.append(listOf(line(2))) { rules() }

        harness.pipeline.clear(Long.MAX_VALUE, null) { rules() }

        assertEquals(emptyList<Long>(), harness.stamps())
        assertEquals(0, harness.pausedIncoming)
        assertFalse(harness.filteredOut)
        // Ids stay monotonic across a clear so a stale key can never match.
        harness.pipeline.markRunning()
        harness.pipeline.snapshot(listOf(line(3)), { rules() })
        assertTrue(harness.shown.single().seq > 0)
    }

    @Test
    fun `removing apps drops rows and recounts the paused banner`() = runTest {
        val harness = Harness()
        harness.pipeline.snapshot(
            listOf(line(1, uid = 1000), line(2, uid = 2000), line(3, uid = 2000)),
            { rules() },
        )
        harness.pipeline.pause()
        harness.pipeline.append(listOf(line(4, uid = 1000), line(5, uid = 2000))) { rules() }
        assertEquals(2, harness.pausedIncoming)

        harness.pipeline.clear(Long.MAX_VALUE, setOf(2000)) { rules() }

        assertEquals(listOf(1L), harness.stamps())
        assertEquals(1, harness.pausedIncoming)
        assertEquals(listOf(1L, 4L), harness.pipeline.snapshotForScope().entriesForSave(null).map { it.timestampMillis })
    }

    @Test
    fun `refilter rebuilds the visible rows from the newest rules`() = runTest {
        val harness = Harness()
        harness.pipeline.snapshot((1L..3L).map { line(it, message = "keep $it") }, { rules() })

        harness.pipeline.refilter { rules(LogFilter(query = "keep 2")) }

        assertEquals(listOf(2L), harness.stamps())
        assertEquals(false, harness.regexInvalid)

        harness.pipeline.refilter { rules(LogFilter(query = "[", useRegex = true)) }

        // A bad regex fails closed: nothing matches, and the flag reaches
        // the caller so the bar can warn instead of silently passing all.
        assertEquals(emptyList<Long>(), harness.stamps())
        assertEquals(true, harness.regexInvalid)
    }

    @Test
    fun `refilter recounts what is waiting while paused`() = runTest {
        val harness = Harness()
        harness.pipeline.pause()
        harness.pipeline.append(
            listOf(
                line(1, message = "keep one"),
                line(2, message = "keep two"),
                line(3, message = "drop"),
            ),
        ) { rules(LogFilter(query = "keep")) }
        assertEquals(2, harness.pausedIncoming)

        harness.pipeline.refilter { rules(LogFilter(query = "drop")) }

        assertEquals(1, harness.pausedIncoming)
        assertEquals(emptyList<Long>(), harness.stamps())
    }

    @Test
    fun `entries for save include the backlog and honour the uid subset`() = runTest {
        val harness = Harness()
        harness.pipeline.append(listOf(line(1, uid = 1000), line(2, uid = 2000))) { rules() }
        harness.pipeline.pause()
        harness.pipeline.append(listOf(line(3, uid = 1000), line(4, uid = 2000))) { rules() }

        assertEquals(
            listOf(1L, 2L, 3L, 4L),
            harness.pipeline.snapshotForScope().entriesForSave(null).map { it.timestampMillis },
        )
        assertEquals(
            listOf(1L, 3L),
            harness.pipeline.snapshotForScope().entriesForSave(setOf(1000)).map { it.timestampMillis },
        )
    }

    @Test
    fun `hits are row ids and survive an eviction`() = runTest {
        val harness = Harness(cap = 4)
        harness.pipeline.snapshot(
            listOf(
                line(1, tag = "Needle"),
                line(2, message = "needle"),
                line(3, message = "other"),
            ),
            { rules() },
        )
        fun matches(query: String) = harness.shown.filter { it.entry.matchesLogSearch(query, ignoreCase = true) }.map { it.seq }
        val before = matches("needle")
        assertEquals(harness.shown.take(2).map { it.seq }, before)

        // Evict the first row; the surviving hit's id is unchanged.
        harness.pipeline.append(listOf(line(4), line(5, message = "needle"))) { rules() }

        val after = matches("needle")
        assertEquals(listOf(before[1]) + harness.shown.last().seq, after)
        assertEquals(emptyList<Long>(), matches("   "))
    }

    @Test
    fun `filtered-out flips only when the state changes`() = runTest {
        val harness = Harness()
        val hideAll = LogFilter(query = "none")

        assertTrue(harness.pipeline.append(listOf(line(1))) { rules(hideAll) })
        assertTrue(harness.filteredOut)
        assertTrue(harness.shown.isEmpty())

        // Still nothing visible: no new edit, so no needless recompose.
        assertFalse(harness.pipeline.append(listOf(line(2))) { rules(hideAll) })

        assertTrue(harness.pipeline.append(listOf(line(3, message = "none"))) { rules(hideAll) })
        assertFalse(harness.filteredOut)
        assertEquals(listOf(3L), harness.stamps())
    }

    @Test
    fun `an empty snapshot with a filter is not filtered out`() = runTest {
        val harness = Harness()

        harness.pipeline.snapshot(emptyList()) { rules(LogFilter(query = "none")) }

        assertFalse(harness.filteredOut)
        assertEquals(emptyList<Long>(), harness.stamps())
    }

    @Test
    fun `paused banner accounts for evictions including oversized batches and later refilters`() = runTest {
        val harness = Harness(cap = 4)
        val pipeline = harness.pipeline
        pipeline.pause()
        val even = LogFilter(query = "even")
        val odd = LogFilter(query = "odd")
        fun row(i: Long) = line(i, message = if (i % 2 == 0L) "even" else "odd")
        pipeline.append((1L..9L).map(::row)) { rules(even) }
        assertEquals(2, harness.pausedIncoming)
        pipeline.append(listOf(row(11))) { rules(even) }
        assertEquals(1, harness.pausedIncoming)
        pipeline.refilter { rules(odd) }
        assertEquals(3, harness.pausedIncoming)
        pipeline.setCap(2)
        pipeline.append(listOf(row(12))) { rules(odd) }
        assertEquals(1, harness.pausedIncoming)
        pipeline.markRunning()
        pipeline.flushPending { rules(odd) }
        assertEquals(listOf(11L), harness.stamps())
    }

    @Test
    fun `a second pause excludes earlier pending rows as they fall off the buffer`() = runTest {
        val harness = Harness(cap = 2)
        harness.pipeline.pause()
        harness.pipeline.append(listOf(line(1), line(2))) { rules() }
        harness.pipeline.markRunning()
        harness.pipeline.pause()
        harness.pipeline.append(listOf(line(3))) { rules() }
        assertEquals(1, harness.pausedIncoming)
        harness.pipeline.append(listOf(line(4))) { rules() }
        assertEquals(2, harness.pausedIncoming)
    }

    @Test
    fun `recount after rapid resume only includes rows in the new pause`() = runTest {
        val harness = Harness()
        val pipeline = harness.pipeline
        pipeline.pause()
        pipeline.append(listOf(line(1), line(2))) { rules() }
        pipeline.markRunning()
        pipeline.pause()
        pipeline.append(listOf(line(3, uid = 2000), line(4))) { rules() }
        pipeline.refilter { rules() }
        assertEquals(2, harness.pausedIncoming)
        pipeline.clear(Long.MAX_VALUE, setOf(2000)) { rules() }
        assertEquals(1, harness.pausedIncoming)
        pipeline.markRunning()
        pipeline.flushPending { rules() }
        assertEquals(listOf(1L, 2L, 4L), harness.stamps())
    }

    @Test
    fun `save and clear use the same rows as the picker even while the buffer rotates`() = runTest {
        val harness = Harness(cap = 3)
        val pipeline = harness.pipeline
        pipeline.append(listOf(line(1), line(2, uid = null))) { rules() }
        pipeline.pause()
        pipeline.append(listOf(line(3))) { rules() }
        val snapshot = pipeline.snapshotForScope()
        pipeline.append(listOf(line(4), line(5), line(6))) { rules() }
        assertEquals(listOf(1L, 3L), snapshot.entriesForSave(setOf(1000)).map { it.seq })
        assertEquals(listOf(1L, 2L, 3L), snapshot.entriesForSave(null).map { it.seq })
        pipeline.clear(snapshot.through, setOf(1000)) { rules() }
        assertEquals(listOf(2L), harness.stamps())
        assertEquals(3, harness.pausedIncoming)
        pipeline.clear(snapshot.through, null) { rules() }
        pipeline.markRunning()
        pipeline.flushPending { rules() }
        assertEquals(listOf(4L, 5L, 6L), harness.stamps())
    }

    @Test
    fun `hidden stream catches up once after eviction and resumes deltas`() = runTest {
        val h = Harness(cap = 3)
        h.pipeline.snapshot(listOf(line(1))) { rules() }
        h.pipeline.setPublishing(false)
        val before = h.edits
        for (i in 2L..20L) h.pipeline.append(listOf(line(i))) { rules() }
        assertEquals(before, h.edits)
        assertEquals(listOf(1L), h.stamps())
        assertEquals(listOf(18L, 19L, 20L), h.pipeline.snapshotForScope().entriesForSave(null).map { it.seq })
        h.pipeline.setPublishing(true)
        h.pipeline.setPublishing(true)
        assertEquals(before + 1, h.edits)
        assertEquals(listOf(18L, 19L, 20L), h.stamps())
        h.pipeline.append(listOf(line(21))) { rules() }
        assertEquals(listOf(19L, 20L, 21L), h.stamps())
    }

    @Test
    fun `navigation preserves manual pause and applies hidden filter changes`() = runTest {
        val h = Harness()
        h.pipeline.snapshot(listOf(line(1), line(2))) { rules() }
        h.pipeline.pause()
        h.pipeline.setPublishing(false)
        h.pipeline.append(listOf(line(3))) { rules() }
        h.pipeline.refilter { rules(LogFilter(query = "message 2")) }
        h.pipeline.setPublishing(true)
        assertTrue(h.pipeline.paused)
        assertEquals(listOf(2L), h.stamps())
        assertEquals(listOf(1L, 2L, 3L), h.pipeline.snapshotForScope().entriesForSave(null).map { it.seq })
    }

    @Test
    fun `reuse only equivalent rules within one source`() {
        val cache = StreamRuleCache()
        val f = LogFilter(packageName = "example", useRegex = true, query = "mess.*")
        val first = cache.get(f, FilterStack.PASS, 1000, null)
        assertTrue(first === cache.get(f.copy(), FilterStack.PASS, 1000, null))
        assertTrue(first.accepts(line(1)))
        val newUid = cache.get(f, FilterStack.PASS, 1001, null)
        assertFalse(newUid.accepts(line(1)))
        val invalid = cache.get(f.copy(query = "["), FilterStack.PASS, 1001, null)
        assertTrue(invalid.regexInvalid)
        assertFalse(invalid.accepts(line(2, uid = 1001)))
        val remote = cache.get(f, FilterStack.PASS, null, "device")
        assertTrue(remote !== cache.get(f, FilterStack.PASS, null, "another"))
        val stack = FilterStack(emptyList(), emptyList())
        val other = cache.get(f, stack, null, "another")
        assertTrue(other !== cache.get(f, FilterStack.PASS, null, "another"))
    }

    @Test
    fun `incremental paused count matches retained rows through trimming and rule changes`() = runTest {
        val h = Harness(cap = 5)
        val even = rules(LogFilter(query = "even"))
        val odd = rules(LogFilter(query = "odd"))
        fun row(n: Long) = line(n, message = if (n % 2 == 0L) "even" else "odd", uid = (n % 3).toInt())
        h.pipeline.pause()
        for (i in 1L..40L) {
            h.pipeline.append(listOf(row(i))) { even }
            assertEquals((maxOf(1L, i - 4)..i).count { it % 2 == 0L }, h.pausedIncoming)
        }
        h.pipeline.append((41L..60L).map { row(it) }) { odd }
        assertEquals(2, h.pausedIncoming)
        h.pipeline.setCap(3)
        h.pipeline.append(listOf(row(61))) { odd }
        assertEquals(2, h.pausedIncoming)
        h.pipeline.clear(Long.MAX_VALUE, setOf(2)) { odd }
        assertEquals(1, h.pausedIncoming)
        h.pipeline.refilter { even }
        assertEquals(1, h.pausedIncoming)
        h.pipeline.markRunning()
        h.pipeline.flushPending { even }
        assertEquals(listOf(60L), h.stamps())
        h.pipeline.pause()
        h.pipeline.append(listOf(row(63))) { even }
        assertEquals(0, h.pausedIncoming)
        h.pipeline.clear(Long.MAX_VALUE, null) { even }
        h.pipeline.append(listOf(row(64))) { even }
        assertEquals(1, h.pausedIncoming)
    }

    @Test
    fun `second pause excludes older matches without discarding their rows`() = runTest {
        val h = Harness(cap = 3)
        val f = rules(LogFilter(query = "keep"))
        h.pipeline.pause()
        h.pipeline.append(listOf(line(1), line(2, message = "keep"))) { f }
        h.pipeline.markRunning()
        h.pipeline.pause()
        h.pipeline.append(listOf(line(3, message = "keep"))) { f }
        assertEquals(1, h.pausedIncoming)
        h.pipeline.append(listOf(line(4))) { f }
        assertEquals(1, h.pausedIncoming)
        h.pipeline.markRunning()
        h.pipeline.flushPending { f }
        assertEquals(listOf(2L, 3L), h.stamps())
    }

    @Test
    fun `hidden clear respects picker cutoff and publishes only once`() = runTest {
        val h = Harness()
        h.pipeline.snapshot(listOf(line(1), line(2))) { rules() }
        val scope = h.pipeline.snapshotForScope()
        val before = h.edits
        h.pipeline.setPublishing(false)
        h.pipeline.append(listOf(line(3))) { rules() }
        h.pipeline.clear(scope.through, null) { rules() }
        assertEquals(before, h.edits)
        h.pipeline.setPublishing(true)
        assertEquals(before + 1, h.edits)
        assertEquals(listOf(3L), h.stamps())
        assertEquals(listOf(1L, 2L), scope.entriesForSave(null).map { it.seq })
    }

    @Test
    fun `multiple hidden batches publish only the surviving tail delta`() = runTest {
        val h = Harness(cap = 6)
        val p = h.pipeline
        p.snapshot((1L..6L).map { line(it) }) { rules() }
        p.setPublishing(false)
        p.append(listOf(line(7))) { rules() }
        p.setPublishing(false)
        p.append(listOf(line(8), line(9))) { rules() }
        assertEquals(1, h.edits)
        p.setPublishing(true)
        val edit = h.lastEdit as ListEdit.Append
        assertEquals(3, edit.dropPrefix)
        assertEquals(listOf(7L, 8L, 9L), edit.items.map { it.entry.seq })
        assertEquals((4L..9L).toList(), h.stamps())
        p.append((10L..22L).map { line(it) }) { rules() }
        assertEquals((17L..22L).toList(), h.stamps())
        assertEquals(6, (h.lastEdit as ListEdit.Append).dropPrefix)
        assertEquals(listOf(7L, 8L, 9L), edit.items.map { it.entry.seq })
    }

    @Test
    fun `hidden replacement invalidates the old prefix even with the same size`() = runTest {
        val h = Harness()
        val p = h.pipeline
        p.snapshot(listOf(line(1), line(2))) { rules() }
        p.setPublishing(false)
        p.snapshot(listOf(line(30), line(31))) { rules() }
        p.append(listOf(line(32))) { rules() }
        p.setPublishing(true)
        assertTrue(h.lastEdit is ListEdit.Replace)
        assertEquals(listOf(30L, 31L, 32L), h.stamps())
    }

    @Test
    fun `wrapped deques and hidden edits agree with a full reference model`() = runTest {
        val h = Harness()
        val p = h.pipeline
        val random = kotlin.random.Random(152)
        var next = 0L
        var retained = emptyList<LogcatEntry>()
        val f = rules(LogFilter(query = "keep"))
        repeat(150) {
            p.setPublishing(false)
            repeat(random.nextInt(1, 8)) {
                val cap = random.nextInt(1, 70)
                p.setCap(cap)
                val batch = List(random.nextInt(1, 50)) {
                    line(++next, message = if (random.nextBoolean()) "keep" else "omit")
                }
                retained = (retained + batch).takeLast(cap)
                p.append(batch) { f }
            }
            p.setPublishing(true)
            assertEquals(retained.filter { it.message == "keep" }.map { it.seq }, h.stamps())
            assertEquals(retained, p.snapshotForScope().entries)
            assertEquals(h.shown.isEmpty(), h.filteredOut)
        }
    }

    @Test
    fun `stream uid cache is short lived and invalidated on package or screen changes`() {
        var calls = 0
        var now = 0L
        val cache = StreamUidCache({ if (it == "missing") null else ++calls }, { now })
        assertEquals(1, cache.lookup("a", 0))
        now = 499
        assertEquals(1, cache.lookup("a", 0))
        now = 500
        assertEquals(2, cache.lookup("a", 0))
        assertEquals(3, cache.lookup("a", 1))
        assertEquals(4, cache.lookup("b", 1))
        cache.invalidate()
        assertEquals(5, cache.lookup("b", 1))
        assertEquals(null, cache.lookup("missing", 1))
        assertEquals(6, cache.lookup("b", 1))
    }
}
