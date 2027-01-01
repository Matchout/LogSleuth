package io.github.shiaho777.logsleuth.app.core.logcat

import java.util.Calendar
import java.util.GregorianCalendar
import java.util.TimeZone
import java.util.regex.Pattern

/** Result of parsing a single raw logcat line. */
sealed interface ParsedLine {
    data class Entry(val entry: LogcatEntry) : ParsedLine

    /** A line that does not start a new entry: continuation of a multiline
     * message, a "beginning of ..." marker, or noise. */
    data class Continuation(val text: String) : ParsedLine
}

/**
 * Parser for `logcat -v threadtime` output, with optional `-v uid` prefix:
 *
 *   `MM-DD HH:MM:SS.mmm [UID] PID TID LEVEL TAG      : message`
 *
 * The uid column may be a decimal, a multi-user token (`u0a123`), or a
 * well-known name (`system`). See [UidNames].
 *
 * threadtime has no year; it is inferred as the current year and corrected
 * around New Year (a "future" date is moved one year back).
 */
object LogcatParser {

    private val THREADTIME =
        Pattern.compile("""^(\d{2}-\d{2})\s+(\d{2}):(\d{2}):(\d{2})\.(\d{3})\s+(.*)$""")

    /**
     * Optional uid token, then pid, tid, level, tag, message.
     * The uid alternative backtracks when the line has no uid column:
     * `4567 4589 D Tag: msg` fails the three-field shape and retries as two.
     */
    private val FIELDS =
        Pattern.compile("""(?:(\S+)\s+)?(\d+)\s+(\d+)\s+([VDIWEFA])\s+(.*?)\s*:\s(.*)$""")

    // One calendar per reader thread. Never cache a Matcher or the previous raw line.
    private val calendars = object : ThreadLocal<GregorianCalendar>() {
        override fun initialValue() = GregorianCalendar()
    }

    // The patterns already require nonempty decimal groups. Keep the original
    // conversion for non-ASCII digits and long (possibly zero-padded) IDs.
    private fun String.decimal(start: Int, end: Int): Int? {
        if (end - start > 9) return substring(start, end).toIntOrNull()
        var value = 0
        for (i in start until end) {
            val digit = this[i] - '0'
            if (digit !in 0..9) return substring(start, end).toIntOrNull()
            value = value * 10 + digit
        }
        return value
    }

    fun parse(line: String, nowMillis: Long = System.currentTimeMillis()): ParsedLine {
        // Readers that split on '\n' alone leave a stray '\r' on CRLF files.
        val clean = line.removeSuffix("\r")
        val head = THREADTIME.matcher(clean)
        if (!head.matches()) return ParsedLine.Continuation(clean)
        // Match exactly the old suffix, without copying the entire payload.
        val fields = FIELDS.matcher(clean).region(head.start(6), head.end(6))
        if (!fields.matches()) return ParsedLine.Continuation(clean)

        // Unknown OEM uid names still start entries, with no per-app grouping.
        val uid = fields.group(1)?.let { UidNames.resolve(it) }
        val pid = clean.decimal(fields.start(2), fields.end(2)) ?: return ParsedLine.Continuation(clean)
        val tid = clean.decimal(fields.start(3), fields.end(3)) ?: return ParsedLine.Continuation(clean)
        val levelLetter = clean[fields.start(4)]
        val tag = fields.group(5)!!.trim()
        val message = fields.group(6)!!

        val month = clean.decimal(0, 2) ?: return ParsedLine.Continuation(clean)
        val day = clean.decimal(3, 5) ?: return ParsedLine.Continuation(clean)
        val hour = clean.decimal(head.start(2), head.end(2)) ?: return ParsedLine.Continuation(clean)
        val minute = clean.decimal(head.start(3), head.end(3)) ?: return ParsedLine.Continuation(clean)
        val second = clean.decimal(head.start(4), head.end(4)) ?: return ParsedLine.Continuation(clean)
        val milli = clean.decimal(head.start(5), head.end(5)) ?: return ParsedLine.Continuation(clean)

        // Gregorian on purpose: Calendar.getInstance() follows the locale's
        // calendar system, so th-TH (Buddhist) would place every log line
        // 543 years in the future.
        val cal = calendars.get()!!.apply {
            // Re-read the device zone and seed the year from this call's clock.
            timeZone = TimeZone.getDefault()
            timeInMillis = nowMillis
            set(Calendar.MONTH, month - 1)
            set(Calendar.DAY_OF_MONTH, day)
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, second)
            set(Calendar.MILLISECOND, milli)
        }
        // Year-boundary correction: entries stamped "in the future" belong to last year.
        if (cal.timeInMillis - nowMillis > 24L * 60 * 60 * 1000) {
            cal.add(Calendar.YEAR, -1)
        }

        val entry = LogcatEntry(
            timestampMillis = cal.timeInMillis,
            pid = pid,
            tid = tid,
            uid = uid,
            level = LogLevel.from(levelLetter),
            tag = tag,
            message = message,
            raw = clean,
        )
        return ParsedLine.Entry(entry)
    }
}
