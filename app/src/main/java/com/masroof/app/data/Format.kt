package com.masroof.app.data

import java.math.BigDecimal
import java.math.RoundingMode
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/** قيمة خاصة في شاشة التعديل: خليّ تاريخ العملية الأصلي زي ما هو. */
const val DAY_KEEP = 2

/** علامة اتجاه (LRM) عشان الأرقام والعلامات (+/-) تتعرض صح داخل نص عربي RTL. */
private const val LRM = "\u200E"

private val DAY_NAMES = arrayOf("الاثنين", "الثلاثاء", "الأربعاء", "الخميس", "الجمعة", "السبت", "الأحد")
private val MONTH_NAMES = arrayOf(
    "يناير", "فبراير", "مارس", "أبريل", "مايو", "يونيو",
    "يوليو", "أغسطس", "سبتمبر", "أكتوبر", "نوفمبر", "ديسمبر"
)

// ───────────── الأرقام والمبالغ ─────────────

/** 1234567 -> "1,234,567" */
fun groupDigits(whole: Long): String {
    val s = whole.toString()
    val sb = StringBuilder()
    for (i in s.indices) {
        sb.append(s[i])
        val left = s.length - 1 - i
        if (left > 0 && left % 3 == 0) sb.append(',')
    }
    return sb.toString()
}

/** مبلغ بالقروش -> نص للعرض. الكسور بتظهر بس لو موجودة: 1250 -> "12.5" و 1000 -> "10". */
fun formatMoney(minor: Long): String {
    val negative = minor < 0
    val abs = if (negative) -minor else minor
    val whole = abs / 100
    val frac = (abs % 100).toInt()
    val fraction = when {
        frac == 0 -> ""
        frac % 10 == 0 -> "." + (frac / 10)
        else -> "." + frac.toString().padStart(2, '0')
    }
    val body = groupDigits(whole) + fraction
    return if (negative) LRM + "-" + body else body
}

/** مبلغ مع علامة + (دخل) أو - (مصروف). */
fun signedMoney(minor: Long, income: Boolean): String =
    (if (income) LRM + "+" else LRM + "-") + formatMoney(minor)

/** بيحوّل الأرقام العربية/الفارسية لأرقام إنجليزية ويشيل فواصل الآلاف. */
fun normalizeDigits(input: String): String {
    val sb = StringBuilder()
    for (c in input) {
        when (c) {
            in '\u0660'..'\u0669' -> sb.append('0' + (c - '\u0660'))
            in '\u06F0'..'\u06F9' -> sb.append('0' + (c - '\u06F0'))
            '\u066B' -> sb.append('.')
            '\u066C', ',', '\u060C' -> Unit
            else -> sb.append(c)
        }
    }
    return sb.toString()
}

/** "12.5" -> 1250. بيرجّع null لو النص مش رقم صالح. */
fun parseAmountToMinor(text: String): Long? {
    val t = normalizeDigits(text).trim()
    if (t.isEmpty() || t == ".") return null
    return try {
        val v = BigDecimal(t).movePointRight(2).setScale(0, RoundingMode.HALF_UP)
        if (v.signum() < 0 || v.precision() > 15) null else v.toLong()
    } catch (e: NumberFormatException) {
        null
    }
}

/** 1250 -> "12.5" (للتعبئة في خانة الإدخال عند التعديل). */
fun minorToInput(minor: Long): String =
    BigDecimal.valueOf(minor, 2).stripTrailingZeros().toPlainString()

/** النص اللي بيتكتب بلوحة الأرقام -> نص العرض الكبير مع فواصل الآلاف. */
fun amountDisplay(input: String): String {
    if (input.isEmpty()) return "0"
    val dot = input.indexOf('.')
    val whole = if (dot >= 0) input.substring(0, dot) else input
    val frac = if (dot >= 0) input.substring(dot) else ""
    val wholeNumber = whole.ifEmpty { "0" }.toLongOrNull() ?: 0L
    return groupDigits(wholeNumber) + frac
}

// ───────────── التواريخ والأوقات ─────────────

fun localDateOf(millis: Long, zone: ZoneId = ZoneId.systemDefault()): LocalDate =
    Instant.ofEpochMilli(millis).atZone(zone).toLocalDate()

/** 21:05 -> "9:05 م" */
fun formatTimeOfDay(hour: Int, minute: Int): String {
    val h12 = if (hour % 12 == 0) 12 else hour % 12
    val suffix = if (hour < 12) "ص" else "م"
    return "$h12:${minute.toString().padStart(2, '0')} $suffix"
}

fun formatTime(millis: Long, zone: ZoneId = ZoneId.systemDefault()): String {
    val t = Instant.ofEpochMilli(millis).atZone(zone).toLocalTime()
    return formatTimeOfDay(t.hour, t.minute)
}

fun formatMinutesOfDay(minutes: Int): String = formatTimeOfDay(minutes / 60, minutes % 60)

/** "اليوم" / "أمس" / "الخميس 26 نوفمبر" */
fun dayLabel(date: LocalDate, today: LocalDate = LocalDate.now()): String = when (date) {
    today -> "اليوم"
    today.minusDays(1) -> "أمس"
    else -> "${DAY_NAMES[date.dayOfWeek.value - 1]} ${date.dayOfMonth} ${MONTH_NAMES[date.monthValue - 1]}"
}

/**
 * وقت العملية بعد اختيار اليوم: dayOffset = 0 (النهاردة) أو 1 (أمس).
 * بنحافظ على الساعة والدقيقة من [timeSource].
 */
fun timestampFor(dayOffset: Int, timeSource: Long, zone: ZoneId = ZoneId.systemDefault()): Long {
    val date = LocalDate.now(zone).minusDays(dayOffset.toLong())
    val time = Instant.ofEpochMilli(timeSource).atZone(zone).toLocalTime()
    return date.atTime(time).atZone(zone).toInstant().toEpochMilli()
}
