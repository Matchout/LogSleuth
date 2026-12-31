package io.github.shiaho777.logsleuth.app.ui.stream

import io.github.shiaho777.logsleuth.app.core.filter.FilterStack
import io.github.shiaho777.logsleuth.app.core.filter.LogFilter

/** One entry per stream, accessed only under the pipeline mutex. */
internal class StreamRuleCache {
    private var rules: FilterRules? = null
    private var source: String? = null

    fun get(filter: LogFilter, saved: FilterStack, uid: Int?, endpoint: String?): FilterRules {
        val previous = rules
        if (source == endpoint && previous != null && previous.matchesInputs(filter, saved, uid)) return previous
        return FilterRules(filter, saved, uid).also {
            source = endpoint
            rules = it
        }
    }
}

/** Only the live quick filter uses this short-lived lookup. Recording and MCP
 * keep their own resolution rules. Lookups are serialized by the pipeline. */
internal class StreamUidCache(
    private val resolve: (String) -> Int?,
    private val clock: () -> Long,
) {
    private class Hit(val name: String, val revision: Long, val uid: Int, val time: Long)

    private var hit: Hit? = null
    private val generation = java.util.concurrent.atomic.AtomicLong()
    private var cachedGeneration = -1L

    fun invalidate() {
        generation.incrementAndGet()
    }

    fun lookup(name: String?, revision: Long): Int? {
        if (name == null) return null
        val version = generation.get()
        val now = clock()
        val last = hit
        if (last != null && cachedGeneration == version && last.name == name &&
            last.revision == revision && now - last.time < 500L
        ) {
            return last.uid
        }
        val uid = resolve(name)
        cachedGeneration = version
        hit = uid?.let { Hit(name, revision, it, now) }
        return uid
    }
}
