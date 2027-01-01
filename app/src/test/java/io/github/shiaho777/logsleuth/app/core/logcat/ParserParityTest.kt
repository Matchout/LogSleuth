package io.github.shiaho777.logsleuth.app.core.logcat

import java.time.Instant
import java.util.Calendar
import java.util.GregorianCalendar
import java.util.TimeZone
import java.util.concurrent.Callable
import java.util.concurrent.Executors
import org.junit.Assert.assertEquals
import org.junit.Test

class ParserParityTest {
    @Test
    fun reusedCalendarFollowsZoneYearAndDstChanges() {
        val previous = TimeZone.getDefault()
        try {
            val times = listOf(
                "2025-01-01T00:05:00Z", "2024-03-11T12:00:00Z", "2024-11-04T12:00:00Z",
                "2025-06-15T12:00:00Z", "2026-12-31T22:00:00Z",
            ).map { Instant.parse(it).toEpochMilli() }
            val stamps = listOf(
                "12-31 23:59:59.999", "01-01 00:00:00.000", "02-29 07:08:09.012",
                "03-10 02:30:00.000", "11-03 01:30:00.000", "06-16 12:00:00.000",
                "06-16 12:00:00.001", "13-32 25:61:60.001", "01-01\t  12:34:56.789",
            )
            for (zone in listOf("UTC", "America/New_York", "Asia/Kathmandu", "UTC")) {
                TimeZone.setDefault(TimeZone.getTimeZone(zone))
                for (now in times) for (stamp in stamps) {
                    compare("$stamp  007 123 I Tag: text", now)
                }
            }
        } finally {
            TimeZone.setDefault(previous)
        }
    }

    @Test
    fun fieldsAndContinuationsMatchOnConcurrentReaders() {
        val fields = listOf(
            "1 2 V Tag: message: nested\r", "u0_a123 012 003 W Tag   : 中文🙂",
            "system\t9\t8 F A:B: ", "oem 11 22 A :  spaced", "10123 3 4 I Tag: ",
            "000000000000000007 2147483647 D T: ok", "2147483648 2 I T: overflow",
            "3 99999999999999999 I T: overflow", "1 2 E T: " + "x".repeat(8192),
            "1 2 X Tag: bad", "1 2 D T:missing", "1 2 I T: x\ny", "", "  ",
        )
        val pool = Executors.newFixedThreadPool(4)
        try {
            val tasks = (0..7).map { index ->
                Callable {
                    val now = Instant.parse("${2020 + index}-01-01T00:00:00Z").toEpochMilli()
                    repeat(20) {
                        for (tail in fields) compare("12-31 23:59:59.999   $tail", now)
                        compare("    at example.Foo.bar(Foo.kt:12)\r", now)
                    }
                }
            }
            pool.invokeAll(tasks).forEach { it.get() }
        } finally {
            pool.shutdownNow()
        }
    }

    private fun compare(raw: String, now: Long) {
        assertEquals(reference(raw, now), LogcatParser.parse(raw, now))
    }

    // Frozen 59e1ea3 grammar and timestamp calculation for differential tests.
    private val THREADTIME =
        Regex("""^(\d{2}-\d{2})\s+(\d{2}):(\d{2}):(\d{2})\.(\d{3})\s+(.*)$""")

    /**
     * Optional uid token, then pid, tid, level, tag, message.
     * The uid alternative backtracks when the line has no uid column:
     * `4567 4589 D Tag: msg` fails the three-field shape and retries as two.
     */
    private val FIELDS =
        Regex("""^(?:(\S+)\s+)?(\d+)\s+(\d+)\s+([VDIWEFA])\s+(.*?)\s*:\s(.*)$""")

    private fun reference(line: String, nowMillis: Long): ParsedLine {
        val clean = line.removeSuffix("\r")
        val head = THREADTIME.matchEntire(clean) ?: return ParsedLine.Continuation(clean)
        val fields = FIELDS.matchEntire(head.groupValues[6]) ?: return ParsedLine.Continuation(clean)

        val uidToken = fields.groupValues[1].takeIf { it.isNotEmpty() }
        val uid = uidToken?.let { UidNames.resolve(it) }
        val pid = fields.groupValues[2].toIntOrNull() ?: return ParsedLine.Continuation(clean)
        val tid = fields.groupValues[3].toIntOrNull() ?: return ParsedLine.Continuation(clean)
        val levelLetter = fields.groupValues[4]
        val tag = fields.groupValues[5].trim()
        val message = fields.groupValues[6]

        val monthDay = head.groupValues[1]
        val month = monthDay.substring(0, 2).toIntOrNull() ?: return ParsedLine.Continuation(clean)
        val day = monthDay.substring(3, 5).toIntOrNull() ?: return ParsedLine.Continuation(clean)
        val hour = head.groupValues[2].toIntOrNull() ?: return ParsedLine.Continuation(clean)
        val minute = head.groupValues[3].toIntOrNull() ?: return ParsedLine.Continuation(clean)
        val second = head.groupValues[4].toIntOrNull() ?: return ParsedLine.Continuation(clean)
        val milli = head.groupValues[5].toIntOrNull() ?: return ParsedLine.Continuation(clean)

        val cal = GregorianCalendar().apply {
            timeInMillis = nowMillis
            set(Calendar.MONTH, month - 1)
            set(Calendar.DAY_OF_MONTH, day)
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, second)
            set(Calendar.MILLISECOND, milli)
        }
        if (cal.timeInMillis - nowMillis > 24L * 60 * 60 * 1000) {
            cal.add(Calendar.YEAR, -1)
        }

        val entry = LogcatEntry(
            timestampMillis = cal.timeInMillis,
            pid = pid,
            tid = tid,
            uid = uid,
            level = LogLevel.from(levelLetter.first()),
            tag = tag,
            message = message,
            raw = clean,
        )
        return ParsedLine.Entry(entry)
    }
}
