package io.github.shiaho777.logsleuth.app.core.logcat

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.Collections
import java.util.TimeZone

/** Custom date/time pattern strings with a preset fallback when invalid. */
object DateTimePatterns {
    const val DATE_PRESET = "MM-dd"
    const val TIME_PRESET = "HH:mm:ss.SSS"

    /**
     * Live rows re-format their stamp on every recomposition, and a hot
     * stream recomposes the viewport dozens of times per second. Parsing a
     * pattern into a [SimpleDateFormat] each time dominated that cost, so
     * formatters are cached per thread (they are not thread-safe) and whole
     * results are memoized — a buffer of immutable entries hits the same
     * (millis, pattern) pairs over and over.
     */
    private const val CACHE_LIMIT = 8_192

    private data class Stamp(val millis: Long, val pattern: String, val fallback: String, val zone: String)

    // Only map operations take the lock. Parsing and formatting stay thread-local.
    private val cache = Collections.synchronizedMap(BoundedCache<Stamp, String>(CACHE_LIMIT))
    private val formatters = object : ThreadLocal<MutableMap<String, SimpleDateFormat?>>() {
        override fun initialValue(): MutableMap<String, SimpleDateFormat?> = BoundedCache(16)
    }

    fun format(millis: Long, pattern: String, fallback: String): String {
        val chosen = pattern.ifBlank { fallback }
        val zone = TimeZone.getDefault()
        val key = Stamp(millis, chosen, fallback, zone.id)
        cache[key]?.let { return it }
        val formatter = cachedFormatter(chosen) ?: cachedFormatter(fallback)
            ?: return millis.toString()
        formatter.timeZone = zone
        val out = formatter.format(Date(millis))
        cache[key] = out
        return out
    }

    fun isValid(pattern: String): Boolean = formatterOrNull(pattern) != null

    private fun cachedFormatter(pattern: String): SimpleDateFormat? {
        if (pattern.isBlank()) return null
        val map = formatters.get()!!
        if (map.containsKey(pattern)) return map[pattern]
        val parsed = formatterOrNull(pattern)
        map[pattern] = parsed
        return parsed
    }

    private fun formatterOrNull(pattern: String): SimpleDateFormat? {
        if (pattern.isBlank()) return null
        return try {
            SimpleDateFormat(pattern, Locale.US)
        } catch (_: IllegalArgumentException) {
            null
        }
    }
}

internal class BoundedCache<K, V>(private val capacity: Int) : LinkedHashMap<K, V>(16, 0.75f, true) {
    override fun removeEldestEntry(eldest: MutableMap.MutableEntry<K, V>?): Boolean = size > capacity
}
