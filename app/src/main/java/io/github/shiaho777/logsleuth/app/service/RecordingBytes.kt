package io.github.shiaho777.logsleuth.app.service

import java.io.BufferedWriter

/** Count only successful appends, including the single LF written by appendLine. */
internal fun BufferedWriter.appendRecordingLine(text: String): Long {
    appendLine(text)
    return text.utf8Size() + 1L
}

/** Avoid encoding a second copy of every log line just to enforce the session limit. */
internal fun String.utf8Size(): Long {
    var bytes = 0L
    var i = 0
    while (i < length) {
        val c = this[i++]
        when {
            c.code < 0x80 -> bytes++
            c.code < 0x800 -> bytes += 2
            !c.isSurrogate() -> bytes += 3
            c.isHighSurrogate() && i < length && this[i].isLowSurrogate() -> {
                bytes += 4
                i++
            }
            // Preserve the platform encoder's replacement policy for malformed UTF-16.
            else -> return toByteArray(Charsets.UTF_8).size.toLong()
        }
    }
    return bytes
}
