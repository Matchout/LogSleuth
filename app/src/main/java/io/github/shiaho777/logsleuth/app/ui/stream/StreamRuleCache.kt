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
