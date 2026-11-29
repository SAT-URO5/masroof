package com.masroof.app.data

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit

/** حالة الوضع المالي: آمن / انتبه / قرّب يخلص / خلص. */
enum class Status { SAFE, WARN, DANGER, EMPTY }

/** ملخص الفترة الحالية اللي بتتعرض في الشاشة الرئيسية. */
data class Summary(
    val totalMinor: Long,
    val spentMinor: Long,
    val remainingMinor: Long,
    val todaySpentMinor: Long,
    val status: Status,
    val remainingFraction: Float,
    /** عدد الأيام المتبقية (شامل النهاردة) — null في نظام الرصيد الكلي. */
    val daysLeft: Int?,
    /** المتاح يومياً لحد نهاية الفترة — null لو مفيش فترة أو الرصيد خلص. */
    val perDayMinor: Long?,
    val periodEnded: Boolean
)

fun startOfDay(millis: Long, zone: ZoneId = ZoneId.systemDefault()): Long =
    Instant.ofEpochMilli(millis).atZone(zone).toLocalDate()
        .atStartOfDay(zone).toInstant().toEpochMilli()

/** تاريخ نهاية الفترة (غير شامل)، أو null في نظام الرصيد الكلي. */
fun periodEndDate(settings: AppSettings, zone: ZoneId = ZoneId.systemDefault()): LocalDate? {
    if (settings.mode == BudgetMode.BALANCE) return null
    val start = Instant.ofEpochMilli(settings.periodStart).atZone(zone).toLocalDate()
    return if (settings.mode == BudgetMode.WEEKLY) start.plusDays(7) else start.plusMonths(1)
}

/**
 * الحساب الأساسي:
 *   الإجمالي  = الميزانية + المرحّل + الدخل
 *   المتبقي   = الإجمالي - المصروف
 * [txs] لازم تكون عمليات الفترة الحالية بس.
 */
fun computeSummary(settings: AppSettings, txs: List<TransactionEntity>, now: Long): Summary {
    val zone = ZoneId.systemDefault()
    val todayDate = Instant.ofEpochMilli(now).atZone(zone).toLocalDate()
    val todayStart = todayDate.atStartOfDay(zone).toInstant().toEpochMilli()
    val tomorrowStart = todayDate.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli()

    var income = 0L
    var spent = 0L
    var spentToday = 0L
    for (t in txs) {
        if (t.type == TYPE_INCOME) {
            income += t.amountMinor
        } else {
            spent += t.amountMinor
            if (t.timestamp >= todayStart && t.timestamp < tomorrowStart) {
                spentToday += t.amountMinor
            }
        }
    }

    val total = settings.budgetMinor + settings.carryMinor + income
    val remaining = total - spent
    val fraction = if (total > 0L) {
        (remaining.toDouble() / total.toDouble()).coerceIn(0.0, 1.0).toFloat()
    } else {
        0f
    }
    val status = when {
        remaining <= 0L -> Status.EMPTY
        fraction < 0.15f -> Status.DANGER
        fraction < 0.35f -> Status.WARN
        else -> Status.SAFE
    }

    var daysLeft: Int? = null
    var perDay: Long? = null
    var ended = false
    val endDate = periodEndDate(settings, zone)
    if (endDate != null) {
        val left = ChronoUnit.DAYS.between(todayDate, endDate).toInt()
        ended = left <= 0
        daysLeft = if (left < 0) 0 else left
        if (!ended && remaining > 0L) perDay = remaining / left
    }

    return Summary(
        totalMinor = total,
        spentMinor = spent,
        remainingMinor = remaining,
        todaySpentMinor = spentToday,
        status = status,
        remainingFraction = fraction,
        daysLeft = daysLeft,
        perDayMinor = perDay,
        periodEnded = ended
    )
}
