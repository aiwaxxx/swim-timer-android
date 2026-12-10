package com.akkaari.swimtimer.util

import java.time.OffsetDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.roundToLong

/**
 * Swim times are typed as plain digits and fill from the right, stopwatch style:
 *   "4210"   -> 42.10
 *   "10532"  -> 1:05.32
 * Stored in the database as seconds (numeric(7,2)).
 */
object TimeFormat {
    const val MAX_DIGITS = 6

    private data class Parts(val min: Int?, val sec: Int, val hund: Int)

    private fun split(digits: String): Parts? {
        if (digits.isEmpty()) return null
        val p = digits.padStart(3, '0')
        val hund = p.takeLast(2).toInt()
        val rest = p.dropLast(2)
        return if (rest.length <= 2) {
            Parts(null, rest.toInt(), hund)
        } else {
            Parts(rest.dropLast(2).toInt(), rest.takeLast(2).toInt(), hund)
        }
    }

    /** Display form of the raw digits while typing. */
    fun formatDigits(digits: String): String {
        val parts = split(digits) ?: return ""
        val hh = parts.hund.toString().padStart(2, '0')
        return if (parts.min == null) "${parts.sec}.$hh"
        else "${parts.min}:${parts.sec.toString().padStart(2, '0')}.$hh"
    }

    /** Seconds, or null when empty; NaN when the digits are not a valid time. */
    fun digitsToSeconds(digits: String): Double? {
        val parts = split(digits) ?: return null
        if (parts.min != null && parts.sec >= 60) return Double.NaN
        val total = (parts.min ?: 0) * 60.0 + parts.sec + parts.hund / 100.0
        return if (total <= 0.0) Double.NaN else total
    }

    fun secondsToDigits(seconds: Double): String {
        val h = (seconds * 100).roundToLong()
        val m = h / 6000
        val s = (h % 6000) / 100
        val c = h % 100
        val raw = if (m > 0) "$m${s.toString().padStart(2, '0')}${c.toString().padStart(2, '0')}"
        else "$s${c.toString().padStart(2, '0')}"
        return raw.trimStart('0')
    }

    fun display(seconds: Double?): String {
        if (seconds == null || seconds.isNaN()) return "–"
        val h = (seconds * 100).roundToLong()
        val m = h / 6000
        val s = (h % 6000) / 100
        val c = (h % 100).toString().padStart(2, '0')
        return if (m > 0) "$m:${s.toString().padStart(2, '0')}.$c" else "$s.$c"
    }

    /** Signed delta, e.g. "-1.24s" (faster) or "+0.30s". */
    fun delta(seconds: Double): String {
        val sign = if (seconds > 0) "+" else if (seconds < 0) "−" else "±"
        return sign + String.format(Locale.US, "%.2fs", kotlin.math.abs(seconds))
    }

    private val dateFmt = DateTimeFormatter.ofPattern("EEE, d MMM yyyy", Locale.ENGLISH)
    private val shortDateFmt = DateTimeFormatter.ofPattern("d MMM", Locale.ENGLISH)
    private val timeFmt = DateTimeFormatter.ofPattern("HH:mm", Locale.ENGLISH)

    fun local(dt: OffsetDateTime) = dt.atZoneSameInstant(ZoneId.systemDefault())
    fun date(dt: OffsetDateTime): String = local(dt).format(dateFmt)
    fun shortDate(dt: OffsetDateTime): String = local(dt).format(shortDateFmt)
    fun time(dt: OffsetDateTime): String = local(dt).format(timeFmt)
}
